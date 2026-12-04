package com.coolApps.MultipleAlarmClock.presentation.onboarding.shared

import java.time.DayOfWeek

sealed interface OnboardingAction {
	sealed interface Schedule : OnboardingAction
	sealed interface Profile : OnboardingAction
	sealed interface Effect : OnboardingAction

	data class SetStartTime(val hour: Int, val minute: Int) : Schedule
	data class SetWindowMinutes(val minutes: Int) : Schedule
	data class SetIntervalMinutes(val minutes: Long) : Schedule
	data class ToggleRepeatDay(val day: DayOfWeek) : Schedule
	data class SetRepeatDays(val days: Set<DayOfWeek>) : Schedule
	data class SetWakeUpMessage(val message: String) : Schedule
	data object ApplyArchetypeDefaults : Schedule

	data class SetSnoozeScore(val score: Float) : Profile
	data class SetBrainFogScore(val score: Float) : Profile
	data class ToggleTrap(val trap: MorningTrap) : Profile
	data class SelectPrimaryTrap(val trap: MorningTrap) : Profile
	data class SetMascotTone(val tone: MascotTone) : Profile
	data class SetManualAlarmCount(val label: String) : Profile
	data class SetSoundVibe(val index: Int) : Profile
	data class SetRandomizeSounds(val isEnabled: Boolean) : Profile

	data object RefreshPermissions : Effect
	data class TrackStepViewed(
		val flowId: String,
		val stepName: String,
		val stepIndex: Int,
	) : Effect
	data object SaveAlarm : Effect
	data object FinishOnboarding : Effect
}
