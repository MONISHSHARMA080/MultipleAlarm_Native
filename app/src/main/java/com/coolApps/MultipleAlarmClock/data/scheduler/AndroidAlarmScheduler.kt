package com.coolApps.MultipleAlarmClock.data.scheduler

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.coolApps.MultipleAlarmClock.data.local.AlarmData
import com.coolApps.MultipleAlarmClock.data.local.AlarmDataValidationResult
import com.coolApps.MultipleAlarmClock.di.ApplicationContext
import com.coolApps.MultipleAlarmClock.domain.model.AlarmControllerErrorSet
import com.coolApps.MultipleAlarmClock.domain.model.CancelAlarmError
import com.coolApps.MultipleAlarmClock.domain.model.GetPendingIntentForAlarmError
import com.coolApps.MultipleAlarmClock.domain.model.ScheduleAlarmError
import com.coolApps.MultipleAlarmClock.domain.scheduler.AlarmScheduler
import com.coolApps.MultipleAlarmClock.presentation.trigger.AlarmActivityIntentData
import com.coolApps.MultipleAlarmClock.receiver.AlarmInfoNotification
import com.coolApps.MultipleAlarmClock.receiver.AlarmReceiver
import com.coolApps.MultipleAlarmClock.util.Result
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.ContributesBinding
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.SingleIn

const val ALARM_ACTION = "com.coolApps.trying_native.ALARM_TRIGGERED"

@Inject
@SingleIn(AppScope::class)
@ContributesBinding(AppScope::class)
class AndroidAlarmScheduler(
	private val alarmManager: AlarmManager,
	@ApplicationContext private val context: Context,
) : AlarmScheduler {

	private data class PendingIntentCreated(
		val infoPendingIntent: PendingIntent?,
		val alarmPendingIntent: PendingIntent,
	)

	override fun schedule(
		alarm: AlarmData,
		triggerTimeMillis: Long,
	): Result<Unit, ScheduleAlarmError> {
		return Result.runCatching(
			{ exception -> AlarmControllerErrorSet.Unknown(internalErrorMessage = exception.toString()) }
		) {
			val validation = alarm.validate()
			if (validation != AlarmDataValidationResult.Success) {
				return Result.Failure(
					errorClass = AlarmControllerErrorSet.ValidationFailed(
						internalErrorMessage = "AlarmData validation failed, and res:$validation"
					)
				)
			}
			val pendingIntents = getPendingIntentForAlarm(
				receiverClass = AlarmReceiver::class.java,
				alarmTriggerTime = triggerTimeMillis,
				alarmData = alarm,
			).fold(
				onSuccess = { it },
				onError = { failure ->
					return when (failure) {
						is AlarmControllerErrorSet.Unknown -> Result.Failure(errorClass = failure)
						is AlarmControllerErrorSet.PendingIntentAlreadyExist -> Result.Failure(errorClass = failure)
					}
				}
			)
			val alarmClockInfo = AlarmManager.AlarmClockInfo(
				triggerTimeMillis,
				pendingIntents.infoPendingIntent,
			)
			alarmManager.setAlarmClock(alarmClockInfo, pendingIntents.alarmPendingIntent)
		}
	}

	override fun cancel(alarm: AlarmData): Result<Unit, CancelAlarmError> {
		return Result.runCatching(
			{ exception -> AlarmControllerErrorSet.Unknown(internalErrorMessage = exception.toString()) }
		) {
			val currentTime = System.currentTimeMillis()
			alarm.alarmTimeSequence()
				.dropWhile { it < currentTime }
				.take(MAX_CANCEL_ATTEMPTS)
				.forEach { alarmIterVal ->
					val intent = intentAsAlarmActionData(
						alarmData = alarm,
						alarmTriggerTime = alarmIterVal,
						receiverClass = AlarmReceiver::class.java,
					)
					cancelPendingIntentReceiver(intent, alarm.id)
					cancelPendingIntentReceiver(intent, alarmIterVal.toInt())
				}
		}
	}

	private fun getPendingIntentForAlarm(
		receiverClass: Class<out BroadcastReceiver>,
		alarmTriggerTime: Long,
		alarmData: AlarmData,
	): Result<PendingIntentCreated, GetPendingIntentForAlarmError> {
		return Result.runCatching(
			{ exception -> AlarmControllerErrorSet.Unknown(internalErrorMessage = exception.toString()) }
		) {
			val intent = intentAsAlarmActionData(
				alarmData = alarmData,
				alarmTriggerTime = alarmTriggerTime,
				receiverClass = receiverClass,
			)
			val pendingIntentForAlarm = PendingIntent.getBroadcast(
				context,
				alarmData.id,
				intent,
				PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
			)
			val intentForAlarmMetaData = Intent(intent).apply {
				setClass(context, AlarmInfoNotification::class.java)
			}
			val pendingIntentForAlarmInfo = PendingIntent.getBroadcast(
				context,
				alarmTriggerTime.toInt(),
				intentForAlarmMetaData,
				PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
			)
			PendingIntentCreated(
				infoPendingIntent = pendingIntentForAlarmInfo,
				alarmPendingIntent = pendingIntentForAlarm,
			)
		}
	}

	private fun cancelPendingIntentReceiver(baseIntent: Intent, intentRequestCode: Int) {
		val pendingIntent = PendingIntent.getBroadcast(
			context,
			intentRequestCode,
			baseIntent,
			PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_NO_CREATE,
		)
		pendingIntent?.let { alarmManager.cancel(it) }
	}

	private fun intentAsAlarmActionData(
		alarmData: AlarmData,
		alarmTriggerTime: Long,
		receiverClass: Class<out BroadcastReceiver>,
	): Intent {
		val intent = Intent(ALARM_ACTION)
		val intentData = AlarmActivityIntentData(
			startTimeForDb = alarmData.startTime,
			alarmTriggerTime = alarmTriggerTime,
			endTime = alarmData.endTime,
			message = alarmData.message,
			alarmIdInDb = alarmData.id,
			ringDurationInMin = alarmData.ringDurationInMin,
		)
		intent.setClass(context, receiverClass)
		intent.putExtra("intentData", intentData)
		intent.putExtra("alarmIdInDb", alarmData.id)
		return intent
	}

	private companion object {
		const val MAX_CANCEL_ATTEMPTS = 5
	}
}
