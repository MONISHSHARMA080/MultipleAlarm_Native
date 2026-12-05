package com.coolApps.MultipleAlarmClock.presentation.onboarding.flow3

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.coolApps.MultipleAlarmClock.R
import com.coolApps.MultipleAlarmClock.data.local.AlarmData
import com.coolApps.MultipleAlarmClock.data.paywall.PaywallTriggerType
import com.coolApps.MultipleAlarmClock.presentation.onboarding.common.AlarmTimelineResultScreen
import com.coolApps.MultipleAlarmClock.presentation.onboarding.common.CreateFirstAlarmScreen
import com.coolApps.MultipleAlarmClock.presentation.onboarding.common.buildPresetAlarmData
import com.coolApps.MultipleAlarmClock.presentation.onboarding.shared.OnboardingAction
import com.coolApps.MultipleAlarmClock.presentation.onboarding.shared.OnboardingSharedState
import com.coolApps.MultipleAlarmClock.presentation.onboarding.shared.OnboardingSharedViewModel
import com.coolApps.MultipleAlarmClock.presentation.onboarding.shared.OnboardingShell
import com.coolApps.MultipleAlarmClock.presentation.onboarding.shared.allCriticalPermissionsGranted
import com.coolApps.MultipleAlarmClock.presentation.picker.AlarmEditorMode
import dev.zacsweers.metrox.viewmodel.metroViewModel

private const val FLOW_ID = "a3_stretch_morning"
private const val MINUTES_PER_HOUR = 60

internal enum class StretchStep {
	STRETCH_HOOK,
	WAKE_TIME,
	MORNING_CHALLENGE,
	PERMISSIONS,
	CREATE_ALARM,
	ALARM_PREVIEW,
}

@Composable
fun StretchMorningOnboardingScreen(
	onShowPaywall: (PaywallTriggerType) -> Unit,
	modifier: Modifier = Modifier,
	viewModel: OnboardingSharedViewModel = metroViewModel(),
) {
	val state by viewModel.uiState.collectAsStateWithLifecycle()
	var step by rememberSaveable { mutableStateOf(StretchStep.STRETCH_HOOK) }
	var hasSkippedToSetup by rememberSaveable { mutableStateOf(false) }
	var editorBackOverride by remember { mutableStateOf<(() -> Unit)?>(null) }

	DisposableEffect(step) {
		viewModel.onAction(OnboardingAction.TrackStepViewed(flowId = FLOW_ID, stepName = step.name.lowercase(), stepIndex = step.ordinal))
		onDispose {}
	}

	val goBack: () -> Unit = {
		step = resolveStretchBack(step, state, hasSkippedToSetup, editorBackOverride)
		if (step == StretchStep.STRETCH_HOOK) hasSkippedToSetup = false
	}

	OnboardingShell(
		stepKey = step,
		progress = computeStretchProgress(step = step, state = state),
		primaryLabel = stretchPrimaryLabel(step),
		onPrimaryClick = {
			handleStretchPrimary(step, state, { step = it }) {
				viewModel.onAction(OnboardingAction.FinishOnboarding(FLOW_ID))
				onShowPaywall(PaywallTriggerType.OnboardingEnd)
			}
		},
		canGoBack = step != StretchStep.STRETCH_HOOK && step != StretchStep.ALARM_PREVIEW,
		onBack = goBack,
		isPrimaryEnabled = step != StretchStep.MORNING_CHALLENGE || state.selectedTrap != null,
		showBottomBar = step != StretchStep.CREATE_ALARM,
		secondaryLabel = stretchSecondaryLabel(step),
		onSecondaryClick = stretchSecondaryClick(step, state) { target, isSkip ->
			hasSkippedToSetup = hasSkippedToSetup || isSkip
			step = target
		},
		modifier = modifier,
	) { currentStep ->
		StretchStepBody(
			step = currentStep,
			state = state,
			onAction = viewModel::onAction,
			onShowPaywall = onShowPaywall,
			onBackOverrideChange = { editorBackOverride = it },
			onAlarmResult = { alarm ->
				handleStretchAlarmResult(alarm = alarm, onAction = viewModel::onAction, onProceed = { step = StretchStep.ALARM_PREVIEW }, onCancel = goBack)
			},
		)
	}
}

