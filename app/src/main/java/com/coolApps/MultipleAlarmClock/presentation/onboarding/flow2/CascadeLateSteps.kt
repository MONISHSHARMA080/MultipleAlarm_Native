package com.coolApps.MultipleAlarmClock.presentation.onboarding.flow2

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
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.coolApps.MultipleAlarmClock.R
import com.coolApps.MultipleAlarmClock.presentation.onboarding.shared.DaySixTrialPaywallContent
import com.coolApps.MultipleAlarmClock.presentation.onboarding.shared.OnboardingAction
import com.coolApps.MultipleAlarmClock.presentation.onboarding.shared.OnboardingMascot
import com.coolApps.MultipleAlarmClock.presentation.onboarding.shared.OnboardingSharedState
import com.coolApps.MultipleAlarmClock.presentation.onboarding.shared.RingPreviewButton
import com.coolApps.MultipleAlarmClock.presentation.onboarding.shared.ScheduleSetupCard
import com.coolApps.MultipleAlarmClock.presentation.onboarding.shared.SoftPermissionContent
import com.coolApps.MultipleAlarmClock.presentation.onboarding.shared.WeeklyRepeatSection
import com.coolApps.MultipleAlarmClock.presentation.onboarding.shared.alarmCount
import com.coolApps.MultipleAlarmClock.presentation.onboarding.shared.formattedRange

@Composable
internal fun CascadeLateStepBody(
	step: CascadeStep,
	state: OnboardingSharedState,
	onAction: (OnboardingAction) -> Unit,
	modifier: Modifier = Modifier,
) {
	when (step) {
		CascadeStep.RHYTHM_DEMO -> CascadeRhythmDemoStep(state = state, onAction = onAction, modifier = modifier)
		CascadeStep.FINE_TUNE -> CascadeFineTuneStep(state = state, onAction = onAction, modifier = modifier)
		CascadeStep.REPEAT_DAYS -> CascadeRepeatDaysStep(state = state, onAction = onAction, modifier = modifier)
		CascadeStep.PERMISSIONS -> CascadePermissionsStep(state = state, onAction = onAction, modifier = modifier)
		CascadeStep.CELEBRATION -> CascadeCelebrationStep(state = state, modifier = modifier)
		CascadeStep.PAYWALL -> CascadePaywallStep(state = state, modifier = modifier)
		CascadeStep.HOOK,
		CascadeStep.SLEEP_DEPTH,
		CascadeStep.MORNING_ENEMY,
		CascadeStep.WAKE_PRESETS,
		CascadeStep.ARCHETYPE,
		-> Unit
	}
}

@Composable
private fun CascadeRhythmDemoStep(
	state: OnboardingSharedState,
	onAction: (OnboardingAction) -> Unit,
	modifier: Modifier = Modifier,
) {
	Column(
		modifier = modifier
			.fillMaxSize()
			.verticalScroll(rememberScrollState())
			.padding(horizontal = 24.dp, vertical = 12.dp),
		verticalArrangement = Arrangement.spacedBy(18.dp),
	) {
		Text(
			text = stringResource(R.string.onb_a2_rhythm_headline),
			style = MaterialTheme.typography.headlineMedium,
			color = MaterialTheme.colorScheme.onSurface,
		)
		Text(
			text = stringResource(R.string.onb_a2_rhythm_subtitle),
			style = MaterialTheme.typography.bodyMedium,
			color = MaterialTheme.colorScheme.onSurfaceVariant,
		)
		RingPreviewButton()
		RandomizeSoundsProCard(
			isRandomizeSounds = state.isRandomizeSounds,
			onToggle = { enabled -> onAction(OnboardingAction.SetRandomizeSounds(enabled)) },
		)
	}
}

@Composable
private fun RandomizeSoundsProCard(
	isRandomizeSounds: Boolean,
	onToggle: (Boolean) -> Unit,
) {
	Surface(
		shape = RoundedCornerShape(22.dp),
		color = MaterialTheme.colorScheme.surfaceContainer,
		modifier = Modifier.fillMaxWidth(),
	) {
		Row(
			modifier = Modifier
				.fillMaxWidth()
				.padding(18.dp),
			verticalAlignment = Alignment.CenterVertically,
			horizontalArrangement = Arrangement.spacedBy(12.dp),
		) {
			Column(
				modifier = Modifier.weight(1f),
				verticalArrangement = Arrangement.spacedBy(4.dp),
			) {
				Row(
					verticalAlignment = Alignment.CenterVertically,
					horizontalArrangement = Arrangement.spacedBy(8.dp),
				) {
					Text(
						text = stringResource(R.string.onb_a2_rhythm_randomize_title),
						style = MaterialTheme.typography.titleSmall,
						color = MaterialTheme.colorScheme.onSurface,
					)
					ProBadgePill()
				}
				Text(
					text = stringResource(R.string.onb_a2_rhythm_randomize_desc),
					style = MaterialTheme.typography.bodySmall,
					color = MaterialTheme.colorScheme.onSurfaceVariant,
				)
			}
			Switch(
				checked = isRandomizeSounds,
				onCheckedChange = onToggle,
			)
		}
	}
}

