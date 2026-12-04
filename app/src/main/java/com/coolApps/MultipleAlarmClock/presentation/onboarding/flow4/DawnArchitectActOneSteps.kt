package com.coolApps.MultipleAlarmClock.presentation.onboarding.flow4

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.coolApps.MultipleAlarmClock.R
import com.coolApps.MultipleAlarmClock.presentation.onboarding.shared.AlarmStretcherControl
import com.coolApps.MultipleAlarmClock.presentation.onboarding.shared.MorningTrap
import com.coolApps.MultipleAlarmClock.presentation.onboarding.shared.OnboardingAction
import com.coolApps.MultipleAlarmClock.presentation.onboarding.shared.OnboardingMascot
import com.coolApps.MultipleAlarmClock.presentation.onboarding.shared.OnboardingSharedState
import com.coolApps.MultipleAlarmClock.presentation.onboarding.shared.OnboardingSlider
import com.coolApps.MultipleAlarmClock.presentation.onboarding.shared.WeeklyRepeatSection
import com.coolApps.MultipleAlarmClock.presentation.onboarding.shared.alarmCount
import com.coolApps.MultipleAlarmClock.presentation.onboarding.shared.resolvedArchetype

private const val STEP_HOOK = 0
private const val STEP_SNOOZE_SPECTRUM = 1
private const val STEP_FOG_SPECTRUM = 2
private const val STEP_TRAP = 3
private const val STEP_EMPATHY = 4
private const val STEP_MANUAL_COUNT = 5
private const val STEP_RUNWAY = 6
private const val STEP_INTERVAL = 7
private const val EMPATHY_WAKEFULNESS = 0.65f
private val MANTRA_RES_LIST = listOf(
	R.string.onb_f4_mantra_1,
	R.string.onb_f4_mantra_2,
	R.string.onb_f4_mantra_3,
)
private val INTERVAL_CHIPS = listOf(1L, 2L, 3L, 5L, 10L)
private val ALARM_COUNT_RES_LIST = listOf(
	R.string.onb_f4_count_1,
	R.string.onb_f4_count_2,
	R.string.onb_f4_count_3,
	R.string.onb_f4_count_4,
)

@Composable
internal fun DawnActOneStep(
	stepIndex: Int,
	state: OnboardingSharedState,
	onAction: (OnboardingAction) -> Unit,
	modifier: Modifier = Modifier,
) {
	Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(16.dp)) {
		when (stepIndex) {
			STEP_HOOK -> DawnHookStep(state = state, onAction = onAction)
			STEP_SNOOZE_SPECTRUM -> DawnSpectrumStep(
				title = stringResource(R.string.onb_f4_q1_title),
				leftAnchor = stringResource(R.string.onb_f4_q1_left),
				rightAnchor = stringResource(R.string.onb_f4_q1_right),
				value = state.snoozeScore,
				onValueChange = { onAction(OnboardingAction.SetSnoozeScore(it)) },
			)
			STEP_FOG_SPECTRUM -> DawnSpectrumStep(
				title = stringResource(R.string.onb_f4_q2_title),
				leftAnchor = stringResource(R.string.onb_f4_q2_left),
				rightAnchor = stringResource(R.string.onb_f4_q2_right),
				value = state.brainFogScore,
				onValueChange = { onAction(OnboardingAction.SetBrainFogScore(it)) },
			)
			STEP_TRAP -> DawnTrapStep(state = state, onAction = onAction)
			STEP_EMPATHY -> DawnEmpathyStep(trap = state.primaryTrap)
			STEP_MANUAL_COUNT -> DawnManualCountStep(state = state, onAction = onAction)
			STEP_RUNWAY -> DawnRunwayStep(state = state, onAction = onAction)
			STEP_INTERVAL -> DawnIntervalStep(state = state, onAction = onAction)
			else -> DawnDaysAndMantraStep(state = state, onAction = onAction)
		}
	}
}

@Composable
private fun ColumnScope.DawnHookStep(state: OnboardingSharedState, onAction: (OnboardingAction) -> Unit) {
	Text(
		text = stringResource(R.string.onb_f4_hook_title),
		style = MaterialTheme.typography.displaySmall,
		fontWeight = FontWeight.Bold,
	)
	Text(
		text = stringResource(R.string.onb_f4_hook_sub),
		style = MaterialTheme.typography.bodyLarge,
		color = MaterialTheme.colorScheme.onSurfaceVariant,
	)
	AlarmStretcherControl(
		startHour = state.startHour,
		startMinute = state.startMinute,
		windowMinutes = state.windowMinutes,
		intervalMinutes = state.intervalMinutes,
		onWindowChange = { onAction(OnboardingAction.SetWindowMinutes(it)) },
		onIntervalChange = { onAction(OnboardingAction.SetIntervalMinutes(it)) },
	)
}

