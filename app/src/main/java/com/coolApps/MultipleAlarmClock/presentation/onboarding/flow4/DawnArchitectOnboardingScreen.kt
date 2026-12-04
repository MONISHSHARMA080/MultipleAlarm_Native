package com.coolApps.MultipleAlarmClock.presentation.onboarding.flow4

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.coolApps.MultipleAlarmClock.R
import com.coolApps.MultipleAlarmClock.data.paywall.PaywallTriggerType
import com.coolApps.MultipleAlarmClock.presentation.onboarding.shared.DaySixTrialPaywallContent
import com.coolApps.MultipleAlarmClock.presentation.onboarding.shared.HoldToArmRitual
import com.coolApps.MultipleAlarmClock.presentation.onboarding.shared.OnboardingAction
import com.coolApps.MultipleAlarmClock.presentation.onboarding.shared.OnboardingSharedState
import com.coolApps.MultipleAlarmClock.presentation.onboarding.shared.OnboardingSharedViewModel
import com.coolApps.MultipleAlarmClock.presentation.onboarding.shared.OnboardingShell
import com.coolApps.MultipleAlarmClock.presentation.onboarding.shared.OnboardingStepEffect
import com.coolApps.MultipleAlarmClock.presentation.onboarding.shared.SoftPermissionContent
import com.coolApps.MultipleAlarmClock.presentation.onboarding.shared.scheduleSummary
import dev.zacsweers.metrox.viewmodel.metroViewModel

private const val VARIANT_TAG = "flow4_dawn_architect"
private const val STEP_HOOK = 0
private const val STEP_FIRST_QUIZ = 1
private const val STEP_ACT_ONE_END = 8
private const val STEP_ACT_TWO_END = 13
private const val STEP_RITUAL = 14
private const val STEP_PERM = 15
private const val STEP_PAYWALL = 16
private const val STEP_ARMED = 17
private const val TOTAL_STEPS = 18
private const val RITUAL_HOLD_MS = 1_500L

@Composable
fun DawnArchitectOnboardingScreen(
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
		primaryCtaLabel = dawnPrimaryLabel(stepIndex),
		secondaryCtaLabel = dawnSecondaryLabel(stepIndex),
		canGoBack = stepIndex in STEP_FIRST_QUIZ..STEP_ACT_TWO_END,
		onBackClick = { stepIndex -= 1 },
		onPrimaryClick = {
			stepIndex = handleDawnPrimary(
				stepIndex = stepIndex,
				onAction = viewModel::onAction,
				onShowPaywall = onShowPaywall,
				onNavigateHome = onNavigateHome,
			)
		},
		onSecondaryClick = {
			stepIndex = handleDawnSecondary(
				stepIndex = stepIndex,
				onAction = viewModel::onAction,
				onNavigateHome = onNavigateHome,
			)
		},
		modifier = modifier,
	) { activeStep ->
		DawnActiveStep(
			stepIndex = activeStep,
			state = state,
			onAction = viewModel::onAction,
			onCompleteRitual = {
				viewModel.onAction(OnboardingAction.SaveAlarm(VARIANT_TAG))
				stepIndex = STEP_PERM
			},
		)
	}
}

@Composable
private fun DawnActiveStep(
	stepIndex: Int,
	state: OnboardingSharedState,
	onAction: (OnboardingAction) -> Unit,
	onCompleteRitual: () -> Unit,
) {
	when (stepIndex) {
		in STEP_HOOK..STEP_ACT_ONE_END -> DawnActOneStep(stepIndex = stepIndex, state = state, onAction = onAction)
		STEP_RITUAL -> HoldToArmRitual(
			label = stringResource(R.string.onb_f4_ritual_label),
			holdDurationMs = RITUAL_HOLD_MS,
			onComplete = onCompleteRitual,
		)
		STEP_PERM -> SoftPermissionContent(
			state = state,
			onRefreshPermissions = { onAction(OnboardingAction.RefreshPermissions) },
			headline = stringResource(R.string.onb_f4_perm_headline),
		)
		STEP_PAYWALL -> DaySixTrialPaywallContent(
			scheduleSummary = state.scheduleSummary(),
			headline = stringResource(R.string.onb_f4_paywall_headline),
		)
		else -> DawnActTwoStep(stepIndex = stepIndex, state = state)
	}
}

private fun handleDawnPrimary(
	stepIndex: Int,
	onAction: (OnboardingAction) -> Unit,
	onShowPaywall: (PaywallTriggerType) -> Unit,
	onNavigateHome: () -> Unit,
): Int {
	when (stepIndex) {
		STEP_ACT_ONE_END -> onAction(OnboardingAction.ApplyArchetypeDefaults)
		STEP_PERM -> onAction(OnboardingAction.MarkFinished(VARIANT_TAG))
		STEP_PAYWALL -> {
			onShowPaywall(PaywallTriggerType.OnboardingEnd)
			return STEP_ARMED
		}
		STEP_ARMED -> {
			onNavigateHome()
			return STEP_ARMED
		}
	}
	return (stepIndex + 1).coerceAtMost(maximumValue = STEP_ARMED)
}

private fun handleDawnSecondary(
	stepIndex: Int,
	onAction: (OnboardingAction) -> Unit,
	onNavigateHome: () -> Unit,
): Int = when (stepIndex) {
	STEP_PERM -> {
		onAction(OnboardingAction.MarkFinished(VARIANT_TAG))
		STEP_PAYWALL
	}
	STEP_PAYWALL -> {
		onNavigateHome()
		STEP_ARMED
	}
	else -> stepIndex
}

@Composable
private fun dawnSecondaryLabel(stepIndex: Int): String? = when (stepIndex) {
	STEP_PERM -> stringResource(R.string.onb_skip_for_now)
	STEP_PAYWALL -> stringResource(R.string.onb_f4_keep_free)
	else -> null
}

@Composable
private fun dawnPrimaryLabel(stepIndex: Int): String? = when (stepIndex) {
	STEP_HOOK -> stringResource(R.string.onb_f4_cta_design)
	STEP_RITUAL -> null
	STEP_PAYWALL -> stringResource(R.string.onb_start_trial)
	STEP_ARMED -> stringResource(R.string.onb_f4_cta_open)
	else -> stringResource(R.string.onb_continue)
}