private fun resolveStretchBack(
	step: StretchStep,
	state: OnboardingSharedState,
	hasSkippedToSetup: Boolean,
	editorBackOverride: (() -> Unit)?,
): StretchStep {
	if (step == StretchStep.CREATE_ALARM && editorBackOverride != null) {
		editorBackOverride()
		return step
	}
	val prePermissionStep = if (hasSkippedToSetup) StretchStep.STRETCH_HOOK else StretchStep.MORNING_CHALLENGE
	return when (step) {
		StretchStep.STRETCH_HOOK, StretchStep.WAKE_TIME -> StretchStep.STRETCH_HOOK
		StretchStep.MORNING_CHALLENGE -> StretchStep.WAKE_TIME
		StretchStep.PERMISSIONS -> prePermissionStep
		StretchStep.CREATE_ALARM -> if (state.allCriticalPermissionsGranted()) prePermissionStep else StretchStep.PERMISSIONS
		StretchStep.ALARM_PREVIEW -> StretchStep.CREATE_ALARM
	}
}

private fun handleStretchAlarmResult(
	alarm: AlarmData?,
	onAction: (OnboardingAction) -> Unit,
	onProceed: () -> Unit,
	onCancel: () -> Unit,
) {
	if (alarm != null) {
		onAction(OnboardingAction.SetSavedAlarm(alarm, FLOW_ID))
		onProceed()
	} else {
		onCancel()
	}
}

@Composable
private fun StretchStepBody(
	step: StretchStep,
	state: OnboardingSharedState,
	onAction: (OnboardingAction) -> Unit,
	onShowPaywall: (PaywallTriggerType) -> Unit,
	onBackOverrideChange: ((() -> Unit)?) -> Unit,
	onAlarmResult: (AlarmData?) -> Unit,
) {
	when (step) {
		StretchStep.STRETCH_HOOK -> StretchHookStep(
			state = state,
			onWindowChange = { onAction(OnboardingAction.SetWindowMinutes(it)) },
			onIntervalChange = { onAction(OnboardingAction.SetIntervalMinutes(it)) },
		)
		StretchStep.WAKE_TIME -> StretchWakeTimeStep(
			hour = state.startHour,
			minute = state.startMinute,
			onTimeChange = { hour, minute -> onAction(OnboardingAction.SetStartTime(hour, minute)) },
		)
		StretchStep.MORNING_CHALLENGE -> StretchChallengeStep(
			selectedTrap = state.selectedTrap,
			onSelectTrap = { trap -> onAction(OnboardingAction.SelectTrap(trap)) },
		)
		StretchStep.PERMISSIONS -> StretchPermissionsStep(
			state = state,
			onRefreshPermissions = { onAction(OnboardingAction.RefreshPermissions) },
		)
		StretchStep.CREATE_ALARM -> StretchAlarmEditorStep(
			state = state,
			onShowPaywall = onShowPaywall,
			onBackOverrideChange = onBackOverrideChange,
			onAlarmCreate = { alarm -> onAlarmResult(alarm) },
			onCancel = { onAlarmResult(null) },
		)
		StretchStep.ALARM_PREVIEW -> AlarmTimelineResultScreen(alarmData = state.savedAlarm)
	}
}

