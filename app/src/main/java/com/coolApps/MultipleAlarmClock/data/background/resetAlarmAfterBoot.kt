package com.coolApps.MultipleAlarmClock.data.background

import android.content.Context
import android.util.Log
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.coolApps.MultipleAlarmClock.ErrorHandling.ErrorHandler
import com.coolApps.MultipleAlarmClock.data.local.AlarmData
import com.coolApps.MultipleAlarmClock.di.AssistedWorkerFactory
import com.coolApps.MultipleAlarmClock.di.WorkerKey
import com.coolApps.MultipleAlarmClock.domain.repository.AlarmRepository
import com.coolApps.MultipleAlarmClock.domain.usecase.RescheduleAlarmUseCase
import com.coolApps.MultipleAlarmClock.util.Analytics
import com.coolApps.MultipleAlarmClock.util.TrialReminderScheduler
import com.revenuecat.purchases.Purchases
import com.revenuecat.purchases.PurchasesException
import com.revenuecat.purchases.awaitCustomerInfo
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.Assisted
import dev.zacsweers.metro.AssistedFactory
import dev.zacsweers.metro.AssistedInject
import dev.zacsweers.metro.ContributesIntoMap
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import com.coolApps.MultipleAlarmClock.util.Result as ResultsCustom

@AssistedInject
class ResetAlarmAfterBoot(
	@Assisted appContext: Context,
	@Assisted workerParams: WorkerParameters,
	private val analytics: Analytics,
	private val rescheduleAlarm: RescheduleAlarmUseCase,
	private val alarmRepository: AlarmRepository,
	private val errorHandler: ErrorHandler,
) : CoroutineWorker(appContext, workerParams) {

	@AssistedFactory
	@WorkerKey(ResetAlarmAfterBoot::class)
	@ContributesIntoMap(AppScope::class)
	fun interface Factory : AssistedWorkerFactory {
		override fun create(appContext: Context, workerParams: WorkerParameters): ResetAlarmAfterBoot
	}

	override suspend fun doWork(): Result {
		rescheduleTrialReminderIfNeeded()

		val allAlarmsInDb = alarmRepository.getAllAlarms()
		val enabledAlarms: List<AlarmData> = allAlarmsInDb.filter { it.isReadyToUse }

		analytics.captureEvent(
			"resetting Alarm after boot or app update",
			mapOf(
				"enabledAlarms" to enabledAlarms.toString(),
				"allAlarmsInDb" to allAlarmsInDb.toString(),
				"isPackageReplaced" to inputData.getBoolean("isPackageReplaced", false),
				"isBootCompleted" to inputData.getBoolean("isBootCompleted", false),
				"class" to "ResetAlarmAfterBoot",
			),
		)

		val results = coroutineScope {
			enabledAlarms.map { alarmData ->
				async {
					rescheduleAlarm(
						alarm = alarmData,
						disableOnFailure = runAttemptCount >= MAX_RETRY_ATTEMPTS,
					)
				}
			}.awaitAll()
		}
		val hasError = results.any { it.isErr() }

		if (hasError) {
			if (runAttemptCount < MAX_RETRY_ATTEMPTS) {
				return Result.retry()
			}
			results.forEach { result ->
				result.fold(
					onSuccess = {},
					onError = { error ->
						errorHandler.handleError(ResultsCustom.Failure(error))
					},
				)
			}
			return Result.failure()
		}
		return Result.success()
	}

	private suspend fun rescheduleTrialReminderIfNeeded() {
		try {
			val customerInfo = Purchases.sharedInstance.awaitCustomerInfo()
			TrialReminderScheduler.scheduleIfOnTrial(applicationContext, customerInfo)
		} catch (e: PurchasesException) {
			Log.w("ResetAlarmAfterBoot", "Skipping trial reminder reschedule", e)
		} catch (e: UninitializedPropertyAccessException) {
			Log.w("ResetAlarmAfterBoot", "Skipping trial reminder reschedule", e)
		}
	}

	private companion object {
		const val MAX_RETRY_ATTEMPTS = 3
	}
}
