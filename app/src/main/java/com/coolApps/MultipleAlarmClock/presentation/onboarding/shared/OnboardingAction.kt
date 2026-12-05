package com.coolApps.MultipleAlarmClock.presentation.onboarding.shared

import com.coolApps.MultipleAlarmClock.data.local.AlarmData

sealed interface OnboardingAction {
	data class SetStartTime(val hour: Int, val minute: Int) : OnboardingAction
	data class SetWindowMinutes(val minutes: Int) : OnboardingAction
	data class SetIntervalMinutes(val minutes: Long) : OnboardingAction
	data class SetAlarmCountBucket(val bucket: Int) : OnboardingAction
	data class SelectTrap(val trap: MorningTrap) : OnboardingAction
	data class SetSavedAlarm(val alarm: AlarmData, val flowId: String) : OnboardingAction
	data object RefreshPermissions : OnboardingAction
	data class FinishOnboarding(val flowId: String) : OnboardingAction
	data class TrackStepViewed(
		val flowId: String,
		val stepName: String,
		val stepIndex: Int,
	) : OnboardingAction
}
