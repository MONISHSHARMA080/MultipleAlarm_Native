package com.coolApps.MultipleAlarmClock.presentation.onboarding.v1

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import com.coolApps.MultipleAlarmClock.R
import com.coolApps.MultipleAlarmClock.presentation.onboarding.expressive.ExpressiveOnboardingState
import com.coolApps.MultipleAlarmClock.presentation.onboarding.expressive.ExpressiveWeekdayChips
import com.coolApps.MultipleAlarmClock.presentation.onboarding.expressive.ScallopedSunBadge
import com.coolApps.MultipleAlarmClock.presentation.onboarding.expressive.SoundShifterPreview
import com.coolApps.MultipleAlarmClock.presentation.onboarding.expressive.formattedWindow
import com.coolApps.MultipleAlarmClock.presentation.onboarding.expressive.ringCount
import java.time.DayOfWeek

private const val CLUTTER_COUNT_LIGHT = 2
private const val CLUTTER_COUNT_MEDIUM = 5
private const val CLUTTER_COUNT_HEAVY = 8
private const val CLUTTER_COUNT_EXTREME = 12
private const val NEW_COLUMN_WEIGHT = 1.2f

@Composable
internal fun V1MirrorStep(
	state: ExpressiveOnboardingState,
	modifier: Modifier = Modifier,
) {
	Column(
		modifier = modifier
			.fillMaxSize()
			.verticalScroll(rememberScrollState())
			.padding(horizontal = 24.dp, vertical = 12.dp),
		horizontalAlignment = Alignment.CenterHorizontally,
		verticalArrangement = Arrangement.spacedBy(18.dp),
	) {
		ScallopedSunBadge(size = 72.dp, color = MaterialTheme.colorScheme.tertiary)
		Text(
			text = stringResource(R.string.onb_b1_s4_title),
			style = MaterialTheme.typography.headlineMedium,
			textAlign = TextAlign.Center,
		)
		Text(
			text = stringResource(reflectionResForBucket(state.alarmCountBucket)),
			style = MaterialTheme.typography.bodyLarge,
			color = MaterialTheme.colorScheme.onSurfaceVariant,
			textAlign = TextAlign.Center,
		)
		V1ComparisonCard(state = state)
	}
}

@Composable
private fun V1ComparisonCard(
	state: ExpressiveOnboardingState,
	modifier: Modifier = Modifier,
) {
	val clutteredCount = clutteredCountForBucket(state.alarmCountBucket)
	Surface(
		shape = RoundedCornerShape(28.dp),
		color = MaterialTheme.colorScheme.surfaceContainerLow,
		modifier = modifier.fillMaxWidth(),
	) {
		Row(
			modifier = Modifier
				.fillMaxWidth()
				.padding(20.dp),
			horizontalArrangement = Arrangement.spacedBy(14.dp),
			verticalAlignment = Alignment.CenterVertically,
		) {
			Column(
				modifier = Modifier.weight(1f),
				verticalArrangement = Arrangement.spacedBy(4.dp),
			) {
				Text(
					text = stringResource(R.string.onb_b1_s4_old_label),
					style = MaterialTheme.typography.labelMedium,
					color = MaterialTheme.colorScheme.error,
				)
				Text(
					text = stringResource(R.string.onb_b1_s4_old_count, clutteredCount),
					style = MaterialTheme.typography.titleMedium,
					textDecoration = TextDecoration.LineThrough,
					color = MaterialTheme.colorScheme.onSurfaceVariant,
				)
			}
			V1AwakeWaveColumn(
				state = state,
				modifier = Modifier.weight(NEW_COLUMN_WEIGHT),
			)
		}
	}
}

@Composable
private fun V1AwakeWaveColumn(
	state: ExpressiveOnboardingState,
	modifier: Modifier = Modifier,
) {
	Surface(
		shape = RoundedCornerShape(20.dp),
		color = MaterialTheme.colorScheme.primaryContainer,
		modifier = modifier,
	) {
		Column(
			modifier = Modifier.padding(14.dp),
			verticalArrangement = Arrangement.spacedBy(4.dp),
		) {
			Text(
				text = stringResource(R.string.onb_b1_s4_new_label),
				style = MaterialTheme.typography.labelMedium,
				color = MaterialTheme.colorScheme.primary,
			)
			Text(
				text = stringResource(R.string.onb_b1_s4_new_title),
				style = MaterialTheme.typography.titleMedium,
				color = MaterialTheme.colorScheme.onPrimaryContainer,
			)
			Text(
				text = stringResource(
					R.string.onb_b1_s4_new_detail,
					state.formattedWindow(),
					state.ringCount(),
					state.intervalMinutes,
				),
				style = MaterialTheme.typography.bodySmall,
				color = MaterialTheme.colorScheme.onPrimaryContainer,
			)
		}
	}
}

