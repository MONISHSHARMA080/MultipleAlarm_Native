package com.coolApps.MultipleAlarmClock.presentation.onboarding.flow3

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.coolApps.MultipleAlarmClock.R
import com.coolApps.MultipleAlarmClock.presentation.onboarding.shared.DaySixTrialPaywallContent
import com.coolApps.MultipleAlarmClock.presentation.onboarding.shared.HoldToArmRitual
import com.coolApps.MultipleAlarmClock.presentation.onboarding.shared.OnboardingAction
import com.coolApps.MultipleAlarmClock.presentation.onboarding.shared.OnboardingMascot
import com.coolApps.MultipleAlarmClock.presentation.onboarding.shared.OnboardingSharedState
import com.coolApps.MultipleAlarmClock.presentation.onboarding.shared.ScheduleSetupCard
import com.coolApps.MultipleAlarmClock.presentation.onboarding.shared.SoftPermissionContent
import com.coolApps.MultipleAlarmClock.presentation.onboarding.shared.alarmCount
import com.coolApps.MultipleAlarmClock.presentation.onboarding.shared.archetype
import com.coolApps.MultipleAlarmClock.presentation.onboarding.shared.formattedRange

private const val HOLD_TO_ARM_DURATION_MS = 2_400L

@Composable
internal fun StretchLateStepBody(
	step: StretchStep,
	state: OnboardingSharedState,
	isRitualArmed: Boolean,
	onArmRitual: () -> Unit,
	onAction: (OnboardingAction) -> Unit,
	modifier: Modifier = Modifier,
) {
	when (step) {
		StretchStep.SCHEDULE -> StretchScheduleStep(state = state, onAction = onAction, modifier = modifier)
		StretchStep.HOLD_TO_ARM -> StretchHoldToArmStep(
			isRitualArmed = isRitualArmed,
			onArmRitual = onArmRitual,
			modifier = modifier,
		)
		StretchStep.PERMISSIONS -> StretchPermissionsStep(state = state, onAction = onAction, modifier = modifier)
		StretchStep.LOCKED_IN -> StretchLockedInStep(state = state, modifier = modifier)
		StretchStep.PAYWALL -> StretchPaywallStep(state = state, modifier = modifier)
		StretchStep.DONE -> StretchDoneStep(state = state, modifier = modifier)
		StretchStep.STRETCH_HOOK,
		StretchStep.MEET_PIP,
		StretchStep.HONEST_SLIDER,
		StretchStep.SEVEN_AM_DEFEATS,
		StretchStep.CADENCE_PICKER,
		StretchStep.ARCHETYPE,
		-> Unit
	}
}

