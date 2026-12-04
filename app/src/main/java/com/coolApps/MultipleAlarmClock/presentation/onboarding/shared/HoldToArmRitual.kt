package com.coolApps.MultipleAlarmClock.presentation.onboarding.shared

import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.material3.CircularWavyProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.coolApps.MultipleAlarmClock.R
import kotlinx.coroutines.delay

private const val HOLD_TICK_MS = 40L
private const val HAPTIC_EVERY_STEPS = 4
private const val DEFAULT_HOLD_DURATION_MS = 1_500L

@Composable
internal fun HoldToArmRitual(
	label: String,
	onComplete: () -> Unit,
	modifier: Modifier = Modifier,
	holdDurationMs: Long = DEFAULT_HOLD_DURATION_MS,
) {
	val haptic = LocalHapticFeedback.current
	val latestOnComplete by rememberUpdatedState(onComplete)
	var isHolding by remember { mutableStateOf(false) }
	var hasCompleted by remember { mutableStateOf(false) }
	var progress by remember { mutableFloatStateOf(0f) }

	LaunchedEffect(isHolding) {
		if (hasCompleted) return@LaunchedEffect
		if (!isHolding) { progress = 0f; return@LaunchedEffect }
		runHoldLoop(holdDurationMs) { next, shouldBuzz ->
			progress = next
			if (shouldBuzz) haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
		}
		hasCompleted = true
		haptic.performHapticFeedback(HapticFeedbackType.LongPress)
		latestOnComplete()
	}

	HoldToArmRing(
		progress = progress,
		caption = if (hasCompleted) stringResource(R.string.onb_armed_short) else label,
		onHoldChange = { holding -> isHolding = holding },
		modifier = modifier,
	)
}

private suspend fun runHoldLoop(
	holdDurationMs: Long,
	onTick: (Float, Boolean) -> Unit,
): Boolean {
	val totalSteps = (holdDurationMs / HOLD_TICK_MS).toInt().coerceAtLeast(1)
	for (step in 1..totalSteps) {
		delay(HOLD_TICK_MS)
		onTick((step.toFloat() / totalSteps).coerceAtMost(maximumValue = 1f), step % HAPTIC_EVERY_STEPS == 0)
	}
	return true
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun HoldToArmRing(
	progress: Float,
	caption: String,
	onHoldChange: (Boolean) -> Unit,
	modifier: Modifier = Modifier,
) {
	Column(
		modifier = modifier
			.fillMaxWidth()
			.pointerInput(Unit) {
				detectTapGestures(
					onPress = {
						onHoldChange(true)
						tryAwaitRelease()
						onHoldChange(false)
					},
				)
			},
		horizontalAlignment = Alignment.CenterHorizontally,
		verticalArrangement = Arrangement.spacedBy(16.dp),
	) {
		Box(contentAlignment = Alignment.Center) {
			CircularWavyProgressIndicator(
				progress = { progress },
				modifier = Modifier.size(148.dp),
			)
			OnboardingMascot(wakefulness = progress, size = 86.dp)
		}
		Text(
			text = caption,
			style = MaterialTheme.typography.titleMedium,
			fontWeight = FontWeight.SemiBold,
		)
	}
}
