package com.coolApps.MultipleAlarmClock.presentation.onboarding.expressive

import java.time.DayOfWeek
import java.time.Duration
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.roundToInt

private const val MINUTES_PER_HOUR = 60
private const val MINUTES_PER_DAY = 24 * MINUTES_PER_HOUR
private const val HOURS_PER_DAY = 24L
private const val DAYS_IN_WEEK = 7L
private const val HIGH_DEEP_SLEEP_THRESHOLD = 3
private const val HIGH_VOLUME_TRAP_THRESHOLD = 3
private const val HIGH_HABIT_THRESHOLD = 3
private const val HIGH_RUNWAY_THRESHOLD = 3
private const val HIGH_ALARM_BUCKET_THRESHOLD = 2

fun ExpressiveOnboardingState.ringCount(): Int {
	val safeInterval = intervalMinutes.coerceAtLeast(1L).toInt()
	val span = (endMinutesOfDay - startMinutesOfDay).coerceAtLeast(0)
	return (span / safeInterval) + 1
}

fun ExpressiveOnboardingState.archetype(): ExpressiveArchetype = when {
	soundSensitivity >= HIGH_HABIT_THRESHOLD && volumeTrapLevel >= HIGH_VOLUME_TRAP_THRESHOLD ->
		ExpressiveArchetype.SOUND_BLIND_TANK
	dismissalHabit >= HIGH_HABIT_THRESHOLD && deepSleepLevel >= HIGH_DEEP_SLEEP_THRESHOLD ->
		ExpressiveArchetype.AUTOPILOT_ASSASSIN
	alarmCountBucket >= HIGH_ALARM_BUCKET_THRESHOLD || wakeRunway <= 1 ->
		ExpressiveArchetype.SNOOZE_NEGOTIATOR
	wakeRunway >= HIGH_RUNWAY_THRESHOLD ->
		ExpressiveArchetype.MIDNIGHT_DRIFTER
	else -> ExpressiveArchetype.SNOOZE_NEGOTIATOR
}

fun ExpressiveOnboardingState.formattedWindow(locale: Locale = Locale.getDefault()): String {
	val startText = formatMinutesOfDay(startMinutesOfDay, locale)
	val endText = formatMinutesOfDay(endMinutesOfDay, locale)
	return "$startText – $endText"
}

fun formatMinutesOfDay(
	minutesOfDay: Int,
	locale: Locale = Locale.getDefault(),
): String {
	val clamped = minutesOfDay.coerceIn(minimumValue = 0, maximumValue = MINUTES_PER_DAY - 1)
	val time = LocalTime.of(clamped / MINUTES_PER_HOUR, clamped % MINUTES_PER_HOUR)
	return DateTimeFormatter.ofPattern("h:mm a", locale).format(time)
}

fun ExpressiveOnboardingState.nextRingCountdown(
	now: ZonedDateTime = ZonedDateTime.now(),
	locale: Locale = Locale.getDefault(),
): String {
	val nextTrigger = computeNextTriggerDateTime(
		startMinutesOfDay = startMinutesOfDay,
		selectedDays = selectedDays,
		now = now,
	)
	val totalMinutes = Duration.between(now, nextTrigger).toMinutes().coerceAtLeast(0L)
	val days = totalMinutes / (HOURS_PER_DAY * MINUTES_PER_HOUR)
	val hours = (totalMinutes / MINUTES_PER_HOUR) % HOURS_PER_DAY
	val minutes = totalMinutes % MINUTES_PER_HOUR
	return when {
		days > 0L -> String.format(locale, "%dd %dh", days, hours)
		hours > 0L && minutes > 0L -> String.format(locale, "%dh %dm", hours, minutes)
		hours > 0L -> String.format(locale, "%dh", hours)
		minutes > 0L -> String.format(locale, "%dm", minutes)
		else -> "<1m"
	}
}

private fun computeNextTriggerDateTime(
	startMinutesOfDay: Int,
	selectedDays: Set<DayOfWeek>,
	now: ZonedDateTime,
): ZonedDateTime {
	val clamped = startMinutesOfDay.coerceIn(minimumValue = 0, maximumValue = MINUTES_PER_DAY - 1)
	val targetTime = LocalTime.of(clamped / MINUTES_PER_HOUR, clamped % MINUTES_PER_HOUR)
	val zone = now.zone
	val today: LocalDate = now.toLocalDate()
	for (offset in 0L..DAYS_IN_WEEK) {
		val candidateDate = today.plusDays(offset)
		val isMatchingDay = selectedDays.isEmpty() || selectedDays.contains(candidateDate.dayOfWeek)
		if (isMatchingDay) {
			val candidate = ZonedDateTime.of(candidateDate, targetTime, zone)
			if (candidate.isAfter(now)) {
				return candidate
			}
		}
	}
	return ZonedDateTime.of(today.plusDays(1L), targetTime, zone)
}

const val MIN_WAKE_MINUTES = 300
const val MAX_WAKE_MINUTES = 600
const val MIN_WAKE_WINDOW_MINUTES = 15
private const val WAKE_SPAN_MINUTES = (MAX_WAKE_MINUTES - MIN_WAKE_MINUTES).toFloat()
private const val MINUTE_SNAP_STEP = 5

fun snapWakeFractionToMinutes(fraction: Float): Int {
	val rawMinutes = MIN_WAKE_MINUTES + fraction * WAKE_SPAN_MINUTES
	return (rawMinutes / MINUTE_SNAP_STEP).roundToInt() * MINUTE_SNAP_STEP
}
