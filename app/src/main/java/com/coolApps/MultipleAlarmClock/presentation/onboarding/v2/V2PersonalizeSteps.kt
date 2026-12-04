package com.coolApps.MultipleAlarmClock.presentation.onboarding.v2

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.coolApps.MultipleAlarmClock.R
import com.coolApps.MultipleAlarmClock.presentation.onboarding.expressive.ExpressiveChoiceCard
import com.coolApps.MultipleAlarmClock.presentation.onboarding.expressive.ExpressiveOnboardingState
import com.coolApps.MultipleAlarmClock.presentation.onboarding.expressive.ExpressiveWeekdayChips
import com.coolApps.MultipleAlarmClock.presentation.onboarding.expressive.ScallopedSunBadge
import com.coolApps.MultipleAlarmClock.presentation.onboarding.expressive.SoundShifterPreview
import com.coolApps.MultipleAlarmClock.presentation.onboarding.expressive.archetype
import com.coolApps.MultipleAlarmClock.presentation.onboarding.expressive.formatMinutesOfDay
import com.coolApps.MultipleAlarmClock.presentation.onboarding.expressive.ringCount
import java.time.DayOfWeek

private const val MAX_PREVIEW_CHIPS = 6
private const val INTERVAL_3M = 3L
private const val INTERVAL_5M = 5L
private const val INTERVAL_10M = 10L
private const val WINDOW_24M = 24
private const val WINDOW_25M = 25
private const val WINDOW_30M = 30

private val QUICK_WAKE_TIMES = listOf(
	330 to R.string.onb_b2_s7_chip_530,
	360 to R.string.onb_b2_s7_chip_600,
	390 to R.string.onb_b2_s7_chip_630,
	420 to R.string.onb_b2_s7_chip_700,
	450 to R.string.onb_b2_s7_chip_730,
	480 to R.string.onb_b2_s7_chip_800,
)

private data class ChainPreset(
	val intervalMin: Long,
	val windowMin: Int,
	@param:StringRes val titleRes: Int,
	@param:StringRes val subRes: Int,
	val isRecommended: Boolean,
)

private val CHAIN_PRESETS = listOf(
	ChainPreset(intervalMin = INTERVAL_3M, windowMin = WINDOW_24M, titleRes = R.string.onb_b2_s8_preset_3m_title, subRes = R.string.onb_b2_s8_preset_3m_sub, isRecommended = false),
	ChainPreset(intervalMin = INTERVAL_5M, windowMin = WINDOW_25M, titleRes = R.string.onb_b2_s8_preset_5m_title, subRes = R.string.onb_b2_s8_preset_5m_sub, isRecommended = true),
	ChainPreset(intervalMin = INTERVAL_10M, windowMin = WINDOW_30M, titleRes = R.string.onb_b2_s8_preset_10m_title, subRes = R.string.onb_b2_s8_preset_10m_sub, isRecommended = false),
)

@Composable
internal fun V2ArchetypeMirrorStep(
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
		ScallopedSunBadge(size = 72.dp, color = MaterialTheme.colorScheme.tertiary)
		Text(
			text = stringResource(R.string.onb_b2_s5_kicker),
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
			color = MaterialTheme.colorScheme.secondaryContainer,
			modifier = Modifier.fillMaxWidth(),
		) {
			Column(
				modifier = Modifier.padding(18.dp),
				verticalArrangement = Arrangement.spacedBy(6.dp),
			) {
				Text(
					text = stringResource(R.string.onb_b2_s5_science_label),
					style = MaterialTheme.typography.labelMedium,
					color = MaterialTheme.colorScheme.primary,
				)
				Text(
					text = stringResource(archetype.scienceFact),
					style = MaterialTheme.typography.bodyMedium,
					color = MaterialTheme.colorScheme.onSecondaryContainer,
				)
			}
		}
	}
}

