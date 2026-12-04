package com.coolApps.MultipleAlarmClock.presentation.onboarding.flow3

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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.coolApps.MultipleAlarmClock.R
import com.coolApps.MultipleAlarmClock.presentation.onboarding.shared.AlarmStretcherControl
import com.coolApps.MultipleAlarmClock.presentation.onboarding.shared.ArchetypeMirrorCard
import com.coolApps.MultipleAlarmClock.presentation.onboarding.shared.MascotTone
import com.coolApps.MultipleAlarmClock.presentation.onboarding.shared.MorningTrap
import com.coolApps.MultipleAlarmClock.presentation.onboarding.shared.OnboardingAction
import com.coolApps.MultipleAlarmClock.presentation.onboarding.shared.OnboardingMascot
import com.coolApps.MultipleAlarmClock.presentation.onboarding.shared.OnboardingSharedState
import com.coolApps.MultipleAlarmClock.presentation.onboarding.shared.OnboardingSlider
import com.coolApps.MultipleAlarmClock.presentation.onboarding.shared.alarmCount
import com.coolApps.MultipleAlarmClock.presentation.onboarding.shared.resolvedArchetype
import com.coolApps.MultipleAlarmClock.presentation.onboarding.shared.scheduleSummary

private const val STEP_HOOK = 0
private const val STEP_MEET_PIP = 1
private const val STEP_HONEST = 2
private const val STEP_DEFEAT = 3
private const val STEP_CADENCE = 4
private const val STEP_MIRROR = 5
private const val STEP_LOCKED = 9
private const val MAX_WINDOW_FLOAT = 60f
private const val MIN_WAKEFULNESS = 0.15f
private const val WAKE_GENTLE = 0.35f
private const val WAKE_COACH = 0.7f
private const val HONEST_LOW = 0.3f
private const val HONEST_MID = 0.7f
private const val CADENCE_GENTLE_MIN = 10L
private const val CADENCE_STEADY_MIN = 5L
private const val CADENCE_NO_MERCY_MIN = 2L

@Composable
internal fun StretchCustomStep(
	stepIndex: Int,
	state: OnboardingSharedState,
	onAction: (OnboardingAction) -> Unit,
	modifier: Modifier = Modifier,
) {
	Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(16.dp)) {
		when (stepIndex) {
			STEP_HOOK -> StretchHookStep(state = state, onAction = onAction)
			STEP_MEET_PIP -> StretchMeetPipStep(state = state, onAction = onAction)
			STEP_HONEST -> StretchHonestSliderStep(state = state, onAction = onAction)
			STEP_DEFEAT -> StretchDefeatStep(state = state, onAction = onAction)
			STEP_CADENCE -> StretchCadenceStep(state = state, onAction = onAction)
			STEP_MIRROR -> ArchetypeMirrorCard(
				archetype = state.resolvedArchetype(),
				footerContent = {
					Text(
						text = stringResource(R.string.onb_f3_old_vs_new),
						style = MaterialTheme.typography.labelLarge,
						color = MaterialTheme.colorScheme.primary,
					)
				},
			)
			STEP_LOCKED -> StretchLockedInStep(state = state)
			else -> StretchDoneStep(state = state)
		}
	}
}

