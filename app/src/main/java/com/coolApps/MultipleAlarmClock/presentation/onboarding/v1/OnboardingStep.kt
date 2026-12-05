package com.coolApps.MultipleAlarmClock.presentation.onboarding.v1

enum class OnboardingStep {
	ValueHookQuickAlarm,
	Permission;

	override fun toString(): String = when (this) {
		ValueHookQuickAlarm -> "ValueHookQuickAlarm"
		Permission -> "Permission"
	}
}
