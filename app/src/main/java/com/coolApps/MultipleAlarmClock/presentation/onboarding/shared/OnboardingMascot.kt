package com.coolApps.MultipleAlarmClock.presentation.onboarding.shared

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.toShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

private const val FACE_SIZE_RATIO = 0.56f
private const val SLEEPY_THRESHOLD = 0.35f
private const val MID_WAKE_THRESHOLD = 0.7f
private const val CENTER_RATIO = 0.5f
private const val SCALE_BASE = 0.94f
private const val SCALE_DELTA = 0.08f
private const val EYE_LEFT_X_RATIO = 0.3f
private const val EYE_RIGHT_X_RATIO = 0.7f
private const val EYE_Y_RATIO = 0.42f
private const val EYE_RADIUS_RATIO = 0.1f
private const val EYE_OPEN_BASE = 0.75f
private const val EYE_OPEN_DELTA = 0.35f
private const val MOUTH_Y_RATIO = 0.72f
private const val MOUTH_HALF_RATIO = 0.2f
private const val STROKE_WIDTH_PX = 7f

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun OnboardingMascot(
	wakefulness: Float,
	modifier: Modifier = Modifier,
	size: Dp = 116.dp,
	onClick: (() -> Unit)? = null,
) {
	val clamped = wakefulness.coerceIn(minimumValue = 0f, maximumValue = 1f)
	val shape = when {
		clamped < SLEEPY_THRESHOLD -> MaterialShapes.Oval.toShape()
		clamped < MID_WAKE_THRESHOLD -> MaterialShapes.Cookie9Sided.toShape()
		else -> MaterialShapes.Sunny.toShape()
	}
	val containerColor by animateColorAsState(
		targetValue = when {
			clamped < SLEEPY_THRESHOLD -> MaterialTheme.colorScheme.secondaryContainer
			clamped < MID_WAKE_THRESHOLD -> MaterialTheme.colorScheme.primaryContainer
			else -> MaterialTheme.colorScheme.tertiaryContainer
		},
		label = "mascot_color",
	)
	val eyeColor = when {
		clamped < SLEEPY_THRESHOLD -> MaterialTheme.colorScheme.onSecondaryContainer
		clamped < MID_WAKE_THRESHOLD -> MaterialTheme.colorScheme.onPrimaryContainer
		else -> MaterialTheme.colorScheme.onTertiaryContainer
	}
	val scale by animateFloatAsState(
		targetValue = SCALE_BASE + clamped * SCALE_DELTA,
		label = "mascot_scale",
	)
	val baseModifier = modifier
		.size(size)
		.scale(scale)
		.clip(shape)
		.background(containerColor)
	val interactiveModifier = if (onClick != null) baseModifier.clickable(onClick = onClick) else baseModifier
	Box(modifier = interactiveModifier, contentAlignment = Alignment.Center) {
		MascotFace(
			wakefulness = clamped,
			eyeColor = eyeColor,
			modifier = Modifier.size(size * FACE_SIZE_RATIO),
		)
	}
}

@Composable
private fun MascotFace(
	wakefulness: Float,
	eyeColor: Color,
	modifier: Modifier = Modifier,
) {
	Canvas(modifier = modifier) {
		val eyeRadius = size.minDimension * EYE_RADIUS_RATIO
		val leftEye = Offset(x = size.width * EYE_LEFT_X_RATIO, y = size.height * EYE_Y_RATIO)
		val rightEye = Offset(x = size.width * EYE_RIGHT_X_RATIO, y = size.height * EYE_Y_RATIO)
		if (wakefulness < SLEEPY_THRESHOLD) {
			drawLine(
				color = eyeColor,
				start = Offset(x = leftEye.x - eyeRadius, y = leftEye.y),
				end = Offset(x = leftEye.x + eyeRadius, y = leftEye.y),
				strokeWidth = STROKE_WIDTH_PX,
				cap = StrokeCap.Round,
			)
			drawLine(
				color = eyeColor,
				start = Offset(x = rightEye.x - eyeRadius, y = rightEye.y),
				end = Offset(x = rightEye.x + eyeRadius, y = rightEye.y),
				strokeWidth = STROKE_WIDTH_PX,
				cap = StrokeCap.Round,
			)
		} else {
			val openRadius = eyeRadius * (EYE_OPEN_BASE + wakefulness * EYE_OPEN_DELTA)
			drawCircle(color = eyeColor, radius = openRadius, center = leftEye)
			drawCircle(color = eyeColor, radius = openRadius, center = rightEye)
		}
		val mouthY = size.height * MOUTH_Y_RATIO
		val mouthHalf = size.width * MOUTH_HALF_RATIO
		drawLine(
			color = eyeColor,
			start = Offset(x = size.width * CENTER_RATIO - mouthHalf, y = mouthY),
			end = Offset(x = size.width * CENTER_RATIO + mouthHalf, y = mouthY),
			strokeWidth = STROKE_WIDTH_PX,
			cap = StrokeCap.Round,
		)
	}
}
