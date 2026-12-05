package com.coolApps.MultipleAlarmClock.receiver

import android.app.ForegroundServiceStartNotAllowedException
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.util.Log
import androidx.core.content.IntentCompat
import com.coolApps.MultipleAlarmClock.ErrorHandling.ErrorHandler
import com.coolApps.MultipleAlarmClock.di.ApplicationScope
import com.coolApps.MultipleAlarmClock.di.IoDispatcher
import com.coolApps.MultipleAlarmClock.domain.usecase.ScheduleNextAlarmInSeriesUseCase
import com.coolApps.MultipleAlarmClock.presentation.trigger.AlarmActivityIntentData
import com.coolApps.MultipleAlarmClock.util.Analytics
import com.coolApps.MultipleAlarmClock.util.Result
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.ContributesIntoMap
import dev.zacsweers.metro.Inject
import dev.zacsweers.metrox.android.BroadcastReceiverKey
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch

@Inject
@ContributesIntoMap(AppScope::class)
@BroadcastReceiverKey
class AlarmReceiver(
	private val scheduleNextAlarmInSeries: ScheduleNextAlarmInSeriesUseCase,
	private val errorHandler: ErrorHandler,
	private val analytics: Analytics,
	@ApplicationScope private val applicationScope: CoroutineScope,
	@IoDispatcher private val ioDispatcher: CoroutineDispatcher,
) : BroadcastReceiver() {

	override fun onReceive(context: Context, intent: Intent) {
		logD("onReceive: intent action = ${intent.action}")
		startAlarmService(context, intent)
		val pendingResult = goAsync()
		applicationScope.launch(ioDispatcher) {
			try {
				val intentData = IntentCompat.getParcelableExtra(
					intent,
					"intentData",
					AlarmActivityIntentData::class.java,
				) ?: return@launch
				val result = scheduleNextAlarmInSeries(
					alarmId = intentData.alarmIdInDb,
					alarmTriggerTime = intentData.alarmTriggerTime,
				)
				if (result is Result.Failure) {
					errorHandler.handleError(result)
				}
			} catch (e: CancellationException) {
				throw e
			} catch (e: Exception) {
				logD("Error in onReceive: ${e.message}")
				analytics.captureEvent(
					"Error in AlarmReceiver",
					mapOf(
						"exception" to e.toString(),
						"stackTrace" to e.stackTraceToString(),
					),
				)
			} finally {
				pendingResult.finish()
			}
		}
	}

	private fun startAlarmService(context: Context, intent: Intent) {
		try {
			logD("Starting AlarmService")
			val serviceIntent = Intent(context, AlarmService::class.java).apply {
				putExtras(intent)
				action = AlarmService.ACTION_START_ALARM
			}
			context.startForegroundService(serviceIntent)
		} catch (e: ForegroundServiceStartNotAllowedException) {
			logD("Failed to start AlarmService: $e")
		} catch (e: SecurityException) {
			logD("Failed to start AlarmService: $e")
		} catch (e: IllegalStateException) {
			logD("Failed to start AlarmService: $e")
		}
	}

	private fun logD(message: String) {
		Log.d("AAAAA", "[AlarmReceiver] $message")
	}
}
