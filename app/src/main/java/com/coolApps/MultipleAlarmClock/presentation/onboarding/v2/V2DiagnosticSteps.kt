package com.coolApps.MultipleAlarmClock.presentation.onboarding.v2

import androidx.annotation.StringRes
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberSliderState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.coolApps.MultipleAlarmClock.R
import com.coolApps.MultipleAlarmClock.presentation.onboarding.components.OnboardingChoiceCard
import com.coolApps.MultipleAlarmClock.presentation.onboarding.components.ScallopedSunBadge
import kotlin.math.roundToInt

private const val PULSE_DURATION_MS = 1_600
private const val PULSE_MIN_SCALE = 0.94f
private const val PULSE_MAX_SCALE = 1.07f
private const val SLIDER_MAX_INDEX = 3
private const val MUTED_LEVEL_THRESHOLD = 2

private val SABOTEUR_OPTIONS = listOf(
	R.string.onb_b2_s3_opt_1_title to R.string.onb_b2_s3_opt_1_sub,
	R.string.onb_b2_s3_opt_2_title to R.string.onb_b2_s3_opt_2_sub,
	R.string.onb_b2_s3_opt_3_title to R.string.onb_b2_s3_opt_3_sub,
	R.string.onb_b2_s3_opt_4_title to R.string.onb_b2_s3_opt_4_sub,
)

@Composable
internal fun V2HookStep(modifier: Modifier = Modifier) {
	val transition = rememberInfiniteTransition(label = "v2SunPulse")
	val pulseScale by transition.animateFloat(
		initialValue = PULSE_MIN_SCALE,
		targetValue = PULSE_MAX_SCALE,
		animationSpec = infiniteRepeatable(
			animation = tween(durationMillis = PULSE_DURATION_MS),
			repeatMode = RepeatMode.Reverse,
		),
		label = "v2SunScale",
	)

	Column(
		modifier = modifier
			.fillMaxSize()
			.verticalScroll(rememberScrollState())
			.padding(horizontal = 24.dp, vertical = 28.dp),
		horizontalAlignment = Alignment.CenterHorizontally,
		verticalArrangement = Arrangement.spacedBy(20.dp, Alignment.CenterVertically),
	) {
		ScallopedSunBadge(
			size = 96.dp,
			color = MaterialTheme.colorScheme.tertiary,
			modifier = Modifier.graphicsLayer {
				scaleX = pulseScale
				scaleY = pulseScale
			},
		)
		Surface(
			shape = CircleShape,
			color = MaterialTheme.colorScheme.primaryContainer,
		) {
			Text(
				text = stringResource(R.string.onb_b2_s1_chain),
				style = MaterialTheme.typography.titleMedium,
				color = MaterialTheme.colorScheme.onPrimaryContainer,
				modifier = Modifier.padding(horizontal = 20.dp, vertical = 10.dp),
			)
		}
		Text(
			text = stringResource(R.string.onb_b2_s1_title),
			style = MaterialTheme.typography.headlineMedium,
			textAlign = TextAlign.Center,
		)
		Text(
			text = stringResource(R.string.onb_b2_s1_subtitle),
			style = MaterialTheme.typography.bodyLarge,
			color = MaterialTheme.colorScheme.onSurfaceVariant,
			textAlign = TextAlign.Center,
		)
	}
}

@Composable
internal fun V2DeepSleepStep(
	deepSleepLevel: Int,
	onLevelChange: (Int) -> Unit,
	modifier: Modifier = Modifier,
) {
	Column(
		modifier = modifier
			.fillMaxSize()
			.verticalScroll(rememberScrollState())
			.padding(horizontal = 24.dp, vertical = 12.dp),
		verticalArrangement = Arrangement.spacedBy(20.dp),
	) {
		Text(
			text = stringResource(R.string.onb_b2_s2_title),
			style = MaterialTheme.typography.headlineMedium,
		)
		Text(
			text = stringResource(R.string.onb_b2_s2_subtitle),
			style = MaterialTheme.typography.bodyLarge,
			color = MaterialTheme.colorScheme.onSurfaceVariant,
		)
		Surface(
			shape = RoundedCornerShape(24.dp),
			color = MaterialTheme.colorScheme.primaryContainer,
			modifier = Modifier.fillMaxWidth(),
		) {
			Text(
				text = stringResource(deepSleepLabelRes(deepSleepLevel)),
				style = MaterialTheme.typography.titleMedium,
				color = MaterialTheme.colorScheme.onPrimaryContainer,
				modifier = Modifier.padding(20.dp),
			)
		}
		FourStopSlider(
			selectedStop = deepSleepLevel,
			minLabel = stringResource(R.string.onb_b2_s2_min),
			maxLabel = stringResource(R.string.onb_b2_s2_max),
			onStopChange = onLevelChange,
		)
	}
}

