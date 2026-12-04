package com.coolApps.MultipleAlarmClock.presentation.onboarding.flow3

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

private const val FLOW_ID = "set_a_flow_3"

internal enum class StretchStep(
	@StringRes val primaryLabelRes: Int,
	@StringRes val secondaryLabelRes: Int? = null,
) {
	STRETCH_HOOK(
		primaryLabelRes = R.string.onb_a3_hook_cta,
		secondaryLabelRes = R.string.onb_a3_hook_skip,
	),
	MEET_PIP(primaryLabelRes = R.string.onb_a3_pip_cta),
	HONEST_SLIDER(primaryLabelRes = R.string.onb_a3_next_cta),
	SEVEN_AM_DEFEATS(primaryLabelRes = R.string.onb_a3_next_cta),
	CADENCE_PICKER(primaryLabelRes = R.string.onb_a3_cadence_cta),
	ARCHETYPE(primaryLabelRes = R.string.onb_a3_archetype_cta),
	SCHEDULE(primaryLabelRes = R.string.onb_a3_schedule_cta),
	HOLD_TO_ARM(primaryLabelRes = R.string.onb_a3_hold_cta),
	PERMISSIONS(
		primaryLabelRes = R.string.onb_a3_perm_cta,
		secondaryLabelRes = R.string.onb_a3_perm_skip,
	),
	LOCKED_IN(primaryLabelRes = R.string.onb_a3_locked_cta),
	PAYWALL(
		primaryLabelRes = R.string.onb_a3_paywall_cta,
		secondaryLabelRes = R.string.onb_a3_paywall_free,
	),
	DONE(primaryLabelRes = R.string.onb_a3_done_cta),
}

@Composable
fun StretchMorningOnboardingScreen(
	onShowPaywall: (PaywallTriggerType) -> Unit,
	onNavigateHome: () -> Unit,
	modifier: Modifier = Modifier,
	viewModel: OnboardingSharedViewModel = metroViewModel(),
) {
	val state by viewModel.uiState.collectAsStateWithLifecycle()
	var step by rememberSaveable { mutableStateOf(StretchStep.STRETCH_HOOK) }
	var isRitualArmed by rememberSaveable { mutableStateOf(false) }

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

	val progress = (step.ordinal + 1).toFloat() / StretchStep.entries.size.toFloat()

	OnboardingShell(
		stepKey = step,
		progress = progress,
		primaryLabel = stringResource(step.primaryLabelRes),
		onPrimaryClick = {
			handleStretchPrimary(
				step = step,
				onAction = viewModel::onAction,
				onStepChange = { next -> step = next },
				onShowPaywall = onShowPaywall,
				onNavigateHome = onNavigateHome,
			)
		},
		modifier = modifier,
		canGoBack = step.ordinal > 0 && step != StretchStep.DONE,
		onBack = {
			val prevIndex = (step.ordinal - 1).coerceAtLeast(0)
			step = StretchStep.entries[prevIndex]
		},
		isPrimaryEnabled = step != StretchStep.HOLD_TO_ARM || isRitualArmed,
		isWarmBackground = isStretchWarmStep(step),
		secondaryLabel = step.secondaryLabelRes?.let { stringResource(it) },
		onSecondaryClick = step.secondaryLabelRes?.let {
			{
				handleStretchSecondary(
					step = step,
					onStepChange = { next -> step = next },
				)
			}
		},
	) { targetStep ->
		StretchStepBody(
			step = targetStep,
			state = state,
			isRitualArmed = isRitualArmed,
			onArmRitual = { isRitualArmed = true },
			onAction = viewModel::onAction,
		)
	}
}

private fun isStretchWarmStep(step: StretchStep): Boolean =
	step == StretchStep.MEET_PIP ||
		step == StretchStep.LOCKED_IN ||
		step == StretchStep.PAYWALL ||
		step == StretchStep.DONE

private fun handleStretchPrimary(
	step: StretchStep,
	onAction: (OnboardingAction) -> Unit,
	onStepChange: (StretchStep) -> Unit,
	onShowPaywall: (PaywallTriggerType) -> Unit,
	onNavigateHome: () -> Unit,
) {
	if (step == StretchStep.PAYWALL) {
		onShowPaywall(PaywallTriggerType.OnboardingEnd)
		return
	}
	if (step == StretchStep.DONE) {
		onNavigateHome()
		return
	}
	if (step == StretchStep.SCHEDULE) onAction(OnboardingAction.SaveAlarm)
	if (step == StretchStep.LOCKED_IN) onAction(OnboardingAction.FinishOnboarding)
	val nextIndex = (step.ordinal + 1).coerceAtMost(StretchStep.entries.lastIndex)
	onStepChange(StretchStep.entries[nextIndex])
}

private fun handleStretchSecondary(
	step: StretchStep,
	onStepChange: (StretchStep) -> Unit,
) {
	if (step == StretchStep.STRETCH_HOOK) {
		onStepChange(StretchStep.SCHEDULE)
	} else if (step == StretchStep.PERMISSIONS) {
		onStepChange(StretchStep.LOCKED_IN)
	} else if (step == StretchStep.PAYWALL) {
		onStepChange(StretchStep.DONE)
	}
}

@Composable
private fun StretchStepBody(
	step: StretchStep,
	state: OnboardingSharedState,
	isRitualArmed: Boolean,
	onArmRitual: () -> Unit,
	onAction: (OnboardingAction) -> Unit,
) {
	if (step.ordinal <= StretchStep.ARCHETYPE.ordinal) {
		StretchEarlyStepBody(
			step = step,
			state = state,
			onAction = onAction,
		)
	} else {
		StretchLateStepBody(
			step = step,
			state = state,
			isRitualArmed = isRitualArmed,
			onArmRitual = onArmRitual,
			onAction = onAction,
		)
	}
}
