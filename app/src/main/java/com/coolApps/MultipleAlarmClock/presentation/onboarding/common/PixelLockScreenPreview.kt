package com.coolApps.MultipleAlarmClock.presentation.onboarding.common

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Alarm
import androidx.compose.material.icons.rounded.BatteryFull
import androidx.compose.material.icons.rounded.SignalCellularAlt
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme.colorScheme
import androidx.compose.material3.MaterialTheme.typography
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.coolApps.MultipleAlarmClock.R
import com.coolApps.MultipleAlarmClock.data.local.AlarmData
import kotlinx.coroutines.delay
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

private const val CYCLE_STEP_MS = 1_800L
private const val CARD_TRANSITION_MS = 280
private const val MILLIS_PER_MINUTE = 60_000L
private const val MAX_PREVIEW_RINGS = 6
private const val SLIDE_OFFSET_DIVISOR = 3

@Composable
fun PixelLockScreenPreview(
	alarmData: AlarmData?,
	title: String,
	subtitle: String,
	defaultAlarmMessage: String,
	modifier: Modifier = Modifier,
) {
	if (alarmData == null) {
		Box(
			modifier = modifier.fillMaxSize(),
			contentAlignment = Alignment.Center,
		) {
			CircularProgressIndicator()
		}
		return
	}

	val zoneId = remember { ZoneId.systemDefault() }
	val timeFormatter = remember { DateTimeFormatter.ofPattern("h:mm", Locale.getDefault()) }
	val fullTimeFormatter = remember { DateTimeFormatter.ofPattern("h:mm a", Locale.getDefault()) }
	val dateFormatter = remember { DateTimeFormatter.ofPattern("EEE, MMM d", Locale.getDefault()) }

	val allRingTimes = remember(alarmData) { buildAllRingTimes(alarmData) }
	val ringTimes = remember(allRingTimes) { allRingTimes.take(MAX_PREVIEW_RINGS) }
	val totalRingCount = allRingTimes.size
	var activeIndex by remember(alarmData) { mutableIntStateOf(0) }

	LaunchedEffect(ringTimes) {
		if (ringTimes.size <= 1) return@LaunchedEffect
		while (true) {
			delay(CYCLE_STEP_MS)
			activeIndex = (activeIndex + 1) % ringTimes.size
		}
	}

	val activeTimeMillis = ringTimes.getOrElse(activeIndex) { alarmData.startTime }
	val activeZoned = Instant.ofEpochMilli(activeTimeMillis).atZone(zoneId)
	val clockTime = activeZoned.format(timeFormatter)
	val fullTime = activeZoned.format(fullTimeFormatter)
	val dateLabel = activeZoned.format(dateFormatter)
	val message = alarmData.message.ifBlank { defaultAlarmMessage }

	Column(
		modifier = modifier
			.fillMaxSize()
			.verticalScroll(rememberScrollState())
			.padding(horizontal = 24.dp, vertical = 16.dp),
		horizontalAlignment = Alignment.CenterHorizontally,
		verticalArrangement = Arrangement.spacedBy(18.dp),
	) {
		PreviewHeading(title = title, subtitle = subtitle)
		PixelPhoneMockup(
			clockTime = clockTime,
			dateLabel = dateLabel,
			notificationTitle = message,
			notificationMeta = stringResource(
				R.string.onboarding_v4_preview_alarm_count,
				activeIndex + 1,
				totalRingCount,
			),
			notificationTime = fullTime,
		)
		ScheduleSummaryBanner(
			alarmData = alarmData,
			ringCount = totalRingCount,
			zoneId = zoneId,
			formatter = fullTimeFormatter,
		)
	}
}

@Composable
private fun PreviewHeading(
	title: String,
	subtitle: String,
) {
	Column(
		horizontalAlignment = Alignment.CenterHorizontally,
		verticalArrangement = Arrangement.spacedBy(6.dp),
	) {
		Text(
			text = title,
			style = typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
			color = colorScheme.onSurface,
			textAlign = TextAlign.Center,
		)
		Text(
			text = subtitle,
			style = typography.bodyMedium,
			color = colorScheme.onSurfaceVariant,
			textAlign = TextAlign.Center,
		)
	}
}

