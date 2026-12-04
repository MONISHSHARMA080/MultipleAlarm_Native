package com.coolApps.MultipleAlarmClock.presentation.onboarding.flow2

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberSliderState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.coolApps.MultipleAlarmClock.R
import com.coolApps.MultipleAlarmClock.presentation.onboarding.shared.AlarmStretcherControl
import com.coolApps.MultipleAlarmClock.presentation.onboarding.shared.ArchetypeMirrorCard
import com.coolApps.MultipleAlarmClock.presentation.onboarding.shared.MorningTrap
import com.coolApps.MultipleAlarmClock.presentation.onboarding.shared.OnboardingAction
import com.coolApps.MultipleAlarmClock.presentation.onboarding.shared.OnboardingSharedState
import com.coolApps.MultipleAlarmClock.presentation.onboarding.shared.alarmCount
import com.coolApps.MultipleAlarmClock.presentation.onboarding.shared.archetype
import com.coolApps.MultipleAlarmClock.presentation.onboarding.shared.formattedRange
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.roundToInt

private const val DEPTH_TIER_MAX_INDEX = 3
private const val PRESET_TIME_PATTERN = "h:mm a"

private val DEPTH_TIER_SCORES = listOf(0.15f, 0.45f, 0.72f, 0.95f)
private val DEPTH_TIER_COUNTS = listOf(
	R.string.onb_a2_depth_tier_1_count,
	R.string.onb_a2_depth_tier_2_count,
	R.string.onb_a2_depth_tier_3_count,
	R.string.onb_a2_depth_tier_4_count,
)
private val DEPTH_TIER_LABELS = listOf(
	R.string.onb_a2_depth_tier_1_label,
	R.string.onb_a2_depth_tier_2_label,
	R.string.onb_a2_depth_tier_3_label,
	R.string.onb_a2_depth_tier_4_label,
)
private val WAKE_PRESET_TIMES = listOf(
	LocalTime.of(5, 30),
	LocalTime.of(6, 0),
	LocalTime.of(6, 30),
	LocalTime.of(7, 0),
	LocalTime.of(7, 30),
	LocalTime.of(8, 0),
)

@Composable
internal fun CascadeEarlyStepBody(
	step: CascadeStep,
	state: OnboardingSharedState,
	onAction: (OnboardingAction) -> Unit,
	onAutoAdvanceFromEnemy: () -> Unit,
	modifier: Modifier = Modifier,
) {
	when (step) {
		CascadeStep.HOOK -> CascadeHookStep(state = state, onAction = onAction, modifier = modifier)
		CascadeStep.SLEEP_DEPTH -> CascadeSleepDepthStep(state = state, onAction = onAction, modifier = modifier)
		CascadeStep.MORNING_ENEMY -> CascadeMorningEnemyStep(
			selectedTrap = state.primaryTrap,
			onSelectTrap = { trap ->
				onAction(OnboardingAction.SelectPrimaryTrap(trap))
				onAutoAdvanceFromEnemy()
			},
			modifier = modifier,
		)
		CascadeStep.WAKE_PRESETS -> CascadeWakePresetsStep(state = state, onAction = onAction, modifier = modifier)
		CascadeStep.ARCHETYPE -> CascadeArchetypeStep(state = state, modifier = modifier)
		CascadeStep.RHYTHM_DEMO,
		CascadeStep.FINE_TUNE,
		CascadeStep.REPEAT_DAYS,
		CascadeStep.PERMISSIONS,
		CascadeStep.CELEBRATION,
		CascadeStep.PAYWALL,
		-> Unit
	}
}

