package com.coolApps.MultipleAlarmClock.presentation.onboarding.v1

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.coolApps.MultipleAlarmClock.R
import com.coolApps.MultipleAlarmClock.presentation.onboarding.common.InlineWakeTimePicker
import com.coolApps.MultipleAlarmClock.presentation.onboarding.components.OnboardingChoiceCard

private data class AlarmCountOption(
	val bucket: Int,
	@param:StringRes val titleRes: Int,
	@param:StringRes val subtitleRes: Int,
	val intervalMinutes: Long,
	val windowMinutes: Int,
)

private val ALARM_COUNT_OPTIONS = listOf(
	AlarmCountOption(
		bucket = 0,
		titleRes = R.string.onb_b1_s1_bucket_1_title,
		subtitleRes = R.string.onb_b1_s1_bucket_1_sub,
		intervalMinutes = 10L,
		windowMinutes = 20,
	),
	AlarmCountOption(
		bucket = 1,
		titleRes = R.string.onb_b1_s1_bucket_2_title,
		subtitleRes = R.string.onb_b1_s1_bucket_2_sub,
		intervalMinutes = 5L,
		windowMinutes = 25,
	),
	AlarmCountOption(
		bucket = 2,
		titleRes = R.string.onb_b1_s1_bucket_3_title,
		subtitleRes = R.string.onb_b1_s1_bucket_3_sub,
		intervalMinutes = 3L,
		windowMinutes = 30,
	),
	AlarmCountOption(
		bucket = 3,
		titleRes = R.string.onb_b1_s1_bucket_4_title,
		subtitleRes = R.string.onb_b1_s1_bucket_4_sub,
		intervalMinutes = 2L,
		windowMinutes = 30,
	),
)

@Composable
internal fun V1AlarmCountStep(
	selectedBucket: Int?,
	onSelectBucket: (bucket: Int, intervalMinutes: Long, windowMinutes: Int) -> Unit,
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
			text = stringResource(R.string.onb_b1_s1_title),
			style = MaterialTheme.typography.headlineLarge,
			color = MaterialTheme.colorScheme.onSurface,
		)
		Text(
			text = stringResource(R.string.onb_b1_s1_subtitle),
			style = MaterialTheme.typography.bodyLarge,
			color = MaterialTheme.colorScheme.onSurfaceVariant,
		)
		ALARM_COUNT_OPTIONS.forEach { option ->
			OnboardingChoiceCard(
				title = stringResource(option.titleRes),
				subtitle = stringResource(option.subtitleRes),
				isSelected = selectedBucket == option.bucket,
				onClick = {
					onSelectBucket(option.bucket, option.intervalMinutes, option.windowMinutes)
				},
			)
		}
	}
}

@Composable
internal fun V1WakeTimeStep(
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
