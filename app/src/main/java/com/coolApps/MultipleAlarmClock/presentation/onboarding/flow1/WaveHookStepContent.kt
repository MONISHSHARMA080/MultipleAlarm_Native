package com.coolApps.MultipleAlarmClock.presentation.onboarding.flow1

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberSliderState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.coolApps.MultipleAlarmClock.R
import com.coolApps.MultipleAlarmClock.presentation.onboarding.shared.AlarmStretcherControl
import com.coolApps.MultipleAlarmClock.presentation.onboarding.shared.ArchetypeMirrorCard
import com.coolApps.MultipleAlarmClock.presentation.onboarding.shared.DaySixTrialPaywallContent
import com.coolApps.MultipleAlarmClock.presentation.onboarding.shared.MorningTrap
import com.coolApps.MultipleAlarmClock.presentation.onboarding.shared.OnboardingAction
import com.coolApps.MultipleAlarmClock.presentation.onboarding.shared.OnboardingMascot
import com.coolApps.MultipleAlarmClock.presentation.onboarding.shared.OnboardingSharedState
import com.coolApps.MultipleAlarmClock.presentation.onboarding.shared.ScheduleSetupCard
import com.coolApps.MultipleAlarmClock.presentation.onboarding.shared.SoftPermissionContent
import com.coolApps.MultipleAlarmClock.presentation.onboarding.shared.archetype
import com.coolApps.MultipleAlarmClock.presentation.onboarding.shared.formattedRange

private const val LIGHT_BRUTALITY_MAX = 0.34f
private const val MID_BRUTALITY_MAX = 0.67f
private const val PIP_STAGE_COUNT = 3
private const val PIP_SLEEPY_WAKEFULNESS = 0.2f
private const val PIP_SQUINT_WAKEFULNESS = 0.55f
private const val PIP_AWAKE_WAKEFULNESS = 1f

@Composable
internal fun WaveHookHeroStep(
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
			text = stringResource(R.string.onb_a1_hook_headline),
			style = MaterialTheme.typography.headlineLarge,
			color = MaterialTheme.colorScheme.onSurface,
		)
		Text(
			text = stringResource(R.string.onb_a1_hook_subtitle),
			style = MaterialTheme.typography.bodyLarge,
			color = MaterialTheme.colorScheme.onSurfaceVariant,
		)
		AlarmStretcherControl(
			state = state,
			onWindowChange = { minutes -> onAction(OnboardingAction.SetWindowMinutes(minutes)) },
			onIntervalChange = { minutes -> onAction(OnboardingAction.SetIntervalMinutes(minutes)) },
		)
	}
}

@Composable
internal fun WaveHookQuizStep(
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
			text = stringResource(R.string.onb_a1_quiz_headline),
			style = MaterialTheme.typography.headlineMedium,
			color = MaterialTheme.colorScheme.onSurface,
		)
		Text(
			text = stringResource(R.string.onb_a1_quiz_subtitle),
			style = MaterialTheme.typography.bodyMedium,
			color = MaterialTheme.colorScheme.onSurfaceVariant,
		)
		BrutalitySliderCard(
			snoozeScore = state.snoozeScore,
			onScoreChange = { score -> onAction(OnboardingAction.SetSnoozeScore(score)) },
		)
		MorningTrapChipsSection(
			selectedTraps = state.selectedTraps,
			onToggleTrap = { trap -> onAction(OnboardingAction.ToggleTrap(trap)) },
		)
	}
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun BrutalitySliderCard(
	snoozeScore: Float,
	onScoreChange: (Float) -> Unit,
) {
	val sliderState = rememberSliderState(value = snoozeScore)
	sliderState.value = snoozeScore
	val captionRes = when {
		snoozeScore < LIGHT_BRUTALITY_MAX -> R.string.onb_a1_quiz_tier_light
		snoozeScore < MID_BRUTALITY_MAX -> R.string.onb_a1_quiz_tier_mid
		else -> R.string.onb_a1_quiz_tier_heavy
	}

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
				text = stringResource(R.string.onb_a1_quiz_slider_label),
				style = MaterialTheme.typography.labelLarge,
				color = MaterialTheme.colorScheme.onSurfaceVariant,
			)
			Text(
				text = stringResource(captionRes),
				style = MaterialTheme.typography.titleMedium,
				color = MaterialTheme.colorScheme.primary,
			)
			Slider(
				state = sliderState,
				onValueChange = onScoreChange,
				modifier = Modifier.fillMaxWidth(),
			)
		}
	}
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun MorningTrapChipsSection(
	selectedTraps: Set<MorningTrap>,
	onToggleTrap: (MorningTrap) -> Unit,
) {
	Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
		Text(
			text = stringResource(R.string.onb_a1_quiz_traps_label),
			style = MaterialTheme.typography.labelLarge,
			color = MaterialTheme.colorScheme.onSurfaceVariant,
		)
		FlowRow(
			horizontalArrangement = Arrangement.spacedBy(8.dp),
			verticalArrangement = Arrangement.spacedBy(8.dp),
			modifier = Modifier.fillMaxWidth(),
		) {
			MorningTrap.entries.forEach { trap ->
				FilterChip(
					selected = trap in selectedTraps,
					onClick = { onToggleTrap(trap) },
					label = { Text(text = stringResource(trap.labelRes)) },
				)
			}
		}
	}
}

