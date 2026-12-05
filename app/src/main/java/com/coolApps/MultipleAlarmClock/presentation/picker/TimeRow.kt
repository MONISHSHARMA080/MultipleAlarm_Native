package com.coolApps.MultipleAlarmClock.presentation.picker

import android.text.format.DateFormat
import android.view.HapticFeedbackConstants
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.AnimatedVisibilityScope
import androidx.compose.animation.BoundsTransform
import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.SharedTransitionScope
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MaterialTheme.colorScheme
import androidx.compose.material3.MaterialTheme.typography
import androidx.compose.material3.Text
import androidx.compose.material3.TimePickerDialog
import androidx.compose.material3.TimePickerState
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLocale
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import com.coolApps.MultipleAlarmClock.R
import com.coolApps.MultipleAlarmClock.data.local.AlarmDataValidationResult
import com.coolApps.MultipleAlarmClock.presentation.AlarmTimeBoundsTransform
import com.coolApps.MultipleAlarmClock.presentation.AlarmTimeEnterTransition
import com.coolApps.MultipleAlarmClock.presentation.AlarmTimeExitTransition
import com.coolApps.MultipleAlarmClock.presentation.AlarmTimeZIndex
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter

@OptIn(
	ExperimentalMaterial3Api::class,
	ExperimentalMaterial3ExpressiveApi::class,
	ExperimentalSharedTransitionApi::class
)
@Composable
fun TimeRow(
	uiState: AlarmPickerUiState,
	onStartTimeChange: (Long) -> Unit,
	onEndTimeChange: (Long) -> Unit,
	onDisabledTimeSelected: () -> Unit,
	modifier: Modifier = Modifier,
	sharedTransitionScope: SharedTransitionScope? = null,
	animatedVisibilityScope: AnimatedVisibilityScope? = null,
	alarmId: Int? = null,
	boundsTransform: BoundsTransform = AlarmTimeBoundsTransform,
) {
	val context = LocalContext.current
	val is24Hour = DateFormat.is24HourFormat(context)
	val zoneId = ZoneId.systemDefault()
	val startDateTime = remember(uiState.alarmData.startTime, zoneId) {
		Instant.ofEpochMilli(uiState.alarmData.startTime).atZone(zoneId)
	}
	val endDateTime = remember(uiState.alarmData.endTime, zoneId) {
		Instant.ofEpochMilli(uiState.alarmData.endTime).atZone(zoneId)
	}

	val density = LocalDensity.current
	val containerSize = LocalWindowInfo.current.containerSize
	val screenHeightDp = with(density) { containerSize.height.toDp() }
	val screenWidthDp = with(density) { containerSize.width.toDp() }
	val baseTimeStyle = if (screenWidthDp < 380.dp) typography.displaySmall else typography.displayMedium
	val timeStyle = baseTimeStyle.copy(fontWeight = FontWeight.Black)
	val amPmStyle = typography.titleSmall.copy(fontWeight = FontWeight.Bold)

	val titleSpacing = (screenHeightDp * 0.03f).coerceIn(12.dp, 28.dp)
	val locale = LocalLocale.current.platformLocale
	val fullTimeFormatter = remember(locale, is24Hour) {
		DateTimeFormatter.ofPattern(if (is24Hour) "HH:mm" else "h:mm a", locale)
	}
	val clockFormatter = remember(locale, is24Hour) {
		DateTimeFormatter.ofPattern(if (is24Hour) "HH:mm" else "h:mm ", locale)
	}
	val amPmFormatter = remember(locale) { DateTimeFormatter.ofPattern("a", locale) }

	var showStartTimePicker by remember { mutableStateOf(false) }
	var showEndTimePicker by remember { mutableStateOf(false) }

	val doWeHaveError = uiState.validationResult is AlarmDataValidationResult.TimeIntervalError
	val errorMessage = if (uiState.validationResult is AlarmDataValidationResult.TimeIntervalError) {
		uiState.validationResult.errorMessageToDisplayToUser.asString()
	} else {
		""
	}

	val spatialIntSizeSpec = MaterialTheme.motionScheme.defaultSpatialSpec<IntSize>()
	val effectsFloatSpec = MaterialTheme.motionScheme.defaultEffectsSpec<Float>()

	if (showStartTimePicker) {
		val timePickerState = rememberTimePickerState(
			initialHour = startDateTime.hour,
			initialMinute = startDateTime.minute,
			is24Hour = is24Hour,
		)
		AlarmTimePickerDialog(
			state = timePickerState,
			titleText = stringResource(R.string.alarm_picker_select_start_time),
			titleSpacing = titleSpacing,
			onConfirm = {
				val newStartMillis = startDateTime
					.withHour(timePickerState.hour)
					.withMinute(timePickerState.minute)
					.withSecond(0)
					.withNano(0)
					.toInstant()
					.toEpochMilli()
				onStartTimeChange(newStartMillis)
				showStartTimePicker = false
			},
			onDismiss = { showStartTimePicker = false },
		)
	}

	if (showEndTimePicker) {
		val endTimePickerState = rememberTimePickerState(
			initialHour = endDateTime.hour,
			initialMinute = endDateTime.minute,
			is24Hour = is24Hour,
		)
		val startHour = startDateTime.hour
		val startMinute = startDateTime.minute
		val (minEndHour, minEndMinute) = if (startMinute == 59 && startHour < 23) {
			(startHour + 1) to 0
		} else {
			startHour to (startMinute + 1).coerceAtMost(59)
		}

		val candidateEndMillis = endDateTime
			.withHour(endTimePickerState.hour)
			.withMinute(endTimePickerState.minute)
			.withSecond(0)
			.withNano(0)
			.toInstant()
			.toEpochMilli()
		val isCandidateInvalid = candidateEndMillis <= uiState.alarmData.startTime
		val startTimeString = remember(startDateTime, fullTimeFormatter) {
			startDateTime.format(fullTimeFormatter)
		}

		AlarmTimePickerDialog(
			state = endTimePickerState,
			titleText = stringResource(R.string.alarm_picker_select_end_time),
			titleSpacing = titleSpacing,
			confirmEnabled = !isCandidateInvalid,
			errorMessage = if (isCandidateInvalid) {
				stringResource(R.string.alarm_error_fix_alarm_time, startTimeString)
			} else {
				null
			},
			minHour = minEndHour,
			minMinute = minEndMinute,
			onDisabledTimeSelect = onDisabledTimeSelected,
			onConfirm = {
				onEndTimeChange(candidateEndMillis)
				showEndTimePicker = false
			},
			onDismiss = { showEndTimePicker = false },
		)
	}

	val canAnimate = sharedTransitionScope != null && animatedVisibilityScope != null && alarmId != null
	val timeColor = if (doWeHaveError) colorScheme.error else colorScheme.onBackground

	Column(modifier = modifier.fillMaxWidth()) {
		Row(
			modifier = Modifier.fillMaxWidth(),
			verticalAlignment = Alignment.CenterVertically,
		) {
			Row(
				verticalAlignment = Alignment.Bottom,
				modifier = Modifier
					.weight(1f)
					.clickable { showStartTimePicker = !showStartTimePicker },
				horizontalArrangement = Arrangement.Start
			) {
				Row(
					verticalAlignment = Alignment.Bottom,
					modifier = Modifier.then(
						if (canAnimate) {
							with(sharedTransitionScope) {
								Modifier.sharedBounds(
									sharedContentState = rememberSharedContentState(key = "start_time_$alarmId"),
									animatedVisibilityScope = animatedVisibilityScope,
									enter = AlarmTimeEnterTransition,
									exit = AlarmTimeExitTransition,
									boundsTransform = boundsTransform,
									resizeMode = SharedTransitionScope.ResizeMode.scaleToBounds(),
									zIndexInOverlay = AlarmTimeZIndex
								)
							}
						} else Modifier
					)
				) {
					val startClock = remember(startDateTime, clockFormatter) {
						startDateTime.format(clockFormatter)
					}
					val startAmPm = remember(startDateTime, amPmFormatter) {
						startDateTime.format(amPmFormatter)
					}
					Text(
						text = startClock,
						style = timeStyle,
						color = timeColor,
						maxLines = 1,
						softWrap = false,
						modifier = Modifier.alignByBaseline()
					)
					if (!is24Hour) {
						Text(
							text = startAmPm,
							style = amPmStyle,
							color = timeColor,
							maxLines = 1,
							softWrap = false,
							modifier = Modifier.alignByBaseline()
						)
					}
				}
			}
			Icon(
				imageVector = Icons.AutoMirrored.Filled.ArrowForward,
				contentDescription = null,
				tint = colorScheme.onBackground,
				modifier = Modifier
					.then(
						if (canAnimate) {
							with(sharedTransitionScope) {
								Modifier.sharedBounds(
									sharedContentState = rememberSharedContentState(key = "arrow_$alarmId"),
									animatedVisibilityScope = animatedVisibilityScope,
									enter = AlarmTimeEnterTransition,
									exit = AlarmTimeExitTransition,
									boundsTransform = boundsTransform,
									resizeMode = SharedTransitionScope.ResizeMode.scaleToBounds(),
									zIndexInOverlay = AlarmTimeZIndex
								)
							}
						} else Modifier
					)
					.size(32.dp)
			)
			Row(
				verticalAlignment = Alignment.Bottom,
				modifier = Modifier
					.weight(1f)
					.clickable { showEndTimePicker = !showEndTimePicker },
				horizontalArrangement = Arrangement.End
			) {
				Row(
					verticalAlignment = Alignment.Bottom,
					modifier = Modifier.then(
						if (canAnimate) {
							with(sharedTransitionScope) {
								Modifier.sharedBounds(
									sharedContentState = rememberSharedContentState(key = "end_time_$alarmId"),
									animatedVisibilityScope = animatedVisibilityScope,
									enter = AlarmTimeEnterTransition,
									exit = AlarmTimeExitTransition,
									boundsTransform = boundsTransform,
									resizeMode = SharedTransitionScope.ResizeMode.scaleToBounds(),
									zIndexInOverlay = AlarmTimeZIndex
								)
							}
						} else Modifier
					)
				) {
					val endClock = remember(endDateTime, clockFormatter) {
						endDateTime.format(clockFormatter)
					}
					val endAmPm = remember(endDateTime, amPmFormatter) {
						endDateTime.format(amPmFormatter)
					}
					Text(
						text = endClock,
						style = timeStyle,
						color = timeColor,
						maxLines = 1,
						softWrap = false,
						modifier = Modifier.alignByBaseline()
					)
					if (!is24Hour) {
						Text(
							text = endAmPm,
							style = amPmStyle,
							color = timeColor,
							maxLines = 1,
							softWrap = false,
							modifier = Modifier.alignByBaseline()
						)
					}
				}
			}
		}

		Spacer(modifier = Modifier.padding(3.dp))
		AnimatedVisibility(
			visible = doWeHaveError,
			enter = expandVertically(spatialIntSizeSpec) + fadeIn(effectsFloatSpec),
			exit = shrinkVertically(spatialIntSizeSpec) + fadeOut(effectsFloatSpec)
		) {
			Text(
				text = errorMessage,
				style = typography.labelMedium,
				textAlign = TextAlign.Start,
				modifier = Modifier.padding(top = 5.dp),
				color = colorScheme.onErrorContainer
			)
		}
	}
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun AlarmTimePickerDialog(
	state: TimePickerState,
	titleText: String,
	titleSpacing: Dp,
	onConfirm: () -> Unit,
	onDismiss: () -> Unit,
	confirmEnabled: Boolean = true,
	errorMessage: String? = null,
	minHour: Int? = null,
	minMinute: Int? = null,
	onDisabledTimeSelect: (() -> Unit)? = null,
) {
	TimePickerDialog(
		onDismissRequest = onDismiss,
		shape = RoundedCornerShape(32.dp),
		containerColor = colorScheme.surfaceContainerHigh,
		confirmButton = { AlarmTimePickerConfirmButton(confirmEnabled = confirmEnabled, onConfirm = onConfirm) },
		dismissButton = { AlarmTimePickerDismissButton(onDismiss = onDismiss) },
		title = { AlarmTimePickerTitle(titleText = titleText, titleSpacing = titleSpacing, errorMessage = errorMessage) },
	) {
		AlarmTimePickerContent(
			state = state,
			minHour = minHour,
			minMinute = minMinute,
			onDisabledTimeSelect = onDisabledTimeSelect,
		)
	}
}

@Composable
private fun AlarmTimePickerConfirmButton(
	confirmEnabled: Boolean,
	onConfirm: () -> Unit,
) {
	val interaction = remember { MutableInteractionSource() }
	val corner = rememberDialogButtonCorner(interaction, "time_confirm_corner")
	Button(
		onClick = onConfirm,
		enabled = confirmEnabled,
		interactionSource = interaction,
		shape = RoundedCornerShape(corner),
		contentPadding = PaddingValues(horizontal = 24.dp, vertical = 10.dp),
	) {
		Text(
			text = stringResource(R.string.alarm_picker_ok),
			style = typography.labelLarge.copy(fontWeight = FontWeight.ExtraBold),
		)
	}
}

@Composable
private fun AlarmTimePickerDismissButton(onDismiss: () -> Unit) {
	val interaction = remember { MutableInteractionSource() }
	val corner = rememberDialogButtonCorner(interaction, "time_dismiss_corner")
	FilledTonalButton(
		onClick = onDismiss,
		interactionSource = interaction,
		shape = RoundedCornerShape(corner),
		contentPadding = PaddingValues(horizontal = 20.dp, vertical = 10.dp),
	) {
		Text(
			text = stringResource(R.string.alarm_picker_cancel),
			style = typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
		)
	}
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun rememberDialogButtonCorner(
	interactionSource: MutableInteractionSource,
	label: String,
): Dp {
	val isPressed by interactionSource.collectIsPressedAsState()
	val corner by animateDpAsState(
		targetValue = if (isPressed) 12.dp else 20.dp,
		animationSpec = MaterialTheme.motionScheme.fastSpatialSpec(),
		label = label,
	)
	return corner
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun AlarmTimePickerTitle(
	titleText: String,
	titleSpacing: Dp,
	errorMessage: String?,
) {
	val spatialIntSizeSpec = MaterialTheme.motionScheme.defaultSpatialSpec<IntSize>()
	val effectsFloatSpec = MaterialTheme.motionScheme.defaultEffectsSpec<Float>()

	Column {
		Text(
			text = titleText,
			style = typography.titleMedium,
			color = colorScheme.onSurfaceVariant,
			maxLines = 1,
			softWrap = false,
		)
		AnimatedVisibility(
			visible = errorMessage != null,
			enter = expandVertically(spatialIntSizeSpec) + fadeIn(effectsFloatSpec),
			exit = shrinkVertically(spatialIntSizeSpec) + fadeOut(effectsFloatSpec),
		) {
			Text(
				text = errorMessage.orEmpty(),
				style = typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
				color = colorScheme.error,
				modifier = Modifier.padding(top = 6.dp),
			)
		}
		Spacer(modifier = Modifier.height(titleSpacing))
	}
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AlarmTimePickerContent(
	state: TimePickerState,
	minHour: Int?,
	minMinute: Int?,
	onDisabledTimeSelect: (() -> Unit)?,
) {
	val view = LocalView.current
	var isFirstRun by remember { mutableStateOf(true) }
	LaunchedEffect(state.hour, state.minute) {
		if (isFirstRun) {
			isFirstRun = false
		} else {
			view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
		}
	}
	if (minHour != null && minMinute != null && onDisabledTimeSelect != null) {
		TimePicker(
			state = state,
			minHour = minHour,
			minMinute = minMinute,
			onDisabledTimeSelected = onDisabledTimeSelect,
		)
	} else {
		TimePicker(state)
	}
}
