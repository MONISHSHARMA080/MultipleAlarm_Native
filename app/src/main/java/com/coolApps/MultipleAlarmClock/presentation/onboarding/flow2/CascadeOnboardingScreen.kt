package com.coolApps.MultipleAlarmClock.presentation.onboarding.flow2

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
import com.coolApps.MultipleAlarmClock.presentation.onboarding.shared.OnboardingAction
import com.coolApps.MultipleAlarmClock.presentation.onboarding.shared.OnboardingSharedState
import com.coolApps.MultipleAlarmClock.presentation.onboarding.shared.OnboardingSharedViewModel
import com.coolApps.MultipleAlarmClock.presentation.onboarding.shared.OnboardingShell
import com.coolApps.MultipleAlarmClock.presentation.onboarding.shared.OnboardingStepEffect
import com.coolApps.MultipleAlarmClock.presentation.onboarding.shared.ScheduleSetupCard
import com.coolApps.MultipleAlarmClock.presentation.onboarding.shared.SoftPermissionContent
import com.coolApps.MultipleAlarmClock.presentation.onboarding.shared.scheduleSummary
import dev.zacsweers.metrox.viewmodel.metroViewModel

private const val VARIANT_TAG = "flow2_cascade_dozy"
private const val STEP_HOOK = 0
private const val STEP_DEPTH = 1
private const val STEP_ENEMY = 2
private const val STEP_TIME = 3
private const val STEP_PROFILE = 4
private const val STEP_DEMO = 5
private const val STEP_SETUP = 6
private const val STEP_DAYS = 7
private const val STEP_PERM = 8
private const val STEP_ARMED = 9
private const val STEP_PAYWALL = 10
private const val TOTAL_STEPS = 11

@Composable
fun CascadeOnboardingScreen(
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
		primaryCtaLabel = cascadePrimaryLabel(stepIndex = stepIndex, isSavingAlarm = state.isSavingAlarm),
		secondaryCtaLabel = cascadeSecondaryLabel(stepIndex),
		canGoBack = stepIndex in STEP_DEPTH..STEP_DAYS,
		onBackClick = { stepIndex -= 1 },
		onPrimaryClick = {
			stepIndex = handleCascadePrimary(
				stepIndex = stepIndex,
				onAction = viewModel::onAction,
				onShowPaywall = onShowPaywall,
			)
		},
		onSecondaryClick = {
			if (stepIndex == STEP_PERM) {
				viewModel.onAction(OnboardingAction.SaveAlarm(VARIANT_TAG))
				stepIndex = STEP_ARMED
			} else if (stepIndex == STEP_PAYWALL) {
				viewModel.onAction(OnboardingAction.MarkFinished(VARIANT_TAG))
				onNavigateHome()
			}
		},
		modifier = modifier,
	) { activeStep ->
		CascadeActiveStep(
			stepIndex = activeStep,
			state = state,
			onAction = viewModel::onAction,
			onAutoAdvance = { stepIndex = (stepIndex + 1).coerceAtMost(maximumValue = STEP_PAYWALL) },
		)
	}
}

@Composable
private fun CascadeActiveStep(
	stepIndex: Int,
	state: OnboardingSharedState,
	onAction: (OnboardingAction) -> Unit,
	onAutoAdvance: () -> Unit,
) {
	when (stepIndex) {
		STEP_SETUP -> ScheduleSetupCard(state = state, onAction = onAction)
		STEP_PERM -> SoftPermissionContent(
			state = state,
			onRefreshPermissions = { onAction(OnboardingAction.RefreshPermissions) },
			headline = stringResource(R.string.onb_f2_perm_headline),
			subcopy = stringResource(R.string.onb_f2_perm_subcopy),
		)
		STEP_PAYWALL -> DaySixTrialPaywallContent(scheduleSummary = state.scheduleSummary())
		else -> CascadeCustomStep(
			stepIndex = stepIndex,
			state = state,
			onAction = onAction,
			onAutoAdvance = onAutoAdvance,
		)
	}
}

private fun handleCascadePrimary(
	stepIndex: Int,
	onAction: (OnboardingAction) -> Unit,
	onShowPaywall: (PaywallTriggerType) -> Unit,
): Int {
	when (stepIndex) {
		STEP_TIME -> onAction(OnboardingAction.ApplyArchetypeDefaults)
		STEP_PERM -> onAction(OnboardingAction.SaveAlarm(VARIANT_TAG))
		STEP_ARMED -> onAction(OnboardingAction.MarkFinished(VARIANT_TAG))
		STEP_PAYWALL -> {
			onAction(OnboardingAction.MarkFinished(VARIANT_TAG))
			onShowPaywall(PaywallTriggerType.OnboardingEnd)
			return STEP_PAYWALL
		}
	}
	return (stepIndex + 1).coerceAtMost(maximumValue = STEP_PAYWALL)
}

@Composable
private fun cascadeSecondaryLabel(stepIndex: Int): String? = when (stepIndex) {
	STEP_PERM -> stringResource(R.string.onb_not_now)
	STEP_PAYWALL -> stringResource(R.string.onb_continue_free)
	else -> null
}

private val CASCADE_PRIMARY_RES = mapOf(
	STEP_HOOK to R.string.onb_f2_cta_hook,
	STEP_DEPTH to R.string.onb_next,
	STEP_TIME to R.string.onb_f2_cta_profile,
	STEP_PROFILE to R.string.onb_f2_cta_rhythm,
	STEP_DEMO to R.string.onb_f2_cta_build,
	STEP_SETUP to R.string.onb_f2_cta_good,
	STEP_DAYS to R.string.onb_f2_cta_schedule,
	STEP_ARMED to R.string.onb_continue,
)

@Composable
private fun cascadePrimaryLabel(stepIndex: Int, isSavingAlarm: Boolean): String? {
	if (stepIndex == STEP_ENEMY) return null
	if (stepIndex == STEP_PERM) {
		return stringResource(if (isSavingAlarm) R.string.onb_saving else R.string.onb_f2_cta_activate)
	}
	return stringResource(CASCADE_PRIMARY_RES[stepIndex] ?: R.string.onb_start_trial)
}
