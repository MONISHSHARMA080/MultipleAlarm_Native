package com.coolApps.MultipleAlarmClock.data.sensor

import com.coolApps.MultipleAlarmClock.domain.mission.AccelSample
import kotlinx.coroutines.flow.Flow

fun interface ShakeSensorSource {
	fun accelerometerSamples(): Flow<AccelSample>?
}
