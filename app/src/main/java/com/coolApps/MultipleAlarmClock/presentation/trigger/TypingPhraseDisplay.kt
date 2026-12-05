package com.coolApps.MultipleAlarmClock.presentation.trigger

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.withContext

private val CHAR_MISMATCH_RADIUS = 6.dp
private val CARET_HEIGHT = 3.dp
private val WORD_LINE_SPACING = 8.dp
private const val PENDING_ALPHA_ACTIVE = 0.36f
private const val PENDING_ALPHA_IDLE = 0.52f
private const val PENDING_SCALE = 0.94f
private const val MATCHED_POP_SCALE = 1.16f
private const val MATCHED_LIFT_DP = -1.5f
private const val PHRASE_SLIDE_DIVISOR = 3
private const val CARET_VISIBLE_EPSILON = 0.01f

private enum class CharMatchState {
	MATCHED,
	MISMATCH,
	ACTIVE,
	PENDING,
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class, ExperimentalLayoutApi::class)
@Composable
internal fun TypingPhraseFlow(
	targetPhrase: String,
	input: String,
	isActive: Boolean,
	modifier: Modifier = Modifier,
) {
	val slideSpec = MaterialTheme.motionScheme.defaultSpatialSpec<IntOffset>()
	val fadeSpec = MaterialTheme.motionScheme.fastEffectsSpec<Float>()

	AnimatedContent(
		targetState = targetPhrase,
		transitionSpec = {
			val enter = slideInHorizontally(slideSpec) { w -> w / PHRASE_SLIDE_DIVISOR } + fadeIn(fadeSpec)
			val exit = slideOutHorizontally(slideSpec) { w -> -w / PHRASE_SLIDE_DIVISOR } + fadeOut(fadeSpec)
			enter togetherWith exit
		},
		label = "typingTargetPhrase",
		modifier = modifier.fillMaxWidth(),
	) { phrase ->
		val tokens = remember(phrase) { splitPhraseTokens(phrase) }
		val overflow = if (input.length > phrase.length) input.substring(phrase.length) else ""
		FlowRow(
			modifier = Modifier.fillMaxWidth(),
			horizontalArrangement = Arrangement.Center,
			verticalArrangement = Arrangement.spacedBy(WORD_LINE_SPACING),
		) {
			tokens.forEach { (wordText, startIndex) ->
				AnimatedPhraseWord(wordText = wordText, startIndex = startIndex, input = input, isActive = isActive)
			}
			overflow.forEach { extraChar ->
				AnimatedPhraseChar(char = extraChar, state = CharMatchState.MISMATCH, isActive = isActive)
			}
		}
	}
}

