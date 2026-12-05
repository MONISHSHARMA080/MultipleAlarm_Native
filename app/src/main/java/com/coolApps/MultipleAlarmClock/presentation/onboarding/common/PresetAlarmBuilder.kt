package com.coolApps.MultipleAlarmClock.presentation.onboarding.common

import com.coolApps.MultipleAlarmClock.data.local.AlarmData
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.time.ZonedDateTime

private const val MINUTES_PER_HOUR = 60
private const val MINUTES_PER_DAY = 24 * MINUTES_PER_HOUR
private const val MIN_WINDOW_MINUTES = 10
private const val MILLIS_PER_MINUTE = 60_000L

fun buildPresetAlarmData(
	startHour: Int,
	startMinute: Int,
	windowMinutes: Int,
	intervalMinutes: Long,
	message: String = "",
	nowEpochMillis: Long = System.currentTimeMillis(),
): AlarmData {
	val safeHour = startHour.coerceIn(minimumValue = 0, maximumValue = 23)
	val safeMinute = startMinute.coerceIn(minimumValue = 0, maximumValue = 59)
	return buildPresetAlarmDataFromMinutes(
		startMinutesOfDay = safeHour * MINUTES_PER_HOUR + safeMinute,
		windowMinutes = windowMinutes,
		intervalMinutes = intervalMinutes,
		message = message,
		nowEpochMillis = nowEpochMillis,
	)
}

fun buildPresetAlarmDataFromMinutes(
	startMinutesOfDay: Int,
	windowMinutes: Int,
	intervalMinutes: Long,
	message: String = "",
	nowEpochMillis: Long = System.currentTimeMillis(),
): AlarmData {
	val zone = ZoneId.systemDefault()
	val today = LocalDate.now(zone)
	val clampedStart = startMinutesOfDay.coerceIn(minimumValue = 0, maximumValue = MINUTES_PER_DAY - 1)
	val safeWindow = windowMinutes.coerceAtLeast(MIN_WINDOW_MINUTES)
	val startMillis = ZonedDateTime.of(
		today,
		LocalTime.of(clampedStart / MINUTES_PER_HOUR, clampedStart % MINUTES_PER_HOUR),
		zone,
	).toInstant().toEpochMilli()
	val endMillis = startMillis + safeWindow * MILLIS_PER_MINUTE

	val baseAlarm = AlarmData(
		startTime = startMillis,
		endTime = endMillis,
		message = message,
		frequencyInMin = intervalMinutes.coerceAtLeast(1L),
		sound = null,
		isReadyToUse = true,
		repeatDays = null,
		alarmVolume = null,
	)
	val rolled = baseAlarm.rollOverIfTimeIntervalPassed(nowEpochMillis)
	return if (rolled.getNextAlarmTriggerTime(nowEpochMillis) == null) {
		rolled.rollOverIfTimeIntervalPassed(nowEpochMillis = rolled.endTime + 1L)
	} else {
		rolled
	}
}
