package com.coolApps.MultipleAlarmClock.presentation.onboarding.shared

import com.coolApps.MultipleAlarmClock.data.local.AlarmData

data class OnboardingSharedState(
	val startHour: Int = 7,
	val startMinute: Int = 0,
	val windowMinutes: Int = 30,
	val intervalMinutes: Long = 5L,
	val alarmCountBucket: Int? = null,
	val selectedTrap: MorningTrap? = null,
	val savedAlarm: AlarmData? = null,
	val hasNotificationPermission: Boolean = false,
	val hasFullScreenIntentPermission: Boolean = false,
	val hasExactAlarmPermission: Boolean = false,
	val isOnboardingFinished: Boolean = false,
)
