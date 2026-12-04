package com.coolApps.MultipleAlarmClock.presentation.onboarding.flow4

import androidx.annotation.StringRes
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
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
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.coolApps.MultipleAlarmClock.R
import com.coolApps.MultipleAlarmClock.presentation.onboarding.shared.AlarmStretcherControl
import com.coolApps.MultipleAlarmClock.presentation.onboarding.shared.MorningTrap
import com.coolApps.MultipleAlarmClock.presentation.onboarding.shared.OnboardingAction
import com.coolApps.MultipleAlarmClock.presentation.onboarding.shared.OnboardingMascot
import com.coolApps.MultipleAlarmClock.presentation.onboarding.shared.OnboardingSharedState

private const val EMPATHY_WAKEFULNESS = 0.62f

private val MANUAL_COUNT_RES_LIST = listOf(
	R.string.onb_a4_manual_count_1_2,
	R.string.onb_a4_manual_count_3_5,
	R.string.onb_a4_manual_count_6_10,
	R.string.onb_a4_manual_count_10_plus,
)

@Composable
internal fun DawnArchitectQuizStepContent(
	step: DawnArchitectStep,
	state: OnboardingSharedState,
	onAction: (OnboardingAction) -> Unit,
	modifier: Modifier = Modifier,
) {
	when (step) {
		DawnArchitectStep.HOOK -> HookStep(
			state = state,
			onAction = onAction,
			modifier = modifier,
		)
		DawnArchitectStep.SNOOZE_SPECTRUM -> SpectrumSliderStep(
			title = stringResource(R.string.onb_a4_snooze_title),
			lowLabel = stringResource(R.string.onb_a4_snooze_low),
			highLabel = stringResource(R.string.onb_a4_snooze_high),
			score = state.snoozeScore,
			onScoreChange = { score -> onAction(OnboardingAction.SetSnoozeScore(score)) },
			modifier = modifier,
		)
		DawnArchitectStep.BRAIN_BOOT_SPECTRUM -> SpectrumSliderStep(
			title = stringResource(R.string.onb_a4_brain_title),
			lowLabel = stringResource(R.string.onb_a4_brain_low),
			highLabel = stringResource(R.string.onb_a4_brain_high),
			score = state.brainFogScore,
			onScoreChange = { score -> onAction(OnboardingAction.SetBrainFogScore(score)) },
			modifier = modifier,
		)
		DawnArchitectStep.PRIMARY_TRAP -> PrimaryTrapStep(
			selectedTrap = state.primaryTrap,
			onSelectTrap = { trap -> onAction(OnboardingAction.SelectPrimaryTrap(trap)) },
			modifier = modifier,
		)
		DawnArchitectStep.EMPATHY_VALIDATION -> EmpathyValidationStep(
			trap = state.primaryTrap,
			modifier = modifier,
		)
		DawnArchitectStep.MANUAL_ALARM_COUNT -> ManualAlarmCountStep(
			selectedCountLabel = state.manualAlarmCountLabel,
			onSelectCount = { label -> onAction(OnboardingAction.SetManualAlarmCount(label)) },
			modifier = modifier,
		)
		DawnArchitectStep.WAKE_UP_RUNWAY,
		DawnArchitectStep.NUDGE_FREQUENCY,
		DawnArchitectStep.DAYS_AND_MANTRA,
		DawnArchitectStep.BLUEPRINT_LOADING,
		DawnArchitectStep.ARCHETYPE_MIRROR,
		DawnArchitectStep.SEQUENCE_TEST_DRIVE,
		DawnArchitectStep.SOUND_VIBE,
		DawnArchitectStep.BLUEPRINT_CARD,
		DawnArchitectStep.HOLD_TO_ARM,
		DawnArchitectStep.SOFT_PERMISSIONS,
		DawnArchitectStep.SOFT_PAYWALL,
		DawnArchitectStep.BLUEPRINT_ARMED,
		-> Unit
	}
}

