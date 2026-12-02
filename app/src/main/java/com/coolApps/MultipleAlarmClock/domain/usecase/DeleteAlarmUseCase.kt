package com.coolApps.MultipleAlarmClock.domain.usecase

import com.coolApps.MultipleAlarmClock.data.local.AlarmData
import com.coolApps.MultipleAlarmClock.di.IoDispatcher
import com.coolApps.MultipleAlarmClock.domain.model.AlarmControllerErrorSet
import com.coolApps.MultipleAlarmClock.domain.model.DeleteAlarmHandlerError
import com.coolApps.MultipleAlarmClock.domain.repository.AlarmRepository
import com.coolApps.MultipleAlarmClock.domain.scheduler.AlarmScheduler
import com.coolApps.MultipleAlarmClock.util.Result
import dev.zacsweers.metro.Inject
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope

@Inject
class DeleteAlarmUseCase(
	private val alarmRepository: AlarmRepository,
	private val alarmScheduler: AlarmScheduler,
	@IoDispatcher private val ioDispatcher: CoroutineDispatcher,
) {
	suspend operator fun invoke(alarm: AlarmData): Result<Unit, DeleteAlarmHandlerError> =
		Result.runCatching(
			{ exception -> AlarmControllerErrorSet.Unknown(internalErrorMessage = exception.toString()) }
		) {
			val (rowsAffected, cancellationResult) = coroutineScope {
				val deletionTask = async(ioDispatcher) { alarmRepository.deleteAlarm(alarm) }
				val cancelResult = alarmScheduler.cancel(alarm)
				deletionTask.await() to cancelResult
			}
			if (rowsAffected == 0) {
				return Result.Failure(
					AlarmControllerErrorSet.DatabaseOperationFailed(
						internalErrorMessage = "No such alarm in the Db to delete, alarmData:$alarm, rowsAffected:$rowsAffected"
					)
				)
			}
			cancellationResult.fold(
				onSuccess = {},
				onError = { failure ->
					if (failure is AlarmControllerErrorSet.Unknown) {
						alarmRepository.upsertAlarm(alarm.copy(isReadyToUse = false))
					}
					return Result.Failure(failure)
				}
			)
		}
}
