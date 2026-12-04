package com.coolApps.MultipleAlarmClock.presentation.onboarding.flow4

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilterChip
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.coolApps.MultipleAlarmClock.R
import com.coolApps.MultipleAlarmClock.presentation.onboarding.shared.AlarmStretcherControl
import com.coolApps.MultipleAlarmClock.presentation.onboarding.shared.ArchetypeMirrorCard
import com.coolApps.MultipleAlarmClock.presentation.onboarding.shared.OnboardingAction
import com.coolApps.MultipleAlarmClock.presentation.onboarding.shared.OnboardingSharedState
import com.coolApps.MultipleAlarmClock.presentation.onboarding.shared.RingPreviewButton
import com.coolApps.MultipleAlarmClock.presentation.onboarding.shared.WeeklyRepeatSection
import com.coolApps.MultipleAlarmClock.presentation.onboarding.shared.alarmCount
import com.coolApps.MultipleAlarmClock.presentation.onboarding.shared.archetype
import com.coolApps.MultipleAlarmClock.presentation.onboarding.shared.formattedRange
import kotlinx.coroutines.delay

private const val BLUEPRINT_BUILD_DELAY_MS = 1_800L
private val NUDGE_INTERVALS = listOf(1L, 2L, 3L, 5L, 10L)
private val MANTRA_RES_LIST = listOf(
	R.string.onb_a4_mantra_feet,
	R.string.onb_a4_mantra_water,
	R.string.onb_a4_mantra_pillow,
)

@Composable
internal fun DawnArchitectPlanStepContent(
	step: DawnArchitectStep,
	state: OnboardingSharedState,
	onAction: (OnboardingAction) -> Unit,
	onAutoAdvance: () -> Unit,
	modifier: Modifier = Modifier,
) {
	when (step) {
		DawnArchitectStep.WAKE_UP_RUNWAY -> WakeUpRunwayStep(
			state = state,
			onAction = onAction,
			modifier = modifier,
		)
		DawnArchitectStep.NUDGE_FREQUENCY -> NudgeFrequencyStep(
			state = state,
			onSelectInterval = { minutes -> onAction(OnboardingAction.SetIntervalMinutes(minutes)) },
			modifier = modifier,
		)
		DawnArchitectStep.DAYS_AND_MANTRA -> DaysAndMantraStep(
			state = state,
			onAction = onAction,
			modifier = modifier,
		)
		DawnArchitectStep.BLUEPRINT_LOADING -> BlueprintLoadingStep(
			onComplete = onAutoAdvance,
			modifier = modifier,
		)
		DawnArchitectStep.ARCHETYPE_MIRROR -> ArchetypeMirrorStep(
			state = state,
			modifier = modifier,
		)
		DawnArchitectStep.SEQUENCE_TEST_DRIVE -> SequenceTestDriveStep(
			state = state,
			modifier = modifier,
		)
		DawnArchitectStep.HOOK,
		DawnArchitectStep.SNOOZE_SPECTRUM,
		DawnArchitectStep.BRAIN_BOOT_SPECTRUM,
		DawnArchitectStep.PRIMARY_TRAP,
		DawnArchitectStep.EMPATHY_VALIDATION,
		DawnArchitectStep.MANUAL_ALARM_COUNT,
		DawnArchitectStep.SOUND_VIBE,
		DawnArchitectStep.BLUEPRINT_CARD,
		DawnArchitectStep.HOLD_TO_ARM,
		DawnArchitectStep.SOFT_PERMISSIONS,
		DawnArchitectStep.SOFT_PAYWALL,
		DawnArchitectStep.BLUEPRINT_ARMED,
		-> Unit
	}
}

@Composable
private fun WakeUpRunwayStep(
	state: OnboardingSharedState,
	onAction: (OnboardingAction) -> Unit,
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
			text = stringResource(R.string.onb_a4_runway_title),
			style = MaterialTheme.typography.headlineMedium,
			color = MaterialTheme.colorScheme.onSurface,
		)
		Text(
			text = stringResource(R.string.onb_a4_runway_subtitle),
			style = MaterialTheme.typography.bodyMedium,
			color = MaterialTheme.colorScheme.onSurfaceVariant,
		)
		AlarmStretcherControl(
			state = state,
			onWindowChange = { minutes -> onAction(OnboardingAction.SetWindowMinutes(minutes)) },
			onIntervalChange = { minutes -> onAction(OnboardingAction.SetIntervalMinutes(minutes)) },
		)
	}
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun NudgeFrequencyStep(
	state: OnboardingSharedState,
	onSelectInterval: (Long) -> Unit,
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
			text = stringResource(R.string.onb_a4_nudge_title),
			style = MaterialTheme.typography.headlineMedium,
			color = MaterialTheme.colorScheme.onSurface,
		)
		FlowRow(
			horizontalArrangement = Arrangement.spacedBy(10.dp),
			verticalArrangement = Arrangement.spacedBy(10.dp),
		) {
			NUDGE_INTERVALS.forEach { minutes ->
				FilterChip(
					selected = state.intervalMinutes == minutes,
					onClick = { onSelectInterval(minutes) },
					label = { Text(text = stringResource(R.string.onb_a4_nudge_chip, minutes)) },
				)
			}
		}
		Surface(
			shape = RoundedCornerShape(20.dp),
			color = MaterialTheme.colorScheme.primaryContainer,
			modifier = Modifier.fillMaxWidth(),
		) {
			Text(
				text = stringResource(R.string.onb_a4_nudge_summary, state.alarmCount()),
				style = MaterialTheme.typography.titleMedium,
				color = MaterialTheme.colorScheme.onPrimaryContainer,
				modifier = Modifier.padding(20.dp),
			)
		}
	}
}

