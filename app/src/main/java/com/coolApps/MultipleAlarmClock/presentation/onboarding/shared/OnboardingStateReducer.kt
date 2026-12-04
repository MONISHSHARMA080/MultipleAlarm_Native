package com.coolApps.MultipleAlarmClock.presentation.onboarding.shared

import java.time.DayOfWeek

private const val MIN_HOUR = 0
private const val MAX_HOUR = 23
private const val MIN_MINUTE = 0
private const val MAX_MINUTE = 59
private const val MIN_WINDOW_MIN = 5
private const val MAX_WINDOW_MIN = 120
private const val MIN_INTERVAL_MIN = 1L
private const val MAX_INTERVAL_MIN = 30L
private const val MIN_SCORE = 0f
private const val MAX_SCORE = 1f

internal fun reduceOnboardingState(
	state: OnboardingSharedState,
	action: OnboardingAction,
): OnboardingSharedState = reduceScheduleAction(state, action)
	?: reduceProfileAction(state, action)
	?: state

private fun reduceScheduleAction(
	state: OnboardingSharedState,
	action: OnboardingAction,
): OnboardingSharedState? = when (action) {
	is OnboardingAction.SetStartTime -> state.copy(
		startHour = action.hour.coerceIn(minimumValue = MIN_HOUR, maximumValue = MAX_HOUR),
		startMinute = action.minute.coerceIn(minimumValue = MIN_MINUTE, maximumValue = MAX_MINUTE),
	)
	is OnboardingAction.SetWindowMinutes -> state.copy(
		windowMinutes = action.minutes.coerceIn(minimumValue = MIN_WINDOW_MIN, maximumValue = MAX_WINDOW_MIN),
	)
	is OnboardingAction.SetIntervalMinutes -> state.copy(
		intervalMinutes = action.minutes.coerceIn(minimumValue = MIN_INTERVAL_MIN, maximumValue = MAX_INTERVAL_MIN),
	)
	is OnboardingAction.ToggleRepeatDay -> {
		val updated = if (action.day in state.repeatDays) state.repeatDays - action.day else state.repeatDays + action.day
		state.copy(repeatDays = updated)
	}
	OnboardingAction.SelectWeekdays -> state.copy(repeatDays = DEFAULT_WEEKDAYS)
	OnboardingAction.SelectEveryDay -> state.copy(repeatDays = DayOfWeek.entries.toSet())
	OnboardingAction.SelectOnce -> state.copy(repeatDays = emptySet())
	is OnboardingAction.SetWakeUpMessage -> state.copy(wakeUpMessage = action.message)
	else -> null
}

private fun reduceProfileAction(
	state: OnboardingSharedState,
	action: OnboardingAction,
): OnboardingSharedState? = when (action) {
	is OnboardingAction.SetSnoozeScore -> state.copy(
		snoozeScore = action.score.coerceIn(minimumValue = MIN_SCORE, maximumValue = MAX_SCORE),
	)
	is OnboardingAction.SetBrainFogScore -> state.copy(
		brainFogScore = action.score.coerceIn(minimumValue = MIN_SCORE, maximumValue = MAX_SCORE),
	)
	is OnboardingAction.SelectTrap -> state.copy(primaryTrap = action.trap, selectedTraps = setOf(action.trap))
	is OnboardingAction.ToggleTrap -> {
		val updated = if (action.trap in state.selectedTraps) state.selectedTraps - action.trap else state.selectedTraps + action.trap
		val primary = updated.firstOrNull() ?: state.primaryTrap
		state.copy(selectedTraps = updated, primaryTrap = primary)
	}
	is OnboardingAction.SelectMascotTone -> state.copy(mascotTone = action.tone)
	is OnboardingAction.SetManualAlarmCount -> state.copy(manualAlarmCountLabel = action.label)
	OnboardingAction.ApplyArchetypeDefaults -> {
		val archetype = state.resolvedArchetype()
		state.copy(
			windowMinutes = archetype.recommendedWindowMinutes,
			intervalMinutes = archetype.recommendedIntervalMinutes,
		)
	}
	else -> null
}
