package com.coolApps.MultipleAlarmClock.presentation.onboarding.v3

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RangeSlider
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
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
import com.coolApps.MultipleAlarmClock.presentation.onboarding.expressive.HorizonWakeArc
import com.coolApps.MultipleAlarmClock.presentation.onboarding.expressive.ScallopedSunBadge
import com.coolApps.MultipleAlarmClock.presentation.onboarding.expressive.TenAlarmCrushCard
import com.coolApps.MultipleAlarmClock.presentation.onboarding.expressive.archetype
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

private data class SleeperIdentityOption(
	val level: Int,
	val defaultIntervalMin: Long,
	@param:StringRes val titleRes: Int,
	@param:StringRes val subRes: Int,
)

private val SLEEPER_IDENTITIES = listOf(
	SleeperIdentityOption(level = 0, defaultIntervalMin = INTERVAL_10M, titleRes = R.string.onb_b3_s2_opt_1_title, subRes = R.string.onb_b3_s2_opt_1_sub),
	SleeperIdentityOption(level = 1, defaultIntervalMin = INTERVAL_5M, titleRes = R.string.onb_b3_s2_opt_2_title, subRes = R.string.onb_b3_s2_opt_2_sub),
	SleeperIdentityOption(level = 2, defaultIntervalMin = INTERVAL_3M, titleRes = R.string.onb_b3_s2_opt_3_title, subRes = R.string.onb_b3_s2_opt_3_sub),
	SleeperIdentityOption(level = 3, defaultIntervalMin = INTERVAL_3M, titleRes = R.string.onb_b3_s2_opt_4_title, subRes = R.string.onb_b3_s2_opt_4_sub),
)

private val V3_INTERVAL_OPTIONS = listOf(
	INTERVAL_3M to R.string.onb_b3_s3_every_3m,
	INTERVAL_5M to R.string.onb_b3_s3_every_5m,
	INTERVAL_10M to R.string.onb_b3_s3_every_10m,
)

@Composable
internal fun V3CrushStep(
	isCrushed: Boolean,
	onCrush: () -> Unit,
	onReset: () -> Unit,
	modifier: Modifier = Modifier,
) {
	Column(
		modifier = modifier
			.fillMaxSize()
			.verticalScroll(rememberScrollState())
			.padding(horizontal = 24.dp, vertical = 16.dp),
		verticalArrangement = Arrangement.spacedBy(20.dp),
	) {
		Text(
			text = stringResource(R.string.onb_b3_s1_title),
			style = MaterialTheme.typography.headlineMedium,
		)
		Text(
			text = stringResource(R.string.onb_b3_s1_subtitle),
			style = MaterialTheme.typography.bodyLarge,
			color = MaterialTheme.colorScheme.onSurfaceVariant,
		)
		TenAlarmCrushCard(
			isCrushed = isCrushed,
			onCrush = onCrush,
			onReset = onReset,
		)
	}
}

@Composable
internal fun V3SleeperIdentityStep(
	selectedLevel: Int,
	onSelectIdentity: (level: Int, intervalMin: Long) -> Unit,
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
			text = stringResource(R.string.onb_b3_s2_title),
			style = MaterialTheme.typography.headlineMedium,
		)
		Text(
			text = stringResource(R.string.onb_b3_s2_subtitle),
			style = MaterialTheme.typography.bodyLarge,
			color = MaterialTheme.colorScheme.onSurfaceVariant,
		)
		SLEEPER_IDENTITIES.forEach { option ->
			ExpressiveChoiceCard(
				title = stringResource(option.titleRes),
				subtitle = stringResource(option.subRes),
				isSelected = selectedLevel == option.level,
				onClick = { onSelectIdentity(option.level, option.defaultIntervalMin) },
			)
		}
	}
}

