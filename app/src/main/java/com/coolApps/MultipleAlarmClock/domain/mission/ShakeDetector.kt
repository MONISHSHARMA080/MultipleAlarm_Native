package com.coolApps.MultipleAlarmClock.domain.mission

import kotlin.math.sqrt

private const val GRAVITY_EARTH = 9.80665f
private const val DEFAULT_SHAKE_THRESHOLD_G = 2.2f
private const val DEFAULT_SHAKE_DEBOUNCE_MS = 300L

class ShakeDetector(
	private val thresholdG: Float = DEFAULT_SHAKE_THRESHOLD_G,
	private val debounceMs: Long = DEFAULT_SHAKE_DEBOUNCE_MS,
) {
	private var lastShakeTimestampMs: Long = Long.MIN_VALUE

	fun onSample(sample: AccelSample): Boolean {
		val gForce = sqrt(sample.x * sample.x + sample.y * sample.y + sample.z * sample.z) / GRAVITY_EARTH
		if (gForce < thresholdG) return false
		if (lastShakeTimestampMs != Long.MIN_VALUE && sample.timestampMs - lastShakeTimestampMs < debounceMs) {
			return false
		}
		lastShakeTimestampMs = sample.timestampMs
		return true
	}
}
