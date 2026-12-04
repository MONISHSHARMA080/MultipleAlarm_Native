package com.coolApps.MultipleAlarmClock.presentation.onboarding.flow2

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.coolApps.MultipleAlarmClock.R
import com.coolApps.MultipleAlarmClock.presentation.onboarding.shared.AlarmStretcherControl
import com.coolApps.MultipleAlarmClock.presentation.onboarding.shared.ArchetypeMirrorCard
import com.coolApps.MultipleAlarmClock.presentation.onboarding.shared.MorningTrap
import com.coolApps.MultipleAlarmClock.presentation.onboarding.shared.OnboardingAction
import com.coolApps.MultipleAlarmClock.presentation.onboarding.shared.OnboardingMascot
import com.coolApps.MultipleAlarmClock.presentation.onboarding.shared.OnboardingSharedState
import com.coolApps.MultipleAlarmClock.presentation.onboarding.shared.OnboardingSlider
import com.coolApps.MultipleAlarmClock.presentation.onboarding.shared.RingPreviewButton
import com.coolApps.MultipleAlarmClock.presentation.onboarding.shared.WeeklyRepeatSection
import com.coolApps.MultipleAlarmClock.presentation.onboarding.shared.alarmCount
import com.coolApps.MultipleAlarmClock.presentation.onboarding.shared.resolvedArchetype
import com.coolApps.MultipleAlarmClock.presentation.onboarding.shared.scheduleSummary

private const val STEP_HOOK = 0
private const val STEP_DEPTH = 1
private const val STEP_ENEMY = 2
private const val STEP_TIME = 3
private const val STEP_PROFILE = 4
private const val STEP_DEMO = 5
private const val STEP_DAYS = 7
private const val DEPTH_LIGHT = 0.25f
private const val DEPTH_SNOOZER = 0.55f
private const val DEPTH_HEAVY = 0.8f
private val WAKE_PRESETS = listOf(5 to 30, 6 to 0, 6 to 30, 7 to 0, 7 to 30, 8 to 0)

@Composable
internal fun CascadeCustomStep(
	stepIndex: Int,
	state: OnboardingSharedState,
	onAction: (OnboardingAction) -> Unit,
	onAutoAdvance: () -> Unit,
	modifier: Modifier = Modifier,
) {
	Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(16.dp)) {
		when (stepIndex) {
			STEP_HOOK -> CascadeHookStep(state = state, onAction = onAction)
			STEP_DEPTH -> CascadeDepthSliderStep(state = state, onAction = onAction)
			STEP_ENEMY -> CascadeEnemyStep(state = state, onAction = onAction, onAutoAdvance = onAutoAdvance)
			STEP_TIME -> CascadeTimePresetStep(state = state, onAction = onAction)
			STEP_PROFILE -> ArchetypeMirrorCard(archetype = state.resolvedArchetype())
			STEP_DEMO -> CascadeProductDemoStep()
			STEP_DAYS -> CascadeDaysStep(state = state, onAction = onAction)
			else -> CascadeArmedCelebrationStep(state = state)
		}
	}
}

