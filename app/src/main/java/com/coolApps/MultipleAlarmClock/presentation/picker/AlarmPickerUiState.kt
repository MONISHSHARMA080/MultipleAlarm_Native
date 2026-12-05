package com.coolApps.MultipleAlarmClock.presentation.picker

import com.coolApps.MultipleAlarmClock.data.local.AlarmData
import com.coolApps.MultipleAlarmClock.data.local.AlarmDataValidationResult
import com.coolApps.MultipleAlarmClock.data.model.AlarmSound
import com.coolApps.MultipleAlarmClock.data.paywall.PaywallTriggerType
import com.coolApps.MultipleAlarmClock.presentation.util.Permissions.PermissionStep
import java.time.DayOfWeek
import java.time.ZonedDateTime
import java.time.temporal.ChronoUnit

sealed interface AlarmEditorMode {
	data class Create(val preset: AlarmData? = null) : AlarmEditorMode
	data class Edit(val alarm: AlarmData) : AlarmEditorMode
}

sealed interface AlarmCompletionAction {
	data class Saved(val alarmData: AlarmData) : AlarmCompletionAction
	data object Deleted : AlarmCompletionAction
}

data class AlarmPickerUiState(
	val alarmData: AlarmData = AlarmData(
		startTime = ZonedDateTime.now()
			.plusMinutes(1)
			.truncatedTo(ChronoUnit.MINUTES)
			.toInstant()
			.toEpochMilli(),
		endTime = ZonedDateTime.now()
			.plusMinutes(45)
			.truncatedTo(ChronoUnit.MINUTES)
			.toInstant()
			.toEpochMilli(),
		message = "",
		frequencyInMin = 5,
		sound = null,
		isReadyToUse = true
	),
	val validationResult: AlarmDataValidationResult = AlarmDataValidationResult.Success,
	val isLoading: Boolean = false,
	val areAllPermissionsGranted: Boolean = false,
	val initialAlarm: AlarmData? = null,
	val showPermissionDialog: Boolean = false,
	val missingSteps: List<PermissionStep> = emptyList(),
	val paywallTriggerType: PaywallTriggerType? = null,
	val pendingRepeatDay: DayOfWeek? = null,
	val pendingSound: AlarmSound? = null,
	val pendingRingDuration: Long? = null,
	val completedAction: AlarmCompletionAction? = null,
	val soundSelectionCompletedGoBack: Boolean = false,
)