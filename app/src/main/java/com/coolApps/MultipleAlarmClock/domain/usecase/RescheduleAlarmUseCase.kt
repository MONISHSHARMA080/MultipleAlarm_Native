package com.coolApps.MultipleAlarmClock.domain.usecase

import com.coolApps.MultipleAlarmClock.data.local.AlarmData
import com.coolApps.MultipleAlarmClock.data.local.AlarmDataValidationResult
import com.coolApps.MultipleAlarmClock.data.local.validate
import com.coolApps.MultipleAlarmClock.domain.model.AlarmControllerErrorSet
import com.coolApps.MultipleAlarmClock.domain.model.ResetAlarmError
import com.coolApps.MultipleAlarmClock.domain.repository.AlarmRepository
import com.coolApps.MultipleAlarmClock.domain.scheduler.AlarmScheduler
import com.coolApps.MultipleAlarmClock.util.Result
import dev.zacsweers.metro.Inject

@Inject
class RescheduleAlarmUseCase(
	private val alarmRepository: AlarmRepository,
	private val alarmScheduler: AlarmScheduler,
) {
	suspend operator fun invoke(
		alarm: AlarmData,
		nowEpochMillis: Long = System.currentTimeMillis(),
		disableOnFailure: Boolean = true,
	): Result<Unit, ResetAlarmError> = Result.runCatching(
		{ exception -> AlarmControllerErrorSet.Unknown(internalErrorMessage = exception.toString()) }
	) {
		val newAlarm = alarm.rollOverIfTimeIntervalPassed(nowEpochMillis).copy(isReadyToUse = true)
		val newTriggerTime = newAlarm.getNextAlarmTriggerTime(nowEpochMillis)
			?: return Result.Failure(
				AlarmControllerErrorSet.ValidationFailed(
					internalErrorMessage = "Can't get first alarm to start the series: $newAlarm"
				)
			)

		val validationResult = newAlarm.validate(nowEpochMillis)
		if (validationResult != AlarmDataValidationResult.Success) {
			return Result.Failure(
				AlarmControllerErrorSet.ValidationFailed(
					internalErrorMessage = validationResult.errorMessage()
				)
			)
		}

		val scheduleFailure = updateAndSchedule(newAlarm, newTriggerTime, disableOnFailure)
		if (scheduleFailure != null) return Result.Failure(scheduleFailure)
	}

	private suspend fun updateAndSchedule(
		newAlarm: AlarmData,
		newTriggerTime: Long,
		disableOnFailure: Boolean,
	): ResetAlarmError? {
		val rowsAffected = alarmRepository.updateAlarm(newAlarm)
		if (rowsAffected == 0) {
			return AlarmControllerErrorSet.DatabaseOperationFailed(
				internalErrorMessage = "No rows affected for alarmData:$newAlarm"
			)
		}
		return alarmScheduler.schedule(newAlarm, newTriggerTime).fold(
			onSuccess = { null },
			onError = { failure ->
				if (disableOnFailure) {
					alarmRepository.updateAlarm(newAlarm.copy(isReadyToUse = false))
				}
				alarmScheduler.cancel(newAlarm)
				failure
			}
		)
	}
}
