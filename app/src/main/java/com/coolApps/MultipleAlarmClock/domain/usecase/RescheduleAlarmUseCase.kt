package com.coolApps.MultipleAlarmClock.domain.usecase

import com.coolApps.MultipleAlarmClock.data.local.AlarmData
import com.coolApps.MultipleAlarmClock.data.local.AlarmDataValidationResult
import com.coolApps.MultipleAlarmClock.di.IoDispatcher
import com.coolApps.MultipleAlarmClock.domain.model.AlarmControllerErrorSet
import com.coolApps.MultipleAlarmClock.domain.model.ResetAlarmError
import com.coolApps.MultipleAlarmClock.domain.model.ScheduleAlarmError
import com.coolApps.MultipleAlarmClock.domain.repository.AlarmRepository
import com.coolApps.MultipleAlarmClock.domain.scheduler.AlarmScheduler
import com.coolApps.MultipleAlarmClock.util.Result
import dev.zacsweers.metro.Inject
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope

@Inject
class RescheduleAlarmUseCase(
	private val alarmRepository: AlarmRepository,
	private val alarmScheduler: AlarmScheduler,
	@IoDispatcher private val ioDispatcher: CoroutineDispatcher,
) {
	suspend operator fun invoke(
		alarm: AlarmData,
		nowEpochMillis: Long = System.currentTimeMillis(),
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

		val validationResult = newAlarm.validate()
		if (validationResult != AlarmDataValidationResult.Success) {
			return Result.Failure(
				AlarmControllerErrorSet.ValidationFailed(
					internalErrorMessage = validationResult.errorMessage()
				)
			)
		}

		val scheduleFailure = updateAndSchedule(newAlarm, newTriggerTime)
		if (scheduleFailure != null) return Result.Failure(scheduleFailure)
	}

	private suspend fun updateAndSchedule(
		newAlarm: AlarmData,
		newTriggerTime: Long,
	): ResetAlarmError? = coroutineScope {
		val updateJob = async(ioDispatcher) { alarmRepository.updateAlarm(newAlarm) }
		alarmScheduler.schedule(newAlarm, newTriggerTime).fold(
			onSuccess = {
				updateJob.await()
				null
			},
			onError = { failure ->
				updateJob.cancel()
				alarmRepository.updateAlarm(newAlarm.copy(isReadyToUse = false))
				alarmScheduler.cancel(newAlarm)
				failure.toResetAlarmError()
			}
		)
	}

	private fun ScheduleAlarmError.toResetAlarmError(): ResetAlarmError = when (this) {
		is AlarmControllerErrorSet.Unknown -> this
		is AlarmControllerErrorSet.ValidationFailed -> this
		is AlarmControllerErrorSet.PendingIntentNotFound -> this
		is AlarmControllerErrorSet.PendingIntentAlreadyExist -> this
	}
}
