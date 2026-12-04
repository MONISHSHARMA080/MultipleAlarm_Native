package com.coolApps.MultipleAlarmClock.util
import com.coolApps.MultipleAlarmClock.presentation.MainActivity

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
import com.coolApps.MultipleAlarmClock.presentation.navigation.Screen
import com.coolApps.MultipleAlarmClock.di.ApplicationContext
import dev.zacsweers.metro.Inject
import kotlin.random.Random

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
		return when (screen) {
			is Screen.AlarmContainer -> "alarmapp://home".toUri()
			is Screen.SettingsScreen -> "alarmapp://settings".toUri()
			is Screen.AlarmEditRoute, is Screen.AlarmCreateRoute -> "alarmapp://create".toUri()
			is Screen.OnboardingScreen, is Screen.OnboardingScreen2, is Screen.OnboardingScreen3, is Screen.OnboardingScreen4, is Screen.OnboardingScreen5, is Screen.OnboardingScreenB1, is Screen.OnboardingScreenB2, is Screen.OnboardingScreenB3, is Screen.OnboardingScreenB4, is Screen.OnboardingScreenB5 -> "alarmapp://onboarding".toUri()
			is Screen.Paywall -> "alarmapp://paywall".toUri()
			is Screen.CustomerCenter -> "alarmapp://customercenter".toUri()
		}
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

	private fun createNotificationChannel(notificationChannelDetail: NotificationChannelType){
		val channel = NotificationChannel(
			 notificationChannelDetail.channelId, notificationChannelDetail.channelName,  notificationChannelDetail.importance
		).apply {
			description = notificationChannelDetail.description
		}
		notificationManager.createNotificationChannel(channel)
	}
	/** call this function when you start your app on the coroutine to create all the notification channel*/
	 fun createNotificationChannels(){
		NotificationChannelType.entries.forEach {
			createNotificationChannel(it)
		}
	}

	fun show(notification: Notification){
		notificationManager.notify(Random.nextInt(1, 100_000_000), notification)
	}

}