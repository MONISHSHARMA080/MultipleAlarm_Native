package com.coolApps.MultipleAlarmClock.presentation.onboarding.v1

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
import com.coolApps.MultipleAlarmClock.presentation.onboarding.common.buildPresetAlarmDataFromMinutes
import com.coolApps.MultipleAlarmClock.presentation.onboarding.components.OnboardingFlowState
import com.coolApps.MultipleAlarmClock.presentation.onboarding.components.OnboardingFlowViewModel
import com.coolApps.MultipleAlarmClock.presentation.onboarding.components.OnboardingScaffold
import com.coolApps.MultipleAlarmClock.presentation.onboarding.components.startHour
import com.coolApps.MultipleAlarmClock.presentation.onboarding.components.startMinute
import com.coolApps.MultipleAlarmClock.presentation.picker.AlarmEditorMode
import dev.zacsweers.metrox.viewmodel.metroViewModel

private const val VARIANT_B1 = "b1_clutter_to_clarity"
private const val MINUTES_PER_HOUR = 60

internal enum class V1Step {
	ALARM_COUNT,
	WAKE_TIME,
	CREATE_ALARM,
	ALARM_TIMELINE,
}

@Composable
fun OnboardingV1Screen(
	onShowPaywall: (PaywallTriggerType) -> Unit,
	modifier: Modifier = Modifier,
	viewModel: OnboardingFlowViewModel = metroViewModel(),
) {
	val state by viewModel.uiState.collectAsStateWithLifecycle()
	var step by rememberSaveable { mutableStateOf(V1Step.ALARM_COUNT) }
	var editorBackOverride by remember { mutableStateOf<(() -> Unit)?>(null) }

	DisposableEffect(step) {
		viewModel.trackStep(
			variant = VARIANT_B1,
			step = step.ordinal + 1,
			stepName = step.name.lowercase(),
		)
		onDispose {}
	}

	OnboardingScaffold(
		stepKey = step,
		progress = (step.ordinal + 1f) / V1Step.entries.size.toFloat(),
		onBack = buildV1BackAction(step = step, editorBackOverride = editorBackOverride, onStepChange = { step = it }),
		showBottomBar = step != V1Step.CREATE_ALARM,
		primaryCtaText = v1PrimaryLabel(step),
		onPrimaryCta = {
			handleV1Primary(
				step = step,
				onAdvance = { step = it },
				onFinish = {
					viewModel.completeOnboarding(VARIANT_B1)
					onShowPaywall(PaywallTriggerType.OnboardingEnd)
				},
			)
		},
		isPrimaryCtaEnabled = step != V1Step.ALARM_COUNT || state.alarmCountBucket != null,
		modifier = modifier,
	) { currentStep ->
		V1StepBody(
			step = currentStep,
			state = state,
			onUpdateState = viewModel::updateState,
			onShowPaywall = onShowPaywall,
			onBackOverrideChange = { editorBackOverride = it },
			onAlarmResult = { alarm ->
				if (alarm != null) {
					viewModel.recordSavedAlarm(alarm, VARIANT_B1)
					step = V1Step.ALARM_TIMELINE
				} else {
					step = V1Step.WAKE_TIME
				}
			},
		)
	}
}

@Composable
private fun V1StepBody(
	step: V1Step,
	state: OnboardingFlowState,
	onUpdateState: ((OnboardingFlowState) -> OnboardingFlowState) -> Unit,
	onShowPaywall: (PaywallTriggerType) -> Unit,
	onBackOverrideChange: ((() -> Unit)?) -> Unit,
	onAlarmResult: (AlarmData?) -> Unit,
) {
	when (step) {
		V1Step.ALARM_COUNT -> V1AlarmCountStep(
			selectedBucket = state.alarmCountBucket,
			onSelectBucket = { bucket, interval, window ->
				onUpdateState { current ->
					current.copy(
						alarmCountBucket = bucket,
						intervalMinutes = interval,
						windowMinutes = window,
					)
				}
			},
		)
		V1Step.WAKE_TIME -> V1WakeTimeStep(
			hour = state.startHour(),
			minute = state.startMinute(),
			onTimeChange = { hour, minute ->
				onUpdateState { current ->
					current.copy(startMinutesOfDay = hour * MINUTES_PER_HOUR + minute)
				}
			},
		)
		V1Step.CREATE_ALARM -> {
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
		V1Step.ALARM_TIMELINE -> AlarmTimelineResultScreen(alarmData = state.savedAlarm)
	}
}

@Composable
@ReadOnlyComposable
private fun v1PrimaryLabel(step: V1Step): String? = when (step) {
	V1Step.ALARM_COUNT,
	V1Step.WAKE_TIME,
	-> stringResource(R.string.onb_b1_cta_continue)
	V1Step.CREATE_ALARM -> null
	V1Step.ALARM_TIMELINE -> stringResource(R.string.onboarding_result_finish)
}

private fun handleV1Primary(
	step: V1Step,
	onAdvance: (V1Step) -> Unit,
	onFinish: () -> Unit,
) {
	when (step) {
		V1Step.ALARM_COUNT -> onAdvance(V1Step.WAKE_TIME)
		V1Step.WAKE_TIME -> onAdvance(V1Step.CREATE_ALARM)
		V1Step.CREATE_ALARM -> Unit
		V1Step.ALARM_TIMELINE -> onFinish()
	}
}

private fun buildV1BackAction(
	step: V1Step,
	editorBackOverride: (() -> Unit)?,
	onStepChange: (V1Step) -> Unit,
): (() -> Unit)? {
	if (step == V1Step.ALARM_COUNT || step == V1Step.ALARM_TIMELINE) return null
	return {
		if (step == V1Step.CREATE_ALARM && editorBackOverride != null) {
			editorBackOverride()
		} else if (step.ordinal > 0) {
			onStepChange(V1Step.entries[step.ordinal - 1])
		}
	}
}
