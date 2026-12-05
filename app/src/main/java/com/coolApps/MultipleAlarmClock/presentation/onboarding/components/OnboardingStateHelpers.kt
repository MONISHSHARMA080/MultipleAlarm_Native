package com.coolApps.MultipleAlarmClock.presentation.onboarding.components

import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.util.Locale

private const val MINUTES_PER_HOUR = 60
private const val MINUTES_PER_DAY = 24 * MINUTES_PER_HOUR

fun OnboardingFlowState.startHour(): Int =
	startMinutesOfDay.coerceIn(minimumValue = 0, maximumValue = MINUTES_PER_DAY - 1) / MINUTES_PER_HOUR

fun OnboardingFlowState.startMinute(): Int =
	startMinutesOfDay.coerceIn(minimumValue = 0, maximumValue = MINUTES_PER_DAY - 1) % MINUTES_PER_HOUR

fun formatMinutesOfDay(
	minutesOfDay: Int,
	locale: Locale = Locale.getDefault(),
): String {
	val clamped = minutesOfDay.coerceIn(minimumValue = 0, maximumValue = MINUTES_PER_DAY - 1)
	val time = LocalTime.of(clamped / MINUTES_PER_HOUR, clamped % MINUTES_PER_HOUR)
	return DateTimeFormatter.ofPattern("h:mm a", locale).format(time)
}
