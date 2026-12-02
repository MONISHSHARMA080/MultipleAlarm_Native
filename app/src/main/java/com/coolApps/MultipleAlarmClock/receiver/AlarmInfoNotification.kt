package com.coolApps.MultipleAlarmClock.receiver

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.coolApps.MultipleAlarmClock.ErrorHandling.ErrorHandler
import com.coolApps.MultipleAlarmClock.R
import com.coolApps.MultipleAlarmClock.data.local.AlarmData
import com.coolApps.MultipleAlarmClock.di.ApplicationScope
import com.coolApps.MultipleAlarmClock.di.IoDispatcher
import com.coolApps.MultipleAlarmClock.domain.repository.AlarmRepository
import com.coolApps.MultipleAlarmClock.util.Analytics
import com.coolApps.MultipleAlarmClock.util.NotificationChannelType
import com.coolApps.MultipleAlarmClock.util.NotificationHandler
import com.coolApps.MultipleAlarmClock.util.UiText
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.ContributesIntoMap
import dev.zacsweers.metro.Inject
import dev.zacsweers.metrox.android.BroadcastReceiverKey
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Inject
@ContributesIntoMap(AppScope::class)
@BroadcastReceiverKey
class AlarmInfoNotification(
	private val analytics: Analytics,
	private val alarmRepository: AlarmRepository,
	private val notificationHandler: NotificationHandler,
	private val errorHandler: ErrorHandler,
	@ApplicationScope private val applicationScope: CoroutineScope,
	@IoDispatcher private val ioDispatcher: CoroutineDispatcher,
) : BroadcastReceiver() {

    private fun displayAlarmsMetadataInNotification(alarmData: AlarmData) {
        val title = "Upcoming alarm info"
        val notificationText = "Alarm:${alarmData.id} will go from  ${getTimeInHumanReadableFormatProtectFrom0Included(alarmData.startTime)} --->  ${getTimeInHumanReadableFormatProtectFrom0Included(alarmData.endTime)} after every ${alarmData.frequencyInMin} min  "
        val notification = notificationHandler.build(NotificationChannelType.GeneralNotification, title, notificationText)
        notificationHandler.show(notification)
        analytics.captureEvent("user asked for upcoming notification meta-data notification", mapOf(
            "notificationTitle" to title,
            "notificationText" to notificationText,
            "alarmData" to alarmData.toString(),
            "class" to "AlarmInfoNotification"
        ))
    }

    private fun errorOccurred(error: String) {
        val displayErrorTitle: String = UiText.StringResource(R.string.error_title_generic).toString()
        val displayErrorMessage: String = UiText.StringResource(R.string.error_generic).toString()
        errorHandler.handleError(
            displayMessage = displayErrorMessage,
            displayTitle = displayErrorTitle,
            internalErrorMessage = error,
            errorClassName = "AlarmInfoNotification",
        )
    }

    override fun onReceive(context: Context, intent: Intent) {
        val alarmId = intent.getIntExtra("alarmIdInDb", -1)
        if (alarmId == -1) {
            errorOccurred("the alarmId is -1 or not there in the intent so we can't fetch the alarmFrom the Db")
            return
        }
        val pendingResult = goAsync()
        applicationScope.launch(ioDispatcher) {
            try {
                val alarmData = alarmRepository.getAlarmById(alarmId)
                if (alarmData == null) {
                    errorOccurred("there alarm data from the DB is null, the alarmId was $alarmId")
                    return@launch
                }
                displayAlarmsMetadataInNotification(alarmData)
            } finally {
                pendingResult.finish()
            }
        }
    }

    private fun getTimeInHumanReadableFormatProtectFrom0Included(t: Long): String {
        if (t == 0L) return "--the time here(probablyFromTheIntent) is 0--"
        return SimpleDateFormat("yyyy-MM-dd h:mm:ss a", Locale.getDefault()).format(Date(t))
    }
}