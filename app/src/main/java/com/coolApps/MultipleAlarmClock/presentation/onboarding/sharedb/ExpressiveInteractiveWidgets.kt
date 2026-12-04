package com.coolApps.MultipleAlarmClock.presentation.onboarding.sharedb

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay
import java.time.DayOfWeek
import java.time.format.TextStyle
import java.util.Locale
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

private const val HOLD_TICK_MS = 16L
private const val HOLD_STEP_INCREMENT = 0.025f
private const val HOLD_COMPLETE_VIBRATION_MS = 120L
private const val HOLD_COMPLETE_AMPLITUDE = 230
private const val SCALLOP_POINTS = 16
private const val SCALLOP_INNER_RATIO = 0.78f
private const val SCALLOP_OUTER_RATIO = 0.96f
private const val SOLI_AWAKE_ALPHA = 1f
private const val SOLI_SLEEPY_ALPHA = 0.65f
private const val EYE_OFFSET_X = 0.22f
private const val EYE_OFFSET_Y = 0.1f
private const val EYE_RADIUS_RATIO = 0.075f
private const val SLEEPY_EYE_HALF_W = 10f
private const val MOUTH_WIDTH_RATIO = 0.36f
private const val MOUTH_HEIGHT_RATIO = 0.22f
private const val SMILE_START_ANGLE = 15f
private const val SMILE_SWEEP_ANGLE = 150f

@Composable
internal fun HoldToArmPill(
	idleText: String,
	armedText: String,
	isArmed: Boolean,
	onArm: () -> Unit,
	modifier: Modifier = Modifier,
) {
	val context = LocalContext.current
	val haptic = LocalHapticFeedback.current
	val currentOnArm by rememberUpdatedState(onArm)
	var isPressing by remember { mutableStateOf(false) }
	var progress by remember { mutableFloatStateOf(if (isArmed) 1f else 0f) }

	fun completeHold() {
		triggerPulseVibration(context = context, durationMs = HOLD_COMPLETE_VIBRATION_MS, amplitude = HOLD_COMPLETE_AMPLITUDE)
		currentOnArm()
	}
	LaunchedEffect(isPressing, isArmed) {
		progress = runPillProgress(isArmed = isArmed, isPressing = isPressing, onStep = { next -> progress = next })
		if (!isArmed && progress >= 1f) completeHold()
	}
	Surface(
		shape = CircleShape,
		color = MaterialTheme.colorScheme.primaryContainer,
		modifier = modifier.fillMaxWidth().height(60.dp).pointerInput(isArmed) {
			if (isArmed) return@pointerInput
			detectTapGestures(
				onPress = { haptic.performHapticFeedback(HapticFeedbackType.LongPress); isPressing = true; tryAwaitRelease(); isPressing = false },
				onTap = { progress = 1f; completeHold() },
			)
		},
	) {
		HoldToArmPillContent(progress = progress, fillColor = MaterialTheme.colorScheme.primary, isArmed = isArmed, idleText = idleText, armedText = armedText)
	}
}

private suspend fun runPillProgress(isArmed: Boolean, isPressing: Boolean, onStep: (Float) -> Unit): Float {
	if (isArmed) return 1f
	if (!isPressing) return 0f
	var current = 0f
	while (current < 1f) {
		delay(HOLD_TICK_MS)
		current = (current + HOLD_STEP_INCREMENT).coerceAtMost(maximumValue = 1f)
		onStep(current)
	}
	return current
}

@Composable
private fun HoldToArmPillContent(progress: Float, fillColor: Color, isArmed: Boolean, idleText: String, armedText: String) {
	val textColor = if (progress > 0.5f) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onPrimaryContainer
	val label = if (isArmed) armedText else idleText
	Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
		Canvas(modifier = Modifier.fillMaxSize()) {
			val fillWidth = size.width * progress.coerceIn(minimumValue = 0f, maximumValue = 1f)
			if (fillWidth > 0f) drawRoundRect(fillColor, size = Size(width = fillWidth, height = size.height), cornerRadius = CornerRadius(x = size.height / 2f, y = size.height / 2f))
		}
		Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
			if (isArmed) Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = MaterialTheme.colorScheme.onPrimary)
			Text(text = label, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = textColor)
		}
	}
}

