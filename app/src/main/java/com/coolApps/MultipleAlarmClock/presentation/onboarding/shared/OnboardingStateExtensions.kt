package com.coolApps.MultipleAlarmClock.presentation.onboarding.shared

import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.util.Locale

private const val MINUTES_PER_DAY = 24 * 60
private const val MINUTES_PER_HOUR = 60

fun OnboardingSharedState.allCriticalPermissionsGranted(): Boolean =
	hasNotificationPermission && hasFullScreenIntentPermission && hasExactAlarmPermission

fun OnboardingSharedState.alarmCount(): Int {
	val safeInterval = intervalMinutes.coerceAtLeast(1L).toInt()
	return (windowMinutes.coerceAtLeast(0) / safeInterval) + 1
}

fun OnboardingSharedState.formattedRange(locale: Locale = Locale.getDefault()): String {
	val startTotal = (startHour * MINUTES_PER_HOUR + startMinute).coerceIn(
		minimumValue = 0,
		maximumValue = MINUTES_PER_DAY - 1,
	)
	val endTotal = (startTotal + windowMinutes) % MINUTES_PER_DAY
	val formatter = DateTimeFormatter.ofPattern("h:mm a", locale)
	val startText = formatter.format(LocalTime.of(startTotal / MINUTES_PER_HOUR, startTotal % MINUTES_PER_HOUR))
	val endText = formatter.format(LocalTime.of(endTotal / MINUTES_PER_HOUR, endTotal % MINUTES_PER_HOUR))
	return "$startText – $endText"
}

fun OnboardingSharedState.previewRingTimes(
	maxVisible: Int = 8,
	locale: Locale = Locale.getDefault(),
): List<String> {
	val safeInterval = intervalMinutes.coerceAtLeast(1L).toInt()
	val total = alarmCount().coerceAtMost(maxVisible)
	val startTotal = (startHour * MINUTES_PER_HOUR + startMinute).coerceIn(
		minimumValue = 0,
		maximumValue = MINUTES_PER_DAY - 1,
	)
	val formatter = DateTimeFormatter.ofPattern("h:mm", locale)
	return List(total) { index ->
		val mins = (startTotal + index * safeInterval) % MINUTES_PER_DAY
		formatter.format(LocalTime.of(mins / MINUTES_PER_HOUR, mins % MINUTES_PER_HOUR))
	}
}
