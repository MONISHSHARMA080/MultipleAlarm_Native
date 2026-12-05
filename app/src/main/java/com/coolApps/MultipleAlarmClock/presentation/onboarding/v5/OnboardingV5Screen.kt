package com.coolApps.MultipleAlarmClock.presentation.onboarding.v5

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

private const val VARIANT_B5 = "b5_chaos_to_calm"
private const val MINUTES_PER_HOUR = 60

internal enum class V5Step {
	CHAOS_TO_CALM,
	ALARM_HABIT,
	WAKE_TIME,
	CREATE_ALARM,
	LOCK_SCREEN_PREVIEW,
}

@Composable
fun OnboardingV5Screen(
	onShowPaywall: (PaywallTriggerType) -> Unit,
	modifier: Modifier = Modifier,
	viewModel: OnboardingFlowViewModel = metroViewModel(),
) {
	val state by viewModel.uiState.collectAsStateWithLifecycle()
	var step by rememberSaveable { mutableStateOf(V5Step.CHAOS_TO_CALM) }
	var editorBackOverride by remember { mutableStateOf<(() -> Unit)?>(null) }

	DisposableEffect(step) {
		viewModel.trackStep(
			variant = VARIANT_B5,
			step = step.ordinal + 1,
			stepName = step.name.lowercase(),
		)
		onDispose {}
	}

	OnboardingScaffold(
		stepKey = step,
		progress = (step.ordinal + 1f) / V5Step.entries.size.toFloat(),
		onBack = buildV5BackAction(step = step, editorBackOverride = editorBackOverride, onStepChange = { step = it }),
		showBottomBar = step != V5Step.CREATE_ALARM,
		primaryCtaText = v5PrimaryLabel(step),
		onPrimaryCta = {
			handleV5Primary(
				step = step,
				onAdvance = { step = it },
				onFinish = {
					viewModel.completeOnboarding(VARIANT_B5)
					onShowPaywall(PaywallTriggerType.OnboardingEnd)
				},
			)
		},
		isPrimaryCtaEnabled = step != V5Step.ALARM_HABIT || state.alarmHabitIndex != null,
		modifier = modifier,
	) { currentStep ->
		V5StepBody(
			step = currentStep,
			state = state,
			onUpdateState = viewModel::updateState,
			onShowPaywall = onShowPaywall,
			onBackOverrideChange = { editorBackOverride = it },
			onAlarmResult = { alarm ->
				if (alarm != null) {
					viewModel.recordSavedAlarm(alarm, VARIANT_B5)
					step = V5Step.LOCK_SCREEN_PREVIEW
				} else {
					step = V5Step.WAKE_TIME
				}
			},
		)
	}
}

@Composable
private fun V5StepBody(
	step: V5Step,
	state: OnboardingFlowState,
	onUpdateState: ((OnboardingFlowState) -> OnboardingFlowState) -> Unit,
	onShowPaywall: (PaywallTriggerType) -> Unit,
	onBackOverrideChange: ((() -> Unit)?) -> Unit,
	onAlarmResult: (AlarmData?) -> Unit,
) {
	when (step) {
		V5Step.CHAOS_TO_CALM -> V5ChaosToCalmStep()
		V5Step.ALARM_HABIT -> V5AlarmHabitStep(
			selectedHabit = state.alarmHabitIndex,
			onSelect = { index, interval, window ->
				onUpdateState { current ->
					current.copy(
						alarmHabitIndex = index,
						intervalMinutes = interval,
						windowMinutes = window,
					)
				}
			},
		)
		V5Step.WAKE_TIME -> V5WakeTimeStep(
			hour = state.startHour(),
			minute = state.startMinute(),
			onTimeChange = { hour, minute ->
				onUpdateState { current ->
					current.copy(startMinutesOfDay = hour * MINUTES_PER_HOUR + minute)
				}
			},
		)
		V5Step.CREATE_ALARM -> {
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
		V5Step.LOCK_SCREEN_PREVIEW -> PixelLockScreenPreview(
			alarmData = state.savedAlarm,
			title = stringResource(R.string.onb_common_preview_title),
			subtitle = stringResource(R.string.onb_common_preview_subtitle),
			defaultAlarmMessage = stringResource(R.string.onb_common_preview_default_message),
		)
	}
}

@Composable
@ReadOnlyComposable
private fun v5PrimaryLabel(step: V5Step): String? = when (step) {
	V5Step.CHAOS_TO_CALM -> stringResource(R.string.onb_b5_cta_start)
	V5Step.ALARM_HABIT,
	V5Step.WAKE_TIME,
	-> stringResource(R.string.onb_common_continue)
	V5Step.CREATE_ALARM -> null
	V5Step.LOCK_SCREEN_PREVIEW -> stringResource(R.string.onboarding_result_finish)
}

private fun handleV5Primary(
	step: V5Step,
	onAdvance: (V5Step) -> Unit,
	onFinish: () -> Unit,
) {
	when (step) {
		V5Step.CHAOS_TO_CALM -> onAdvance(V5Step.ALARM_HABIT)
		V5Step.ALARM_HABIT -> onAdvance(V5Step.WAKE_TIME)
		V5Step.WAKE_TIME -> onAdvance(V5Step.CREATE_ALARM)
		V5Step.CREATE_ALARM -> Unit
		V5Step.LOCK_SCREEN_PREVIEW -> onFinish()
	}
}

private fun buildV5BackAction(
	step: V5Step,
	editorBackOverride: (() -> Unit)?,
	onStepChange: (V5Step) -> Unit,
): (() -> Unit)? {
	if (step == V5Step.CHAOS_TO_CALM || step == V5Step.LOCK_SCREEN_PREVIEW) return null
	return {
		if (step == V5Step.CREATE_ALARM && editorBackOverride != null) {
			editorBackOverride()
		} else if (step.ordinal > 0) {
			onStepChange(V5Step.entries[step.ordinal - 1])
		}
	}
}
