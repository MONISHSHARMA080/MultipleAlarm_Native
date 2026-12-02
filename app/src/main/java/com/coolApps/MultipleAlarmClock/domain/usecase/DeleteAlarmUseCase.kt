package com.coolApps.MultipleAlarmClock.domain.usecase

import com.coolApps.MultipleAlarmClock.data.local.AlarmData
import com.coolApps.MultipleAlarmClock.di.IoDispatcher
import com.coolApps.MultipleAlarmClock.domain.model.AlarmControllerErrorSet
import com.coolApps.MultipleAlarmClock.domain.model.CancelAlarmError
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
	suspend operator fun invoke(alarm: AlarmData): Result<Unit, DeleteAlarmHandlerError> {
		return Result.runCatching(
			{ exception -> AlarmControllerErrorSet.Unknown(internalErrorMessage = exception.toString()) }
		) {
			val failure = deleteAndCancel(alarm)
			if (failure != null) return Result.Failure(failure)
		}
	}

	private suspend fun deleteAndCancel(alarm: AlarmData): DeleteAlarmHandlerError? = coroutineScope {
		val deletionTask = async(ioDispatcher) { alarmRepository.deleteAlarm(alarm) }
		val cancellationResult = alarmScheduler.cancel(alarm)
		val rowsAffected = deletionTask.await()
		if (rowsAffected == 0) {
			return@coroutineScope AlarmControllerErrorSet.DatabaseOperationFailed(
				internalErrorMessage = "No such alarm in the Db to delete, alarmData:$alarm, rowsAffected:$rowsAffected"
			)
		}
		cancellationResult.fold(
			onSuccess = { null },
			onError = { failure -> handleCancellationFailure(alarm, failure) }
		)
	}

	private suspend fun handleCancellationFailure(
		alarm: AlarmData,
		failure: CancelAlarmError,
	): DeleteAlarmHandlerError {
		if (failure is AlarmControllerErrorSet.Unknown) {
			alarmRepository.upsertAlarm(alarm.copy(isReadyToUse = false))
		}
		return when (failure) {
			is AlarmControllerErrorSet.Unknown -> failure
			is AlarmControllerErrorSet.CancellingAlarmError -> failure
			is AlarmControllerErrorSet.ValidationFailed -> failure
		}
	}
}
