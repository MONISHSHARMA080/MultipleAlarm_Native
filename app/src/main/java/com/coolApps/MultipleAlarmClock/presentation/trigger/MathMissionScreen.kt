package com.coolApps.MultipleAlarmClock.presentation.trigger

import android.view.HapticFeedbackConstants
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.isImeVisible
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.InputTransformation
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.coolApps.MultipleAlarmClock.R

private val MATH_MAX_WIDTH = 440.dp
private val MATH_LANDSCAPE_MAX_WIDTH = 720.dp
private val COMPACT_HEIGHT_THRESHOLD = 480.dp
private val TOP_SPACING_REGULAR = 40.dp
private val TOP_SPACING_COMPACT = 16.dp
private val EQUATION_SPACING_REGULAR = 24.dp
private val EQUATION_SPACING_COMPACT = 12.dp
private val LANDSCAPE_PANE_GAP = 24.dp
private val INPUT_ROW_SPACING = 12.dp
private val INPUT_TO_HINT_SPACING = 12.dp
private val ANSWER_BOX_HEIGHT_REGULAR = 72.dp
private val ANSWER_BOX_HEIGHT_COMPACT = 64.dp
private val ANSWER_BOX_RADIUS = 24.dp
private val ANSWER_BORDER_IDLE = 1.5.dp
private val ANSWER_BORDER_ACTIVE = 2.dp
private val SUBMIT_ICON_SIZE = 28.dp
private const val PLACEHOLDER_ALPHA = 0.72f
private const val ERROR_SHAKE_DP = 8f
private const val ERROR_SHAKE_STEP_MS = 45
private const val SLIDE_DISTANCE_DIVISOR = 3

private val MATH_INPUT_TRANSFORMATION = InputTransformation {
    if (length > MAX_MATH_INPUT_LENGTH || asCharSequence().any { ch -> !ch.isDigit() }) {
        revertAllChanges()
    }
}

private data class MathFieldState(
    val input: String,
    val isFocused: Boolean,
    val isActive: Boolean,
    val isWrongAnswer: Boolean,
    val isLastProblem: Boolean,
    val height: Dp,
)

@Composable
fun MathMissionScreen(
    state: AlarmRingingUiState.MathMission,
    onInputChange: (String) -> Unit,
    onSubmit: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val view = LocalView.current
    val shakeOffset = remember { Animatable(0f) }
    val lastProblemRef = remember { intArrayOf(state.currentProblemIndex) }
    var hasHandledWrongAnswer by rememberSaveable { mutableStateOf(state.isWrongAnswer) }

    SideEffect {
        if (state.currentProblemIndex > lastProblemRef[0]) {
            view.performHapticFeedback(HapticFeedbackConstants.CONFIRM)
        }
        lastProblemRef[0] = state.currentProblemIndex
    }

    LaunchedEffect(state.isWrongAnswer) {
        if (state.isWrongAnswer && !hasHandledWrongAnswer) {
            view.performHapticFeedback(HapticFeedbackConstants.REJECT)
            animateErrorShake(
                shakeOffset = shakeOffset,
                targets = listOf(-ERROR_SHAKE_DP, ERROR_SHAKE_DP, -ERROR_SHAKE_DP / 2f, 0f),
                stepMs = ERROR_SHAKE_STEP_MS,
            )
        }
        hasHandledWrongAnswer = state.isWrongAnswer
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        contentWindowInsets = WindowInsets.safeDrawing,
        containerColor = MaterialTheme.colorScheme.surface,
    ) { innerPadding ->
        MathMissionContent(
            state = state,
            shakeOffsetDp = { shakeOffset.value },
            onInputChange = onInputChange,
            onSubmit = onSubmit,
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
        )
    }
}

@Composable
private fun MathMissionContent(
    state: AlarmRingingUiState.MathMission,
    shakeOffsetDp: () -> Float,
    onInputChange: (String) -> Unit,
    onSubmit: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val windowSize = LocalWindowInfo.current.containerDpSize
    val isCompactHeight = windowSize.height < COMPACT_HEIGHT_THRESHOLD
    val isLandscape = isCompactHeight && windowSize.width > windowSize.height

    Box(
        modifier = modifier.padding(horizontal = MISSION_SCREEN_PADDING_H, vertical = MISSION_SCREEN_PADDING_V),
        contentAlignment = Alignment.TopCenter,
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = if (isLandscape) MATH_LANDSCAPE_MAX_WIDTH else MATH_MAX_WIDTH)
                .verticalScroll(rememberScrollState()),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            MissionTopBar(
                currentStep = state.currentProblemIndex + 1,
                totalSteps = state.totalProblems,
                message = state.message,
            )
            Spacer(modifier = Modifier.height(if (isCompactHeight) TOP_SPACING_COMPACT else TOP_SPACING_REGULAR))
            MathMissionStage(
                state = state,
                isLandscape = isLandscape,
                isCompactHeight = isCompactHeight,
                shakeOffsetDp = shakeOffsetDp,
                onInputChange = onInputChange,
                onSubmit = onSubmit,
            )
        }
    }
}

