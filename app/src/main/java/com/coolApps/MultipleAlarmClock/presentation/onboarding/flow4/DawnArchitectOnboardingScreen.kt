package com.coolApps.MultipleAlarmClock.presentation.onboarding.flow4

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
import com.coolApps.MultipleAlarmClock.presentation.onboarding.common.AlarmTimelineResultScreen
import com.coolApps.MultipleAlarmClock.presentation.onboarding.common.CreateFirstAlarmScreen
import com.coolApps.MultipleAlarmClock.presentation.onboarding.common.InlineWakeTimePicker
import com.coolApps.MultipleAlarmClock.presentation.onboarding.common.buildPresetAlarmData
import com.coolApps.MultipleAlarmClock.presentation.onboarding.components.OnboardingChoiceCard
import com.coolApps.MultipleAlarmClock.presentation.onboarding.shared.AlarmStretcherControl
import com.coolApps.MultipleAlarmClock.presentation.onboarding.shared.MorningTrap
import com.coolApps.MultipleAlarmClock.presentation.onboarding.shared.OnboardingAction
import com.coolApps.MultipleAlarmClock.presentation.onboarding.shared.OnboardingSharedState
import com.coolApps.MultipleAlarmClock.presentation.onboarding.shared.OnboardingSharedViewModel
import com.coolApps.MultipleAlarmClock.presentation.onboarding.shared.OnboardingShell
import com.coolApps.MultipleAlarmClock.presentation.picker.AlarmEditorMode
import dev.zacsweers.metrox.viewmodel.metroViewModel

private const val FLOW_ID = "a4_dawn_architect"
private const val MINUTES_PER_HOUR = 60

internal enum class DawnArchitectStep {
	HOOK_STRETCHER,
	MORNING_TRAP,
	WAKE_TIME,
	CREATE_ALARM,
	ALARM_TIMELINE,
}

