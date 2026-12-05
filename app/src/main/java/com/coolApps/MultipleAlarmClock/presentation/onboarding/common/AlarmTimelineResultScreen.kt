package com.coolApps.MultipleAlarmClock.presentation.onboarding.common

import android.view.HapticFeedbackConstants
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.outlined.Alarm
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme.colorScheme
import androidx.compose.material3.MaterialTheme.typography
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathMeasure
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.coolApps.MultipleAlarmClock.R
import com.coolApps.MultipleAlarmClock.data.local.AlarmData
import kotlinx.coroutines.delay
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

private const val MAX_VISIBLE_TIMELINE_ROWS = 6
private const val TIMELINE_ROW_STAGGER_MS = 85L
private const val CHECK_ANIM_MS = 450
private const val MILLIS_PER_MINUTE = 60_000L
private const val CHECK_START_X = 0.24f
private const val CHECK_START_Y = 0.52f
private const val CHECK_MID_X = 0.43f
private const val CHECK_MID_Y = 0.70f
private const val CHECK_END_X = 0.77f
private const val CHECK_END_Y = 0.34f

@Composable
fun AlarmTimelineResultScreen(
	alarmData: AlarmData?,
	modifier: Modifier = Modifier,
) {
	if (alarmData == null) {
		Box(
			modifier = modifier.fillMaxSize(),
			contentAlignment = Alignment.Center,
		) {
			CircularProgressIndicator()
		}
	} else {
		AlarmTimelineContent(
			alarmData = alarmData,
			modifier = modifier,
		)
	}
}

@Composable
private fun AlarmTimelineContent(
	alarmData: AlarmData,
	modifier: Modifier = Modifier,
) {
	val zoneId = remember { ZoneId.systemDefault() }
	val timeFormatter = remember { DateTimeFormatter.ofPattern("h:mm a", Locale.getDefault()) }
	val ringTimes = remember(alarmData) { computeAlarmRingTimes(alarmData) }
	var isExpanded by rememberSaveable { mutableStateOf(false) }
	val targetCount = if (isExpanded) ringTimes.size else ringTimes.size.coerceAtMost(MAX_VISIBLE_TIMELINE_ROWS)
	val visibleRows = rememberStaggeredRowCount(ringTimes = ringTimes, targetCount = targetCount)

	LazyColumn(
		modifier = modifier.fillMaxSize(),
		contentPadding = PaddingValues(horizontal = 24.dp, vertical = 16.dp),
		horizontalAlignment = Alignment.CenterHorizontally,
		verticalArrangement = Arrangement.spacedBy(12.dp),
	) {
		item(key = "header") { TimelineSuccessHeader() }
		item(key = "summary") {
			AlarmRangeSummaryCard(alarmData = alarmData, zoneId = zoneId, timeFormatter = timeFormatter)
		}
		item(key = "label") {
			Text(
				text = stringResource(R.string.onboarding_result_ring_on),
				style = typography.labelLarge,
				color = colorScheme.onSurfaceVariant,
				modifier = Modifier.fillMaxWidth().padding(top = 6.dp),
			)
		}
		itemsIndexed(
			items = ringTimes.take(targetCount),
			key = { index, millis -> "${index}_$millis" },
		) { index, millis ->
			AnimatedVisibility(visible = index < visibleRows, enter = fadeIn() + slideInVertically { it / 2 }) {
				TimelineRingRow(
					index = index,
					formattedTime = Instant.ofEpochMilli(millis).atZone(zoneId).format(timeFormatter),
				)
			}
		}
		if (ringTimes.size > MAX_VISIBLE_TIMELINE_ROWS) {
			item(key = "toggle") {
				TimelineExpandToggle(
					isExpanded = isExpanded,
					hiddenCount = ringTimes.size - MAX_VISIBLE_TIMELINE_ROWS,
					onToggle = { isExpanded = !isExpanded },
				)
			}
		}
	}
}

@Composable
private fun rememberStaggeredRowCount(ringTimes: List<Long>, targetCount: Int): Int {
	var visibleRows by remember(ringTimes) { mutableIntStateOf(0) }
	val view = LocalView.current
	LaunchedEffect(key1 = ringTimes, key2 = targetCount) {
		while (visibleRows < targetCount) {
			delay(TIMELINE_ROW_STAGGER_MS)
			visibleRows++
			view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
		}
	}
	return visibleRows
}

@Composable
private fun TimelineExpandToggle(
	isExpanded: Boolean,
	hiddenCount: Int,
	onToggle: () -> Unit,
) {
	TextButton(onClick = onToggle) {
		Text(
			text = if (isExpanded) {
				stringResource(R.string.onboarding_result_show_less)
			} else {
				stringResource(R.string.onboarding_result_show_more, hiddenCount)
			},
		)
	}
}

@Composable
private fun TimelineSuccessHeader() {
	Column(
		horizontalAlignment = Alignment.CenterHorizontally,
		verticalArrangement = Arrangement.spacedBy(10.dp),
		modifier = Modifier.padding(bottom = 6.dp),
	) {
		AnimatedCheckBadge()
		Text(
			text = stringResource(R.string.onboarding_result_title),
			style = typography.headlineMedium.copy(fontWeight = FontWeight.Bold),
			color = colorScheme.onSurface,
			textAlign = TextAlign.Center,
		)
		Text(
			text = stringResource(R.string.onboarding_result_subtitle),
			style = typography.bodyMedium,
			color = colorScheme.onSurfaceVariant,
			textAlign = TextAlign.Center,
		)
	}
}

