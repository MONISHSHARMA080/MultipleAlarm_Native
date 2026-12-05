package com.coolApps.MultipleAlarmClock.ErrorHandling

import android.content.Context
import android.util.Log
import com.coolApps.MultipleAlarmClock.di.ApplicationContext
import com.coolApps.MultipleAlarmClock.domain.model.AlarmControllerError
import com.coolApps.MultipleAlarmClock.presentation.util.getDetailedDebugString
import com.coolApps.MultipleAlarmClock.util.Analytics
import com.coolApps.MultipleAlarmClock.util.NotificationChannelType
import com.coolApps.MultipleAlarmClock.util.NotificationHandler
import com.coolApps.MultipleAlarmClock.util.Result
import dev.zacsweers.metro.Inject

@Inject
class ErrorHandler(
	@ApplicationContext private val context: Context,
	private val notificationHandler: NotificationHandler,
	private val analytics: Analytics,
) {

	fun handleError(error: Result.Failure<AlarmControllerError>) {
		logD("got an error messageToDisplay to user:${error.errorClass} and internalErrorMessage:${error.errorClass.internalErrorMessage}")
		val resolvedMessage = error.errorClass.messageToDisplayUser.asString(context)
		val resolvedTitle = error.errorClass.titleToDisplayUser.asString(context)
		val internalErrorMessage = error.errorClass.internalErrorMessage
		notifyUserAboutError(
			displayMessage = resolvedMessage,
			displayTitle = resolvedTitle,
			internalErrorMessage = internalErrorMessage,
			errorClassName = error.errorClass.getDetailedDebugString(context),
		)
	}

	fun handleError(
		displayMessage: String,
		displayTitle: String,
		internalErrorMessage: String,
		errorClassName: String,
	) {
		notifyUserAboutError(
			displayMessage = displayMessage,
			displayTitle = displayTitle,
			internalErrorMessage = internalErrorMessage,
			errorClassName = errorClassName,
		)
	}

	private fun notifyUserAboutError(
		displayMessage: String,
		displayTitle: String,
		internalErrorMessage: String,
		errorClassName: String,
	) {
		val notification = notificationHandler.build(
			notificationChannel = NotificationChannelType.ErrorChannel,
			notificationTitle = displayTitle,
			notificationText = displayMessage,
		)
		notificationHandler.show(notification)

		analytics.captureEvent(
			"Error occurred",
			mapOf(
				"error message displayed to user" to displayMessage,
				"internal error message" to internalErrorMessage,
				"error class name" to errorClassName,
			),
		)
	}

	private fun logD(msg: String) {
		Log.d("AAAAAA", "[ErrorHandling] $msg")
	}
}
