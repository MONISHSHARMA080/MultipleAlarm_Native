package com.coolApps.MultipleAlarmClock.presentation.onboarding.v4

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberSliderState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.coolApps.MultipleAlarmClock.R
import com.coolApps.MultipleAlarmClock.presentation.onboarding.expressive.ExpressiveOnboardingState
import com.coolApps.MultipleAlarmClock.presentation.onboarding.expressive.ScallopedSunBadge
import com.coolApps.MultipleAlarmClock.presentation.onboarding.expressive.SoundShifterPreview
import com.coolApps.MultipleAlarmClock.presentation.onboarding.expressive.archetype
import kotlin.math.PI
import kotlin.math.roundToInt
import kotlin.math.sin

private const val FOG_COUNTER_ANIM_MS = 950
private const val WAVE_ANIM_MS = 1_600
private const val WAVE_SAMPLE_COUNT = 48
private const val MIN_OVERRIDE_VOLUME = 0.25f
private const val MAX_OVERRIDE_VOLUME = 1.0f
private const val VOLUME_SPAN = MAX_OVERRIDE_VOLUME - MIN_OVERRIDE_VOLUME
private const val PERCENT_SCALE = 100
private const val TWO_PI = (2.0 * PI).toFloat()

@Composable
internal fun V4SnoozeFogStep(
	state: ExpressiveOnboardingState,
	modifier: Modifier = Modifier,
) {
	val targetMornings = state.archetype().annualFogMornings
	val counter = remember(targetMornings) { Animatable(0f) }

	LaunchedEffect(targetMornings) {
		counter.animateTo(
			targetValue = targetMornings.toFloat(),
			animationSpec = tween(durationMillis = FOG_COUNTER_ANIM_MS, easing = FastOutSlowInEasing),
		)
	}

	Column(
		modifier = modifier
			.fillMaxSize()
			.verticalScroll(rememberScrollState())
			.padding(horizontal = 20.dp, vertical = 16.dp),
		horizontalAlignment = Alignment.CenterHorizontally,
		verticalArrangement = Arrangement.spacedBy(18.dp),
	) {
		Text(
			text = stringResource(R.string.onb_b4_s4_eyebrow),
			style = MaterialTheme.typography.labelLarge,
			color = MaterialTheme.colorScheme.primary,
		)
		Text(
			text = stringResource(R.string.onb_b4_s4_headline, counter.value.roundToInt()),
			style = MaterialTheme.typography.headlineMedium,
			textAlign = TextAlign.Center,
		)
		Text(
			text = stringResource(R.string.onb_b4_s4_body),
			style = MaterialTheme.typography.bodyLarge,
			color = MaterialTheme.colorScheme.onSurfaceVariant,
			textAlign = TextAlign.Center,
		)
		SnoozeFogInsightCard()
	}
}

@Composable
private fun SnoozeFogInsightCard(modifier: Modifier = Modifier) {
	Surface(
		modifier = modifier.fillMaxWidth(),
		shape = RoundedCornerShape(28.dp),
		color = MaterialTheme.colorScheme.surfaceContainerLow,
	) {
		Column(
			modifier = Modifier
				.fillMaxWidth()
				.padding(20.dp),
			verticalArrangement = Arrangement.spacedBy(8.dp),
		) {
			Text(
				text = stringResource(R.string.onb_b4_s4_card_title),
				style = MaterialTheme.typography.titleMedium,
			)
			Text(
				text = stringResource(R.string.onb_b4_s4_card_body),
				style = MaterialTheme.typography.bodyMedium,
				color = MaterialTheme.colorScheme.onSurfaceVariant,
			)
		}
	}
}

@Composable
internal fun V4ArchetypeMirrorStep(
	state: ExpressiveOnboardingState,
	modifier: Modifier = Modifier,
) {
	val archetype = state.archetype()
	Column(
		modifier = modifier
			.fillMaxSize()
			.verticalScroll(rememberScrollState())
			.padding(horizontal = 20.dp, vertical = 16.dp),
		horizontalAlignment = Alignment.CenterHorizontally,
		verticalArrangement = Arrangement.spacedBy(18.dp),
	) {
		Text(
			text = stringResource(R.string.onb_b4_s5_eyebrow),
			style = MaterialTheme.typography.labelLarge,
			color = MaterialTheme.colorScheme.primary,
		)
		ScallopedSunBadge(
			size = 76.dp,
			color = MaterialTheme.colorScheme.tertiary,
		)
		ArchetypeMirrorCard(
			title = stringResource(archetype.title),
			subtitle = stringResource(archetype.subtitle),
			recommendedWindow = archetype.recommendedWindowMin,
			recommendedInterval = archetype.recommendedIntervalMin,
		)
	}
}