@Composable
private fun ColumnScope.StretchHookStep(
	state: OnboardingSharedState,
	onAction: (OnboardingAction) -> Unit,
) {
	OnboardingMascot(
		wakefulness = (state.windowMinutes / MAX_WINDOW_FLOAT).coerceIn(
			minimumValue = MIN_WAKEFULNESS,
			maximumValue = 1f,
		),
		size = 92.dp,
	)
	Text(
		text = stringResource(R.string.onb_f3_hook_title),
		style = MaterialTheme.typography.displaySmall,
		fontWeight = FontWeight.Bold,
	)
	Text(
		text = stringResource(R.string.onb_f3_hook_sub),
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

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun StretchMeetPipStep(
	state: OnboardingSharedState,
	onAction: (OnboardingAction) -> Unit,
) {
	val wakefulness = when (state.mascotTone) {
		MascotTone.GENTLE -> WAKE_GENTLE
		MascotTone.COACH -> WAKE_COACH
		MascotTone.CHAOTIC -> 1f
	}
	Column(
		modifier = Modifier.fillMaxWidth(),
		horizontalAlignment = Alignment.CenterHorizontally,
		verticalArrangement = Arrangement.spacedBy(14.dp),
	) {
		OnboardingMascot(wakefulness = wakefulness)
		Text(
			text = stringResource(R.string.onb_f3_pip_title),
			style = MaterialTheme.typography.headlineMedium,
			fontWeight = FontWeight.Bold,
		)
		Text(
			text = stringResource(state.mascotTone.greetingRes),
			style = MaterialTheme.typography.titleMedium,
			color = MaterialTheme.colorScheme.primary,
		)
		FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
			MascotTone.entries.forEach { tone ->
				FilterChip(
					selected = state.mascotTone == tone,
					onClick = { onAction(OnboardingAction.SelectMascotTone(tone)) },
					label = { Text(stringResource(R.string.onb_f3_pip_tone_chip, stringResource(tone.labelRes))) },
				)
			}
		}
	}
}

@Composable
private fun ColumnScope.StretchHonestSliderStep(
	state: OnboardingSharedState,
	onAction: (OnboardingAction) -> Unit,
) {
	val labelRes = when {
		state.snoozeScore < HONEST_LOW -> R.string.onb_f3_honest_low
		state.snoozeScore < HONEST_MID -> R.string.onb_f3_honest_mid
		else -> R.string.onb_f3_honest_high
	}
	Text(
		text = stringResource(R.string.onb_f3_honest_title),
		style = MaterialTheme.typography.headlineMedium,
		fontWeight = FontWeight.Bold,
	)
	Text(
		text = stringResource(labelRes),
		style = MaterialTheme.typography.titleMedium,
		color = MaterialTheme.colorScheme.primary,
	)
	OnboardingSlider(
		value = state.snoozeScore,
		valueRange = 0f..1f,
		onValueChange = { score -> onAction(OnboardingAction.SetSnoozeScore(score)) },
	)
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ColumnScope.StretchDefeatStep(
	state: OnboardingSharedState,
	onAction: (OnboardingAction) -> Unit,
) {
	Text(
		text = stringResource(R.string.onb_f3_defeat_title),
		style = MaterialTheme.typography.headlineMedium,
		fontWeight = FontWeight.Bold,
	)
	Text(
		text = stringResource(R.string.onb_f3_defeat_sub),
		style = MaterialTheme.typography.bodyMedium,
		color = MaterialTheme.colorScheme.onSurfaceVariant,
	)
	FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
		MorningTrap.entries.forEach { trap ->
			FilterChip(
				selected = trap in state.selectedTraps,
				onClick = { onAction(OnboardingAction.ToggleTrap(trap)) },
				label = { Text(stringResource(trap.labelRes)) },
			)
		}
	}
}

@Composable
private fun ColumnScope.StretchCadenceStep(
	state: OnboardingSharedState,
	onAction: (OnboardingAction) -> Unit,
) {
	val options = listOf(
		Triple(first = R.string.onb_f3_cadence_gentle, second = R.string.onb_f3_cadence_gentle_sub, third = CADENCE_GENTLE_MIN),
		Triple(first = R.string.onb_f3_cadence_steady, second = R.string.onb_f3_cadence_steady_sub, third = CADENCE_STEADY_MIN),
		Triple(first = R.string.onb_f3_cadence_nomercy, second = R.string.onb_f3_cadence_nomercy_sub, third = CADENCE_NO_MERCY_MIN),
	)
	Text(
		text = stringResource(R.string.onb_f3_cadence_title),
		style = MaterialTheme.typography.headlineMedium,
		fontWeight = FontWeight.Bold,
	)
	options.forEach { (titleRes, subtitleRes, interval) ->
		val isSelected = state.intervalMinutes == interval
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
				.clickable { onAction(OnboardingAction.SetIntervalMinutes(interval)) },
		) {
			Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
				Text(text = stringResource(titleRes), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
				Text(text = stringResource(subtitleRes), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
			}
		}
	}
}

@Composable
private fun StretchLockedInStep(state: OnboardingSharedState) {
	val archetype = state.resolvedArchetype()
	Column(
		modifier = Modifier.fillMaxWidth(),
		horizontalAlignment = Alignment.CenterHorizontally,
		verticalArrangement = Arrangement.spacedBy(12.dp),
	) {
		OnboardingMascot(wakefulness = 1f)
		Text(
			text = stringResource(R.string.onb_f3_locked_title),
			style = MaterialTheme.typography.headlineMedium,
			fontWeight = FontWeight.Bold,
		)
		Card(
			shape = RoundedCornerShape(24.dp),
			colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh),
			modifier = Modifier.fillMaxWidth(),
		) {
			Column(modifier = Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
				Text(
					text = stringResource(R.string.onb_f3_alarms_armed_count, state.alarmCount()),
					style = MaterialTheme.typography.titleLarge,
					fontWeight = FontWeight.Bold,
				)
				Text(text = state.scheduleSummary(), style = MaterialTheme.typography.bodyLarge)
				Text(
					text = stringResource(
						R.string.onb_f3_archetype_pip,
						stringResource(archetype.titleRes),
						stringResource(state.mascotTone.labelRes),
					),
					style = MaterialTheme.typography.labelLarge,
					color = MaterialTheme.colorScheme.primary,
				)
			}
		}
	}
}

@Composable
private fun StretchDoneStep(state: OnboardingSharedState) {
	Column(
		modifier = Modifier.fillMaxWidth(),
		horizontalAlignment = Alignment.CenterHorizontally,
		verticalArrangement = Arrangement.spacedBy(14.dp),
	) {
		OnboardingMascot(wakefulness = 1f)
		Text(
			text = stringResource(R.string.onb_f3_done_title),
			style = MaterialTheme.typography.displaySmall,
			fontWeight = FontWeight.Bold,
		)
		Text(
			text = state.scheduleSummary(),
			style = MaterialTheme.typography.titleMedium,
			color = MaterialTheme.colorScheme.primary,
		)
	}
}
