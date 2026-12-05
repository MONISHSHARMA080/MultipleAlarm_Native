package com.coolApps.MultipleAlarmClock.presentation.onboarding.v4.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Alarm
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme.colorScheme
import androidx.compose.material3.MaterialTheme.typography
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.coolApps.MultipleAlarmClock.R
import kotlinx.coroutines.delay
import java.time.Instant
import kotlin.time.Duration.Companion.milliseconds

private const val NOTIFICATION_START_DELAY_MS = 120L
private const val PULSE_INITIAL_VALUE = 0.01f
private const val PULSE_DURATION_MS = 650
private const val BELL_SHAKE_REPEATS = 4
private const val BELL_SHAKE_ANGLE_DEG = 14f
private const val BELL_SHAKE_DURATION_MS = 55
private const val BELL_SETTLE_DURATION_MS = 70
private const val ENTER_SCALE_BASE = 0.92f
private const val ENTER_SCALE_DELTA = 0.08f
private const val ENTER_TRANSLATION_Y_DP = -16f
private const val SWIPE_ROTATION_DEG = 5.5f
private const val SWIPE_EXIT_THRESHOLD = 0.25f
private const val SWIPE_EXIT_RANGE = 0.7f
private const val PULSE_RING_MAX_ALPHA = 0.35f
private const val PULSE_RING_SCALE_DELTA = 0.55f
private const val ICON_BG_ALPHA = 0.16f
private const val APP_TIME_ALPHA = 0.78f
private const val ALARM_COUNT_ALPHA = 0.72f
private const val STOP_PRESS_SCALE_DELTA = 0.12f

internal data class LockScreenMotionState(
	val enterProgress: () -> Float,
	val stopPress: () -> Float,
	val swipeX: () -> Float,
)

@Composable
internal fun PixelSingleNotificationSlot(
	content: LockScreenPreviewContentState,
	motion: LockScreenMotionState,
	formatters: LockScreenTimeFormatters,
	modifier: Modifier = Modifier,
) {
	val triggerTime = content.alarmTimes.getOrNull(content.activeIndex)

	Box(
		modifier = modifier
			.fillMaxWidth()
			.height(74.dp),
		contentAlignment = Alignment.TopCenter,
	) {
		if (content.isNotificationVisible && triggerTime != null) {
			val timeText = remember(triggerTime, formatters.fullTimeFormatter, formatters.zoneId) {
				Instant.ofEpochMilli(triggerTime).atZone(formatters.zoneId).format(formatters.fullTimeFormatter)
			}
			ActiveAlarmNotificationCard(
				content = content,
				motion = motion,
				formattedTime = timeText,
			)
		}
	}
}

@Composable
private fun ActiveAlarmNotificationCard(
	content: LockScreenPreviewContentState,
	motion: LockScreenMotionState,
	formattedTime: String,
) {
	val bellRotation = remember { Animatable(0f) }
	val pulse = remember { Animatable(0f) }

	LaunchedEffect(content.notificationTriggerId) {
		delay(NOTIFICATION_START_DELAY_MS.milliseconds)
		pulse.snapTo(PULSE_INITIAL_VALUE)
		pulse.animateTo(1f, tween(durationMillis = PULSE_DURATION_MS, easing = LinearOutSlowInEasing))
		pulse.snapTo(0f)
	}

	LaunchedEffect(content.notificationTriggerId) {
		delay(NOTIFICATION_START_DELAY_MS.milliseconds)
		repeat(BELL_SHAKE_REPEATS) {
			bellRotation.animateTo(BELL_SHAKE_ANGLE_DEG, tween(durationMillis = BELL_SHAKE_DURATION_MS))
			bellRotation.animateTo(-BELL_SHAKE_ANGLE_DEG, tween(durationMillis = BELL_SHAKE_DURATION_MS))
		}
		bellRotation.animateTo(0f, tween(durationMillis = BELL_SETTLE_DURATION_MS))
	}

	Surface(
		shape = RoundedCornerShape(18.dp),
		color = colorScheme.primaryContainer,
		modifier = Modifier.fillMaxWidth().notificationCardMotion(motion),
	) {
		Row(
			modifier = Modifier.padding(horizontal = 10.dp, vertical = 9.dp),
			verticalAlignment = Alignment.CenterVertically,
			horizontalArrangement = Arrangement.spacedBy(8.dp),
		) {
			NotificationBellBadge(
				pulse = pulse.value,
				bellRotation = bellRotation.value,
			)
			NotificationMessageColumn(
				formattedTime = formattedTime,
				alarmMessage = content.alarmMessage,
				alarmNumber = content.activeIndex + 1,
				totalAlarms = content.alarmTimes.size,
				modifier = Modifier.weight(1f),
			)
			NotificationStopChip(stopPress = motion.stopPress)
		}
	}
}

