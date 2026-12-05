package com.coolApps.MultipleAlarmClock.receiver

import android.app.ForegroundServiceStartNotAllowedException
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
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
import com.coolApps.MultipleAlarmClock.data.local.AlarmDao
import com.coolApps.MultipleAlarmClock.presentation.trigger.AlarmActivity
import com.coolApps.MultipleAlarmClock.presentation.trigger.AlarmActivityIntentData
import com.coolApps.MultipleAlarmClock.util.Analytics
import com.coolApps.MultipleAlarmClock.util.NotificationChannelType
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.ContributesIntoMap
import dev.zacsweers.metro.Inject
import dev.zacsweers.metrox.android.ServiceKey
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.random.Random

@Inject
@ContributesIntoMap(AppScope::class)
@ServiceKey
class AlarmService(
	private val analytics: Analytics,
	private val playAlarm: PlayAlarm,
	private val alarmDao: AlarmDao,
) : Service() {
    companion object {
        const val ACTION_START_ALARM = "ACTION_START_ALARM"
        const val ACTION_DISMISS_ALARM = "ACTION_DISMISS_ALARM"
    }
    // if we receive more intents than we will use this; if the intent is from same alarm(see id) then we will replace it /not put it in / dismiss it as
    // it is same and no need to display same message again; if it is diff then we will put it in and when dismissed then we might need to display it
    val intentHashMap: LinkedHashMap<Int,Intent> = LinkedHashMap(20)
	val coroutineScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
	var context: Context = this

    override fun onBind(intent: Intent?) = null
    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        // play the audio here
        super.onStartCommand(intent, flags, startId)
        logD("in the AlarmService --: and the intent is $intent")
        if (intent == null) {
            // The service was killed and restarted by the system without the original intent.
            // Since we don't have the alarm data, we should just stop.
            analytics.captureEvent("error occurred", mapOf(
                "error" to "intent was null in AlarmService"
            ))
            stopSelf()
            return START_NOT_STICKY
        }
        logD("the alarm action in the service is ${intent.action} and he hashMap size is ${intentHashMap.size}")

        when (intent.action) {
            ACTION_START_ALARM -> {
                return handleStartAlarm(intent)
            }
            ACTION_DISMISS_ALARM -> {
                return handleDismissAlarm(intent)
            }
            else -> {
                logD("\n\n [ERROR] Unknown action: ${intent.action}")
                stopSelf()
                return START_NOT_STICKY
            }
        }
    }


    /** launches the notification with full screen intent, plays the alarm sound , and puts intent in the hashMap if required*/
    private fun startPlayingAlarm(intent: Intent):Int{
        val res = buildNotification(this, intent).getOrElse { exception ->
            logD(" Error building notification: ${exception.message} ")
            return problemSoStopTheService(" Error building notification: ${exception.message} ", mapOf("function" to "startPlayingAlarm"))
        }
        val notification: Notification = res.first
        val alarmIntentData: AlarmActivityIntentData = res.second
        val foregroundServiceType = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            ServiceInfo.FOREGROUND_SERVICE_TYPE_SYSTEM_EXEMPTED
        } else {
            0
        }
        val startForegroundError = try {
            ServiceCompat.startForeground(this, alarmIntentData.alarmIdInDb, notification, foregroundServiceType)
            null
        } catch (e: ForegroundServiceStartNotAllowedException) {
            e
        } catch (e: SecurityException) {
            e
        }
        if (startForegroundError != null) {
            intentHashMap.remove(alarmIntentData.alarmIdInDb)
            val errorDetail = startForegroundError.message ?: startForegroundError.javaClass.simpleName
            logD("Failed to start foreground service: $errorDetail")
            return problemSoStopTheService(
                errorMessage = "Failed to start foreground service: $errorDetail",
                properties = mapOf(
                    "function" to "startPlayingAlarm",
                    "exception" to startForegroundError.toString(),
                )
            )
        }
        intentHashMap.putIfAbsent(alarmIntentData.alarmIdInDb, intent)
        logD("c,  and hashMapSize:${intentHashMap.size}")

        val notificationManager = getSystemService(NOTIFICATION_SERVICE) as NotificationManager
        val playbackContext = PlayAlarm.PlaybackContext(
            isForegroundService = true,
            foregroundServiceType = foregroundServiceType,
            canUseFullScreenIntent = Build.VERSION.SDK_INT < Build.VERSION_CODES.UPSIDE_DOWN_CAKE ||
                notificationManager.canUseFullScreenIntent(),
            areNotificationsEnabled = notificationManager.areNotificationsEnabled(),
        )

        coroutineScope.launch {
            val alarmData = alarmDao.getAlarmById(alarmIntentData.alarmIdInDb)
            val soundUri = alarmData?.sound?.toUri() ?: getRandomAlarm()
            val alarmVolume = alarmData?.alarmVolume
            withContext(Dispatchers.Main){
                playAlarm.play(soundUri, alarmVolume, playbackContext)
            }
        }
        return START_REDELIVER_INTENT
    }

	private fun getRandomAlarm(): Uri {
		val ringtoneManager = RingtoneManager(context).apply {
			setType(RingtoneManager.TYPE_ALARM)
		}
		val cursor = ringtoneManager.cursor
		val count = cursor.count

		return if (count > 0) {
			ringtoneManager.getRingtoneUri(Random.nextInt(count))
		} else {
			RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM)
		}
	}


    private  fun handleStartAlarm(intent:Intent):Int{
        val intentData = IntentCompat.getParcelableExtra(intent, "intentData", AlarmActivityIntentData::class.java) ?: return problemSoStopTheService("intentData parsed is null", mapOf("fun" to "handleStartAlarm() "))
        val isFirstAlarm = intentHashMap.isEmpty()
		logD("the alarm action in the service is ${intent.action} and he hashMap size is ${intentHashMap.size}")

        intentHashMap.putIfAbsent(intentData.alarmIdInDb, intent)

        coroutineScope.launch {
            analytics.captureEvent("alarm notification sent", mapOf(
                "intentData" to intentData.toString(),
                "isFirstAlarm" to isFirstAlarm,
                "areWePuttingTheAlarmIntoHashMapAndLetOtherPlay" to !isFirstAlarm,
                "class" to "AlarmService"
                )
            )
        }

		logD("isFirstAlarm:$isFirstAlarm")

        return if (isFirstAlarm) {
            startPlayingAlarm(intent)
        } else {
            logD("one alarm is already there so not-playing/ waiting on another one ")
            START_REDELIVER_INTENT
        }
    }

    private fun handleDismissAlarm(intent:Intent):Int{
        // remove this intent from the hashmap, and then if we have other in the hashMap then start playing those
        // assert that this intent is in the hashMap if not then we have a problem
        // 1. Remove the dismissed alarm from the queue
        val intentData = IntentCompat.getParcelableExtra(intent,"intentData", AlarmActivityIntentData::class.java) ?: return problemSoStopTheService("intentData parsed is null, in handleStartAlarm  ",mapOf("fun" to "handleDismissAlarm() ") )
        intentHashMap.remove(intentData.alarmIdInDb)
        coroutineScope.launch {
            analytics.captureEvent("handling dismiss of alarm", mapOf(
                "intentData" to intentData.toString(),
                "isLastAlarm" to intentHashMap.isEmpty(),
                "areWePullingOtherAlarmFromHashMapAndPlayingThose" to intentHashMap.isNotEmpty(),
                "class" to "AlarmService"
                )
            )
        }

        when(intentHashMap.isEmpty()){
            true ->{
                // nothing in the hashMap so we can stop this activity
                playAlarm.stop()
                stopForeground(STOP_FOREGROUND_REMOVE)
                stopSelf()
                return START_REDELIVER_INTENT
            }
            false ->{
             return   startPlayingAlarm(intentHashMap.entries.first().value)
            }
        }
    }

    private  fun problemSoStopTheService(errorMessage: String, properties: Map<String, Any> ):Int{
            analytics.captureEvent("error occurred, so we are stopping the alarm(s)", mapOf(
                "error" to errorMessage,
            ) + properties
			)
        stopSelf()
        return  START_NOT_STICKY
    }

    override fun onDestroy() {
        runCatching {
            playAlarm.destroy()
            super.onDestroy()
        }
    }

    private fun logD(message:String){
        Log.d("AAAAA", "[AlarmService] $message")
    }

    private fun buildNotification(context: Context, originalIntent: Intent): Result<Pair<Notification, AlarmActivityIntentData>> {
        val intentData = IntentCompat.getParcelableExtra(originalIntent, "intentData", AlarmActivityIntentData::class.java)
            ?: return Result.failure(IllegalArgumentException("Expected intent data to be in the intent but got null"))

        val notificationManager = context.getSystemService(NOTIFICATION_SERVICE) as NotificationManager
        val channelId = NotificationChannelType.AlarmNotification.channelId

        val channel = NotificationChannel(
            channelId,
            "Alarm Notification",
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            lockscreenVisibility = Notification.VISIBILITY_PUBLIC
            enableVibration(true)
            setSound(null, null)
            setBypassDnd(true)
        }
        notificationManager.createNotificationChannel(channel)

        val fullScreenIntent = Intent(context, AlarmActivity::class.java).apply {
            putExtras(originalIntent)
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_NO_USER_ACTION
        }
        val fullScreenPendingIntent = PendingIntent.getActivity(
            context,
            intentData.alarmIdInDb,
            fullScreenIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val dismissIntent = Intent(this, AlarmService::class.java).apply {
            action = ACTION_DISMISS_ALARM
            putExtras(originalIntent)
        }
        val dismissPendingIntent = PendingIntent.getService(
            this,
            intentData.alarmIdInDb,
            dismissIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val largeIconBitmap = BitmapFactory.decodeResource(context.resources, R.mipmap.app_icon)

        val builder = NotificationCompat.Builder(context, channelId)
            .setSmallIcon(R.drawable.ic_notification)
            .setLargeIcon(largeIconBitmap)
            .setColor(ContextCompat.getColor(context, R.color.notification_accent))
            .setContentTitle("Alarm")
            .setContentText(if (intentData.message != "") intentData.message else "Alarm is ringing")
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .setContentIntent(fullScreenPendingIntent)
            .setFullScreenIntent(fullScreenPendingIntent, true)
            .addAction(android.R.drawable.ic_delete, "Dismiss", dismissPendingIntent)
            .setDeleteIntent(dismissPendingIntent)
            .setOngoing(true)
            .setAutoCancel(false)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setDefaults(0)
            .setSound(null)
        return Result.success(Pair(builder.build(), intentData))
    }
}
