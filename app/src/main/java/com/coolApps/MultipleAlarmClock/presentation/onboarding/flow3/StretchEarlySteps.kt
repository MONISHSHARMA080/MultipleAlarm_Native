package com.coolApps.MultipleAlarmClock.presentation.onboarding.flow3

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.coolApps.MultipleAlarmClock.R
import com.coolApps.MultipleAlarmClock.presentation.onboarding.shared.AlarmStretcherControl
import com.coolApps.MultipleAlarmClock.presentation.onboarding.shared.ArchetypeMirrorCard
import com.coolApps.MultipleAlarmClock.presentation.onboarding.shared.MascotTone
import com.coolApps.MultipleAlarmClock.presentation.onboarding.shared.MorningTrap
import com.coolApps.MultipleAlarmClock.presentation.onboarding.shared.OnboardingAction
import com.coolApps.MultipleAlarmClock.presentation.onboarding.shared.OnboardingMascot
import com.coolApps.MultipleAlarmClock.presentation.onboarding.shared.OnboardingSharedState
import com.coolApps.MultipleAlarmClock.presentation.onboarding.shared.archetype
import kotlin.math.roundToInt

private const val MIN_WINDOW_MINUTES = 10f
private const val WINDOW_SPAN_MINUTES = 50f
private const val MIN_HOOK_WAKEFULNESS = 0.2f
private const val GENTLE_PIP_WAKEFULNESS = 0.45f
private const val COACH_PIP_WAKEFULNESS = 0.78f
private const val CHAOTIC_PIP_WAKEFULNESS = 1f
private const val HONEST_TIER_MAX_INDEX = 2
private const val GENTLE_CADENCE_MIN = 10L
private const val STEADY_CADENCE_MIN = 5L
private const val MERCILESS_CADENCE_MIN = 2L

private val HONEST_TIER_SCORES = listOf(0.2f, 0.55f, 0.92f)
private val HONEST_TIER_COUNTS = listOf(
	R.string.onb_a3_honest_tier_1_count,
	R.string.onb_a3_honest_tier_2_count,
	R.string.onb_a3_honest_tier_3_count,
)
private val HONEST_TIER_LABELS = listOf(
	R.string.onb_a3_honest_tier_1_label,
	R.string.onb_a3_honest_tier_2_label,
	R.string.onb_a3_honest_tier_3_label,
)
private val CADENCE_INTERVALS = listOf(GENTLE_CADENCE_MIN, STEADY_CADENCE_MIN, MERCILESS_CADENCE_MIN)
private val CADENCE_TITLES = listOf(
	R.string.onb_a3_cadence_gentle_title,
	R.string.onb_a3_cadence_steady_title,
	R.string.onb_a3_cadence_merciless_title,
)
private val CADENCE_DESCRIPTIONS = listOf(
	R.string.onb_a3_cadence_gentle_desc,
	R.string.onb_a3_cadence_steady_desc,
	R.string.onb_a3_cadence_merciless_desc,
)

@Composable
internal fun StretchEarlyStepBody(
	step: StretchStep,
	state: OnboardingSharedState,
	onAction: (OnboardingAction) -> Unit,
	modifier: Modifier = Modifier,
) {
	when (step) {
		StretchStep.STRETCH_HOOK -> StretchHookStep(state = state, onAction = onAction, modifier = modifier)
		StretchStep.MEET_PIP -> StretchMeetPipStep(state = state, onAction = onAction, modifier = modifier)
		StretchStep.HONEST_SLIDER -> StretchHonestSliderStep(state = state, onAction = onAction, modifier = modifier)
		StretchStep.SEVEN_AM_DEFEATS -> StretchDefeatsStep(state = state, onAction = onAction, modifier = modifier)
		StretchStep.CADENCE_PICKER -> StretchCadenceStep(state = state, onAction = onAction, modifier = modifier)
		StretchStep.ARCHETYPE -> StretchArchetypeStep(state = state, modifier = modifier)
		StretchStep.SCHEDULE,
		StretchStep.HOLD_TO_ARM,
		StretchStep.PERMISSIONS,
		StretchStep.LOCKED_IN,
		StretchStep.PAYWALL,
		StretchStep.DONE,
		-> Unit
	}
}