@Composable
private fun PixelPhoneMockup(
	clockTime: String,
	dateLabel: String,
	notificationTitle: String,
	notificationMeta: String,
	notificationTime: String,
) {
	Surface(
		shape = RoundedCornerShape(32.dp),
		color = colorScheme.surfaceContainerLowest,
		modifier = Modifier
			.widthIn(max = 280.dp)
			.fillMaxWidth()
			.border(
				width = 2.dp,
				color = colorScheme.outlineVariant,
				shape = RoundedCornerShape(32.dp),
			),
	) {
		Column(
			modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
			horizontalAlignment = Alignment.CenterHorizontally,
			verticalArrangement = Arrangement.spacedBy(14.dp),
		) {
			MockupStatusBar(timeLabel = clockTime)
			Text(
				text = dateLabel,
				style = typography.labelLarge,
				color = colorScheme.onSurfaceVariant,
			)
			Text(
				text = clockTime,
				style = typography.displayMedium.copy(fontWeight = FontWeight.Light),
				color = colorScheme.onSurface,
			)
			AnimatedContent(
				targetState = notificationTime to notificationMeta,
				transitionSpec = {
					(fadeIn(tween(CARD_TRANSITION_MS)) + slideInVertically { it / SLIDE_OFFSET_DIVISOR })
						.togetherWith(fadeOut(tween(CARD_TRANSITION_MS)) + slideOutVertically { -it / SLIDE_OFFSET_DIVISOR })
				},
				label = "lockScreenNotificationCycle",
			) { (timeLabel, countLabel) ->
				LockScreenAlarmNotificationCard(
					title = notificationTitle,
					meta = countLabel,
					timeLabel = timeLabel,
				)
			}
			Spacer(modifier = Modifier.height(6.dp))
			Box(
				modifier = Modifier
					.size(width = 72.dp, height = 4.dp)
					.clip(CircleShape)
					.background(colorScheme.outlineVariant),
			)
		}
	}
}

@Composable
private fun MockupStatusBar(timeLabel: String) {
	Row(
		modifier = Modifier.fillMaxWidth(),
		horizontalArrangement = Arrangement.SpaceBetween,
		verticalAlignment = Alignment.CenterVertically,
	) {
		Text(
			text = timeLabel,
			style = typography.labelSmall,
			color = colorScheme.onSurfaceVariant,
		)
		Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
			Icon(
				imageVector = Icons.Rounded.Wifi,
				contentDescription = null,
				tint = colorScheme.onSurfaceVariant,
				modifier = Modifier.size(14.dp),
			)
			Icon(
				imageVector = Icons.Rounded.SignalCellularAlt,
				contentDescription = null,
				tint = colorScheme.onSurfaceVariant,
				modifier = Modifier.size(14.dp),
			)
			Icon(
				imageVector = Icons.Rounded.BatteryFull,
				contentDescription = null,
				tint = colorScheme.onSurfaceVariant,
				modifier = Modifier.size(14.dp),
			)
		}
	}
}

@Composable
private fun LockScreenAlarmNotificationCard(
	title: String,
	meta: String,
	timeLabel: String,
) {
	Surface(
		shape = RoundedCornerShape(20.dp),
		color = colorScheme.primaryContainer,
		contentColor = colorScheme.onPrimaryContainer,
		modifier = Modifier.fillMaxWidth(),
	) {
		Row(
			modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
			verticalAlignment = Alignment.CenterVertically,
			horizontalArrangement = Arrangement.spacedBy(12.dp),
		) {
			Box(
				modifier = Modifier
					.size(34.dp)
					.clip(CircleShape)
					.background(colorScheme.primary),
				contentAlignment = Alignment.Center,
			) {
				Icon(
					imageVector = Icons.Rounded.Alarm,
					contentDescription = null,
					tint = colorScheme.onPrimary,
					modifier = Modifier.size(18.dp),
				)
			}
			Column(modifier = Modifier.weight(1f)) {
				Text(
					text = title,
					style = typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
					maxLines = 1,
					overflow = TextOverflow.Ellipsis,
				)
				Text(
					text = stringResource(R.string.onboarding_v4_preview_app_time, meta, timeLabel),
					style = typography.bodySmall,
					color = colorScheme.onPrimaryContainer,
					maxLines = 1,
				)
			}
		}
	}
}

@Composable
private fun ScheduleSummaryBanner(
	alarmData: AlarmData,
	ringCount: Int,
	zoneId: ZoneId,
	formatter: DateTimeFormatter,
) {
	val startText = Instant.ofEpochMilli(alarmData.startTime).atZone(zoneId).format(formatter)
	val endText = Instant.ofEpochMilli(alarmData.endTime).atZone(zoneId).format(formatter)

	Surface(
		shape = RoundedCornerShape(20.dp),
		color = colorScheme.surfaceContainerLow,
		modifier = Modifier.fillMaxWidth(),
	) {
		Column(
			modifier = Modifier.padding(horizontal = 18.dp, vertical = 14.dp),
			horizontalAlignment = Alignment.CenterHorizontally,
			verticalArrangement = Arrangement.spacedBy(4.dp),
		) {
			Text(
				text = "$startText → $endText",
				style = typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
				color = colorScheme.onSurface,
				textAlign = TextAlign.Center,
			)
			Text(
				text = stringResource(
					R.string.onboarding_v4_preview_every_min,
					alarmData.frequencyInMin,
					ringCount,
				),
				style = typography.bodySmall,
				color = colorScheme.onSurfaceVariant,
			)
		}
	}
}

private fun buildAllRingTimes(alarmData: AlarmData): List<Long> {
	val stepMillis = alarmData.frequencyInMin.coerceAtLeast(1L) * MILLIS_PER_MINUTE
	val result = mutableListOf<Long>()
	var current = alarmData.startTime
	while (current <= alarmData.endTime) {
		result.add(current)
		current += stepMillis
	}
	return result.ifEmpty { listOf(alarmData.startTime) }
}
