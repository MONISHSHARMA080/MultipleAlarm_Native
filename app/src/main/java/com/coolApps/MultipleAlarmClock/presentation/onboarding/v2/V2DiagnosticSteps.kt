package com.coolApps.MultipleAlarmClock.presentation.onboarding.v2

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.coolApps.MultipleAlarmClock.R
import com.coolApps.MultipleAlarmClock.presentation.onboarding.common.InlineWakeTimePicker
import com.coolApps.MultipleAlarmClock.presentation.onboarding.components.OnboardingChoiceCard

private data class DiagnosticChoice(
	val key: Int,
	@param:StringRes val titleRes: Int,
	@param:StringRes val subtitleRes: Int? = null,
	val intervalMinutes: Long = 5L,
	val windowMinutes: Int = 25,
)

private val SABOTEUR_OPTIONS = listOf(
	DiagnosticChoice(key = 0, titleRes = R.string.onb_b2_s3_opt_1_title, subtitleRes = R.string.onb_b2_s3_opt_1_sub),
	DiagnosticChoice(key = 1, titleRes = R.string.onb_b2_s3_opt_2_title, subtitleRes = R.string.onb_b2_s3_opt_2_sub),
	DiagnosticChoice(key = 2, titleRes = R.string.onb_b2_s3_opt_3_title, subtitleRes = R.string.onb_b2_s3_opt_3_sub),
	DiagnosticChoice(key = 3, titleRes = R.string.onb_b2_s3_opt_4_title, subtitleRes = R.string.onb_b2_s3_opt_4_sub),
)

private val DEPTH_OPTIONS = listOf(
	DiagnosticChoice(key = 1, titleRes = R.string.onb_b2_s2_level_1, intervalMinutes = 10L, windowMinutes = 20),
	DiagnosticChoice(key = 2, titleRes = R.string.onb_b2_s2_level_2, intervalMinutes = 5L, windowMinutes = 25),
	DiagnosticChoice(key = 3, titleRes = R.string.onb_b2_s2_level_3, intervalMinutes = 3L, windowMinutes = 30),
	DiagnosticChoice(key = 4, titleRes = R.string.onb_b2_s2_level_4, intervalMinutes = 2L, windowMinutes = 30),
)

@Composable
internal fun V2HookStep(modifier: Modifier = Modifier) {
	Column(
		modifier = modifier
			.fillMaxSize()
			.verticalScroll(rememberScrollState())
			.padding(horizontal = 24.dp, vertical = 24.dp),
		verticalArrangement = Arrangement.spacedBy(20.dp),
	) {
		Surface(
			shape = CircleShape,
			color = MaterialTheme.colorScheme.primaryContainer,
			contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
		) {
			Text(
				text = stringResource(R.string.onb_b2_s1_chain),
				style = MaterialTheme.typography.labelLarge,
				modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
			)
		}
		Text(
			text = stringResource(R.string.onb_b2_s1_title),
			style = MaterialTheme.typography.headlineLarge,
			color = MaterialTheme.colorScheme.onSurface,
		)
		Text(
			text = stringResource(R.string.onb_b2_s1_subtitle),
			style = MaterialTheme.typography.bodyLarge,
			color = MaterialTheme.colorScheme.onSurfaceVariant,
		)
	}
}

@Composable
internal fun V2SaboteurStep(
	selectedIndex: Int?,
	onSelect: (Int) -> Unit,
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
			text = stringResource(R.string.onb_b2_s3_title),
			style = MaterialTheme.typography.headlineLarge,
			color = MaterialTheme.colorScheme.onSurface,
		)
		Text(
			text = stringResource(R.string.onb_b2_s3_subtitle),
			style = MaterialTheme.typography.bodyLarge,
			color = MaterialTheme.colorScheme.onSurfaceVariant,
		)
		SABOTEUR_OPTIONS.forEach { option ->
			OnboardingChoiceCard(
				title = stringResource(option.titleRes),
				subtitle = option.subtitleRes?.let { stringResource(it) },
				isSelected = selectedIndex == option.key,
				onClick = { onSelect(option.key) },
			)
		}
	}
}

@Composable
internal fun V2SleepDepthStep(
	selectedLevel: Int?,
	onSelect: (level: Int, intervalMinutes: Long, windowMinutes: Int) -> Unit,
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
			text = stringResource(R.string.onb_b2_s2_title),
			style = MaterialTheme.typography.headlineLarge,
			color = MaterialTheme.colorScheme.onSurface,
		)
		Text(
			text = stringResource(R.string.onb_b2_s2_clean_subtitle),
			style = MaterialTheme.typography.bodyLarge,
			color = MaterialTheme.colorScheme.onSurfaceVariant,
		)
		DEPTH_OPTIONS.forEach { option ->
			OnboardingChoiceCard(
				title = stringResource(option.titleRes),
				isSelected = selectedLevel == option.key,
				onClick = { onSelect(option.key, option.intervalMinutes, option.windowMinutes) },
			)
		}
	}
}

@Composable
internal fun V2WakeTimeStep(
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
