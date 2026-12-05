package com.coolApps.MultipleAlarmClock.presentation.trigger

import android.view.HapticFeedbackConstants
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.InputTransformation
import androidx.compose.foundation.text.input.KeyboardActionHandler
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.foundation.text.input.setTextAndPlaceCursorAtEnd
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.coolApps.MultipleAlarmClock.R
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

internal val MISSION_MAX_WIDTH = 520.dp
internal val MISSION_SCREEN_PADDING_H = 24.dp
internal val MISSION_SCREEN_PADDING_V = 16.dp
private val PILL_PADDING_H = 14.dp
private val PILL_PADDING_V = 6.dp
private val STEP_BAR_HEIGHT = 6.dp
private val STEP_BAR_GAP = 6.dp
private val TOP_BAR_SPACING = 10.dp
private val TOP_BAR_ROW_GAP = 12.dp
private const val ACTIVE_STEP_ALPHA = 0.45f

internal data class HiddenInputConfig(
	val input: String,
	val isFocused: Boolean,
	val textStyle: TextStyle,
	val keyboardOptions: KeyboardOptions,
	val inputTransformation: InputTransformation? = null,
	val onKeyboardAction: KeyboardActionHandler? = null,
	val transformEmittedText: (String) -> String = { it },
)

@Composable
internal fun HiddenMissionTextField(
	config: HiddenInputConfig,
	onFocusChange: (Boolean) -> Unit,
	onInputChange: (String) -> Unit,
	modifier: Modifier = Modifier,
	decorator: @Composable (innerTextField: @Composable () -> Unit) -> Unit,
) {
	val view = LocalView.current
	val focusRequester = remember { FocusRequester() }
	val keyboardController = LocalSoftwareKeyboardController.current
	val textFieldState = rememberTextFieldState(initialText = config.input)
	val latestInput by rememberUpdatedState(config.input)
	val latestOnInputChange by rememberUpdatedState(onInputChange)

	LaunchedEffect(textFieldState) {
		launch {
			snapshotFlow { latestInput }.collect { input ->
				if (textFieldState.text.toString() != input) textFieldState.setTextAndPlaceCursorAtEnd(input)
			}
		}
		snapshotFlow { config.transformEmittedText(textFieldState.text.toString()) }.collect { text ->
			latestOnInputChange(text)
		}
	}

	BasicTextField(
		state = textFieldState,
		inputTransformation = config.inputTransformation,
		lineLimits = TextFieldLineLimits.SingleLine,
		cursorBrush = SolidColor(Color.Transparent),
		textStyle = config.textStyle.copy(color = Color.Transparent),
		keyboardOptions = config.keyboardOptions,
		onKeyboardAction = config.onKeyboardAction,
		modifier = modifier
			.focusRequester(focusRequester)
			.onFocusChanged { focusState -> onFocusChange(focusState.isFocused) }
			.pointerInput(config.isFocused) {
				detectTapGestures {
					if (config.isFocused) {
						keyboardController?.show()
					} else {
						view.performHapticFeedback(HapticFeedbackConstants.VIRTUAL_KEY)
						focusRequester.requestFocus()
					}
				}
			},
		decorator = { innerTextField -> decorator(innerTextField) },
	)
}

internal suspend fun animateErrorShake(
	shakeOffset: Animatable<Float, *>,
	targets: List<Float>,
	stepMs: Int,
) {
	try {
		for (target in targets) {
			shakeOffset.animateTo(target, animationSpec = tween(durationMillis = stepMs))
		}
	} finally {
		withContext(NonCancellable) { shakeOffset.snapTo(0f) }
	}
}

@Composable
internal fun MissionTopBar(
	currentStep: Int,
	totalSteps: Int,
	message: String,
	modifier: Modifier = Modifier,
	showStepBar: Boolean = true,
	messageColor: Color = MaterialTheme.colorScheme.onSurfaceVariant,
) {
	Column(
		modifier = modifier.fillMaxWidth(),
		horizontalAlignment = Alignment.CenterHorizontally,
		verticalArrangement = Arrangement.spacedBy(TOP_BAR_SPACING),
	) {
		Row(
			modifier = Modifier.fillMaxWidth(),
			verticalAlignment = Alignment.CenterVertically,
			horizontalArrangement = if (showStepBar) Arrangement.spacedBy(TOP_BAR_ROW_GAP) else Arrangement.Center,
		) {
			if (showStepBar) {
				MissionStepBar(
					completedCount = (currentStep - 1).coerceAtLeast(0),
					activeIndex = (currentStep - 1).coerceAtLeast(0),
					totalSteps = totalSteps.coerceAtLeast(1),
					modifier = Modifier.weight(1f),
				)
			}
			Surface(
				shape = CircleShape,
				color = MaterialTheme.colorScheme.secondaryContainer,
				contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
			) {
				Text(
					text = stringResource(R.string.mission_progress_counter, currentStep, totalSteps),
					style = MaterialTheme.typography.labelLarge.copy(fontFeatureSettings = "tnum"),
					modifier = Modifier.padding(horizontal = PILL_PADDING_H, vertical = PILL_PADDING_V),
				)
			}
		}
		if (message.isNotEmpty()) {
			Text(
				text = message,
				style = MaterialTheme.typography.bodyLarge,
				color = messageColor,
				textAlign = TextAlign.Center,
				maxLines = 2,
				overflow = TextOverflow.Ellipsis,
			)
		}
	}
}

@Composable
private fun MissionStepBar(
	completedCount: Int,
	activeIndex: Int,
	totalSteps: Int,
	modifier: Modifier = Modifier,
) {
	Row(
		modifier = modifier,
		horizontalArrangement = Arrangement.spacedBy(STEP_BAR_GAP),
	) {
		for (index in 0 until totalSteps) {
			val color = when {
				index < completedCount -> MaterialTheme.colorScheme.primary
				index == activeIndex -> MaterialTheme.colorScheme.primary.copy(alpha = ACTIVE_STEP_ALPHA)
				else -> MaterialTheme.colorScheme.surfaceContainerHighest
			}
			Box(
				modifier = Modifier
					.weight(1f)
					.height(STEP_BAR_HEIGHT)
					.clip(CircleShape)
					.background(color),
			)
		}
	}
}