@Composable
private fun AnimatedCheckBadge() {
	val progress = remember { Animatable(0f) }
	val checkColor = colorScheme.onPrimaryContainer

	LaunchedEffect(Unit) {
		progress.animateTo(
			targetValue = 1f,
			animationSpec = tween(durationMillis = CHECK_ANIM_MS, easing = FastOutSlowInEasing),
		)
	}

	Box(
		modifier = Modifier
			.size(64.dp)
			.clip(CircleShape)
			.background(colorScheme.primaryContainer),
		contentAlignment = Alignment.Center,
	) {
		Canvas(modifier = Modifier.size(40.dp)) {
			val fullPath = Path().apply {
				moveTo(x = size.width * CHECK_START_X, y = size.height * CHECK_START_Y)
				lineTo(x = size.width * CHECK_MID_X, y = size.height * CHECK_MID_Y)
				lineTo(x = size.width * CHECK_END_X, y = size.height * CHECK_END_Y)
			}
			val measure = PathMeasure().apply { setPath(fullPath, forceClosed = false) }
			val partial = Path()
			measure.getSegment(
				startDistance = 0f,
				stopDistance = measure.length * progress.value,
				destination = partial,
				startWithMoveTo = true,
			)
			drawPath(
				path = partial,
				color = checkColor,
				style = Stroke(
					width = 4.dp.toPx(),
					cap = StrokeCap.Round,
					join = StrokeJoin.Round,
				),
			)
		}
	}
}

@Composable
private fun AlarmRangeSummaryCard(
	alarmData: AlarmData,
	zoneId: ZoneId,
	timeFormatter: DateTimeFormatter,
) {
	val startText = remember(alarmData.startTime) {
		Instant.ofEpochMilli(alarmData.startTime).atZone(zoneId).format(timeFormatter)
	}
	val endText = remember(alarmData.endTime) {
		Instant.ofEpochMilli(alarmData.endTime).atZone(zoneId).format(timeFormatter)
	}

	Surface(
		shape = RoundedCornerShape(24.dp),
		color = colorScheme.surfaceContainerLow,
		modifier = Modifier.fillMaxWidth(),
	) {
		Column(
			modifier = Modifier.padding(horizontal = 20.dp, vertical = 18.dp),
			horizontalAlignment = Alignment.CenterHorizontally,
			verticalArrangement = Arrangement.spacedBy(8.dp),
		) {
			Row(
				verticalAlignment = Alignment.CenterVertically,
				horizontalArrangement = Arrangement.spacedBy(12.dp),
			) {
				Text(
					text = startText,
					style = typography.headlineSmall.copy(fontWeight = FontWeight.SemiBold),
					color = colorScheme.onSurface,
				)
				Icon(
					imageVector = Icons.AutoMirrored.Filled.ArrowForward,
					contentDescription = null,
					tint = colorScheme.primary,
					modifier = Modifier.size(20.dp),
				)
				Text(
					text = endText,
					style = typography.headlineSmall.copy(fontWeight = FontWeight.SemiBold),
					color = colorScheme.onSurface,
				)
			}
			Text(
				text = stringResource(R.string.onboarding_result_every_min, alarmData.frequencyInMin),
				style = typography.labelLarge,
				color = colorScheme.primary,
			)
		}
	}
}

@Composable
private fun TimelineRingRow(
	index: Int,
	formattedTime: String,
) {
	Surface(
		shape = RoundedCornerShape(16.dp),
		color = colorScheme.surfaceContainer,
		modifier = Modifier.fillMaxWidth(),
	) {
		Row(
			modifier = Modifier
				.fillMaxWidth()
				.padding(horizontal = 16.dp, vertical = 12.dp),
			verticalAlignment = Alignment.CenterVertically,
		) {
			Box(
				modifier = Modifier
					.size(28.dp)
					.clip(CircleShape)
					.background(colorScheme.primaryContainer),
				contentAlignment = Alignment.Center,
			) {
				Text(
					text = "${index + 1}",
					style = typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
					color = colorScheme.onPrimaryContainer,
				)
			}
			Spacer(modifier = Modifier.width(14.dp))
			Text(
				text = formattedTime,
				style = typography.titleMedium,
				color = colorScheme.onSurface,
				modifier = Modifier.weight(1f),
			)
			Icon(
				imageVector = Icons.Outlined.Alarm,
				contentDescription = null,
				tint = colorScheme.onSurfaceVariant,
				modifier = Modifier.size(18.dp),
			)
		}
	}
}

private fun computeAlarmRingTimes(alarmData: AlarmData): List<Long> {
	val stepMillis = alarmData.frequencyInMin.coerceAtLeast(1L) * MILLIS_PER_MINUTE
	val result = mutableListOf<Long>()
	var current = alarmData.startTime
	while (current <= alarmData.endTime) {
		result.add(current)
		current += stepMillis
	}
	return result.ifEmpty { listOf(alarmData.startTime) }
}
