package com.coolApps.MultipleAlarmClock.presentation.onboarding.flow5

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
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

private const val VARIANT_TAG = "flow5_quick_set_v5"
private const val STEP_SETUP = 0
private const val STEP_PERM = 1
private const val STEP_PAYWALL = 2
private const val TOTAL_STEPS = 3

@Composable
fun QuickSetV5OnboardingScreen(
	onNavigateHome: () -> Unit,
	onShowPaywall: (PaywallTriggerType) -> Unit,
	modifier: Modifier = Modifier,
	viewModel: OnboardingSharedViewModel = metroViewModel(),
) {
	val state by viewModel.uiState.collectAsStateWithLifecycle()
	var stepIndex by rememberSaveable { mutableIntStateOf(STEP_SETUP) }

	OnboardingStepEffect(stepKey = stepIndex) {
		viewModel.onAction(OnboardingAction.TrackStep(variantTag = VARIANT_TAG, stepName = "step_${stepIndex + 1}"))
	}

	OnboardingShell(
		stepIndex = stepIndex,
		totalSteps = TOTAL_STEPS,
		primaryCtaLabel = v5PrimaryLabel(stepIndex = stepIndex, isSavingAlarm = state.isSavingAlarm),
		secondaryCtaLabel = v5SecondaryLabel(stepIndex),
		canGoBack = stepIndex == STEP_PERM,
		onBackClick = { stepIndex = STEP_SETUP },
		onPrimaryClick = {
			stepIndex = handleV5Primary(
				stepIndex = stepIndex,
				onAction = viewModel::onAction,
				onShowPaywall = onShowPaywall,
			)
		},
		onSecondaryClick = {
			stepIndex = handleV5Secondary(
				stepIndex = stepIndex,
				onAction = viewModel::onAction,
				onNavigateHome = onNavigateHome,
			)
		},
		modifier = modifier,
	) { activeStep ->
		V5StepContent(stepIndex = activeStep, state = state, onAction = viewModel::onAction)
	}
}

@Composable
private fun V5StepContent(
	stepIndex: Int,
	state: OnboardingSharedState,
	onAction: (OnboardingAction) -> Unit,
) {
	when (stepIndex) {
		STEP_SETUP -> Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
			Text(
				text = stringResource(R.string.onb_f5_hook_title),
				style = MaterialTheme.typography.displaySmall,
				fontWeight = FontWeight.Bold,
			)
			ScheduleSetupCard(state = state, onAction = onAction)
		}
		STEP_PERM -> SoftPermissionContent(
			state = state,
			onRefreshPermissions = { onAction(OnboardingAction.RefreshPermissions) },
		)
		else -> DaySixTrialPaywallContent(scheduleSummary = state.scheduleSummary())
	}
}

@Composable
private fun v5PrimaryLabel(stepIndex: Int, isSavingAlarm: Boolean): String = when (stepIndex) {
	STEP_SETUP -> stringResource(if (isSavingAlarm) R.string.onb_saving else R.string.onb_f5_cta_set)
	STEP_PERM -> stringResource(R.string.onb_f5_cta_finish)
	else -> stringResource(R.string.onb_start_trial)
}

@Composable
private fun v5SecondaryLabel(stepIndex: Int): String = when (stepIndex) {
	STEP_SETUP -> stringResource(R.string.onb_skip_for_now)
	STEP_PERM -> stringResource(R.string.onb_f5_later)
	else -> stringResource(R.string.onb_continue_free)
}

private fun handleV5Primary(
	stepIndex: Int,
	onAction: (OnboardingAction) -> Unit,
	onShowPaywall: (PaywallTriggerType) -> Unit,
): Int {
	when (stepIndex) {
		STEP_SETUP -> onAction(OnboardingAction.SaveAlarm(VARIANT_TAG))
		STEP_PERM -> onAction(OnboardingAction.MarkFinished(VARIANT_TAG))
		STEP_PAYWALL -> {
			onAction(OnboardingAction.MarkFinished(VARIANT_TAG))
			onShowPaywall(PaywallTriggerType.OnboardingEnd)
			return STEP_PAYWALL
		}
	}
	return (stepIndex + 1).coerceAtMost(maximumValue = STEP_PAYWALL)
}

private fun handleV5Secondary(
	stepIndex: Int,
	onAction: (OnboardingAction) -> Unit,
	onNavigateHome: () -> Unit,
): Int = when (stepIndex) {
	STEP_SETUP -> STEP_PERM
	STEP_PERM -> {
		onAction(OnboardingAction.MarkFinished(VARIANT_TAG))
		STEP_PAYWALL
	}
	else -> {
		onAction(OnboardingAction.MarkFinished(VARIANT_TAG))
		onNavigateHome()
		STEP_PAYWALL
	}
}
