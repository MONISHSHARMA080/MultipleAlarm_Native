package com.coolApps.MultipleAlarmClock.domain.mission

data class AccelSample(
	val x: Float,
	val y: Float,
	val z: Float,
	val timestampMs: Long,
)
