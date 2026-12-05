@file:Suppress("OneTopLevelClassOrObjectPerFile")

package com.coolApps.MultipleAlarmClock.domain.model

import com.coolApps.MultipleAlarmClock.R
import com.coolApps.MultipleAlarmClock.util.UiText

sealed interface AlarmControllerError {
	val messageToDisplayUser: UiText
	val titleToDisplayUser: UiText
	val internalErrorMessage: String get() = ""
}

/** Legal failures for [AlarmScheduler.schedule]. */
sealed interface ScheduleAlarmError : StartAlarmSeriesHandlerError, ResetAlarmError

/** Legal failures for [AndroidAlarmScheduler]. */
sealed interface GetPendingIntentForAlarmError : ScheduleAlarmError

/** Legal failures for [StartAlarmSeriesUseCase]. */
sealed interface StartAlarmSeriesHandlerError : AlarmControllerError

/** Legal failures for a cancelAlarm-style function. */
sealed interface CancelAlarmError : CancelAlarmHandlerError, DeleteAlarmHandlerError

/** Legal failures for [CancelAlarmUseCase]. */
sealed interface CancelAlarmHandlerError : AlarmControllerError

/** Legal failures for [DeleteAlarmUseCase]. */
sealed interface DeleteAlarmHandlerError : AlarmControllerError

/** Legal failures for [AlarmRepository.updateAlarm]. */
sealed interface UpdateAlarmInDbError : AlarmControllerError

sealed interface RescheduleAlarmError : AlarmControllerError

/** Legal failures for [RescheduleAlarmUseCase]. */
sealed interface ResetAlarmError : AlarmControllerError

/** Legal failures for calculating next alarm info. */
sealed interface CalculateNextAlarmInfo : AlarmControllerError

object AlarmControllerErrorSet {

	data class Unknown(
		override val messageToDisplayUser: UiText = defaultErrorToDisplayUser,
		override val titleToDisplayUser: UiText = defaultErrorTitle,
		override val internalErrorMessage: String = "",
	) : GetPendingIntentForAlarmError, CancelAlarmError,
		UpdateAlarmInDbError, RescheduleAlarmError, CalculateNextAlarmInfo {
		override fun toString() = toDebugString()
	}

	data class DatabaseOperationFailed(
		override val messageToDisplayUser: UiText = UiText.StringResource(R.string.error_database_failure),
		override val titleToDisplayUser: UiText = dbErrorTitle,
		override val internalErrorMessage: String = "",
	) : UpdateAlarmInDbError, CancelAlarmHandlerError, DeleteAlarmHandlerError,
		StartAlarmSeriesHandlerError, RescheduleAlarmError, ResetAlarmError {
		override fun toString() = toDebugString()
	}

	data class ValidationFailed(
		override val messageToDisplayUser: UiText = defaultErrorToDisplayUser,
		override val titleToDisplayUser: UiText = alarmErrorTitle,
		override val internalErrorMessage: String = "",
	) : ScheduleAlarmError, CancelAlarmError,
		RescheduleAlarmError, CalculateNextAlarmInfo {
		override fun toString() = toDebugString()
	}

	data class PendingIntentNotFound(
		override val messageToDisplayUser: UiText = UiText.StringResource(R.string.error_alarm_schedule_failed),
		override val titleToDisplayUser: UiText = alarmErrorTitle,
		override val internalErrorMessage: String = "",
	) : ScheduleAlarmError, RescheduleAlarmError {
		override fun toString() = toDebugString()
	}

	data class PendingIntentAlreadyExist(
		override val messageToDisplayUser: UiText = UiText.StringResource(R.string.error_alarm_already_exists),
		override val titleToDisplayUser: UiText = alarmErrorTitle,
		override val internalErrorMessage: String = "",
	) : GetPendingIntentForAlarmError, RescheduleAlarmError {
		override fun toString() = toDebugString()
	}

	data class CancellingAlarmError(
		override val messageToDisplayUser: UiText = UiText.StringResource(R.string.error_alarm_schedule_failed),
		override val titleToDisplayUser: UiText = alarmErrorTitle,
		override val internalErrorMessage: String = "",
	) : CancelAlarmError, StartAlarmSeriesHandlerError,
		RescheduleAlarmError, ResetAlarmError {
		override fun toString() = toDebugString()
	}
}

private val alarmErrorTitle = UiText.StringResource(R.string.error_title_alarm)
private val dbErrorTitle = UiText.StringResource(R.string.error_title_database)
private val defaultErrorTitle = UiText.StringResource(R.string.error_title_generic)
private val defaultErrorToDisplayUser = UiText.StringResource(R.string.error_generic)

fun AlarmControllerError.toDebugString(): String {
	val className = when (this) {
		is AlarmControllerErrorSet.DatabaseOperationFailed -> "DatabaseOperationFailed"
		is AlarmControllerErrorSet.PendingIntentAlreadyExist -> "PendingIntentAlreadyExist"
		is AlarmControllerErrorSet.PendingIntentNotFound -> "PendingIntentNotFound"
		is AlarmControllerErrorSet.Unknown -> "Unknown"
		is AlarmControllerErrorSet.CancellingAlarmError -> "CancellingAlarmError"
		is AlarmControllerErrorSet.ValidationFailed -> "ValidationFailed"
	}
	return "Error_Class:$className, errorMessage:$internalErrorMessage"
}