@Composable
private fun StretchHookStep(
	state: OnboardingSharedState,
	onAction: (OnboardingAction) -> Unit,
	modifier: Modifier = Modifier,
) {
	val wakefulness = ((state.windowMinutes - MIN_WINDOW_MINUTES) / WINDOW_SPAN_MINUTES)
		.coerceIn(minimumValue = MIN_HOOK_WAKEFULNESS, maximumValue = 1f)

	Column(
		modifier = modifier
			.fillMaxSize()
			.verticalScroll(rememberScrollState())
			.padding(horizontal = 24.dp, vertical = 12.dp),
		horizontalAlignment = Alignment.CenterHorizontally,
		verticalArrangement = Arrangement.spacedBy(16.dp),
	) {
		OnboardingMascot(
			wakefulness = wakefulness,
			size = 104.dp,
		)
		Text(
			text = stringResource(R.string.onb_a3_hook_headline),
			style = MaterialTheme.typography.headlineMedium,
			color = MaterialTheme.colorScheme.onSurface,
			textAlign = TextAlign.Center,
		)
		Text(
			text = stringResource(R.string.onb_a3_hook_subtitle),
			style = MaterialTheme.typography.bodyMedium,
			color = MaterialTheme.colorScheme.onSurfaceVariant,
			textAlign = TextAlign.Center,
		)
		AlarmStretcherControl(
			state = state,
			onWindowChange = { minutes -> onAction(OnboardingAction.SetWindowMinutes(minutes)) },
			onIntervalChange = { minutes -> onAction(OnboardingAction.SetIntervalMinutes(minutes)) },
		)
	}
}

@Composable
private fun StretchMeetPipStep(
	state: OnboardingSharedState,
	onAction: (OnboardingAction) -> Unit,
	modifier: Modifier = Modifier,
) {
	val wakefulness = when (state.mascotTone) {
		MascotTone.GENTLE -> GENTLE_PIP_WAKEFULNESS
		MascotTone.COACH -> COACH_PIP_WAKEFULNESS
		MascotTone.CHAOTIC -> CHAOTIC_PIP_WAKEFULNESS
	}

	Column(
		modifier = modifier
			.fillMaxSize()
			.verticalScroll(rememberScrollState())
			.padding(horizontal = 24.dp, vertical = 12.dp),
		horizontalAlignment = Alignment.CenterHorizontally,
		verticalArrangement = Arrangement.spacedBy(16.dp),
	) {
		Text(
			text = stringResource(R.string.onb_a3_pip_headline),
			style = MaterialTheme.typography.headlineMedium,
			color = MaterialTheme.colorScheme.onSurface,
			textAlign = TextAlign.Center,
		)
		Text(
			text = stringResource(R.string.onb_a3_pip_subtitle),
			style = MaterialTheme.typography.bodyMedium,
			color = MaterialTheme.colorScheme.onSurfaceVariant,
			textAlign = TextAlign.Center,
		)
		OnboardingMascot(wakefulness = wakefulness, size = 124.dp)
		PipGreetingBubble(greeting = stringResource(state.mascotTone.greetingRes))
		PipToneChipsRow(
			selectedTone = state.mascotTone,
			onSelectTone = { tone -> onAction(OnboardingAction.SetMascotTone(tone)) },
		)
	}
}

@Composable
private fun PipGreetingBubble(greeting: String) {
	Surface(
		shape = RoundedCornerShape(20.dp),
		color = MaterialTheme.colorScheme.secondaryContainer,
		modifier = Modifier.fillMaxWidth(),
	) {
		Text(
			text = greeting,
			style = MaterialTheme.typography.bodyLarge,
			color = MaterialTheme.colorScheme.onSecondaryContainer,
			textAlign = TextAlign.Center,
			modifier = Modifier.padding(16.dp),
		)
	}
}

