package com.coolApps.MultipleAlarmClock.data.background

import android.app.AlarmManager
import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.coolApps.MultipleAlarmClock.domain.usecase.AlarmsController
import com.coolApps.MultipleAlarmClock.ErrorHandling.ErrorHandler
import com.coolApps.MultipleAlarmClock.data.local.AlarmData
import com.coolApps.MultipleAlarmClock.domain.repository.AlarmRepository
import com.coolApps.MultipleAlarmClock.util.Analytics
import com.coolApps.MultipleAlarmClock.util.TrialReminderScheduler
import com.revenuecat.purchases.Purchases
import com.revenuecat.purchases.awaitCustomerInfo
import com.coolApps.MultipleAlarmClock.di.AssistedWorkerFactory
import com.coolApps.MultipleAlarmClock.di.WorkerKey
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.Assisted
import dev.zacsweers.metro.AssistedFactory
import dev.zacsweers.metro.AssistedInject
import dev.zacsweers.metro.ContributesIntoMap
import dev.zacsweers.metro.binding
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import com.coolApps.MultipleAlarmClock.util.Result as ResultsCustom

@AssistedInject
class ResetAlarmAfterBoot(
	@Assisted appContext: Context,
	@Assisted workerParams: WorkerParameters,
	private val analytics: Analytics,           // injected
	private val alarmsController: AlarmsController ,// injected
	private val alarmRepository: AlarmRepository,
	private val errorHandler: ErrorHandler
) : CoroutineWorker(appContext, workerParams) {

	@AssistedFactory
	@WorkerKey(ResetAlarmAfterBoot::class)
	@ContributesIntoMap(AppScope::class, binding<AssistedWorkerFactory>())
	fun interface Factory : AssistedWorkerFactory {
		override fun create(appContext: Context, workerParams: WorkerParameters): ResetAlarmAfterBoot
	}

	val alarmManager = applicationContext.getSystemService(Context.ALARM_SERVICE) as AlarmManager

	override suspend fun doWork(): Result {
		// Re-schedule trial reminder if user is on an active trial
		rescheduleTrialReminderIfNeeded()

		// Do the work here--in this case, upload the images.
		val allAlarmsInDb =getAllAlarms(alarmRepository)
		val enabledAlarms: List<AlarmData> = allAlarmsInDb.filter { it.isReadyToUse }

		analytics.captureEvent("resetting Alarm after boot or app update", mapOf(
			"enabledAlarms" to enabledAlarms.toString(),
			"allAlarmsInDb" to allAlarmsInDb.toString(),
			"isPackageReplaced" to inputData.getBoolean("isPackageReplaced", false),
			"isBootCompleted" to inputData.getBoolean("isBootCompleted", false),
			"class" to "ResetAlarmAfterBoot"
		))
		// Process all alarms and collect results
		val results = coroutineScope {
			enabledAlarms.map { alarmData ->
				async {
					val result =alarmsController.resetAlarmsHandler(alarmData = alarmData, alarmManager = alarmManager, activityContext = applicationContext)
					return@async result
				}
			}.awaitAll()
		}
		val hasError = results.any { it.isErr() }

		results.forEach { result ->
			result.fold(onSuccess = {}, onError = { error ->
				errorHandler.handleError(ResultsCustom.Failure(error))
			})
		}
		return if (hasError) Result.failure() else Result.success()
	}

	/**
	 * Re-schedules the trial reminder alarm after boot/app update.
	 * Uses RevenueCat's cached CustomerInfo so this works offline.
	 */
	private suspend fun rescheduleTrialReminderIfNeeded() {
		try {
			val customerInfo = Purchases.sharedInstance.awaitCustomerInfo()
			TrialReminderScheduler.scheduleIfOnTrial(applicationContext, customerInfo)
		} catch (_: Exception) {
			// Non-critical — if cache is empty and offline, we skip.
			// The reminder is a best-effort enhancement.
		}
	}

	private suspend fun getAllAlarms(alarmRepository: AlarmRepository): List<AlarmData> {
		return alarmRepository.getAllAlarms()
	}
}

