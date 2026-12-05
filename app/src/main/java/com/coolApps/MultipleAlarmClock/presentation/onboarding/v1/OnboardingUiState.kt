package com.coolApps.MultipleAlarmClock.presentation.onboarding.v1

import com.coolApps.MultipleAlarmClock.data.local.AlarmData
import com.coolApps.MultipleAlarmClock.presentation.util.Permissions.PermissionStep

data class OnboardingUiState(
	val step: OnboardingStep = OnboardingStep.ValueHookQuickAlarm,
	val selectedPreset: WakeUpPreset = WakeUpPreset.SEVEN_AM,
	val isSavingAlarm: Boolean = false,
	val missingSteps: List<PermissionStep> = emptyList(),
	val isNotificationPermissionGranted: Boolean = false,
	val alarmData: AlarmData? = null,
)
