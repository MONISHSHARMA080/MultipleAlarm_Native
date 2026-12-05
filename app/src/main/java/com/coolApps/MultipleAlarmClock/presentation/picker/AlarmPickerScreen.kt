package com.coolApps.MultipleAlarmClock.presentation.picker

import android.view.HapticFeedbackConstants
import androidx.compose.animation.AnimatedVisibilityScope
import androidx.compose.animation.EnterExitState
import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.SharedTransitionScope
import androidx.compose.animation.core.animateDp
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme.colorScheme
import androidx.compose.material3.MaterialTheme.typography
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LifecycleResumeEffect
import com.coolApps.MultipleAlarmClock.R
import com.coolApps.MultipleAlarmClock.data.local.AlarmDataValidationResult
import com.coolApps.MultipleAlarmClock.presentation.AlarmCardActiveCorner
import com.coolApps.MultipleAlarmClock.presentation.AlarmCardInactiveCorner
import com.coolApps.MultipleAlarmClock.presentation.AlarmContainerBoundsTransform
import com.coolApps.MultipleAlarmClock.presentation.AlarmContainerZIndex
import com.coolApps.MultipleAlarmClock.presentation.AlarmCornerSpatialSpec
import com.coolApps.MultipleAlarmClock.presentation.AlarmEditorBodyChromeEnterTransition
import com.coolApps.MultipleAlarmClock.presentation.AlarmEditorChromeExitTransition
import com.coolApps.MultipleAlarmClock.presentation.AlarmEditorTopBarEnterTransition
import com.coolApps.MultipleAlarmClock.presentation.AlarmSharedEnterTransition
import com.coolApps.MultipleAlarmClock.presentation.AlarmSharedExitTransition
import com.coolApps.MultipleAlarmClock.presentation.util.Permissions.AlarmPermissionDialog

@OptIn(ExperimentalMaterial3Api::class, ExperimentalSharedTransitionApi::class)
@Composable
fun AlarmPickerScreen(
	uiState: AlarmPickerUiState,
	selectedSoundTitle: String?,
	config: AlarmPickerDisplayConfig,
	navigation: AlarmPickerNavigation,
	onEvent: (AlarmPickerEvent) -> Unit,
	modifier: Modifier = Modifier,
) {
	var isDeleted by remember { mutableStateOf(false) }
	var isCalendarVisible by remember { mutableStateOf(false) }

	AlarmPickerEffects(uiState, navigation, onEvent) { isDeleted = true }
	if (uiState.showPermissionDialog) {
		AlarmPermissionDialog(
			missingSteps = uiState.missingSteps,
			onAllCriticalGranted = { onEvent(AlarmPickerEvent.PermissionDialogDismissed) },
			onDismiss = { onEvent(AlarmPickerEvent.PermissionDialogDismissed) },
			onTrackEvent = { name, props -> onEvent(AlarmPickerEvent.EventTracked(name, props)) },
		)
	}
	if (isCalendarVisible) {
		DatePickerModal(
			onDateSelect = { date ->
				date?.let { selected -> onEvent(AlarmPickerEvent.DateSelected(selected)) }
				isCalendarVisible = false
			},
			onDismiss = { isCalendarVisible = false },
		)
	}

	val activeConfig = remember(isDeleted, config) {
		if (isDeleted) config.copy(sharedTransitionScope = null, animatedVisibilityScope = null) else config
	}
	val topBarModifier = Modifier.animateChrome(activeConfig.animatedVisibilityScope, isTopBar = true)
	val bodyChromeModifier = Modifier.animateChrome(activeConfig.animatedVisibilityScope, isTopBar = false)

	Scaffold(
		modifier = modifier.alarmScaffoldSharedBounds(
			alarmId = activeConfig.alarmId,
			isReadyToUse = uiState.alarmData.isReadyToUse,
			sharedTransitionScope = activeConfig.sharedTransitionScope,
			animatedVisibilityScope = activeConfig.animatedVisibilityScope,
		),
		containerColor = colorScheme.surface,
		contentWindowInsets = if (activeConfig.isTopBarVisible) WindowInsets.safeDrawing else WindowInsets(0),
		topBar = { if (activeConfig.isTopBarVisible) ExpressiveAlarmTopBar(navigation.onCancel, topBarModifier) },
		bottomBar = { AlarmPickerBottomBar(uiState, activeConfig, navigation.onCancel, onEvent, bodyChromeModifier) },
	) { screenPadding ->
		AlarmPickerBodySlot(
			uiState = uiState,
			selectedSoundTitle = selectedSoundTitle,
			config = activeConfig,
			navigation = navigation,
			onEvent = onEvent,
			onShowCalendar = { isCalendarVisible = true },
			modifier = Modifier.padding(screenPadding).consumeWindowInsets(screenPadding),
			bodyChromeModifier = bodyChromeModifier,
		)
	}
}

