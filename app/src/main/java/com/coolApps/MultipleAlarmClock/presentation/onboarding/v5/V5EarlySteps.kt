package com.coolApps.MultipleAlarmClock.presentation.onboarding.v5

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Alarm
import androidx.compose.material.icons.rounded.AlarmAdd
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RangeSlider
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
import com.coolApps.MultipleAlarmClock.presentation.onboarding.expressive.MAX_WAKE_MINUTES
import com.coolApps.MultipleAlarmClock.presentation.onboarding.expressive.MIN_WAKE_MINUTES
import com.coolApps.MultipleAlarmClock.presentation.onboarding.expressive.MIN_WAKE_WINDOW_MINUTES
import com.coolApps.MultipleAlarmClock.presentation.onboarding.expressive.snapWakeFractionToMinutes
import com.coolApps.MultipleAlarmClock.presentation.onboarding.expressive.HorizonWakeArc
import com.coolApps.MultipleAlarmClock.presentation.onboarding.expressive.ScallopedSunBadge
import com.coolApps.MultipleAlarmClock.presentation.onboarding.expressive.TenAlarmCrushCard
import com.coolApps.MultipleAlarmClock.presentation.onboarding.expressive.archetype

private const val WAKE_SPAN_MINUTES = (MAX_WAKE_MINUTES - MIN_WAKE_MINUTES).toFloat()
private val V5_INTERVALS = listOf(3L, 5L, 10L)

@Composable
internal fun V5TenAlarmCrushStep(
	isCrushed: Boolean,
	onCrush: () -> Unit,
	onReset: () -> Unit,
	modifier: Modifier = Modifier,
) {
	Column(
		modifier = modifier
			.fillMaxSize()
			.verticalScroll(rememberScrollState())
			.padding(horizontal = 20.dp, vertical = 16.dp),
		verticalArrangement = Arrangement.spacedBy(20.dp),
	) {
		V5StepHeader(
			title = stringResource(R.string.onb_b5_s1_title),
			subtitle = stringResource(R.string.onb_b5_s1_subtitle),
		)
		TenAlarmCrushCard(
			isCrushed = isCrushed,
			onCrush = onCrush,
			onReset = onReset,
		)
	}
}

