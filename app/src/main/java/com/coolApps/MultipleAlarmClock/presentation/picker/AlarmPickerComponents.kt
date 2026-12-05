package com.coolApps.MultipleAlarmClock.presentation.picker

import android.view.HapticFeedbackConstants
import android.view.View
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibilityScope
import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.SharedTransitionScope
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MaterialTheme.colorScheme
import androidx.compose.material3.MaterialTheme.typography
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import com.coolApps.MultipleAlarmClock.R
import com.coolApps.MultipleAlarmClock.data.local.AlarmDataValidationResult
import com.coolApps.MultipleAlarmClock.presentation.AlarmTimeBoundsTransform

private const val TOP_SPACER_WEIGHT = 0.44f
private const val MIDDLE_SPACER_WEIGHT = 0.45f
private const val BOTTOM_SPACER_WEIGHT = 0.04f

@OptIn(ExperimentalSharedTransitionApi::class)
@Immutable
data class AlarmPickerDisplayConfig(
	val isEditMode: Boolean,
	val alarmId: Int?,
	val isTopBarVisible: Boolean,
	val cancelLabel: String,
	val sharedTransitionScope: SharedTransitionScope? = null,
	val animatedVisibilityScope: AnimatedVisibilityScope? = null,
)

@OptIn(ExperimentalMaterial3Api::class, ExperimentalSharedTransitionApi::class)
@Composable
internal fun AlarmEditorBody(
	uiState: AlarmPickerUiState,
	selectedSoundTitle: String?,
	config: AlarmPickerDisplayConfig,
	navigation: AlarmPickerNavigation,
	onEvent: (AlarmPickerEvent) -> Unit,
	onShowCalendar: () -> Unit,
	modifier: Modifier = Modifier,
	settingsModifier: Modifier = Modifier,
) {
	val view = LocalView.current

	Box(
		modifier = modifier,
		contentAlignment = Alignment.TopCenter,
	) {
		Column(
			modifier = Modifier
				.widthIn(max = 600.dp)
				.fillMaxSize(),
			horizontalAlignment = Alignment.CenterHorizontally,
		) {
			Spacer(modifier = Modifier.weight(TOP_SPACER_WEIGHT))
			TimeRow(
				uiState = uiState,
				onStartTimeChange = { onEvent(AlarmPickerEvent.StartTimeChanged(it)) },
				onEndTimeChange = { onEvent(AlarmPickerEvent.EndTimeChanged(it)) },
				onDisabledTimeSelected = { onDisabledTimeSelected(view) },
				sharedTransitionScope = config.sharedTransitionScope,
				animatedVisibilityScope = config.animatedVisibilityScope,
				alarmId = config.alarmId,
				boundsTransform = AlarmTimeBoundsTransform,
			)
			Spacer(modifier = Modifier.weight(MIDDLE_SPACER_WEIGHT))
			SettingsCard(
				uiState = uiState,
				updateFrequency = { onEvent(AlarmPickerEvent.FrequencyChanged(it)) },
				updateRingDuration = { onEvent(AlarmPickerEvent.RingDurationChanged(it)) },
				messageValueChanged = { onEvent(AlarmPickerEvent.MessageChanged(it)) },
				updateAlarmVolume = { onEvent(AlarmPickerEvent.AlarmVolumeChanged(it)) },
				calenderButtonClicked = onShowCalendar,
				selectSoundButtonClicked = navigation.onNavigateToSoundList,
				selectMissionButtonClicked = {
					onEvent(AlarmPickerEvent.MissionRowClicked(isEdit = config.isEditMode))
					navigation.onNavigateToMissionList()
				},
				repeatDayToggled = { onEvent(AlarmPickerEvent.RepeatDayToggled(it)) },
				selectedSoundName = selectedSoundTitle ?: stringResource(R.string.alarm_picker_sound_random),
				modifier = Modifier.weight(1f, fill = false).then(settingsModifier),
				animateScroll = !config.isEditMode,
			)
			Spacer(modifier = Modifier.weight(BOTTOM_SPACER_WEIGHT))
		}
	}
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun CancelAndDeleteButton(
	isNewAlarm: Boolean,
	onClick: () -> Unit,
	modifier: Modifier = Modifier,
	cancelLabel: String = stringResource(R.string.alarm_picker_cancel),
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
	val canSetAlarm = uiState.validationResult == AlarmDataValidationResult.Success ||
		uiState.initialAlarm?.isReadyToUse == false
	val (containerColor, contentColor) = rememberPrimaryActionColors(canSetAlarm, uiState.validationResult.isFailure())

	Button(
		onClick = onAction,
		interactionSource = interactionSource,
		colors = ButtonDefaults.buttonColors(containerColor = containerColor, contentColor = contentColor),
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

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun rememberPrimaryActionColors(canSetAlarm: Boolean, isFailure: Boolean): Pair<Color, Color> {
	val containerColor by animateColorAsState(
		targetValue = if (!canSetAlarm && isFailure) colorScheme.errorContainer else colorScheme.primary,
		animationSpec = MaterialTheme.motionScheme.defaultEffectsSpec(),
		label = "primary_cta_container_color",
	)
	val contentColor by animateColorAsState(
		targetValue = if (!canSetAlarm && isFailure) colorScheme.onErrorContainer else colorScheme.onPrimary,
		animationSpec = MaterialTheme.motionScheme.defaultEffectsSpec(),
		label = "primary_cta_content_color",
	)
	return containerColor to contentColor
}

fun onDisabledTimeSelected(view: View) {
	view.performHapticFeedback(HapticFeedbackConstants.REJECT)
}

@Composable
@ReadOnlyComposable
fun rememberAdaptiveHorizontalPadding(percent: Float = 0.0066f, min: Dp = 14.dp, max: Dp = 30.dp): Dp {
	val density = LocalDensity.current
	val screenWidthDp = with(density) { LocalWindowInfo.current.containerSize.width.toDp() }
	return (screenWidthDp * percent).coerceIn(minimumValue = min, maximumValue = max)
}
