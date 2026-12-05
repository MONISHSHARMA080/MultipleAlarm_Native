package com.coolApps.MultipleAlarmClock

import com.coolApps.MultipleAlarmClock.data.local.AlarmData
import com.coolApps.MultipleAlarmClock.data.local.RepeatDays
import com.coolApps.MultipleAlarmClock.domain.model.AlarmControllerErrorSet
import com.coolApps.MultipleAlarmClock.domain.model.CancelAlarmError
import com.coolApps.MultipleAlarmClock.domain.model.ScheduleAlarmError
import com.coolApps.MultipleAlarmClock.domain.scheduler.AlarmScheduler
import com.coolApps.MultipleAlarmClock.domain.usecase.RescheduleAlarmUseCase
import com.coolApps.MultipleAlarmClock.domain.usecase.ScheduleNextAlarmInSeriesUseCase
import com.coolApps.MultipleAlarmClock.util.Result
import com.google.common.truth.Truth.assertThat
import kotlinx.coroutines.test.runTest
import org.junit.Test
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.time.ZonedDateTime

class AlarmSchedulingRegressionTest {

	private class RecordingAlarmScheduler(
		private val scheduleResult: Result<Unit, ScheduleAlarmError> = Result.Success(Unit),
	) : AlarmScheduler {
		val scheduled = mutableListOf<Pair<AlarmData, Long>>()
		val cancelled = mutableListOf<AlarmData>()

		override fun schedule(alarm: AlarmData, triggerTimeMillis: Long): Result<Unit, ScheduleAlarmError> {
			scheduled.add(alarm to triggerTimeMillis)
			return scheduleResult
		}

		override fun cancel(alarm: AlarmData): Result<Unit, CancelAlarmError> {
			cancelled.add(alarm)
			return Result.Success(Unit)
		}
	}

	private fun epochMillis(date: LocalDate, hour: Int, minute: Int): Long {
		return ZonedDateTime.of(date, LocalTime.of(hour, minute), ZoneId.systemDefault())
			.toInstant()
			.toEpochMilli()
	}

	@Test
	fun scheduleNextAlarmInSeries_doesNotResurrectDisabledAlarm() = runTest {
		val repo = FakeAlarmRepository()
		val scheduler = RecordingAlarmScheduler()
		val useCase = ScheduleNextAlarmInSeriesUseCase(repo, scheduler)

		val tomorrow = LocalDate.now().plusDays(1)
		val startMillis = epochMillis(tomorrow, 8, 0)
		val endMillis = epochMillis(tomorrow, 9, 0)
		val savedId = repo.saveAlarm(
			AlarmData(
				startTime = startMillis,
				endTime = endMillis,
				message = "Disabled alarm",
				frequencyInMin = 15,
				sound = null,
				isReadyToUse = false,
				repeatDays = RepeatDays.of(setOf(tomorrow.dayOfWeek)),
			),
		).toInt()

		val result = useCase(
			alarmId = savedId,
			alarmTriggerTime = startMillis,
			nowEpochMillis = startMillis,
		)

		assertThat(result).isEqualTo(Result.Success(Unit))
		assertThat(scheduler.scheduled).isEmpty()
		assertThat(repo.getAlarmById(savedId)?.isReadyToUse).isFalse()
	}

	@Test
	fun scheduleNextAlarmInSeries_delayedTriggerSkipsPastTicks() = runTest {
		val repo = FakeAlarmRepository()
		val scheduler = RecordingAlarmScheduler()
		val useCase = ScheduleNextAlarmInSeriesUseCase(repo, scheduler)

		val tomorrow = LocalDate.now().plusDays(1)
		val startMillis = epochMillis(tomorrow, 8, 0)
		val endMillis = epochMillis(tomorrow, 9, 0)
		val delayedNowMillis = epochMillis(tomorrow, 8, 35)
		val expectedNextMillis = epochMillis(tomorrow, 8, 45)
		val savedId = repo.saveAlarm(
			AlarmData(
				startTime = startMillis,
				endTime = endMillis,
				message = "Delayed alarm",
				frequencyInMin = 15,
				sound = null,
				isReadyToUse = true,
			),
		).toInt()

		val result = useCase(
			alarmId = savedId,
			alarmTriggerTime = startMillis,
			nowEpochMillis = delayedNowMillis,
		)

		assertThat(result).isEqualTo(Result.Success(Unit))
		assertThat(scheduler.scheduled).hasSize(1)
		assertThat(scheduler.scheduled.first().second).isEqualTo(expectedNextMillis)
	}

