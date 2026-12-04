package com.coolApps.MultipleAlarmClock.presentation.onboarding.v4

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AlarmOff
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.automirrored.rounded.DirectionsRun
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.rounded.Coffee
import androidx.compose.material.icons.rounded.HearingDisabled
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberSliderState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.coolApps.MultipleAlarmClock.R
import com.coolApps.MultipleAlarmClock.presentation.onboarding.expressive.ExpressiveChoiceCard
import com.coolApps.MultipleAlarmClock.presentation.onboarding.expressive.ExpressiveOnboardingState
import kotlin.math.roundToInt

private const val SLIDER_MIN_STOP = 1
private const val SLIDER_MAX_STOP = 5
private const val SLIDER_SPAN = (SLIDER_MAX_STOP - SLIDER_MIN_STOP).toFloat()
private const val SLIDER_STEPS_COUNT = 3
private val INERTIA_LEVEL_LABELS = listOf(
	R.string.onb_b4_s3_level_1,
	R.string.onb_b4_s3_level_2,
	R.string.onb_b4_s3_level_3,
	R.string.onb_b4_s3_level_4,
	R.string.onb_b4_s3_level_5,
)

@Composable
internal fun V4ConfessionStep(
	selectedIndex: Int,
	onSelect: (Int) -> Unit,
	modifier: Modifier = Modifier,
) {
	val options = listOf(
		Triple(first = R.string.onb_b4_s1_opt1_title, second = R.string.onb_b4_s1_opt1_sub, third = Icons.Rounded.AlarmOff),
		Triple(first = R.string.onb_b4_s1_opt2_title, second = R.string.onb_b4_s1_opt2_sub, third = Icons.Rounded.Bedtime),
		Triple(first = R.string.onb_b4_s1_opt3_title, second = R.string.onb_b4_s1_opt3_sub, third = Icons.Rounded.HearingDisabled),
		Triple(first = R.string.onb_b4_s1_opt4_title, second = R.string.onb_b4_s1_opt4_sub, third = Icons.Rounded.NotificationsActive),
	)
	Column(
		modifier = modifier
			.fillMaxSize()
			.verticalScroll(rememberScrollState())
			.padding(horizontal = 20.dp, vertical = 12.dp),
		verticalArrangement = Arrangement.spacedBy(12.dp),
	) {
		V4StepHeader(
			title = stringResource(R.string.onb_b4_s1_title),
			subtitle = stringResource(R.string.onb_b4_s1_subtitle),
		)
		options.forEachIndexed { index, (titleRes, subRes, icon) ->
			ExpressiveChoiceCard(
				title = stringResource(titleRes),
				subtitle = stringResource(subRes),
				leadingIcon = icon,
				isSelected = selectedIndex == index,
				onClick = { onSelect(index) },
			)
		}
	}
}

@Composable
internal fun V4ReclaimGoalStep(
	selectedIndex: Int,
	onSelect: (Int) -> Unit,
	modifier: Modifier = Modifier,
) {
	val options = listOf(
		Triple(first = R.string.onb_b4_s2_opt1_title, second = R.string.onb_b4_s2_opt1_sub, third = Icons.Rounded.Coffee),
		Triple(first = R.string.onb_b4_s2_opt2_title, second = R.string.onb_b4_s2_opt2_sub, third = Icons.Rounded.Schedule),
		Triple(first = R.string.onb_b4_s2_opt3_title, second = R.string.onb_b4_s2_opt3_sub, third = Icons.AutoMirrored.Rounded.DirectionsRun),
		Triple(first = R.string.onb_b4_s2_opt4_title, second = R.string.onb_b4_s2_opt4_sub, third = Icons.AutoMirrored.Rounded.MenuBook),
	)
	Column(
		modifier = modifier
			.fillMaxSize()
			.verticalScroll(rememberScrollState())
			.padding(horizontal = 20.dp, vertical = 12.dp),
		verticalArrangement = Arrangement.spacedBy(12.dp),
	) {
		V4StepHeader(
			title = stringResource(R.string.onb_b4_s2_title),
			subtitle = stringResource(R.string.onb_b4_s2_subtitle),
		)
		options.forEachIndexed { index, (titleRes, subRes, icon) ->
			ExpressiveChoiceCard(
				title = stringResource(titleRes),
				subtitle = stringResource(subRes),
				leadingIcon = icon,
				isSelected = selectedIndex == index,
				onClick = { onSelect(index) },
			)
		}
	}
}