@Composable
private fun StretchAlarmEditorStep(
	state: OnboardingSharedState,
	onShowPaywall: (PaywallTriggerType) -> Unit,
	onBackOverrideChange: ((() -> Unit)?) -> Unit,
	onAlarmCreate: (AlarmData) -> Unit,
	onCancel: () -> Unit,
) {
	val defaultMessage = state.selectedTrap?.let { stringResource(it.defaultMessageRes) }.orEmpty()
	val preset = remember(
		key1 = state.startHour * MINUTES_PER_HOUR + state.startMinute,
		key2 = state.windowMinutes to state.intervalMinutes,
		key3 = defaultMessage,
	) {
		buildPresetAlarmData(
			startHour = state.startHour,
			startMinute = state.startMinute,
			windowMinutes = state.windowMinutes,
			intervalMinutes = state.intervalMinutes,
			message = defaultMessage,
		)
	}
	CreateFirstAlarmScreen(
		onAlarmSetProceed = onAlarmCreate,
		onShowPaywall = onShowPaywall,
		editorMode = AlarmEditorMode.Create(preset),
		onBackOverrideChange = onBackOverrideChange,
		onCancel = onCancel,
	)
}

private fun computeStretchProgress(step: StretchStep, state: OnboardingSharedState): Float {
	val visibleSteps = if (state.allCriticalPermissionsGranted()) {
		StretchStep.entries.filter { it != StretchStep.PERMISSIONS }
	} else {
		StretchStep.entries
	}
	val index = visibleSteps.indexOf(step).coerceAtLeast(0)
	return (index + 1f) / visibleSteps.size.toFloat()
}

@Composable
@ReadOnlyComposable
private fun stretchPrimaryLabel(step: StretchStep): String? = when (step) {
	StretchStep.STRETCH_HOOK -> stringResource(R.string.onb_a3_hook_clean_cta)
	StretchStep.WAKE_TIME,
	StretchStep.MORNING_CHALLENGE,
	-> stringResource(R.string.onb_a3_next_cta)
	StretchStep.PERMISSIONS -> stringResource(R.string.onb_a3_perm_cta)
	StretchStep.CREATE_ALARM -> null
	StretchStep.ALARM_PREVIEW -> stringResource(R.string.onboarding_result_finish)
}

@Composable
@ReadOnlyComposable
private fun stretchSecondaryLabel(step: StretchStep): String? = when (step) {
	StretchStep.STRETCH_HOOK -> stringResource(R.string.onb_a3_hook_skip)
	StretchStep.PERMISSIONS -> stringResource(R.string.onb_a3_perm_skip)
	StretchStep.WAKE_TIME,
	StretchStep.MORNING_CHALLENGE,
	StretchStep.CREATE_ALARM,
	StretchStep.ALARM_PREVIEW,
	-> null
}

private fun stretchSecondaryClick(
	step: StretchStep,
	state: OnboardingSharedState,
	onNavigate: (target: StretchStep, isSkip: Boolean) -> Unit,
): (() -> Unit)? = when (step) {
	StretchStep.STRETCH_HOOK -> {
		{
			val target = if (state.allCriticalPermissionsGranted()) {
				StretchStep.CREATE_ALARM
			} else {
				StretchStep.PERMISSIONS
			}
			onNavigate(target, true)
		}
	}
	StretchStep.PERMISSIONS -> {
		{ onNavigate(StretchStep.CREATE_ALARM, false) }
	}
	StretchStep.WAKE_TIME,
	StretchStep.MORNING_CHALLENGE,
	StretchStep.CREATE_ALARM,
	StretchStep.ALARM_PREVIEW,
	-> null
}

private fun handleStretchPrimary(
	step: StretchStep,
	state: OnboardingSharedState,
	onAdvance: (StretchStep) -> Unit,
	onFinish: () -> Unit,
) {
	when (step) {
		StretchStep.STRETCH_HOOK -> onAdvance(StretchStep.WAKE_TIME)
		StretchStep.WAKE_TIME -> onAdvance(StretchStep.MORNING_CHALLENGE)
		StretchStep.MORNING_CHALLENGE -> onAdvance(
			if (state.allCriticalPermissionsGranted()) StretchStep.CREATE_ALARM else StretchStep.PERMISSIONS,
		)
		StretchStep.PERMISSIONS -> onAdvance(StretchStep.CREATE_ALARM)
		StretchStep.CREATE_ALARM -> Unit
		StretchStep.ALARM_PREVIEW -> onFinish()
	}
}