@Composable
internal fun V2SoundPreviewStep(
	isVolumeOverrideEnabled: Boolean,
	onToggleVolumeOverride: (Boolean) -> Unit,
	modifier: Modifier = Modifier,
) {
	Column(
		modifier = modifier
			.fillMaxSize()
			.verticalScroll(rememberScrollState())
			.padding(horizontal = 24.dp, vertical = 12.dp),
		verticalArrangement = Arrangement.spacedBy(16.dp),
	) {
		Text(
			text = stringResource(R.string.onb_b2_s6_title),
			style = MaterialTheme.typography.headlineMedium,
		)
		Text(
			text = stringResource(R.string.onb_b2_s6_subtitle),
			style = MaterialTheme.typography.bodyLarge,
			color = MaterialTheme.colorScheme.onSurfaceVariant,
		)
		SoundShifterPreview(
			isVolumeOverrideEnabled = isVolumeOverrideEnabled,
			onToggleVolumeOverride = onToggleVolumeOverride,
		)
	}
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun V2PickWakeTimeStep(
	state: ExpressiveOnboardingState,
	onSelectStartMinutes: (Int) -> Unit,
	onToggleDay: (DayOfWeek) -> Unit,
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
			text = stringResource(R.string.onb_b2_s7_title),
			style = MaterialTheme.typography.headlineMedium,
		)
		Text(
			text = stringResource(R.string.onb_b2_s7_subtitle),
			style = MaterialTheme.typography.bodyLarge,
			color = MaterialTheme.colorScheme.onSurfaceVariant,
		)
		Surface(
			shape = RoundedCornerShape(28.dp),
			color = MaterialTheme.colorScheme.primaryContainer,
			modifier = Modifier.fillMaxWidth(),
		) {
			Text(
				text = formatMinutesOfDay(state.startMinutesOfDay),
				style = MaterialTheme.typography.displaySmall,
				color = MaterialTheme.colorScheme.onPrimaryContainer,
				textAlign = TextAlign.Center,
				modifier = Modifier
					.fillMaxWidth()
					.padding(vertical = 22.dp),
			)
		}
		FlowRow(
			horizontalArrangement = Arrangement.spacedBy(10.dp),
			verticalArrangement = Arrangement.spacedBy(8.dp),
			modifier = Modifier.fillMaxWidth(),
		) {
			QUICK_WAKE_TIMES.forEach { (minutes, labelRes) ->
				FilterChip(
					selected = state.startMinutesOfDay == minutes,
					onClick = { onSelectStartMinutes(minutes) },
					label = { Text(text = stringResource(labelRes)) },
				)
			}
		}
		Text(
			text = stringResource(R.string.onb_b2_s7_days_label),
			style = MaterialTheme.typography.titleSmall,
		)
		ExpressiveWeekdayChips(
			selectedDays = state.selectedDays,
			onToggleDay = onToggleDay,
		)
	}
}

@Composable
internal fun V2IntervalChainStep(
	state: ExpressiveOnboardingState,
	onSelectChain: (intervalMin: Long, windowMin: Int) -> Unit,
	modifier: Modifier = Modifier,
) {
	Column(
		modifier = modifier
			.fillMaxSize()
			.verticalScroll(rememberScrollState())
			.padding(horizontal = 24.dp, vertical = 12.dp),
		verticalArrangement = Arrangement.spacedBy(14.dp),
	) {
		Text(
			text = stringResource(R.string.onb_b2_s8_title),
			style = MaterialTheme.typography.headlineMedium,
		)
		Text(
			text = stringResource(R.string.onb_b2_s8_subtitle),
			style = MaterialTheme.typography.bodyLarge,
			color = MaterialTheme.colorScheme.onSurfaceVariant,
		)
		V2LiveChainPreviewStrip(state = state)
		CHAIN_PRESETS.forEach { preset ->
			val isSelected = state.intervalMinutes == preset.intervalMin &&
				(state.endMinutesOfDay - state.startMinutesOfDay) == preset.windowMin
			ExpressiveChoiceCard(
				title = stringResource(preset.titleRes),
				subtitle = stringResource(preset.subRes),
				badgeText = if (preset.isRecommended) stringResource(R.string.onb_b2_s8_best_badge) else null,
				isSelected = isSelected,
				onClick = { onSelectChain(preset.intervalMin, preset.windowMin) },
			)
		}
	}
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun V2LiveChainPreviewStrip(
	state: ExpressiveOnboardingState,
	modifier: Modifier = Modifier,
) {
	val totalRings = state.ringCount()
	val visibleCount = totalRings.coerceIn(minimumValue = 1, maximumValue = MAX_PREVIEW_CHIPS)
	Surface(
		shape = RoundedCornerShape(24.dp),
		color = MaterialTheme.colorScheme.surfaceContainerLow,
		modifier = modifier.fillMaxWidth(),
	) {
		FlowRow(
			modifier = Modifier
				.fillMaxWidth()
				.padding(16.dp),
			horizontalArrangement = Arrangement.spacedBy(8.dp),
			verticalArrangement = Arrangement.spacedBy(8.dp),
		) {
			for (idx in 0..<visibleCount) {
				val ringTime = state.startMinutesOfDay + idx * state.intervalMinutes.toInt()
				Surface(
					shape = CircleShape,
					color = MaterialTheme.colorScheme.primaryContainer,
				) {
					Text(
						text = formatMinutesOfDay(ringTime),
						style = MaterialTheme.typography.labelMedium,
						color = MaterialTheme.colorScheme.onPrimaryContainer,
						modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
					)
				}
			}
		}
	}
}