@OptIn(ExperimentalSharedTransitionApi::class)
@Composable
private fun AlarmPickerBodySlot(
	uiState: AlarmPickerUiState,
	selectedSoundTitle: String?,
	config: AlarmPickerDisplayConfig,
	navigation: AlarmPickerNavigation,
	onEvent: (AlarmPickerEvent) -> Unit,
	onShowCalendar: () -> Unit,
	modifier: Modifier = Modifier,
	bodyChromeModifier: Modifier = Modifier,
) {
	val horizontalPadding = rememberAdaptiveHorizontalPadding()
	val scope = config.sharedTransitionScope
	val lookaheadModifier = if (scope != null) with(scope) { Modifier.skipToLookaheadSize() } else Modifier
	AlarmEditorBody(
		uiState = uiState,
		selectedSoundTitle = selectedSoundTitle,
		config = config,
		navigation = navigation,
		onEvent = onEvent,
		onShowCalendar = onShowCalendar,
		modifier = modifier.fillMaxSize().then(lookaheadModifier).padding(horizontal = horizontalPadding),
		settingsModifier = bodyChromeModifier,
	)
}

@OptIn(ExperimentalSharedTransitionApi::class)
private fun Modifier.animateChrome(scope: AnimatedVisibilityScope?, isTopBar: Boolean): Modifier =
	if (scope != null) {
		with(scope) {
			animateEnterExit(
				enter = if (isTopBar) AlarmEditorTopBarEnterTransition else AlarmEditorBodyChromeEnterTransition,
				exit = AlarmEditorChromeExitTransition,
			)
		}
	} else {
		this
	}

@Composable
private fun AlarmPickerEffects(
	uiState: AlarmPickerUiState,
	navigation: AlarmPickerNavigation,
	onEvent: (AlarmPickerEvent) -> Unit,
	onMarkDelete: () -> Unit,
) {
	val currentNavigation by rememberUpdatedState(navigation)
	val currentOnEvent by rememberUpdatedState(onEvent)
	val currentOnMarkDelete by rememberUpdatedState(onMarkDelete)

	LaunchedEffect(uiState.completedAction) {
		when (val action = uiState.completedAction) {
			is AlarmCompletionAction.Saved -> {
				currentOnEvent(AlarmPickerEvent.OperationConsumed)
				currentNavigation.onAlarmSave(action.alarmData)
			}
			AlarmCompletionAction.Deleted -> {
				currentOnMarkDelete()
				currentOnEvent(AlarmPickerEvent.OperationConsumed)
				currentNavigation.onAlarmDelete()
			}
			null -> Unit
		}
	}
	LaunchedEffect(uiState.paywallTriggerType) {
		uiState.paywallTriggerType?.let { trigger ->
			currentNavigation.onShowPaywall(trigger)
			currentOnEvent(AlarmPickerEvent.PaywallTriggerConsumed)
		}
	}
	LifecycleResumeEffect(Unit) {
		currentOnEvent(AlarmPickerEvent.PermissionsChecked)
		onPauseOrDispose { }
	}
}