@Composable
private fun ArchetypeMirrorCard(
	title: String,
	subtitle: String,
	recommendedWindow: Int,
	recommendedInterval: Long,
	modifier: Modifier = Modifier,
) {
	Surface(
		modifier = modifier.fillMaxWidth(),
		shape = RoundedCornerShape(28.dp),
		color = MaterialTheme.colorScheme.primaryContainer,
		contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
	) {
		Column(
			modifier = Modifier
				.fillMaxWidth()
				.padding(22.dp),
			horizontalAlignment = Alignment.CenterHorizontally,
			verticalArrangement = Arrangement.spacedBy(12.dp),
		) {
			Text(
				text = title,
				style = MaterialTheme.typography.headlineSmall,
				textAlign = TextAlign.Center,
			)
			Text(
				text = subtitle,
				style = MaterialTheme.typography.bodyLarge,
				textAlign = TextAlign.Center,
			)
			Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
				ArchetypePill(text = stringResource(R.string.onb_b4_s5_rec_window, recommendedWindow))
				ArchetypePill(text = stringResource(R.string.onb_b4_s5_rec_interval, recommendedInterval))
			}
		}
	}
}

@Composable
private fun ArchetypePill(
	text: String,
	modifier: Modifier = Modifier,
) {
	Surface(
		modifier = modifier,
		shape = CircleShape,
		color = MaterialTheme.colorScheme.surface,
		contentColor = MaterialTheme.colorScheme.onSurface,
	) {
		Text(
			text = text,
			style = MaterialTheme.typography.labelMedium,
			modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
		)
	}
}

@Composable
internal fun V4ScienceValidationStep(
	state: ExpressiveOnboardingState,
	modifier: Modifier = Modifier,
) {
	val archetype = state.archetype()
	val transition = rememberInfiniteTransition(label = "v4ScienceWave")
	val phase by transition.animateFloat(
		initialValue = 0f,
		targetValue = TWO_PI,
		animationSpec = infiniteRepeatable(
			animation = tween(durationMillis = WAVE_ANIM_MS),
			repeatMode = RepeatMode.Restart,
		),
		label = "v4WavePhase",
	)

	Column(
		modifier = modifier
			.fillMaxSize()
			.verticalScroll(rememberScrollState())
			.padding(horizontal = 20.dp, vertical = 12.dp),
		verticalArrangement = Arrangement.spacedBy(16.dp),
	) {
		V4StepHeader(
			title = stringResource(R.string.onb_b4_s6_title),
			subtitle = stringResource(R.string.onb_b4_s6_subtitle),
		)
		Row(
			modifier = Modifier.fillMaxWidth(),
			horizontalArrangement = Arrangement.spacedBy(12.dp),
		) {
			WaveComparisonCard(
				title = stringResource(R.string.onb_b4_s6_ordinary_label),
				caption = stringResource(R.string.onb_b4_s6_ordinary_caption),
				waveColor = MaterialTheme.colorScheme.outline,
				phase = phase,
				isFlatlining = true,
				modifier = Modifier.weight(1f),
			)
			WaveComparisonCard(
				title = stringResource(R.string.onb_b4_s6_awake_label),
				caption = stringResource(R.string.onb_b4_s6_awake_caption),
				waveColor = MaterialTheme.colorScheme.primary,
				phase = phase,
				isFlatlining = false,
				modifier = Modifier.weight(1f),
			)
		}
		Surface(
			modifier = Modifier.fillMaxWidth(),
			shape = RoundedCornerShape(24.dp),
			color = MaterialTheme.colorScheme.surfaceContainerLow,
		) {
			Text(
				text = stringResource(archetype.scienceFact),
				style = MaterialTheme.typography.bodyMedium,
				color = MaterialTheme.colorScheme.onSurfaceVariant,
				modifier = Modifier.padding(18.dp),
			)
		}
	}
}

@Composable
private fun WaveComparisonCard(
	title: String,
	caption: String,
	waveColor: Color,
	phase: Float,
	isFlatlining: Boolean,
	modifier: Modifier = Modifier,
) {
	Surface(
		modifier = modifier,
		shape = RoundedCornerShape(24.dp),
		color = MaterialTheme.colorScheme.surfaceContainerLow,
	) {
		Column(
			modifier = Modifier
				.fillMaxWidth()
				.padding(14.dp),
			verticalArrangement = Arrangement.spacedBy(10.dp),
		) {
			Text(text = title, style = MaterialTheme.typography.titleSmall)
			Canvas(
				modifier = Modifier
					.fillMaxWidth()
					.height(72.dp),
			) {
				drawAlertnessWave(color = waveColor, phase = phase, isFlatlining = isFlatlining)
			}
			Text(
				text = caption,
				style = MaterialTheme.typography.bodySmall,
				color = MaterialTheme.colorScheme.onSurfaceVariant,
			)
		}
	}
}

