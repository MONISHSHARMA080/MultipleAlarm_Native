package com.coolApps.MultipleAlarmClock.presentation.onboarding.shared

import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.material3.CircularWavyProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.hapticfeedback.HapticFeedback
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.coolApps.MultipleAlarmClock.R
import kotlinx.coroutines.delay

private const val DEFAULT_HOLD_DURATION_MS = 1_800L
private const val MIN_HOLD_DURATION_MS = 1_500L
private const val MAX_HOLD_DURATION_MS = 2_400L
private const val TICK_INTERVAL_MS = 32L
private const val HAPTIC_PULSE_STEP = 0.2f
private const val BASE_WAKEFULNESS = 0.35f
private const val WAKEFULNESS_SPAN = 0.65f

@Composable
fun HoldToArmRitual(
	isArmed: Boolean,
	onArm: () -> Unit,
	modifier: Modifier = Modifier,
	durationMillis: Long = DEFAULT_HOLD_DURATION_MS,
) {
	val haptics = LocalHapticFeedback.current
	val currentOnArm by rememberUpdatedState(onArm)
	var isHolding by remember { mutableStateOf(false) }
	var holdProgress by remember { mutableFloatStateOf(if (isArmed) 1f else 0f) }
	val safeDuration = durationMillis.coerceIn(minimumValue = MIN_HOLD_DURATION_MS, maximumValue = MAX_HOLD_DURATION_MS)
	val actionLabel = stringResource(R.string.onb_a_hold_to_arm_idle)

	LaunchedEffect(key1 = isHolding, key2 = isArmed, key3 = safeDuration) {
		runHoldProgressLoop(
			isArmed = isArmed,
			isHolding = isHolding,
			durationMillis = safeDuration,
			haptics = haptics,
			onProgress = { progress -> holdProgress = progress },
			onCompleted = { currentOnArm() },
		)
	}

	Column(
		modifier = modifier,
		horizontalAlignment = Alignment.CenterHorizontally,
		verticalArrangement = Arrangement.spacedBy(16.dp),
	) {
		HoldOrb(
			progress = if (isArmed) 1f else holdProgress,
			isArmed = isArmed,
			actionLabel = actionLabel,
			onPressChange = { pressing -> isHolding = pressing },
			onAccessibilityArm = { triggerImmediateArm(isArmed, haptics, onArm) },
		)
		HoldStatusLabel(isArmed = isArmed, isHolding = isHolding)
		if (!isArmed) {
			TextButton(onClick = { triggerImmediateArm(isArmed, haptics, onArm) }) {
				Text(
					text = stringResource(R.string.onb_a_hold_to_arm_tap_hint),
					style = MaterialTheme.typography.labelMedium,
					color = MaterialTheme.colorScheme.onSurfaceVariant,
				)
			}
		}
	}
}

private suspend fun runHoldProgressLoop(
	isArmed: Boolean,
	isHolding: Boolean,
	durationMillis: Long,
	haptics: HapticFeedback,
	onProgress: (Float) -> Unit,
	onCompleted: () -> Unit,
) {
	if (isArmed) {
		onProgress(1f)
		return
	}
	if (!isHolding) {
		onProgress(0f)
		return
	}
	var elapsed = 0L
	var nextHapticMilestone = HAPTIC_PULSE_STEP
	while (elapsed < durationMillis) {
		delay(TICK_INTERVAL_MS)
		elapsed += TICK_INTERVAL_MS
		val nextProgress = (elapsed.toFloat() / durationMillis.toFloat()).coerceIn(minimumValue = 0f, maximumValue = 1f)
		onProgress(nextProgress)
		if (nextProgress >= nextHapticMilestone && nextProgress < 1f) {
			haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
			nextHapticMilestone += HAPTIC_PULSE_STEP
		}
	}
	onProgress(1f)
	haptics.performHapticFeedback(HapticFeedbackType.LongPress)
	onCompleted()
}

private fun triggerImmediateArm(
	isArmed: Boolean,
	haptics: HapticFeedback,
	onArmed: () -> Unit,
) {
	if (!isArmed) {
		haptics.performHapticFeedback(HapticFeedbackType.LongPress)
		onArmed()
	}
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun HoldOrb(
	progress: Float,
	isArmed: Boolean,
	actionLabel: String,
	onPressChange: (Boolean) -> Unit,
	onAccessibilityArm: () -> Unit,
) {
	val wakefulness = BASE_WAKEFULNESS + (WAKEFULNESS_SPAN * progress)
	Box(
		contentAlignment = Alignment.Center,
		modifier = Modifier
			.size(180.dp)
			.semantics {
				role = Role.Button
				contentDescription = actionLabel
				onClick(label = actionLabel) {
					onAccessibilityArm()
					true
				}
			}
			.pointerInput(isArmed) {
				if (isArmed) return@pointerInput
				detectTapGestures(
					onPress = {
						onPressChange(true)
						tryAwaitRelease()
						onPressChange(false)
					},
				)
			},
	) {
		CircularWavyProgressIndicator(
			progress = { progress },
			modifier = Modifier.fillMaxSize(),
		)
		OnboardingMascot(
			wakefulness = wakefulness,
			size = 120.dp,
		)
	}
}

@Composable
private fun HoldStatusLabel(
	isArmed: Boolean,
	isHolding: Boolean,
) {
	val statusRes = when {
		isArmed -> R.string.onb_a_hold_to_arm_done
		isHolding -> R.string.onb_a_hold_to_arm_holding
		else -> R.string.onb_a_hold_to_arm_idle
	}
	Text(
		text = stringResource(statusRes),
		style = MaterialTheme.typography.titleMedium,
		color = if (isArmed) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
		textAlign = TextAlign.Center,
	)
}