@Composable
private fun HookStep(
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
			text = stringResource(R.string.onb_a4_hook_title),
			style = MaterialTheme.typography.headlineMedium,
			color = MaterialTheme.colorScheme.onSurface,
		)
		Text(
			text = stringResource(R.string.onb_a4_hook_subtitle),
			style = MaterialTheme.typography.bodyMedium,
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
private fun SpectrumSliderStep(
	title: String,
	lowLabel: String,
	highLabel: String,
	score: Float,
	onScoreChange: (Float) -> Unit,
	modifier: Modifier = Modifier,
) {
	val clampedScore = score.coerceIn(minimumValue = 0f, maximumValue = 1f)
	val sliderState = rememberSliderState(value = clampedScore)
	sliderState.value = clampedScore

	Column(
		modifier = modifier
			.fillMaxSize()
			.verticalScroll(rememberScrollState())
			.padding(horizontal = 24.dp, vertical = 16.dp),
		verticalArrangement = Arrangement.spacedBy(24.dp),
	) {
		Text(
			text = title,
			style = MaterialTheme.typography.headlineMedium,
			color = MaterialTheme.colorScheme.onSurface,
		)
		OnboardingMascot(
			wakefulness = 1f - clampedScore,
			size = 112.dp,
			modifier = Modifier.align(Alignment.CenterHorizontally),
		)
		SpectrumSliderCard(
			lowLabel = lowLabel,
			highLabel = highLabel,
			sliderContent = {
				Slider(
					state = sliderState,
					onValueChange = onScoreChange,
					modifier = Modifier.fillMaxWidth(),
				)
			},
		)
	}
}

@Composable
private fun SpectrumSliderCard(
	lowLabel: String,
	highLabel: String,
	sliderContent: @Composable () -> Unit,
) {
	Surface(
		shape = RoundedCornerShape(24.dp),
		color = MaterialTheme.colorScheme.surfaceContainer,
		modifier = Modifier.fillMaxWidth(),
	) {
		Column(
			modifier = Modifier.padding(20.dp),
			verticalArrangement = Arrangement.spacedBy(12.dp),
		) {
			sliderContent()
			Row(
				modifier = Modifier.fillMaxWidth(),
				horizontalArrangement = Arrangement.SpaceBetween,
			) {
				Text(
					text = lowLabel,
					style = MaterialTheme.typography.labelMedium,
					color = MaterialTheme.colorScheme.onSurfaceVariant,
				)
				Text(
					text = highLabel,
					style = MaterialTheme.typography.labelMedium,
					color = MaterialTheme.colorScheme.primary,
				)
			}
		}
	}
}

@Composable
private fun PrimaryTrapStep(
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
			text = stringResource(R.string.onb_a4_trap_title),
			style = MaterialTheme.typography.headlineMedium,
			color = MaterialTheme.colorScheme.onSurface,
		)
		Text(
			text = stringResource(R.string.onb_a4_trap_subtitle),
			style = MaterialTheme.typography.bodyMedium,
			color = MaterialTheme.colorScheme.onSurfaceVariant,
		)
		MorningTrap.entries.forEach { trap ->
			TrapOptionCard(
				trap = trap,
				isSelected = trap == selectedTrap,
				onClick = { onSelectTrap(trap) },
			)
		}
	}
}

@Composable
private fun TrapOptionCard(
	trap: MorningTrap,
	isSelected: Boolean,
	onClick: () -> Unit,
) {
	val containerColor = if (isSelected) {
		MaterialTheme.colorScheme.primaryContainer
	} else {
		MaterialTheme.colorScheme.surfaceContainer
	}
	val border = if (isSelected) {
		BorderStroke(2.dp, MaterialTheme.colorScheme.primary)
	} else {
		null
	}
	Surface(
		onClick = onClick,
		shape = RoundedCornerShape(20.dp),
		color = containerColor,
		border = border,
		modifier = Modifier.fillMaxWidth(),
	) {
		Column(
			modifier = Modifier.padding(16.dp),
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

@Composable
private fun EmpathyValidationStep(
	trap: MorningTrap,
	modifier: Modifier = Modifier,
) {
	Column(
		modifier = modifier
			.fillMaxSize()
			.verticalScroll(rememberScrollState())
			.padding(horizontal = 24.dp, vertical = 24.dp),
		horizontalAlignment = Alignment.CenterHorizontally,
		verticalArrangement = Arrangement.Center,
	) {
		OnboardingMascot(
			wakefulness = EMPATHY_WAKEFULNESS,
			size = 128.dp,
		)
		Spacer(modifier = Modifier.height(24.dp))
		Text(
			text = stringResource(R.string.onb_a4_empathy_title),
			style = MaterialTheme.typography.headlineMedium,
			color = MaterialTheme.colorScheme.onSurface,
			textAlign = TextAlign.Center,
		)
		Spacer(modifier = Modifier.height(12.dp))
		Text(
			text = stringResource(empathyMessageRes(trap)),
			style = MaterialTheme.typography.bodyLarge,
			color = MaterialTheme.colorScheme.onSurfaceVariant,
			textAlign = TextAlign.Center,
		)
	}
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ManualAlarmCountStep(
	selectedCountLabel: String,
	onSelectCount: (String) -> Unit,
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
			text = stringResource(R.string.onb_a4_manual_count_title),
			style = MaterialTheme.typography.headlineMedium,
			color = MaterialTheme.colorScheme.onSurface,
		)
		FlowRow(
			horizontalArrangement = Arrangement.spacedBy(10.dp),
			verticalArrangement = Arrangement.spacedBy(10.dp),
		) {
			MANUAL_COUNT_RES_LIST.forEach { resId ->
				val label = stringResource(resId)
				FilterChip(
					selected = selectedCountLabel == label,
					onClick = { onSelectCount(label) },
					label = { Text(text = label) },
				)
			}
		}
		Surface(
			shape = RoundedCornerShape(20.dp),
			color = MaterialTheme.colorScheme.secondaryContainer,
			modifier = Modifier.fillMaxWidth(),
		) {
			Text(
				text = stringResource(R.string.onb_a4_manual_count_feedback, selectedCountLabel),
				style = MaterialTheme.typography.titleMedium,
				color = MaterialTheme.colorScheme.onSecondaryContainer,
				modifier = Modifier.padding(20.dp),
			)
		}
	}
}

@StringRes
private fun empathyMessageRes(trap: MorningTrap): Int = when (trap) {
	MorningTrap.SLEEP_THROUGH -> R.string.onb_a4_empathy_sleep_through
	MorningTrap.AUTO_PILOT_SNOOZE -> R.string.onb_a4_empathy_auto_pilot
	MorningTrap.ADHD_TIME_BLINDNESS -> R.string.onb_a4_empathy_time_blind
	MorningTrap.GENTLE_RAMP -> R.string.onb_a4_empathy_gentle_ramp
}
