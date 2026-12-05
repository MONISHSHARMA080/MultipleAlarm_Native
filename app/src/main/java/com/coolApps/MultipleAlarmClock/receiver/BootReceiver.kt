package com.coolApps.MultipleAlarmClock.receiver

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import androidx.work.Data
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.OutOfQuotaPolicy
import androidx.work.WorkManager
import com.coolApps.MultipleAlarmClock.data.background.ResetAlarmAfterBoot
import com.coolApps.MultipleAlarmClock.presentation.logD

class BootReceiver : BroadcastReceiver() {
	override fun onReceive(context: Context, intent: Intent) {
		if (intent.action in SUPPORTED_ACTIONS) {
			val inputData = Data.Builder()
				.putBoolean("isPackageReplaced", intent.action == Intent.ACTION_MY_PACKAGE_REPLACED)
				.putBoolean("isBootCompleted", intent.action == Intent.ACTION_BOOT_COMPLETED)
				.build()

			val workRequest = OneTimeWorkRequestBuilder<ResetAlarmAfterBoot>()
				.setInputData(inputData)
				.setExpedited(OutOfQuotaPolicy.RUN_AS_NON_EXPEDITED_WORK_REQUEST)
				.build()
			WorkManager.getInstance(context.applicationContext).enqueueUniqueWork(
				UNIQUE_WORK_NAME,
				ExistingWorkPolicy.REPLACE,
				workRequest,
			)
			logD("scheduled the alarm reset work and exiting")
		}
	}

	private companion object {
		const val UNIQUE_WORK_NAME = "reset-alarms-after-boot"
		val SUPPORTED_ACTIONS = setOf(
			Intent.ACTION_BOOT_COMPLETED,
			Intent.ACTION_MY_PACKAGE_REPLACED,
			Intent.ACTION_TIME_CHANGED,
			Intent.ACTION_TIMEZONE_CHANGED,
		)
	}
}