@Composable
internal fun WaveHookPipMirrorStep(
	state: OnboardingSharedState,
	modifier: Modifier = Modifier,
) {
	val haptics = LocalHapticFeedback.current
	var tapStage by rememberSaveable { mutableIntStateOf(0) }
	val wakefulness = when (tapStage) {
		0 -> PIP_SLEEPY_WAKEFULNESS
		1 -> PIP_SQUINT_WAKEFULNESS
		else -> PIP_AWAKE_WAKEFULNESS
	}
	val stageCaptionRes = when (tapStage) {
		0 -> R.string.onb_a1_pip_stage_sleepy
		1 -> R.string.onb_a1_pip_stage_squint
		else -> R.string.onb_a1_pip_stage_awake
	}

	Column(
		modifier = modifier
			.fillMaxSize()
			.verticalScroll(rememberScrollState())
			.padding(horizontal = 24.dp, vertical = 12.dp),
		horizontalAlignment = Alignment.CenterHorizontally,
		verticalArrangement = Arrangement.spacedBy(16.dp),
	) {
		Text(
			text = stringResource(R.string.onb_a1_pip_headline),
			style = MaterialTheme.typography.headlineSmall,
			color = MaterialTheme.colorScheme.onSurface,
			textAlign = TextAlign.Center,
		)
		OnboardingMascot(
			wakefulness = wakefulness,
			size = 120.dp,
			modifier = Modifier.clickable {
				haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
				tapStage = (tapStage + 1) % PIP_STAGE_COUNT
			},
		)
		Text(
			text = stringResource(stageCaptionRes),
			style = MaterialTheme.typography.titleMedium,
			color = MaterialTheme.colorScheme.primary,
			textAlign = TextAlign.Center,
		)
		ArchetypeMirrorCard(
			archetype = state.archetype(),
			wakefulness = wakefulness,
		)
	}
}

@Composable
internal fun WaveHookScheduleStep(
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
			text = stringResource(R.string.onb_a1_schedule_headline),
			style = MaterialTheme.typography.headlineMedium,
			color = MaterialTheme.colorScheme.onSurface,
		)
		Text(
			text = stringResource(R.string.onb_a1_schedule_subtitle),
			style = MaterialTheme.typography.bodyMedium,
			color = MaterialTheme.colorScheme.onSurfaceVariant,
		)
		ScheduleSetupCard(
			state = state,
			onStartTimeChange = { hour, minute -> onAction(OnboardingAction.SetStartTime(hour, minute)) },
			onIntervalChange = { minutes -> onAction(OnboardingAction.SetIntervalMinutes(minutes)) },
			onToggleRepeatDay = { day -> onAction(OnboardingAction.ToggleRepeatDay(day)) },
			onSelectRepeatPreset = { days -> onAction(OnboardingAction.SetRepeatDays(days)) },
		)
	}
}

@Composable
internal fun WaveHookPermissionsStep(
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
			text = stringResource(R.string.onb_a1_perm_headline),
			style = MaterialTheme.typography.headlineMedium,
			color = MaterialTheme.colorScheme.onSurface,
		)
		Text(
			text = stringResource(R.string.onb_a1_perm_subtitle),
			style = MaterialTheme.typography.bodyMedium,
			color = MaterialTheme.colorScheme.onSurfaceVariant,
		)
		SoftPermissionContent(
			hasNotificationPermission = state.hasNotificationPermission,
			hasFullScreenIntentPermission = state.hasFullScreenIntentPermission,
			hasExactAlarmPermission = state.hasExactAlarmPermission,
			onRefreshPermissions = { onAction(OnboardingAction.RefreshPermissions) },
		)
	}
}

@Composable
internal fun WaveHookPaywallStep(
	state: OnboardingSharedState,
	modifier: Modifier = Modifier,
) {
	Column(
		modifier = modifier
			.fillMaxSize()
			.verticalScroll(rememberScrollState())
			.padding(horizontal = 24.dp, vertical = 12.dp),
	) {
		DaySixTrialPaywallContent(scheduleSummary = state.formattedRange())
	}
}