@Composable
internal fun V3SculptWindowStep(
	state: ExpressiveOnboardingState,
	onWindowChange: (startMin: Int, endMin: Int) -> Unit,
	onIntervalChange: (Long) -> Unit,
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
			text = stringResource(R.string.onb_b3_s3_title),
			style = MaterialTheme.typography.headlineMedium,
		)
		Text(
			text = stringResource(R.string.onb_b3_s3_subtitle),
			style = MaterialTheme.typography.bodyLarge,
			color = MaterialTheme.colorScheme.onSurfaceVariant,
		)
		HorizonWakeArc(
			startMinutesOfDay = state.startMinutesOfDay,
			endMinutesOfDay = state.endMinutesOfDay,
			intervalMinutes = state.intervalMinutes,
		)
		V3WindowRangeSlider(
			startMinutes = state.startMinutesOfDay,
			endMinutes = state.endMinutesOfDay,
			onWindowChange = onWindowChange,
		)
		SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
			V3_INTERVAL_OPTIONS.forEachIndexed { index, (intervalMin, labelRes) ->
				SegmentedButton(
					selected = state.intervalMinutes == intervalMin,
					onClick = { onIntervalChange(intervalMin) },
					shape = SegmentedButtonDefaults.itemShape(index = index, count = V3_INTERVAL_OPTIONS.size),
					label = { Text(text = stringResource(labelRes)) },
				)
			}
		}
	}
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun V3WindowRangeSlider(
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
			val snappedStart = snapV3Minutes(range.start)
				.coerceIn(minimumValue = SLIDER_MIN_MINUTES, maximumValue = SLIDER_MAX_MINUTES - MIN_GAP_MINUTES)
			val snappedEnd = snapV3Minutes(range.endInclusive)
				.coerceIn(minimumValue = snappedStart + MIN_GAP_MINUTES, maximumValue = SLIDER_MAX_MINUTES)
			onWindowChange(snappedStart, snappedEnd)
		},
		modifier = modifier.fillMaxWidth(),
	)
}

@Composable
internal fun V3SleepMirrorStep(
	state: ExpressiveOnboardingState,
	modifier: Modifier = Modifier,
) {
	val archetype = state.archetype()
	Column(
		modifier = modifier
			.fillMaxSize()
			.verticalScroll(rememberScrollState())
			.padding(horizontal = 24.dp, vertical = 12.dp),
		horizontalAlignment = Alignment.CenterHorizontally,
		verticalArrangement = Arrangement.spacedBy(16.dp),
	) {
		ScallopedSunBadge(size = 76.dp, color = MaterialTheme.colorScheme.tertiary)
		Text(
			text = stringResource(R.string.onb_b3_s4_kicker),
			style = MaterialTheme.typography.labelLarge,
			color = MaterialTheme.colorScheme.primary,
		)
		Text(
			text = stringResource(archetype.title),
			style = MaterialTheme.typography.headlineMedium,
			textAlign = TextAlign.Center,
		)
		Text(
			text = stringResource(archetype.subtitle),
			style = MaterialTheme.typography.bodyLarge,
			color = MaterialTheme.colorScheme.onSurfaceVariant,
			textAlign = TextAlign.Center,
		)
		Surface(
			shape = RoundedCornerShape(24.dp),
			color = MaterialTheme.colorScheme.primaryContainer,
			modifier = Modifier.fillMaxWidth(),
		) {
			Text(
				text = stringResource(
					R.string.onb_b3_s4_window_summary,
					state.formattedWindow(),
					state.ringCount(),
					state.intervalMinutes,
				),
				style = MaterialTheme.typography.titleSmall,
				color = MaterialTheme.colorScheme.onPrimaryContainer,
				textAlign = TextAlign.Center,
				modifier = Modifier
					.fillMaxWidth()
					.padding(18.dp),
			)
		}
	}
}

private fun snapV3Minutes(rawMinutes: Float): Int =
	(rawMinutes / SLIDER_STEP_MINUTES).roundToInt() * SLIDER_STEP_MINUTES
