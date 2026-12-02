package com.coolApps.MultipleAlarmClock.domain.usecase

import com.coolApps.MultipleAlarmClock.data.local.AlarmData
import com.coolApps.MultipleAlarmClock.data.local.AlarmDataValidationResult
import com.coolApps.MultipleAlarmClock.domain.model.AlarmControllerError
import com.coolApps.MultipleAlarmClock.domain.model.AlarmControllerErrorSet
import com.coolApps.MultipleAlarmClock.domain.repository.AlarmRepository
import com.coolApps.MultipleAlarmClock.domain.scheduler.AlarmScheduler
import com.coolApps.MultipleAlarmClock.util.Result
import dev.zacsweers.metro.Inject

@Inject
class ScheduleNextAlarmInSeriesUseCase(
	private val alarmRepository: AlarmRepository,
	private val alarmScheduler: AlarmScheduler,
) {
	suspend operator fun invoke(
		alarmId: Int,
		alarmTriggerTime: Long,
	): Result<Unit, AlarmControllerError> {
		return Result.runCatching(
			{ exception -> AlarmControllerErrorSet.Unknown(internalErrorMessage = exception.toString()) }
		) {
			val alarmData = alarmRepository.getAlarmById(alarmId)
				?: return Result.Failure(
					AlarmControllerErrorSet.DatabaseOperationFailed(
						internalErrorMessage = "AlarmData not found for ID: $alarmId"
					)
				)

			val nextAlarmTime = alarmTriggerTime + alarmData.getFreqInMillisecond()
			val error = when {
				nextAlarmTime <= alarmData.endTime -> scheduleWithinWindow(alarmData, nextAlarmTime)
				alarmData.repeatDays != null -> rollOverToNextRepeatDay(alarmData)
				else -> markSeriesFinished(alarmData)
			}
			if (error != null) return Result.Failure(error)
		}
	}

	private suspend fun scheduleWithinWindow(
		alarmData: AlarmData,
		nextAlarmTime: Long,
	): AlarmControllerError? {
		return alarmScheduler.schedule(alarmData, nextAlarmTime).fold(
			onSuccess = { null },
			onError = { error ->
				if (error is AlarmControllerErrorSet.ValidationFailed) {
					alarmRepository.updateAlarm(alarmData.copy(isReadyToUse = false))
				}
				error
			}
		)
	}

	private suspend fun rollOverToNextRepeatDay(alarmData: AlarmData): AlarmControllerError? {
		val newAlarm = alarmData.rollOverIfTimeIntervalPassed(alarmData.endTime + 1).copy(isReadyToUse = true)
		val validationResult = newAlarm.validate()
		if (validationResult != AlarmDataValidationResult.Success) {
			alarmRepository.updateAlarm(alarmData.copy(isReadyToUse = false))
			return AlarmControllerErrorSet.ValidationFailed(
				internalErrorMessage = validationResult.errorMessage()
			)
		}

		val rowsAffected = alarmRepository.updateAlarm(newAlarm)
		if (rowsAffected == 0) {
			return AlarmControllerErrorSet.DatabaseOperationFailed(
				internalErrorMessage = "No rows affected for alarmData:$newAlarm"
			)
		}

		return alarmScheduler.schedule(newAlarm, newAlarm.startTime).fold(
			onSuccess = { null },
			onError = { failure ->
				alarmRepository.updateAlarm(newAlarm.copy(isReadyToUse = false))
				alarmScheduler.cancel(newAlarm)
				failure
			}
		)
	}

	private suspend fun markSeriesFinished(alarmData: AlarmData): AlarmControllerError? {
		val rowsAffected = alarmRepository.updateAlarm(alarmData.copy(isReadyToUse = false))
		return if (rowsAffected == 0) {
			AlarmControllerErrorSet.DatabaseOperationFailed(
				internalErrorMessage = "No rows affected for alarmData:$alarmData"
			)
		} else {
			null
		}
	}
}
