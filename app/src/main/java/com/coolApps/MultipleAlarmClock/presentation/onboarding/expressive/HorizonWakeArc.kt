package com.coolApps.MultipleAlarmClock.presentation.onboarding.expressive

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.coolApps.MultipleAlarmClock.R
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

private const val ARC_START_DEG = 200f
private const val ARC_SWEEP_DEG = 140f
private const val MAX_VISIBLE_BEADS = 18
private const val SCALLOP_LOBES = 10
private const val SCALLOP_STEPS = 120
private const val SCALLOP_WAVE_DEPTH = 0.14f
private const val SCALLOP_BASE_RADIUS = 0.86f
private const val FULL_CIRCLE_RAD = (2.0 * PI).toFloat()
private const val DEG_TO_RAD = (PI / 180.0).toFloat()

@Composable
fun HorizonWakeArc(
	startMinutesOfDay: Int,
	endMinutesOfDay: Int,
	intervalMinutes: Long,
	modifier: Modifier = Modifier,
) {
	val safeInterval = intervalMinutes.coerceAtLeast(1L).toInt()
	val totalRings = ((endMinutesOfDay - startMinutesOfDay).coerceAtLeast(0) / safeInterval) + 1
	val beadCount = totalRings.coerceIn(minimumValue = 1, maximumValue = MAX_VISIBLE_BEADS)
	val primaryColor = MaterialTheme.colorScheme.primary
	val tertiaryColor = MaterialTheme.colorScheme.tertiary
	val trackColor = MaterialTheme.colorScheme.surfaceVariant
	val beadCoreColor = MaterialTheme.colorScheme.surface

	Column(
		modifier = modifier.fillMaxWidth(),
		horizontalAlignment = Alignment.CenterHorizontally,
	) {
		Box(
			modifier = Modifier
				.fillMaxWidth()
				.height(144.dp),
			contentAlignment = Alignment.BottomCenter,
		) {
			Canvas(
				modifier = Modifier
					.fillMaxWidth()
					.height(140.dp)
					.padding(horizontal = 24.dp),
			) {
				drawHorizonArc(
					beadCount = beadCount,
					trackColor = trackColor,
					primaryColor = primaryColor,
					tertiaryColor = tertiaryColor,
					beadCoreColor = beadCoreColor,
				)
			}
			HorizonArcBadge(
				totalRings = totalRings,
				intervalMinutes = intervalMinutes,
				sunColor = tertiaryColor,
			)
		}
		HorizonArcTimeLabels(
			startMinutesOfDay = startMinutesOfDay,
			endMinutesOfDay = endMinutesOfDay,
		)
	}
}

@Composable
private fun HorizonArcBadge(
	totalRings: Int,
	intervalMinutes: Long,
	sunColor: Color,
	modifier: Modifier = Modifier,
) {
	Column(
		horizontalAlignment = Alignment.CenterHorizontally,
		verticalArrangement = Arrangement.spacedBy(4.dp),
		modifier = modifier.padding(bottom = 8.dp),
	) {
		ScallopedSunBadge(size = 44.dp, color = sunColor)
		Text(
			text = stringResource(R.string.onb_b_arc_rings_badge, totalRings, intervalMinutes),
			style = MaterialTheme.typography.labelLarge,
			color = MaterialTheme.colorScheme.onSurface,
		)
	}
}

@Composable
private fun HorizonArcTimeLabels(
	startMinutesOfDay: Int,
	endMinutesOfDay: Int,
	modifier: Modifier = Modifier,
) {
	Row(
		modifier = modifier
			.fillMaxWidth()
			.padding(horizontal = 24.dp),
		horizontalArrangement = Arrangement.SpaceBetween,
	) {
		Text(
			text = formatMinutesOfDay(startMinutesOfDay),
			style = MaterialTheme.typography.labelMedium,
			color = MaterialTheme.colorScheme.onSurfaceVariant,
		)
		Text(
			text = formatMinutesOfDay(endMinutesOfDay),
			style = MaterialTheme.typography.labelMedium,
			color = MaterialTheme.colorScheme.onSurfaceVariant,
		)
	}
}

@Composable
fun ScallopedSunBadge(
	modifier: Modifier = Modifier,
	size: Dp = 48.dp,
	color: Color = MaterialTheme.colorScheme.tertiary,
	coreColor: Color = MaterialTheme.colorScheme.onTertiary,
) {
	Canvas(modifier = modifier.size(size)) {
		val cx = this.size.width / 2f
		val cy = this.size.height / 2f
		val maxRadius = minOf(a = cx, b = cy)
		val path = Path()
		for (step in 0..SCALLOP_STEPS) {
			val angle = (step.toFloat() / SCALLOP_STEPS) * FULL_CIRCLE_RAD
			val wave = cos(angle * SCALLOP_LOBES)
			val radius = maxRadius * (SCALLOP_BASE_RADIUS + SCALLOP_WAVE_DEPTH * wave)
			val x = cx + radius * cos(angle)
			val y = cy + radius * sin(angle)
			if (step == 0) path.moveTo(x, y) else path.lineTo(x, y)
		}
		path.close()
		drawPath(path = path, color = color)
		drawCircle(
			color = coreColor.copy(alpha = 0.25f),
			radius = maxRadius * 0.42f,
			center = Offset(x = cx, y = cy),
		)
	}
}

private fun DrawScope.drawHorizonArc(
	beadCount: Int,
	trackColor: Color,
	primaryColor: Color,
	tertiaryColor: Color,
	beadCoreColor: Color,
) {
	val arcDiameter = minOf(a = size.width, b = size.height * 1.8f)
	val left = (size.width - arcDiameter) / 2f
	val top = size.height - arcDiameter * 0.56f
	val arcSize = Size(width = arcDiameter, height = arcDiameter)
	val strokeWidth = 10.dp.toPx()

	drawArc(
		color = trackColor,
		startAngle = ARC_START_DEG,
		sweepAngle = ARC_SWEEP_DEG,
		useCenter = false,
		topLeft = Offset(x = left, y = top),
		size = arcSize,
		style = Stroke(width = strokeWidth, cap = StrokeCap.Round),
	)
	drawArc(
		brush = Brush.horizontalGradient(listOf(primaryColor, tertiaryColor)),
		startAngle = ARC_START_DEG,
		sweepAngle = ARC_SWEEP_DEG,
		useCenter = false,
		topLeft = Offset(x = left, y = top),
		size = arcSize,
		style = Stroke(width = strokeWidth, cap = StrokeCap.Round),
	)

	val radius = arcDiameter / 2f
	val centerX = left + radius
	val centerY = top + radius
	val beadRadius = 5.5.dp.toPx()
	val innerRadius = 2.5.dp.toPx()

	for (index in 0..<beadCount) {
		val fraction = if (beadCount == 1) 0.5f else index.toFloat() / (beadCount - 1)
		val angleRad = (ARC_START_DEG + ARC_SWEEP_DEG * fraction) * DEG_TO_RAD
		val beadCenter = Offset(
			x = centerX + radius * cos(angleRad),
			y = centerY + radius * sin(angleRad),
		)
		drawCircle(
			color = if (index == beadCount - 1) tertiaryColor else primaryColor,
			radius = beadRadius,
			center = beadCenter,
		)
		drawCircle(
			color = beadCoreColor,
			radius = innerRadius,
			center = beadCenter,
		)
	}
}
