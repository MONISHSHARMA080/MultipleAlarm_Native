package com.coolApps.MultipleAlarmClock.presentation.onboarding.flow2

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.coolApps.MultipleAlarmClock.R
import com.coolApps.MultipleAlarmClock.presentation.onboarding.common.InlineWakeTimePicker
import com.coolApps.MultipleAlarmClock.presentation.onboarding.components.OnboardingChoiceCard
import com.coolApps.MultipleAlarmClock.presentation.onboarding.shared.MorningTrap

private val WELCOME_PREVIEW_TIMES = listOf("7:00 AM", "7:05 AM", "7:10 AM")

private data class SleepDepthTier(
	val bucket: Int,
	@param:StringRes val labelRes: Int,
	val intervalMinutes: Long,
	val windowMinutes: Int,
)

private val SLEEP_DEPTH_TIERS = listOf(
	SleepDepthTier(bucket = 0, labelRes = R.string.onb_a2_depth_tier_1_label, intervalMinutes = 10L, windowMinutes = 20),
	SleepDepthTier(bucket = 1, labelRes = R.string.onb_a2_depth_tier_2_label, intervalMinutes = 5L, windowMinutes = 25),
	SleepDepthTier(bucket = 2, labelRes = R.string.onb_a2_depth_tier_3_label, intervalMinutes = 3L, windowMinutes = 30),
	SleepDepthTier(bucket = 3, labelRes = R.string.onb_a2_depth_tier_4_label, intervalMinutes = 2L, windowMinutes = 30),
)

@Composable
internal fun CascadeWelcomeStep(modifier: Modifier = Modifier) {
	Column(
		modifier = modifier
			.fillMaxSize()
			.verticalScroll(rememberScrollState())
			.padding(horizontal = 24.dp, vertical = 24.dp),
		verticalArrangement = Arrangement.spacedBy(20.dp),
	) {
		Text(
			text = stringResource(R.string.onb_a2_welcome_title),
			style = MaterialTheme.typography.headlineLarge,
			color = MaterialTheme.colorScheme.onSurface,
		)
		Text(
			text = stringResource(R.string.onb_a2_welcome_subtitle),
			style = MaterialTheme.typography.bodyLarge,
			color = MaterialTheme.colorScheme.onSurfaceVariant,
		)
		Surface(
			shape = RoundedCornerShape(24.dp),
			color = MaterialTheme.colorScheme.surfaceContainerLow,
			modifier = Modifier.fillMaxWidth(),
		) {
			Row(
				modifier = Modifier
					.fillMaxWidth()
					.padding(horizontal = 16.dp, vertical = 20.dp),
				horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
				verticalAlignment = Alignment.CenterVertically,
			) {
				WELCOME_PREVIEW_TIMES.forEach { time ->
					Surface(
						shape = CircleShape,
						color = MaterialTheme.colorScheme.primaryContainer,
						contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
					) {
						Text(
							text = time,
							style = MaterialTheme.typography.labelLarge,
							modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
						)
					}
				}
			}
		}
	}
}

@Composable
internal fun CascadeSleepDepthStep(
	selectedBucket: Int?,
	onSelectBucket: (bucket: Int, intervalMinutes: Long, windowMinutes: Int) -> Unit,
	modifier: Modifier = Modifier,
) {
	Column(
		modifier = modifier
			.fillMaxSize()
			.verticalScroll(rememberScrollState())
			.padding(horizontal = 24.dp, vertical = 16.dp),
		verticalArrangement = Arrangement.spacedBy(16.dp),
	) {
		Text(
			text = stringResource(R.string.onb_a2_depth_headline),
			style = MaterialTheme.typography.headlineLarge,
			color = MaterialTheme.colorScheme.onSurface,
		)
		Text(
			text = stringResource(R.string.onb_a2_depth_subtitle),
			style = MaterialTheme.typography.bodyLarge,
			color = MaterialTheme.colorScheme.onSurfaceVariant,
		)
		SLEEP_DEPTH_TIERS.forEach { tier ->
			OnboardingChoiceCard(
				title = stringResource(tier.labelRes),
				isSelected = selectedBucket == tier.bucket,
				onClick = { onSelectBucket(tier.bucket, tier.intervalMinutes, tier.windowMinutes) },
			)
		}
	}
}

@Composable
internal fun CascadeMorningEnemyStep(
	selectedTrap: MorningTrap?,
	onSelectTrap: (MorningTrap) -> Unit,
	modifier: Modifier = Modifier,
) {
	Column(
		modifier = modifier
			.fillMaxSize()
			.verticalScroll(rememberScrollState())
			.padding(horizontal = 24.dp, vertical = 16.dp),
		verticalArrangement = Arrangement.spacedBy(14.dp),
	) {
		Text(
			text = stringResource(R.string.onb_a2_enemy_headline),
			style = MaterialTheme.typography.headlineLarge,
			color = MaterialTheme.colorScheme.onSurface,
		)
		Text(
			text = stringResource(R.string.onb_a2_enemy_subtitle),
			style = MaterialTheme.typography.bodyLarge,
			color = MaterialTheme.colorScheme.onSurfaceVariant,
		)
		MorningTrap.entries.forEach { trap ->
			OnboardingChoiceCard(
				title = stringResource(trap.labelRes),
				subtitle = stringResource(trap.descriptionRes),
				isSelected = selectedTrap == trap,
				onClick = { onSelectTrap(trap) },
			)
		}
	}
}

@Composable
internal fun CascadeWakeTimeStep(
	hour: Int,
	minute: Int,
	onTimeChange: (hour: Int, minute: Int) -> Unit,
	modifier: Modifier = Modifier,
) {
	Column(
		modifier = modifier
			.fillMaxSize()
			.verticalScroll(rememberScrollState())
			.padding(horizontal = 24.dp, vertical = 16.dp),
		verticalArrangement = Arrangement.spacedBy(20.dp),
	) {
		Text(
			text = stringResource(R.string.onb_common_wake_time_title),
			style = MaterialTheme.typography.headlineLarge,
			color = MaterialTheme.colorScheme.onSurface,
		)
		Text(
			text = stringResource(R.string.onb_common_wake_time_subtitle),
			style = MaterialTheme.typography.bodyLarge,
			color = MaterialTheme.colorScheme.onSurfaceVariant,
		)
		InlineWakeTimePicker(
			initialHour = hour,
			initialMinute = minute,
			onTimeChange = onTimeChange,
		)
	}
}
