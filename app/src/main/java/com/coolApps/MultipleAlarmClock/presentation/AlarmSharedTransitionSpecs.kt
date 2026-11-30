package com.coolApps.MultipleAlarmClock.presentation

import androidx.compose.animation.BoundsTransform
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MotionScheme
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp

val AlarmCardActiveCorner = 48.dp
val AlarmCardInactiveCorner = 28.dp

const val AlarmContainerZIndex = 0f
const val AlarmTimeZIndex = 1f

// High-damping spring unfolds the card cleanly without overshooting viewport edges
private val AlarmContainerSpatialSpec = spring<Rect>(
	dampingRatio = 0.90f,
	stiffness = 380f
)

// Critically damped so corner radius never overshoots below 0.dp
val AlarmCornerSpatialSpec = spring<Dp>(
	dampingRatio = Spring.DampingRatioNoBouncy,
	stiffness = 380f
)

// Slightly looser than the container so start/end times visibly glide into place as the card unfolds
private val AlarmTimeSpatialSpec = spring<Rect>(
	dampingRatio = 0.86f,
	stiffness = 350f
)

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
private val ExpressiveFastEffectsSpec = MotionScheme.expressive().fastEffectsSpec<Float>()

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
private val ExpressiveDefaultEffectsSpec = MotionScheme.expressive().defaultEffectsSpec<Float>()

@OptIn(ExperimentalSharedTransitionApi::class)
val AlarmContainerBoundsTransform = BoundsTransform { _, _ -> AlarmContainerSpatialSpec }

@OptIn(ExperimentalSharedTransitionApi::class)
val AlarmTimeBoundsTransform = BoundsTransform { _, _ -> AlarmTimeSpatialSpec }

val AlarmSharedEnterTransition = fadeIn(animationSpec = ExpressiveDefaultEffectsSpec)
val AlarmSharedExitTransition = fadeOut(animationSpec = ExpressiveFastEffectsSpec)

// Symmetric fade keeps time digits bright and readable throughout both forward and return flight
val AlarmTimeEnterTransition = fadeIn(animationSpec = ExpressiveDefaultEffectsSpec)
val AlarmTimeExitTransition = fadeOut(animationSpec = ExpressiveDefaultEffectsSpec)

val AlarmScreenEnterTransition = fadeIn(animationSpec = ExpressiveDefaultEffectsSpec)
val AlarmScreenExitTransition = fadeOut(animationSpec = ExpressiveFastEffectsSpec)

val AlarmEditorTopBarEnterTransition = fadeIn(
	animationSpec = tween(durationMillis = 200, delayMillis = 60, easing = FastOutSlowInEasing)
)

val AlarmEditorBodyChromeEnterTransition = fadeIn(
	animationSpec = tween(durationMillis = 220, delayMillis = 70, easing = FastOutSlowInEasing)
) + slideInVertically(
	initialOffsetY = { it / 16 },
	animationSpec = spring<IntOffset>(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = 420f)
)

// Exit relies on the parent sharedBounds fadeOut so predictive-back stays visible through the gesture
val AlarmEditorChromeExitTransition = ExitTransition.None