	@Test
	fun rollOverIfTimeIntervalPassed_rollsOverInTailWindowWhenNoTicksRemain() {
		val tomorrow = LocalDate.now().plusDays(1)
		val startMillis = epochMillis(tomorrow, 8, 0)
		val endMillis = epochMillis(tomorrow, 9, 0)
		val tailNowMillis = epochMillis(tomorrow, 8, 45)
		val alarm = AlarmData(
			startTime = startMillis,
			endTime = endMillis,
			message = "Tail window",
			frequencyInMin = 40,
			sound = null,
			isReadyToUse = true,
		)

		assertThat(alarm.getNextAlarmTriggerTime(tailNowMillis)).isNull()

		val rolled = alarm.rollOverIfTimeIntervalPassed(tailNowMillis)
		val expectedDay = tomorrow.plusDays(1)
		assertThat(rolled.startTime).isEqualTo(epochMillis(expectedDay, 8, 0))
		assertThat(rolled.endTime).isEqualTo(epochMillis(expectedDay, 9, 0))
		assertThat(rolled.getNextAlarmTriggerTime(tailNowMillis)).isEqualTo(rolled.startTime)
	}

	@Test
	fun repeatDaysWithout_returnsNullWhenRemovingLastDay() {
		val singleDay = RepeatDays.of(setOf(DayOfWeek.MONDAY))
		assertThat(singleDay).isNotNull()
		assertThat(singleDay?.without(DayOfWeek.MONDAY)).isNull()

		val twoDays = RepeatDays.of(setOf(DayOfWeek.MONDAY, DayOfWeek.WEDNESDAY))
		val remaining = twoDays?.without(DayOfWeek.MONDAY)
		assertThat(remaining).isNotNull()
		assertThat(remaining?.toSet()).containsExactly(DayOfWeek.WEDNESDAY)
	}

	@Test
	fun rescheduleAlarm_preservesEnabledFlagWhenDisableOnFailureIsFalse() = runTest {
		val repo = FakeAlarmRepository()
		val failure = AlarmControllerErrorSet.PendingIntentNotFound(internalErrorMessage = "transient failure")
		val scheduler = RecordingAlarmScheduler(scheduleResult = Result.Failure(failure))
		val useCase = RescheduleAlarmUseCase(repo, scheduler)

		val tomorrow = LocalDate.now().plusDays(1)
		val startMillis = epochMillis(tomorrow, 8, 0)
		val endMillis = epochMillis(tomorrow, 9, 0)
		val savedId = repo.saveAlarm(
			AlarmData(
				startTime = startMillis,
				endTime = endMillis,
				message = "Boot alarm",
				frequencyInMin = 15,
				sound = null,
				isReadyToUse = true,
			),
		).toInt()
		val storedAlarm = checkNotNull(repo.getAlarmById(savedId))

		val retryResult = useCase(
			alarm = storedAlarm,
			nowEpochMillis = startMillis - 60_000L,
			disableOnFailure = false,
		)
		assertThat(retryResult).isEqualTo(Result.Failure(failure))
		assertThat(repo.getAlarmById(savedId)?.isReadyToUse).isTrue()

		val finalResult = useCase(
			alarm = storedAlarm,
			nowEpochMillis = startMillis - 60_000L,
			disableOnFailure = true,
		)
		assertThat(finalResult).isEqualTo(Result.Failure(failure))
		assertThat(repo.getAlarmById(savedId)?.isReadyToUse).isFalse()
	}
}
