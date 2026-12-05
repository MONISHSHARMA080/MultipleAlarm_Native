package com.coolApps.MultipleAlarmClock.presentation.onboarding.v5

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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.coolApps.MultipleAlarmClock.R
import com.coolApps.MultipleAlarmClock.presentation.onboarding.common.InlineWakeTimePicker
import com.coolApps.MultipleAlarmClock.presentation.onboarding.components.OnboardingChoiceCard
import com.coolApps.MultipleAlarmClock.presentation.onboarding.components.TenAlarmCrushCard

private data class HabitOption(
	val index: Int,
	@param:StringRes val titleRes: Int,
	@param:StringRes val subtitleRes: Int,
	val intervalMinutes: Long,
	val windowMinutes: Int,
)

private val HABIT_OPTIONS = listOf(
	HabitOption(index = 0, titleRes = R.string.onb_b5_s2_opt1_title, subtitleRes = R.string.onb_b5_s2_opt1_sub, intervalMinutes = 10L, windowMinutes = 20),
	HabitOption(index = 1, titleRes = R.string.onb_b5_s2_opt2_title, subtitleRes = R.string.onb_b5_s2_opt2_sub, intervalMinutes = 5L, windowMinutes = 25),
	HabitOption(index = 2, titleRes = R.string.onb_b5_s2_opt3_title, subtitleRes = R.string.onb_b5_s2_opt3_sub, intervalMinutes = 3L, windowMinutes = 30),
	HabitOption(index = 3, titleRes = R.string.onb_b5_s2_opt4_title, subtitleRes = R.string.onb_b5_s2_opt4_sub, intervalMinutes = 2L, windowMinutes = 30),
)

@Composable
internal fun V5ChaosToCalmStep(modifier: Modifier = Modifier) {
	var isCrushed by rememberSaveable { mutableStateOf(false) }
	Column(
		modifier = modifier
			.fillMaxSize()
			.verticalScroll(rememberScrollState())
			.padding(horizontal = 24.dp, vertical = 20.dp),
		verticalArrangement = Arrangement.spacedBy(20.dp),
	) {
		Text(
			text = stringResource(R.string.onb_b5_s1_title),
			style = MaterialTheme.typography.headlineLarge,
			color = MaterialTheme.colorScheme.onSurface,
		)
		Text(
			text = stringResource(R.string.onb_b5_s1_subtitle),
			style = MaterialTheme.typography.bodyLarge,
			color = MaterialTheme.colorScheme.onSurfaceVariant,
		)
		TenAlarmCrushCard(
			isCrushed = isCrushed,
			onCrush = { isCrushed = true },
			onReset = { isCrushed = false },
		)
	}
}

@Composable
internal fun V5AlarmHabitStep(
	selectedHabit: Int?,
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
			text = stringResource(R.string.onb_b5_s2_title),
			style = MaterialTheme.typography.headlineLarge,
			color = MaterialTheme.colorScheme.onSurface,
		)
		Text(
			text = stringResource(R.string.onb_b5_s2_subtitle),
			style = MaterialTheme.typography.bodyLarge,
			color = MaterialTheme.colorScheme.onSurfaceVariant,
		)
		HABIT_OPTIONS.forEach { option ->
			OnboardingChoiceCard(
				title = stringResource(option.titleRes),
				subtitle = stringResource(option.subtitleRes),
				isSelected = selectedHabit == option.index,
				onClick = { onSelect(option.index, option.intervalMinutes, option.windowMinutes) },
			)
		}
	}
}

@Composable
internal fun V5WakeTimeStep(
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
