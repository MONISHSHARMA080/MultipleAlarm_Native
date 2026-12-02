package com.coolApps.MultipleAlarmClock.domain.usecase

import com.coolApps.MultipleAlarmClock.data.local.AlarmData
import com.coolApps.MultipleAlarmClock.domain.model.AlarmControllerErrorSet
import com.coolApps.MultipleAlarmClock.domain.model.CancelAlarmHandlerError
import com.coolApps.MultipleAlarmClock.domain.repository.AlarmRepository
import com.coolApps.MultipleAlarmClock.domain.scheduler.AlarmScheduler
import com.coolApps.MultipleAlarmClock.util.Result
import dev.zacsweers.metro.Inject

@Inject
class CancelAlarmUseCase(
	private val alarmRepository: AlarmRepository,
	private val alarmScheduler: AlarmScheduler,
) {
	suspend operator fun invoke(alarm: AlarmData): Result<Unit, CancelAlarmHandlerError> {
		return Result.runCatching(
			{ exception -> AlarmControllerErrorSet.Unknown(internalErrorMessage = exception.toString()) }
		) {
			val rowsAffected = alarmRepository.updateAlarm(alarm.copy(isReadyToUse = false))
			if (rowsAffected == 0) {
				return Result.Failure(
					AlarmControllerErrorSet.DatabaseOperationFailed(
						internalErrorMessage = "No rows affected for alarmData:$alarm"
					)
				)
			}
			alarmScheduler.cancel(alarm).fold(
				onSuccess = {},
				onError = { failure ->
					alarmRepository.upsertAlarm(alarm.copy(isReadyToUse = false))
					return Result.Failure(
						when (failure) {
							is AlarmControllerErrorSet.Unknown -> failure
							is AlarmControllerErrorSet.CancellingAlarmError -> failure
							is AlarmControllerErrorSet.ValidationFailed -> failure
						}
					)
				}
			)
		}
	}
}
