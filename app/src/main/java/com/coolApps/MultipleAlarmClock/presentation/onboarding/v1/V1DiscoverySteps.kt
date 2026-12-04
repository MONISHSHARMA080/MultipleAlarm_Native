package com.coolApps.MultipleAlarmClock.presentation.onboarding.v1

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RangeSlider
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.rememberRangeSliderState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.coolApps.MultipleAlarmClock.R
import com.coolApps.MultipleAlarmClock.presentation.onboarding.expressive.ExpressiveChoiceCard
import com.coolApps.MultipleAlarmClock.presentation.onboarding.expressive.ExpressiveOnboardingState
import com.coolApps.MultipleAlarmClock.presentation.onboarding.expressive.formattedWindow
import com.coolApps.MultipleAlarmClock.presentation.onboarding.expressive.ringCount
import kotlin.math.roundToInt

private const val SLIDER_MIN_MINUTES = 240
private const val SLIDER_MAX_MINUTES = 660
private const val SLIDER_STEP_MINUTES = 5
private const val MIN_GAP_MINUTES = 15
private const val INTERVAL_3M = 3L
private const val INTERVAL_5M = 5L
private const val INTERVAL_10M = 10L
private const val BUCKET_0_START = 420
private const val BUCKET_0_END = 450
private const val BUCKET_1_START = 390
private const val BUCKET_1_END = 420
private const val BUCKET_2_START = 360
private const val BUCKET_2_END = 390

private data class ConfessionOption(
	val bucket: Int,
	@param:StringRes val titleRes: Int,
	@param:StringRes val subtitleRes: Int,
	val defaultStartMin: Int,
	val defaultEndMin: Int,
	val defaultIntervalMin: Long,
)

private val CONFESSION_OPTIONS = listOf(
	ConfessionOption(bucket = 0, titleRes = R.string.onb_b1_s1_bucket_1_title, subtitleRes = R.string.onb_b1_s1_bucket_1_sub, defaultStartMin = BUCKET_0_START, defaultEndMin = BUCKET_0_END, defaultIntervalMin = INTERVAL_10M),
	ConfessionOption(bucket = 1, titleRes = R.string.onb_b1_s1_bucket_2_title, subtitleRes = R.string.onb_b1_s1_bucket_2_sub, defaultStartMin = BUCKET_1_START, defaultEndMin = BUCKET_1_END, defaultIntervalMin = INTERVAL_5M),
	ConfessionOption(bucket = 2, titleRes = R.string.onb_b1_s1_bucket_3_title, subtitleRes = R.string.onb_b1_s1_bucket_3_sub, defaultStartMin = BUCKET_2_START, defaultEndMin = BUCKET_2_END, defaultIntervalMin = INTERVAL_5M),
	ConfessionOption(bucket = 3, titleRes = R.string.onb_b1_s1_bucket_4_title, subtitleRes = R.string.onb_b1_s1_bucket_4_sub, defaultStartMin = BUCKET_2_START, defaultEndMin = BUCKET_2_END, defaultIntervalMin = INTERVAL_3M),
)

private val WINDOW_PRESETS = listOf(
	Triple(first = R.string.onb_b1_s2_preset_600, second = 360, third = 390),
	Triple(first = R.string.onb_b1_s2_preset_630, second = 390, third = 420),
	Triple(first = R.string.onb_b1_s2_preset_700, second = 420, third = 450),
	Triple(first = R.string.onb_b1_s2_preset_730, second = 450, third = 480),
)

private val INTERVAL_CHOICES = listOf(
	INTERVAL_3M to R.string.onb_b1_s3_every_3m,
	INTERVAL_5M to R.string.onb_b1_s3_every_5m,
	INTERVAL_10M to R.string.onb_b1_s3_every_10m,
)

