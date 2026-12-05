package com.coolApps.MultipleAlarmClock.util

import androidx.annotation.StringRes
import com.coolApps.MultipleAlarmClock.R
import java.time.Instant
import java.time.LocalTime
import java.time.ZoneId

data class OfflineNotificationContent(
	val id: Int,
	@StringRes val titleRes: Int,
	@StringRes val messageRes: Int,
) {
	override fun toString(): String {
		return "OfflineNotificationContent(id=$id, titleRes=$titleRes, messageRes=$messageRes)"
	}
}

sealed class OfflineNotificationTimeSlot(
	val slotName: String,
	val defaultHour: Int,
	val defaultMinute: Int,
	val notifications: List<OfflineNotificationContent>,
) {
	data object Morning : OfflineNotificationTimeSlot(
		slotName = "morning",
		defaultHour = DEFAULT_MORNING_HOUR,
		defaultMinute = DEFAULT_MORNING_MINUTE,
		notifications = listOf(
			OfflineNotificationContent(NOTIFICATION_ID_FIRST, R.string.offline_notification_morning_title_1, R.string.offline_notification_morning_msg_1),
			OfflineNotificationContent(NOTIFICATION_ID_SECOND, R.string.offline_notification_morning_title_2, R.string.offline_notification_morning_msg_2),
			OfflineNotificationContent(NOTIFICATION_ID_THIRD, R.string.offline_notification_morning_title_3, R.string.offline_notification_morning_msg_3),
			OfflineNotificationContent(NOTIFICATION_ID_FOURTH, R.string.offline_notification_morning_title_4, R.string.offline_notification_morning_msg_4),
		),
	)

	data object Evening : OfflineNotificationTimeSlot(
		slotName = "evening",
		defaultHour = DEFAULT_EVENING_HOUR,
		defaultMinute = DEFAULT_EVENING_MINUTE,
		notifications = listOf(
			OfflineNotificationContent(NOTIFICATION_ID_FIRST, R.string.offline_notification_evening_title_1, R.string.offline_notification_evening_msg_1),
			OfflineNotificationContent(NOTIFICATION_ID_SECOND, R.string.offline_notification_evening_title_2, R.string.offline_notification_evening_msg_2),
			OfflineNotificationContent(NOTIFICATION_ID_THIRD, R.string.offline_notification_evening_title_5, R.string.offline_notification_evening_msg_5),
		),
	)

	data object Night : OfflineNotificationTimeSlot(
		slotName = "night",
		defaultHour = DEFAULT_NIGHT_HOUR,
		defaultMinute = DEFAULT_NIGHT_MINUTE,
		notifications = listOf(
			OfflineNotificationContent(NOTIFICATION_ID_FIRST, R.string.offline_notification_night_title_1, R.string.offline_notification_night_msg_1),
			OfflineNotificationContent(NOTIFICATION_ID_SECOND, R.string.offline_notification_night_title_2, R.string.offline_notification_night_msg_2),
		),
	)

	override fun toString(): String {
		return "OfflineNotificationTimeSlot(slotName='$slotName', defaultHour=$defaultHour, defaultMinute=$defaultMinute, notifications=$notifications)"
	}

	fun getRandomNotification(): OfflineNotificationContent {
		return notifications.random()
	}

	fun getNotificationById(id: Int): OfflineNotificationContent {
		return notifications.firstOrNull { it.id == id } ?: notifications.random()
	}

	fun calculateNextTriggerTime(fromMillis: Long = System.currentTimeMillis()): Long {
		val zone = ZoneId.systemDefault()
		val fromInstant = Instant.ofEpochMilli(fromMillis)
		var target = fromInstant.atZone(zone).with(LocalTime.of(defaultHour, defaultMinute))
		if (!target.toInstant().isAfter(fromInstant)) {
			target = target.plusDays(1)
		}
		return target.toInstant().toEpochMilli()
	}

	companion object {
		const val DEFAULT_MORNING_HOUR = 8
		const val DEFAULT_MORNING_MINUTE = 0

		const val DEFAULT_EVENING_HOUR = 18
		const val DEFAULT_EVENING_MINUTE = 0

		const val DEFAULT_NIGHT_HOUR = 21
		const val DEFAULT_NIGHT_MINUTE = 0

		private const val NOTIFICATION_ID_FIRST = 1
		private const val NOTIFICATION_ID_SECOND = 2
		private const val NOTIFICATION_ID_THIRD = 3
		private const val NOTIFICATION_ID_FOURTH = 4

		private const val SLOT_LOOKAHEAD_HOURS = 4
		private const val HOURS_IN_DAY = 24
		private const val MORNING_START_HOUR = 5
		private const val MORNING_END_HOUR = 11
		private const val EVENING_START_HOUR = 12
		private const val EVENING_END_HOUR = 19

		fun fromSlotName(name: String?): OfflineNotificationTimeSlot {
			return when (name?.lowercase()) {
				"morning" -> Morning
				"evening" -> Evening
				"night" -> Night
				else -> getAppropriateSlotForCurrentTime()
			}
		}

		fun getAppropriateSlotForCurrentTime(nowMillis: Long = System.currentTimeMillis()): OfflineNotificationTimeSlot {
			val currentHour = Instant.ofEpochMilli(nowMillis).atZone(ZoneId.systemDefault()).hour
			val targetHour = (currentHour + SLOT_LOOKAHEAD_HOURS) % HOURS_IN_DAY
			return when (targetHour) {
				in MORNING_START_HOUR..MORNING_END_HOUR -> Morning
				in EVENING_START_HOUR..EVENING_END_HOUR -> Evening
				else -> Night
			}
		}
	}
}
