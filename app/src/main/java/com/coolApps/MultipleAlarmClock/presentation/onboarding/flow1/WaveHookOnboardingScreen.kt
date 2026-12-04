package com.coolApps.MultipleAlarmClock.presentation.onboarding.flow1

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.coolApps.MultipleAlarmClock.R
import com.coolApps.MultipleAlarmClock.data.paywall.PaywallTriggerType
import com.coolApps.MultipleAlarmClock.presentation.onboarding.shared.AlarmStretcherControl
import com.coolApps.MultipleAlarmClock.presentation.onboarding.shared.ArchetypeMirrorCard
import com.coolApps.MultipleAlarmClock.presentation.onboarding.shared.DaySixTrialPaywallContent
import com.coolApps.MultipleAlarmClock.presentation.onboarding.shared.MorningTrap
import com.coolApps.MultipleAlarmClock.presentation.onboarding.shared.OnboardingAction
import com.coolApps.MultipleAlarmClock.presentation.onboarding.shared.OnboardingMascot
import com.coolApps.MultipleAlarmClock.presentation.onboarding.shared.OnboardingSharedState
import com.coolApps.MultipleAlarmClock.presentation.onboarding.shared.OnboardingSharedViewModel
import com.coolApps.MultipleAlarmClock.presentation.onboarding.shared.OnboardingShell
import com.coolApps.MultipleAlarmClock.presentation.onboarding.shared.OnboardingSlider
import com.coolApps.MultipleAlarmClock.presentation.onboarding.shared.OnboardingStepEffect
import com.coolApps.MultipleAlarmClock.presentation.onboarding.shared.ScheduleSetupCard
import com.coolApps.MultipleAlarmClock.presentation.onboarding.shared.SoftPermissionContent
import com.coolApps.MultipleAlarmClock.presentation.onboarding.shared.resolvedArchetype
import com.coolApps.MultipleAlarmClock.presentation.onboarding.shared.scheduleSummary
import dev.zacsweers.metrox.viewmodel.metroViewModel

private const val VARIANT_TAG = "flow1_wave_hook"
private const val STEP_HOOK = 0
private const val STEP_QUIZ = 1
private const val STEP_MIRROR = 2
private const val STEP_SETUP = 3
private const val STEP_PERMISSION = 4
private const val STEP_PAYWALL = 5
private const val TOTAL_STEPS = 6
private const val PROGRESS_HOOK = 0.25f
private const val PROGRESS_QUIZ = 0.45f
private const val PROGRESS_MIRROR = 0.65f
private const val PROGRESS_SETUP = 0.85f
private const val PROGRESS_DONE = 1f
private const val SNOOZE_LOW_THRESHOLD = 0.35f
private const val SNOOZE_MID_THRESHOLD = 0.7f
private const val POKE_WAKE_STEP = 0.5f

@Composable
fun WaveHookOnboardingScreen(
	onNavigateHome: () -> Unit,
	onShowPaywall: (PaywallTriggerType) -> Unit,
	modifier: Modifier = Modifier,
	viewModel: OnboardingSharedViewModel = metroViewModel(),
) {
	val state by viewModel.uiState.collectAsStateWithLifecycle()
	var stepIndex by rememberSaveable { mutableIntStateOf(STEP_HOOK) }

	OnboardingStepEffect(stepKey = stepIndex) {
		viewModel.onAction(OnboardingAction.TrackStep(variantTag = VARIANT_TAG, stepName = "step_${stepIndex + 1}"))
	}

	OnboardingShell(
		stepIndex = stepIndex,
		totalSteps = TOTAL_STEPS,
		progressFraction = waveHookProgress(stepIndex),
		primaryCtaLabel = waveHookPrimaryLabel(stepIndex = stepIndex, isSavingAlarm = state.isSavingAlarm),
		secondaryCtaLabel = waveHookSecondaryLabel(stepIndex),
		canGoBack = stepIndex in STEP_QUIZ..STEP_SETUP,
		onBackClick = { stepIndex -= 1 },
		onPrimaryClick = {
			stepIndex = handleWaveHookPrimary(
				stepIndex = stepIndex,
				onAction = viewModel::onAction,
				onShowPaywall = onShowPaywall,
			)
		},
		onSecondaryClick = {
			stepIndex = handleWaveHookSecondary(
				stepIndex = stepIndex,
				onNavigateHome = onNavigateHome,
			)
		},
		modifier = modifier,
	) { activeStep ->
		WaveHookStepContent(stepIndex = activeStep, state = state, onAction = viewModel::onAction)
	}
}