@Composable
private fun AlarmPickerBottomBar(
	uiState: AlarmPickerUiState,
	config: AlarmPickerDisplayConfig,
	onCancel: () -> Unit,
	onEvent: (AlarmPickerEvent) -> Unit,
	modifier: Modifier = Modifier,
) {
	val view = LocalView.current
	val isInactiveEdit = uiState.initialAlarm?.isReadyToUse == false
	val canSetAlarm = uiState.validationResult == AlarmDataValidationResult.Success || isInactiveEdit

	Box(
		modifier = Modifier
			.fillMaxWidth()
			.then(modifier)
			.background(colorScheme.surface)
			.then(if (config.isTopBarVisible) Modifier.navigationBarsPadding() else Modifier)
			.padding(16.dp)
			.padding(bottom = 20.dp),
		contentAlignment = Alignment.Center,
	) {
		Row(
			modifier = Modifier.widthIn(max = 600.dp).fillMaxWidth(),
			horizontalArrangement = Arrangement.SpaceBetween,
			verticalAlignment = Alignment.CenterVertically,
		) {
			CancelAndDeleteButton(
				isNewAlarm = !config.isEditMode,
				cancelLabel = config.cancelLabel,
				onClick = if (config.isEditMode) {
					{ onEvent(AlarmPickerEvent.DeleteClicked) }
				} else {
					onCancel
				},
			)
			PrimaryActionButton(
				uiState = uiState,
				onAction = {
					if (canSetAlarm) {
						onEvent(AlarmPickerEvent.SetAlarmClicked)
						view.performHapticFeedback(HapticFeedbackConstants.CONFIRM)
					}
				},
			)
		}
	}
}

@OptIn(ExperimentalSharedTransitionApi::class)
@Composable
private fun Modifier.alarmScaffoldSharedBounds(
	alarmId: Int?,
	isReadyToUse: Boolean,
	sharedTransitionScope: SharedTransitionScope?,
	animatedVisibilityScope: AnimatedVisibilityScope?,
): Modifier {
	if (sharedTransitionScope == null || animatedVisibilityScope == null || alarmId == null) {
		return this
	}
	val cardCorner = if (isReadyToUse) AlarmCardActiveCorner else AlarmCardInactiveCorner
	val transitionCorner by animatedVisibilityScope.transition.animateDp(
		transitionSpec = { AlarmCornerSpatialSpec },
		label = "editScreenTransitionCorner",
	) { state ->
		if (state == EnterExitState.Visible) 0.dp else cardCorner
	}
	return with(sharedTransitionScope) {
		this@alarmScaffoldSharedBounds.sharedBounds(
			sharedContentState = rememberSharedContentState(key = "alarm_card_$alarmId"),
			animatedVisibilityScope = animatedVisibilityScope,
			enter = AlarmSharedEnterTransition,
			exit = AlarmSharedExitTransition,
			boundsTransform = AlarmContainerBoundsTransform,
			resizeMode = SharedTransitionScope.ResizeMode.RemeasureToBounds,
			zIndexInOverlay = AlarmContainerZIndex,
			clipInOverlayDuringTransition = OverlayClip(RoundedCornerShape(transitionCorner.coerceAtLeast(0.dp))),
		)
	}
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ExpressiveAlarmTopBar(
	onBackClick: () -> Unit,
	modifier: Modifier = Modifier,
	title: String = "",
) {
	val view = LocalView.current

	CenterAlignedTopAppBar(
		modifier = modifier
			.fillMaxWidth()
			.padding(horizontal = 8.dp),
		colors = TopAppBarDefaults.topAppBarColors(
			containerColor = Color.Transparent,
			scrolledContainerColor = Color.Transparent,
		),
		title = {
			if (title.isNotEmpty()) {
				Text(
					text = title,
					style = typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold),
					color = colorScheme.onSurface,
				)
			}
		},
		navigationIcon = {
			IconButton(
				onClick = {
					view.performHapticFeedback(HapticFeedbackConstants.VIRTUAL_KEY)
					onBackClick()
				},
			) {
				Icon(
					imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
					contentDescription = stringResource(R.string.alarm_picker_back_desc),
				)
			}
		},
	)
}
