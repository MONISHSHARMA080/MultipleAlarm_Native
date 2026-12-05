package com.coolApps.MultipleAlarmClock.presentation.onboarding.flow1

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

private const val FLOW_ID = "a1_wave_sandbox"
private const val MINUTES_PER_HOUR = 60

internal enum class WaveHookStep {
	WAVE_SANDBOX,
	WAKE_TIME,
	PERMISSIONS,
	CREATE_ALARM,
	ALARM_PREVIEW,
}

@Composable
fun WaveHookOnboardingScreen(
	onShowPaywall: (PaywallTriggerType) -> Unit,
	modifier: Modifier = Modifier,
	viewModel: OnboardingSharedViewModel = metroViewModel(),
) {
	val state by viewModel.uiState.collectAsStateWithLifecycle()
	var step by rememberSaveable { mutableStateOf(WaveHookStep.WAVE_SANDBOX) }
	var editorBackOverride by remember { mutableStateOf<(() -> Unit)?>(null) }

	DisposableEffect(step) {
		viewModel.onAction(
			OnboardingAction.TrackStepViewed(
				flowId = FLOW_ID,
				stepName = step.name.lowercase(),
				stepIndex = step.ordinal,
			),
		)
		onDispose {}
	}

	val progress = computeWaveProgress(step = step, state = state)
	OnboardingShell(
		stepKey = step,
		progress = progress,
		primaryLabel = primaryLabelFor(step),
		onPrimaryClick = {
			handlePrimaryClick(
				step = step,
				state = state,
				onAdvance = { step = it },
				onFinish = {
					viewModel.onAction(OnboardingAction.FinishOnboarding(FLOW_ID))
					onShowPaywall(PaywallTriggerType.OnboardingEnd)
				},
			)
		},
		canGoBack = step != WaveHookStep.WAVE_SANDBOX && step != WaveHookStep.ALARM_PREVIEW,
		onBack = {
			val override = editorBackOverride
			if (step == WaveHookStep.CREATE_ALARM && override != null) {
				override()
			} else {
				step = previousWaveStep(step, state)
			}
		},
		showBottomBar = step != WaveHookStep.CREATE_ALARM,
		secondaryLabel = if (step == WaveHookStep.PERMISSIONS) stringResource(R.string.onb_a1_perm_skip) else null,
		onSecondaryClick = if (step == WaveHookStep.PERMISSIONS) {
			{ step = WaveHookStep.CREATE_ALARM }
		} else {
			null
		},
		modifier = modifier,
	) { currentStep ->
		WaveHookStepBody(
			step = currentStep,
			state = state,
			onAction = viewModel::onAction,
			onShowPaywall = onShowPaywall,
			onBackOverrideChange = { editorBackOverride = it },
			onStepChange = { step = it },
		)
	}
}

@Composable
private fun WaveHookStepBody(
	step: WaveHookStep,
	state: OnboardingSharedState,
	onAction: (OnboardingAction) -> Unit,
	onShowPaywall: (PaywallTriggerType) -> Unit,
	onBackOverrideChange: ((() -> Unit)?) -> Unit,
	onStepChange: (WaveHookStep) -> Unit,
) {
	when (step) {
		WaveHookStep.WAVE_SANDBOX -> WaveSandboxStep(
			state = state,
			onWindowChange = { onAction(OnboardingAction.SetWindowMinutes(it)) },
			onIntervalChange = { onAction(OnboardingAction.SetIntervalMinutes(it)) },
		)
		WaveHookStep.WAKE_TIME -> WaveWakeTimeStep(
			hour = state.startHour,
			minute = state.startMinute,
			onTimeChange = { hour, minute -> onAction(OnboardingAction.SetStartTime(hour, minute)) },
		)
		WaveHookStep.PERMISSIONS -> WavePermissionsStep(
			state = state,
			onRefreshPermissions = { onAction(OnboardingAction.RefreshPermissions) },
		)
		WaveHookStep.CREATE_ALARM -> WaveAlarmEditorStep(
			state = state,
			onShowPaywall = onShowPaywall,
			onBackOverrideChange = onBackOverrideChange,
			onAlarmCreate = { alarm ->
				onAction(OnboardingAction.SetSavedAlarm(alarm, FLOW_ID))
				onStepChange(WaveHookStep.ALARM_PREVIEW)
			},
			onCancel = { onStepChange(previousWaveStep(WaveHookStep.CREATE_ALARM, state)) },
		)
		WaveHookStep.ALARM_PREVIEW -> AlarmTimelineResultScreen(alarmData = state.savedAlarm)
	}
}

