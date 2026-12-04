package com.coolApps.MultipleAlarmClock.presentation.onboarding.shared

import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberSliderState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.coolApps.MultipleAlarmClock.R
import kotlin.math.roundToInt

private const val MIN_WINDOW_MINUTES = 10
private const val MAX_WINDOW_MINUTES = 60
private const val WINDOW_STEP_MINUTES = 5
private const val MAX_VISIBLE_BEADS = 8
private val INTERVAL_STEPS = listOf(1L, 2L, 3L, 5L, 10L)

@Composable
fun AlarmStretcherControl(
	state: OnboardingSharedState,
	onWindowChange: (Int) -> Unit,
	onIntervalChange: (Long) -> Unit,
	modifier: Modifier = Modifier,
) {
	val totalAlarms = state.alarmCount()
	val visibleBeads = state.previewRingTimes(maxVisible = MAX_VISIBLE_BEADS)
	val overflowCount = (totalAlarms - visibleBeads.size).coerceAtLeast(0)

	Surface(
		shape = RoundedCornerShape(24.dp),
		color = MaterialTheme.colorScheme.surfaceContainer,
		modifier = modifier.fillMaxWidth(),
	) {
		Column(
			modifier = Modifier.padding(20.dp),
			verticalArrangement = Arrangement.spacedBy(16.dp),
		) {
			StretcherHeader(totalAlarms = totalAlarms, rangeLabel = state.formattedRange())
			RingBeadsRow(beads = visibleBeads, overflowCount = overflowCount)
			WindowSliderSection(
				windowMinutes = state.windowMinutes,
				onWindowChange = onWindowChange,
			)
			IntervalSliderSection(
				intervalMinutes = state.intervalMinutes,
				onIntervalChange = onIntervalChange,
			)
		}
	}
}

@Composable
private fun StretcherHeader(
	totalAlarms: Int,
	rangeLabel: String,
) {
	Row(
		modifier = Modifier.fillMaxWidth(),
		horizontalArrangement = Arrangement.SpaceBetween,
		verticalAlignment = Alignment.CenterVertically,
	) {
		AnimatedContent(targetState = totalAlarms, label = "stretcherAlarmCount") { count ->
			Text(
				text = stringResource(R.string.onb_a_stretcher_counter, count),
				style = MaterialTheme.typography.titleMedium,
				color = MaterialTheme.colorScheme.primary,
			)
		}
		Text(
			text = rangeLabel,
			style = MaterialTheme.typography.labelMedium,
			color = MaterialTheme.colorScheme.onSurfaceVariant,
		)
	}
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun RingBeadsRow(
	beads: List<String>,
	overflowCount: Int,
) {
	FlowRow(
		horizontalArrangement = Arrangement.spacedBy(6.dp),
		verticalArrangement = Arrangement.spacedBy(6.dp),
		modifier = Modifier.fillMaxWidth(),
	) {
		beads.forEach { label ->
			BeadChip(
				text = label,
				isHighlight = false,
			)
		}
		if (overflowCount > 0) {
			BeadChip(
				text = stringResource(R.string.onb_a_stretcher_more_beads, overflowCount),
				isHighlight = true,
			)
		}
	}
}

@Composable
private fun BeadChip(
	text: String,
	isHighlight: Boolean,
) {
	val containerColor = if (isHighlight) {
		MaterialTheme.colorScheme.primaryContainer
	} else {
		MaterialTheme.colorScheme.surfaceContainerHighest
	}
	val contentColor = if (isHighlight) {
		MaterialTheme.colorScheme.onPrimaryContainer
	} else {
		MaterialTheme.colorScheme.onSurface
	}
	Surface(
		shape = RoundedCornerShape(12.dp),
		color = containerColor,
	) {
		Text(
			text = text,
			style = MaterialTheme.typography.labelSmall,
			color = contentColor,
			modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
		)
	}
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun WindowSliderSection(
	windowMinutes: Int,
	onWindowChange: (Int) -> Unit,
) {
	val haptics = LocalHapticFeedback.current
	val span = (MAX_WINDOW_MINUTES - MIN_WINDOW_MINUTES).toFloat()
	val normalized = ((windowMinutes - MIN_WINDOW_MINUTES) / span).coerceIn(minimumValue = 0f, maximumValue = 1f)
	val sliderState = rememberSliderState(value = normalized)
	sliderState.value = normalized

	Column(modifier = Modifier.fillMaxWidth()) {
		SliderLabelRow(
			label = stringResource(R.string.onb_a_stretcher_window_label),
			valueText = stringResource(R.string.onb_a_stretcher_window_value, windowMinutes),
		)
		Spacer(modifier = Modifier.height(4.dp))
		Slider(
			state = sliderState,
			onValueChange = { fraction ->
				val rawMinutes = MIN_WINDOW_MINUTES + (fraction * span)
				val snapped = ((rawMinutes / WINDOW_STEP_MINUTES).roundToInt() * WINDOW_STEP_MINUTES)
					.coerceIn(minimumValue = MIN_WINDOW_MINUTES, maximumValue = MAX_WINDOW_MINUTES)
				if (snapped != windowMinutes) {
					haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
					onWindowChange(snapped)
				}
			},
			modifier = Modifier.fillMaxWidth(),
		)
	}
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun IntervalSliderSection(
	intervalMinutes: Long,
	onIntervalChange: (Long) -> Unit,
) {
	val haptics = LocalHapticFeedback.current
	val maxIndex = (INTERVAL_STEPS.size - 1).toFloat()
	val currentIndex = INTERVAL_STEPS.indexOf(intervalMinutes).coerceAtLeast(0)
	val normalized = (currentIndex / maxIndex).coerceIn(minimumValue = 0f, maximumValue = 1f)
	val sliderState = rememberSliderState(value = normalized)
	sliderState.value = normalized

	Column(modifier = Modifier.fillMaxWidth()) {
		SliderLabelRow(
			label = stringResource(R.string.onb_a_stretcher_interval_label),
			valueText = stringResource(R.string.onb_a_stretcher_interval_value, intervalMinutes),
		)
		Spacer(modifier = Modifier.height(4.dp))
		Slider(
			state = sliderState,
			onValueChange = { fraction ->
				val idx = (fraction * maxIndex).roundToInt().coerceIn(minimumValue = 0, maximumValue = INTERVAL_STEPS.lastIndex)
				val picked = INTERVAL_STEPS[idx]
				if (picked != intervalMinutes) {
					haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
					onIntervalChange(picked)
				}
			},
			modifier = Modifier.fillMaxWidth(),
		)
	}
}

@Composable
private fun SliderLabelRow(
	label: String,
	valueText: String,
) {
	Row(
		modifier = Modifier.fillMaxWidth(),
		horizontalArrangement = Arrangement.SpaceBetween,
		verticalAlignment = Alignment.CenterVertically,
	) {
		Text(
			text = label,
			style = MaterialTheme.typography.bodyMedium,
			color = MaterialTheme.colorScheme.onSurfaceVariant,
		)
		Text(
			text = valueText,
			style = MaterialTheme.typography.labelLarge,
			color = MaterialTheme.colorScheme.onSurface,
		)
	}
}
