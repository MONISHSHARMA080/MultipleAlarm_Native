package com.coolApps.MultipleAlarmClock.presentation.onboarding.v4.components

import android.view.HapticFeedbackConstants
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.outlined.Alarm
import androidx.compose.material3.CircularWavyProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearWavyProgressIndicator
import androidx.compose.material3.MaterialTheme.colorScheme
import androidx.compose.material3.MaterialTheme.motionScheme
import androidx.compose.material3.MaterialTheme.shapes
import androidx.compose.material3.MaterialTheme.typography
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalLocale
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.coolApps.MultipleAlarmClock.R
import com.coolApps.MultipleAlarmClock.data.local.AlarmData
import com.coolApps.MultipleAlarmClock.presentation.onboarding.ButtonState
import com.coolApps.MultipleAlarmClock.presentation.onboarding.v4.OnboardingPersonalization
import kotlinx.coroutines.delay
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import kotlin.time.Duration.Companion.milliseconds

private const val LAST_ALARM_DELAY_MS = 1700L
private const val ALARM_DELAY_MS = 1150L
private const val STOP_PRESS_DURATION_MS = 110
private const val STOP_HOLD_DELAY_MS = 60L
private const val SWIPE_ANTICIPATION_X = -0.035f
private const val SWIPE_ANTICIPATION_DURATION_MS = 80
private const val SWIPE_DISMISS_X = 1.25f
private const val SWIPE_DISMISS_DURATION_MS = 340
private const val SWIPE_EASING_A = 0.45f
private const val SWIPE_EASING_D = 0.6f
private const val HIDE_DELAY_MS = 140L
private const val NEXT_ALARM_DELAY_MS = 260L
private const val COMPACT_MOCKUP_WIDTH_FRACTION = 0.86f

internal data class LockScreenTimeFormatters(
	val zoneId: ZoneId,
	val timeFormatter: DateTimeFormatter,
	val amPmFormatter: DateTimeFormatter,
	val fullTimeFormatter: DateTimeFormatter,
)

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun PixelLockScreenPreviewScreen(
	alarmData: AlarmData?,
	alarmTimes: List<Long>,
	personalization: OnboardingPersonalization,
	onButtonStateChange: (ButtonState) -> Unit,
	modifier: Modifier = Modifier,
) {
	val view = LocalView.current
	val currentOnButtonStateChange by rememberUpdatedState(onButtonStateChange)

	LaunchedEffect(alarmData != null) {
		if (alarmData != null) {
			currentOnButtonStateChange(ButtonState.Enabled)
			view.performHapticFeedback(HapticFeedbackConstants.CONFIRM)
		} else {
			currentOnButtonStateChange(ButtonState.Hidden)
		}
	}

	if (alarmData == null) {
		Box(
			modifier = modifier.fillMaxSize(),
			contentAlignment = Alignment.Center,
		) {
			CircularWavyProgressIndicator()
		}
		return
	}

	PixelLockScreenPreviewLoaded(
		alarmData = alarmData,
		alarmTimes = alarmTimes,
		personalization = personalization,
		modifier = modifier,
	)
}