@Composable
private fun WaveAlarmEditorStep(
	state: OnboardingSharedState,
	onShowPaywall: (PaywallTriggerType) -> Unit,
	onBackOverrideChange: ((() -> Unit)?) -> Unit,
	onAlarmCreate: (AlarmData) -> Unit,
	onCancel: () -> Unit,
) {
	val preset = remember(
		key1 = state.startHour * MINUTES_PER_HOUR + state.startMinute,
		key2 = state.windowMinutes,
		key3 = state.intervalMinutes,
	) {
		buildPresetAlarmData(
			startHour = state.startHour,
			startMinute = state.startMinute,
			windowMinutes = state.windowMinutes,
			intervalMinutes = state.intervalMinutes,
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

private fun computeWaveProgress(step: WaveHookStep, state: OnboardingSharedState): Float {
	val visibleSteps = if (state.allCriticalPermissionsGranted()) {
		WaveHookStep.entries.filter { it != WaveHookStep.PERMISSIONS }
	} else {
		WaveHookStep.entries
	}
	val index = visibleSteps.indexOf(step).coerceAtLeast(0)
	return (index + 1f) / visibleSteps.size.toFloat()
}

@Composable
@ReadOnlyComposable
private fun primaryLabelFor(step: WaveHookStep): String? = when (step) {
	WaveHookStep.WAVE_SANDBOX -> stringResource(R.string.onb_a1_hook_cta)
	WaveHookStep.WAKE_TIME -> stringResource(R.string.onb_common_continue)
	WaveHookStep.PERMISSIONS -> stringResource(R.string.onb_a1_perm_cta)
	WaveHookStep.CREATE_ALARM -> null
	WaveHookStep.ALARM_PREVIEW -> stringResource(R.string.onboarding_result_finish)
}

private fun handlePrimaryClick(
	step: WaveHookStep,
	state: OnboardingSharedState,
	onAdvance: (WaveHookStep) -> Unit,
	onFinish: () -> Unit,
) {
	when (step) {
		WaveHookStep.WAVE_SANDBOX -> onAdvance(WaveHookStep.WAKE_TIME)
		WaveHookStep.WAKE_TIME -> onAdvance(
			if (state.allCriticalPermissionsGranted()) WaveHookStep.CREATE_ALARM else WaveHookStep.PERMISSIONS,
		)
		WaveHookStep.PERMISSIONS -> onAdvance(WaveHookStep.CREATE_ALARM)
		WaveHookStep.CREATE_ALARM -> Unit
		WaveHookStep.ALARM_PREVIEW -> onFinish()
	}
}

private fun previousWaveStep(current: WaveHookStep, state: OnboardingSharedState): WaveHookStep = when (current) {
	WaveHookStep.WAVE_SANDBOX -> WaveHookStep.WAVE_SANDBOX
	WaveHookStep.WAKE_TIME -> WaveHookStep.WAVE_SANDBOX
	WaveHookStep.PERMISSIONS -> WaveHookStep.WAKE_TIME
	WaveHookStep.CREATE_ALARM -> if (state.allCriticalPermissionsGranted()) {
		WaveHookStep.WAKE_TIME
	} else {
		WaveHookStep.PERMISSIONS
	}
	WaveHookStep.ALARM_PREVIEW -> WaveHookStep.CREATE_ALARM
}
