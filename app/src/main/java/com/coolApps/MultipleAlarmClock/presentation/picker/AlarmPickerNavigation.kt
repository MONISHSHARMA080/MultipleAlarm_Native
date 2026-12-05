package com.coolApps.MultipleAlarmClock.presentation.picker

import androidx.compose.runtime.Immutable
import com.coolApps.MultipleAlarmClock.data.local.AlarmData
import com.coolApps.MultipleAlarmClock.data.paywall.PaywallTriggerType

@Immutable
data class AlarmPickerNavigation(
	val onAlarmSave: (AlarmData) -> Unit,
	val onAlarmDelete: () -> Unit,
	val onCancel: () -> Unit,
	val onNavigateToSoundList: () -> Unit,
	val onNavigateToMissionList: () -> Unit,
	val onShowPaywall: (PaywallTriggerType) -> Unit,
)
