package com.coolApps.MultipleAlarmClock.presentation.onboarding.flow4

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.coolApps.MultipleAlarmClock.data.paywall.PaywallTriggerType
import com.coolApps.MultipleAlarmClock.presentation.onboarding.shared.OnboardingAction
import com.coolApps.MultipleAlarmClock.presentation.onboarding.shared.OnboardingSharedState
import com.coolApps.MultipleAlarmClock.presentation.onboarding.shared.OnboardingSharedViewModel
import com.coolApps.MultipleAlarmClock.presentation.onboarding.shared.OnboardingShell
import dev.zacsweers.metrox.viewmodel.metroViewModel
import java.util.Locale

private const val FLOW_ID = "set_a_flow4_dawn_architect"

private val NON_BACKABLE_STEPS = setOf(
	DawnArchitectStep.HOOK,
	DawnArchitectStep.BLUEPRINT_LOADING,
	DawnArchitectStep.BLUEPRINT_ARMED,
)

private val QUIZ_STEPS = setOf(
	DawnArchitectStep.HOOK,
	DawnArchitectStep.SNOOZE_SPECTRUM,
	DawnArchitectStep.BRAIN_BOOT_SPECTRUM,
	DawnArchitectStep.PRIMARY_TRAP,
	DawnArchitectStep.EMPATHY_VALIDATION,
	DawnArchitectStep.MANUAL_ALARM_COUNT,
)

private val PLAN_STEPS = setOf(
	DawnArchitectStep.WAKE_UP_RUNWAY,
	DawnArchitectStep.NUDGE_FREQUENCY,
	DawnArchitectStep.DAYS_AND_MANTRA,
	DawnArchitectStep.BLUEPRINT_LOADING,
	DawnArchitectStep.ARCHETYPE_MIRROR,
	DawnArchitectStep.SEQUENCE_TEST_DRIVE,
)

@Composable
fun DawnArchitectOnboardingScreen(
	onShowPaywall: (PaywallTriggerType) -> Unit,
	onNavigateHome: () -> Unit,
	modifier: Modifier = Modifier,
	viewModel: OnboardingSharedViewModel = metroViewModel(),
) {
	val state by viewModel.uiState.collectAsStateWithLifecycle()
	DawnArchitectOnboardingContent(
		state = state,
		onAction = viewModel::onAction,
		onShowPaywall = onShowPaywall,
		onNavigateHome = onNavigateHome,
		modifier = modifier,
	)
}

@Composable
private fun DawnArchitectOnboardingContent(
	state: OnboardingSharedState,
	onAction: (OnboardingAction) -> Unit,
	onShowPaywall: (PaywallTriggerType) -> Unit,
	onNavigateHome: () -> Unit,
	modifier: Modifier = Modifier,
) {
	var currentStep by rememberSaveable { mutableStateOf(DawnArchitectStep.HOOK) }
	val latestOnAction by rememberUpdatedState(onAction)

	DisposableEffect(currentStep) {
		latestOnAction(
			OnboardingAction.TrackStepViewed(
				flowId = FLOW_ID,
				stepName = currentStep.name.lowercase(Locale.US),
				stepIndex = currentStep.ordinal,
			),
		)
		onDispose {}
	}

	val progress = (currentStep.ordinal + 1).toFloat() / DawnArchitectStep.entries.size.toFloat()
	val secondaryLabel = currentStep.secondaryLabelRes?.let { resId -> stringResource(resId) }

	OnboardingShell(
		stepKey = currentStep,
		progress = progress,
		primaryLabel = stringResource(currentStep.primaryLabelRes),
		onPrimaryClick = {
			handleDawnArchitectPrimary(
				step = currentStep,
				onAction = onAction,
				onStepChange = { next -> currentStep = next },
				onShowPaywall = onShowPaywall,
				onNavigateHome = onNavigateHome,
			)
		},
		canGoBack = currentStep !in NON_BACKABLE_STEPS,
		onBack = { currentStep = currentStep.previous() },
		isPrimaryEnabled = isPrimaryButtonEnabled(currentStep, state),
		isWarmBackground = currentStep.isWarmBackground,
		secondaryLabel = secondaryLabel,
		onSecondaryClick = secondaryLabel?.let {
			{
				handleDawnArchitectSecondary(
					step = currentStep,
					onAction = onAction,
					onStepChange = { next -> currentStep = next },
				)
			}
		},
		modifier = modifier,
	) { step ->
		DawnArchitectStepRouter(
			step = step,
			state = state,
			onAction = onAction,
			onAutoAdvance = { currentStep = step.next() },
		)
	}
}

private fun isPrimaryButtonEnabled(
	step: DawnArchitectStep,
	state: OnboardingSharedState,
): Boolean = when {
	step == DawnArchitectStep.BLUEPRINT_LOADING -> false
	step == DawnArchitectStep.HOLD_TO_ARM -> state.isAlarmSaved
	else -> true
}

private fun handleDawnArchitectPrimary(
	step: DawnArchitectStep,
	onAction: (OnboardingAction) -> Unit,
	onStepChange: (DawnArchitectStep) -> Unit,
	onShowPaywall: (PaywallTriggerType) -> Unit,
	onNavigateHome: () -> Unit,
) {
	when {
		step == DawnArchitectStep.SOFT_PERMISSIONS -> {
			onAction(OnboardingAction.FinishOnboarding)
			onStepChange(DawnArchitectStep.SOFT_PAYWALL)
		}
		step == DawnArchitectStep.SOFT_PAYWALL -> onShowPaywall(PaywallTriggerType.OnboardingEnd)
		step == DawnArchitectStep.BLUEPRINT_ARMED -> onNavigateHome()
		else -> onStepChange(step.next())
	}
}

private fun handleDawnArchitectSecondary(
	step: DawnArchitectStep,
	onAction: (OnboardingAction) -> Unit,
	onStepChange: (DawnArchitectStep) -> Unit,
) {
	when {
		step == DawnArchitectStep.SOFT_PERMISSIONS -> {
			onAction(OnboardingAction.FinishOnboarding)
			onStepChange(DawnArchitectStep.SOFT_PAYWALL)
		}
		step == DawnArchitectStep.SOFT_PAYWALL -> onStepChange(DawnArchitectStep.BLUEPRINT_ARMED)
		else -> Unit
	}
}

@Composable
private fun DawnArchitectStepRouter(
	step: DawnArchitectStep,
	state: OnboardingSharedState,
	onAction: (OnboardingAction) -> Unit,
	onAutoAdvance: () -> Unit,
) {
	when {
		step in QUIZ_STEPS -> DawnArchitectQuizStepContent(
			step = step,
			state = state,
			onAction = onAction,
		)
		step in PLAN_STEPS -> DawnArchitectPlanStepContent(
			step = step,
			state = state,
			onAction = onAction,
			onAutoAdvance = onAutoAdvance,
		)
		else -> DawnArchitectFinishStepContent(
			step = step,
			state = state,
			onAction = onAction,
		)
	}
}
