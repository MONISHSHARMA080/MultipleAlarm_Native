package com.coolApps.MultipleAlarmClock.presentation.onboarding.components

import com.coolApps.MultipleAlarmClock.data.local.AlarmData

private const val DEFAULT_START_MINUTES = 390
private const val DEFAULT_WINDOW_MINUTES = 30
private const val DEFAULT_INTERVAL_MINUTES = 5L

data class OnboardingFlowState(
	val alarmCountBucket: Int? = null,
	val startMinutesOfDay: Int = DEFAULT_START_MINUTES,
	val windowMinutes: Int = DEFAULT_WINDOW_MINUTES,
	val intervalMinutes: Long = DEFAULT_INTERVAL_MINUTES,
	val deepSleepLevel: Int? = null,
	val saboteurIndex: Int? = null,
	val reclaimGoalIndex: Int? = null,
	val alarmHabitIndex: Int? = null,
	val savedAlarm: AlarmData? = null,
)