@Composable
private fun PixelLockScreenPreviewLoaded(
	alarmData: AlarmData,
	alarmTimes: List<Long>,
	personalization: OnboardingPersonalization,
	modifier: Modifier = Modifier,
) {
	val effectiveAlarmTimes = remember(alarmTimes, alarmData.startTime) {
		alarmTimes.ifEmpty { listOf(alarmData.startTime) }
	}
	val locale = LocalLocale.current.platformLocale
	val formatters = remember(locale) {
		LockScreenTimeFormatters(
			zoneId = ZoneId.systemDefault(),
			timeFormatter = DateTimeFormatter.ofPattern("h:mm", locale),
			amPmFormatter = DateTimeFormatter.ofPattern("a", locale),
			fullTimeFormatter = DateTimeFormatter.ofPattern("h:mm a", locale),
		)
	}
	val dateFormatter = remember(locale) { DateTimeFormatter.ofPattern("EEE, MMM d", locale) }
	val startFormatted = remember(alarmData.startTime, formatters) {
		Instant.ofEpochMilli(alarmData.startTime).atZone(formatters.zoneId).format(formatters.fullTimeFormatter)
	}
	val endFormatted = remember(alarmData.endTime, formatters) {
		Instant.ofEpochMilli(alarmData.endTime).atZone(formatters.zoneId).format(formatters.fullTimeFormatter)
	}
	val lockScreenDate = remember(alarmData.startTime, dateFormatter, formatters.zoneId) {
		Instant.ofEpochMilli(alarmData.startTime).atZone(formatters.zoneId).format(dateFormatter)
	}
	val defaultMessage = stringResource(personalization.defaultAlarmMessageRes)
	val (content, motion) = rememberLockScreenPreviewState(
		effectiveAlarmTimes = effectiveAlarmTimes,
		lockScreenDate = lockScreenDate,
		alarmMessage = alarmData.message.ifBlank { defaultMessage },
	)

	BoxWithConstraints(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
		val scheduleRange = startFormatted to endFormatted
		if (maxWidth >= 600.dp || maxWidth > maxHeight) {
			WidePreviewLayout(personalization, alarmData.frequencyInMin, scheduleRange, content, motion, formatters)
		} else {
			CompactPreviewLayout(personalization, alarmData.frequencyInMin, scheduleRange, content, motion, formatters)
		}
	}
}


@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun rememberLockScreenPreviewState(
	effectiveAlarmTimes: List<Long>,
	lockScreenDate: String,
	alarmMessage: String,
): Pair<LockScreenPreviewContentState, LockScreenMotionState> {
	var activeIndex by remember(effectiveAlarmTimes) { mutableIntStateOf(0) }
	var isNotificationVisible by remember(effectiveAlarmTimes) { mutableStateOf(true) }
	var notificationTriggerId by remember(effectiveAlarmTimes) { mutableIntStateOf(0) }
	val enterProgress = remember { Animatable(1f) }
	val stopPress = remember { Animatable(0f) }
	val swipeX = remember { Animatable(0f) }
	val enterSpatialSpec = motionScheme.defaultSpatialSpec<Float>()

	LaunchedEffect(effectiveAlarmTimes) {
		activeIndex = 0
		stopPress.snapTo(0f)
		swipeX.snapTo(0f)
		enterProgress.snapTo(1f)
		isNotificationVisible = true
		notificationTriggerId++
		if (effectiveAlarmTimes.size <= 1) return@LaunchedEffect
		while (true) {
			animateDismissStep(
				isLast = activeIndex == effectiveAlarmTimes.lastIndex,
				stopPress = stopPress,
				swipeX = swipeX,
			)
			isNotificationVisible = false
			delay(HIDE_DELAY_MS.milliseconds)
			activeIndex = (activeIndex + 1) % effectiveAlarmTimes.size
			delay(NEXT_ALARM_DELAY_MS.milliseconds)
			stopPress.snapTo(0f)
			swipeX.snapTo(0f)
			enterProgress.snapTo(0f)
			isNotificationVisible = true
			notificationTriggerId++
			enterProgress.animateTo(1f, enterSpatialSpec)
		}
	}

	val safeIndex = activeIndex.coerceIn(minimumValue = 0, maximumValue = effectiveAlarmTimes.lastIndex.coerceAtLeast(0))
	val content = LockScreenPreviewContentState(
		alarmTimes = effectiveAlarmTimes,
		activeIndex = safeIndex,
		isNotificationVisible = isNotificationVisible,
		notificationTriggerId = notificationTriggerId,
		lockScreenDate = lockScreenDate,
		alarmMessage = alarmMessage,
	)
	val motion = remember(enterProgress, stopPress, swipeX) {
		LockScreenMotionState(
			enterProgress = { enterProgress.value },
			stopPress = { stopPress.value },
			swipeX = { swipeX.value },
		)
	}
	return content to motion
}

