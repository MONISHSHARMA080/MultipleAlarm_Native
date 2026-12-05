package com.coolApps.MultipleAlarmClock.presentation.onboarding.v1

enum class WakeUpPreset(val hour: Int, val minute: Int) {
	SIX_AM(hour = 6, minute = 0),
	SIX_THIRTY_AM(hour = 6, minute = 30),
	SEVEN_AM(hour = 7, minute = 0),
	SEVEN_THIRTY_AM(hour = 7, minute = 30),
	EIGHT_AM(hour = 8, minute = 0),
}
