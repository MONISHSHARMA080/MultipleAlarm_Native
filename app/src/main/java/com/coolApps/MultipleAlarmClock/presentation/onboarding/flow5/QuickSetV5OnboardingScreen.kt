package com.coolApps.MultipleAlarmClock.presentation.onboarding.flow5

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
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
import com.coolApps.MultipleAlarmClock.presentation.onboarding.shared.OnboardingAction
import com.coolApps.MultipleAlarmClock.presentation.onboarding.shared.OnboardingSharedViewModel
import com.coolApps.MultipleAlarmClock.presentation.onboarding.shared.OnboardingShell
import com.coolApps.MultipleAlarmClock.presentation.picker.AlarmEditorMode
import dev.zacsweers.metrox.viewmodel.metroViewModel

private const val FLOW_ID = "a5_quick_set"

private enum class QuickSetStep {
	CREATE_ALARM,
	LOCK_SCREEN_PREVIEW,
}

@Composable
fun QuickSetV5OnboardingScreen(
	onShowPaywall: (PaywallTriggerType) -> Unit,
	modifier: Modifier = Modifier,
	viewModel: OnboardingSharedViewModel = metroViewModel(),
) {
	val state by viewModel.uiState.collectAsStateWithLifecycle()
	var step by rememberSaveable { mutableStateOf(QuickSetStep.CREATE_ALARM) }
	var editorBackOverride by remember { mutableStateOf<(() -> Unit)?>(null) }

	DisposableEffect(step) {
		viewModel.onAction(OnboardingAction.TrackStepViewed(flowId = FLOW_ID, stepName = step.name.lowercase(), stepIndex = step.ordinal))
		onDispose {}
	}

	DisposableEffect(key1 = step, key2 = state.savedAlarm) {
		if (step == QuickSetStep.LOCK_SCREEN_PREVIEW && state.savedAlarm == null) {
			step = QuickSetStep.CREATE_ALARM
		}
		onDispose {}
	}

	val finishAndShowPaywall: () -> Unit = {
		viewModel.onAction(OnboardingAction.FinishOnboarding(FLOW_ID))
		onShowPaywall(PaywallTriggerType.OnboardingEnd)
	}
	val isPreview = step == QuickSetStep.LOCK_SCREEN_PREVIEW

	OnboardingShell(
		stepKey = step,
		progress = (step.ordinal + 1f) / QuickSetStep.entries.size.toFloat(),
		primaryLabel = if (isPreview) stringResource(R.string.onboarding_result_finish) else null,
		onPrimaryClick = if (isPreview) finishAndShowPaywall else null,
		canGoBack = isPreview || editorBackOverride != null,
		onBack = {
			if (isPreview) step = QuickSetStep.CREATE_ALARM else editorBackOverride?.invoke()
		},
		showBottomBar = isPreview,
		modifier = modifier,
	) { currentStep ->
		QuickSetStepBody(
			step = currentStep,
			savedAlarm = state.savedAlarm,
			onShowPaywall = onShowPaywall,
			onBackOverrideChange = { editorBackOverride = it },
			onAlarmSave = { alarm ->
				viewModel.onAction(OnboardingAction.SetSavedAlarm(alarm, FLOW_ID))
				step = QuickSetStep.LOCK_SCREEN_PREVIEW
			},
			onSkip = finishAndShowPaywall,
		)
	}
}

@Composable
private fun QuickSetStepBody(
	step: QuickSetStep,
	savedAlarm: AlarmData?,
	onShowPaywall: (PaywallTriggerType) -> Unit,
	onBackOverrideChange: ((() -> Unit)?) -> Unit,
	onAlarmSave: (AlarmData) -> Unit,
	onSkip: () -> Unit,
) {
	when (step) {
		QuickSetStep.CREATE_ALARM -> CreateFirstAlarmScreen(
			onAlarmSetProceed = onAlarmSave,
			onShowPaywall = onShowPaywall,
			editorMode = savedAlarm?.let { AlarmEditorMode.Edit(it) } ?: AlarmEditorMode.Create(),
			onBackOverrideChange = onBackOverrideChange,
			cancelLabelRes = R.string.onb_common_skip,
			onCancel = onSkip,
		)
		QuickSetStep.LOCK_SCREEN_PREVIEW -> PixelLockScreenPreview(
			alarmData = savedAlarm,
			title = stringResource(R.string.onb_common_preview_title),
			subtitle = stringResource(R.string.onb_common_preview_subtitle),
			defaultAlarmMessage = stringResource(R.string.onb_common_preview_default_message),
		)
	}
}