@Composable
private fun CascadeHookStep(
	state: OnboardingSharedState,
	onAction: (OnboardingAction) -> Unit,
	modifier: Modifier = Modifier,
) {
	Column(
		modifier = modifier
			.fillMaxSize()
			.verticalScroll(rememberScrollState())
			.padding(horizontal = 24.dp, vertical = 12.dp),
		verticalArrangement = Arrangement.spacedBy(20.dp),
	) {
		Text(
			text = stringResource(R.string.onb_a2_hook_headline),
			style = MaterialTheme.typography.headlineLarge,
			color = MaterialTheme.colorScheme.onSurface,
		)
		Text(
			text = stringResource(R.string.onb_a2_hook_subtitle),
			style = MaterialTheme.typography.bodyLarge,
			color = MaterialTheme.colorScheme.onSurfaceVariant,
		)
		AlarmStretcherControl(
			state = state,
			onWindowChange = { minutes -> onAction(OnboardingAction.SetWindowMinutes(minutes)) },
			onIntervalChange = { minutes -> onAction(OnboardingAction.SetIntervalMinutes(minutes)) },
		)
	}
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CascadeSleepDepthStep(
	state: OnboardingSharedState,
	onAction: (OnboardingAction) -> Unit,
	modifier: Modifier = Modifier,
) {
	val haptics = LocalHapticFeedback.current
	val tierIndex = (state.snoozeScore * DEPTH_TIER_MAX_INDEX).roundToInt().coerceIn(minimumValue = 0, maximumValue = DEPTH_TIER_MAX_INDEX)
	val normalized = tierIndex.toFloat() / DEPTH_TIER_MAX_INDEX.toFloat()
	val sliderState = rememberSliderState(value = normalized, steps = DEPTH_TIER_MAX_INDEX - 1)
	sliderState.value = normalized
	val countLabels = DEPTH_TIER_COUNTS.map { stringResource(it) }

	Column(
		modifier = modifier
			.fillMaxSize()
			.verticalScroll(rememberScrollState())
			.padding(horizontal = 24.dp, vertical = 12.dp),
		verticalArrangement = Arrangement.spacedBy(20.dp),
	) {
		Text(
			text = stringResource(R.string.onb_a2_depth_headline),
			style = MaterialTheme.typography.headlineMedium,
			color = MaterialTheme.colorScheme.onSurface,
		)
		Text(
			text = stringResource(R.string.onb_a2_depth_subtitle),
			style = MaterialTheme.typography.bodyMedium,
			color = MaterialTheme.colorScheme.onSurfaceVariant,
		)
		Surface(
			shape = RoundedCornerShape(24.dp),
			color = MaterialTheme.colorScheme.surfaceContainer,
			modifier = Modifier.fillMaxWidth(),
		) {
			Column(
				modifier = Modifier.padding(20.dp),
				verticalArrangement = Arrangement.spacedBy(14.dp),
			) {
				Text(
					text = stringResource(DEPTH_TIER_LABELS[tierIndex]),
					style = MaterialTheme.typography.titleLarge,
					color = MaterialTheme.colorScheme.primary,
				)
				Slider(
					state = sliderState,
					onValueChange = { fraction ->
						val picked = (fraction * DEPTH_TIER_MAX_INDEX).roundToInt().coerceIn(minimumValue = 0, maximumValue = DEPTH_TIER_MAX_INDEX)
						if (picked != tierIndex) {
							haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
							onAction(OnboardingAction.SetSnoozeScore(DEPTH_TIER_SCORES[picked]))
							onAction(OnboardingAction.SetManualAlarmCount(countLabels[picked]))
						}
					},
					modifier = Modifier.fillMaxWidth(),
				)
			}
		}
	}
}

@Composable
private fun CascadeMorningEnemyStep(
	selectedTrap: MorningTrap,
	onSelectTrap: (MorningTrap) -> Unit,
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
			text = stringResource(R.string.onb_a2_enemy_headline),
			style = MaterialTheme.typography.headlineMedium,
			color = MaterialTheme.colorScheme.onSurface,
		)
		Text(
			text = stringResource(R.string.onb_a2_enemy_subtitle),
			style = MaterialTheme.typography.bodyMedium,
			color = MaterialTheme.colorScheme.onSurfaceVariant,
		)
		MorningTrap.entries.forEach { trap ->
			EnemyOptionCard(
				trap = trap,
				isSelected = trap == selectedTrap,
				onClick = { onSelectTrap(trap) },
			)
		}
	}
}