@Composable
fun DawnArchitectOnboardingScreen(
	onShowPaywall: (PaywallTriggerType) -> Unit,
	modifier: Modifier = Modifier,
	viewModel: OnboardingSharedViewModel = metroViewModel(),
) {
	val state by viewModel.uiState.collectAsStateWithLifecycle()
	var step by rememberSaveable { mutableStateOf(DawnArchitectStep.HOOK_STRETCHER) }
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
		progress = (step.ordinal + 1f) / DawnArchitectStep.entries.size.toFloat(),
		primaryLabel = dawnPrimaryLabel(step),
		onPrimaryClick = {
			handleDawnPrimary(
				step = step,
				onAdvance = { step = it },
				onFinish = {
					viewModel.onAction(OnboardingAction.FinishOnboarding(FLOW_ID))
					onShowPaywall(PaywallTriggerType.OnboardingEnd)
				},
			)
		},
		canGoBack = step != DawnArchitectStep.HOOK_STRETCHER && step != DawnArchitectStep.ALARM_TIMELINE,
		onBack = {
			val override = editorBackOverride
			if (step == DawnArchitectStep.CREATE_ALARM && override != null) {
				override()
			} else if (step.ordinal > 0) {
				step = DawnArchitectStep.entries[step.ordinal - 1]
			}
		},
		isPrimaryEnabled = step != DawnArchitectStep.MORNING_TRAP || state.selectedTrap != null,
		showBottomBar = step != DawnArchitectStep.CREATE_ALARM,
		modifier = modifier,
	) { currentStep ->
		DawnArchitectStepBody(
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
private fun DawnArchitectStepBody(
	step: DawnArchitectStep,
	state: OnboardingSharedState,
	onAction: (OnboardingAction) -> Unit,
	onShowPaywall: (PaywallTriggerType) -> Unit,
	onBackOverrideChange: ((() -> Unit)?) -> Unit,
	onStepChange: (DawnArchitectStep) -> Unit,
) {
	when (step) {
		DawnArchitectStep.HOOK_STRETCHER -> DawnHookStep(
			state = state,
			onWindowChange = { onAction(OnboardingAction.SetWindowMinutes(it)) },
			onIntervalChange = { onAction(OnboardingAction.SetIntervalMinutes(it)) },
		)
		DawnArchitectStep.MORNING_TRAP -> DawnTrapStep(
			selectedTrap = state.selectedTrap,
			onSelectTrap = { trap -> onAction(OnboardingAction.SelectTrap(trap)) },
		)
		DawnArchitectStep.WAKE_TIME -> DawnWakeTimeStep(
			hour = state.startHour,
			minute = state.startMinute,
			onTimeChange = { hour, minute -> onAction(OnboardingAction.SetStartTime(hour, minute)) },
		)
		DawnArchitectStep.CREATE_ALARM -> DawnAlarmEditorStep(
			state = state,
			onShowPaywall = onShowPaywall,
			onBackOverrideChange = onBackOverrideChange,
			onAlarmCreate = { alarm ->
				onAction(OnboardingAction.SetSavedAlarm(alarm, FLOW_ID))
				onStepChange(DawnArchitectStep.ALARM_TIMELINE)
			},
			onCancel = { onStepChange(DawnArchitectStep.WAKE_TIME) },
		)
		DawnArchitectStep.ALARM_TIMELINE -> AlarmTimelineResultScreen(alarmData = state.savedAlarm)
	}
}

@Composable
private fun DawnAlarmEditorStep(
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

@Composable
private fun DawnHookStep(
	state: OnboardingSharedState,
	onWindowChange: (Int) -> Unit,
	onIntervalChange: (Long) -> Unit,
) {
	Column(
		modifier = Modifier
			.fillMaxSize()
			.verticalScroll(rememberScrollState())
			.padding(horizontal = 24.dp, vertical = 16.dp),
		verticalArrangement = Arrangement.spacedBy(20.dp),
	) {
		Text(
			text = stringResource(R.string.onb_a4_hook_title),
			style = MaterialTheme.typography.headlineLarge,
			color = MaterialTheme.colorScheme.onSurface,
		)
		Text(
			text = stringResource(R.string.onb_a4_hook_subtitle),
			style = MaterialTheme.typography.bodyLarge,
			color = MaterialTheme.colorScheme.onSurfaceVariant,
		)
		AlarmStretcherControl(
			state = state,
			onWindowChange = onWindowChange,
			onIntervalChange = onIntervalChange,
		)
	}
}

@Composable
private fun DawnTrapStep(
	selectedTrap: MorningTrap?,
	onSelectTrap: (MorningTrap) -> Unit,
) {
	Column(
		modifier = Modifier
			.fillMaxSize()
			.verticalScroll(rememberScrollState())
			.padding(horizontal = 24.dp, vertical = 16.dp),
		verticalArrangement = Arrangement.spacedBy(14.dp),
	) {
		Text(
			text = stringResource(R.string.onb_a4_trap_title),
			style = MaterialTheme.typography.headlineLarge,
			color = MaterialTheme.colorScheme.onSurface,
		)
		Text(
			text = stringResource(R.string.onb_a4_trap_subtitle),
			style = MaterialTheme.typography.bodyLarge,
			color = MaterialTheme.colorScheme.onSurfaceVariant,
		)
		MorningTrap.entries.forEach { trap ->
			OnboardingChoiceCard(
				title = stringResource(trap.labelRes),
				subtitle = stringResource(trap.descriptionRes),
				isSelected = selectedTrap == trap,
				onClick = { onSelectTrap(trap) },
			)
		}
	}
}

@Composable
private fun DawnWakeTimeStep(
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
private fun dawnPrimaryLabel(step: DawnArchitectStep): String? = when (step) {
	DawnArchitectStep.HOOK_STRETCHER,
	DawnArchitectStep.MORNING_TRAP,
	DawnArchitectStep.WAKE_TIME,
	-> stringResource(R.string.onb_a4_continue)
	DawnArchitectStep.CREATE_ALARM -> null
	DawnArchitectStep.ALARM_TIMELINE -> stringResource(R.string.onboarding_result_finish)
}

private fun handleDawnPrimary(
	step: DawnArchitectStep,
	onAdvance: (DawnArchitectStep) -> Unit,
	onFinish: () -> Unit,
) {
	when (step) {
		DawnArchitectStep.HOOK_STRETCHER -> onAdvance(DawnArchitectStep.MORNING_TRAP)
		DawnArchitectStep.MORNING_TRAP -> onAdvance(DawnArchitectStep.WAKE_TIME)
		DawnArchitectStep.WAKE_TIME -> onAdvance(DawnArchitectStep.CREATE_ALARM)
		DawnArchitectStep.CREATE_ALARM -> Unit
		DawnArchitectStep.ALARM_TIMELINE -> onFinish()
	}
}