private fun Modifier.notificationCardMotion(motion: LockScreenMotionState): Modifier =
	graphicsLayer {
		val enter = motion.enterProgress()
		val sx = motion.swipeX()
		val enterScale = ENTER_SCALE_BASE + ENTER_SCALE_DELTA * enter
		scaleX = enterScale
		scaleY = enterScale
		translationY = (1f - enter) * ENTER_TRANSLATION_Y_DP.dp.toPx()
		translationX = sx * size.width
		rotationZ = sx * SWIPE_ROTATION_DEG
		val enterAlpha = enter.coerceIn(minimumValue = 0f, maximumValue = 1f)
		val exitAlpha = 1f - ((sx - SWIPE_EXIT_THRESHOLD) / SWIPE_EXIT_RANGE)
			.coerceIn(minimumValue = 0f, maximumValue = 1f)
		alpha = enterAlpha * exitAlpha
	}

@Composable
private fun NotificationBellBadge(
	pulse: Float,
	bellRotation: Float,
) {
	val ringColor = colorScheme.onPrimaryContainer
	Box(
		modifier = Modifier
			.size(28.dp)
			.drawBehind {
				if (pulse > 0f) {
					drawCircle(
						color = ringColor.copy(alpha = PULSE_RING_MAX_ALPHA * (1f - pulse)),
						radius = size.minDimension / 2f * (1f + PULSE_RING_SCALE_DELTA * pulse),
						style = Stroke(width = 1.5.dp.toPx()),
					)
				}
			}
			.clip(CircleShape)
			.background(colorScheme.primary.copy(alpha = ICON_BG_ALPHA)),
		contentAlignment = Alignment.Center,
	) {
		Icon(
			imageVector = Icons.Rounded.Alarm,
			contentDescription = null,
			tint = colorScheme.onPrimaryContainer,
			modifier = Modifier
				.size(16.dp)
				.graphicsLayer { rotationZ = bellRotation },
		)
	}
}

@Composable
private fun NotificationMessageColumn(
	formattedTime: String,
	alarmMessage: String,
	alarmNumber: Int,
	totalAlarms: Int,
	modifier: Modifier = Modifier,
) {
	Column(
		modifier = modifier,
		verticalArrangement = Arrangement.spacedBy(1.dp),
	) {
		Text(
			text = stringResource(
				R.string.onboarding_v4_preview_app_time,
				stringResource(R.string.app_name),
				formattedTime,
			),
			style = typography.labelSmall.copy(
				fontSize = 9.5.sp,
				fontFeatureSettings = "tnum",
			),
			color = colorScheme.onPrimaryContainer.copy(alpha = APP_TIME_ALPHA),
			maxLines = 1,
			overflow = TextOverflow.Ellipsis,
		)
		Text(
			text = alarmMessage,
			style = typography.labelMedium.copy(
				fontSize = 11.5.sp,
				fontWeight = FontWeight.Bold,
			),
			color = colorScheme.onPrimaryContainer,
			maxLines = 1,
			overflow = TextOverflow.Ellipsis,
		)
		Text(
			text = stringResource(
				R.string.onboarding_v4_preview_alarm_count,
				alarmNumber,
				totalAlarms,
			),
			style = typography.labelSmall.copy(
				fontSize = 9.sp,
				fontFeatureSettings = "tnum",
			),
			color = colorScheme.onPrimaryContainer.copy(alpha = ALARM_COUNT_ALPHA),
			maxLines = 1,
		)
	}
}

@Composable
private fun NotificationStopChip(stopPress: () -> Float) {
	val press = stopPress()
	Surface(
		shape = CircleShape,
		color = lerp(start = colorScheme.secondaryContainer, stop = colorScheme.primary, fraction = press),
		modifier = Modifier.graphicsLayer {
			val scale = 1f - STOP_PRESS_SCALE_DELTA * press
			scaleX = scale
			scaleY = scale
		},
	) {
		Text(
			text = stringResource(R.string.paywall_demo_stop),
			style = typography.labelSmall.copy(
				fontSize = 9.5.sp,
				fontWeight = FontWeight.Bold,
			),
			color = lerp(start = colorScheme.onSecondaryContainer, stop = colorScheme.onPrimary, fraction = press),
			modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
		)
	}
}