private suspend fun animateDismissStep(
	isLast: Boolean,
	stopPress: Animatable<Float, *>,
	swipeX: Animatable<Float, *>,
) {
	delay(if (isLast) LAST_ALARM_DELAY_MS.milliseconds else ALARM_DELAY_MS.milliseconds)
	stopPress.animateTo(1f, tween(durationMillis = STOP_PRESS_DURATION_MS))
	delay(STOP_HOLD_DELAY_MS.milliseconds)
	swipeX.animateTo(
		SWIPE_ANTICIPATION_X,
		tween(durationMillis = SWIPE_ANTICIPATION_DURATION_MS, easing = FastOutSlowInEasing),
	)
	swipeX.animateTo(
		SWIPE_DISMISS_X,
		tween(
			durationMillis = SWIPE_DISMISS_DURATION_MS,
			easing = CubicBezierEasing(a = SWIPE_EASING_A, b = 0f, c = 1f, d = SWIPE_EASING_D),
		),
	)
}

@Composable
private fun WidePreviewLayout(
	personalization: OnboardingPersonalization,
	frequencyInMin: Long,
	scheduleRange: Pair<String, String>,
	content: LockScreenPreviewContentState,
	motion: LockScreenMotionState,
	formatters: LockScreenTimeFormatters,
) {
	Row(
		modifier = Modifier
			.widthIn(max = 920.dp)
			.fillMaxSize()
			.padding(horizontal = 24.dp)
			.padding(top = 12.dp, bottom = 128.dp),
		horizontalArrangement = Arrangement.spacedBy(28.dp, Alignment.CenterHorizontally),
		verticalAlignment = Alignment.CenterVertically,
	) {
		Column(
			modifier = Modifier.weight(1f),
			horizontalAlignment = Alignment.Start,
		) {
			Text(
				text = stringResource(personalization.lockScreenTitleRes),
				style = typography.headlineMedium.copy(fontWeight = FontWeight.ExtraBold),
				color = colorScheme.onBackground,
			)
			Spacer(modifier = Modifier.height(8.dp))
			Text(
				text = stringResource(personalization.lockScreenSubtitleRes, frequencyInMin),
				style = typography.bodyLarge,
				color = colorScheme.onSurfaceVariant,
			)
			Spacer(modifier = Modifier.height(20.dp))
			WideScheduleSummaryCard(
				startFormatted = scheduleRange.first,
				endFormatted = scheduleRange.second,
				frequencyInMin = frequencyInMin,
				activeNumber = content.activeIndex + 1,
				totalCount = content.alarmTimes.size,
			)
		}

		BoxWithConstraints(
			modifier = Modifier
				.weight(1f)
				.fillMaxHeight(),
			contentAlignment = Alignment.Center,
		) {
			AdaptivePixel10ProMockup(
				maxAvailableWidth = maxWidth,
				maxAvailableHeight = maxHeight,
				content = content,
				motion = motion,
				formatters = formatters,
			)
		}
	}
}

