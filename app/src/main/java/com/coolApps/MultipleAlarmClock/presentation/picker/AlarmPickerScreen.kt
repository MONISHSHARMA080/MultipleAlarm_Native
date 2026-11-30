package com.coolApps.MultipleAlarmClock.presentation.picker

import android.view.HapticFeedbackConstants
import android.view.View
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibilityScope
import androidx.compose.animation.EnterExitState
import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.SharedTransitionScope
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDp
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MaterialTheme.colorScheme
import androidx.compose.material3.MaterialTheme.typography
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.coolApps.MultipleAlarmClock.R
import com.coolApps.MultipleAlarmClock.data.local.AlarmData
import com.coolApps.MultipleAlarmClock.data.local.AlarmDataValidationResult
import com.coolApps.MultipleAlarmClock.data.paywall.PaywallTriggerType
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
import com.coolApps.MultipleAlarmClock.presentation.AlarmTimeBoundsTransform
import com.coolApps.MultipleAlarmClock.presentation.logD
import com.coolApps.MultipleAlarmClock.presentation.util.Permissions.AlarmPermissionDialog
import java.time.DayOfWeek
import java.util.Calendar

@OptIn(
	ExperimentalMaterial3Api::class,
	ExperimentalMaterial3ExpressiveApi::class,
	ExperimentalSharedTransitionApi::class
)
@Composable
fun EditAlarmScreen(
		alarmSetProceed: () -> Unit,
		onAlarmDeleted: () -> Unit,
		settingAlarmCancelled: () -> Unit,
		onNavigateToSoundList: () -> Unit,
		onNavigateToMissionList: () -> Unit,
		onShowPaywall: (PaywallTriggerType) -> Unit,
		alarmData: AlarmData,
		viewModel: AlarmPickerViewModel,
		sharedTransitionScope: SharedTransitionScope? = null,
		animatedVisibilityScope: AnimatedVisibilityScope? = null
) {
	val uiState by viewModel.uiState.collectAsStateWithLifecycle()
	val isPremium by viewModel.isPremium.collectAsStateWithLifecycle()
	val selectedSound by viewModel.selectedAlarmSound.collectAsStateWithLifecycle()
	val view = LocalView.current
	val context = LocalContext.current
	var isDeleted by remember { mutableStateOf(false) }

	LaunchedEffect(uiState, isPremium) {
		logD("ui state:$uiState")
		logD("isPremium:$isPremium")
	}
	LaunchedEffect(uiState.completedAction) {
		when (uiState.completedAction) {
			is AlarmCompletionAction.Saved -> {
				viewModel.consumeAlarmOperationCompleted()
				alarmSetProceed()
			}
			AlarmCompletionAction.Deleted -> {
				isDeleted = true
				viewModel.consumeAlarmOperationCompleted()
				onAlarmDeleted()
			}
			null -> Unit
		}
	}
	LaunchedEffect(uiState.paywallTriggerType) {
		uiState.paywallTriggerType?.let { trigger ->
			onShowPaywall(trigger)
			viewModel.consumePaywallTrigger()
		}
	}

	LifecycleResumeEffect(Unit) {
		viewModel.checkPermissions(context)
		onPauseOrDispose { }
	}

	if (uiState.showPermissionDialog) {
		AlarmPermissionDialog(
			uiState.missingSteps,
			onAllCriticalGranted = { viewModel.dismissPermissionDialog() },
			onDismiss = { viewModel.dismissPermissionDialog() },
			onTrackEvent = { event, prop -> viewModel.captureEvent(event, prop) }
		)
	}

	var showCalendar by remember { mutableStateOf(false) }
	if (showCalendar) {
		DatePickerModal(
			onDateSelected = { date ->
				if (date != null) {
					val cal = Calendar.getInstance().apply { timeInMillis = date }
					viewModel.updateDate(cal)
				}
				showCalendar = false
			},
			onDismiss = { showCalendar = false }
		)
	}

	val horizontalPadding = rememberAdaptiveHorizontalPadding()
	val activeSharedScope = if (isDeleted) null else sharedTransitionScope
	val activeVisibilityScope = if (isDeleted) null else animatedVisibilityScope

	val scaffoldModifier: Modifier = if (activeSharedScope != null && activeVisibilityScope != null) {
		val cardCorner = if (uiState.alarmData.isReadyToUse) AlarmCardActiveCorner else AlarmCardInactiveCorner
		val transitionCorner by activeVisibilityScope.transition.animateDp(
			transitionSpec = { AlarmCornerSpatialSpec },
			label = "editScreenTransitionCorner"
		) { state ->
			if (state == EnterExitState.Visible) 0.dp else cardCorner
		}
		with(activeSharedScope) {
			Modifier.sharedBounds(
				sharedContentState = rememberSharedContentState(key = "alarm_card_${alarmData.id}"),
				animatedVisibilityScope = activeVisibilityScope,
				enter = AlarmSharedEnterTransition,
				exit = AlarmSharedExitTransition,
				boundsTransform = AlarmContainerBoundsTransform,
				resizeMode = SharedTransitionScope.ResizeMode.RemeasureToBounds,
				zIndexInOverlay = AlarmContainerZIndex,
				clipInOverlayDuringTransition = OverlayClip(RoundedCornerShape(transitionCorner.coerceAtLeast(0.dp)))
			)
		}
	} else {
		Modifier
	}

	val topBarModifier: Modifier = if (activeVisibilityScope != null) {
		with(activeVisibilityScope) {
			Modifier.animateEnterExit(
				enter = AlarmEditorTopBarEnterTransition,
				exit = AlarmEditorChromeExitTransition
			)
		}
	} else {
		Modifier
	}

	val bodyChromeModifier: Modifier = if (activeVisibilityScope != null) {
		with(activeVisibilityScope) {
			Modifier.animateEnterExit(
				enter = AlarmEditorBodyChromeEnterTransition,
				exit = AlarmEditorChromeExitTransition
			)
		}
	} else {
		Modifier
	}

	Scaffold(
		modifier = scaffoldModifier,
		containerColor = colorScheme.surface,
		contentWindowInsets = WindowInsets.safeDrawing,
		topBar = {
			ExpressiveAlarmTopBar(
				onBackClick = { settingAlarmCancelled() },
				modifier = topBarModifier
			)
		},
		bottomBar = {
			Box(
				modifier = Modifier
					.fillMaxWidth()
					.then(bodyChromeModifier)
					.background(colorScheme.surface)
					.navigationBarsPadding()
					.padding(16.dp)
					.padding(bottom = 20.dp),
				contentAlignment = Alignment.Center
			) {
				Row(
					modifier = Modifier.widthIn(max = 600.dp).fillMaxWidth(),
					horizontalArrangement = Arrangement.SpaceBetween,
					verticalAlignment = Alignment.CenterVertically
				) {
					CancelAndDeleteButton(
						isNewAlarm = false,
						onClick = { viewModel.onDeleteClicked() }
					)

					val isInactiveEdit = uiState.initialAlarm?.isReadyToUse == false
					val canSetAlarm = uiState.validationResult == AlarmDataValidationResult.Success || isInactiveEdit
					PrimaryActionButton(
						uiState = uiState,
						onAction = {
							if (canSetAlarm) {
								viewModel.onSetAlarmClicked()
								view.performHapticFeedback(HapticFeedbackConstants.CONFIRM)
							}
						}
					)
				}
			}
		}
	) { screenPadding ->
		val lookaheadModifier = if (activeSharedScope != null) {
			with(activeSharedScope) { Modifier.skipToLookaheadSize() }
		} else {
			Modifier
		}
		AlarmEditorBody(
			modifier = Modifier
				.fillMaxSize()
				.then(lookaheadModifier)
				.padding(screenPadding)
				.consumeWindowInsets(screenPadding)
				.padding(horizontal = horizontalPadding),
			uiState = uiState,
			selectedSoundTitle = selectedSound?.title,
			onStartTimeChange = viewModel::updateStartTime,
			onEndTimeChange = viewModel::updateEndTime,
			onFrequencyChange = viewModel::updateFrequency,
			onRingDurationChange = viewModel::updateRingDuration,
			onMessageChange = viewModel::updateMessage,
			onAlarmVolumeChange = viewModel::updateAlarmVolume,
			onRepeatDayClick = viewModel::onRepeatDayClicked,
			onShowCalendar = { showCalendar = true },
			onNavigateToSoundList = onNavigateToSoundList,
			onNavigateToMissionList = {
				viewModel.captureEvent("mission_row_clicked", mapOf("is_edit" to true))
				onNavigateToMissionList()
			},
			alarmId = alarmData.id,
			sharedTransitionScope = activeSharedScope,
			animatedVisibilityScope = activeVisibilityScope,
			settingsModifier = bodyChromeModifier,
			animateScroll = false
		)
	}
}

