package com.coolApps.MultipleAlarmClock.presentation.onboarding.flow3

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
import com.coolApps.MultipleAlarmClock.presentation.onboarding.shared.ScheduleSetupCard
import com.coolApps.MultipleAlarmClock.presentation.onboarding.shared.SoftPermissionContent
import com.coolApps.MultipleAlarmClock.presentation.onboarding.shared.scheduleSummary
import dev.zacsweers.metrox.viewmodel.metroViewModel

private const val VARIANT_TAG = "flow3_stretch_morning"
private const val STEP_HOOK = 0
private const val STEP_MEET_PIP = 1
private const val STEP_HONEST = 2
private const val STEP_DEFEAT = 3
private const val STEP_CADENCE = 4
private const val STEP_MIRROR = 5
private const val STEP_SETUP = 6
private const val STEP_RITUAL = 7
private const val STEP_PERM = 8
private const val STEP_LOCKED = 9
private const val STEP_PAYWALL = 10
private const val STEP_DONE = 11
private const val TOTAL_STEPS = 12
private const val RITUAL_HOLD_MS = 2_400L

@Composable
fun StretchMorningOnboardingScreen(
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
		primaryCtaLabel = stretchPrimaryLabel(stepIndex = stepIndex, isSavingAlarm = state.isSavingAlarm),
		secondaryCtaLabel = stretchSecondaryLabel(stepIndex),
		canGoBack = stepIndex in STEP_MEET_PIP..STEP_SETUP,
		onBackClick = { stepIndex -= 1 },
		onPrimaryClick = {
			stepIndex = handleStretchPrimary(
				stepIndex = stepIndex,
				onAction = viewModel::onAction,
				onShowPaywall = onShowPaywall,
				onNavigateHome = onNavigateHome,
			)
		},
		onSecondaryClick = {
			stepIndex = handleStretchSecondary(stepIndex = stepIndex, onNavigateHome = onNavigateHome)
		},
		modifier = modifier,
	) { activeStep ->
		StretchActiveStep(
			stepIndex = activeStep,
			state = state,
			onAction = viewModel::onAction,
			onCompleteRitual = { stepIndex = STEP_PERM },
		)
	}
}

@Composable
private fun StretchActiveStep(
	stepIndex: Int,
	state: OnboardingSharedState,
	onAction: (OnboardingAction) -> Unit,
	onCompleteRitual: () -> Unit,
) {
	when (stepIndex) {
		STEP_SETUP -> ScheduleSetupCard(state = state, onAction = onAction)
		STEP_RITUAL -> HoldToArmRitual(
			label = stringResource(R.string.onb_f3_ritual_label),
			holdDurationMs = RITUAL_HOLD_MS,
			onComplete = onCompleteRitual,
		)
		STEP_PERM -> SoftPermissionContent(
			state = state,
			onRefreshPermissions = { onAction(OnboardingAction.RefreshPermissions) },
			headline = stringResource(R.string.onb_f3_perm_headline),
			subcopy = stringResource(R.string.onb_f3_perm_subcopy),
		)
		STEP_PAYWALL -> DaySixTrialPaywallContent(
			scheduleSummary = state.scheduleSummary(),
			headline = stringResource(R.string.onb_f3_paywall_headline),
		)
		else -> StretchCustomStep(stepIndex = stepIndex, state = state, onAction = onAction)
	}
}

private fun handleStretchPrimary(
	stepIndex: Int,
	onAction: (OnboardingAction) -> Unit,
	onShowPaywall: (PaywallTriggerType) -> Unit,
	onNavigateHome: () -> Unit,
): Int {
	when (stepIndex) {
		STEP_CADENCE -> onAction(OnboardingAction.ApplyArchetypeDefaults)
		STEP_SETUP -> onAction(OnboardingAction.SaveAlarm(VARIANT_TAG))
		STEP_LOCKED -> onAction(OnboardingAction.MarkFinished(VARIANT_TAG))
		STEP_PAYWALL -> {
			onShowPaywall(PaywallTriggerType.OnboardingEnd)
			return STEP_DONE
		}
		STEP_DONE -> {
			onNavigateHome()
			return STEP_DONE
		}
	}
	return (stepIndex + 1).coerceAtMost(maximumValue = STEP_DONE)
}

private fun handleStretchSecondary(stepIndex: Int, onNavigateHome: () -> Unit): Int = when (stepIndex) {
	STEP_HOOK -> STEP_SETUP
	STEP_PERM -> STEP_LOCKED
	STEP_PAYWALL -> {
		onNavigateHome()
		STEP_DONE
	}
	else -> stepIndex
}

@Composable
private fun stretchSecondaryLabel(stepIndex: Int): String? = when (stepIndex) {
	STEP_HOOK -> stringResource(R.string.onb_f3_skip_setup)
	STEP_PERM -> stringResource(R.string.onb_skip_for_now)
	STEP_PAYWALL -> stringResource(R.string.onb_f3_keep_free)
	else -> null
}

private val STRETCH_PRIMARY_RES = mapOf(
	STEP_HOOK to R.string.onb_f3_cta_hook,
	STEP_MEET_PIP to R.string.onb_f3_cta_meet,
	STEP_HONEST to R.string.onb_next,
	STEP_DEFEAT to R.string.onb_continue,
	STEP_CADENCE to R.string.onb_f3_cta_archetype,
	STEP_MIRROR to R.string.onb_f3_cta_build,
	STEP_PERM to R.string.onb_continue,
	STEP_LOCKED to R.string.onb_continue,
	STEP_PAYWALL to R.string.onb_start_trial,
)

@Composable
private fun stretchPrimaryLabel(stepIndex: Int, isSavingAlarm: Boolean): String? {
	if (stepIndex == STEP_RITUAL) return null
	if (stepIndex == STEP_SETUP) {
		return stringResource(if (isSavingAlarm) R.string.onb_saving else R.string.onb_f3_cta_lock)
	}
	return stringResource(STRETCH_PRIMARY_RES[stepIndex] ?: R.string.onb_f3_cta_done)
}