@Composable
private fun CompactPreviewLayout(
	personalization: OnboardingPersonalization,
	frequencyInMin: Long,
	scheduleRange: Pair<String, String>,
	content: LockScreenPreviewContentState,
	motion: LockScreenMotionState,
	formatters: LockScreenTimeFormatters,
) {
	Column(
		modifier = Modifier
			.fillMaxSize()
			.padding(horizontal = 24.dp)
			.padding(top = 8.dp, bottom = 128.dp),
		horizontalAlignment = Alignment.CenterHorizontally,
	) {
		Text(
			text = stringResource(personalization.lockScreenTitleRes),
			style = typography.headlineSmall.copy(fontWeight = FontWeight.ExtraBold),
			color = colorScheme.onBackground,
			textAlign = TextAlign.Center,
		)
		Spacer(modifier = Modifier.height(4.dp))
		Text(
			text = stringResource(personalization.lockScreenSubtitleRes, frequencyInMin),
			style = typography.bodyMedium,
			color = colorScheme.onSurfaceVariant,
			textAlign = TextAlign.Center,
			modifier = Modifier.widthIn(max = 360.dp),
		)
		Spacer(modifier = Modifier.height(10.dp))
		Surface(shape = shapes.large, color = colorScheme.secondaryContainer) {
			Text(
				text = stringResource(R.string.onboarding_v4_wakeup_summary, scheduleRange.first, scheduleRange.second, frequencyInMin),
				style = typography.labelMedium.copy(fontWeight = FontWeight.Bold, fontFeatureSettings = "tnum"),
				color = colorScheme.onSecondaryContainer,
				modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
			)
		}
		Spacer(modifier = Modifier.height(14.dp))
		BoxWithConstraints(
			modifier = Modifier
				.fillMaxWidth()
				.weight(1f),
			contentAlignment = Alignment.Center,
		) {
			AdaptivePixel10ProMockup(
				maxAvailableWidth = maxWidth * COMPACT_MOCKUP_WIDTH_FRACTION,
				maxAvailableHeight = maxHeight,
				content = content,
				motion = motion,
				formatters = formatters,
			)
		}
	}
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun WideScheduleSummaryCard(
	startFormatted: String,
	endFormatted: String,
	frequencyInMin: Long,
	activeNumber: Int,
	totalCount: Int,
) {
	val progress by animateFloatAsState(
		targetValue = activeNumber.toFloat() / totalCount.coerceAtLeast(1).toFloat(),
		animationSpec = motionScheme.defaultSpatialSpec(),
		label = "previewAlarmProgress",
	)

	Surface(
		shape = shapes.extraLarge,
		color = colorScheme.surfaceContainerHigh,
		modifier = Modifier.fillMaxWidth(),
	) {
		Column(
			modifier = Modifier.padding(20.dp),
			verticalArrangement = Arrangement.spacedBy(12.dp),
		) {
			WideScheduleSummaryHeader(
				startFormatted = startFormatted,
				endFormatted = endFormatted,
				frequencyInMin = frequencyInMin,
				totalCount = totalCount,
			)
			LinearWavyProgressIndicator(
				progress = { progress },
				modifier = Modifier.fillMaxWidth(),
			)
			Text(
				text = stringResource(R.string.onboarding_v4_preview_alarm_count, activeNumber, totalCount),
				style = typography.labelMedium.copy(fontFeatureSettings = "tnum"),
				color = colorScheme.primary,
			)
		}
	}
}

@Composable
private fun WideScheduleSummaryHeader(
	startFormatted: String,
	endFormatted: String,
	frequencyInMin: Long,
	totalCount: Int,
) {
	Row(
		verticalAlignment = Alignment.CenterVertically,
		horizontalArrangement = Arrangement.spacedBy(12.dp),
	) {
		Surface(
			shape = shapes.large,
			color = colorScheme.primaryContainer,
			modifier = Modifier.size(44.dp),
		) {
			Box(contentAlignment = Alignment.Center) {
				Icon(
					imageVector = Icons.Outlined.Alarm,
					contentDescription = null,
					tint = colorScheme.onPrimaryContainer,
				)
			}
		}
		Column {
			Row(verticalAlignment = Alignment.CenterVertically) {
				Text(
					text = startFormatted,
					style = typography.titleMedium.copy(
						fontWeight = FontWeight.Bold,
						fontFeatureSettings = "tnum",
					),
					color = colorScheme.onSurface,
				)
				Icon(
					imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
					contentDescription = null,
					tint = colorScheme.onSurfaceVariant,
					modifier = Modifier
						.padding(horizontal = 8.dp)
						.size(16.dp),
				)
				Text(
					text = endFormatted,
					style = typography.titleMedium.copy(
						fontWeight = FontWeight.Bold,
						fontFeatureSettings = "tnum",
					),
					color = colorScheme.onSurface,
				)
			}
			Text(
				text = stringResource(R.string.onboarding_v4_preview_every_min, frequencyInMin, totalCount),
				style = typography.bodySmall,
				color = colorScheme.onSurfaceVariant,
			)
		}
	}
}