@Composable
internal fun V2SaboteurStep(
	selectedIndex: Int,
	onSelectSaboteur: (Int) -> Unit,
	modifier: Modifier = Modifier,
) {
	Column(
		modifier = modifier
			.fillMaxSize()
			.verticalScroll(rememberScrollState())
			.padding(horizontal = 24.dp, vertical = 12.dp),
		verticalArrangement = Arrangement.spacedBy(12.dp),
	) {
		Text(
			text = stringResource(R.string.onb_b2_s3_title),
			style = MaterialTheme.typography.headlineMedium,
		)
		Text(
			text = stringResource(R.string.onb_b2_s3_subtitle),
			style = MaterialTheme.typography.bodyLarge,
			color = MaterialTheme.colorScheme.onSurfaceVariant,
		)
		SABOTEUR_OPTIONS.forEachIndexed { index, (titleRes, subRes) ->
			OnboardingChoiceCard(
				title = stringResource(titleRes),
				subtitle = stringResource(subRes),
				isSelected = selectedIndex == index,
				onClick = { onSelectSaboteur(index) },
			)
		}
	}
}

@Composable
internal fun V2VolumeTrapStep(
	volumeTrapLevel: Int,
	onLevelChange: (Int) -> Unit,
	modifier: Modifier = Modifier,
) {
	Column(
		modifier = modifier
			.fillMaxSize()
			.verticalScroll(rememberScrollState())
			.padding(horizontal = 24.dp, vertical = 12.dp),
		verticalArrangement = Arrangement.spacedBy(20.dp),
	) {
		Text(
			text = stringResource(R.string.onb_b2_s4_title),
			style = MaterialTheme.typography.headlineMedium,
		)
		Text(
			text = stringResource(R.string.onb_b2_s4_subtitle),
			style = MaterialTheme.typography.bodyLarge,
			color = MaterialTheme.colorScheme.onSurfaceVariant,
		)
		V2VolumeStatusBadge(isMutedSide = volumeTrapLevel >= MUTED_LEVEL_THRESHOLD)
		FourStopSlider(
			selectedStop = volumeTrapLevel,
			minLabel = stringResource(R.string.onb_b2_s4_min),
			maxLabel = stringResource(R.string.onb_b2_s4_max),
			onStopChange = onLevelChange,
		)
	}
}

@Composable
private fun V2VolumeStatusBadge(
	isMutedSide: Boolean,
	modifier: Modifier = Modifier,
) {
	val badgeBg by animateColorAsState(
		targetValue = if (isMutedSide) {
			MaterialTheme.colorScheme.errorContainer
		} else {
			MaterialTheme.colorScheme.secondaryContainer
		},
		label = "v2VolumeBadgeBg",
	)
	val badgeFg by animateColorAsState(
		targetValue = if (isMutedSide) {
			MaterialTheme.colorScheme.onErrorContainer
		} else {
			MaterialTheme.colorScheme.onSecondaryContainer
		},
		label = "v2VolumeBadgeFg",
	)

	Surface(
		shape = RoundedCornerShape(24.dp),
		color = badgeBg,
		contentColor = badgeFg,
		modifier = modifier.fillMaxWidth(),
	) {
		Row(
			modifier = Modifier.padding(20.dp),
			verticalAlignment = Alignment.CenterVertically,
			horizontalArrangement = Arrangement.spacedBy(14.dp),
		) {
			Icon(
				imageVector = if (isMutedSide) {
					Icons.AutoMirrored.Rounded.VolumeOff
				} else {
					Icons.AutoMirrored.Rounded.VolumeUp
				},
				contentDescription = null,
				modifier = Modifier.size(32.dp),
			)
			Text(
				text = stringResource(
					if (isMutedSide) R.string.onb_b2_s4_badge_muted else R.string.onb_b2_s4_badge_high,
				),
				style = MaterialTheme.typography.titleMedium,
			)
		}
	}
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun FourStopSlider(
	selectedStop: Int,
	minLabel: String,
	maxLabel: String,
	onStopChange: (Int) -> Unit,
	modifier: Modifier = Modifier,
) {
	val clamped = selectedStop.coerceIn(minimumValue = 0, maximumValue = SLIDER_MAX_INDEX)
	val normalized = clamped.toFloat() / SLIDER_MAX_INDEX.toFloat()
	val sliderState = rememberSliderState(value = normalized, steps = SLIDER_MAX_INDEX - 1)
	sliderState.value = normalized

	Column(
		modifier = modifier.fillMaxWidth(),
		verticalArrangement = Arrangement.spacedBy(8.dp),
	) {
		Slider(
			state = sliderState,
			onValueChange = { fraction ->
				val nextStop = (fraction * SLIDER_MAX_INDEX).roundToInt()
					.coerceIn(minimumValue = 0, maximumValue = SLIDER_MAX_INDEX)
				if (nextStop != clamped) {
					onStopChange(nextStop)
				}
			},
			modifier = Modifier.fillMaxWidth(),
		)
		Row(
			modifier = Modifier.fillMaxWidth(),
			horizontalArrangement = Arrangement.SpaceBetween,
		) {
			Text(
				text = minLabel,
				style = MaterialTheme.typography.labelMedium,
				color = MaterialTheme.colorScheme.onSurfaceVariant,
			)
			Text(
				text = maxLabel,
				style = MaterialTheme.typography.labelMedium,
				color = MaterialTheme.colorScheme.onSurfaceVariant,
			)
		}
	}
}

@StringRes
private fun deepSleepLabelRes(level: Int): Int = when (level) {
	0 -> R.string.onb_b2_s2_level_1
	1 -> R.string.onb_b2_s2_level_2
	2 -> R.string.onb_b2_s2_level_3
	else -> R.string.onb_b2_s2_level_4
}
