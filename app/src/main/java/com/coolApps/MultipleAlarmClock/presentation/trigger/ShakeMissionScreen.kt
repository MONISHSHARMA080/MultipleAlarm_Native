package com.coolApps.MultipleAlarmClock.presentation.trigger

import android.view.HapticFeedbackConstants
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.AnimationSpec
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.toShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.coolApps.MultipleAlarmClock.R
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.sin

private val SHAKE_EMBLEM_SIZE = 216.dp
private val SHAKE_RING_BASE_SIZE = 248.dp
private val SHAKE_COUNTER_FONT_SIZE = 76.sp
private val SHAKE_CUE_PADDING_BOTTOM = 16.dp
private const val SHAKE_JOLT_DEGREES = 9f
private const val SHAKE_PROGRESS_ROTATION = 45f
private const val SHAKE_PULSE_SCALE = 0.12f
private const val SHAKE_WAVE_BASE_DP = 10f
private const val SHAKE_WAVE_JOLT_DP = 14f
private const val SHAKE_WAVE_MIN_FACTOR = 0.35f
private const val SHAKE_WAVE_EDGE_FACTOR = 0.65f
private const val SHAKE_WAVE_MIDPOINT = 0.5f
private const val SHAKE_WAVE_PHASE_STEP = 1.15f
private const val SHAKE_WAVE_JOLT_PHASE = 1.4f
private const val SHAKE_WAVE_SAMPLES = 36
private const val SHAKE_IDLE_CUE_ALPHA = 0.85f
private const val SHAKE_ACTIVE_CUE_ALPHA = 0.65f
private const val SHAKE_TOP_WAVE_THRESHOLD = 0.78f
private const val RING_EXPANSION_FACTOR = 0.22f
private const val RING_MAX_ALPHA = 0.45f
private const val RING_MIN_PULSE = 0.01f
private const val RING_STROKE_DP = 4f

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun ShakeMissionScreen(
	state: AlarmRingingUiState.ShakeMission,
	modifier: Modifier = Modifier,
) {
	val view = LocalView.current
	val targetShakes = state.targetShakes.coerceAtLeast(1)
	val rawProgress = (state.currentShakes.toFloat() / targetShakes).coerceIn(minimumValue = 0f, maximumValue = 1f)
	val spatialSpec = MaterialTheme.motionScheme.fastSpatialSpec<Float>()
	val defaultSpatialSpec = MaterialTheme.motionScheme.defaultSpatialSpec<Float>()
	val animatedProgress = animateFloatAsState(
		targetValue = rawProgress,
		animationSpec = spatialSpec,
		label = "shakeProgress",
	)
	val jolt = remember { Animatable(0f) }
	val pulse = remember { Animatable(0f) }
	var lastHandledShakes by rememberSaveable { mutableIntStateOf(state.currentShakes) }

	LaunchedEffect(state.currentShakes) {
		if (state.currentShakes > lastHandledShakes) {
			view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
			val direction = if (state.currentShakes % 2 == 0) 1f else -1f
			launch { pulseToRest(jolt, direction, spatialSpec) }
			launch { pulseToRest(pulse, 1f, defaultSpatialSpec) }
		}
		lastHandledShakes = state.currentShakes
	}

	Scaffold(
		modifier = modifier.fillMaxSize(),
		contentWindowInsets = WindowInsets.safeDrawing,
		containerColor = MaterialTheme.colorScheme.surface,
	) { innerPadding ->
		Box(modifier = Modifier.fillMaxSize()) {
			ShakeRisingBackdrop(
				progress = { animatedProgress.value },
				jolt = { jolt.value },
				shakeCount = state.currentShakes,
				fillColor = MaterialTheme.colorScheme.primaryContainer,
				modifier = Modifier.fillMaxSize(),
			)
			ShakeMissionContent(
				state = state,
				progress = { animatedProgress.value },
				jolt = { jolt.value },
				pulse = { pulse.value },
				isTopSubmerged = rawProgress >= SHAKE_TOP_WAVE_THRESHOLD,
				modifier = Modifier
					.fillMaxSize()
					.padding(innerPadding),
			)
		}
	}
}

@Composable
private fun ShakeMissionContent(
	state: AlarmRingingUiState.ShakeMission,
	progress: () -> Float,
	jolt: () -> Float,
	pulse: () -> Float,
	isTopSubmerged: Boolean,
	modifier: Modifier = Modifier,
) {
	val remaining = (state.targetShakes - state.currentShakes).coerceAtLeast(0)
	Column(
		modifier = modifier.padding(horizontal = MISSION_SCREEN_PADDING_H, vertical = MISSION_SCREEN_PADDING_V),
		horizontalAlignment = Alignment.CenterHorizontally,
		verticalArrangement = Arrangement.SpaceBetween,
	) {
		MissionTopBar(
			currentStep = state.currentShakes,
			totalSteps = state.targetShakes,
			message = state.message,
			showStepBar = false,
			messageColor = if (isTopSubmerged) {
				MaterialTheme.colorScheme.onPrimaryContainer
			} else {
				MaterialTheme.colorScheme.onSurfaceVariant
			},
			modifier = Modifier.widthIn(max = MISSION_MAX_WIDTH),
		)
		ShakeHeroCounter(
			remaining = remaining,
			progress = progress,
			jolt = jolt,
			pulse = pulse,
		)
		ShakeBottomCue(hasStarted = state.currentShakes > 0)
	}
}

