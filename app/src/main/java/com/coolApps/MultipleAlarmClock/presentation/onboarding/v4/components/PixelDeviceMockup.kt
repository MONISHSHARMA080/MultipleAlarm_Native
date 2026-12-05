package com.coolApps.MultipleAlarmClock.presentation.onboarding.v4.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Alarm
import androidx.compose.material.icons.rounded.BatteryFull
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.Fingerprint
import androidx.compose.material.icons.rounded.FlashlightOn
import androidx.compose.material.icons.rounded.SignalCellularAlt
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme.colorScheme
import androidx.compose.material3.MaterialTheme.typography
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.time.Instant

private const val PIXEL_10_PRO_ASPECT_RATIO = 9f / 19.6f
private const val PIXEL_BASE_WIDTH_DP = 260f
private const val POWER_BUTTON_Y_RATIO = 0.23f
private const val POWER_BUTTON_HEIGHT_RATIO = 0.065f
private const val VOLUME_BUTTON_Y_RATIO = 0.33f
private const val VOLUME_BUTTON_HEIGHT_RATIO = 0.125f
private const val COLOR_POWER_BUTTON = 0xFF565A64
private const val COLOR_VOLUME_BUTTON = 0xFF4B4F58
private const val COLOR_FRAME_TOP = 0xFF4C505A
private const val COLOR_FRAME_MID = 0xFF23262D
private const val COLOR_FRAME_BOTTOM = 0xFF3E424B
private const val COLOR_BEZEL = 0xFF0A0B0E
private const val COLOR_SPEAKER = 0xFF1E2128
private const val COLOR_CAMERA_OUTER = 0xFF050608
private const val COLOR_CAMERA_BORDER = 0xFF232834
private const val COLOR_CAMERA_LENS = 0xFF1F2B3E
private const val COLOR_WALLPAPER_PRIMARY_BASE = 0xFF0F172A
private const val COLOR_WALLPAPER_MID = 0xFF0D1017
private const val COLOR_WALLPAPER_TERTIARY_BASE = 0xFF0D111A
private const val PRIMARY_TINT_FRACTION = 0.28f
private const val TERTIARY_TINT_FRACTION = 0.22f
private const val STATUS_ICON_ALPHA = 0.85f
private const val DATE_TEXT_ALPHA = 0.86f
private const val FINGERPRINT_BG_ALPHA = 0.09f
private const val FINGERPRINT_BORDER_ALPHA = 0.22f
private const val HOME_INDICATOR_ALPHA = 0.55f
private const val SHORTCUT_BG_ALPHA = 0.14f
private const val SHORTCUT_ICON_ALPHA = 0.88f

internal data class LockScreenPreviewContentState(
	val alarmTimes: List<Long>,
	val activeIndex: Int,
	val isNotificationVisible: Boolean,
	val notificationTriggerId: Int,
	val lockScreenDate: String,
	val alarmMessage: String,
)

@Composable
internal fun AdaptivePixel10ProMockup(
	maxAvailableWidth: Dp,
	maxAvailableHeight: Dp,
	content: LockScreenPreviewContentState,
	motion: LockScreenMotionState,
	formatters: LockScreenTimeFormatters,
	modifier: Modifier = Modifier,
) {
	val targetHeight = minOf(a = maxAvailableHeight, b = maxAvailableWidth / PIXEL_10_PRO_ASPECT_RATIO)
		.coerceAtLeast(1.dp)
	val targetWidth = targetHeight * PIXEL_10_PRO_ASPECT_RATIO
	val scale = targetWidth.value / PIXEL_BASE_WIDTH_DP
	val baseDensity = LocalDensity.current

	Box(
		modifier = modifier.size(width = targetWidth, height = targetHeight),
		contentAlignment = Alignment.Center,
	) {
		CompositionLocalProvider(
			LocalDensity provides Density(
				density = baseDensity.density * scale,
				fontScale = 1f,
			),
		) {
			Pixel10ProFrame(
				content = content,
				motion = motion,
				formatters = formatters,
			)
		}
	}
}