@Composable
private fun ColumnScope.CascadeHookStep(
	state: OnboardingSharedState,
	onAction: (OnboardingAction) -> Unit,
) {
	Text(
		text = stringResource(R.string.onb_f2_hook_title),
		style = MaterialTheme.typography.displaySmall,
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

@Composable
private fun ColumnScope.CascadeDepthSliderStep(
	state: OnboardingSharedState,
	onAction: (OnboardingAction) -> Unit,
) {
	val depthRes = when {
		state.snoozeScore < DEPTH_LIGHT -> R.string.onb_f2_depth_light
		state.snoozeScore < DEPTH_SNOOZER -> R.string.onb_f2_depth_snoozer
		state.snoozeScore < DEPTH_HEAVY -> R.string.onb_f2_depth_heavy
		else -> R.string.onb_f2_depth_quake
	}
	Text(
		text = stringResource(R.string.onb_f2_depth_title),
		style = MaterialTheme.typography.headlineMedium,
		fontWeight = FontWeight.Bold,
	)
	Text(
		text = stringResource(depthRes),
		style = MaterialTheme.typography.titleMedium,
		color = MaterialTheme.colorScheme.primary,
	)
	OnboardingSlider(
		value = state.snoozeScore,
		valueRange = 0f..1f,
		onValueChange = { score -> onAction(OnboardingAction.SetSnoozeScore(score)) },
	)
}

@Composable
private fun ColumnScope.CascadeEnemyStep(
	state: OnboardingSharedState,
	onAction: (OnboardingAction) -> Unit,
	onAutoAdvance: () -> Unit,
) {
	Text(
		text = stringResource(R.string.onb_f2_enemy_title),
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
				.clickable {
					onAction(OnboardingAction.SelectTrap(trap))
					onAutoAdvance()
				},
		) {
			Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
				Text(text = stringResource(trap.labelRes), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
				Text(text = stringResource(trap.descriptionRes), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
			}
		}
	}
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ColumnScope.CascadeTimePresetStep(
	state: OnboardingSharedState,
	onAction: (OnboardingAction) -> Unit,
) {
	Text(
		text = stringResource(R.string.onb_f2_time_title),
		style = MaterialTheme.typography.headlineMedium,
		fontWeight = FontWeight.Bold,
	)
	FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
		WAKE_PRESETS.forEach { (hour, minute) ->
			val label = if (minute == 0) {
				stringResource(R.string.onb_f2_time_am_zero, hour)
			} else {
				stringResource(R.string.onb_f2_time_am, hour, minute)
			}
			FilterChip(
				selected = state.startHour == hour && state.startMinute == minute,
				onClick = { onAction(OnboardingAction.SetStartTime(hour = hour, minute = minute)) },
				label = { Text(label) },
			)
		}
	}
	Text(
		text = stringResource(R.string.onb_f2_time_summary, state.scheduleSummary()),
		style = MaterialTheme.typography.bodyLarge,
		color = MaterialTheme.colorScheme.onSurfaceVariant,
	)
}

@Composable
private fun ColumnScope.CascadeProductDemoStep() {
	var isRandomSound by rememberSaveable { mutableStateOf(true) }
	Text(
		text = stringResource(R.string.onb_f2_demo_title),
		style = MaterialTheme.typography.headlineMedium,
		fontWeight = FontWeight.Bold,
	)
	RingPreviewButton(label = stringResource(R.string.onb_f2_demo_preview))
	Card(
		shape = RoundedCornerShape(20.dp),
		colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh),
		modifier = Modifier.fillMaxWidth(),
	) {
		Row(
			modifier = Modifier
				.fillMaxWidth()
				.padding(16.dp),
			verticalAlignment = Alignment.CenterVertically,
			horizontalArrangement = Arrangement.SpaceBetween,
		) {
			Column(modifier = Modifier.weight(1f)) {
				Text(text = stringResource(R.string.onb_f2_pro_sound_title), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
				Text(text = stringResource(R.string.onb_f2_pro_sound_sub), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
			}
			Switch(checked = isRandomSound, onCheckedChange = { isRandomSound = it })
		}
	}
}

@Composable
private fun CascadeDaysStep(
	state: OnboardingSharedState,
	onAction: (OnboardingAction) -> Unit,
) {
	Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
		Text(
			text = stringResource(R.string.onb_f2_days_title),
			style = MaterialTheme.typography.headlineMedium,
			fontWeight = FontWeight.Bold,
		)
		Text(
			text = stringResource(R.string.onb_f2_days_sub),
			style = MaterialTheme.typography.bodyLarge,
			color = MaterialTheme.colorScheme.onSurfaceVariant,
		)
		WeeklyRepeatSection(repeatDays = state.repeatDays, onAction = onAction)
	}
}

@Composable
private fun CascadeArmedCelebrationStep(state: OnboardingSharedState) {
	Column(
		modifier = Modifier.fillMaxWidth(),
		horizontalAlignment = Alignment.CenterHorizontally,
		verticalArrangement = Arrangement.spacedBy(14.dp),
	) {
		OnboardingMascot(wakefulness = 1f)
		Text(
			text = stringResource(R.string.onb_f2_armed_title, state.alarmCount()),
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
