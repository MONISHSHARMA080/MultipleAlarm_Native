package com.coolApps.MultipleAlarmClock.presentation.onboarding.expressive

import com.coolApps.MultipleAlarmClock.data.local.AlarmData
import com.coolApps.MultipleAlarmClock.data.paywall.OfferingState
import java.time.DayOfWeek

data class ExpressiveOnboardingState(
	val alarmCountBucket: Int = 1,
	val startMinutesOfDay: Int = 390,
	val endMinutesOfDay: Int = 420,
	val intervalMinutes: Long = 5L,
	val selectedDays: Set<DayOfWeek> = setOf(
		DayOfWeek.MONDAY,
		DayOfWeek.TUESDAY,
		DayOfWeek.WEDNESDAY,
		DayOfWeek.THURSDAY,
		DayOfWeek.FRIDAY,
	),
	val isRandomSoundEnabled: Boolean = true,
	val isVolumeOverrideEnabled: Boolean = true,
	val overrideVolume: Float = 0.85f,
	val deepSleepLevel: Int = 2,
	val volumeTrapLevel: Int = 2,
	val saboteurIndex: Int = 0,
	val reclaimGoalIndex: Int = 0,
	val dismissalHabit: Int = 3,
	val soundSensitivity: Int = 3,
	val wakeRunway: Int = 2,
	val wakeMessage: String = "",
	val isArming: Boolean = false,
	val armedAlarm: AlarmData? = null,
	val offeringState: OfferingState = OfferingState.Loading,
)
