package com.coolApps.MultipleAlarmClock.presentation.onboarding.sharedb

import android.content.Context
import android.os.VibrationEffect
import android.os.VibratorManager
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearWavyProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.coolApps.MultipleAlarmClock.R
import com.coolApps.MultipleAlarmClock.data.local.AlarmData
import android.util.Log

private const val LOG_TAG = "ExpressivePrimitives"
import java.util.Locale

private const val MINUTES_PER_DAY = 24 * 60
private const val MINUTES_PER_HOUR = 60
private const val NOON_HOUR = 12
private const val MILLIS_PER_MINUTE = 60_000L
private const val DEFAULT_VIBRATION_MS = 60L
private const val DEFAULT_VIBRATION_AMPLITUDE = 180

internal fun formatMinutes(totalMin: Int): String {
	val wrapped = ((totalMin % MINUTES_PER_DAY) + MINUTES_PER_DAY) % MINUTES_PER_DAY
	val hour24 = wrapped / MINUTES_PER_HOUR
	val minute = wrapped % MINUTES_PER_HOUR
	val suffix = if (hour24 < NOON_HOUR) "AM" else "PM"
	val hour12 = when {
		hour24 == 0 -> NOON_HOUR
		hour24 > NOON_HOUR -> hour24 - NOON_HOUR
		else -> hour24
	}
	return String.format(Locale.US, "%d:%02d %s", hour12, minute, suffix)
}

internal fun ringCount(startMin: Int, endMin: Int, intervalMin: Int): Int {
	val span = (endMin - startMin).coerceAtLeast(0)
	return (span / intervalMin.coerceAtLeast(1)) + 1
}

@Composable
internal fun countdownLabel(alarm: AlarmData?): String {
	val trigger = alarm?.getNextAlarmTriggerTime()
		?: return stringResource(R.string.onb_sb_countdown_ready)
	val diffMin = ((trigger - System.currentTimeMillis()) / MILLIS_PER_MINUTE).coerceAtLeast(1L).toInt()
	val hours = diffMin / MINUTES_PER_HOUR
	val mins = diffMin % MINUTES_PER_HOUR
	return if (hours > 0) {
		stringResource(R.string.onb_sb_countdown_hm, hours, mins)
	} else {
		stringResource(R.string.onb_sb_countdown_m, mins)
	}
}

internal fun triggerPulseVibration(
	context: Context,
	durationMs: Long = DEFAULT_VIBRATION_MS,
	amplitude: Int = DEFAULT_VIBRATION_AMPLITUDE,
) {
	try {
		val manager = context.getSystemService(VibratorManager::class.java)
		val vibrator = manager?.defaultVibrator ?: return
		if (vibrator.hasVibrator()) {
			vibrator.vibrate(VibrationEffect.createOneShot(durationMs, amplitude))
		}
	} catch (e: SecurityException) {
		Log.d(LOG_TAG, "Vibration unavailable: ${e.message}")
	}
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
internal fun OnboardingTopBar(
	progress: Float,
	isBackVisible: Boolean,
	isProgressVisible: Boolean,
	onBack: () -> Unit,
	modifier: Modifier = Modifier,
) {
	val animatedProgress by animateFloatAsState(
		targetValue = progress.coerceIn(minimumValue = 0f, maximumValue = 1f),
		animationSpec = MaterialTheme.motionScheme.defaultSpatialSpec(),
		label = "onboarding_top_progress",
	)
	Row(
		modifier = modifier
			.fillMaxWidth()
			.padding(horizontal = 16.dp, vertical = 8.dp),
		verticalAlignment = Alignment.CenterVertically,
		horizontalArrangement = Arrangement.spacedBy(12.dp),
	) {
		if (isBackVisible) {
			FilledTonalIconButton(onClick = onBack, modifier = Modifier.size(40.dp)) {
				Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = stringResource(R.string.onb_back))
			}
		} else {
			Spacer(modifier = Modifier.size(40.dp))
		}
		if (isProgressVisible) {
			LinearWavyProgressIndicator(
				progress = { animatedProgress },
				modifier = Modifier
					.weight(1f)
					.height(10.dp),
			)
		} else {
			Spacer(modifier = Modifier.weight(1f))
		}
		Spacer(modifier = Modifier.size(40.dp))
	}
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
internal fun ExpressiveChoiceCard(
	title: String,
	isSelected: Boolean,
	onClick: () -> Unit,
	modifier: Modifier = Modifier,
	subtitle: String? = null,
	icon: ImageVector? = null,
	badge: String? = null,
) {
	val haptic = LocalHapticFeedback.current
	val corner by animateDpAsState(
		targetValue = if (isSelected) 28.dp else 18.dp,
		animationSpec = MaterialTheme.motionScheme.fastSpatialSpec(),
		label = "choice_corner",
	)
	val containerColor by animateColorAsState(
		targetValue = if (isSelected) {
			MaterialTheme.colorScheme.primaryContainer
		} else {
			MaterialTheme.colorScheme.surfaceContainerLow
		},
		animationSpec = MaterialTheme.motionScheme.fastEffectsSpec(),
		label = "choice_bg",
	)
	val borderColor = if (isSelected) {
		MaterialTheme.colorScheme.primary
	} else {
		MaterialTheme.colorScheme.outlineVariant
	}
	Surface(
		onClick = {
			haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
			onClick()
		},
		shape = RoundedCornerShape(corner),
		color = containerColor,
		border = BorderStroke(width = if (isSelected) 2.dp else 1.dp, color = borderColor),
		modifier = modifier.fillMaxWidth(),
	) {
		ExpressiveChoiceCardRow(
			title = title,
			subtitle = subtitle,
			icon = icon,
			badge = badge,
			isSelected = isSelected,
		)
	}
}

@Composable
private fun ExpressiveChoiceCardRow(
	title: String,
	subtitle: String?,
	icon: ImageVector?,
	badge: String?,
	isSelected: Boolean,
) {
	val iconTint = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
	Row(modifier = Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 16.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
		icon?.let { vec -> Icon(imageVector = vec, contentDescription = null, tint = iconTint, modifier = Modifier.size(24.dp)) }
		Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
			Text(text = title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
			subtitle?.takeIf { it.isNotBlank() }?.let { sub ->
				Text(text = sub, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
			}
		}
		badge?.let { label -> ChoiceBadgeChip(label) }
		if (isSelected) Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
	}
}

@Composable
private fun ChoiceBadgeChip(label: String) {
	Surface(shape = CircleShape, color = MaterialTheme.colorScheme.tertiaryContainer) {
		Text(text = label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onTertiaryContainer, modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp))
	}
}

@Composable
internal fun ExpressivePrimaryCta(
	text: String,
	onClick: () -> Unit,
	modifier: Modifier = Modifier,
	isEnabled: Boolean = true,
	height: Dp = 56.dp,
) {
	val haptic = LocalHapticFeedback.current
	Button(
		onClick = {
			haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
			onClick()
		},
		enabled = isEnabled,
		shape = CircleShape,
		contentPadding = PaddingValues(horizontal = 24.dp, vertical = 14.dp),
		colors = ButtonDefaults.buttonColors(
			containerColor = MaterialTheme.colorScheme.primary,
			contentColor = MaterialTheme.colorScheme.onPrimary,
		),
		modifier = modifier
			.fillMaxWidth()
			.height(height),
	) {
		Text(text = text, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
	}
}
