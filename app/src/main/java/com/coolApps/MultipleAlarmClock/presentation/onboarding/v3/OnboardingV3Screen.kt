package com.coolApps.MultipleAlarmClock.presentation.onboarding.v3

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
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
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.coolApps.MultipleAlarmClock.R
import com.coolApps.MultipleAlarmClock.data.local.AlarmData
import com.coolApps.MultipleAlarmClock.data.paywall.PaywallTriggerType
import com.coolApps.MultipleAlarmClock.presentation.onboarding.common.CreateFirstAlarmScreen
import com.coolApps.MultipleAlarmClock.presentation.onboarding.common.InlineWakeTimePicker
import com.coolApps.MultipleAlarmClock.presentation.onboarding.common.PixelLockScreenPreview
import com.coolApps.MultipleAlarmClock.presentation.onboarding.common.buildPresetAlarmDataFromMinutes
import com.coolApps.MultipleAlarmClock.presentation.onboarding.components.OnboardingFlowState
import com.coolApps.MultipleAlarmClock.presentation.onboarding.components.OnboardingFlowViewModel
import com.coolApps.MultipleAlarmClock.presentation.onboarding.components.OnboardingScaffold
import com.coolApps.MultipleAlarmClock.presentation.onboarding.components.TenAlarmCrushCard
import com.coolApps.MultipleAlarmClock.presentation.onboarding.components.startHour
import com.coolApps.MultipleAlarmClock.presentation.onboarding.components.startMinute
import com.coolApps.MultipleAlarmClock.presentation.picker.AlarmEditorMode
import dev.zacsweers.metrox.viewmodel.metroViewModel

private const val VARIANT_B3 = "b3_ten_alarm_reset"
private const val MINUTES_PER_HOUR = 60

private enum class V3Step {
	CLUTTER_RESET,
	WAKE_TIME,
	CREATE_ALARM,
	LOCK_SCREEN_PREVIEW,
}

@Composable
fun OnboardingV3Screen(
	onShowPaywall: (PaywallTriggerType) -> Unit,
	modifier: Modifier = Modifier,
	viewModel: OnboardingFlowViewModel = metroViewModel(),
) {
	val state by viewModel.uiState.collectAsStateWithLifecycle()
	var step by rememberSaveable { mutableStateOf(V3Step.CLUTTER_RESET) }
	var editorBackOverride by remember { mutableStateOf<(() -> Unit)?>(null) }

	DisposableEffect(step) {
		viewModel.trackStep(
			variant = VARIANT_B3,
			step = step.ordinal + 1,
			stepName = step.name.lowercase(),
		)
		onDispose {}
	}

	OnboardingScaffold(
		stepKey = step,
		progress = (step.ordinal + 1f) / V3Step.entries.size.toFloat(),
		onBack = if (step != V3Step.CLUTTER_RESET && step != V3Step.LOCK_SCREEN_PREVIEW) {
			{
				val override = editorBackOverride
				if (step == V3Step.CREATE_ALARM && override != null) {
					override()
				} else if (step.ordinal > 0) {
					step = V3Step.entries[step.ordinal - 1]
				}
			}
		} else {
			null
		},
		showBottomBar = step != V3Step.CREATE_ALARM,
		primaryCtaText = v3PrimaryLabel(step),
		onPrimaryCta = {
			handleV3Primary(
				step = step,
				onAdvance = { step = it },
				onFinish = {
					viewModel.completeOnboarding(VARIANT_B3)
					onShowPaywall(PaywallTriggerType.OnboardingEnd)
				},
			)
		},
		modifier = modifier,
	) { currentStep ->
		V3StepBody(
			step = currentStep,
			state = state,
			onUpdateState = viewModel::updateState,
			onShowPaywall = onShowPaywall,
			onBackOverrideChange = { editorBackOverride = it },
			onAlarmResult = { alarm ->
				if (alarm != null) {
					viewModel.recordSavedAlarm(alarm, VARIANT_B3)
					step = V3Step.LOCK_SCREEN_PREVIEW
				} else {
					step = V3Step.WAKE_TIME
				}
			},
		)
	}
}