@Composable
private fun StretchScheduleStep(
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
			text = stringResource(R.string.onb_a3_schedule_headline),
			style = MaterialTheme.typography.headlineMedium,
			color = MaterialTheme.colorScheme.onSurface,
		)
		Text(
			text = stringResource(R.string.onb_a3_schedule_subtitle),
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
private fun StretchHoldToArmStep(
	isRitualArmed: Boolean,
	onArmRitual: () -> Unit,
	modifier: Modifier = Modifier,
) {
	Column(
		modifier = modifier
			.fillMaxSize()
			.verticalScroll(rememberScrollState())
			.padding(horizontal = 24.dp, vertical = 20.dp),
		horizontalAlignment = Alignment.CenterHorizontally,
		verticalArrangement = Arrangement.spacedBy(20.dp),
	) {
		Text(
			text = stringResource(R.string.onb_a3_hold_headline),
			style = MaterialTheme.typography.headlineSmall,
			color = MaterialTheme.colorScheme.onSurface,
			textAlign = TextAlign.Center,
		)
		Text(
			text = stringResource(R.string.onb_a3_hold_subtitle),
			style = MaterialTheme.typography.bodyMedium,
			color = MaterialTheme.colorScheme.onSurfaceVariant,
			textAlign = TextAlign.Center,
		)
		HoldToArmRitual(
			isArmed = isRitualArmed,
			onArm = onArmRitual,
			durationMillis = HOLD_TO_ARM_DURATION_MS,
		)
	}
}

@Composable
private fun StretchPermissionsStep(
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
			text = stringResource(R.string.onb_a3_perm_headline),
			style = MaterialTheme.typography.headlineMedium,
			color = MaterialTheme.colorScheme.onSurface,
		)
		Text(
			text = stringResource(R.string.onb_a3_perm_subtitle),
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
private fun StretchLockedInStep(
	state: OnboardingSharedState,
	modifier: Modifier = Modifier,
) {
	Column(
		modifier = modifier
			.fillMaxSize()
			.verticalScroll(rememberScrollState())
			.padding(horizontal = 24.dp, vertical = 16.dp),
		horizontalAlignment = Alignment.CenterHorizontally,
		verticalArrangement = Arrangement.spacedBy(16.dp),
	) {
		OnboardingMascot(wakefulness = 1f, size = 120.dp)
		Text(
			text = stringResource(R.string.onb_a3_locked_headline),
			style = MaterialTheme.typography.headlineMedium,
			color = MaterialTheme.colorScheme.onSurface,
			textAlign = TextAlign.Center,
		)
		Text(
			text = stringResource(R.string.onb_a3_locked_armed_count, state.alarmCount()),
			style = MaterialTheme.typography.titleMedium,
			color = MaterialTheme.colorScheme.primary,
		)
		LockedInSummaryCard(state = state)
	}
}

@Composable
private fun LockedInSummaryCard(state: OnboardingSharedState) {
	Surface(
		shape = RoundedCornerShape(22.dp),
		color = MaterialTheme.colorScheme.surfaceContainer,
		modifier = Modifier.fillMaxWidth(),
	) {
		Column(
			modifier = Modifier.padding(20.dp),
			verticalArrangement = Arrangement.spacedBy(10.dp),
		) {
			SummaryInfoRow(
				label = stringResource(R.string.onb_a3_locked_schedule_label),
				value = state.formattedRange(),
			)
			SummaryInfoRow(
				label = stringResource(R.string.onb_a3_locked_archetype_label),
				value = stringResource(state.archetype().titleRes),
			)
			SummaryInfoRow(
				label = stringResource(R.string.onb_a3_locked_tone_label),
				value = stringResource(state.mascotTone.labelRes),
			)
		}
	}
}

@Composable
private fun SummaryInfoRow(
	label: String,
	value: String,
) {
	Row(
		modifier = Modifier.fillMaxWidth(),
		horizontalArrangement = Arrangement.SpaceBetween,
		verticalAlignment = Alignment.CenterVertically,
	) {
		Text(
			text = label,
			style = MaterialTheme.typography.bodyMedium,
			color = MaterialTheme.colorScheme.onSurfaceVariant,
		)
		Text(
			text = value,
			style = MaterialTheme.typography.titleSmall,
			color = MaterialTheme.colorScheme.onSurface,
		)
	}
}

@Composable
private fun StretchPaywallStep(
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

@Composable
private fun StretchDoneStep(
	state: OnboardingSharedState,
	modifier: Modifier = Modifier,
) {
	Column(
		modifier = modifier
			.fillMaxSize()
			.verticalScroll(rememberScrollState())
			.padding(horizontal = 24.dp, vertical = 28.dp),
		horizontalAlignment = Alignment.CenterHorizontally,
		verticalArrangement = Arrangement.spacedBy(18.dp),
	) {
		OnboardingMascot(wakefulness = 1f, size = 140.dp)
		Text(
			text = stringResource(R.string.onb_a3_done_headline),
			style = MaterialTheme.typography.headlineMedium,
			color = MaterialTheme.colorScheme.onSurface,
			textAlign = TextAlign.Center,
		)
		Text(
			text = stringResource(R.string.onb_a3_done_subtitle, state.alarmCount()),
			style = MaterialTheme.typography.bodyLarge,
			color = MaterialTheme.colorScheme.onSurfaceVariant,
			textAlign = TextAlign.Center,
		)
	}
}
