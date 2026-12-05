package com.coolApps.MultipleAlarmClock.presentation.onboarding.v2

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
import com.coolApps.MultipleAlarmClock.presentation.onboarding.common.buildPresetAlarmDataFromMinutes
import com.coolApps.MultipleAlarmClock.presentation.onboarding.components.OnboardingFlowState
import com.coolApps.MultipleAlarmClock.presentation.onboarding.components.OnboardingFlowViewModel
import com.coolApps.MultipleAlarmClock.presentation.onboarding.components.OnboardingScaffold
import com.coolApps.MultipleAlarmClock.presentation.onboarding.components.startHour
import com.coolApps.MultipleAlarmClock.presentation.onboarding.components.startMinute
import com.coolApps.MultipleAlarmClock.presentation.picker.AlarmEditorMode
import dev.zacsweers.metrox.viewmodel.metroViewModel

private const val VARIANT_B2 = "b2_diagnostic_proof"
private const val MINUTES_PER_HOUR = 60
private const val SABOTEUR_DISMISS = 3

internal enum class V2Step {
	HOOK,
	SABOTEUR,
	SLEEP_DEPTH,
	WAKE_TIME,
	CREATE_ALARM,
	LOCK_SCREEN_PREVIEW,
}

@Composable
fun OnboardingV2Screen(
	onShowPaywall: (PaywallTriggerType) -> Unit,
	modifier: Modifier = Modifier,
	viewModel: OnboardingFlowViewModel = metroViewModel(),
) {
	val state by viewModel.uiState.collectAsStateWithLifecycle()
	var step by rememberSaveable { mutableStateOf(V2Step.HOOK) }
	var editorBackOverride by remember { mutableStateOf<(() -> Unit)?>(null) }

	DisposableEffect(step) {
		viewModel.trackStep(
			variant = VARIANT_B2,
			step = step.ordinal + 1,
			stepName = step.name.lowercase(),
		)
		onDispose {}
	}

	OnboardingScaffold(
		stepKey = step,
		progress = (step.ordinal + 1f) / V2Step.entries.size.toFloat(),
		onBack = if (step != V2Step.HOOK && step != V2Step.LOCK_SCREEN_PREVIEW) {
			{
				val override = editorBackOverride
				if (step == V2Step.CREATE_ALARM && override != null) {
					override()
				} else if (step.ordinal > 0) {
					step = V2Step.entries[step.ordinal - 1]
				}
			}
		} else {
			null
		},
		showBottomBar = step != V2Step.CREATE_ALARM,
		primaryCtaText = v2PrimaryLabel(step),
		onPrimaryCta = {
			handleV2Primary(
				step = step,
				onAdvance = { step = it },
				onFinish = {
					viewModel.completeOnboarding(VARIANT_B2)
					onShowPaywall(PaywallTriggerType.OnboardingEnd)
				},
			)
		},
		isPrimaryCtaEnabled = isV2PrimaryEnabled(step, state),
		modifier = modifier,
	) { currentStep ->
		V2StepBody(
			step = currentStep,
			state = state,
			onUpdateState = viewModel::updateState,
			onShowPaywall = onShowPaywall,
			onBackOverrideChange = { editorBackOverride = it },
			onAlarmResult = { alarm ->
				if (alarm != null) {
					viewModel.recordSavedAlarm(alarm, VARIANT_B2)
					step = V2Step.LOCK_SCREEN_PREVIEW
				} else {
					step = V2Step.WAKE_TIME
				}
			},
		)
	}
}

