package com.coolApps.MultipleAlarmClock.util

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import androidx.core.net.toUri
import com.coolApps.MultipleAlarmClock.R
import com.coolApps.MultipleAlarmClock.di.ApplicationContext
import com.coolApps.MultipleAlarmClock.presentation.MainActivity
import com.coolApps.MultipleAlarmClock.presentation.navigation.Screen
import dev.zacsweers.metro.Inject
import kotlin.random.Random

private val SCREEN_DEEP_LINKS: Map<Screen, String> = mapOf(
	Screen.AlarmContainer to "alarmapp://home",
	Screen.SettingsScreen to "alarmapp://settings",
	Screen.AlarmCreateRoute to "alarmapp://create",
	Screen.OnboardingScreen to "alarmapp://onboarding/a1",
	Screen.OnboardingScreen2 to "alarmapp://onboarding/a2",
	Screen.OnboardingScreen3 to "alarmapp://onboarding/a3",
	Screen.OnboardingScreen4 to "alarmapp://onboarding/a4",
	Screen.OnboardingScreen5 to "alarmapp://onboarding/a5",
	Screen.OnboardingScreenB1 to "alarmapp://onboarding/v1",
	Screen.OnboardingScreenB2 to "alarmapp://onboarding/v2",
	Screen.OnboardingScreenB3 to "alarmapp://onboarding/v3",
	Screen.OnboardingScreenB4 to "alarmapp://onboarding/v4",
	Screen.OnboardingScreenB5 to "alarmapp://onboarding/v5",
	Screen.Paywall to "alarmapp://paywall",
	Screen.CustomerCenter to "alarmapp://customercenter",
)

enum class NotificationChannelType(
		val channelId: String,
		val channelName: String,
		val importance: Int,
		val description: String
) {
	AlarmNotification(
		channelId = "alarm_channel",
		channelName = "Alarms",
		importance = NotificationManager.IMPORTANCE_HIGH,
		description = "Alarm notification channel"
	),
	ErrorChannel(
		channelId = "reminder_channel",
		channelName = "Reminders",
		importance = NotificationManager.IMPORTANCE_HIGH,
		description = "Alarm error channel"
	),
	GeneralNotification(
		channelId = "general_channel",
		channelName = "General",
		importance = NotificationManager.IMPORTANCE_DEFAULT,
		description = "General app notification channel"
	),
	PushNotification(
		channelId = "push_notification",
		channelName = "General",
		importance = NotificationManager.IMPORTANCE_DEFAULT,
		description = "Updates related to the app"
	),
	Engagement(
		channelId = "engagement_channel",
		channelName = "Reminders",
		importance = NotificationManager.IMPORTANCE_DEFAULT,
		description = "Re-engagement reminders when you haven't used alarms recently"
	);
}

@Inject
class NotificationHandler(@ApplicationContext val context: Context) {

	private var notificationManager: NotificationManager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

	fun build(
		notificationChannel: NotificationChannelType,
		notificationTitle: String,
		notificationText: String,
		targetScreen: Screen = Screen.AlarmContainer,
	): Notification {
		val deepLinkUri = getDeepLinkUriForScreen(targetScreen)
		val contentIntent = createPendingIntent(deepLinkUri)

		val largeIconBitmap = BitmapFactory.decodeResource(context.resources, R.mipmap.app_icon)

		return NotificationCompat.Builder(context, notificationChannel.channelId)
			.setSmallIcon(R.drawable.ic_notification)
			.setLargeIcon(largeIconBitmap)
			.setColor(ContextCompat.getColor(context, R.color.notification_accent))
			.setContentTitle(notificationTitle)
			.setContentText(notificationText)
			.setPriority(NotificationCompat.PRIORITY_DEFAULT)
			.setAutoCancel(true)
			.setContentIntent(contentIntent)
			.build()
	}

	private fun getDeepLinkUriForScreen(screen: Screen): Uri {
		val uriString = if (screen is Screen.AlarmEditRoute) {
			"alarmapp://create"
		} else {
			SCREEN_DEEP_LINKS[screen] ?: "alarmapp://home"
		}
		return uriString.toUri()
	}

	private fun createPendingIntent(uri: Uri): PendingIntent {
		val intent = Intent(Intent.ACTION_VIEW, uri, context, MainActivity::class.java).apply {
			flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
		}

		return PendingIntent.getActivity(
			context,
			uri.hashCode(),
			intent,
			PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
		)
	}

	private fun createNotificationChannel(notificationChannelDetail: NotificationChannelType) {
		val channel = NotificationChannel(
			notificationChannelDetail.channelId, notificationChannelDetail.channelName, notificationChannelDetail.importance
		).apply {
			description = notificationChannelDetail.description
		}
		notificationManager.createNotificationChannel(channel)
	}

	/** call this function when you start your app on the coroutine to create all the notification channel*/
	fun createNotificationChannels() {
		NotificationChannelType.entries.forEach {
			createNotificationChannel(it)
		}
	}

	fun show(notification: Notification) {
		notificationManager.notify(Random.nextInt(1, 100_000_000), notification)
	}
}
