package com.coolApps.MultipleAlarmClock.receiver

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
        private const val PLACEHOLDER_NOTIFICATION_ID = -1
    }
    // if we receive more intents than we will use this; if the intent is from same alarm(see id) then we will replace it /not put it in / dismiss it as
    // it is same and no need to display same message again; if it is diff then we will put it in and when dismissed then we might need to display it
    val intentHashMap: LinkedHashMap<Int,Intent> = LinkedHashMap(20)
	val coroutineScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
	var context: Context = this
	private var isInForeground = false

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
                // Android crashes the app if the service stops before startForeground() for a startForegroundService() request,
                // so go foreground before any queueing or early return
                startForegroundWithPlaceholderIfNeeded()
                return handleStartAlarm(intent, startId)
            }
            ACTION_DISMISS_ALARM -> {
                return handleDismissAlarm(intent, startId)
            }
            else -> {
                logD("\n\n [ERROR] Unknown action: ${intent.action}")
                stopSelf()
                return START_NOT_STICKY
            }
        }
    }


    /** launches the notification with full screen intent, plays the alarm sound , and puts intent in the hashMap if required*/
    private fun startPlayingAlarm(intent: Intent, startId: Int):Int{
        val res = buildNotification(this, intent).getOrElse { exception ->
            logD(" Error building notification: ${exception.message} ")
            return problemSoStopTheService(" Error building notification: ${exception.message} ", mapOf("function" to "startPlayingAlarm"), startId)
        }
        val notification: Notification = res.first
        val alarmIntentData: AlarmActivityIntentData = res.second
		// alarmIntentData.alarmIdInDb shouldn't be 0
		ServiceCompat.startForeground(this, alarmIntentData.alarmIdInDb, notification, ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK)
		isInForeground = true
        intentHashMap.putIfAbsent(alarmIntentData.alarmIdInDb, intent)
		logD("c,  and hashMapSize:${intentHashMap.size}")

		coroutineScope.launch {
			val alarmData = alarmDao.getAlarmById(alarmIntentData.alarmIdInDb)
			val soundUri = alarmData?.sound?.toUri() ?: getRandomAlarm()
			val alarmVolume = alarmData?.alarmVolume
			withContext(Dispatchers.Main){
				playAlarm.play(soundUri, alarmVolume)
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


    private  fun handleStartAlarm(intent:Intent, startId: Int):Int{
        val intentData = IntentCompat.getParcelableExtra(intent, "intentData", AlarmActivityIntentData::class.java) ?: return problemSoStopTheService("intentData parsed is null", mapOf("fun" to "handleStartAlarm() "), startId)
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

        if (isFirstAlarm){
            startPlayingAlarm(intent, startId)
        }else{
            logD("one alarm is already there so not-playing/ waiting on another one ")
        }
        return  START_REDELIVER_INTENT

    }

    private fun handleDismissAlarm(intent:Intent, startId: Int):Int{
        // remove this intent from the hashmap, and then if we have other in the hashMap then start playing those
        // 1. Remove the dismissed alarm from the queue
        val intentData = IntentCompat.getParcelableExtra(intent,"intentData", AlarmActivityIntentData::class.java) ?: return problemSoStopTheService("intentData parsed is null, in handleStartAlarm  ",mapOf("fun" to "handleDismissAlarm() "), startId)
        val wasAlarmInQueue = intentHashMap.remove(intentData.alarmIdInDb) != null
        coroutineScope.launch {
            analytics.captureEvent("handling dismiss of alarm", mapOf(
                "intentData" to intentData.toString(),
                "wasAlarmInQueue" to wasAlarmInQueue,
                "isLastAlarm" to intentHashMap.isEmpty(),
                "areWePullingOtherAlarmFromHashMapAndPlayingThose" to intentHashMap.isNotEmpty(),
                "class" to "AlarmService"
                )
            )
        }

        if (!wasAlarmInQueue) {
            // stale dismiss (e.g. from an old AlarmActivity or a redelivered intent), so the ringing or pending alarms stay as they are
            if (intentHashMap.isEmpty()) stopSelf(startId)
            return START_NOT_STICKY
        }

        when(intentHashMap.isEmpty()){
            true ->{
                // nothing in the hashMap so we can stop this activity
                playAlarm.stop()
                stopForeground(STOP_FOREGROUND_REMOVE)
                isInForeground = false
                // stopSelf(startId) does not stop the service if a newer start request is pending, as that start must still reach startForeground
                stopSelf(startId)
                return START_NOT_STICKY
            }
            false ->{
             return   startPlayingAlarm(intentHashMap.entries.first().value, startId)
            }
        }
    }

    private  fun problemSoStopTheService(errorMessage: String, properties: Map<String, Any>, startId: Int):Int{
            analytics.captureEvent("error occurred, so we are stopping the alarm(s)", mapOf(
                "error" to errorMessage,
            ) + properties
			)
        stopSelf(startId)
        return  START_NOT_STICKY
    }

	/** keeps the notification of the ringing alarm if we are already in the foreground, as startForeground with a different id replaces it */
	private fun startForegroundWithPlaceholderIfNeeded() {
		if (isInForeground) return
		val notificationManager = getSystemService(NOTIFICATION_SERVICE) as NotificationManager
		createAlarmNotificationChannel(notificationManager)
		val notification = NotificationCompat.Builder(this, NotificationChannelType.AlarmNotification.channelId)
			.setSmallIcon(R.drawable.ic_notification)
			.setContentTitle("Alarm")
			.setContentText("Alarm is starting")
			.setCategory(NotificationCompat.CATEGORY_ALARM)
			.setSilent(true)
			.build()
		ServiceCompat.startForeground(this, PLACEHOLDER_NOTIFICATION_ID, notification, ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK)
		isInForeground = true
	}

	private fun createAlarmNotificationChannel(notificationManager: NotificationManager) {
		val channel = NotificationChannel(
			NotificationChannelType.AlarmNotification.channelId,
			"Alarm Notification",
			NotificationManager.IMPORTANCE_HIGH // Necessary for heads-up
		).apply {
			lockscreenVisibility = Notification.VISIBILITY_PUBLIC
			enableVibration(true)
			setSound(null,null)
			setBypassDnd(true)
		}
		notificationManager.createNotificationChannel(channel)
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

    private fun buildNotification(context:Context, originalIntent: Intent):Result<Pair<Notification, AlarmActivityIntentData>>{
        return runCatching {
            val notificationManager = context.getSystemService(NOTIFICATION_SERVICE) as NotificationManager
            val channelId = NotificationChannelType.AlarmNotification.channelId

            val intentData = IntentCompat.getParcelableExtra( originalIntent,"intentData", AlarmActivityIntentData::class.java)
                ?: return Result.failure(Exception("Expected to intent data to be in the intent but got it as null"))

            createAlarmNotificationChannel(notificationManager)

            // 2. Create the Intent for your AlarmActivity
            val fullScreenIntent = Intent(context, AlarmActivity::class.java).apply {
                putExtras(originalIntent) // Carry over your alarm data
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
                putExtras(originalIntent) // Carry over your alarm data
            }
            val dismissPendingIntent = PendingIntent.getService(
                this,
                intentData.alarmIdInDb, dismissIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )


            // 3. Build the Notification
            val largeIconBitmap = BitmapFactory.decodeResource(context.resources, R.mipmap.app_icon)

            val builder = NotificationCompat.Builder(context, channelId)
                .setSmallIcon(R.drawable.ic_notification)
                .setLargeIcon(largeIconBitmap)
                .setColor(ContextCompat.getColor(context, R.color.notification_accent))
                .setContentTitle("Alarm")
                .setContentText(if(intentData.message != "") intentData.message else "Alarm is ringing")
                .setPriority(NotificationCompat.PRIORITY_HIGH)
                .setCategory(NotificationCompat.CATEGORY_ALARM)
                .setFullScreenIntent(fullScreenPendingIntent, true) // THE KEY STEP
                .addAction(android.R.drawable.ic_delete, "Dismiss", dismissPendingIntent)
                .setDeleteIntent(dismissPendingIntent)
                .setAutoCancel(false)
                .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
                .setDefaults(0)
                .setSound(null)
            return@runCatching Pair(builder.build(), intentData)
        }
    }
}
