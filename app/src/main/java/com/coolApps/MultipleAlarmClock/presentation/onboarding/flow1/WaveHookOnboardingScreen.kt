package com.coolApps.MultipleAlarmClock.presentation.onboarding.flow1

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

private const val FLOW_ID = "set_a_flow_1"

private enum class WaveHookStep(
	@StringRes val primaryLabelRes: Int,
	@StringRes val secondaryLabelRes: Int? = null,
) {
	HOOK(primaryLabelRes = R.string.onb_a1_hook_cta),
	QUIZ(primaryLabelRes = R.string.onb_a1_quiz_cta),
	PIP_MIRROR(primaryLabelRes = R.string.onb_a1_pip_cta),
	SCHEDULE(primaryLabelRes = R.string.onb_a1_schedule_cta),
	PERMISSIONS(
		primaryLabelRes = R.string.onb_a1_perm_cta,
		secondaryLabelRes = R.string.onb_a1_perm_skip,
	),
	PAYWALL(
		primaryLabelRes = R.string.onb_a1_paywall_cta,
		secondaryLabelRes = R.string.onb_a1_paywall_free,
	),
}

@Composable
fun WaveHookOnboardingScreen(
	onShowPaywall: (PaywallTriggerType) -> Unit,
	onNavigateHome: () -> Unit,
	modifier: Modifier = Modifier,
	viewModel: OnboardingSharedViewModel = metroViewModel(),
) {
	val state by viewModel.uiState.collectAsStateWithLifecycle()
	var step by rememberSaveable { mutableStateOf(WaveHookStep.HOOK) }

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

	val totalSteps = WaveHookStep.entries.size.toFloat()
	val progress = (step.ordinal + 1).toFloat() / totalSteps

	OnboardingShell(
		stepKey = step,
		progress = progress,
		primaryLabel = stringResource(step.primaryLabelRes),
		onPrimaryClick = {
			handleWaveHookPrimary(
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
			step = WaveHookStep.entries[prevIndex]
		},
		isWarmBackground = step == WaveHookStep.PIP_MIRROR || step == WaveHookStep.PAYWALL,
		secondaryLabel = step.secondaryLabelRes?.let { stringResource(it) },
		onSecondaryClick = step.secondaryLabelRes?.let {
			{
				handleWaveHookSecondary(
					step = step,
					onAction = viewModel::onAction,
					onStepChange = { next -> step = next },
					onNavigateHome = onNavigateHome,
				)
			}
		},
	) { targetStep ->
		WaveHookStepBody(
			step = targetStep,
			state = state,
			onAction = viewModel::onAction,
		)
	}
}

private fun handleWaveHookPrimary(
	step: WaveHookStep,
	onAction: (OnboardingAction) -> Unit,
	onStepChange: (WaveHookStep) -> Unit,
	onShowPaywall: (PaywallTriggerType) -> Unit,
) {
	when (step) {
		WaveHookStep.HOOK -> onStepChange(WaveHookStep.QUIZ)
		WaveHookStep.QUIZ -> {
			onAction(OnboardingAction.ApplyArchetypeDefaults)
			onStepChange(WaveHookStep.PIP_MIRROR)
		}
		WaveHookStep.PIP_MIRROR -> onStepChange(WaveHookStep.SCHEDULE)
		WaveHookStep.SCHEDULE -> {
			onAction(OnboardingAction.SaveAlarm)
			onStepChange(WaveHookStep.PERMISSIONS)
		}
		WaveHookStep.PERMISSIONS -> {
			onAction(OnboardingAction.FinishOnboarding)
			onStepChange(WaveHookStep.PAYWALL)
		}
		WaveHookStep.PAYWALL -> onShowPaywall(PaywallTriggerType.OnboardingEnd)
	}
}

private fun handleWaveHookSecondary(
	step: WaveHookStep,
	onAction: (OnboardingAction) -> Unit,
	onStepChange: (WaveHookStep) -> Unit,
	onNavigateHome: () -> Unit,
) {
	when (step) {
		WaveHookStep.PERMISSIONS -> {
			onAction(OnboardingAction.FinishOnboarding)
			onStepChange(WaveHookStep.PAYWALL)
		}
		WaveHookStep.PAYWALL -> onNavigateHome()
		WaveHookStep.HOOK,
		WaveHookStep.QUIZ,
		WaveHookStep.PIP_MIRROR,
		WaveHookStep.SCHEDULE,
		-> Unit
	}
}

@Composable
private fun WaveHookStepBody(
	step: WaveHookStep,
	state: OnboardingSharedState,
	onAction: (OnboardingAction) -> Unit,
) {
	when (step) {
		WaveHookStep.HOOK -> WaveHookHeroStep(state = state, onAction = onAction)
		WaveHookStep.QUIZ -> WaveHookQuizStep(state = state, onAction = onAction)
		WaveHookStep.PIP_MIRROR -> WaveHookPipMirrorStep(state = state)
		WaveHookStep.SCHEDULE -> WaveHookScheduleStep(state = state, onAction = onAction)
		WaveHookStep.PERMISSIONS -> WaveHookPermissionsStep(state = state, onAction = onAction)
		WaveHookStep.PAYWALL -> WaveHookPaywallStep(state = state)
	}
}