@Composable
internal fun V1ConfessionStep(
	selectedBucket: Int,
	onSelectBucket: (bucket: Int, startMin: Int, endMin: Int, intervalMin: Long) -> Unit,
	modifier: Modifier = Modifier,
) {
	Column(
		modifier = modifier
			.fillMaxSize()
			.verticalScroll(rememberScrollState())
			.padding(horizontal = 24.dp, vertical = 12.dp),
		verticalArrangement = Arrangement.spacedBy(12.dp),
	) {
		Text(
			text = stringResource(R.string.onb_b1_s1_title),
			style = MaterialTheme.typography.headlineMedium,
		)
		Text(
			text = stringResource(R.string.onb_b1_s1_subtitle),
			style = MaterialTheme.typography.bodyLarge,
			color = MaterialTheme.colorScheme.onSurfaceVariant,
		)
		CONFESSION_OPTIONS.forEach { option ->
			ExpressiveChoiceCard(
				title = stringResource(option.titleRes),
				subtitle = stringResource(option.subtitleRes),
				isSelected = selectedBucket == option.bucket,
				onClick = {
					onSelectBucket(
						option.bucket,
						option.defaultStartMin,
						option.defaultEndMin,
						option.defaultIntervalMin,
					)
				},
			)
		}
	}
}

