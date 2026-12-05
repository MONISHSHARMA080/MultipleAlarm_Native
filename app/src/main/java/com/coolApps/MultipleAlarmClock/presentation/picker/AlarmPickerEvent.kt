package com.coolApps.MultipleAlarmClock.presentation.picker

import androidx.compose.runtime.Immutable
import java.time.DayOfWeek
import java.time.LocalDate

@Immutable
sealed interface AlarmPickerEvent {
	sealed interface Field : AlarmPickerEvent
	sealed interface Action : AlarmPickerEvent

	data class StartTimeChanged(val millis: Long) : Field
	data class EndTimeChanged(val millis: Long) : Field
	data class FrequencyChanged(val minutes: Long) : Field
	data class RingDurationChanged(val minutes: Long) : Field
	data class MessageChanged(val message: String) : Field
	data class AlarmVolumeChanged(val volume: Float?) : Field
	data class RepeatDayToggled(val day: DayOfWeek) : Field
	data class DateSelected(val date: LocalDate) : Field

	data object SetAlarmClicked : Action
	data object DeleteClicked : Action
	data object PermissionsChecked : Action
	data object PermissionDialogDismissed : Action
	data object OperationConsumed : Action
	data object PaywallTriggerConsumed : Action
	data class MissionRowClicked(val isEdit: Boolean) : Action
	data class EventTracked(val name: String, val properties: Map<String, Any>) : Action
}
