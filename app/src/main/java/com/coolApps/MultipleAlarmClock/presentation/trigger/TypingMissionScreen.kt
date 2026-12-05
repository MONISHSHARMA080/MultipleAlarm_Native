package com.coolApps.MultipleAlarmClock.presentation.trigger

import android.view.HapticFeedbackConstants
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.isImeVisible
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import com.coolApps.MultipleAlarmClock.R

private val PHRASE_CARD_RADIUS = 24.dp
private val PHRASE_CARD_BORDER_IDLE = 1.5.dp
private val PHRASE_CARD_BORDER_ACTIVE = 2.dp
private val PHRASE_CARD_PADDING_H = 20.dp
private val PHRASE_CARD_PADDING_V = 28.dp
private val PHRASE_CARD_SPACING = 22.dp
private val TOP_TO_CARD_SPACING = 40.dp
private val CARD_TO_HINT_SPACING = 12.dp
private val TYPING_PROGRESS_HEIGHT = 6.dp
private const val ERROR_CONTAINER_TINT_ALPHA = 0.25f
private const val TYPING_SHAKE_DP = 6f
private const val TYPING_SHAKE_STEP_MS = 40

private data class TypingCardState(
	val targetPhrase: String,
	val input: String,
	val isActive: Boolean,
	val hasError: Boolean,
	val progress: Float,
)

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun TypingMissionScreen(
	state: AlarmRingingUiState.TypingMission,
	onInputChange: (String) -> Unit,
	modifier: Modifier = Modifier,
) {
	val view = LocalView.current
	val trimmed = state.input.trimStart()
	val hasError = trimmed.length > state.targetPhrase.length ||
		trimmed.indices.any { index -> !trimmed[index].equals(state.targetPhrase[index], ignoreCase = true) }
	val matchedCount = matchedPrefixLength(target = state.targetPhrase, input = trimmed)
	val lastMatchedRef = remember(state.targetPhrase) { intArrayOf(matchedCount) }
	var lastInputLength by rememberSaveable(state.targetPhrase) { mutableIntStateOf(trimmed.length) }
	var hasPreviousError by rememberSaveable(state.targetPhrase) { mutableStateOf(hasError) }
	val charProgress by animateFloatAsState(
		targetValue = (matchedCount.toFloat() / state.targetPhrase.length.coerceAtLeast(1))
			.coerceIn(minimumValue = 0f, maximumValue = 1f),
		animationSpec = MaterialTheme.motionScheme.fastSpatialSpec(),
		label = "typingCharProgress",
	)
	val shakeOffset = remember { Animatable(0f) }

	SideEffect {
		if (matchedCount > lastMatchedRef[0]) view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
		lastMatchedRef[0] = matchedCount
	}

	LaunchedEffect(hasError, trimmed.length) {
		val isNewError = hasError && (!hasPreviousError || trimmed.length > lastInputLength)
		hasPreviousError = hasError
		lastInputLength = trimmed.length
		if (isNewError) {
			view.performHapticFeedback(HapticFeedbackConstants.REJECT)
			animateErrorShake(shakeOffset, listOf(-TYPING_SHAKE_DP, TYPING_SHAKE_DP, 0f), TYPING_SHAKE_STEP_MS)
		}
	}

	Scaffold(
		modifier = modifier.fillMaxSize(),
		contentWindowInsets = WindowInsets.safeDrawing,
		containerColor = MaterialTheme.colorScheme.surface,
	) { innerPadding ->
		TypingMissionContent(
			state = state,
			trimmedInput = trimmed,
			hasError = hasError,
			progress = charProgress,
			shakeOffsetDp = { shakeOffset.value },
			onInputChange = onInputChange,
			modifier = Modifier
				.fillMaxSize()
				.padding(innerPadding),
		)
	}
}

private val TypingKeyboardOptions = KeyboardOptions(
	capitalization = KeyboardCapitalization.Sentences,
	autoCorrectEnabled = false,
	imeAction = ImeAction.Done,
)