@Composable
private fun EnemyOptionCard(
	trap: MorningTrap,
	isSelected: Boolean,
	onClick: () -> Unit,
) {
	val containerColor = if (isSelected) {
		MaterialTheme.colorScheme.primaryContainer
	} else {
		MaterialTheme.colorScheme.surfaceContainer
	}
	Surface(
		onClick = onClick,
		shape = RoundedCornerShape(20.dp),
		color = containerColor,
		modifier = Modifier.fillMaxWidth(),
	) {
		Column(
			modifier = Modifier.padding(18.dp),
			verticalArrangement = Arrangement.spacedBy(4.dp),
		) {
			Text(
				text = stringResource(trap.labelRes),
				style = MaterialTheme.typography.titleMedium,
				color = MaterialTheme.colorScheme.onSurface,
			)
			Text(
				text = stringResource(trap.descriptionRes),
				style = MaterialTheme.typography.bodySmall,
				color = MaterialTheme.colorScheme.onSurfaceVariant,
			)
		}
	}
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CascadeWakePresetsStep(
	state: OnboardingSharedState,
	onAction: (OnboardingAction) -> Unit,
	modifier: Modifier = Modifier,
) {
	val formatter = remember { DateTimeFormatter.ofPattern(PRESET_TIME_PATTERN, Locale.getDefault()) }

	Column(
		modifier = modifier
			.fillMaxSize()
			.verticalScroll(rememberScrollState())
			.padding(horizontal = 24.dp, vertical = 12.dp),
		verticalArrangement = Arrangement.spacedBy(20.dp),
	) {
		Text(
			text = stringResource(R.string.onb_a2_wake_headline),
			style = MaterialTheme.typography.headlineMedium,
			color = MaterialTheme.colorScheme.onSurface,
		)
		Text(
			text = stringResource(R.string.onb_a2_wake_subtitle),
			style = MaterialTheme.typography.bodyMedium,
			color = MaterialTheme.colorScheme.onSurfaceVariant,
		)
		FlowRow(
			horizontalArrangement = Arrangement.spacedBy(10.dp),
			verticalArrangement = Arrangement.spacedBy(10.dp),
			modifier = Modifier.fillMaxWidth(),
		) {
			WAKE_PRESET_TIMES.forEach { preset ->
				val isSelected = preset.hour == state.startHour && preset.minute == state.startMinute
				FilterChip(
					selected = isSelected,
					onClick = { onAction(OnboardingAction.SetStartTime(hour = preset.hour, minute = preset.minute)) },
					label = { Text(text = preset.format(formatter)) },
				)
			}
		}
		LiveScheduleSummaryCard(state = state)
	}
}

@Composable
private fun LiveScheduleSummaryCard(state: OnboardingSharedState) {
	Surface(
		shape = RoundedCornerShape(22.dp),
		color = MaterialTheme.colorScheme.primaryContainer,
		modifier = Modifier.fillMaxWidth(),
	) {
		Column(
			modifier = Modifier.padding(20.dp),
			verticalArrangement = Arrangement.spacedBy(6.dp),
		) {
			Text(
				text = stringResource(R.string.onb_a2_wake_summary_title),
				style = MaterialTheme.typography.labelLarge,
				color = MaterialTheme.colorScheme.onPrimaryContainer,
			)
			Text(
				text = state.formattedRange(),
				style = MaterialTheme.typography.headlineSmall,
				color = MaterialTheme.colorScheme.onPrimaryContainer,
			)
			Text(
				text = stringResource(
					R.string.onb_a_schedule_summary,
					state.alarmCount(),
					state.intervalMinutes,
				),
				style = MaterialTheme.typography.bodyMedium,
				color = MaterialTheme.colorScheme.onPrimaryContainer,
			)
		}
	}
}

@Composable
private fun CascadeArchetypeStep(
	state: OnboardingSharedState,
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
			text = stringResource(R.string.onb_a2_archetype_headline),
			style = MaterialTheme.typography.headlineMedium,
			color = MaterialTheme.colorScheme.onSurface,
		)
		ArchetypeMirrorCard(archetype = state.archetype())
	}
}
