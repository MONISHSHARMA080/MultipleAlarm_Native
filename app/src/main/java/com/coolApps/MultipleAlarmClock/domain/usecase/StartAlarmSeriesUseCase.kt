package com.coolApps.MultipleAlarmClock.domain.usecase

import com.coolApps.MultipleAlarmClock.data.local.AlarmData
import com.coolApps.MultipleAlarmClock.data.local.AlarmDataValidationResult
import com.coolApps.MultipleAlarmClock.domain.model.AlarmControllerErrorSet
import com.coolApps.MultipleAlarmClock.domain.model.ScheduleAlarmError
import com.coolApps.MultipleAlarmClock.domain.model.StartAlarmSeriesHandlerError
import com.coolApps.MultipleAlarmClock.domain.repository.AlarmRepository
import com.coolApps.MultipleAlarmClock.domain.scheduler.AlarmScheduler
import com.coolApps.MultipleAlarmClock.util.Result
import dev.zacsweers.metro.Inject

@Inject
class StartAlarmSeriesUseCase(
	private val alarmRepository: AlarmRepository,
	private val alarmScheduler: AlarmScheduler,
	private val cancelAlarmUseCase: CancelAlarmUseCase,
) {
	suspend operator fun invoke(
		alarm: AlarmData,
		nowEpochMillis: Long = System.currentTimeMillis(),
	): Result<AlarmData, StartAlarmSeriesHandlerError> = Result.runCatching(
		{ exception -> AlarmControllerErrorSet.Unknown(internalErrorMessage = exception.toString()) }
	) {
		val readyAlarm = alarm.copy(isReadyToUse = true)
		val validation = readyAlarm.validate()
		if (validation != AlarmDataValidationResult.Success) {
			return Result.Failure(
				AlarmControllerErrorSet.ValidationFailed(
					internalErrorMessage = "AlarmData validation failed, and res:$validation"
				)
			)
		}

		val upsertResult = alarmRepository.upsertAlarm(readyAlarm)
		val insertedAlarm = if (upsertResult == -1L) {
			readyAlarm
		} else {
			readyAlarm.copy(id = upsertResult.toInt())
		}

		val triggerTime = insertedAlarm.getNextAlarmTriggerTime(nowEpochMillis)
			?: return Result.Failure(
				AlarmControllerErrorSet.ValidationFailed(
					internalErrorMessage = "Can't get first alarm to start the series: $insertedAlarm"
				)
			)

		val scheduleFailure = scheduleOrRollback(insertedAlarm, triggerTime)
		if (scheduleFailure != null) return Result.Failure(scheduleFailure)
		insertedAlarm
	}

	private suspend fun scheduleOrRollback(
		insertedAlarm: AlarmData,
		triggerTime: Long,
	): StartAlarmSeriesHandlerError? {
		return alarmScheduler.schedule(insertedAlarm, triggerTime).fold(
			onSuccess = { null },
			onError = { failure ->
				if (failure is AlarmControllerErrorSet.ValidationFailed) {
					alarmRepository.deleteAlarm(insertedAlarm)
				}
				cancelAlarmUseCase(insertedAlarm)
				failure.toStartSeriesError()
			}
		)
	}

	private fun ScheduleAlarmError.toStartSeriesError(): StartAlarmSeriesHandlerError = when (this) {
		is AlarmControllerErrorSet.Unknown -> this
		is AlarmControllerErrorSet.ValidationFailed -> this
		is AlarmControllerErrorSet.PendingIntentNotFound -> this
		is AlarmControllerErrorSet.PendingIntentAlreadyExist -> this
	}
}
