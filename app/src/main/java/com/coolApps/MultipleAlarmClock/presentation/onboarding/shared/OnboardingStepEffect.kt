package com.coolApps.MultipleAlarmClock.presentation.onboarding.shared

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState

@Composable
internal fun OnboardingStepEffect(
	stepKey: Any?,
	onEnter: () -> Unit,
) {
	val latestOnEnter by rememberUpdatedState(onEnter)
	DisposableEffect(stepKey) {
		latestOnEnter()
		onDispose {}
	}
}