@Composable
private fun MathMissionStage(
    state: AlarmRingingUiState.MathMission,
    isLandscape: Boolean,
    isCompactHeight: Boolean,
    shakeOffsetDp: () -> Float,
    onInputChange: (String) -> Unit,
    onSubmit: () -> Unit,
) {
    val fieldHeight = if (isCompactHeight) ANSWER_BOX_HEIGHT_COMPACT else ANSWER_BOX_HEIGHT_REGULAR
    if (isLandscape) {
        MathLandscapeStage(
            state = state,
            fieldHeight = fieldHeight,
            shakeOffsetDp = shakeOffsetDp,
            onInputChange = onInputChange,
            onSubmit = onSubmit,
        )
    } else {
        MathEquationHeader(expression = state.expression, isCompact = isCompactHeight)
        Spacer(modifier = Modifier.height(if (isCompactHeight) EQUATION_SPACING_COMPACT else EQUATION_SPACING_REGULAR))
        MathInputSection(
            state = state,
            fieldHeight = fieldHeight,
            shakeOffsetDp = shakeOffsetDp,
            onInputChange = onInputChange,
            onSubmit = onSubmit,
        )
    }
}

@Composable
private fun MathLandscapeStage(
    state: AlarmRingingUiState.MathMission,
    fieldHeight: Dp,
    shakeOffsetDp: () -> Float,
    onInputChange: (String) -> Unit,
    onSubmit: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(LANDSCAPE_PANE_GAP),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        MathEquationHeader(
            expression = state.expression,
            isCompact = true,
            modifier = Modifier.weight(1f),
        )
        MathInputSection(
            state = state,
            fieldHeight = fieldHeight,
            shakeOffsetDp = shakeOffsetDp,
            onInputChange = onInputChange,
            onSubmit = onSubmit,
            modifier = Modifier.weight(1f),
        )
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun MathEquationHeader(expression: String, isCompact: Boolean, modifier: Modifier = Modifier) {
    val slideSpec = MaterialTheme.motionScheme.defaultSpatialSpec<IntOffset>()
    val fadeSpec = MaterialTheme.motionScheme.fastEffectsSpec<Float>()
    val textStyle = if (isCompact) MaterialTheme.typography.displayMedium else MaterialTheme.typography.displayLarge

    AnimatedContent(
        targetState = expression,
        transitionSpec = {
            val enter = slideInHorizontally(slideSpec) { w -> w / SLIDE_DISTANCE_DIVISOR } + fadeIn(fadeSpec)
            val exit = slideOutHorizontally(slideSpec) { w -> -w / SLIDE_DISTANCE_DIVISOR } + fadeOut(fadeSpec)
            enter togetherWith exit
        },
        label = "mathExpression",
        modifier = modifier.fillMaxWidth(),
    ) { currentExpression ->
        Text(
            text = currentExpression,
            style = textStyle.copy(fontFeatureSettings = "tnum"),
            color = MaterialTheme.colorScheme.onSurface,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class, ExperimentalLayoutApi::class)
@Composable
private fun MathInputSection(
    state: AlarmRingingUiState.MathMission,
    fieldHeight: Dp,
    shakeOffsetDp: () -> Float,
    onInputChange: (String) -> Unit,
    onSubmit: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var isFocused by remember { mutableStateOf(false) }
    val isActive = isFocused && WindowInsets.isImeVisible
    val hintAlpha = animateFloatAsState(
        targetValue = if (isActive) 0f else 1f,
        animationSpec = MaterialTheme.motionScheme.fastEffectsSpec(),
        label = "mathTapHintAlpha",
    )
    val fieldState = MathFieldState(
        input = state.input,
        isFocused = isFocused,
        isActive = isActive,
        isWrongAnswer = state.isWrongAnswer,
        isLastProblem = state.currentProblemIndex + 1 >= state.totalProblems,
        height = fieldHeight,
    )

    Column(
        modifier = modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(INPUT_ROW_SPACING),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            UnifiedMathAnswerField(
                fieldState = fieldState,
                shakeOffsetDp = shakeOffsetDp,
                onFocusChange = { focused -> isFocused = focused },
                onInputChange = onInputChange,
                onSubmit = onSubmit,
                modifier = Modifier.weight(1f),
            )
            MathSubmitButton(
                enabled = state.input.isNotEmpty(),
                size = fieldHeight,
                onClick = onSubmit,
            )
        }
        Spacer(modifier = Modifier.height(INPUT_TO_HINT_SPACING))
        Text(
            text = stringResource(R.string.mission_math_tap_hint),
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.graphicsLayer { alpha = hintAlpha.value },
        )
    }
}

@Composable
private fun UnifiedMathAnswerField(
    fieldState: MathFieldState,
    shakeOffsetDp: () -> Float,
    onFocusChange: (Boolean) -> Unit,
    onInputChange: (String) -> Unit,
    onSubmit: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val view = LocalView.current
    val imeAction = if (fieldState.isLastProblem) ImeAction.Done else ImeAction.Next
    HiddenMissionTextField(
        config = HiddenInputConfig(
            input = fieldState.input,
            isFocused = fieldState.isFocused,
            textStyle = MaterialTheme.typography.headlineLarge,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number, imeAction = imeAction),
            inputTransformation = MATH_INPUT_TRANSFORMATION,
            onKeyboardAction = {
                if (fieldState.input.isNotEmpty()) {
                    view.performHapticFeedback(HapticFeedbackConstants.VIRTUAL_KEY)
                    onSubmit()
                }
            },
        ),
        onFocusChange = onFocusChange,
        onInputChange = onInputChange,
        modifier = modifier,
    ) { innerTextField ->
        MathAnswerSurface(
            fieldState = fieldState,
            shakeOffsetDp = shakeOffsetDp,
            hiddenInput = innerTextField,
        )
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun MathAnswerSurface(
    fieldState: MathFieldState,
    shakeOffsetDp: () -> Float,
    modifier: Modifier = Modifier,
    hiddenInput: @Composable () -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    val colorSpec = MaterialTheme.motionScheme.fastEffectsSpec<Color>()
    val (targetContainer, targetBorder, textColor) = when {
        fieldState.isWrongAnswer -> Triple(first = scheme.errorContainer, second = scheme.error, third = scheme.onErrorContainer)
        fieldState.isActive -> Triple(first = scheme.surfaceContainer, second = scheme.primary, third = scheme.onSurface)
        else -> Triple(first = scheme.surfaceContainerLow, second = scheme.outlineVariant, third = scheme.onSurface)
    }
    val containerColor by animateColorAsState(targetContainer, colorSpec, label = "mathAnswerContainer")
    val borderColor by animateColorAsState(targetBorder, colorSpec, label = "mathAnswerBorder")
    val borderWidth by animateDpAsState(
        targetValue = if (fieldState.isActive || fieldState.isWrongAnswer) ANSWER_BORDER_ACTIVE else ANSWER_BORDER_IDLE,
        animationSpec = MaterialTheme.motionScheme.fastSpatialSpec(),
        label = "mathAnswerBorderWidth",
    )
    val hasInput = fieldState.input.isNotEmpty()
    val displayText = when {
        hasInput -> fieldState.input
        fieldState.isWrongAnswer -> stringResource(R.string.mission_math_wrong_answer)
        else -> stringResource(R.string.mission_math_answer_hint)
    }
    val finalTextColor = if (!hasInput && !fieldState.isWrongAnswer) {
        scheme.onSurfaceVariant.copy(alpha = PLACEHOLDER_ALPHA)
    } else {
        textColor
    }
    Surface(
        shape = RoundedCornerShape(ANSWER_BOX_RADIUS),
        color = containerColor,
        border = BorderStroke(borderWidth, borderColor),
        modifier = modifier
            .fillMaxWidth()
            .height(fieldState.height)
            .graphicsLayer { translationX = shakeOffsetDp().dp.toPx() },
    ) {
        Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
            Box(modifier = Modifier.matchParentSize().alpha(0f)) { hiddenInput() }
            Text(
                text = displayText,
                style = if (hasInput) {
                    MaterialTheme.typography.headlineLarge.copy(fontWeight = FontWeight.SemiBold, fontFeatureSettings = "tnum")
                } else {
                    MaterialTheme.typography.titleLarge
                },
                color = finalTextColor,
                maxLines = 1,
            )
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun MathSubmitButton(enabled: Boolean, size: Dp, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val view = LocalView.current
    Button(
        onClick = {
            view.performHapticFeedback(HapticFeedbackConstants.VIRTUAL_KEY)
            onClick()
        },
        enabled = enabled,
        shapes = ButtonDefaults.shapesFor(size),
        contentPadding = PaddingValues(0.dp),
        modifier = modifier.size(size),
    ) {
        Icon(
            imageVector = Icons.Rounded.Check,
            contentDescription = stringResource(R.string.mission_math_submit_desc),
            modifier = Modifier.size(SUBMIT_ICON_SIZE),
        )
    }
}
