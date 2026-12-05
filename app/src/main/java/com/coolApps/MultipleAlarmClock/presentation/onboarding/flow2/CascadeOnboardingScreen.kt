package com.coolApps.MultipleAlarmClock.presentation.onboarding.flow2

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
import com.coolApps.MultipleAlarmClock.presentation.onboarding.common.CreateFirstAlarmScreen
import com.coolApps.MultipleAlarmClock.presentation.onboarding.common.PixelLockScreenPreview
import com.coolApps.MultipleAlarmClock.presentation.onboarding.common.buildPresetAlarmData
import com.coolApps.MultipleAlarmClock.presentation.onboarding.shared.OnboardingAction
import com.coolApps.MultipleAlarmClock.presentation.onboarding.shared.OnboardingSharedState
import com.coolApps.MultipleAlarmClock.presentation.onboarding.shared.OnboardingSharedViewModel
import com.coolApps.MultipleAlarmClock.presentation.onboarding.shared.OnboardingShell
import com.coolApps.MultipleAlarmClock.presentation.picker.AlarmEditorMode
import dev.zacsweers.metrox.viewmodel.metroViewModel

private const val FLOW_ID = "a2_cascade"
private const val MINUTES_PER_HOUR = 60

internal enum class CascadeStep {
	WELCOME,
	SLEEP_DEPTH,
	MORNING_ENEMY,
	WAKE_TIME,
	CREATE_ALARM,
	ALARM_PREVIEW,
}

@Composable
fun CascadeOnboardingScreen(
	onShowPaywall: (PaywallTriggerType) -> Unit,
	modifier: Modifier = Modifier,
	viewModel: OnboardingSharedViewModel = metroViewModel(),
) {
	val state by viewModel.uiState.collectAsStateWithLifecycle()
	var step by rememberSaveable { mutableStateOf(CascadeStep.WELCOME) }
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

	OnboardingShell(
		stepKey = step,
		progress = (step.ordinal + 1f) / CascadeStep.entries.size.toFloat(),
		primaryLabel = cascadePrimaryLabel(step),
		onPrimaryClick = {
			handleCascadePrimary(
				step = step,
				onAdvance = { step = it },
				onFinish = {
					viewModel.onAction(OnboardingAction.FinishOnboarding(FLOW_ID))
					onShowPaywall(PaywallTriggerType.OnboardingEnd)
				},
			)
		},
		canGoBack = step != CascadeStep.WELCOME && step != CascadeStep.ALARM_PREVIEW,
		onBack = {
			val override = editorBackOverride
			if (step == CascadeStep.CREATE_ALARM && override != null) {
				override()
			} else if (step.ordinal > 0) {
				step = CascadeStep.entries[step.ordinal - 1]
			}
		},
		isPrimaryEnabled = isCascadePrimaryEnabled(step, state),
		showBottomBar = step != CascadeStep.CREATE_ALARM,
		modifier = modifier,
	) { currentStep ->
		CascadeStepBody(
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
private fun CascadeStepBody(
	step: CascadeStep,
	state: OnboardingSharedState,
	onAction: (OnboardingAction) -> Unit,
	onShowPaywall: (PaywallTriggerType) -> Unit,
	onBackOverrideChange: ((() -> Unit)?) -> Unit,
	onStepChange: (CascadeStep) -> Unit,
) {
	when (step) {
		CascadeStep.WELCOME -> CascadeWelcomeStep()
		CascadeStep.SLEEP_DEPTH -> CascadeSleepDepthStep(
			selectedBucket = state.alarmCountBucket,
			onSelectBucket = { bucket, interval, window ->
				onAction(OnboardingAction.SetAlarmCountBucket(bucket))
				onAction(OnboardingAction.SetIntervalMinutes(interval))
				onAction(OnboardingAction.SetWindowMinutes(window))
			},
		)
		CascadeStep.MORNING_ENEMY -> CascadeMorningEnemyStep(
			selectedTrap = state.selectedTrap,
			onSelectTrap = { trap -> onAction(OnboardingAction.SelectTrap(trap)) },
		)
		CascadeStep.WAKE_TIME -> CascadeWakeTimeStep(
			hour = state.startHour,
			minute = state.startMinute,
			onTimeChange = { hour, minute -> onAction(OnboardingAction.SetStartTime(hour, minute)) },
		)
		CascadeStep.CREATE_ALARM -> CascadeAlarmEditorStep(
			state = state,
			onShowPaywall = onShowPaywall,
			onBackOverrideChange = onBackOverrideChange,
			onAlarmCreate = { alarm ->
				onAction(OnboardingAction.SetSavedAlarm(alarm, FLOW_ID))
				onStepChange(CascadeStep.ALARM_PREVIEW)
			},
			onCancel = { onStepChange(CascadeStep.WAKE_TIME) },
		)
		CascadeStep.ALARM_PREVIEW -> PixelLockScreenPreview(
			alarmData = state.savedAlarm,
			title = stringResource(R.string.onb_common_preview_title),
			subtitle = stringResource(R.string.onb_common_preview_subtitle),
			defaultAlarmMessage = stringResource(R.string.onb_common_preview_default_message),
		)
	}
}

@Composable
private fun CascadeAlarmEditorStep(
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

@Composable
@ReadOnlyComposable
private fun cascadePrimaryLabel(step: CascadeStep): String? = when (step) {
	CascadeStep.WELCOME -> stringResource(R.string.onb_a2_welcome_cta)
	CascadeStep.SLEEP_DEPTH,
	CascadeStep.MORNING_ENEMY,
	CascadeStep.WAKE_TIME,
	-> stringResource(R.string.onb_a2_next_cta)
	CascadeStep.CREATE_ALARM -> null
	CascadeStep.ALARM_PREVIEW -> stringResource(R.string.onboarding_result_finish)
}

private fun isCascadePrimaryEnabled(
	step: CascadeStep,
	state: OnboardingSharedState,
): Boolean = when (step) {
	CascadeStep.SLEEP_DEPTH -> state.alarmCountBucket != null
	CascadeStep.MORNING_ENEMY -> state.selectedTrap != null
	CascadeStep.WELCOME,
	CascadeStep.WAKE_TIME,
	CascadeStep.CREATE_ALARM,
	CascadeStep.ALARM_PREVIEW,
	-> true
}

private fun handleCascadePrimary(
	step: CascadeStep,
	onAdvance: (CascadeStep) -> Unit,
	onFinish: () -> Unit,
) {
	when (step) {
		CascadeStep.WELCOME -> onAdvance(CascadeStep.SLEEP_DEPTH)
		CascadeStep.SLEEP_DEPTH -> onAdvance(CascadeStep.MORNING_ENEMY)
		CascadeStep.MORNING_ENEMY -> onAdvance(CascadeStep.WAKE_TIME)
		CascadeStep.WAKE_TIME -> onAdvance(CascadeStep.CREATE_ALARM)
		CascadeStep.CREATE_ALARM -> Unit
		CascadeStep.ALARM_PREVIEW -> onFinish()
	}
}