@Composable
private fun AnimatedPhraseWord(
	wordText: String,
	startIndex: Int,
	input: String,
	isActive: Boolean,
	modifier: Modifier = Modifier,
) {
	Row(modifier = modifier, verticalAlignment = Alignment.Bottom) {
		wordText.forEachIndexed { offset, targetChar ->
			val index = startIndex + offset
			val typedChar = input.getOrNull(index)
			val charState = when {
				typedChar != null && typedChar.equals(targetChar, ignoreCase = true) -> CharMatchState.MATCHED
				typedChar != null -> CharMatchState.MISMATCH
				isActive && index == input.length -> CharMatchState.ACTIVE
				else -> CharMatchState.PENDING
			}
			AnimatedPhraseChar(char = targetChar, state = charState, isActive = isActive)
		}
	}
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun AnimatedPhraseChar(
	char: Char,
	state: CharMatchState,
	isActive: Boolean,
	modifier: Modifier = Modifier,
) {
	val spatialSpec = MaterialTheme.motionScheme.fastSpatialSpec<Float>()
	val colorSpec = MaterialTheme.motionScheme.fastEffectsSpec<Color>()
	val primaryColor = MaterialTheme.colorScheme.primary
	val textColor by animateColorAsState(
		targetValue = charTargetColor(state = state, isActive = isActive),
		animationSpec = colorSpec,
		label = "phraseCharColor",
	)
	val badgeColor = animateColorAsState(
		targetValue = if (state == CharMatchState.MISMATCH) MaterialTheme.colorScheme.errorContainer else Color.Transparent,
		animationSpec = colorSpec,
		label = "phraseCharBg",
	)
	val baseScale = animateFloatAsState(
		targetValue = if (state == CharMatchState.PENDING) PENDING_SCALE else 1f,
		animationSpec = spatialSpec,
		label = "phraseCharScale",
	)
	val liftDp = animateFloatAsState(
		targetValue = if (state == CharMatchState.MATCHED) MATCHED_LIFT_DP else 0f,
		animationSpec = spatialSpec,
		label = "phraseCharLift",
	)
	val caretAlpha = animateFloatAsState(
		targetValue = if (state == CharMatchState.ACTIVE) 1f else 0f,
		animationSpec = MaterialTheme.motionScheme.fastEffectsSpec(),
		label = "phraseCharCaret",
	)
	val popScale = remember { Animatable(1f) }
	LaunchedEffect(state) {
		try {
			if (state == CharMatchState.MATCHED) {
				popScale.snapTo(MATCHED_POP_SCALE)
				popScale.animateTo(1f, animationSpec = spatialSpec)
			}
		} finally {
			withContext(NonCancellable) { popScale.snapTo(1f) }
		}
	}

	Text(
		text = char.toString(),
		style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Medium),
		color = textColor,
		modifier = modifier
			.drawBehind {
				drawCharDecorations(badgeColor = badgeColor.value, caretColor = primaryColor, caretAlpha = caretAlpha.value)
			}
			.graphicsLayer {
				val combinedScale = baseScale.value * popScale.value
				scaleX = combinedScale
				scaleY = combinedScale
				translationY = liftDp.value.dp.toPx()
			},
	)
}

@ReadOnlyComposable
@Composable
private fun charTargetColor(
	state: CharMatchState,
	isActive: Boolean,
): Color = when (state) {
	CharMatchState.MATCHED -> MaterialTheme.colorScheme.primary
	CharMatchState.MISMATCH -> MaterialTheme.colorScheme.onErrorContainer
	CharMatchState.ACTIVE -> MaterialTheme.colorScheme.onSurface
	CharMatchState.PENDING -> MaterialTheme.colorScheme.onSurfaceVariant.copy(
		alpha = if (isActive) PENDING_ALPHA_ACTIVE else PENDING_ALPHA_IDLE,
	)
}

private fun DrawScope.drawCharDecorations(
	badgeColor: Color,
	caretColor: Color,
	caretAlpha: Float,
) {
	if (badgeColor.alpha > 0f) {
		val radius = CHAR_MISMATCH_RADIUS.toPx()
		drawRoundRect(color = badgeColor, cornerRadius = CornerRadius(x = radius, y = radius))
	}
	if (caretAlpha > CARET_VISIBLE_EPSILON) {
		val caretH = CARET_HEIGHT.toPx()
		drawRoundRect(
			color = caretColor.copy(alpha = caretAlpha),
			topLeft = Offset(x = 0f, y = size.height - caretH),
			size = Size(width = size.width, height = caretH),
			cornerRadius = CornerRadius(x = caretH / 2f, y = caretH / 2f),
		)
	}
}

private fun splitPhraseTokens(phrase: String): List<Pair<String, Int>> {
	val tokens = mutableListOf<Pair<String, Int>>()
	var index = 0
	while (index < phrase.length) {
		val start = index
		while (index < phrase.length && phrase[index] != ' ') {
			index++
		}
		while (index < phrase.length && phrase[index] == ' ') {
			index++
		}
		tokens.add(phrase.substring(startIndex = start, endIndex = index) to start)
	}
	return tokens
}