@Composable
private fun V2StepBody(
	step: V2Step,
	state: OnboardingFlowState,
	onUpdateState: ((OnboardingFlowState) -> OnboardingFlowState) -> Unit,
	onShowPaywall: (PaywallTriggerType) -> Unit,
	onBackOverrideChange: ((() -> Unit)?) -> Unit,
	onAlarmResult: (AlarmData?) -> Unit,
) {
	when (step) {
		V2Step.HOOK -> V2HookStep()
		V2Step.SABOTEUR -> V2SaboteurStep(
			selectedIndex = state.saboteurIndex,
			onSelect = { index -> onUpdateState { current -> current.copy(saboteurIndex = index) } },
		)
		V2Step.SLEEP_DEPTH -> V2SleepDepthStep(
			selectedLevel = state.deepSleepLevel,
			onSelect = { level, interval, window ->
				onUpdateState { current ->
					current.copy(
						deepSleepLevel = level,
						intervalMinutes = interval,
						windowMinutes = window,
					)
				}
			},
		)
		V2Step.WAKE_TIME -> V2WakeTimeStep(
			hour = state.startHour(),
			minute = state.startMinute(),
			onTimeChange = { hour, minute ->
				onUpdateState { current ->
					current.copy(startMinutesOfDay = hour * MINUTES_PER_HOUR + minute)
				}
			},
		)
		V2Step.CREATE_ALARM -> {
			val preset = remember(
				key1 = state.startMinutesOfDay,
				key2 = state.windowMinutes,
				key3 = state.intervalMinutes,
			) {
				buildPresetAlarmDataFromMinutes(
					startMinutesOfDay = state.startMinutesOfDay,
					windowMinutes = state.windowMinutes,
					intervalMinutes = state.intervalMinutes,
				)
			}
			CreateFirstAlarmScreen(
				onAlarmSetProceed = { alarm -> onAlarmResult(alarm) },
				onShowPaywall = onShowPaywall,
				editorMode = AlarmEditorMode.Create(preset),
				onBackOverrideChange = onBackOverrideChange,
				onCancel = { onAlarmResult(null) },
			)
		}
		V2Step.LOCK_SCREEN_PREVIEW -> PixelLockScreenPreview(
			alarmData = state.savedAlarm,
			title = stringResource(R.string.onb_common_preview_title),
			subtitle = v2PreviewSubtitle(state.saboteurIndex),
			defaultAlarmMessage = stringResource(R.string.onb_common_preview_default_message),
		)
	}
}

@Composable
@ReadOnlyComposable
private fun v2PrimaryLabel(step: V2Step): String? = when (step) {
	V2Step.HOOK -> stringResource(R.string.onb_b2_s1_cta)
	V2Step.SABOTEUR,
	V2Step.SLEEP_DEPTH,
	V2Step.WAKE_TIME,
	-> stringResource(R.string.onb_b2_cta_continue)
	V2Step.CREATE_ALARM -> null
	V2Step.LOCK_SCREEN_PREVIEW -> stringResource(R.string.onboarding_result_finish)
}

private fun isV2PrimaryEnabled(
	step: V2Step,
	state: OnboardingFlowState,
): Boolean = when (step) {
	V2Step.SABOTEUR -> state.saboteurIndex != null
	V2Step.SLEEP_DEPTH -> state.deepSleepLevel != null
	V2Step.HOOK,
	V2Step.WAKE_TIME,
	V2Step.CREATE_ALARM,
	V2Step.LOCK_SCREEN_PREVIEW,
	-> true
}

private fun handleV2Primary(
	step: V2Step,
	onAdvance: (V2Step) -> Unit,
	onFinish: () -> Unit,
) {
	when (step) {
		V2Step.HOOK -> onAdvance(V2Step.SABOTEUR)
		V2Step.SABOTEUR -> onAdvance(V2Step.SLEEP_DEPTH)
		V2Step.SLEEP_DEPTH -> onAdvance(V2Step.WAKE_TIME)
		V2Step.WAKE_TIME -> onAdvance(V2Step.CREATE_ALARM)
		V2Step.CREATE_ALARM -> Unit
		V2Step.LOCK_SCREEN_PREVIEW -> onFinish()
	}
}

@Composable
@ReadOnlyComposable
private fun v2PreviewSubtitle(saboteurIndex: Int?): String = when (saboteurIndex) {
	0 -> stringResource(R.string.onb_v2_preview_sub_snooze)
	1 -> stringResource(R.string.onb_v2_preview_sub_tone)
	2 -> stringResource(R.string.onb_v2_preview_sub_volume)
	SABOTEUR_DISMISS -> stringResource(R.string.onb_v2_preview_sub_dismiss)
	else -> stringResource(R.string.onb_common_preview_subtitle)
}