@Composable
private fun waveHookPrimaryLabel(stepIndex: Int, isSavingAlarm: Boolean): String = when (stepIndex) {
	STEP_HOOK -> stringResource(R.string.onb_f1_cta_hook)
	STEP_QUIZ -> stringResource(R.string.onb_f1_cta_mirror)
	STEP_MIRROR -> stringResource(R.string.onb_f1_cta_setup)
	STEP_SETUP -> stringResource(if (isSavingAlarm) R.string.onb_saving else R.string.onb_f1_cta_save)
	STEP_PERMISSION -> stringResource(R.string.onb_continue)
	else -> stringResource(R.string.onb_start_trial)
}

@Composable
private fun waveHookSecondaryLabel(stepIndex: Int): String? = when (stepIndex) {
	STEP_PERMISSION -> stringResource(R.string.onb_f1_skip_perm)
	STEP_PAYWALL -> stringResource(R.string.onb_continue_free)
	else -> null
}

private fun waveHookProgress(stepIndex: Int): Float = when (stepIndex) {
	STEP_HOOK -> PROGRESS_HOOK
	STEP_QUIZ -> PROGRESS_QUIZ
	STEP_MIRROR -> PROGRESS_MIRROR
	STEP_SETUP -> PROGRESS_SETUP
	else -> PROGRESS_DONE
}

private fun handleWaveHookPrimary(
	stepIndex: Int,
	onAction: (OnboardingAction) -> Unit,
	onShowPaywall: (PaywallTriggerType) -> Unit,
): Int {
	when (stepIndex) {
		STEP_QUIZ -> onAction(OnboardingAction.ApplyArchetypeDefaults)
		STEP_SETUP -> onAction(OnboardingAction.SaveAlarm(VARIANT_TAG))
		STEP_PERMISSION -> onAction(OnboardingAction.MarkFinished(VARIANT_TAG))
		STEP_PAYWALL -> {
			onAction(OnboardingAction.MarkFinished(VARIANT_TAG))
			onShowPaywall(PaywallTriggerType.OnboardingEnd)
			return STEP_PAYWALL
		}
	}
	return (stepIndex + 1).coerceAtMost(maximumValue = STEP_PAYWALL)
}

private fun handleWaveHookSecondary(stepIndex: Int, onNavigateHome: () -> Unit): Int = when (stepIndex) {
	STEP_PERMISSION -> STEP_PAYWALL
	STEP_PAYWALL -> {
		onNavigateHome()
		STEP_PAYWALL
	}
	else -> stepIndex
}

@Composable
private fun WaveHookStepContent(
	stepIndex: Int,
	state: OnboardingSharedState,
	onAction: (OnboardingAction) -> Unit,
) {
	when (stepIndex) {
		STEP_HOOK -> WaveHookInteractiveStep(state = state, onAction = onAction)
		STEP_QUIZ -> WaveHookQuizStep(state = state, onAction = onAction)
		STEP_MIRROR -> WaveHookPipMirrorStep(state = state)
		STEP_SETUP -> ScheduleSetupCard(state = state, onAction = onAction)
		STEP_PERMISSION -> SoftPermissionContent(
			state = state,
			onRefreshPermissions = { onAction(OnboardingAction.RefreshPermissions) },
		)
		else -> DaySixTrialPaywallContent(scheduleSummary = state.scheduleSummary())
	}
}

