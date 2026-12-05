package com.coolApps.MultipleAlarmClock.presentation.onboarding.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.coolApps.MultipleAlarmClock.R

private val JITTER_ALARM_TIMES = listOf(
	"6:00",
	"6:05",
	"6:10",
	"6:15",
	"6:20",
	"6:25",
	"6:30",
)
private const val JITTER_DURATION_MS = 320
private const val JITTER_ANGLE_DEG = 2.4f
private const val JITTER_OFFSET_PX = 2.5f
private const val SUBTITLE_ALPHA = 0.8f
private val CARD_CORNER = 28.dp

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun TenAlarmCrushCard(
	isCrushed: Boolean,
	onCrush: () -> Unit,
	modifier: Modifier = Modifier,
	onReset: (() -> Unit)? = null,
) {
	val haptics = LocalHapticFeedback.current
	val triggerCrush = {
		if (!isCrushed) {
			haptics.performHapticFeedback(HapticFeedbackType.LongPress)
			onCrush()
		}
	}

	Surface(
		modifier = modifier
			.fillMaxWidth()
			.clip(RoundedCornerShape(CARD_CORNER))
			.combinedClickable(
				onClick = triggerCrush,
				onLongClick = triggerCrush,
			),
		shape = RoundedCornerShape(CARD_CORNER),
		color = if (isCrushed) {
			MaterialTheme.colorScheme.primaryContainer
		} else {
			MaterialTheme.colorScheme.surfaceContainerLow
		},
	) {
		AnimatedContent(
			targetState = isCrushed,
			transitionSpec = {
				(fadeIn() + scaleIn(
					initialScale = 0.86f,
					animationSpec = spring(
						dampingRatio = Spring.DampingRatioMediumBouncy,
						stiffness = Spring.StiffnessMediumLow,
					),
				)).togetherWith(fadeOut() + scaleOut(targetScale = 0.92f))
			},
			label = "tenAlarmCrushTransition",
		) { crushed ->
			if (crushed) {
				CrushedWakeBarContent(onReset = onReset)
			} else {
				JitteryAlarmPillsContent()
			}
		}
	}
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun JitteryAlarmPillsContent(modifier: Modifier = Modifier) {
	val transition = rememberInfiniteTransition(label = "alarmPillJitter")
	val phase by transition.animateFloat(
		initialValue = -1f,
		targetValue = 1f,
		animationSpec = infiniteRepeatable(
			animation = tween(durationMillis = JITTER_DURATION_MS),
			repeatMode = RepeatMode.Reverse,
		),
		label = "alarmPillJitterPhase",
	)

	Column(
		modifier = modifier
			.fillMaxWidth()
			.padding(20.dp),
		horizontalAlignment = Alignment.CenterHorizontally,
		verticalArrangement = Arrangement.spacedBy(14.dp),
	) {
		FlowRow(
			horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
			verticalArrangement = Arrangement.spacedBy(8.dp),
			modifier = Modifier.fillMaxWidth(),
		) {
			JITTER_ALARM_TIMES.forEachIndexed { index, timeLabel ->
				val direction = if (index % 2 == 0) 1f else -1f
				Surface(
					shape = CircleShape,
					color = MaterialTheme.colorScheme.errorContainer,
					contentColor = MaterialTheme.colorScheme.onErrorContainer,
					modifier = Modifier.graphicsLayer {
						rotationZ = phase * JITTER_ANGLE_DEG * direction
						translationX = phase * JITTER_OFFSET_PX * direction
					},
				) {
					Text(
						text = timeLabel,
						style = MaterialTheme.typography.labelLarge,
						modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
					)
				}
			}
		}
		Text(
			text = stringResource(R.string.onb_b_crush_prompt),
			style = MaterialTheme.typography.labelLarge,
			color = MaterialTheme.colorScheme.primary,
		)
	}
}

@Composable
private fun CrushedWakeBarContent(
	onReset: (() -> Unit)?,
	modifier: Modifier = Modifier,
) {
	Row(
		modifier = modifier
			.fillMaxWidth()
			.padding(20.dp),
		verticalAlignment = Alignment.CenterVertically,
		horizontalArrangement = Arrangement.spacedBy(14.dp),
	) {
		ScallopedSunBadge(
			size = 46.dp,
			color = MaterialTheme.colorScheme.tertiary,
		)
		Column(
			modifier = Modifier.weight(1f),
			verticalArrangement = Arrangement.spacedBy(4.dp),
		) {
			Text(
				text = stringResource(R.string.onb_b_crush_result_title),
				style = MaterialTheme.typography.titleMedium,
				color = MaterialTheme.colorScheme.onPrimaryContainer,
			)
			Text(
				text = stringResource(R.string.onb_b_crush_result_subtitle),
				style = MaterialTheme.typography.bodySmall,
				color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = SUBTITLE_ALPHA),
			)
		}
		if (onReset != null) {
			TextButton(onClick = onReset) {
				Text(text = stringResource(R.string.onb_b_crush_replay))
			}
		}
	}
}
