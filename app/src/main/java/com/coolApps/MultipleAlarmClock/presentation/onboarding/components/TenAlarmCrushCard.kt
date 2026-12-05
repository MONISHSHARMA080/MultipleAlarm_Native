package com.coolApps.MultipleAlarmClock.presentation.onboarding.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AlarmOn
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.coolApps.MultipleAlarmClock.R

private val CLUTTER_ALARM_TIMES = listOf(
	"6:00",
	"6:05",
	"6:10",
	"6:15",
	"6:20",
	"6:25",
	"6:30",
)
private const val TRANSITION_MS = 220
private const val SUBTITLE_ALPHA = 0.8f
private val CARD_CORNER = 24.dp

@Composable
fun TenAlarmCrushCard(
	isCrushed: Boolean,
	onCrush: () -> Unit,
	modifier: Modifier = Modifier,
	onReset: (() -> Unit)? = null,
) {
	val haptics = LocalHapticFeedback.current

	Surface(
		onClick = {
			if (!isCrushed) {
				haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
				onCrush()
			}
		},
		modifier = modifier.fillMaxWidth(),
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
				fadeIn(tween(TRANSITION_MS)).togetherWith(fadeOut(tween(TRANSITION_MS)))
			},
			label = "tenAlarmCrushTransition",
		) { crushed ->
			if (crushed) {
				CollapsedIntervalContent(onReset = onReset)
			} else {
				ClutterAlarmPillsContent()
			}
		}
	}
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ClutterAlarmPillsContent(modifier: Modifier = Modifier) {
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
			CLUTTER_ALARM_TIMES.forEach { timeLabel ->
				Surface(
					shape = CircleShape,
					color = MaterialTheme.colorScheme.surfaceContainerHigh,
					contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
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
private fun CollapsedIntervalContent(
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
		Surface(
			shape = CircleShape,
			color = MaterialTheme.colorScheme.primary,
			contentColor = MaterialTheme.colorScheme.onPrimary,
			modifier = Modifier.size(44.dp),
		) {
			Icon(
				imageVector = Icons.Rounded.AlarmOn,
				contentDescription = null,
				modifier = Modifier.padding(10.dp),
			)
		}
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
