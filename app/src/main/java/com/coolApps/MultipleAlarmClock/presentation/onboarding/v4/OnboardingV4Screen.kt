package com.coolApps.MultipleAlarmClock.presentation.onboarding.v4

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

private const val VARIANT_B4 = "b4_outcome_first"
private const val MINUTES_PER_HOUR = 60

internal enum class V4Step {
	CONFESSION,
	RECLAIM_GOAL,
	WAKE_TIME,
	CREATE_ALARM,
	LOCK_SCREEN_PREVIEW,
}

@Composable
fun OnboardingV4Screen(
	onShowPaywall: (PaywallTriggerType) -> Unit,
	modifier: Modifier = Modifier,
	viewModel: OnboardingFlowViewModel = metroViewModel(),
) {
	val state by viewModel.uiState.collectAsStateWithLifecycle()
	var step by rememberSaveable { mutableStateOf(V4Step.CONFESSION) }
	var editorBackOverride by remember { mutableStateOf<(() -> Unit)?>(null) }

	DisposableEffect(step) {
		viewModel.trackStep(
			variant = VARIANT_B4,
			step = step.ordinal + 1,
			stepName = step.name.lowercase(),
		)
		onDispose {}
	}

	OnboardingScaffold(
		stepKey = step,
		progress = (step.ordinal + 1f) / V4Step.entries.size.toFloat(),
		onBack = if (step != V4Step.CONFESSION && step != V4Step.LOCK_SCREEN_PREVIEW) {
			{
				val override = editorBackOverride
				if (step == V4Step.CREATE_ALARM && override != null) {
					override()
				} else if (step.ordinal > 0) {
					step = V4Step.entries[step.ordinal - 1]
				}
			}
		} else {
			null
		},
		showBottomBar = step != V4Step.CREATE_ALARM,
		primaryCtaText = v4PrimaryLabel(step),
		onPrimaryCta = {
			handleV4Primary(
				step = step,
				onAdvance = { step = it },
				onFinish = {
					viewModel.completeOnboarding(VARIANT_B4)
					onShowPaywall(PaywallTriggerType.OnboardingEnd)
				},
			)
		},
		isPrimaryCtaEnabled = isV4PrimaryEnabled(step, state),
		modifier = modifier,
	) { currentStep ->
		V4StepBody(
			step = currentStep,
			state = state,
			onUpdateState = viewModel::updateState,
			onShowPaywall = onShowPaywall,
			onBackOverrideChange = { editorBackOverride = it },
			onAlarmResult = { alarm ->
				if (alarm != null) {
					viewModel.recordSavedAlarm(alarm, VARIANT_B4)
					step = V4Step.LOCK_SCREEN_PREVIEW
				} else {
					step = V4Step.WAKE_TIME
				}
			},
		)
	}
}

@Composable
private fun V4StepBody(
	step: V4Step,
	state: OnboardingFlowState,
	onUpdateState: ((OnboardingFlowState) -> OnboardingFlowState) -> Unit,
	onShowPaywall: (PaywallTriggerType) -> Unit,
	onBackOverrideChange: ((() -> Unit)?) -> Unit,
	onAlarmResult: (AlarmData?) -> Unit,
) {
	when (step) {
		V4Step.CONFESSION -> V4ConfessionStep(
			selectedIndex = state.saboteurIndex,
			onSelect = { index, interval, window ->
				onUpdateState { current ->
					current.copy(
						saboteurIndex = index,
						intervalMinutes = interval,
						windowMinutes = window,
					)
				}
			},
		)
		V4Step.RECLAIM_GOAL -> V4ReclaimGoalStep(
			selectedGoal = state.reclaimGoalIndex,
			onSelect = { goal -> onUpdateState { current -> current.copy(reclaimGoalIndex = goal) } },
		)
		V4Step.WAKE_TIME -> V4WakeTimeStep(
			hour = state.startHour(),
			minute = state.startMinute(),
			onTimeChange = { hour, minute ->
				onUpdateState { current ->
					current.copy(startMinutesOfDay = hour * MINUTES_PER_HOUR + minute)
				}
			},
		)
		V4Step.CREATE_ALARM -> {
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
		V4Step.LOCK_SCREEN_PREVIEW -> PixelLockScreenPreview(
			alarmData = state.savedAlarm,
			title = stringResource(R.string.onb_common_preview_title),
			subtitle = stringResource(R.string.onb_common_preview_subtitle),
			defaultAlarmMessage = stringResource(R.string.onb_common_preview_default_message),
		)
	}
}

@Composable
@ReadOnlyComposable
private fun v4PrimaryLabel(step: V4Step): String? = when (step) {
	V4Step.CONFESSION,
	V4Step.RECLAIM_GOAL,
	V4Step.WAKE_TIME,
	-> stringResource(R.string.onb_b4_cta_continue)
	V4Step.CREATE_ALARM -> null
	V4Step.LOCK_SCREEN_PREVIEW -> stringResource(R.string.onboarding_result_finish)
}

private fun isV4PrimaryEnabled(
	step: V4Step,
	state: OnboardingFlowState,
): Boolean = when (step) {
	V4Step.CONFESSION -> state.saboteurIndex != null
	V4Step.RECLAIM_GOAL -> state.reclaimGoalIndex != null
	V4Step.WAKE_TIME,
	V4Step.CREATE_ALARM,
	V4Step.LOCK_SCREEN_PREVIEW,
	-> true
}

private fun handleV4Primary(
	step: V4Step,
	onAdvance: (V4Step) -> Unit,
	onFinish: () -> Unit,
) {
	when (step) {
		V4Step.CONFESSION -> onAdvance(V4Step.RECLAIM_GOAL)
		V4Step.RECLAIM_GOAL -> onAdvance(V4Step.WAKE_TIME)
		V4Step.WAKE_TIME -> onAdvance(V4Step.CREATE_ALARM)
		V4Step.CREATE_ALARM -> Unit
		V4Step.LOCK_SCREEN_PREVIEW -> onFinish()
	}
}
