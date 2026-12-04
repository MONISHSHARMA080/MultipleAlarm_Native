package com.coolApps.MultipleAlarmClock.presentation.onboarding.shared

import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.util.Locale

private const val DEEP_SLEEPER_THRESHOLD = 0.8f
private const val BRAIN_FOG_THRESHOLD = 0.75f
private const val GENTLE_THRESHOLD = 0.3f
private const val TIME_PATTERN = "h:mm a"

fun OnboardingSharedState.startTime(): LocalTime = LocalTime.of(startHour, startMinute)

fun OnboardingSharedState.endTime(): LocalTime = startTime().plusMinutes(windowMinutes.toLong())

fun OnboardingSharedState.alarmCount(): Int {
	val safeInterval = intervalMinutes.coerceAtLeast(1L)
	return ((windowMinutes.toLong() / safeInterval).toInt() + 1).coerceAtLeast(1)
}

fun OnboardingSharedState.archetype(): SleeperArchetype {
	val activeTrap = selectedTraps.firstOrNull() ?: primaryTrap
	return when {
		activeTrap == MorningTrap.SLEEP_THROUGH || snoozeScore >= DEEP_SLEEPER_THRESHOLD ->
			SleeperArchetype.DEEP_SEA_DIVER
		activeTrap == MorningTrap.ADHD_TIME_BLINDNESS || brainFogScore >= BRAIN_FOG_THRESHOLD ->
			SleeperArchetype.TIME_BLIND_SPRINTER
		activeTrap == MorningTrap.GENTLE_RAMP -> SleeperArchetype.GENTLE_RISER
		snoozeScore <= GENTLE_THRESHOLD && brainFogScore <= GENTLE_THRESHOLD ->
			SleeperArchetype.GENTLE_RISER
		else -> SleeperArchetype.SNOOZE_NEGOTIATOR
	}
}

fun OnboardingSharedState.formattedRange(locale: Locale = Locale.getDefault()): String {
	val formatter = DateTimeFormatter.ofPattern(TIME_PATTERN, locale)
	return "${startTime().format(formatter)} → ${endTime().format(formatter)}"
}

fun OnboardingSharedState.previewRingTimes(
	maxVisible: Int,
	locale: Locale = Locale.getDefault(),
): List<String> {
	val formatter = DateTimeFormatter.ofPattern(TIME_PATTERN, locale)
	val count = alarmCount().coerceAtMost(maxVisible)
	val start = startTime()
	return List(count) { index ->
		start.plusMinutes(index * intervalMinutes).format(formatter)
	}
}