@Composable
internal fun V1WakeWindowStep(
	state: ExpressiveOnboardingState,
	onWindowChange: (startMin: Int, endMin: Int) -> Unit,
	modifier: Modifier = Modifier,
) {
	Column(
		modifier = modifier
			.fillMaxSize()
			.verticalScroll(rememberScrollState())
			.padding(horizontal = 24.dp, vertical = 12.dp),
		verticalArrangement = Arrangement.spacedBy(18.dp),
	) {
		Text(
			text = stringResource(R.string.onb_b1_s2_title),
			style = MaterialTheme.typography.headlineMedium,
		)
		Text(
			text = stringResource(R.string.onb_b1_s2_subtitle),
			style = MaterialTheme.typography.bodyLarge,
			color = MaterialTheme.colorScheme.onSurfaceVariant,
		)
		Surface(
			shape = RoundedCornerShape(28.dp),
			color = MaterialTheme.colorScheme.primaryContainer,
			modifier = Modifier.fillMaxWidth(),
		) {
			Text(
				text = state.formattedWindow(),
				style = MaterialTheme.typography.displaySmall,
				color = MaterialTheme.colorScheme.onPrimaryContainer,
				textAlign = TextAlign.Center,
				modifier = Modifier
					.fillMaxWidth()
					.padding(vertical = 24.dp, horizontal = 16.dp),
			)
		}
		V1WakeWindowRangeSlider(
			startMinutes = state.startMinutesOfDay,
			endMinutes = state.endMinutesOfDay,
			onWindowChange = onWindowChange,
		)
		V1PresetChipsRow(
			startMinutes = state.startMinutesOfDay,
			endMinutes = state.endMinutesOfDay,
			onSelectPreset = onWindowChange,
		)
	}
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun V1WakeWindowRangeSlider(
	startMinutes: Int,
	endMinutes: Int,
	onWindowChange: (startMin: Int, endMin: Int) -> Unit,
	modifier: Modifier = Modifier,
) {
	val minF = SLIDER_MIN_MINUTES.toFloat()
	val maxF = SLIDER_MAX_MINUTES.toFloat()
	val clampedStart = startMinutes.coerceIn(minimumValue = SLIDER_MIN_MINUTES, maximumValue = SLIDER_MAX_MINUTES - MIN_GAP_MINUTES).toFloat()
	val clampedEnd = endMinutes.coerceIn(minimumValue = clampedStart.toInt() + MIN_GAP_MINUTES, maximumValue = SLIDER_MAX_MINUTES).toFloat()
	val rangeState = rememberRangeSliderState(
		startValue = clampedStart,
		endValue = clampedEnd,
		trackRange = minF..maxF,
	)
	rangeState.startValue = clampedStart
	rangeState.endValue = clampedEnd

	RangeSlider(
		state = rangeState,
		onValueChange = { range ->
			val snappedStart = snapMinutes(range.start)
				.coerceIn(minimumValue = SLIDER_MIN_MINUTES, maximumValue = SLIDER_MAX_MINUTES - MIN_GAP_MINUTES)
			val snappedEnd = snapMinutes(range.endInclusive)
				.coerceIn(minimumValue = snappedStart + MIN_GAP_MINUTES, maximumValue = SLIDER_MAX_MINUTES)
			onWindowChange(snappedStart, snappedEnd)
		},
		modifier = modifier.fillMaxWidth(),
	)
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun V1PresetChipsRow(
	startMinutes: Int,
	endMinutes: Int,
	onSelectPreset: (startMin: Int, endMin: Int) -> Unit,
	modifier: Modifier = Modifier,
) {
	FlowRow(
		modifier = modifier.fillMaxWidth(),
		horizontalArrangement = Arrangement.spacedBy(10.dp),
		verticalArrangement = Arrangement.spacedBy(8.dp),
	) {
		WINDOW_PRESETS.forEach { (labelRes, presetStart, presetEnd) ->
			val isSelected = startMinutes == presetStart && endMinutes == presetEnd
			FilterChip(
				selected = isSelected,
				onClick = { onSelectPreset(presetStart, presetEnd) },
				label = { Text(text = stringResource(labelRes)) },
			)
		}
	}
}

@Composable
internal fun V1PersistenceStep(
	state: ExpressiveOnboardingState,
	onIntervalChange: (Long) -> Unit,
	onRandomSoundChange: (Boolean) -> Unit,
	onVolumeOverrideChange: (Boolean) -> Unit,
	modifier: Modifier = Modifier,
) {
	val spanMinutes = (state.endMinutesOfDay - state.startMinutesOfDay).coerceAtLeast(0)
	val rings = state.ringCount()

	Column(
		modifier = modifier
			.fillMaxSize()
			.verticalScroll(rememberScrollState())
			.padding(horizontal = 24.dp, vertical = 12.dp),
		verticalArrangement = Arrangement.spacedBy(16.dp),
	) {
		Text(
			text = stringResource(R.string.onb_b1_s3_title),
			style = MaterialTheme.typography.headlineMedium,
		)
		Text(
			text = stringResource(R.string.onb_b1_s3_subtitle),
			style = MaterialTheme.typography.bodyLarge,
			color = MaterialTheme.colorScheme.onSurfaceVariant,
		)
		SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
			INTERVAL_CHOICES.forEachIndexed { index, (intervalMin, labelRes) ->
				SegmentedButton(
					selected = state.intervalMinutes == intervalMin,
					onClick = { onIntervalChange(intervalMin) },
					shape = SegmentedButtonDefaults.itemShape(index = index, count = INTERVAL_CHOICES.size),
					label = { Text(text = stringResource(labelRes)) },
				)
			}
		}
		Surface(
			shape = CircleShape,
			color = MaterialTheme.colorScheme.secondaryContainer,
			modifier = Modifier.fillMaxWidth(),
		) {
			Text(
				text = stringResource(R.string.onb_b1_s3_ring_badge, rings, spanMinutes),
				style = MaterialTheme.typography.labelLarge,
				color = MaterialTheme.colorScheme.onSecondaryContainer,
				textAlign = TextAlign.Center,
				modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
			)
		}
		V1PersistenceSwitchRow(
			title = stringResource(R.string.onb_b1_s3_random_title),
			description = stringResource(R.string.onb_b1_s3_random_desc),
			isChecked = state.isRandomSoundEnabled,
			onCheckedChange = onRandomSoundChange,
		)
		V1PersistenceSwitchRow(
			title = stringResource(R.string.onb_b1_s3_override_title),
			description = stringResource(R.string.onb_b1_s3_override_desc),
			isChecked = state.isVolumeOverrideEnabled,
			onCheckedChange = onVolumeOverrideChange,
		)
	}
}

@Composable
private fun V1PersistenceSwitchRow(
	title: String,
	description: String,
	isChecked: Boolean,
	onCheckedChange: (Boolean) -> Unit,
	modifier: Modifier = Modifier,
) {
	Surface(
		shape = RoundedCornerShape(22.dp),
		color = MaterialTheme.colorScheme.surfaceContainerLow,
		modifier = modifier.fillMaxWidth(),
	) {
		Row(
			modifier = Modifier
				.fillMaxWidth()
				.padding(horizontal = 18.dp, vertical = 14.dp),
			verticalAlignment = Alignment.CenterVertically,
			horizontalArrangement = Arrangement.spacedBy(12.dp),
		) {
			Column(modifier = Modifier.weight(1f)) {
				Text(text = title, style = MaterialTheme.typography.titleSmall)
				Text(
					text = description,
					style = MaterialTheme.typography.bodySmall,
					color = MaterialTheme.colorScheme.onSurfaceVariant,
				)
			}
			Switch(checked = isChecked, onCheckedChange = onCheckedChange)
		}
	}
}

private fun snapMinutes(rawMinutes: Float): Int =
	(rawMinutes / SLIDER_STEP_MINUTES).roundToInt() * SLIDER_STEP_MINUTES