@Composable
private fun Pixel10ProFrame(
	content: LockScreenPreviewContentState,
	motion: LockScreenMotionState,
	formatters: LockScreenTimeFormatters,
) {
	val baseHeight = (PIXEL_BASE_WIDTH_DP / PIXEL_10_PRO_ASPECT_RATIO).dp
	val outerRadius = 38.dp
	val bezelPadding = 8.dp
	val screenRadius = outerRadius - bezelPadding

	Box(
		modifier = Modifier.size(width = PIXEL_BASE_WIDTH_DP.dp, height = baseHeight),
		contentAlignment = Alignment.Center,
	) {
		PixelSideButtons()
		Box(
			modifier = Modifier
				.fillMaxSize()
				.padding(end = 2.dp)
				.clip(RoundedCornerShape(outerRadius))
				.background(
					brush = Brush.linearGradient(
						colors = listOf(
							Color(COLOR_FRAME_TOP),
							Color(COLOR_FRAME_MID),
							Color(COLOR_FRAME_BOTTOM),
						),
					),
				)
				.padding(2.dp)
				.clip(RoundedCornerShape(outerRadius - 2.dp))
				.background(Color(COLOR_BEZEL))
				.padding(bezelPadding - 2.dp),
		) {
			Box(
				modifier = Modifier
					.fillMaxSize()
					.clip(RoundedCornerShape(screenRadius)),
			) {
				PixelLockScreenContent(
					content = content,
					motion = motion,
					formatters = formatters,
				)
				PixelTopCutouts()
			}
		}
	}
}

@Composable
private fun PixelSideButtons() {
	Canvas(modifier = Modifier.fillMaxSize()) {
		val buttonWidth = 3.dp.toPx()
		val x = size.width - 0.5.dp.toPx()
		val corner = CornerRadius(2.dp.toPx())
		drawRoundRect(
			color = Color(COLOR_POWER_BUTTON),
			topLeft = Offset(x = x, y = size.height * POWER_BUTTON_Y_RATIO),
			size = Size(width = buttonWidth, height = size.height * POWER_BUTTON_HEIGHT_RATIO),
			cornerRadius = corner,
		)
		drawRoundRect(
			color = Color(COLOR_VOLUME_BUTTON),
			topLeft = Offset(x = x, y = size.height * VOLUME_BUTTON_Y_RATIO),
			size = Size(width = buttonWidth, height = size.height * VOLUME_BUTTON_HEIGHT_RATIO),
			cornerRadius = corner,
		)
	}
}

