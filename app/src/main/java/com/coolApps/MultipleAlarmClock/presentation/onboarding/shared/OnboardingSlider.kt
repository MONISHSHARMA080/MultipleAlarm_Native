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
	val span = (valueRange.endInclusive - valueRange.start).takeIf { it > 0f } ?: 1f
	val normalized = ((value - valueRange.start) / span).coerceIn(minimumValue = 0f, maximumValue = 1f)
	val sliderState = rememberSliderState(
		value = normalized,
		steps = steps,
	)
	sliderState.value = normalized
	Slider(
		state = sliderState,
		onValueChange = { fraction -> onValueChange(valueRange.start + fraction * span) },
		modifier = modifier,
	)
}