@Composable
internal fun V4SoundCheckStep(
	state: ExpressiveOnboardingState,
	onUpdateState: ((ExpressiveOnboardingState) -> ExpressiveOnboardingState) -> Unit,
	modifier: Modifier = Modifier,
) {
	Column(
		modifier = modifier
			.fillMaxSize()
			.verticalScroll(rememberScrollState())
			.padding(horizontal = 20.dp, vertical = 12.dp),
		verticalArrangement = Arrangement.spacedBy(16.dp),
	) {
		V4StepHeader(
			title = stringResource(R.string.onb_b4_s7_title),
			subtitle = stringResource(R.string.onb_b4_s7_subtitle),
		)
		SoundShifterPreview(
			isVolumeOverrideEnabled = state.isVolumeOverrideEnabled,
			onToggleVolumeOverride = { enabled ->
				onUpdateState { current -> current.copy(isVolumeOverrideEnabled = enabled) }
			},
		)
		V4VolumeOverrideCard(
			overrideVolume = state.overrideVolume,
			onVolumeChange = { vol ->
				onUpdateState { current -> current.copy(overrideVolume = vol) }
			},
		)
	}
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun V4VolumeOverrideCard(
	overrideVolume: Float,
	onVolumeChange: (Float) -> Unit,
	modifier: Modifier = Modifier,
) {
	val clampedVol = overrideVolume.coerceIn(
		minimumValue = MIN_OVERRIDE_VOLUME,
		maximumValue = MAX_OVERRIDE_VOLUME,
	)
	val normalized = ((clampedVol - MIN_OVERRIDE_VOLUME) / VOLUME_SPAN)
		.coerceIn(minimumValue = 0f, maximumValue = 1f)
	val volumeSliderState = rememberSliderState(value = normalized)
	volumeSliderState.value = normalized

	Surface(
		modifier = modifier.fillMaxWidth(),
		shape = RoundedCornerShape(24.dp),
		color = MaterialTheme.colorScheme.surfaceContainerLow,
	) {
		Column(
			modifier = Modifier
				.fillMaxWidth()
				.padding(horizontal = 18.dp, vertical = 14.dp),
			verticalArrangement = Arrangement.spacedBy(8.dp),
		) {
			Row(
				modifier = Modifier.fillMaxWidth(),
				horizontalArrangement = Arrangement.SpaceBetween,
			) {
				Text(
					text = stringResource(R.string.onb_b4_s7_volume_label),
					style = MaterialTheme.typography.titleSmall,
				)
				Text(
					text = stringResource(R.string.onb_b4_s7_volume_pct, (clampedVol * PERCENT_SCALE).roundToInt()),
					style = MaterialTheme.typography.labelLarge,
					color = MaterialTheme.colorScheme.primary,
				)
			}
			Slider(
				state = volumeSliderState,
				onValueChange = { fraction ->
					val mapped = (MIN_OVERRIDE_VOLUME + fraction * VOLUME_SPAN)
						.coerceIn(minimumValue = MIN_OVERRIDE_VOLUME, maximumValue = MAX_OVERRIDE_VOLUME)
					onVolumeChange(mapped)
				},
				modifier = Modifier.fillMaxWidth(),
			)
		}
	}
}

private fun DrawScope.drawAlertnessWave(
	color: Color,
	phase: Float,
	isFlatlining: Boolean,
) {
	val midY = size.height / 2f
	val maxAmp = size.height * 0.36f
	val path = Path()
	for (step in 0..WAVE_SAMPLE_COUNT) {
		val fraction = step.toFloat() / WAVE_SAMPLE_COUNT
		val x = size.width * fraction
		val amp = if (isFlatlining) {
			maxAmp * (1f - fraction * 0.88f)
		} else {
			maxAmp * (0.55f + 0.45f * sin(fraction * PI.toFloat()))
		}
		val freq = if (isFlatlining) 2.5f else 4.0f
		val y = midY - amp * sin(fraction * TWO_PI * freq - phase)
		if (step == 0) path.moveTo(x, y) else path.lineTo(x, y)
	}
	drawPath(
		path = path,
		color = color,
		style = Stroke(width = 4.dp.toPx(), cap = StrokeCap.Round),
	)
	drawLine(
		color = color.copy(alpha = 0.25f),
		start = Offset(x = 0f, y = midY),
		end = Offset(x = size.width, y = midY),
		strokeWidth = 1.dp.toPx(),
	)
}
