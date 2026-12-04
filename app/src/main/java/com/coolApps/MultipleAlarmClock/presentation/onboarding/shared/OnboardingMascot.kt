package com.coolApps.MultipleAlarmClock.presentation.onboarding.shared

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.toShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

private const val SLEEPY_THRESHOLD = 0.35f
private const val AWAKE_THRESHOLD = 0.72f
private const val BASE_SCALE = 0.92f
private const val SCALE_SPAN = 0.10f
private const val EYE_X_OFFSET_RATIO = 0.17f
private const val EYE_Y_RATIO = 0.43f
private const val EYE_RADIUS_RATIO = 0.055f
private const val SLEEPY_ARC_SWEEP = 180f
private const val SMILE_START_ANGLE = 20f
private const val SMILE_SWEEP_ANGLE = 140f
private const val STROKE_WIDTH_RATIO = 0.045f
private const val MOUTH_Y_RATIO = 0.56f
private const val MOUTH_WIDTH_RATIO = 0.24f
private const val MOUTH_HEIGHT_RATIO = 0.14f
private const val SPARKLE_RATIO = 0.35f
private const val YAWN_HEIGHT_MULTIPLIER = 2.2f
private const val SMILE_Y_DIVISOR = 3f

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun OnboardingMascot(
	wakefulness: Float,
	modifier: Modifier = Modifier,
	size: Dp = 112.dp,
) {
	val clamped = wakefulness.coerceIn(minimumValue = 0f, maximumValue = 1f)
	val colorScheme = MaterialTheme.colorScheme
	val targetContainer = when {
		clamped < SLEEPY_THRESHOLD -> colorScheme.surfaceContainerHigh
		clamped < AWAKE_THRESHOLD -> colorScheme.tertiaryContainer
		else -> colorScheme.primaryContainer
	}
	val targetContent = when {
		clamped < SLEEPY_THRESHOLD -> colorScheme.onSurfaceVariant
		clamped < AWAKE_THRESHOLD -> colorScheme.onTertiaryContainer
		else -> colorScheme.onPrimaryContainer
	}
	val containerColor by animateColorAsState(
		targetValue = targetContainer,
		animationSpec = MaterialTheme.motionScheme.defaultEffectsSpec(),
		label = "mascotContainerColor",
	)
	val faceColor by animateColorAsState(
		targetValue = targetContent,
		animationSpec = MaterialTheme.motionScheme.defaultEffectsSpec(),
		label = "mascotFaceColor",
	)
	val animatedScale by animateFloatAsState(
		targetValue = BASE_SCALE + (SCALE_SPAN * clamped),
		animationSpec = MaterialTheme.motionScheme.defaultSpatialSpec(),
		label = "mascotScale",
	)
	val shape = when {
		clamped < SLEEPY_THRESHOLD -> MaterialShapes.Oval.toShape()
		clamped < AWAKE_THRESHOLD -> MaterialShapes.Cookie9Sided.toShape()
		else -> MaterialShapes.Sunny.toShape()
	}

	Surface(
		shape = shape,
		color = containerColor,
		modifier = modifier
			.size(size)
			.graphicsLayer {
				scaleX = animatedScale
				scaleY = animatedScale
			},
	) {
		Box(contentAlignment = Alignment.Center) {
			Canvas(modifier = Modifier.fillMaxSize()) {
				drawMascotFace(
					wakefulness = clamped,
					faceColor = faceColor,
					highlightColor = containerColor,
				)
			}
		}
	}
}

private fun DrawScope.drawMascotFace(
	wakefulness: Float,
	faceColor: Color,
	highlightColor: Color,
) {
	val strokeWidth = size.minDimension * STROKE_WIDTH_RATIO
	val centerX = size.width / 2f
	val eyeOffsetX = size.width * EYE_X_OFFSET_RATIO
	val eyeY = size.height * EYE_Y_RATIO
	val eyeRadius = size.minDimension * EYE_RADIUS_RATIO

	drawMascotEyes(
		wakefulness = wakefulness,
		geometry = MascotEyeGeometry(
			leftX = centerX - eyeOffsetX,
			rightX = centerX + eyeOffsetX,
			eyeY = eyeY,
			eyeRadius = eyeRadius,
			strokeWidth = strokeWidth,
		),
		faceColor = faceColor,
		highlightColor = highlightColor,
	)
	drawMascotMouth(
		wakefulness = wakefulness,
		centerX = centerX,
		strokeWidth = strokeWidth,
		faceColor = faceColor,
	)
}

private data class MascotEyeGeometry(
	val leftX: Float,
	val rightX: Float,
	val eyeY: Float,
	val eyeRadius: Float,
	val strokeWidth: Float,
)

private fun DrawScope.drawMascotEyes(
	wakefulness: Float,
	geometry: MascotEyeGeometry,
	faceColor: Color,
	highlightColor: Color,
) {
	val eyePositions = listOf(geometry.leftX, geometry.rightX)
	if (wakefulness < SLEEPY_THRESHOLD) {
		eyePositions.forEach { eyeX ->
			drawArc(
				color = faceColor,
				startAngle = 0f,
				sweepAngle = SLEEPY_ARC_SWEEP,
				useCenter = false,
				topLeft = Offset(x = eyeX - geometry.eyeRadius, y = geometry.eyeY - geometry.eyeRadius / 2f),
				size = Size(width = geometry.eyeRadius * 2f, height = geometry.eyeRadius),
				style = Stroke(width = geometry.strokeWidth, cap = StrokeCap.Round),
			)
		}
	} else {
		eyePositions.forEach { eyeX ->
			drawCircle(color = faceColor, radius = geometry.eyeRadius, center = Offset(x = eyeX, y = geometry.eyeY))
			if (wakefulness >= AWAKE_THRESHOLD) {
				drawCircle(
					color = highlightColor,
					radius = geometry.eyeRadius * SPARKLE_RATIO,
					center = Offset(
						x = eyeX - geometry.eyeRadius * SPARKLE_RATIO,
						y = geometry.eyeY - geometry.eyeRadius * SPARKLE_RATIO,
					),
				)
			}
		}
	}
}

private fun DrawScope.drawMascotMouth(
	wakefulness: Float,
	centerX: Float,
	strokeWidth: Float,
	faceColor: Color,
) {
	val mouthY = size.height * MOUTH_Y_RATIO
	val mouthWidth = size.width * MOUTH_WIDTH_RATIO
	val mouthHeight = size.height * MOUTH_HEIGHT_RATIO * (0.4f + wakefulness * 0.8f)

	if (wakefulness < SLEEPY_THRESHOLD) {
		drawOval(
			color = faceColor,
			topLeft = Offset(x = centerX - strokeWidth, y = mouthY),
			size = Size(width = strokeWidth * 2f, height = strokeWidth * YAWN_HEIGHT_MULTIPLIER),
		)
	} else {
		drawArc(
			color = faceColor,
			startAngle = SMILE_START_ANGLE,
			sweepAngle = SMILE_SWEEP_ANGLE,
			useCenter = false,
			topLeft = Offset(x = centerX - mouthWidth / 2f, y = mouthY - mouthHeight / SMILE_Y_DIVISOR),
			size = Size(width = mouthWidth, height = mouthHeight),
			style = Stroke(width = strokeWidth, cap = StrokeCap.Round),
		)
	}
}
