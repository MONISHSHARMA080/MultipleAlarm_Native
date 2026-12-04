package com.coolApps.MultipleAlarmClock.presentation.onboarding.shared

import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Slider
import androidx.compose.material3.rememberSliderState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun OnboardingSlider(
	value: Float,
	valueRange: ClosedFloatingPointRange<Float>,
	onValueChange: (Float) -> Unit,
	modifier: Modifier = Modifier,
	steps: Int = 0,
) {
	val sliderState = rememberSliderState(
		value = value,
		steps = steps,
		valueRange = valueRange,
	)
	sliderState.value = value
	Slider(
		state = sliderState,
		onValueChange = onValueChange,
		modifier = modifier,
	)
}
