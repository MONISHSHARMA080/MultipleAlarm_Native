package com.coolApps.MultipleAlarmClock.presentation.onboarding.flow2

import androidx.annotation.StringRes
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.coolApps.MultipleAlarmClock.R
import com.coolApps.MultipleAlarmClock.data.paywall.PaywallTriggerType
import com.coolApps.MultipleAlarmClock.presentation.onboarding.shared.OnboardingAction
import com.coolApps.MultipleAlarmClock.presentation.onboarding.shared.OnboardingSharedState
import com.coolApps.MultipleAlarmClock.presentation.onboarding.shared.OnboardingSharedViewModel
import com.coolApps.MultipleAlarmClock.presentation.onboarding.shared.OnboardingShell
import dev.zacsweers.metrox.viewmodel.metroViewModel
import java.util.Locale

private const val FLOW_ID = "set_a_flow_2"

internal enum class CascadeStep(
	@StringRes val primaryLabelRes: Int,
	@StringRes val secondaryLabelRes: Int? = null,
) {
	HOOK(primaryLabelRes = R.string.onb_a2_hook_cta),
	SLEEP_DEPTH(primaryLabelRes = R.string.onb_a2_next_cta),
	MORNING_ENEMY(primaryLabelRes = R.string.onb_a2_next_cta),
	WAKE_PRESETS(primaryLabelRes = R.string.onb_a2_wake_cta),
	ARCHETYPE(primaryLabelRes = R.string.onb_a2_archetype_cta),
	RHYTHM_DEMO(primaryLabelRes = R.string.onb_a2_rhythm_cta),
	FINE_TUNE(primaryLabelRes = R.string.onb_a2_finetune_cta),
	REPEAT_DAYS(primaryLabelRes = R.string.onb_a2_repeat_cta),
	PERMISSIONS(
		primaryLabelRes = R.string.onb_a2_perm_cta,
		secondaryLabelRes = R.string.onb_a2_perm_skip,
	),
	CELEBRATION(primaryLabelRes = R.string.onb_a2_celebration_cta),
	PAYWALL(
		primaryLabelRes = R.string.onb_a2_paywall_cta,
		secondaryLabelRes = R.string.onb_a2_paywall_free,
	),
}

@Composable
fun CascadeOnboardingScreen(
	onShowPaywall: (PaywallTriggerType) -> Unit,
	onNavigateHome: () -> Unit,
	modifier: Modifier = Modifier,
	viewModel: OnboardingSharedViewModel = metroViewModel(),
) {
	val state by viewModel.uiState.collectAsStateWithLifecycle()
	var step by rememberSaveable { mutableStateOf(CascadeStep.HOOK) }

	DisposableEffect(step) {
		viewModel.onAction(
			OnboardingAction.TrackStepViewed(
				flowId = FLOW_ID,
				stepName = step.name.lowercase(Locale.US),
				stepIndex = step.ordinal,
			),
		)
		onDispose {}
	}

	val progress = (step.ordinal + 1).toFloat() / CascadeStep.entries.size.toFloat()

	OnboardingShell(
		stepKey = step,
		progress = progress,
		primaryLabel = stringResource(step.primaryLabelRes),
		onPrimaryClick = {
			handleCascadePrimary(
				step = step,
				onAction = viewModel::onAction,
				onStepChange = { next -> step = next },
				onShowPaywall = onShowPaywall,
			)
		},
		modifier = modifier,
		canGoBack = step.ordinal > 0,
		onBack = {
			val prevIndex = (step.ordinal - 1).coerceAtLeast(0)
			step = CascadeStep.entries[prevIndex]
		},
		isWarmBackground = isCascadeWarmStep(step),
		secondaryLabel = step.secondaryLabelRes?.let { stringResource(it) },
		onSecondaryClick = step.secondaryLabelRes?.let {
			{
				handleCascadeSecondary(
					step = step,
					onAction = viewModel::onAction,
					onStepChange = { next -> step = next },
					onNavigateHome = onNavigateHome,
				)
			}
		},
	) { targetStep ->
		CascadeStepBody(
			step = targetStep,
			state = state,
			onAction = viewModel::onAction,
			onAutoAdvanceFromEnemy = { step = CascadeStep.WAKE_PRESETS },
		)
	}
}

private fun isCascadeWarmStep(step: CascadeStep): Boolean =
	step == CascadeStep.ARCHETYPE || step == CascadeStep.CELEBRATION || step == CascadeStep.PAYWALL

private fun handleCascadePrimary(
	step: CascadeStep,
	onAction: (OnboardingAction) -> Unit,
	onStepChange: (CascadeStep) -> Unit,
	onShowPaywall: (PaywallTriggerType) -> Unit,
) {
	if (step == CascadeStep.PAYWALL) {
		onShowPaywall(PaywallTriggerType.OnboardingEnd)
		return
	}
	if (step == CascadeStep.WAKE_PRESETS) onAction(OnboardingAction.ApplyArchetypeDefaults)
	if (step == CascadeStep.PERMISSIONS) onAction(OnboardingAction.SaveAlarm)
	if (step == CascadeStep.CELEBRATION) onAction(OnboardingAction.FinishOnboarding)
	val nextIndex = (step.ordinal + 1).coerceAtMost(CascadeStep.entries.lastIndex)
	onStepChange(CascadeStep.entries[nextIndex])
}

private fun handleCascadeSecondary(
	step: CascadeStep,
	onAction: (OnboardingAction) -> Unit,
	onStepChange: (CascadeStep) -> Unit,
	onNavigateHome: () -> Unit,
) {
	if (step == CascadeStep.PERMISSIONS) {
		onAction(OnboardingAction.SaveAlarm)
		onStepChange(CascadeStep.CELEBRATION)
	} else if (step == CascadeStep.PAYWALL) {
		onNavigateHome()
	}
}

@Composable
private fun CascadeStepBody(
	step: CascadeStep,
	state: OnboardingSharedState,
	onAction: (OnboardingAction) -> Unit,
	onAutoAdvanceFromEnemy: () -> Unit,
) {
	if (step.ordinal <= CascadeStep.ARCHETYPE.ordinal) {
		CascadeEarlyStepBody(
			step = step,
			state = state,
			onAction = onAction,
			onAutoAdvanceFromEnemy = onAutoAdvanceFromEnemy,
		)
	} else {
		CascadeLateStepBody(
			step = step,
			state = state,
			onAction = onAction,
		)
	}
}
