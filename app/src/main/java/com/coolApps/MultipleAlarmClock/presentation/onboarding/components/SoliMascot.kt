package com.coolApps.MultipleAlarmClock.presentation.onboarding.components

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.coolApps.MultipleAlarmClock.R
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.pow
import kotlin.math.sin

private val SLEEPY_VIOLET = Color(0xFF7B68EE)
private val SLEEPY_INDIGO = Color(0xFF4C3F91)
private val AWAKE_GOLD = Color(0xFFFFB703)
private val AWAKE_CORAL = Color(0xFFFB8500)
private val FACE_INK = Color(0xFF1E1633)
private const val BREATH_DURATION_MS = 2_400
private const val OUTLINE_STEPS = 140
private const val SLEEPY_LOBES = 8
private const val STARBURST_RAYS = 12
private const val FULL_CIRCLE = (2.0 * PI).toFloat()
private const val AWAKE_EYES_THRESHOLD = 0.45f
private const val MOUTH_OFFSET_Y_RATIO = 0.1f

@Composable
fun SoliMascot(
	wakefulness: Float,
	modifier: Modifier = Modifier,
	size: Dp = 128.dp,
) {
	val clampedTarget = wakefulness.coerceIn(minimumValue = 0f, maximumValue = 1f)
	val animatedWake by animateFloatAsState(
		targetValue = clampedTarget,
		animationSpec = spring(
			dampingRatio = Spring.DampingRatioMediumBouncy,
			stiffness = Spring.StiffnessLow,
		),
		label = "soliWakefulness",
	)
	val infiniteTransition = rememberInfiniteTransition(label = "soliBreath")
	val breathScale by infiniteTransition.animateFloat(
		initialValue = 0.96f,
		targetValue = 1.04f,
		animationSpec = infiniteRepeatable(
			animation = tween(durationMillis = BREATH_DURATION_MS),
			repeatMode = RepeatMode.Reverse,
		),
		label = "soliBreathScale",
	)
	val description = stringResource(R.string.onb_b_soli_cd)

	Canvas(
		modifier = modifier
			.size(size)
			.semantics { contentDescription = description },
	) {
		val center = Offset(x = this.size.width / 2f, y = this.size.height / 2f)
		val baseRadius = (minOf(a = this.size.width, b = this.size.height) / 2f) * breathScale
		val topColor = lerp(start = SLEEPY_VIOLET, stop = AWAKE_GOLD, fraction = animatedWake)
		val bottomColor = lerp(start = SLEEPY_INDIGO, stop = AWAKE_CORAL, fraction = animatedWake)

		drawCircle(
			color = topColor.copy(alpha = 0.16f + 0.14f * animatedWake),
			radius = baseRadius * 0.98f,
			center = center,
		)
		drawSoliBody(
			center = center,
			maxRadius = baseRadius * 0.88f,
			wakefulness = animatedWake,
			brush = Brush.verticalGradient(listOf(topColor, bottomColor)),
		)
		drawSoliFace(
			center = center,
			radius = baseRadius * 0.45f,
			wakefulness = animatedWake,
		)
	}
}

private fun DrawScope.drawSoliBody(
	center: Offset,
	maxRadius: Float,
	wakefulness: Float,
	brush: Brush,
) {
	val path = Path()
	for (step in 0..OUTLINE_STEPS) {
		val angle = (step.toFloat() / OUTLINE_STEPS) * FULL_CIRCLE
		val sleepyWave = 0.84f + 0.09f * cos(angle * SLEEPY_LOBES)
		val starWave = 0.72f + 0.28f * abs(cos(angle * STARBURST_RAYS / 2f)).pow(2.4f)
		val factor = sleepyWave + (starWave - sleepyWave) * wakefulness
		val r = maxRadius * factor
		val x = center.x + r * cos(angle)
		val y = center.y + r * sin(angle)
		if (step == 0) path.moveTo(x, y) else path.lineTo(x, y)
	}
	path.close()
	drawPath(path = path, brush = brush)
}

private fun DrawScope.drawSoliFace(
	center: Offset,
	radius: Float,
	wakefulness: Float,
) {
	val eyeOffsetX = radius * 0.46f
	val eyeY = center.y - radius * 0.12f
	val strokeWidth = (radius * 0.12f).coerceAtLeast(2.dp.toPx())

	if (wakefulness < AWAKE_EYES_THRESHOLD) {
		val eyeSpan = radius * 0.34f
		val eyeSize = Size(width = eyeSpan, height = eyeSpan)
		drawArc(
			color = FACE_INK,
			startAngle = 15f,
			sweepAngle = 150f,
			useCenter = false,
			topLeft = Offset(x = center.x - eyeOffsetX - eyeSpan / 2f, y = eyeY - eyeSpan / 2f),
			size = eyeSize,
			style = Stroke(width = strokeWidth, cap = StrokeCap.Round),
		)
		drawArc(
			color = FACE_INK,
			startAngle = 15f,
			sweepAngle = 150f,
			useCenter = false,
			topLeft = Offset(x = center.x + eyeOffsetX - eyeSpan / 2f, y = eyeY - eyeSpan / 2f),
			size = eyeSize,
			style = Stroke(width = strokeWidth, cap = StrokeCap.Round),
		)
	} else {
		val openFactor = ((wakefulness - AWAKE_EYES_THRESHOLD) / (1f - AWAKE_EYES_THRESHOLD))
			.coerceIn(minimumValue = 0f, maximumValue = 1f)
		val eyeRadius = radius * (0.14f + 0.08f * openFactor)
		val leftEye = Offset(x = center.x - eyeOffsetX, y = eyeY)
		val rightEye = Offset(x = center.x + eyeOffsetX, y = eyeY)
		drawCircle(color = FACE_INK, radius = eyeRadius, center = leftEye)
		drawCircle(color = FACE_INK, radius = eyeRadius, center = rightEye)
		val gleamOffset = Offset(x = eyeRadius * 0.28f, y = -eyeRadius * 0.28f)
		drawCircle(color = Color.White, radius = eyeRadius * 0.32f, center = leftEye + gleamOffset)
		drawCircle(color = Color.White, radius = eyeRadius * 0.32f, center = rightEye + gleamOffset)
	}

	val mouthWidth = radius * (0.28f + 0.38f * wakefulness)
	val mouthHeight = radius * (0.12f + 0.26f * wakefulness)
	drawArc(
		color = FACE_INK,
		startAngle = 20f,
		sweepAngle = 140f,
		useCenter = false,
		topLeft = Offset(x = center.x - mouthWidth / 2f, y = center.y + radius * MOUTH_OFFSET_Y_RATIO),
		size = Size(width = mouthWidth, height = mouthHeight),
		style = Stroke(width = strokeWidth, cap = StrokeCap.Round),
	)
}
