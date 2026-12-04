package com.coolApps.MultipleAlarmClock.presentation.onboarding.shared

import java.time.DayOfWeek

sealed interface OnboardingAction {
	data class SetStartTime(val hour: Int, val minute: Int) : OnboardingAction
	data class SetWindowMinutes(val minutes: Int) : OnboardingAction
	data class SetIntervalMinutes(val minutes: Long) : OnboardingAction
	data class ToggleRepeatDay(val day: DayOfWeek) : OnboardingAction
	data object SelectWeekdays : OnboardingAction
	data object SelectEveryDay : OnboardingAction
	data object SelectOnce : OnboardingAction
	data class SetWakeUpMessage(val message: String) : OnboardingAction
	data class SetSnoozeScore(val score: Float) : OnboardingAction
	data class SetBrainFogScore(val score: Float) : OnboardingAction
	data class SelectTrap(val trap: MorningTrap) : OnboardingAction
	data class ToggleTrap(val trap: MorningTrap) : OnboardingAction
	data class SelectMascotTone(val tone: MascotTone) : OnboardingAction
	data class SetManualAlarmCount(val label: String) : OnboardingAction
	data object ApplyArchetypeDefaults : OnboardingAction
	data object RefreshPermissions : OnboardingAction
	data class SaveAlarm(val variantTag: String) : OnboardingAction
	data class MarkFinished(val variantTag: String) : OnboardingAction
	data class TrackStep(val variantTag: String, val stepName: String) : OnboardingAction
}
