package com.coolApps.MultipleAlarmClock.presentation.onboarding.flow3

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
import com.coolApps.MultipleAlarmClock.presentation.onboarding.shared.AlarmStretcherControl
import com.coolApps.MultipleAlarmClock.presentation.onboarding.shared.MorningTrap
import com.coolApps.MultipleAlarmClock.presentation.onboarding.shared.OnboardingSharedState
import com.coolApps.MultipleAlarmClock.presentation.onboarding.shared.SoftPermissionContent

@Composable
internal fun StretchHookStep(
	state: OnboardingSharedState,
	onWindowChange: (Int) -> Unit,
	onIntervalChange: (Long) -> Unit,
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
			text = stringResource(R.string.onb_a3_hook_headline),
			style = MaterialTheme.typography.headlineLarge,
			color = MaterialTheme.colorScheme.onSurface,
		)
		Text(
			text = stringResource(R.string.onb_a3_hook_clean_subtitle),
			style = MaterialTheme.typography.bodyLarge,
			color = MaterialTheme.colorScheme.onSurfaceVariant,
		)
		AlarmStretcherControl(
			state = state,
			onWindowChange = onWindowChange,
			onIntervalChange = onIntervalChange,
		)
	}
}

@Composable
internal fun StretchWakeTimeStep(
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

@Composable
internal fun StretchChallengeStep(
	selectedTrap: MorningTrap?,
	onSelectTrap: (MorningTrap) -> Unit,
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
			text = stringResource(R.string.onb_a3_challenge_headline),
			style = MaterialTheme.typography.headlineLarge,
			color = MaterialTheme.colorScheme.onSurface,
		)
		Text(
			text = stringResource(R.string.onb_a3_challenge_subtitle),
			style = MaterialTheme.typography.bodyLarge,
			color = MaterialTheme.colorScheme.onSurfaceVariant,
		)
		MorningTrap.entries.forEach { trap ->
			OnboardingChoiceCard(
				title = stringResource(trap.labelRes),
				subtitle = stringResource(trap.descriptionRes),
				isSelected = selectedTrap == trap,
				onClick = { onSelectTrap(trap) },
			)
		}
	}
}

@Composable
internal fun StretchPermissionsStep(
	state: OnboardingSharedState,
	onRefreshPermissions: () -> Unit,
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
			text = stringResource(R.string.onb_a1_perm_headline),
			style = MaterialTheme.typography.headlineLarge,
			color = MaterialTheme.colorScheme.onSurface,
		)
		Text(
			text = stringResource(R.string.onb_a1_perm_subtitle),
			style = MaterialTheme.typography.bodyLarge,
			color = MaterialTheme.colorScheme.onSurfaceVariant,
		)
		SoftPermissionContent(
			hasNotificationPermission = state.hasNotificationPermission,
			hasFullScreenIntentPermission = state.hasFullScreenIntentPermission,
			hasExactAlarmPermission = state.hasExactAlarmPermission,
			onRefreshPermissions = onRefreshPermissions,
		)
	}
}
