package com.coolApps.MultipleAlarmClock.receiver

import android.app.ForegroundServiceStartNotAllowedException
import android.app.Notification
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.graphics.BitmapFactory
import android.media.RingtoneManager
import android.net.Uri
import android.os.Build
import android.util.Log
import androidx.core.app.NotificationCompat
import androidx.core.app.ServiceCompat
import androidx.core.content.ContextCompat
import androidx.core.content.IntentCompat
import androidx.core.net.toUri
import com.coolApps.MultipleAlarmClock.R
import com.coolApps.MultipleAlarmClock.di.IoDispatcher
import com.coolApps.MultipleAlarmClock.di.MainDispatcher
import com.coolApps.MultipleAlarmClock.domain.repository.AlarmRepository
import com.coolApps.MultipleAlarmClock.presentation.trigger.AlarmActivity
import com.coolApps.MultipleAlarmClock.presentation.trigger.AlarmActivityIntentData
import com.coolApps.MultipleAlarmClock.util.Analytics
import com.coolApps.MultipleAlarmClock.util.NotificationChannelType
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.ContributesIntoMap
import dev.zacsweers.metro.Inject
import dev.zacsweers.metrox.android.ServiceKey
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.random.Random

@Inject
@ContributesIntoMap(AppScope::class)
@ServiceKey
class AlarmService(
	private val analytics: Analytics,
	private val playAlarm: PlayAlarm,
	private val alarmRepository: AlarmRepository,
	@IoDispatcher ioDispatcher: CoroutineDispatcher,
	@MainDispatcher private val mainDispatcher: CoroutineDispatcher,
) : Service() {
	companion object {
		const val ACTION_START_ALARM = "ACTION_START_ALARM"
		const val ACTION_DISMISS_ALARM = "ACTION_DISMISS_ALARM"
		private const val TAG = "AlarmService"
		private const val FALLBACK_NOTIFICATION_ID = 1001
		private const val INITIAL_INTENT_MAP_CAPACITY = 20
	}

	val intentHashMap: LinkedHashMap<Int, Intent> = LinkedHashMap(INITIAL_INTENT_MAP_CAPACITY)
	private val coroutineScope = CoroutineScope(SupervisorJob() + ioDispatcher)
	private var playbackJob: Job? = null

	override fun onBind(intent: Intent?) = null

	override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
		super.onStartCommand(intent, flags, startId)
		Log.d(TAG, "onStartCommand: intent=$intent")
		if (intent == null) {
			analytics.captureEvent(
				"error occurred",
				mapOf("error" to "intent was null in AlarmService"),
			)
			stopSelf()
			return START_NOT_STICKY
		}
		Log.d(TAG, "action=${intent.action}, hashMapSize=${intentHashMap.size}")

		return when (intent.action) {
			ACTION_START_ALARM -> handleStartAlarm(intent)
			ACTION_DISMISS_ALARM -> handleDismissAlarm(intent)
			else -> {
				Log.d(TAG, "Unknown action: ${intent.action}")
				stopSelf()
				START_NOT_STICKY
			}
		}
	}

	private fun startPlayingAlarm(intent: Intent): Int {
		val alarmIntentData = startForegroundForIntent(intent) ?: return START_NOT_STICKY
		intentHashMap.putIfAbsent(alarmIntentData.alarmIdInDb, intent)

		playbackJob?.cancel()
		playbackJob = coroutineScope.launch {
			val alarmData = alarmRepository.getAlarmById(alarmIntentData.alarmIdInDb)
			val soundUri = alarmData?.sound?.toUri() ?: getRandomAlarm()
			val alarmVolume = alarmData?.alarmVolume
			withContext(mainDispatcher) {
				playAlarm.play(soundUri, alarmVolume)
			}
		}
		return START_REDELIVER_INTENT
	}

	private fun startForegroundForIntent(intent: Intent): AlarmActivityIntentData? {
		val (notification, alarmIntentData) = buildNotification(this, intent) ?: run {
			problemSoStopTheService(
				"Error building notification: intentData is null",
				mapOf("function" to "startForegroundForIntent"),
			)
			return null
		}
		val notificationId = alarmIntentData.alarmIdInDb.takeIf { it > 0 } ?: FALLBACK_NOTIFICATION_ID
		val foregroundServiceType = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
			ServiceInfo.FOREGROUND_SERVICE_TYPE_SYSTEM_EXEMPTED
		} else {
			0
		}
		val startForegroundError = try {
			ServiceCompat.startForeground(this, notificationId, notification, foregroundServiceType)
			null
		} catch (e: ForegroundServiceStartNotAllowedException) {
			e
		} catch (e: SecurityException) {
			e
		}
		if (startForegroundError != null) {
			intentHashMap.remove(alarmIntentData.alarmIdInDb)
			val errorDetail = startForegroundError.message ?: startForegroundError.javaClass.simpleName
			Log.d(TAG, "Failed to start foreground service: $errorDetail")
			problemSoStopTheService(
				errorMessage = "Failed to start foreground service: $errorDetail",
				properties = mapOf(
					"function" to "startForegroundForIntent",
					"exception" to startForegroundError.toString(),
				),
			)
			return null
		}
		return alarmIntentData
	}

	private fun getRandomAlarm(): Uri {
		val ringtoneManager = RingtoneManager(this).apply {
			setType(RingtoneManager.TYPE_ALARM)
		}
		val count = ringtoneManager.cursor.use { it.count }
		return if (count > 0) {
			ringtoneManager.getRingtoneUri(Random.nextInt(count))
		} else {
			RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM)
		}
	}

	private fun handleStartAlarm(intent: Intent): Int {
		val intentData = IntentCompat.getParcelableExtra(intent, "intentData", AlarmActivityIntentData::class.java)
			?: return problemSoStopTheService("intentData parsed is null", mapOf("fun" to "handleStartAlarm()"))
		val isFirstAlarm = intentHashMap.isEmpty()

		intentHashMap.putIfAbsent(intentData.alarmIdInDb, intent)

		coroutineScope.launch {
			analytics.captureEvent(
				"alarm notification sent",
				mapOf(
					"intentData" to intentData.toString(),
					"isFirstAlarm" to isFirstAlarm,
					"areWePuttingTheAlarmIntoHashMapAndLetOtherPlay" to !isFirstAlarm,
					"class" to "AlarmService",
				),
			)
		}

		return if (isFirstAlarm) {
			startPlayingAlarm(intent)
		} else {
			val activeIntent = intentHashMap.entries.first().value
			if (startForegroundForIntent(activeIntent) == null) {
				START_NOT_STICKY
			} else {
				START_REDELIVER_INTENT
			}
		}
	}

	private fun handleDismissAlarm(intent: Intent): Int {
		val intentData = IntentCompat.getParcelableExtra(intent, "intentData", AlarmActivityIntentData::class.java)
			?: return problemSoStopTheService("intentData parsed is null", mapOf("fun" to "handleDismissAlarm()"))
		intentHashMap.remove(intentData.alarmIdInDb)
		val isLastAlarm = intentHashMap.isEmpty()

		coroutineScope.launch {
			analytics.captureEvent(
				"handling dismiss of alarm",
				mapOf(
					"intentData" to intentData.toString(),
					"isLastAlarm" to isLastAlarm,
					"areWePullingOtherAlarmFromHashMapAndPlayingThose" to !isLastAlarm,
					"class" to "AlarmService",
				),
			)
		}

		playbackJob?.cancel()
		playbackJob = null

		return if (isLastAlarm) {
			playAlarm.stop()
			stopForeground(STOP_FOREGROUND_REMOVE)
			stopSelf()
			START_NOT_STICKY
		} else {
			startPlayingAlarm(intentHashMap.entries.first().value)
		}
	}

	private fun problemSoStopTheService(errorMessage: String, properties: Map<String, Any>): Int {
		analytics.captureEvent(
			"error occurred, so we are stopping the alarm(s)",
			mapOf("error" to errorMessage) + properties,
		)
		stopSelf()
		return START_NOT_STICKY
	}

	override fun onDestroy() {
		try {
			playbackJob?.cancel()
			coroutineScope.cancel()
			playAlarm.destroy()
		} finally {
			super.onDestroy()
		}
	}

	private fun buildNotification(
		context: Context,
		originalIntent: Intent,
	): Pair<Notification, AlarmActivityIntentData>? {
		val intentData = IntentCompat.getParcelableExtra(originalIntent, "intentData", AlarmActivityIntentData::class.java)
			?: return null
		val channelId = NotificationChannelType.AlarmNotification.channelId

		val fullScreenIntent = Intent(context, AlarmActivity::class.java).apply {
			putExtras(originalIntent)
			flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_NO_USER_ACTION
		}
		val fullScreenPendingIntent = PendingIntent.getActivity(
			context,
			intentData.alarmIdInDb,
			fullScreenIntent,
			PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
		)
		val dismissIntent = Intent(this, AlarmService::class.java).apply {
			action = ACTION_DISMISS_ALARM
			putExtras(originalIntent)
		}
		val dismissPendingIntent = PendingIntent.getService(
			this,
			intentData.alarmIdInDb,
			dismissIntent,
			PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
		)

		val largeIconBitmap = BitmapFactory.decodeResource(context.resources, R.mipmap.app_icon)
		val notification = NotificationCompat.Builder(context, channelId)
			.setSmallIcon(R.drawable.ic_notification)
			.setLargeIcon(largeIconBitmap)
			.setColor(ContextCompat.getColor(context, R.color.notification_accent))
			.setContentTitle("Alarm")
			.setContentText(intentData.message.ifEmpty { "Alarm is ringing" })
			.setPriority(NotificationCompat.PRIORITY_HIGH)
			.setCategory(NotificationCompat.CATEGORY_ALARM)
			.setFullScreenIntent(fullScreenPendingIntent, true)
			.addAction(android.R.drawable.ic_delete, "Dismiss", dismissPendingIntent)
			.setDeleteIntent(dismissPendingIntent)
			.setAutoCancel(false)
			.setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
			.setDefaults(0)
			.setSound(null)
			.build()
		return Pair(notification, intentData)
	}
}