@Composable
internal fun WeekdayChipRow(selectedDays: Set<DayOfWeek>, onToggle: (DayOfWeek) -> Unit, modifier: Modifier = Modifier) {
	val locale = Locale.getDefault()
	Row(modifier = modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
		DayOfWeek.entries.forEach { day ->
			WeekdayChipItem(label = day.getDisplayName(TextStyle.NARROW, locale), isSelected = day in selectedDays, onClick = { onToggle(day) })
		}
	}
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun WeekdayChipItem(label: String, isSelected: Boolean, onClick: () -> Unit) {
	val haptic = LocalHapticFeedback.current
	val corner by animateDpAsState(if (isSelected) 22.dp else 12.dp, MaterialTheme.motionScheme.fastSpatialSpec(), label = "day_corner")
	val bg by animateColorAsState(if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceContainerHigh, label = "day_bg")
	val fg = if (isSelected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant
	Surface(
		onClick = { haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove); onClick() },
		shape = RoundedCornerShape(corner),
		color = bg,
		border = if (isSelected) null else BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
		modifier = Modifier.size(42.dp),
	) {
		Box(contentAlignment = Alignment.Center) {
			Text(text = label, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, color = fg)
		}
	}
}

@Composable
internal fun ScallopedSunBadge(
	modifier: Modifier = Modifier,
	size: Dp = 84.dp,
	color: Color = MaterialTheme.colorScheme.tertiaryContainer,
) {
	Canvas(modifier = modifier.size(size)) {
		val radius = this.size.minDimension / 2f
		val center = Offset(x = this.size.width / 2f, y = this.size.height / 2f)
		val path = Path()
		for (i in 0..<SCALLOP_POINTS) {
			val angle = (2.0 * PI * i / SCALLOP_POINTS).toFloat()
			val r = radius * if (i % 2 == 0) SCALLOP_OUTER_RATIO else SCALLOP_INNER_RATIO
			val x = center.x + r * cos(angle)
			val y = center.y + r * sin(angle)
			if (i == 0) path.moveTo(x = x, y = y) else path.lineTo(x = x, y = y)
		}
		path.close()
		drawPath(path = path, color = color)
	}
}

@Composable
internal fun SoliCompanionAvatar(
	isAwake: Boolean,
	modifier: Modifier = Modifier,
	size: Dp = 96.dp,
) {
	val bodyColor by animateColorAsState(
		targetValue = if (isAwake) {
			MaterialTheme.colorScheme.tertiaryContainer
		} else {
			MaterialTheme.colorScheme.secondaryContainer
		},
		label = "soli_body",
	)
	val faceColor = if (isAwake) {
		MaterialTheme.colorScheme.onTertiaryContainer
	} else {
		MaterialTheme.colorScheme.onSecondaryContainer
	}
	val alpha by animateFloatAsState(
		targetValue = if (isAwake) SOLI_AWAKE_ALPHA else SOLI_SLEEPY_ALPHA,
		label = "soli_alpha",
	)
	Box(modifier = modifier.size(size), contentAlignment = Alignment.Center) {
		ScallopedSunBadge(size = size, color = bodyColor.copy(alpha = alpha))
		Canvas(modifier = Modifier.size(size)) {
			val cx = this.size.width / 2f
			val cy = this.size.height / 2f
			val eyeDx = this.size.width * EYE_OFFSET_X
			val eyeY = cy - this.size.height * EYE_OFFSET_Y
			if (isAwake) {
				drawCircle(faceColor, radius = this.size.minDimension * EYE_RADIUS_RATIO, center = Offset(x = cx - eyeDx, y = eyeY))
				drawCircle(faceColor, radius = this.size.minDimension * EYE_RADIUS_RATIO, center = Offset(x = cx + eyeDx, y = eyeY))
			} else {
				val stroke = Stroke(width = 6f, cap = StrokeCap.Round)
				drawLine(color = faceColor, start = Offset(x = cx - eyeDx - SLEEPY_EYE_HALF_W, y = eyeY), end = Offset(x = cx - eyeDx + SLEEPY_EYE_HALF_W, y = eyeY), strokeWidth = stroke.width, cap = stroke.cap)
				drawLine(color = faceColor, start = Offset(x = cx + eyeDx - SLEEPY_EYE_HALF_W, y = eyeY), end = Offset(x = cx + eyeDx + SLEEPY_EYE_HALF_W, y = eyeY), strokeWidth = stroke.width, cap = stroke.cap)
			}
			val mouthW = this.size.width * MOUTH_WIDTH_RATIO
			val mouthH = this.size.height * MOUTH_HEIGHT_RATIO
			drawArc(
				color = faceColor,
				startAngle = SMILE_START_ANGLE,
				sweepAngle = SMILE_SWEEP_ANGLE,
				useCenter = false,
				topLeft = Offset(x = cx - mouthW / 2f, y = cy),
				size = Size(width = mouthW, height = mouthH),
				style = Stroke(width = 6f, cap = StrokeCap.Round),
			)
		}
	}
}