@OptIn(ExperimentalMaterial3ExpressiveApi::class, ExperimentalLayoutApi::class)
@Composable
private fun TypingMissionContent(
	state: AlarmRingingUiState.TypingMission,
	trimmedInput: String,
	hasError: Boolean,
	progress: Float,
	shakeOffsetDp: () -> Float,
	onInputChange: (String) -> Unit,
	modifier: Modifier = Modifier,
) {
	var isFocused by remember { mutableStateOf(false) }
	val isActive = isFocused && WindowInsets.isImeVisible
	val hintAlpha by animateFloatAsState(
		targetValue = if (isActive) 0f else 1f,
		animationSpec = MaterialTheme.motionScheme.fastEffectsSpec(),
		label = "typingTapHintAlpha",
	)
	val cardState = TypingCardState(
		targetPhrase = state.targetPhrase, input = trimmedInput,
		isActive = isActive, hasError = hasError, progress = progress,
	)

	Box(
		modifier = modifier.padding(horizontal = MISSION_SCREEN_PADDING_H, vertical = MISSION_SCREEN_PADDING_V),
		contentAlignment = Alignment.TopCenter,
	) {
		Column(
			modifier = Modifier
				.fillMaxSize()
				.widthIn(max = MISSION_MAX_WIDTH)
				.verticalScroll(rememberScrollState()),
			horizontalAlignment = Alignment.CenterHorizontally,
		) {
			MissionTopBar(
				currentStep = state.currentPhraseIndex + 1,
				totalSteps = state.totalPhrases,
				message = state.message,
			)
			Spacer(modifier = Modifier.height(TOP_TO_CARD_SPACING))
			HiddenMissionTextField(
				config = HiddenInputConfig(
					input = cardState.input,
					isFocused = isFocused,
					textStyle = MaterialTheme.typography.headlineSmall,
					keyboardOptions = TypingKeyboardOptions,
					transformEmittedText = String::trimStart,
				),
				onFocusChange = { focused -> isFocused = focused },
				onInputChange = onInputChange,
				modifier = Modifier.fillMaxWidth(),
			) { innerTextField ->
				TypingPhraseSurface(
					cardState = cardState,
					shakeOffsetDp = shakeOffsetDp,
					hiddenInput = innerTextField,
				)
			}
			Spacer(modifier = Modifier.height(CARD_TO_HINT_SPACING))
			Text(
				text = stringResource(R.string.mission_typing_input_hint),
				style = MaterialTheme.typography.labelLarge,
				color = MaterialTheme.colorScheme.onSurfaceVariant,
				modifier = Modifier.graphicsLayer { alpha = hintAlpha },
			)
		}
	}
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun TypingPhraseSurface(
	cardState: TypingCardState,
	shakeOffsetDp: () -> Float,
	modifier: Modifier = Modifier,
	hiddenInput: @Composable () -> Unit,
) {
	val scheme = MaterialTheme.colorScheme
	val colorSpec = MaterialTheme.motionScheme.fastEffectsSpec<Color>()
	val (targetContainer, targetBorder) = when {
		cardState.hasError -> scheme.errorContainer.copy(alpha = ERROR_CONTAINER_TINT_ALPHA) to scheme.error
		cardState.isActive -> scheme.surfaceContainer to scheme.primary
		else -> scheme.surfaceContainerLow to scheme.outlineVariant
	}
	val containerColor by animateColorAsState(targetContainer, colorSpec, label = "typingCardContainer")
	val borderColor by animateColorAsState(targetBorder, colorSpec, label = "typingCardBorder")
	val borderWidth by animateDpAsState(
		targetValue = if (cardState.isActive || cardState.hasError) PHRASE_CARD_BORDER_ACTIVE else PHRASE_CARD_BORDER_IDLE,
		animationSpec = MaterialTheme.motionScheme.fastSpatialSpec(),
		label = "typingCardBorderWidth",
	)

	Surface(
		shape = RoundedCornerShape(PHRASE_CARD_RADIUS),
		color = containerColor,
		border = BorderStroke(borderWidth, borderColor),
		modifier = modifier
			.fillMaxWidth()
			.graphicsLayer { translationX = shakeOffsetDp().dp.toPx() },
	) {
		Box(modifier = Modifier.fillMaxWidth()) {
			Box(modifier = Modifier.matchParentSize().alpha(0f)) { hiddenInput() }
			Column(
				modifier = Modifier
					.fillMaxWidth()
					.padding(horizontal = PHRASE_CARD_PADDING_H, vertical = PHRASE_CARD_PADDING_V),
				horizontalAlignment = Alignment.CenterHorizontally,
				verticalArrangement = Arrangement.spacedBy(PHRASE_CARD_SPACING),
			) {
				TypingPhraseFlow(
					targetPhrase = cardState.targetPhrase,
					input = cardState.input,
					isActive = cardState.isActive,
				)
				LinearProgressIndicator(
					progress = { cardState.progress },
					modifier = Modifier
						.fillMaxWidth()
						.height(TYPING_PROGRESS_HEIGHT)
						.clip(CircleShape),
				)
			}
		}
	}
}

private fun matchedPrefixLength(
	target: String,
	input: String,
): Int {
	val limit = minOf(a = target.length, b = input.length)
	var count = 0
	while (count < limit && input[count].equals(target[count], ignoreCase = true)) {
		count++
	}
	return count
}
