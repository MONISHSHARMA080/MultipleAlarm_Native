package com.coolApps.MultipleAlarmClock.presentation.onboarding.common

import androidx.activity.compose.BackHandler
import androidx.annotation.StringRes
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedContentTransitionScope
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.coolApps.MultipleAlarmClock.R
import com.coolApps.MultipleAlarmClock.data.local.AlarmData
import com.coolApps.MultipleAlarmClock.data.paywall.PaywallTriggerType
import com.coolApps.MultipleAlarmClock.presentation.picker.AlarmEditorMode
import com.coolApps.MultipleAlarmClock.presentation.picker.AlarmPickerViewModel
import com.coolApps.MultipleAlarmClock.presentation.picker.NewAlarmScreen
import com.coolApps.MultipleAlarmClock.presentation.picker.listAlarmRingtone.ListAlarmSoundScreen
import com.coolApps.MultipleAlarmClock.presentation.picker.missions.AlarmMissionListScreen
import dev.zacsweers.metrox.viewmodel.assistedMetroViewModel

private const val SLIDE_IN_MS = 320
private const val FADE_IN_MS = 250
private const val SLIDE_OUT_MS = 220
private const val FADE_OUT_MS = 190

private enum class CreateFirstAlarmStep {
	Picker,
	SoundList,
	MissionList,
}

@Composable
fun CreateFirstAlarmScreen(
	onAlarmSetProceed: (AlarmData) -> Unit,
	modifier: Modifier = Modifier,
	onShowPaywall: (PaywallTriggerType) -> Unit = {},
	editorMode: AlarmEditorMode = AlarmEditorMode.Create(),
	onBackOverrideChange: ((() -> Unit)?) -> Unit = {},
	@StringRes cancelLabelRes: Int = R.string.alarm_picker_previous,
	onCancel: () -> Unit = {},
) {
	val viewModelKey = buildEditorViewModelKey(editorMode)
	val alarmPickerViewModel: AlarmPickerViewModel =
		assistedMetroViewModel<AlarmPickerViewModel, AlarmPickerViewModel.Factory>(key = viewModelKey) {
			create(editorMode)
		}
	var currentStep by rememberSaveable { mutableStateOf(CreateFirstAlarmStep.Picker) }
	val selected by alarmPickerViewModel.selectedAlarmSound.collectAsStateWithLifecycle()
	val previewing by alarmPickerViewModel.previewingSound.collectAsStateWithLifecycle()
	val latestBackOverride by rememberUpdatedState(onBackOverrideChange)

	DisposableEffect(currentStep) {
		val backHandler: (() -> Unit)? = if (currentStep != CreateFirstAlarmStep.Picker) {
			{ currentStep = CreateFirstAlarmStep.Picker }
		} else {
			null
		}
		latestBackOverride(backHandler)
		onDispose {
			latestBackOverride(null)
		}
	}

	BackHandler(enabled = currentStep != CreateFirstAlarmStep.Picker) {
		currentStep = CreateFirstAlarmStep.Picker
	}

	AnimatedContent(
		targetState = currentStep,
		modifier = modifier,
		transitionSpec = { alarmEditorStepTransition(targetState.ordinal > initialState.ordinal) },
		label = "createFirstAlarmStep",
	) { step ->
		when (step) {
			CreateFirstAlarmStep.Picker -> NewAlarmScreen(
				alarmSetProceed = onAlarmSetProceed,
				viewModel = alarmPickerViewModel,
				onNavigateToSoundList = { currentStep = CreateFirstAlarmStep.SoundList },
				onNavigateToMissionList = { currentStep = CreateFirstAlarmStep.MissionList },
				settingAlarmCancelled = onCancel,
				onShowPaywall = onShowPaywall,
				showTopBar = false,
				cancelLabel = stringResource(cancelLabelRes),
			)
			CreateFirstAlarmStep.SoundList -> {
				DisposableEffect(Unit) {
					onDispose { alarmPickerViewModel.stopPreview() }
				}
				ListAlarmSoundScreen(
					vm = alarmPickerViewModel,
					previewingUri = previewing?.soundUri,
					selectedUri = selected?.soundUri,
					onBack = { currentStep = CreateFirstAlarmStep.Picker },
					onProceed = { sound -> alarmPickerViewModel.onAlarmSoundSelected(sound) },
					showTopBar = false,
					onShowPaywall = onShowPaywall,
				)
			}
			CreateFirstAlarmStep.MissionList -> AlarmMissionListScreen(
				onBack = { currentStep = CreateFirstAlarmStep.Picker },
				onTrackEvent = { event, props -> alarmPickerViewModel.captureEvent(event, props) },
				showTopBar = false,
			)
		}
	}
}

private fun AnimatedContentTransitionScope<CreateFirstAlarmStep>.alarmEditorStepTransition(
	isForward: Boolean,
) = if (isForward) {
	(slideIntoContainer(
		towards = AnimatedContentTransitionScope.SlideDirection.Left,
		animationSpec = tween(durationMillis = SLIDE_IN_MS, easing = FastOutSlowInEasing),
	) + fadeIn(tween(durationMillis = FADE_IN_MS))) togetherWith (slideOutOfContainer(
		towards = AnimatedContentTransitionScope.SlideDirection.Left,
		animationSpec = tween(durationMillis = SLIDE_OUT_MS, easing = FastOutSlowInEasing),
	) + fadeOut(tween(durationMillis = FADE_OUT_MS)))
} else {
	(slideIntoContainer(
		towards = AnimatedContentTransitionScope.SlideDirection.Right,
		animationSpec = tween(durationMillis = SLIDE_IN_MS, easing = FastOutSlowInEasing),
	) + fadeIn(tween(durationMillis = FADE_IN_MS))) togetherWith (slideOutOfContainer(
		towards = AnimatedContentTransitionScope.SlideDirection.Right,
		animationSpec = tween(durationMillis = SLIDE_OUT_MS, easing = FastOutSlowInEasing),
	) + fadeOut(tween(durationMillis = FADE_OUT_MS)))
}

private fun buildEditorViewModelKey(editorMode: AlarmEditorMode): String = when (editorMode) {
	is AlarmEditorMode.Create -> {
		val preset = editorMode.preset
		if (preset == null) {
			"create_default"
		} else {
			"create_${preset.startTime}_${preset.endTime}_${preset.frequencyInMin}_${preset.message}"
		}
	}
	is AlarmEditorMode.Edit -> {
		val alarm = editorMode.alarm
		"edit_${alarm.id}_${alarm.startTime}_${alarm.endTime}_${alarm.frequencyInMin}"
	}
}
