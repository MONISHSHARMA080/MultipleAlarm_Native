package com.coolApps.MultipleAlarmClock.presentation.onboarding.shared

import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.coolApps.MultipleAlarmClock.R
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.util.Locale

private val SHORT_TIME_FORMAT: DateTimeFormatter = DateTimeFormatter.ofPattern("h:mm", Locale.US)
private const val MIN_WINDOW_MIN = 10
private const val MAX_WINDOW_MIN = 60
private const val WINDOW_SNAP_STEP = 5
private const val WINDOW_SLIDER_STEPS = 9
private const val MAX_VISIBLE_BEADS = 8
private val INTERVAL_OPTIONS = listOf(1L, 2L, 3L, 5L, 10L)

@Composable
internal fun AlarmStretcherControl(
	startHour: Int,
	startMinute: Int,
	windowMinutes: Int,
	intervalMinutes: Long,
	onWindowChange: (Int) -> Unit,
	onIntervalChange: (Long) -> Unit,
	modifier: Modifier = Modifier,
) {
	val haptic = LocalHapticFeedback.current
	val times = buildPreviewTimes(startHour, startMinute, windowMinutes, intervalMinutes)

	Card(
		shape = RoundedCornerShape(28.dp),
		colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh),
		modifier = modifier.fillMaxWidth(),
	) {
		Column(
			modifier = Modifier.padding(20.dp),
			verticalArrangement = Arrangement.spacedBy(14.dp),
		) {
			StretcherHeader(count = times.size, windowMinutes = windowMinutes, intervalMinutes = intervalMinutes)
			AlarmBeadRow(times = times)
			OnboardingSlider(
				value = windowMinutes.toFloat(),
				valueRange = MIN_WINDOW_MIN.toFloat()..MAX_WINDOW_MIN.toFloat(),
				steps = WINDOW_SLIDER_STEPS,
				onValueChange = { raw ->
				val snapped = ((raw / WINDOW_SNAP_STEP.toFloat()).toInt() * WINDOW_SNAP_STEP)
					.coerceIn(minimumValue = MIN_WINDOW_MIN, maximumValue = MAX_WINDOW_MIN)
				if (snapped != windowMinutes) {
					haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
					onWindowChange(snapped)
				}
			},)
			IntervalSliderRow(
				intervalMinutes = intervalMinutes,
				onIntervalChange = { next ->
					haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
					onIntervalChange(next)
				},
			)
		}
	}
}

@Composable
private fun StretcherHeader(
	count: Int,
	windowMinutes: Int,
	intervalMinutes: Long,
) {
	Row(
		modifier = Modifier.fillMaxWidth(),
		horizontalArrangement = Arrangement.SpaceBetween,
		verticalAlignment = Alignment.CenterVertically,
	) {
		AnimatedContent(targetState = count, label = "alarm_count") { target ->
			Text(
				text = stringResource(R.string.onb_alarms_one_setup, target),
				style = MaterialTheme.typography.titleLarge,
				fontWeight = FontWeight.Bold,
			)
		}
		Text(
			text = stringResource(R.string.onb_window_every_min, windowMinutes, intervalMinutes),
			style = MaterialTheme.typography.labelLarge,
			color = MaterialTheme.colorScheme.primary,
		)
	}
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AlarmBeadRow(times: List<String>) {
	val displayTimes = times.take(MAX_VISIBLE_BEADS)
	FlowRow(
		horizontalArrangement = Arrangement.spacedBy(8.dp),
		verticalArrangement = Arrangement.spacedBy(8.dp),
	) {
		displayTimes.forEach { label ->
			Surface(
				shape = CircleShape,
				color = MaterialTheme.colorScheme.primaryContainer,
			) {
				Text(
					text = label,
					style = MaterialTheme.typography.labelMedium,
					color = MaterialTheme.colorScheme.onPrimaryContainer,
					modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
				)
			}
		}
		if (times.size > displayTimes.size) {
			Surface(
				shape = CircleShape,
				color = MaterialTheme.colorScheme.tertiaryContainer,
			) {
				Text(
					text = stringResource(R.string.onb_more_count, times.size - displayTimes.size),
					style = MaterialTheme.typography.labelMedium,
					color = MaterialTheme.colorScheme.onTertiaryContainer,
					modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
				)
			}
		}
	}
}

@Composable
private fun IntervalSliderRow(
	intervalMinutes: Long,
	onIntervalChange: (Long) -> Unit,
) {
	val index = INTERVAL_OPTIONS.indexOf(intervalMinutes).coerceAtLeast(0).toFloat()
	Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
		Text(
			text = stringResource(R.string.onb_repeat_interval_every, intervalMinutes),
			style = MaterialTheme.typography.labelLarge,
			color = MaterialTheme.colorScheme.onSurfaceVariant,
		)
		OnboardingSlider(
			value = index,
			valueRange = 0f..INTERVAL_OPTIONS.lastIndex.toFloat(),
			steps = INTERVAL_OPTIONS.size - 2,
			onValueChange = { idx ->
			val chosen = INTERVAL_OPTIONS[idx.toInt().coerceIn(INTERVAL_OPTIONS.indices)]
			if (chosen != intervalMinutes) onIntervalChange(chosen)
		},)
	}
}

private fun buildPreviewTimes(
	startHour: Int,
	startMinute: Int,
	windowMinutes: Int,
	intervalMinutes: Long,
): List<String> {
	val step = intervalMinutes.toInt().coerceAtLeast(1)
	val start = LocalTime.of(startHour.coerceIn(minimumValue = 0, maximumValue = 23), startMinute.coerceIn(minimumValue = 0, maximumValue = 59))
	val result = mutableListOf<String>()
	var offset = 0
	while (offset <= windowMinutes) {
		result.add(start.plusMinutes(offset.toLong()).format(SHORT_TIME_FORMAT))
		offset += step
	}
	return result
}
