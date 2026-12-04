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
		clamped < 0.35f -> MaterialShapes.Oval.toShape()
		clamped < 0.7f -> MaterialShapes.Cookie9Sided.toShape()
		else -> MaterialShapes.Sunny.toShape()
	}
	val containerColor by animateColorAsState(
		targetValue = when {
			clamped < 0.35f -> MaterialTheme.colorScheme.secondaryContainer
			clamped < 0.7f -> MaterialTheme.colorScheme.tertiaryContainer
			else -> MaterialTheme.colorScheme.primaryContainer
		},
		animationSpec = MaterialTheme.motionScheme.defaultEffectsSpec(),
		label = "mascot_color",
	)
	val eyeColor = MaterialTheme.colorScheme.onPrimaryContainer
	val scale by animateFloatAsState(
		targetValue = 0.92f + (clamped * 0.12f),
		animationSpec = MaterialTheme.motionScheme.fastSpatialSpec(),
		label = "mascot_scale",
	)
	val baseModifier = modifier
		.size(size)
		.scale(scale)
		.clip(shape)
		.background(containerColor)
	val clickableModifier = if (onClick != null) baseModifier.clickable(onClick = onClick) else baseModifier

	Box(modifier = clickableModifier, contentAlignment = Alignment.Center) {
		MascotFace(wakefulness = clamped, eyeColor = eyeColor, modifier = Modifier.size(size * FACE_SIZE_RATIO))
	}
}

@Composable
private fun MascotFace(
	wakefulness: Float,
	eyeColor: Color,
	modifier: Modifier = Modifier,
) {
	Canvas(modifier = modifier) {
		val leftEye = Offset(size.width * 0.3f, size.height * 0.42f)
		val rightEye = Offset(size.width * 0.7f, size.height * 0.42f)
		val eyeRadius = size.minDimension * 0.1f
		if (wakefulness < SLEEPY_THRESHOLD) {
			drawLine(eyeColor, Offset(leftEye.x - eyeRadius, leftEye.y), Offset(leftEye.x + eyeRadius, leftEye.y), strokeWidth = 7f, cap = StrokeCap.Round)
			drawLine(eyeColor, Offset(rightEye.x - eyeRadius, rightEye.y), Offset(rightEye.x + eyeRadius, rightEye.y), strokeWidth = 7f, cap = StrokeCap.Round)
		} else {
			drawCircle(color = eyeColor, radius = eyeRadius * (0.75f + wakefulness * 0.35f), center = leftEye)
			drawCircle(color = eyeColor, radius = eyeRadius * (0.75f + wakefulness * 0.35f), center = rightEye)
		}
		val mouthY = size.height * 0.7f
		val mouthHalf = size.width * (0.12f + wakefulness * 0.1f)
		drawLine(
			color = eyeColor,
			start = Offset(size.width * CENTER_RATIO - mouthHalf, mouthY),
			end = Offset(size.width * CENTER_RATIO + mouthHalf, mouthY),
			strokeWidth = 7f,
			cap = StrokeCap.Round,
		)
	}
}