@Composable
private fun PipToneChipsRow(
	selectedTone: MascotTone,
	onSelectTone: (MascotTone) -> Unit,
) {
	Row(
		modifier = Modifier.fillMaxWidth(),
		horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
	) {
		MascotTone.entries.forEach { tone ->
			val labelRes = when (tone) {
				MascotTone.GENTLE -> R.string.onb_a3_pip_gentle
				MascotTone.COACH -> R.string.onb_a3_pip_coach
				MascotTone.CHAOTIC -> R.string.onb_a3_pip_chaotic
			}
			FilterChip(
				selected = tone == selectedTone,
				onClick = { onSelectTone(tone) },
				label = { Text(text = stringResource(labelRes)) },
			)
		}
	}
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun StretchHonestSliderStep(
	state: OnboardingSharedState,
	onAction: (OnboardingAction) -> Unit,
	modifier: Modifier = Modifier,
) {
	val haptics = LocalHapticFeedback.current
	val tierIndex = (state.snoozeScore * HONEST_TIER_MAX_INDEX).roundToInt().coerceIn(minimumValue = 0, maximumValue = HONEST_TIER_MAX_INDEX)
	val normalized = tierIndex.toFloat() / HONEST_TIER_MAX_INDEX.toFloat()
	val sliderState = rememberSliderState(value = normalized, steps = HONEST_TIER_MAX_INDEX - 1)
	sliderState.value = normalized
	val countLabels = HONEST_TIER_COUNTS.map { stringResource(it) }

	Column(
		modifier = modifier
			.fillMaxSize()
			.verticalScroll(rememberScrollState())
			.padding(horizontal = 24.dp, vertical = 12.dp),
		verticalArrangement = Arrangement.spacedBy(20.dp),
	) {
		Text(
			text = stringResource(R.string.onb_a3_honest_headline),
			style = MaterialTheme.typography.headlineMedium,
			color = MaterialTheme.colorScheme.onSurface,
		)
		Text(
			text = stringResource(R.string.onb_a3_honest_subtitle),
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
					text = stringResource(HONEST_TIER_LABELS[tierIndex]),
					style = MaterialTheme.typography.titleLarge,
					color = MaterialTheme.colorScheme.primary,
				)
				Slider(
					state = sliderState,
					onValueChange = { fraction ->
						val picked = (fraction * HONEST_TIER_MAX_INDEX).roundToInt().coerceIn(minimumValue = 0, maximumValue = HONEST_TIER_MAX_INDEX)
						if (picked != tierIndex) {
							haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
							onAction(OnboardingAction.SetSnoozeScore(HONEST_TIER_SCORES[picked]))
							onAction(OnboardingAction.SetManualAlarmCount(countLabels[picked]))
						}
					},
					modifier = Modifier.fillMaxWidth(),
				)
			}
		}
	}
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun StretchDefeatsStep(
	state: OnboardingSharedState,
	onAction: (OnboardingAction) -> Unit,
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
			text = stringResource(R.string.onb_a3_defeats_headline),
			style = MaterialTheme.typography.headlineMedium,
			color = MaterialTheme.colorScheme.onSurface,
		)
		Text(
			text = stringResource(R.string.onb_a3_defeats_subtitle),
			style = MaterialTheme.typography.bodyMedium,
			color = MaterialTheme.colorScheme.onSurfaceVariant,
		)
		FlowRow(
			horizontalArrangement = Arrangement.spacedBy(8.dp),
			verticalArrangement = Arrangement.spacedBy(8.dp),
			modifier = Modifier.fillMaxWidth(),
		) {
			MorningTrap.entries.forEach { trap ->
				FilterChip(
					selected = trap in state.selectedTraps,
					onClick = { onAction(OnboardingAction.ToggleTrap(trap)) },
					label = { Text(text = stringResource(trap.labelRes)) },
				)
			}
		}
	}
}

@Composable
private fun StretchCadenceStep(
	state: OnboardingSharedState,
	onAction: (OnboardingAction) -> Unit,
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
			text = stringResource(R.string.onb_a3_cadence_headline),
			style = MaterialTheme.typography.headlineMedium,
			color = MaterialTheme.colorScheme.onSurface,
		)
		Text(
			text = stringResource(R.string.onb_a3_cadence_subtitle),
			style = MaterialTheme.typography.bodyMedium,
			color = MaterialTheme.colorScheme.onSurfaceVariant,
		)
		CADENCE_INTERVALS.forEachIndexed { index, intervalMinutes ->
			val isSelected = state.intervalMinutes == intervalMinutes
			val containerColor = if (isSelected) {
				MaterialTheme.colorScheme.primaryContainer
			} else {
				MaterialTheme.colorScheme.surfaceContainer
			}
			Surface(
				onClick = { onAction(OnboardingAction.SetIntervalMinutes(intervalMinutes)) },
				shape = RoundedCornerShape(20.dp),
				color = containerColor,
				modifier = Modifier.fillMaxWidth(),
			) {
				Column(
					modifier = Modifier.padding(18.dp),
					verticalArrangement = Arrangement.spacedBy(4.dp),
				) {
					Text(
						text = stringResource(CADENCE_TITLES[index]),
						style = MaterialTheme.typography.titleMedium,
						color = MaterialTheme.colorScheme.onSurface,
					)
					Text(
						text = stringResource(CADENCE_DESCRIPTIONS[index]),
						style = MaterialTheme.typography.bodySmall,
						color = MaterialTheme.colorScheme.onSurfaceVariant,
					)
				}
			}
		}
	}
}

@Composable
private fun StretchArchetypeStep(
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
			text = stringResource(R.string.onb_a3_archetype_headline),
			style = MaterialTheme.typography.headlineMedium,
			color = MaterialTheme.colorScheme.onSurface,
		)
		ArchetypeMirrorCard(
			archetype = state.archetype(),
			footer = {
				Text(
					text = stringResource(R.string.onb_a3_archetype_footer),
					style = MaterialTheme.typography.labelLarge,
					color = MaterialTheme.colorScheme.primary,
					textAlign = TextAlign.Center,
				)
			},
		)
	}
}