@Composable
private fun DaysAndMantraStep(
	state: OnboardingSharedState,
	onAction: (OnboardingAction) -> Unit,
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
			text = stringResource(R.string.onb_a4_days_mantra_title),
			style = MaterialTheme.typography.headlineMedium,
			color = MaterialTheme.colorScheme.onSurface,
		)
		WeeklyRepeatSection(
			selectedDays = state.repeatDays,
			onToggleDay = { day -> onAction(OnboardingAction.ToggleRepeatDay(day)) },
			onSelectPreset = { days -> onAction(OnboardingAction.SetRepeatDays(days)) },
		)
		MantraChipsSection(
			selectedMantra = state.wakeUpMessage,
			onSelectMantra = { mantra -> onAction(OnboardingAction.SetWakeUpMessage(mantra)) },
		)
	}
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun MantraChipsSection(
	selectedMantra: String,
	onSelectMantra: (String) -> Unit,
) {
	Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
		Text(
			text = stringResource(R.string.onb_a4_mantra_label),
			style = MaterialTheme.typography.labelLarge,
			color = MaterialTheme.colorScheme.onSurfaceVariant,
		)
		FlowRow(
			horizontalArrangement = Arrangement.spacedBy(8.dp),
			verticalArrangement = Arrangement.spacedBy(8.dp),
		) {
			MANTRA_RES_LIST.forEach { resId ->
				val text = stringResource(resId)
				FilterChip(
					selected = selectedMantra == text,
					onClick = { onSelectMantra(text) },
					label = { Text(text = text) },
				)
			}
		}
	}
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun BlueprintLoadingStep(
	onComplete: () -> Unit,
	modifier: Modifier = Modifier,
) {
	val latestOnComplete by rememberUpdatedState(onComplete)

	LaunchedEffect(Unit) {
		delay(BLUEPRINT_BUILD_DELAY_MS)
		latestOnComplete()
	}

	Column(
		modifier = modifier
			.fillMaxSize()
			.padding(horizontal = 24.dp),
		horizontalAlignment = Alignment.CenterHorizontally,
		verticalArrangement = Arrangement.Center,
	) {
		LoadingIndicator(modifier = Modifier.size(64.dp))
		Spacer(modifier = Modifier.height(24.dp))
		Text(
			text = stringResource(R.string.onb_a4_loading_title),
			style = MaterialTheme.typography.headlineSmall,
			color = MaterialTheme.colorScheme.onSurface,
			textAlign = TextAlign.Center,
		)
		Spacer(modifier = Modifier.height(8.dp))
		Text(
			text = stringResource(R.string.onb_a4_loading_subtitle),
			style = MaterialTheme.typography.bodyMedium,
			color = MaterialTheme.colorScheme.onSurfaceVariant,
			textAlign = TextAlign.Center,
		)
	}
}

@Composable
private fun ArchetypeMirrorStep(
	state: OnboardingSharedState,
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
			text = stringResource(R.string.onb_a4_archetype_title),
			style = MaterialTheme.typography.headlineMedium,
			color = MaterialTheme.colorScheme.onSurface,
		)
		ArchetypeMirrorCard(archetype = state.archetype())
	}
}

@Composable
private fun SequenceTestDriveStep(
	state: OnboardingSharedState,
	modifier: Modifier = Modifier,
) {
	val mantraText = state.wakeUpMessage.ifBlank {
		stringResource(state.archetype().defaultMantraRes)
	}
	Column(
		modifier = modifier
			.fillMaxSize()
			.verticalScroll(rememberScrollState())
			.padding(horizontal = 24.dp, vertical = 12.dp),
		verticalArrangement = Arrangement.spacedBy(16.dp),
	) {
		Text(
			text = stringResource(R.string.onb_a4_test_drive_title),
			style = MaterialTheme.typography.headlineMedium,
			color = MaterialTheme.colorScheme.onSurface,
		)
		Text(
			text = stringResource(R.string.onb_a4_test_drive_subtitle),
			style = MaterialTheme.typography.bodyMedium,
			color = MaterialTheme.colorScheme.onSurfaceVariant,
		)
		TestDriveSummaryCard(
			schedule = state.formattedRange(),
			alarmSummary = stringResource(
				R.string.onb_a4_blueprint_alarm_count,
				state.alarmCount(),
				state.intervalMinutes,
			),
			mantra = mantraText,
		)
		RingPreviewButton()
	}
}

@Composable
private fun TestDriveSummaryCard(
	schedule: String,
	alarmSummary: String,
	mantra: String,
) {
	Surface(
		shape = RoundedCornerShape(24.dp),
		color = MaterialTheme.colorScheme.surfaceContainer,
		modifier = Modifier.fillMaxWidth(),
	) {
		Column(
			modifier = Modifier.padding(20.dp),
			verticalArrangement = Arrangement.spacedBy(12.dp),
		) {
			Text(
				text = stringResource(R.string.onb_a4_label_schedule),
				style = MaterialTheme.typography.labelMedium,
				color = MaterialTheme.colorScheme.onSurfaceVariant,
			)
			Text(
				text = schedule,
				style = MaterialTheme.typography.headlineSmall,
				color = MaterialTheme.colorScheme.onSurface,
			)
			Text(
				text = alarmSummary,
				style = MaterialTheme.typography.labelLarge,
				color = MaterialTheme.colorScheme.primary,
			)
			Text(
				text = mantra,
				style = MaterialTheme.typography.bodyMedium,
				color = MaterialTheme.colorScheme.onSurfaceVariant,
			)
		}
	}
}