@OptIn(
	ExperimentalMaterial3Api::class,
	ExperimentalMaterial3ExpressiveApi::class,
	ExperimentalSharedTransitionApi::class
)
@Composable
fun NewAlarmScreen(
		alarmSetProceed: (AlarmData) -> Unit,
		settingAlarmCancelled: () -> Unit,
		onNavigateToSoundList: () -> Unit,
		onNavigateToMissionList: () -> Unit,
		onShowPaywall: (PaywallTriggerType) -> Unit,
		viewModel: AlarmPickerViewModel,
		showTopBar: Boolean = true,
		cancelLabel: String = stringResource(R.string.alarm_picker_cancel),
) {
	val uiState by viewModel.uiState.collectAsStateWithLifecycle()
	val isPremium by viewModel.isPremium.collectAsStateWithLifecycle()
	val selectedSound by viewModel.selectedAlarmSound.collectAsStateWithLifecycle()
	val view = LocalView.current
	val context = LocalContext.current

	LaunchedEffect(uiState, isPremium) {
		logD("ui state:$uiState")
		logD("isPremium:$isPremium")
	}
	LaunchedEffect(uiState.completedAction) {
		when (val action = uiState.completedAction) {
			is AlarmCompletionAction.Saved -> {
				viewModel.consumeAlarmOperationCompleted()
				alarmSetProceed(action.alarmData)
			}
			else -> Unit
		}
	}
	LaunchedEffect(uiState.paywallTriggerType) {
		uiState.paywallTriggerType?.let { trigger ->
			onShowPaywall(trigger)
			viewModel.consumePaywallTrigger()
		}
	}

	LifecycleResumeEffect(Unit) {
		viewModel.checkPermissions(context)
		onPauseOrDispose { }
	}

	if (uiState.showPermissionDialog) {
		AlarmPermissionDialog(
			uiState.missingSteps,
			onAllCriticalGranted = { viewModel.dismissPermissionDialog() },
			onDismiss = { viewModel.dismissPermissionDialog() },
			onTrackEvent = { event, prop -> viewModel.captureEvent(event, prop) }
		)
	}

	var showCalendar by remember { mutableStateOf(false) }
	if (showCalendar) {
		DatePickerModal(
			onDateSelected = { date ->
				if (date != null) {
					val cal = Calendar.getInstance().apply { timeInMillis = date }
					viewModel.updateDate(cal)
				}
				showCalendar = false
			},
			onDismiss = { showCalendar = false }
		)
	}

	val horizontalPadding = rememberAdaptiveHorizontalPadding()

	Scaffold(
		containerColor = colorScheme.surface,
		contentWindowInsets = if (showTopBar) WindowInsets.safeDrawing else WindowInsets(0),
		topBar = {
			if (showTopBar) {
				ExpressiveAlarmTopBar(
					onBackClick = { settingAlarmCancelled() }
				)
			}
		},
		bottomBar = {
			Box(
				modifier = Modifier
					.fillMaxWidth()
					.background(colorScheme.surface)
					.then(if (showTopBar) Modifier.navigationBarsPadding() else Modifier)
					.padding(16.dp)
					.padding(bottom = 20.dp),
				contentAlignment = Alignment.Center
			) {
				Row(
					modifier = Modifier.widthIn(max = 600.dp).fillMaxWidth(),
					horizontalArrangement = Arrangement.SpaceBetween,
					verticalAlignment = Alignment.CenterVertically
				) {
					CancelAndDeleteButton(
						isNewAlarm = true,
						cancelLabel = cancelLabel,
						onClick = settingAlarmCancelled
					)

					val isInactiveEdit = uiState.initialAlarm?.isReadyToUse == false
					val canSetAlarm = uiState.validationResult == AlarmDataValidationResult.Success || isInactiveEdit
					PrimaryActionButton(
						uiState = uiState,
						onAction = {
							if (canSetAlarm) {
								viewModel.onSetAlarmClicked()
								view.performHapticFeedback(HapticFeedbackConstants.CONFIRM)
							}
						}
					)
				}
			}
		}
	) { screenPadding ->
		AlarmEditorBody(
			modifier = Modifier
				.fillMaxSize()
				.padding(screenPadding)
				.consumeWindowInsets(screenPadding)
				.padding(horizontal = horizontalPadding),
			uiState = uiState,
			selectedSoundTitle = selectedSound?.title,
			onStartTimeChange = viewModel::updateStartTime,
			onEndTimeChange = viewModel::updateEndTime,
			onFrequencyChange = viewModel::updateFrequency,
			onRingDurationChange = viewModel::updateRingDuration,
			onMessageChange = viewModel::updateMessage,
			onAlarmVolumeChange = viewModel::updateAlarmVolume,
			onRepeatDayClick = viewModel::onRepeatDayClicked,
			onShowCalendar = { showCalendar = true },
			onNavigateToSoundList = onNavigateToSoundList,
			onNavigateToMissionList = {
				viewModel.captureEvent("mission_row_clicked", mapOf("is_edit" to false))
				onNavigateToMissionList()
			},
			alarmId = null,
			sharedTransitionScope = null,
			animatedVisibilityScope = null,
			animateScroll = true
		)
	}
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ExpressiveAlarmTopBar(
	onBackClick: () -> Unit,
	modifier: Modifier = Modifier,
	title: String = ""
) {
	val view = LocalView.current

	CenterAlignedTopAppBar(
		modifier = modifier
			.fillMaxWidth()
			.padding(horizontal = 8.dp),
		colors = TopAppBarDefaults.topAppBarColors(
			containerColor = Color.Transparent,
			scrolledContainerColor = Color.Transparent
		),
		title = {
			if (title.isNotEmpty()) {
				Text(
					text = title,
					style = typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold),
					color = colorScheme.onSurface
				)
			}
		},
		navigationIcon = {
			IconButton(
				onClick = {
					view.performHapticFeedback(HapticFeedbackConstants.VIRTUAL_KEY)
					onBackClick()
				}
			) {
				Icon(
					imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
					contentDescription = stringResource(R.string.alarm_picker_back_desc)
				)
			}
		}
	)
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalSharedTransitionApi::class)
@Composable
fun AlarmEditorBody(
		uiState: AlarmPickerUiState,
		selectedSoundTitle: String?,
		onStartTimeChange: (Calendar) -> Unit,
		onEndTimeChange: (Calendar) -> Unit,
		onFrequencyChange: (Long) -> Unit,
		onRingDurationChange: (Long) -> Unit,
		onMessageChange: (String) -> Unit,
		onAlarmVolumeChange: (Float?) -> Unit,
		onRepeatDayClick: (DayOfWeek) -> Unit,
		onShowCalendar: () -> Unit,
		onNavigateToSoundList: () -> Unit,
		onNavigateToMissionList: () -> Unit,
		modifier: Modifier = Modifier,
		alarmId: Int? = null,
		sharedTransitionScope: SharedTransitionScope? = null,
		animatedVisibilityScope: AnimatedVisibilityScope? = null,
		settingsModifier: Modifier = Modifier,
		animateScroll: Boolean = true,
) {
	val view = LocalView.current

	Box(
		modifier = modifier,
		contentAlignment = Alignment.TopCenter
	) {
		Column(
			modifier = Modifier
				.widthIn(max = 600.dp)
				.fillMaxSize(),
			horizontalAlignment = Alignment.CenterHorizontally
		) {
			Spacer(modifier = Modifier.weight(0.44f))
			TimeRow(
				uiState = uiState,
				onStartTimeChange = onStartTimeChange,
				onEndTimeChange = onEndTimeChange,
				onDisabledTimeSelected = { onDisabledTimeSelected(view) },
				sharedTransitionScope = sharedTransitionScope,
				animatedVisibilityScope = animatedVisibilityScope,
				alarmId = alarmId,
				boundsTransform = AlarmTimeBoundsTransform
			)
			Spacer(modifier = Modifier.weight(0.45f))
			SettingsCard(
				uiState = uiState,
				updateFrequency = onFrequencyChange,
				updateRingDuration = onRingDurationChange,
				messageValueChanged = onMessageChange,
				updateAlarmVolume = onAlarmVolumeChange,
				calenderButtonClicked = onShowCalendar,
				selectSoundButtonClicked = onNavigateToSoundList,
				selectMissionButtonClicked = onNavigateToMissionList,
				repeatDayToggled = onRepeatDayClick,
				selectedSoundName = selectedSoundTitle ?: stringResource(R.string.alarm_picker_sound_random),
				modifier = Modifier.weight(1f, fill = false).then(settingsModifier),
				animateScroll = animateScroll
			)
			Spacer(modifier = Modifier.weight(0.04f))
		}
	}
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun CancelAndDeleteButton(
	isNewAlarm: Boolean,
	modifier: Modifier = Modifier,
	cancelLabel: String = stringResource(R.string.alarm_picker_cancel),
	onClick: () -> Unit,
) {
	val interactionSource = remember { MutableInteractionSource() }
	val isPressed by interactionSource.collectIsPressedAsState()
	val cornerRadius by animateDpAsState(
		targetValue = if (isPressed) 16.dp else 28.dp,
		animationSpec = MaterialTheme.motionScheme.fastSpatialSpec(),
		label = "cancel_delete_corner",
	)
	val scale by animateFloatAsState(
		targetValue = if (isPressed) 0.96f else 1f,
		animationSpec = MaterialTheme.motionScheme.fastSpatialSpec(),
		label = "cancel_delete_scale",
	)

	if (!isNewAlarm) {
		TextButton(
			onClick = onClick,
			interactionSource = interactionSource,
			modifier = modifier
				.height(56.dp)
				.graphicsLayer {
					scaleX = scale
					scaleY = scale
				},
			contentPadding = PaddingValues(horizontal = 24.dp, vertical = 0.dp),
			shape = RoundedCornerShape(cornerRadius),
			colors = ButtonDefaults.textButtonColors(
				containerColor = colorScheme.errorContainer.copy(alpha = 0.45f),
				contentColor = colorScheme.error,
			),
		) {
			Text(
				text = stringResource(R.string.alarm_picker_delete_alarm),
				style = typography.bodyLarge.copy(fontWeight = FontWeight.Bold),
			)
		}
	} else {
		OutlinedButton(
			onClick = onClick,
			interactionSource = interactionSource,
			modifier = modifier
				.height(56.dp)
				.graphicsLayer {
					scaleX = scale
					scaleY = scale
				},
			contentPadding = PaddingValues(horizontal = 28.dp, vertical = 0.dp),
			shape = RoundedCornerShape(cornerRadius),
		) {
			Text(
				text = cancelLabel,
				style = typography.bodyLarge.copy(fontWeight = FontWeight.SemiBold),
			)
		}
	}
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun PrimaryActionButton(
	uiState: AlarmPickerUiState,
	onAction: () -> Unit,
	modifier: Modifier = Modifier,
) {
	val effectsSpec = MaterialTheme.motionScheme.defaultEffectsSpec<Float>()
	val spatialSpec = MaterialTheme.motionScheme.defaultSpatialSpec<IntSize>()

	val interactionSource = remember { MutableInteractionSource() }
	val isPressed by interactionSource.collectIsPressedAsState()
	val cornerRadius by animateDpAsState(
		targetValue = if (isPressed) 16.dp else 28.dp,
		animationSpec = MaterialTheme.motionScheme.fastSpatialSpec(),
		label = "primary_cta_corner",
	)
	val scale by animateFloatAsState(
		targetValue = if (isPressed) 0.96f else 1f,
		animationSpec = MaterialTheme.motionScheme.fastSpatialSpec(),
		label = "primary_cta_scale",
	)

	val isInactiveEdit = uiState.initialAlarm?.isReadyToUse == false
	val canSetAlarm = uiState.validationResult == AlarmDataValidationResult.Success || isInactiveEdit
	val containerColor by animateColorAsState(
		targetValue = when {
			canSetAlarm -> colorScheme.primary
			uiState.validationResult.isFailure() -> colorScheme.errorContainer
			else -> colorScheme.primary
		},
		animationSpec = MaterialTheme.motionScheme.defaultEffectsSpec(),
		label = "primary_cta_container_color",
	)
	val contentColor by animateColorAsState(
		targetValue = when {
			canSetAlarm -> colorScheme.onPrimary
			uiState.validationResult.isFailure() -> colorScheme.onErrorContainer
			else -> colorScheme.onPrimary
		},
		animationSpec = MaterialTheme.motionScheme.defaultEffectsSpec(),
		label = "primary_cta_content_color",
	)

	Button(
		onClick = onAction,
		interactionSource = interactionSource,
		colors = ButtonDefaults.buttonColors(
			containerColor = containerColor,
			contentColor = contentColor,
		),
		modifier = modifier
			.height(56.dp)
			.graphicsLayer {
				scaleX = scale
				scaleY = scale
			},
		contentPadding = PaddingValues(horizontal = 36.dp, vertical = 0.dp),
		shape = RoundedCornerShape(cornerRadius),
	) {
		AnimatedContent(
			targetState = canSetAlarm,
			transitionSpec = {
				fadeIn(effectsSpec) togetherWith fadeOut(effectsSpec) using SizeTransform { _, _ -> spatialSpec }
			},
			label = "button_text",
		) { isValid ->
			Text(
				text = stringResource(if (isValid) R.string.alarm_picker_btn_set else R.string.alarm_picker_btn_fix),
				style = typography.bodyLarge.copy(fontWeight = FontWeight.ExtraBold),
			)
		}
	}
}

fun onDisabledTimeSelected(view: View) {
	view.performHapticFeedback(HapticFeedbackConstants.REJECT)
}

@Composable fun rememberAdaptiveHorizontalPadding(percent: Float = 0.0066f, min: Dp = 14.dp, max: Dp = 30.dp): Dp {
  val density = LocalDensity.current
  val screenWidthDp = with(density) { LocalWindowInfo.current.containerSize.width.toDp() }
  return (screenWidthDp * percent).coerceIn(min, max)
}
