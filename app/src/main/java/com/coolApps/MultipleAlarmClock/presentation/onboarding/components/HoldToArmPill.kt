package com.coolApps.MultipleAlarmClock.presentation.onboarding.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.AnimationVector1D
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AlarmOn
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedback
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.PointerInputScope
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.coolApps.MultipleAlarmClock.R
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private const val HOLD_DURATION_MS = 1_100
private const val TAP_FILL_DURATION_MS = 220
private const val HEARTBEAT_INTERVAL_MS = 220L
private const val QUICK_TAP_THRESHOLD = 0.25f
private const val TEXT_CONTRAST_THRESHOLD = 0.5f
private val PILL_HEIGHT = 64.dp
private val PILL_CORNER = 32.dp

@Composable
fun HoldToArmPill(
	isArming: Boolean,
	isArmed: Boolean,
	onArm: () -> Unit,
	modifier: Modifier = Modifier,
	label: String? = null,
) {
	val haptics = LocalHapticFeedback.current
	val scope = rememberCoroutineScope()
	val fillProgress = remember { Animatable(if (isArmed) 1f else 0f) }
	val latestOnArm by rememberUpdatedState(onArm)
	val canArmLatest by rememberUpdatedState(!isArming && !isArmed)
	val displayLabel = label ?: stringResource(R.string.onb_b_hold_to_arm)

	Surface(
		modifier = modifier
			.fillMaxWidth()
			.height(PILL_HEIGHT)
			.clip(RoundedCornerShape(PILL_CORNER))
			.semantics(mergeDescendants = true) {
				role = Role.Button
				onClick {
					if (canArmLatest) {
						haptics.performHapticFeedback(HapticFeedbackType.LongPress)
						latestOnArm()
					}
					true
				}
			}
			.pointerInput(Unit) {
				detectHoldOrTapArm(
					scope = scope,
					fillProgress = fillProgress,
					haptics = haptics,
					canArm = { canArmLatest },
					onArmComplete = { latestOnArm() },
				)
			},
		shape = RoundedCornerShape(PILL_CORNER),
		color = MaterialTheme.colorScheme.primaryContainer,
	) {
		HoldToArmPillBody(
			fillFraction = if (isArmed) 1f else fillProgress.value,
			isArming = isArming,
			isArmed = isArmed,
			label = displayLabel,
		)
	}
}

private suspend fun PointerInputScope.detectHoldOrTapArm(
	scope: CoroutineScope,
	fillProgress: Animatable<Float, AnimationVector1D>,
	haptics: HapticFeedback,
	canArm: () -> Boolean,
	onArmComplete: () -> Unit,
) {
	awaitEachGesture {
		awaitFirstDown(requireUnconsumed = false)
		if (!canArm()) return@awaitEachGesture
		val holdJob = scope.launch {
			runHoldFill(fillProgress = fillProgress, haptics = haptics, onArmComplete = onArmComplete)
		}
		val upEvent = waitForUpOrCancellation()
		if (holdJob.isActive) {
			holdJob.cancel()
			val isQuickTap = upEvent != null && fillProgress.value < QUICK_TAP_THRESHOLD
			scope.launch {
				handleRelease(
					isQuickTap = isQuickTap,
					canArm = canArm,
					fillProgress = fillProgress,
					haptics = haptics,
					onArmComplete = onArmComplete,
				)
			}
		}
	}
}

private suspend fun runHoldFill(
	fillProgress: Animatable<Float, AnimationVector1D>,
	haptics: HapticFeedback,
	onArmComplete: () -> Unit,
) {
	val startTimeMs = System.currentTimeMillis()
	while (System.currentTimeMillis() - startTimeMs < HOLD_DURATION_MS) {
		val elapsed = (System.currentTimeMillis() - startTimeMs).toFloat()
		val nextFraction = ((elapsed + HEARTBEAT_INTERVAL_MS) / HOLD_DURATION_MS)
			.coerceIn(minimumValue = 0f, maximumValue = 1f)
		haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
		fillProgress.animateTo(
			targetValue = nextFraction,
			animationSpec = tween(durationMillis = HEARTBEAT_INTERVAL_MS.toInt(), easing = LinearEasing),
		)
	}
	fillProgress.snapTo(1f)
	haptics.performHapticFeedback(HapticFeedbackType.LongPress)
	onArmComplete()
}