@Composable
internal fun V1SoundTasteStep(
	isVolumeOverrideEnabled: Boolean,
	onSkipAudio: () -> Unit,
	modifier: Modifier = Modifier,
) {
	Column(
		modifier = modifier
			.fillMaxSize()
			.verticalScroll(rememberScrollState())
			.padding(horizontal = 24.dp, vertical = 12.dp),
		verticalArrangement = Arrangement.spacedBy(16.dp),
	) {
		Text(
			text = stringResource(R.string.onb_b1_s5_title),
			style = MaterialTheme.typography.headlineMedium,
		)
		Text(
			text = stringResource(R.string.onb_b1_s5_subtitle),
			style = MaterialTheme.typography.bodyLarge,
			color = MaterialTheme.colorScheme.onSurfaceVariant,
		)
		SoundShifterPreview(
			isVolumeOverrideEnabled = isVolumeOverrideEnabled,
			onSkipAudio = onSkipAudio,
		)
	}
}

@Composable
internal fun V1ArmAlarmStep(
	state: ExpressiveOnboardingState,
	onToggleDay: (DayOfWeek) -> Unit,
	modifier: Modifier = Modifier,
) {
	Column(
		modifier = modifier
			.fillMaxSize()
			.verticalScroll(rememberScrollState())
			.padding(horizontal = 24.dp, vertical = 12.dp),
		verticalArrangement = Arrangement.spacedBy(18.dp),
	) {
		Text(
			text = stringResource(R.string.onb_b1_s6_title),
			style = MaterialTheme.typography.headlineMedium,
		)
		Text(
			text = stringResource(R.string.onb_b1_s6_subtitle),
			style = MaterialTheme.typography.bodyLarge,
			color = MaterialTheme.colorScheme.onSurfaceVariant,
		)
		V1ArmSummaryCard(state = state)
		Text(
			text = stringResource(R.string.onb_b1_s6_days_label),
			style = MaterialTheme.typography.titleSmall,
		)
		ExpressiveWeekdayChips(
			selectedDays = state.selectedDays,
			onToggleDay = onToggleDay,
		)
	}
}

@Composable
private fun V1ArmSummaryCard(
	state: ExpressiveOnboardingState,
	modifier: Modifier = Modifier,
) {
	val featuresRes = when {
		state.isRandomSoundEnabled && state.isVolumeOverrideEnabled -> R.string.onb_b1_s6_summary_features_both
		state.isRandomSoundEnabled -> R.string.onb_b1_s6_summary_features_random
		state.isVolumeOverrideEnabled -> R.string.onb_b1_s6_summary_features_override
		else -> R.string.onb_b1_s6_summary_features_none
	}
	Surface(
		shape = RoundedCornerShape(28.dp),
		color = MaterialTheme.colorScheme.primaryContainer,
		modifier = modifier.fillMaxWidth(),
	) {
		Column(
			modifier = Modifier
				.fillMaxWidth()
				.padding(22.dp),
			verticalArrangement = Arrangement.spacedBy(8.dp),
		) {
			Text(
				text = state.formattedWindow(),
				style = MaterialTheme.typography.headlineSmall,
				color = MaterialTheme.colorScheme.onPrimaryContainer,
			)
			Text(
				text = stringResource(R.string.onb_b1_s6_summary_rings, state.ringCount(), state.intervalMinutes),
				style = MaterialTheme.typography.titleSmall,
				color = MaterialTheme.colorScheme.onPrimaryContainer,
			)
			Text(
				text = stringResource(featuresRes),
				style = MaterialTheme.typography.bodyMedium,
				color = MaterialTheme.colorScheme.onPrimaryContainer,
			)
		}
	}
}

@StringRes
private fun reflectionResForBucket(bucket: Int): Int = when (bucket) {
	0 -> R.string.onb_b1_s4_reflect_light
	1 -> R.string.onb_b1_s4_reflect_medium
	2 -> R.string.onb_b1_s4_reflect_heavy
	else -> R.string.onb_b1_s4_reflect_extreme
}

private fun clutteredCountForBucket(bucket: Int): Int = when (bucket) {
	0 -> CLUTTER_COUNT_LIGHT
	1 -> CLUTTER_COUNT_MEDIUM
	2 -> CLUTTER_COUNT_HEAVY
	else -> CLUTTER_COUNT_EXTREME
}