@Composable
private fun BoxScope.PixelTopCutouts() {
	Box(
		modifier = Modifier
			.align(Alignment.TopCenter)
			.padding(top = 2.dp)
			.size(width = 36.dp, height = 2.dp)
			.clip(CircleShape)
			.background(Color(COLOR_SPEAKER)),
	)
	Box(
		modifier = Modifier
			.align(Alignment.TopCenter)
			.padding(top = 10.dp)
			.size(10.dp)
			.clip(CircleShape)
			.background(Color(COLOR_CAMERA_OUTER))
			.border(width = 0.8.dp, color = Color(COLOR_CAMERA_BORDER), shape = CircleShape),
		contentAlignment = Alignment.Center,
	) {
		Box(
			modifier = Modifier
				.size(3.dp)
				.clip(CircleShape)
				.background(Color(COLOR_CAMERA_LENS)),
		)
	}
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun PixelLockScreenContent(
	content: LockScreenPreviewContentState,
	motion: LockScreenMotionState,
	formatters: LockScreenTimeFormatters,
) {
	val primaryTint = lerp(
		start = Color(COLOR_WALLPAPER_PRIMARY_BASE),
		stop = colorScheme.primary,
		fraction = PRIMARY_TINT_FRACTION,
	)
	val tertiaryTint = lerp(
		start = Color(COLOR_WALLPAPER_TERTIARY_BASE),
		stop = colorScheme.tertiary,
		fraction = TERTIARY_TINT_FRACTION,
	)
	val activeTimeMillis = content.alarmTimes[content.activeIndex]
	val formattedClock = remember(activeTimeMillis, formatters.timeFormatter, formatters.zoneId) {
		Instant.ofEpochMilli(activeTimeMillis).atZone(formatters.zoneId).format(formatters.timeFormatter)
	}
	val formattedAmPm = remember(activeTimeMillis, formatters.amPmFormatter, formatters.zoneId) {
		Instant.ofEpochMilli(activeTimeMillis).atZone(formatters.zoneId).format(formatters.amPmFormatter)
	}

	Box(
		modifier = Modifier
			.fillMaxSize()
			.background(
				brush = Brush.verticalGradient(
					colors = listOf(primaryTint, Color(COLOR_WALLPAPER_MID), tertiaryTint),
				),
			),
	) {
		Column(
			modifier = Modifier
				.fillMaxSize()
				.padding(horizontal = 14.dp, vertical = 10.dp),
			horizontalAlignment = Alignment.CenterHorizontally,
		) {
			LockScreenStatusBar()
			Spacer(modifier = Modifier.height(24.dp))
			LockScreenClockHeader(
				lockScreenDate = content.lockScreenDate,
				formattedClock = formattedClock,
				formattedAmPm = formattedAmPm,
			)
			Spacer(modifier = Modifier.height(20.dp))
			PixelSingleNotificationSlot(
				content = content,
				motion = motion,
				formatters = formatters,
			)
			Spacer(modifier = Modifier.weight(1f))
			LockScreenBottomControls()
		}
	}
}

@Composable
private fun LockScreenStatusBar() {
	val iconTint = Color.White.copy(alpha = STATUS_ICON_ALPHA)
	Row(
		modifier = Modifier
			.fillMaxWidth()
			.padding(top = 1.dp),
		horizontalArrangement = Arrangement.SpaceBetween,
		verticalAlignment = Alignment.CenterVertically,
	) {
		Icon(
			imageVector = Icons.Rounded.Alarm,
			contentDescription = null,
			tint = iconTint,
			modifier = Modifier.size(11.dp),
		)
		Row(
			horizontalArrangement = Arrangement.spacedBy(3.dp),
			verticalAlignment = Alignment.CenterVertically,
		) {
			Icon(
				imageVector = Icons.Rounded.SignalCellularAlt,
				contentDescription = null,
				tint = iconTint,
				modifier = Modifier.size(11.dp),
			)
			Icon(
				imageVector = Icons.Rounded.Wifi,
				contentDescription = null,
				tint = iconTint,
				modifier = Modifier.size(11.dp),
			)
			Icon(
				imageVector = Icons.Rounded.BatteryFull,
				contentDescription = null,
				tint = iconTint,
				modifier = Modifier.size(11.dp),
			)
		}
	}
}

@Composable
private fun LockScreenClockHeader(
	lockScreenDate: String,
	formattedClock: String,
	formattedAmPm: String,
) {
	val clockStyle = typography.displayLarge.copy(
		fontSize = 54.sp,
		lineHeight = 58.sp,
		fontWeight = FontWeight.Bold,
		letterSpacing = 0.sp,
		fontFeatureSettings = "tnum",
		color = Color.White,
	)
	Column(horizontalAlignment = Alignment.CenterHorizontally) {
		Text(
			text = lockScreenDate,
			style = typography.labelMedium.copy(fontWeight = FontWeight.Medium),
			color = Color.White.copy(alpha = DATE_TEXT_ALPHA),
		)
		Spacer(modifier = Modifier.height(4.dp))
		Row(
			verticalAlignment = Alignment.Bottom,
			horizontalArrangement = Arrangement.Center,
		) {
			RollingClockText(
				timeText = formattedClock,
				style = clockStyle,
			)
			Spacer(modifier = Modifier.width(4.dp))
			RollingAmPmText(
				amPm = formattedAmPm,
				modifier = Modifier.padding(bottom = 10.dp),
			)
		}
	}
}

@Composable
private fun LockScreenBottomControls() {
	Column(horizontalAlignment = Alignment.CenterHorizontally) {
		Box(
			modifier = Modifier
				.size(38.dp)
				.clip(CircleShape)
				.background(Color.White.copy(alpha = FINGERPRINT_BG_ALPHA))
				.border(width = 1.dp, color = Color.White.copy(alpha = FINGERPRINT_BORDER_ALPHA), shape = CircleShape),
			contentAlignment = Alignment.Center,
		) {
			Icon(
				imageVector = Icons.Rounded.Fingerprint,
				contentDescription = null,
				tint = Color.White.copy(alpha = STATUS_ICON_ALPHA),
				modifier = Modifier.size(22.dp),
			)
		}
		Spacer(modifier = Modifier.height(14.dp))
		Row(
			modifier = Modifier.fillMaxWidth(),
			horizontalArrangement = Arrangement.SpaceBetween,
			verticalAlignment = Alignment.CenterVertically,
		) {
			LockShortcutIcon(Icons.Rounded.FlashlightOn)
			Box(
				modifier = Modifier
					.size(width = 78.dp, height = 3.5.dp)
					.clip(CircleShape)
					.background(Color.White.copy(alpha = HOME_INDICATOR_ALPHA)),
			)
			LockShortcutIcon(Icons.Rounded.CameraAlt)
		}
	}
}

@Composable
private fun LockShortcutIcon(icon: ImageVector) {
	Box(
		modifier = Modifier
			.size(28.dp)
			.clip(CircleShape)
			.background(Color.White.copy(alpha = SHORTCUT_BG_ALPHA)),
		contentAlignment = Alignment.Center,
	) {
		Icon(
			imageVector = icon,
			contentDescription = null,
			tint = Color.White.copy(alpha = SHORTCUT_ICON_ALPHA),
			modifier = Modifier.size(14.dp),
		)
	}
}
