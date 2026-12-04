package com.coolApps.MultipleAlarmClock.presentation.onboarding.shared

import java.time.DayOfWeek

val DEFAULT_WEEKDAY_REPEAT: Set<DayOfWeek> = setOf(
	DayOfWeek.MONDAY,
	DayOfWeek.TUESDAY,
	DayOfWeek.WEDNESDAY,
	DayOfWeek.THURSDAY,
	DayOfWeek.FRIDAY,
)

data class OnboardingSharedState(
	val startHour: Int = 6,
	val startMinute: Int = 30,
	val windowMinutes: Int = 30,
	val intervalMinutes: Long = 3L,
	val repeatDays: Set<DayOfWeek> = DEFAULT_WEEKDAY_REPEAT,
	val wakeUpMessage: String = "",
	val snoozeScore: Float = 0.5f,
	val brainFogScore: Float = 0.5f,
	val selectedTraps: Set<MorningTrap> = emptySet(),
	val primaryTrap: MorningTrap = MorningTrap.AUTO_PILOT_SNOOZE,
	val mascotTone: MascotTone = MascotTone.COACH,
	val manualAlarmCountLabel: String = "3–5",
	val hasNotificationPermission: Boolean = false,
	val hasFullScreenIntentPermission: Boolean = false,
	val hasExactAlarmPermission: Boolean = false,
	val isSavingAlarm: Boolean = false,
	val isAlarmSaved: Boolean = false,
	val isOnboardingFinished: Boolean = false,
	val selectedSoundVibeIndex: Int = 0,
	val isRandomizeSounds: Boolean = true,
)
