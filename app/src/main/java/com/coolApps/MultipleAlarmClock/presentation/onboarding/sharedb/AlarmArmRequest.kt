package com.coolApps.MultipleAlarmClock.presentation.onboarding.sharedb

import java.time.DayOfWeek

data class AlarmArmRequest(
	val variant: String,
	val startTotalMin: Int,
	val endTotalMin: Int,
	val intervalMin: Int,
	val repeatDays: Set<DayOfWeek>,
	val message: String,
	val isRandomSound: Boolean,
	val volumeOverride: Float?,
)