@Composable
private fun V3StepBody(
	step: V3Step,
	state: OnboardingFlowState,
	onUpdateState: ((OnboardingFlowState) -> OnboardingFlowState) -> Unit,
	onShowPaywall: (PaywallTriggerType) -> Unit,
	onBackOverrideChange: ((() -> Unit)?) -> Unit,
	onAlarmResult: (AlarmData?) -> Unit,
) {
	when (step) {
		V3Step.CLUTTER_RESET -> V3ClutterResetStep()
		V3Step.WAKE_TIME -> V3WakeTimeStep(
			hour = state.startHour(),
			minute = state.startMinute(),
			onTimeChange = { hour, minute ->
				onUpdateState { current ->
					current.copy(startMinutesOfDay = hour * MINUTES_PER_HOUR + minute)
				}
			},
		)
		V3Step.CREATE_ALARM -> {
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
		V3Step.LOCK_SCREEN_PREVIEW -> PixelLockScreenPreview(
			alarmData = state.savedAlarm,
			title = stringResource(R.string.onb_common_preview_title),
			subtitle = stringResource(R.string.onb_common_preview_subtitle),
			defaultAlarmMessage = stringResource(R.string.onb_common_preview_default_message),
		)
	}
}

@Composable
private fun V3ClutterResetStep() {
	var isCrushed by rememberSaveable { mutableStateOf(false) }
	Column(
		modifier = Modifier
			.fillMaxSize()
			.verticalScroll(rememberScrollState())
			.padding(horizontal = 24.dp, vertical = 20.dp),
		verticalArrangement = Arrangement.spacedBy(20.dp),
	) {
		Text(
			text = stringResource(R.string.onb_b3_s1_clean_title),
			style = MaterialTheme.typography.headlineLarge,
			color = MaterialTheme.colorScheme.onSurface,
		)
		Text(
			text = stringResource(R.string.onb_b3_s1_clean_subtitle),
			style = MaterialTheme.typography.bodyLarge,
			color = MaterialTheme.colorScheme.onSurfaceVariant,
		)
		TenAlarmCrushCard(
			isCrushed = isCrushed,
			onCrush = { isCrushed = true },
			onReset = { isCrushed = false },
		)
	}
}

@Composable
private fun V3WakeTimeStep(
	hour: Int,
	minute: Int,
	onTimeChange: (hour: Int, minute: Int) -> Unit,
) {
	Column(
		modifier = Modifier
			.fillMaxSize()
			.verticalScroll(rememberScrollState())
			.padding(horizontal = 24.dp, vertical = 16.dp),
		verticalArrangement = Arrangement.spacedBy(20.dp),
	) {
		Text(
			text = stringResource(R.string.onb_common_wake_time_title),
			style = MaterialTheme.typography.headlineLarge,
			color = MaterialTheme.colorScheme.onSurface,
		)
		Text(
			text = stringResource(R.string.onb_common_wake_time_subtitle),
			style = MaterialTheme.typography.bodyLarge,
			color = MaterialTheme.colorScheme.onSurfaceVariant,
		)
		InlineWakeTimePicker(
			initialHour = hour,
			initialMinute = minute,
			onTimeChange = onTimeChange,
		)
	}
}

@Composable
@ReadOnlyComposable
private fun v3PrimaryLabel(step: V3Step): String? = when (step) {
	V3Step.CLUTTER_RESET -> stringResource(R.string.onb_b3_s1_clean_cta)
	V3Step.WAKE_TIME -> stringResource(R.string.onb_b3_cta_continue)
	V3Step.CREATE_ALARM -> null
	V3Step.LOCK_SCREEN_PREVIEW -> stringResource(R.string.onboarding_result_finish)
}

private fun handleV3Primary(
	step: V3Step,
	onAdvance: (V3Step) -> Unit,
	onFinish: () -> Unit,
) {
	when (step) {
		V3Step.CLUTTER_RESET -> onAdvance(V3Step.WAKE_TIME)
		V3Step.WAKE_TIME -> onAdvance(V3Step.CREATE_ALARM)
		V3Step.CREATE_ALARM -> Unit
		V3Step.LOCK_SCREEN_PREVIEW -> onFinish()
	}
}
