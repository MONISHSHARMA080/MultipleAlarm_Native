package com.coolApps.MultipleAlarmClock.presentation.onboarding.v4.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Row
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialTheme.motionScheme
import androidx.compose.material3.MaterialTheme.typography
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.key
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
internal fun RollingClockText(
	timeText: String,
	style: TextStyle,
	modifier: Modifier = Modifier,
) {
	val parts = timeText.split(':')
	val hourPart = parts.getOrElse(0) { timeText }
	val minutePart = parts.getOrNull(1)

	Row(
		modifier = modifier.animateContentSize(animationSpec = motionScheme.defaultSpatialSpec()),
		verticalAlignment = Alignment.CenterVertically,
	) {
		for (i in hourPart.indices) {
			val slotFromColon = hourPart.length - 1 - i
			key(slotFromColon) {
				RollingDigitSlot(
					char = hourPart[i],
					style = style,
				)
			}
		}
		if (minutePart != null) {
			Text(
				text = ":",
				style = style,
				maxLines = 1,
				softWrap = false,
			)
			for (i in minutePart.indices) {
				key("min_$i") {
					RollingDigitSlot(
						char = minutePart[i],
						style = style,
					)
				}
			}
		}
	}
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun RollingDigitSlot(
	char: Char,
	style: TextStyle,
) {
	val spatialSpec = motionScheme.defaultSpatialSpec<IntOffset>()
	val effectsSpec = motionScheme.defaultEffectsSpec<Float>()

	AnimatedContent(
		targetState = char,
		modifier = Modifier.clipToBounds(),
		transitionSpec = {
			(slideInVertically(spatialSpec) { it } + fadeIn(effectsSpec)) togetherWith
				(slideOutVertically(spatialSpec) { -it } + fadeOut(effectsSpec)) using
				SizeTransform(clip = true)
		},
		label = "rollingClockDigit",
	) { digit ->
		Text(
			text = digit.toString(),
			style = style,
			maxLines = 1,
			softWrap = false,
		)
	}
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
internal fun RollingAmPmText(
	amPm: String,
	modifier: Modifier = Modifier,
) {
	val spatialSpec = motionScheme.defaultSpatialSpec<IntOffset>()
	val effectsSpec = motionScheme.defaultEffectsSpec<Float>()

	AnimatedContent(
		targetState = amPm,
		modifier = modifier.clipToBounds(),
		transitionSpec = {
			(slideInVertically(spatialSpec) { it } + fadeIn(effectsSpec)) togetherWith
				(slideOutVertically(spatialSpec) { -it } + fadeOut(effectsSpec)) using
				SizeTransform(clip = true)
		},
		label = "rollingAmPm",
	) { period ->
		Text(
			text = period,
			style = typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
			color = Color.White.copy(alpha = 0.72f),
			maxLines = 1,
			softWrap = false,
		)
	}
}
