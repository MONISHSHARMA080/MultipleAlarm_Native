package com.coolApps.MultipleAlarmClock.presentation.picker

import androidx.activity.compose.LocalActivity
import androidx.compose.animation.AnimatedVisibilityScope
import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.SharedTransitionScope
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.navigation3.rememberViewModelStoreNavEntryDecorator
import androidx.navigation3.runtime.NavBackStack
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.runtime.entryProvider
import androidx.navigation3.runtime.rememberNavBackStack
import androidx.navigation3.runtime.rememberSaveableStateHolderNavEntryDecorator
import androidx.navigation3.runtime.result.LocalResultEventBus
import androidx.navigation3.ui.NavDisplay
import com.coolApps.MultipleAlarmClock.R
import com.coolApps.MultipleAlarmClock.data.local.AlarmData
import com.coolApps.MultipleAlarmClock.data.paywall.PaywallTriggerType
import com.coolApps.MultipleAlarmClock.presentation.navigation.AlarmFlowRoute
import com.coolApps.MultipleAlarmClock.presentation.navigation.NavTransitions
import com.coolApps.MultipleAlarmClock.presentation.picker.listAlarmRingtone.ListAlarmSoundScreen
import com.coolApps.MultipleAlarmClock.presentation.picker.missions.AlarmMissionListScreen
import dev.zacsweers.metrox.viewmodel.assistedMetroViewModel

@OptIn(ExperimentalMaterial3ExpressiveApi::class, ExperimentalSharedTransitionApi::class)
@Composable
fun EditAlarmFlowScreen(
	alarmData: AlarmData,
	onCloseFlow: () -> Unit,
	onShowPaywall: (PaywallTriggerType) -> Unit,
	sharedTransitionScope: SharedTransitionScope,
	animatedVisibilityScope: AnimatedVisibilityScope,
	modifier: Modifier = Modifier,
) {
	AlarmFlowScreen(
		mode = AlarmEditorMode.Edit(alarmData),
		onCloseFlow = onCloseFlow,
		onShowPaywall = onShowPaywall,
		sharedTransitionScope = sharedTransitionScope,
		animatedVisibilityScope = animatedVisibilityScope,
		modifier = modifier,
	)
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class, ExperimentalSharedTransitionApi::class)
@Composable
fun NewAlarmFlowScreen(
	onCloseFlow: () -> Unit,
	onShowPaywall: (PaywallTriggerType) -> Unit,
	modifier: Modifier = Modifier,
) {
	AlarmFlowScreen(
		mode = AlarmEditorMode.Create(),
		onCloseFlow = onCloseFlow,
		onShowPaywall = onShowPaywall,
		modifier = modifier,
	)
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class, ExperimentalSharedTransitionApi::class)
@Composable
private fun AlarmFlowScreen(
	mode: AlarmEditorMode,
	onCloseFlow: () -> Unit,
	onShowPaywall: (PaywallTriggerType) -> Unit,
	modifier: Modifier = Modifier,
	sharedTransitionScope: SharedTransitionScope? = null,
	animatedVisibilityScope: AnimatedVisibilityScope? = null,
) {
	val viewModel = assistedMetroViewModel<AlarmPickerViewModel, AlarmPickerViewModel.Factory> { create(mode) }
	val activity = LocalActivity.current
	val shouldShowInterstitialAds by viewModel.shouldShowInterstitialAds.collectAsStateWithLifecycle()
	LaunchedEffect(shouldShowInterstitialAds) { if (shouldShowInterstitialAds) viewModel.preloadSetAlarmAd() }
	val flowBackStack = rememberNavBackStack(AlarmFlowRoute.AlarmPicker)
	val currentScreen = flowBackStack.lastOrNull() as? AlarmFlowRoute
	LaunchedEffect(currentScreen) { currentScreen?.let { viewModel.screen(it.screenName) } }
	val config = rememberAlarmPickerConfig(mode, sharedTransitionScope, animatedVisibilityScope)

	AlarmFlowNavDisplay(
		flowBackStack = flowBackStack,
		onCloseFlow = onCloseFlow,
		onTrackEvent = viewModel::captureEvent,
		alarmPickerContent = { toSound, toMission ->
			val resultBus = LocalResultEventBus.current
			val uiState by viewModel.uiState.collectAsStateWithLifecycle()
			val selectedSound by viewModel.selectedAlarmSound.collectAsStateWithLifecycle()
			val navigation = remember(mode, onCloseFlow, onShowPaywall, toSound, toMission, activity, resultBus, viewModel) {
				AlarmPickerNavigation(
					onAlarmSave = {
						onCloseFlow()
						viewModel.showSetAlarmAd(activity) {
							if (mode is AlarmEditorMode.Create) resultBus.sendResult(true)
						}
					},
					onAlarmDelete = onCloseFlow,
					onCancel = onCloseFlow,
					onNavigateToSoundList = toSound,
					onNavigateToMissionList = toMission,
					onShowPaywall = onShowPaywall,
				)
			}
			AlarmPickerScreen(
				uiState = uiState,
				selectedSoundTitle = selectedSound?.title,
				config = config,
				navigation = navigation,
				onEvent = viewModel::onEvent,
			)
		},
		soundListContent = { onBack ->
			val selected by viewModel.selectedAlarmSound.collectAsStateWithLifecycle()
			val previewing by viewModel.previewingSound.collectAsStateWithLifecycle()
			DisposableEffect(Unit) { onDispose { viewModel.stopPreview() } }
			ListAlarmSoundScreen(
				vm = viewModel, previewingUri = previewing?.soundUri, selectedUri = selected?.soundUri,
				onBack = onBack, onProceed = viewModel::onAlarmSoundSelected, onShowPaywall = onShowPaywall,
			)
		},
		modifier = modifier,
	)
}