@Composable
private fun ColumnScope.DawnSpectrumStep(
	title: String,
	leftAnchor: String,
	rightAnchor: String,
	value: Float,
	onValueChange: (Float) -> Unit,
) {
	Text(text = title, style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
	OnboardingSlider(
		value = value,
		valueRange = 0f..1f,
		onValueChange = onValueChange,
	)
	Text(
		text = stringResource(R.string.onb_f4_anchor_pair, leftAnchor, rightAnchor),
		style = MaterialTheme.typography.labelLarge,
		color = MaterialTheme.colorScheme.primary,
	)
}

@Composable
private fun ColumnScope.DawnTrapStep(state: OnboardingSharedState, onAction: (OnboardingAction) -> Unit) {
	Text(
		text = stringResource(R.string.onb_f4_trap_title),
		style = MaterialTheme.typography.headlineMedium,
		fontWeight = FontWeight.Bold,
	)
	MorningTrap.entries.forEach { trap ->
		val isSelected = state.primaryTrap == trap
		Card(
			shape = RoundedCornerShape(20.dp),
			colors = CardDefaults.cardColors(
				containerColor = if (isSelected) {
					MaterialTheme.colorScheme.primaryContainer
				} else {
					MaterialTheme.colorScheme.surfaceContainerHigh
				},
			),
			modifier = Modifier
				.fillMaxWidth()
				.clickable { onAction(OnboardingAction.SelectTrap(trap)) },
		) {
			Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
				Text(text = stringResource(trap.labelRes), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
				Text(text = stringResource(trap.descriptionRes), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
			}
		}
	}
}

@Composable
private fun ColumnScope.DawnEmpathyStep(trap: MorningTrap) {
	val messageRes = when (trap) {
		MorningTrap.ADHD_TIME_BLINDNESS -> R.string.onb_f4_empathy_adhd
		MorningTrap.SLEEP_THROUGH -> R.string.onb_f4_empathy_sleep
		MorningTrap.AUTO_PILOT_SNOOZE -> R.string.onb_f4_empathy_snooze
		MorningTrap.GENTLE_RAMP -> R.string.onb_f4_empathy_gentle
	}
	OnboardingMascot(wakefulness = EMPATHY_WAKEFULNESS)
	Text(text = stringResource(messageRes), style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
	Text(
		text = stringResource(R.string.onb_f4_empathy_sub),
		style = MaterialTheme.typography.bodyLarge,
		color = MaterialTheme.colorScheme.onSurfaceVariant,
	)
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ColumnScope.DawnManualCountStep(state: OnboardingSharedState, onAction: (OnboardingAction) -> Unit) {
	val defaultCount = stringResource(R.string.onb_manual_alarm_count_default)
	val currentCount = state.manualAlarmCountLabel.ifBlank { defaultCount }
	Text(
		text = stringResource(R.string.onb_f4_manual_title),
		style = MaterialTheme.typography.headlineMedium,
		fontWeight = FontWeight.Bold,
	)
	FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
		ALARM_COUNT_RES_LIST.forEach { countRes ->
			val count = stringResource(countRes)
			FilterChip(
				selected = currentCount == count,
				onClick = { onAction(OnboardingAction.SetManualAlarmCount(count)) },
				label = { Text(count) },
			)
		}
	}
	Text(
		text = stringResource(R.string.onb_f4_manual_sub, currentCount),
		style = MaterialTheme.typography.bodyLarge,
		color = MaterialTheme.colorScheme.primary,
	)
}

@Composable
private fun ColumnScope.DawnRunwayStep(state: OnboardingSharedState, onAction: (OnboardingAction) -> Unit) {
	Text(
		text = stringResource(R.string.onb_f4_runway_title),
		style = MaterialTheme.typography.headlineMedium,
		fontWeight = FontWeight.Bold,
	)
	AlarmStretcherControl(
		startHour = state.startHour,
		startMinute = state.startMinute,
		windowMinutes = state.windowMinutes,
		intervalMinutes = state.intervalMinutes,
		onWindowChange = { onAction(OnboardingAction.SetWindowMinutes(it)) },
		onIntervalChange = { onAction(OnboardingAction.SetIntervalMinutes(it)) },
	)
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ColumnScope.DawnIntervalStep(state: OnboardingSharedState, onAction: (OnboardingAction) -> Unit) {
	Text(
		text = stringResource(R.string.onb_f4_nudge_title),
		style = MaterialTheme.typography.headlineMedium,
		fontWeight = FontWeight.Bold,
	)
	FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
		INTERVAL_CHIPS.forEach { minutes ->
			FilterChip(
				selected = state.intervalMinutes == minutes,
				onClick = { onAction(OnboardingAction.SetIntervalMinutes(minutes)) },
				label = { Text(stringResource(R.string.onb_f4_every_m, minutes)) },
			)
		}
	}
	Text(
		text = stringResource(R.string.onb_f4_nudge_sub, state.alarmCount()),
		style = MaterialTheme.typography.titleMedium,
		color = MaterialTheme.colorScheme.primary,
	)
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ColumnScope.DawnDaysAndMantraStep(state: OnboardingSharedState, onAction: (OnboardingAction) -> Unit) {
	Text(
		text = stringResource(R.string.onb_f4_days_title),
		style = MaterialTheme.typography.headlineMedium,
		fontWeight = FontWeight.Bold,
	)
	WeeklyRepeatSection(repeatDays = state.repeatDays, onAction = onAction)
	Text(
		text = stringResource(R.string.onb_f4_mantra_title),
		style = MaterialTheme.typography.titleMedium,
		fontWeight = FontWeight.SemiBold,
	)
	val defaultMantra = stringResource(state.resolvedArchetype().defaultMantraRes)
	val activeMantra = state.wakeUpMessage.ifBlank { defaultMantra }
	FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
		MANTRA_RES_LIST.forEach { mantraRes ->
			val mantra = stringResource(mantraRes)
			FilterChip(
				selected = activeMantra == mantra,
				onClick = { onAction(OnboardingAction.SetWakeUpMessage(mantra)) },
				label = { Text(mantra) },
			)
		}
	}
}
