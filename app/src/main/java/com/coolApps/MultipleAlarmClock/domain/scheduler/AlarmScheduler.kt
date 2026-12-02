package com.coolApps.MultipleAlarmClock.domain.scheduler

import com.coolApps.MultipleAlarmClock.data.local.AlarmData
import com.coolApps.MultipleAlarmClock.domain.model.CancelAlarmError
import com.coolApps.MultipleAlarmClock.domain.model.ScheduleAlarmError
import com.coolApps.MultipleAlarmClock.util.Result

interface AlarmScheduler {
	fun schedule(alarm: AlarmData, triggerTimeMillis: Long): Result<Unit, ScheduleAlarmError>
	fun cancel(alarm: AlarmData): Result<Unit, CancelAlarmError>
}