private suspend fun handleRelease(
	isQuickTap: Boolean,
	canArm: () -> Boolean,
	fillProgress: Animatable<Float, AnimationVector1D>,
	haptics: HapticFeedback,
	onArmComplete: () -> Unit,
) {
	if (isQuickTap && canArm()) {
		fillProgress.animateTo(targetValue = 1f, animationSpec = tween(durationMillis = TAP_FILL_DURATION_MS))
		delay(TAP_FILL_DURATION_MS.toLong() / 2L)
		haptics.performHapticFeedback(HapticFeedbackType.LongPress)
		onArmComplete()
	} else {
		fillProgress.animateTo(targetValue = 0f, animationSpec = tween(durationMillis = TAP_FILL_DURATION_MS))
	}
}

@Composable
private fun HoldToArmPillBody(
	fillFraction: Float,
	isArming: Boolean,
	isArmed: Boolean,
	label: String,
	modifier: Modifier = Modifier,
) {
	val textColor = if (fillFraction > TEXT_CONTRAST_THRESHOLD || isArmed) {
		MaterialTheme.colorScheme.onPrimary
	} else {
		MaterialTheme.colorScheme.onPrimaryContainer
	}
	Box(modifier = modifier.fillMaxSize()) {
		Box(
			modifier = Modifier
				.fillMaxHeight()
				.fillMaxWidth(fillFraction.coerceIn(minimumValue = 0f, maximumValue = 1f))
				.background(MaterialTheme.colorScheme.primary),
		)
		Row(
			modifier = Modifier.align(Alignment.Center),
			verticalAlignment = Alignment.CenterVertically,
			horizontalArrangement = Arrangement.spacedBy(10.dp),
		) {
			HoldToArmStatusIcon(isArming = isArming, isArmed = isArmed, tint = textColor)
			HoldToArmStatusLabels(isArming = isArming, isArmed = isArmed, label = label, color = textColor)
		}
	}
}

@Composable
private fun HoldToArmStatusIcon(
	isArming: Boolean,
	isArmed: Boolean,
	tint: Color,
	modifier: Modifier = Modifier,
) {
	when {
		isArming -> CircularProgressIndicator(
			modifier = modifier.size(22.dp),
			strokeWidth = 2.5.dp,
			color = tint,
		)
		isArmed -> Icon(
			imageVector = Icons.Rounded.Check,
			contentDescription = null,
			tint = tint,
			modifier = modifier,
		)
		else -> Icon(
			imageVector = Icons.Rounded.AlarmOn,
			contentDescription = null,
			tint = tint,
			modifier = modifier,
		)
	}
}

@Composable
private fun HoldToArmStatusLabels(
	isArming: Boolean,
	isArmed: Boolean,
	label: String,
	color: Color,
	modifier: Modifier = Modifier,
) {
	val headline = when {
		isArming -> stringResource(R.string.onb_b_arming)
		isArmed -> stringResource(R.string.onb_b_armed)
		else -> label
	}
	Column(
		modifier = modifier,
		horizontalAlignment = Alignment.CenterHorizontally,
	) {
		Text(
			text = headline,
			style = MaterialTheme.typography.titleMedium,
			color = color,
		)
		if (!isArming && !isArmed) {
			Text(
				text = stringResource(R.string.onb_b_hold_hint),
				style = MaterialTheme.typography.labelSmall,
				color = color.copy(alpha = 0.78f),
			)
		}
	}
}
