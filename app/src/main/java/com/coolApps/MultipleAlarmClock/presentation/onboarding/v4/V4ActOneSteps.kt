package com.coolApps.MultipleAlarmClock.presentation.onboarding.v4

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

private data class OutcomeChoice(
	val index: Int,
	@param:StringRes val titleRes: Int,
	@param:StringRes val subtitleRes: Int,
	val intervalMinutes: Long = 5L,
	val windowMinutes: Int = 25,
)

private val CONFESSION_OPTIONS = listOf(
	OutcomeChoice(index = 0, titleRes = R.string.onb_b4_s1_opt1_title, subtitleRes = R.string.onb_b4_s1_opt1_sub, intervalMinutes = 2L, windowMinutes = 30),
	OutcomeChoice(index = 1, titleRes = R.string.onb_b4_s1_opt2_title, subtitleRes = R.string.onb_b4_s1_opt2_sub, intervalMinutes = 5L, windowMinutes = 25),
	OutcomeChoice(index = 2, titleRes = R.string.onb_b4_s1_opt3_title, subtitleRes = R.string.onb_b4_s1_opt3_sub, intervalMinutes = 3L, windowMinutes = 30),
	OutcomeChoice(index = 3, titleRes = R.string.onb_b4_s1_opt4_title, subtitleRes = R.string.onb_b4_s1_opt4_sub, intervalMinutes = 5L, windowMinutes = 30),
)

private val RECLAIM_OPTIONS = listOf(
	OutcomeChoice(index = 0, titleRes = R.string.onb_b4_s2_opt1_title, subtitleRes = R.string.onb_b4_s2_opt1_sub),
	OutcomeChoice(index = 1, titleRes = R.string.onb_b4_s2_opt2_title, subtitleRes = R.string.onb_b4_s2_opt2_sub),
	OutcomeChoice(index = 2, titleRes = R.string.onb_b4_s2_opt3_title, subtitleRes = R.string.onb_b4_s2_opt3_sub),
	OutcomeChoice(index = 3, titleRes = R.string.onb_b4_s2_opt4_title, subtitleRes = R.string.onb_b4_s2_opt4_sub),
)

@Composable
internal fun V4ConfessionStep(
	selectedIndex: Int?,
	onSelect: (index: Int, intervalMinutes: Long, windowMinutes: Int) -> Unit,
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
			text = stringResource(R.string.onb_b4_s1_title),
			style = MaterialTheme.typography.headlineLarge,
			color = MaterialTheme.colorScheme.onSurface,
		)
		Text(
			text = stringResource(R.string.onb_b4_s1_subtitle),
			style = MaterialTheme.typography.bodyLarge,
			color = MaterialTheme.colorScheme.onSurfaceVariant,
		)
		CONFESSION_OPTIONS.forEach { option ->
			OnboardingChoiceCard(
				title = stringResource(option.titleRes),
				subtitle = stringResource(option.subtitleRes),
				isSelected = selectedIndex == option.index,
				onClick = { onSelect(option.index, option.intervalMinutes, option.windowMinutes) },
			)
		}
	}
}

@Composable
internal fun V4ReclaimGoalStep(
	selectedGoal: Int?,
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
			text = stringResource(R.string.onb_b4_s2_title),
			style = MaterialTheme.typography.headlineLarge,
			color = MaterialTheme.colorScheme.onSurface,
		)
		Text(
			text = stringResource(R.string.onb_b4_s2_subtitle),
			style = MaterialTheme.typography.bodyLarge,
			color = MaterialTheme.colorScheme.onSurfaceVariant,
		)
		RECLAIM_OPTIONS.forEach { option ->
			OnboardingChoiceCard(
				title = stringResource(option.titleRes),
				subtitle = stringResource(option.subtitleRes),
				isSelected = selectedGoal == option.index,
				onClick = { onSelect(option.index) },
			)
		}
	}
}

@Composable
internal fun V4WakeTimeStep(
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
