package com.coolApps.MultipleAlarmClock.presentation.trigger

import android.os.Parcelable
import androidx.annotation.Keep
import kotlinx.parcelize.Parcelize

@Keep
@Parcelize
data class AlarmActivityIntentData(
		val alarmIdInDb: Int,
		val startTimeForDb: Long,
		val alarmTriggerTime: Long,
		val endTime: Long,
		val message: String,
		val ringDurationInMin: Long = 2,
		val hasMission: Boolean = false,
) : Parcelable {
	override fun toString(): String {
		return "AlarmActivityIntentData: alarmIdInDb=$alarmIdInDb, startTimeForDb=$startTimeForDb, alarmTriggerTime=$alarmTriggerTime, endTime=$endTime, message:$message, ringDurationInMin:$ringDurationInMin, hasMission:$hasMission"
	}
}