@OptIn(ExperimentalSharedTransitionApi::class)
@Composable
private fun rememberAlarmPickerConfig(
	mode: AlarmEditorMode,
	sharedTransitionScope: SharedTransitionScope?,
	animatedVisibilityScope: AnimatedVisibilityScope?,
): AlarmPickerDisplayConfig {
	val cancelLabel = stringResource(R.string.alarm_picker_cancel)
	return remember(mode, cancelLabel, sharedTransitionScope, animatedVisibilityScope) {
		when (mode) {
			is AlarmEditorMode.Edit -> AlarmPickerDisplayConfig(
				isEditMode = true,
				alarmId = mode.alarm.id,
				isTopBarVisible = true,
				cancelLabel = cancelLabel,
				sharedTransitionScope = sharedTransitionScope,
				animatedVisibilityScope = animatedVisibilityScope,
			)
			is AlarmEditorMode.Create -> AlarmPickerDisplayConfig(
				isEditMode = false,
				alarmId = null,
				isTopBarVisible = true,
				cancelLabel = cancelLabel,
			)
		}
	}
}

@Composable
private fun AlarmFlowNavDisplay(
	flowBackStack: NavBackStack<NavKey>,
	onCloseFlow: () -> Unit,
	onTrackEvent: (String, Map<String, Any>) -> Unit,
	alarmPickerContent: @Composable (toSound: () -> Unit, toMission: () -> Unit) -> Unit,
	soundListContent: @Composable (onBack: () -> Unit) -> Unit,
	modifier: Modifier = Modifier,
) {
	NavDisplay(
		backStack = flowBackStack,
		modifier = modifier,
		onBack = {
			if (flowBackStack.lastOrNull() == AlarmFlowRoute.AlarmPicker) onCloseFlow() else flowBackStack.removeLastOrNull()
		},
		entryDecorators = listOf(
			rememberSaveableStateHolderNavEntryDecorator(),
			rememberViewModelStoreNavEntryDecorator(),
		),
		transitionSpec = { NavTransitions.forward() },
		popTransitionSpec = { NavTransitions.pop() },
		predictivePopTransitionSpec = { NavTransitions.pop() },
		entryProvider = entryProvider {
			entry<AlarmFlowRoute.AlarmPicker> {
				alarmPickerContent(
					{ pushFromPicker(flowBackStack, AlarmFlowRoute.AlarmSoundListScreen) },
					{ pushFromPicker(flowBackStack, AlarmFlowRoute.AlarmMissionListScreen) },
				)
			}
			entry<AlarmFlowRoute.AlarmSoundListScreen> {
				soundListContent { flowBackStack.removeLastOrNull() }
			}
			entry<AlarmFlowRoute.AlarmMissionListScreen> {
				AlarmMissionListScreen(
					onBack = { flowBackStack.removeLastOrNull() },
					onTrackEvent = onTrackEvent,
				)
			}
		},
	)
}

private fun pushFromPicker(flowBackStack: NavBackStack<NavKey>, route: AlarmFlowRoute) {
	if (flowBackStack.lastOrNull() == AlarmFlowRoute.AlarmPicker) {
		flowBackStack.add(route)
	}
}
