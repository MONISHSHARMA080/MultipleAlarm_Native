package com.coolApps.MultipleAlarmClock.receiver

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.util.Log
import androidx.core.content.IntentCompat
import com.coolApps.MultipleAlarmClock.presentation.trigger.AlarmActivityIntentData
import com.coolApps.MultipleAlarmClock.domain.usecase.AlarmsController
import com.coolApps.MultipleAlarmClock.ErrorHandling.ErrorHandler
import com.coolApps.MultipleAlarmClock.di.IoDispatcher
import com.coolApps.MultipleAlarmClock.util.Analytics
import com.coolApps.MultipleAlarmClock.receiver.AlarmService
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.ContributesIntoMap
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.binding
import dev.zacsweers.metrox.android.BroadcastReceiverKey
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch

@Inject
@ContributesIntoMap(AppScope::class, binding<BroadcastReceiver>())
@BroadcastReceiverKey
class AlarmReceiver(
    private val alarmsController: AlarmsController,
    private val errorHandler: ErrorHandler,
    private val analytics: Analytics,
    @IoDispatcher private val ioDispatcher: CoroutineDispatcher,
) : BroadcastReceiver() {


    override fun onReceive(context: Context, intent: Intent) {
		val scope = CoroutineScope(SupervisorJob() + ioDispatcher)
        logD("onReceive: intent action = ${intent.action}")
        val pendingResult = goAsync()
		scope.launch {
			try {
				coroutineScope {
					launch {
						startAlarmService(context, intent)
					}

					launch {
						val intentData = IntentCompat.getParcelableExtra(intent, "intentData", AlarmActivityIntentData::class.java)?:return@launch
						alarmsController.scheduleNextAlarmInSeries(intentData)
					}
				}
			} catch (e: Exception) {
				logD("Error in onReceive: ${e.message}")

				analytics.captureEvent(
					"Error in AlarmReceiver",
					mapOf(
						"exception" to e.toString(),
						"stackTrace" to e.stackTraceToString()
					)
				)
			} finally {
				pendingResult.finish()
			}
		}
	}

    private fun startAlarmService(context: Context, intent: Intent) {
        try {
            logD("Starting AlarmService")
            val serviceIntent =
                    Intent(context, AlarmService::class.java).apply {
                        putExtras(intent)
                        action = AlarmService.ACTION_START_ALARM
                    }
            context.startForegroundService(serviceIntent)
        } catch (e: Exception) {
            logD("Failed to start AlarmService: $e")
        }
    }

    private fun logD(message: String) {
        Log.d("AAAAA", "[AlarmReceiver] $message")
    }
}