@Composable
internal fun V4InertiaSlidersStep(
	state: ExpressiveOnboardingState,
	onUpdateState: ((ExpressiveOnboardingState) -> ExpressiveOnboardingState) -> Unit,
	modifier: Modifier = Modifier,
) {
	Column(
		modifier = modifier
			.fillMaxSize()
			.verticalScroll(rememberScrollState())
			.padding(horizontal = 20.dp, vertical = 12.dp),
		verticalArrangement = Arrangement.spacedBy(16.dp),
	) {
		V4StepHeader(
			title = stringResource(R.string.onb_b4_s3_title),
			subtitle = stringResource(R.string.onb_b4_s3_subtitle),
		)
		FiveStopInertiaSliderCard(
			label = stringResource(R.string.onb_b4_s3_habit_label),
			stopValue = state.dismissalHabit,
			onStopChange = { level ->
				onUpdateState { current ->
					current.copy(dismissalHabit = level, deepSleepLevel = level)
				}
			},
		)
		FiveStopInertiaSliderCard(
			label = stringResource(R.string.onb_b4_s3_sound_label),
			stopValue = state.soundSensitivity,
			onStopChange = { level ->
				onUpdateState { current ->
					current.copy(soundSensitivity = level, volumeTrapLevel = level)
				}
			},
		)
		FiveStopInertiaSliderCard(
			label = stringResource(R.string.onb_b4_s3_runway_label),
			stopValue = state.wakeRunway,
			onStopChange = { level ->
				onUpdateState { current -> current.copy(wakeRunway = level) }
			},
		)
	}
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun FiveStopInertiaSliderCard(
	label: String,
	stopValue: Int,
	onStopChange: (Int) -> Unit,
	modifier: Modifier = Modifier,
) {
	val haptics = LocalHapticFeedback.current
	val clamped = stopValue.coerceIn(minimumValue = SLIDER_MIN_STOP, maximumValue = SLIDER_MAX_STOP)
	val normalized = ((clamped - SLIDER_MIN_STOP) / SLIDER_SPAN).coerceIn(minimumValue = 0f, maximumValue = 1f)
	val sliderState = rememberSliderState(value = normalized, steps = SLIDER_STEPS_COUNT)
	sliderState.value = normalized

	Surface(
		modifier = modifier.fillMaxWidth(),
		shape = RoundedCornerShape(24.dp),
		color = MaterialTheme.colorScheme.surfaceContainerLow,
	) {
		Column(
			modifier = Modifier
				.fillMaxWidth()
				.padding(horizontal = 18.dp, vertical = 14.dp),
			verticalArrangement = Arrangement.spacedBy(6.dp),
		) {
			SliderValueHeader(label = label, valueText = inertiaLevelLabel(clamped))
			Slider(
				state = sliderState,
				onValueChange = { fraction ->
					val snapped = (SLIDER_MIN_STOP + fraction * SLIDER_SPAN)
						.roundToInt()
						.coerceIn(minimumValue = SLIDER_MIN_STOP, maximumValue = SLIDER_MAX_STOP)
					if (snapped != clamped) {
						haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
						onStopChange(snapped)
					}
				},
				modifier = Modifier.fillMaxWidth(),
			)
		}
	}
}

@Composable
private fun SliderValueHeader(
	label: String,
	valueText: String,
	modifier: Modifier = Modifier,
) {
	Row(
		modifier = modifier.fillMaxWidth(),
		horizontalArrangement = Arrangement.SpaceBetween,
		verticalAlignment = Alignment.CenterVertically,
	) {
		Text(
			text = label,
			style = MaterialTheme.typography.titleSmall,
			modifier = Modifier.weight(1f),
		)
		Text(
			text = valueText,
			style = MaterialTheme.typography.labelLarge,
			color = MaterialTheme.colorScheme.primary,
		)
	}
}

@Composable
internal fun V4StepHeader(
	title: String,
	subtitle: String,
	modifier: Modifier = Modifier,
) {
	Column(
		modifier = modifier
			.fillMaxWidth()
			.padding(bottom = 4.dp),
		verticalArrangement = Arrangement.spacedBy(6.dp),
	) {
		Text(
			text = title,
			style = MaterialTheme.typography.headlineMedium,
		)
		Text(
			text = subtitle,
			style = MaterialTheme.typography.bodyLarge,
			color = MaterialTheme.colorScheme.onSurfaceVariant,
		)
	}
}

@ReadOnlyComposable
@Composable
private fun inertiaLevelLabel(level: Int): String {
	val index = (level - SLIDER_MIN_STOP).coerceIn(
		minimumValue = 0,
		maximumValue = INERTIA_LEVEL_LABELS.lastIndex,
	)
	return stringResource(INERTIA_LEVEL_LABELS[index])
}