@Composable
internal fun V5SnoozeConfessionStep(
	selectedBucket: Int,
	onSelectBucket: (Int) -> Unit,
	modifier: Modifier = Modifier,
) {
	val options = listOf(
		Triple(first = R.string.onb_b5_s2_opt1_title, second = R.string.onb_b5_s2_opt1_sub, third = Icons.Rounded.Alarm),
		Triple(first = R.string.onb_b5_s2_opt2_title, second = R.string.onb_b5_s2_opt2_sub, third = Icons.Rounded.AlarmAdd),
		Triple(first = R.string.onb_b5_s2_opt3_title, second = R.string.onb_b5_s2_opt3_sub, third = Icons.Rounded.NotificationsActive),
		Triple(first = R.string.onb_b5_s2_opt4_title, second = R.string.onb_b5_s2_opt4_sub, third = Icons.Rounded.WarningAmber),
	)
	Column(
		modifier = modifier
			.fillMaxSize()
			.verticalScroll(rememberScrollState())
			.padding(horizontal = 20.dp, vertical = 12.dp),
		verticalArrangement = Arrangement.spacedBy(12.dp),
	) {
		V5StepHeader(
			title = stringResource(R.string.onb_b5_s2_title),
			subtitle = stringResource(R.string.onb_b5_s2_subtitle),
		)
		options.forEachIndexed { index, (titleRes, subRes, icon) ->
			ExpressiveChoiceCard(
				title = stringResource(titleRes),
				subtitle = stringResource(subRes),
				leadingIcon = icon,
				isSelected = selectedBucket == index,
				onClick = { onSelectBucket(index) },
			)
		}
	}
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun V5SculptWindowStep(
	state: ExpressiveOnboardingState,
	onUpdateState: ((ExpressiveOnboardingState) -> ExpressiveOnboardingState) -> Unit,
	modifier: Modifier = Modifier,
) {
	val startNorm = ((state.startMinutesOfDay - MIN_WAKE_MINUTES) / WAKE_SPAN_MINUTES)
		.coerceIn(minimumValue = 0f, maximumValue = 1f)
	val endNorm = ((state.endMinutesOfDay - MIN_WAKE_MINUTES) / WAKE_SPAN_MINUTES)
		.coerceIn(minimumValue = startNorm, maximumValue = 1f)
	val rangeState = rememberRangeSliderState(
		startValue = startNorm,
		endValue = endNorm,
		trackRange = 0f..1f,
	)
	rangeState.startValue = startNorm
	rangeState.endValue = endNorm

	Column(
		modifier = modifier
			.fillMaxSize()
			.verticalScroll(rememberScrollState())
			.padding(horizontal = 20.dp, vertical = 12.dp),
		verticalArrangement = Arrangement.spacedBy(16.dp),
	) {
		V5StepHeader(
			title = stringResource(R.string.onb_b5_s3_title),
			subtitle = stringResource(R.string.onb_b5_s3_subtitle),
		)
		HorizonWakeArc(
			startMinutesOfDay = state.startMinutesOfDay,
			endMinutesOfDay = state.endMinutesOfDay,
			intervalMinutes = state.intervalMinutes,
		)
		RangeSlider(
			state = rangeState,
			onValueChange = { fractionRange ->
				val snappedStart = snapWakeFractionToMinutes(fractionRange.start)
					.coerceIn(minimumValue = MIN_WAKE_MINUTES, maximumValue = MAX_WAKE_MINUTES - MIN_WAKE_WINDOW_MINUTES)
				val snappedEnd = snapWakeFractionToMinutes(fractionRange.endInclusive)
					.coerceIn(minimumValue = snappedStart + MIN_WAKE_WINDOW_MINUTES, maximumValue = MAX_WAKE_MINUTES)
				if (snappedStart != state.startMinutesOfDay || snappedEnd != state.endMinutesOfDay) {
					onUpdateState { current ->
						current.copy(startMinutesOfDay = snappedStart, endMinutesOfDay = snappedEnd)
					}
				}
			},
			modifier = Modifier.fillMaxWidth(),
		)
		V5IntervalChipsRow(
			selectedInterval = state.intervalMinutes,
			onSelectInterval = { minutes ->
				onUpdateState { current -> current.copy(intervalMinutes = minutes) }
			},
		)
	}
}

@Composable
private fun V5IntervalChipsRow(
	selectedInterval: Long,
	onSelectInterval: (Long) -> Unit,
	modifier: Modifier = Modifier,
) {
	Row(
		modifier = modifier.fillMaxWidth(),
		horizontalArrangement = Arrangement.spacedBy(10.dp),
	) {
		V5_INTERVALS.forEach { minutes ->
			FilterChip(
				selected = selectedInterval == minutes,
				onClick = { onSelectInterval(minutes) },
				label = { Text(text = stringResource(R.string.onb_b5_s3_interval_chip, minutes)) },
				modifier = Modifier.weight(1f),
			)
		}
	}
}

@Composable
internal fun V5ArchetypeStatStep(
	state: ExpressiveOnboardingState,
	modifier: Modifier = Modifier,
) {
	val archetype = state.archetype()
	Column(
		modifier = modifier
			.fillMaxSize()
			.verticalScroll(rememberScrollState())
			.padding(horizontal = 20.dp, vertical = 14.dp),
		horizontalAlignment = Alignment.CenterHorizontally,
		verticalArrangement = Arrangement.spacedBy(16.dp),
	) {
		Text(
			text = stringResource(R.string.onb_b5_s4_eyebrow),
			style = MaterialTheme.typography.labelLarge,
			color = MaterialTheme.colorScheme.primary,
		)
		ScallopedSunBadge(
			size = 72.dp,
			color = MaterialTheme.colorScheme.tertiary,
		)
		V5ArchetypeSummaryCard(
			title = stringResource(archetype.title),
			subtitle = stringResource(archetype.subtitle),
			fogMornings = archetype.annualFogMornings,
		)
		V5ScienceFactCard(fact = stringResource(archetype.scienceFact))
	}
}

@Composable
private fun V5ArchetypeSummaryCard(
	title: String,
	subtitle: String,
	fogMornings: Int,
	modifier: Modifier = Modifier,
) {
	Surface(
		modifier = modifier.fillMaxWidth(),
		shape = RoundedCornerShape(28.dp),
		color = MaterialTheme.colorScheme.primaryContainer,
		contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
	) {
		Column(
			modifier = Modifier
				.fillMaxWidth()
				.padding(20.dp),
			horizontalAlignment = Alignment.CenterHorizontally,
			verticalArrangement = Arrangement.spacedBy(10.dp),
		) {
			Text(
				text = title,
				style = MaterialTheme.typography.headlineSmall,
				textAlign = TextAlign.Center,
			)
			Text(
				text = subtitle,
				style = MaterialTheme.typography.bodyMedium,
				textAlign = TextAlign.Center,
			)
			Surface(
				shape = CircleShape,
				color = MaterialTheme.colorScheme.surface,
				contentColor = MaterialTheme.colorScheme.primary,
			) {
				Text(
					text = stringResource(R.string.onb_b5_s4_fog_stat, fogMornings),
					style = MaterialTheme.typography.labelLarge,
					modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
				)
			}
		}
	}
}

@Composable
private fun V5ScienceFactCard(
	fact: String,
	modifier: Modifier = Modifier,
) {
	Surface(
		modifier = modifier.fillMaxWidth(),
		shape = RoundedCornerShape(24.dp),
		color = MaterialTheme.colorScheme.surfaceContainerLow,
	) {
		Column(
			modifier = Modifier
				.fillMaxWidth()
				.padding(18.dp),
			verticalArrangement = Arrangement.spacedBy(6.dp),
		) {
			Text(
				text = stringResource(R.string.onb_b5_s4_science_label),
				style = MaterialTheme.typography.titleSmall,
				color = MaterialTheme.colorScheme.primary,
			)
			Text(
				text = fact,
				style = MaterialTheme.typography.bodyMedium,
				color = MaterialTheme.colorScheme.onSurfaceVariant,
			)
		}
	}
}

@Composable
internal fun V5StepHeader(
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