@Composable
private fun ProBadgePill() {
	Surface(
		shape = CircleShape,
		color = MaterialTheme.colorScheme.tertiaryContainer,
	) {
		Text(
			text = stringResource(R.string.onb_a2_rhythm_pro_badge),
			style = MaterialTheme.typography.labelSmall,
			color = MaterialTheme.colorScheme.onTertiaryContainer,
			modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
		)
	}
}

@Composable
private fun CascadeFineTuneStep(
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
			text = stringResource(R.string.onb_a2_finetune_headline),
			style = MaterialTheme.typography.headlineMedium,
			color = MaterialTheme.colorScheme.onSurface,
		)
		Text(
			text = stringResource(R.string.onb_a2_finetune_subtitle),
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
private fun CascadeRepeatDaysStep(
	state: OnboardingSharedState,
	onAction: (OnboardingAction) -> Unit,
	modifier: Modifier = Modifier,
) {
	Column(
		modifier = modifier
			.fillMaxSize()
			.verticalScroll(rememberScrollState())
			.padding(horizontal = 24.dp, vertical = 12.dp),
		verticalArrangement = Arrangement.spacedBy(18.dp),
	) {
		Text(
			text = stringResource(R.string.onb_a2_repeat_headline),
			style = MaterialTheme.typography.headlineMedium,
			color = MaterialTheme.colorScheme.onSurface,
		)
		Text(
			text = stringResource(R.string.onb_a2_repeat_subtitle),
			style = MaterialTheme.typography.bodyMedium,
			color = MaterialTheme.colorScheme.onSurfaceVariant,
		)
		WeeklyRepeatSection(
			selectedDays = state.repeatDays,
			onToggleDay = { day -> onAction(OnboardingAction.ToggleRepeatDay(day)) },
			onSelectPreset = { days -> onAction(OnboardingAction.SetRepeatDays(days)) },
		)
		Surface(
			shape = RoundedCornerShape(18.dp),
			color = MaterialTheme.colorScheme.secondaryContainer,
			modifier = Modifier.fillMaxWidth(),
		) {
			Text(
				text = stringResource(R.string.onb_a2_repeat_sunday_callout),
				style = MaterialTheme.typography.bodyMedium,
				color = MaterialTheme.colorScheme.onSecondaryContainer,
				modifier = Modifier.padding(16.dp),
			)
		}
	}
}

@Composable
private fun CascadePermissionsStep(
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
			text = stringResource(R.string.onb_a2_perm_headline),
			style = MaterialTheme.typography.headlineMedium,
			color = MaterialTheme.colorScheme.onSurface,
		)
		Text(
			text = stringResource(R.string.onb_a2_perm_subtitle),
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
private fun CascadeCelebrationStep(
	state: OnboardingSharedState,
	modifier: Modifier = Modifier,
) {
	Column(
		modifier = modifier
			.fillMaxSize()
			.verticalScroll(rememberScrollState())
			.padding(horizontal = 24.dp, vertical = 20.dp),
		horizontalAlignment = Alignment.CenterHorizontally,
		verticalArrangement = Arrangement.spacedBy(18.dp),
	) {
		OnboardingMascot(
			wakefulness = 1f,
			size = 132.dp,
		)
		Text(
			text = stringResource(R.string.onb_a2_celebration_title, state.alarmCount()),
			style = MaterialTheme.typography.headlineMedium,
			color = MaterialTheme.colorScheme.onSurface,
			textAlign = TextAlign.Center,
		)
		Text(
			text = stringResource(R.string.onb_a2_celebration_subtitle),
			style = MaterialTheme.typography.bodyLarge,
			color = MaterialTheme.colorScheme.onSurfaceVariant,
			textAlign = TextAlign.Center,
		)
		Surface(
			shape = RoundedCornerShape(20.dp),
			color = MaterialTheme.colorScheme.primaryContainer,
			modifier = Modifier.fillMaxWidth(),
		) {
			Column(
				modifier = Modifier.padding(18.dp),
				horizontalAlignment = Alignment.CenterHorizontally,
				verticalArrangement = Arrangement.spacedBy(4.dp),
			) {
				Text(
					text = state.formattedRange(),
					style = MaterialTheme.typography.titleLarge,
					color = MaterialTheme.colorScheme.onPrimaryContainer,
				)
				Text(
					text = stringResource(
						R.string.onb_a_schedule_summary,
						state.alarmCount(),
						state.intervalMinutes,
					),
					style = MaterialTheme.typography.labelLarge,
					color = MaterialTheme.colorScheme.onPrimaryContainer,
				)
			}
		}
	}
}

@Composable
private fun CascadePaywallStep(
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