@Composable
private fun ShakeRisingBackdrop(
	progress: () -> Float,
	jolt: () -> Float,
	shakeCount: Int,
	fillColor: Color,
	modifier: Modifier = Modifier,
) {
	val path = remember { Path() }
	Canvas(modifier = modifier) {
		val currentProgress = progress()
		if (currentProgress <= 0f) return@Canvas
		val currentJolt = jolt()
		val fillTop = size.height * (1f - currentProgress)
		val edgeFade = (1f - abs(currentProgress - SHAKE_WAVE_MIDPOINT) * 2f)
			.coerceIn(minimumValue = 0f, maximumValue = 1f)
		val baseAmp = SHAKE_WAVE_BASE_DP.dp.toPx() + abs(currentJolt) * SHAKE_WAVE_JOLT_DP.dp.toPx()
		val waveAmp = baseAmp * (SHAKE_WAVE_MIN_FACTOR + SHAKE_WAVE_EDGE_FACTOR * edgeFade)
		val phase = shakeCount * SHAKE_WAVE_PHASE_STEP + currentJolt * SHAKE_WAVE_JOLT_PHASE
		path.reset()
		path.moveTo(x = 0f, y = size.height)
		path.lineTo(x = 0f, y = fillTop)
		for (step in 0..SHAKE_WAVE_SAMPLES) {
			val fraction = step.toFloat() / SHAKE_WAVE_SAMPLES
			val x = size.width * fraction
			val y = fillTop + sin(fraction * 2.0 * PI + phase).toFloat() * waveAmp
			path.lineTo(x = x, y = y)
		}
		path.lineTo(x = size.width, y = size.height)
		path.close()
		drawPath(path = path, color = fillColor)
	}
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun ShakeHeroCounter(
	remaining: Int,
	progress: () -> Float,
	jolt: () -> Float,
	pulse: () -> Float,
	modifier: Modifier = Modifier,
) {
	val remainingDesc = pluralStringResource(id = R.plurals.mission_shake_remaining_desc, count = remaining, remaining)
	val slideSpec = MaterialTheme.motionScheme.fastSpatialSpec<IntOffset>()
	val fadeSpec = MaterialTheme.motionScheme.fastEffectsSpec<Float>()

	Box(
		modifier = modifier
			.size(SHAKE_RING_BASE_SIZE)
			.semantics(mergeDescendants = true) { contentDescription = remainingDesc },
		contentAlignment = Alignment.Center,
	) {
		ShakeRippleRing(pulse = pulse, modifier = Modifier.fillMaxSize())
		Box(
			modifier = Modifier
				.size(SHAKE_EMBLEM_SIZE)
				.graphicsLayer {
					val scale = 1f + pulse() * SHAKE_PULSE_SCALE
					scaleX = scale
					scaleY = scale
					rotationZ = progress() * SHAKE_PROGRESS_ROTATION + jolt() * SHAKE_JOLT_DEGREES
				}
				.background(
					color = MaterialTheme.colorScheme.primary,
					shape = MaterialShapes.SoftBurst.toShape(),
				),
		)
		AnimatedContent(
			targetState = remaining,
			transitionSpec = {
				(slideInVertically(animationSpec = slideSpec) { height -> height / 2 } + fadeIn(fadeSpec))
					.togetherWith(
						slideOutVertically(animationSpec = slideSpec) { height -> -height / 2 } + fadeOut(fadeSpec),
					)
			},
			label = "shakeRemainingCount",
		) { count ->
			Text(
				text = count.toString(),
				style = MaterialTheme.typography.displayLarge.copy(
					fontSize = SHAKE_COUNTER_FONT_SIZE,
					lineHeight = SHAKE_COUNTER_FONT_SIZE,
					fontWeight = FontWeight.Black,
					fontFeatureSettings = "tnum",
				),
				color = MaterialTheme.colorScheme.onPrimary,
			)
		}
	}
}

@Composable
private fun ShakeRippleRing(
	pulse: () -> Float,
	modifier: Modifier = Modifier,
) {
	val ringColor = MaterialTheme.colorScheme.primary
	Canvas(modifier = modifier) {
		val currentPulse = pulse()
		if (currentPulse > RING_MIN_PULSE) {
			val expand = 1f - currentPulse
			val baseRadius = SHAKE_EMBLEM_SIZE.toPx() / 2f
			val radius = baseRadius + expand * baseRadius * RING_EXPANSION_FACTOR
			drawCircle(
				color = ringColor.copy(alpha = currentPulse * RING_MAX_ALPHA),
				radius = radius,
				style = Stroke(width = RING_STROKE_DP.dp.toPx()),
			)
		}
	}
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun ShakeBottomCue(
	hasStarted: Boolean,
	modifier: Modifier = Modifier,
) {
	val alpha by animateFloatAsState(
		targetValue = if (hasStarted) SHAKE_ACTIVE_CUE_ALPHA else SHAKE_IDLE_CUE_ALPHA,
		animationSpec = MaterialTheme.motionScheme.defaultEffectsSpec(),
		label = "shakeCueAlpha",
	)
	val cueColor by animateColorAsState(
		targetValue = if (hasStarted) {
			MaterialTheme.colorScheme.onPrimaryContainer
		} else {
			MaterialTheme.colorScheme.onSurfaceVariant
		},
		animationSpec = MaterialTheme.motionScheme.defaultEffectsSpec(),
		label = "shakeCueColor",
	)
	Text(
		text = stringResource(R.string.mission_shake_cue),
		style = MaterialTheme.typography.titleMedium,
		color = cueColor,
		modifier = modifier
			.padding(bottom = SHAKE_CUE_PADDING_BOTTOM)
			.graphicsLayer { this.alpha = alpha },
	)
}

private suspend fun pulseToRest(
	animatable: Animatable<Float, *>,
	peak: Float,
	spec: AnimationSpec<Float>,
) {
	try {
		animatable.snapTo(peak)
		animatable.animateTo(0f, animationSpec = spec)
	} finally {
		withContext(NonCancellable) { animatable.snapTo(0f) }
	}
}