@Composable
private fun WaveHookInteractiveStep(
	state: OnboardingSharedState,
	onAction: (OnboardingAction) -> Unit,
) {
	Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
		Text(
			text = stringResource(R.string.onb_f1_hook_title),
			style = MaterialTheme.typography.displaySmall,
			fontWeight = FontWeight.Bold,
		)
		Text(
			text = stringResource(R.string.onb_f1_hook_sub),
			style = MaterialTheme.typography.bodyLarge,
			color = MaterialTheme.colorScheme.onSurfaceVariant,
		)
		AlarmStretcherControl(
			startHour = state.startHour,
			startMinute = state.startMinute,
			windowMinutes = state.windowMinutes,
			intervalMinutes = state.intervalMinutes,
			onWindowChange = { onAction(OnboardingAction.SetWindowMinutes(it)) },
			onIntervalChange = { onAction(OnboardingAction.SetIntervalMinutes(it)) },
		)
	}
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun WaveHookQuizStep(
	state: OnboardingSharedState,
	onAction: (OnboardingAction) -> Unit,
) {
	val snoozeCaptionRes = when {
		state.snoozeScore < SNOOZE_LOW_THRESHOLD -> R.string.onb_f1_snooze_low
		state.snoozeScore < SNOOZE_MID_THRESHOLD -> R.string.onb_f1_snooze_mid
		else -> R.string.onb_f1_snooze_high
	}
	Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
		Text(
			text = stringResource(R.string.onb_f1_quiz_title),
			style = MaterialTheme.typography.headlineMedium,
			fontWeight = FontWeight.Bold,
		)
		Text(
			text = stringResource(snoozeCaptionRes),
			style = MaterialTheme.typography.titleMedium,
			color = MaterialTheme.colorScheme.primary,
		)
		OnboardingSlider(
			value = state.snoozeScore,
			valueRange = 0f..1f,
			onValueChange = { score -> onAction(OnboardingAction.SetSnoozeScore(score)) },
		)
		Text(
			text = stringResource(R.string.onb_f1_quiz_trap_title),
			style = MaterialTheme.typography.titleMedium,
			fontWeight = FontWeight.SemiBold,
		)
		FlowRow(
			horizontalArrangement = Arrangement.spacedBy(8.dp),
			verticalArrangement = Arrangement.spacedBy(8.dp),
		) {
			MorningTrap.entries.forEach { trap ->
				FilterChip(
					selected = state.primaryTrap == trap,
					onClick = { onAction(OnboardingAction.SelectTrap(trap)) },
					label = { Text(stringResource(trap.labelRes)) },
				)
			}
		}
	}
}

@Composable
private fun WaveHookPipMirrorStep(state: OnboardingSharedState) {
	val haptic = LocalHapticFeedback.current
	var pokeCount by rememberSaveable { mutableIntStateOf(0) }
	val archetype = state.resolvedArchetype()
	val pipCaptionRes = when (pokeCount) {
		0 -> R.string.onb_f1_pip_tap
		1 -> R.string.onb_f1_pip_squint
		else -> R.string.onb_f1_pip_awake
	}
	val wakefulness = (pokeCount * POKE_WAKE_STEP).coerceIn(minimumValue = 0f, maximumValue = 1f)
	Column(
		modifier = Modifier.fillMaxWidth(),
		horizontalAlignment = Alignment.CenterHorizontally,
		verticalArrangement = Arrangement.spacedBy(12.dp),
	) {
		OnboardingMascot(
			wakefulness = wakefulness,
			modifier = Modifier.clickable {
				pokeCount += 1
				haptic.performHapticFeedback(HapticFeedbackType.LongPress)
			},
		)
		Text(
			text = stringResource(pipCaptionRes),
			style = MaterialTheme.typography.labelLarge,
			color = MaterialTheme.colorScheme.primary,
		)
		ArchetypeMirrorCard(
			archetype = archetype,
			wakefulness = wakefulness,
		)
	}
}
