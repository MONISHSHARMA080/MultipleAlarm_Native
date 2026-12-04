package com.coolApps.MultipleAlarmClock.presentation.onboarding.flow5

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
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.coolApps.MultipleAlarmClock.R
import com.coolApps.MultipleAlarmClock.data.paywall.PaywallTriggerType
import com.coolApps.MultipleAlarmClock.presentation.onboarding.shared.DaySixTrialPaywallContent
import com.coolApps.MultipleAlarmClock.presentation.onboarding.shared.OnboardingAction
import com.coolApps.MultipleAlarmClock.presentation.onboarding.shared.OnboardingSharedState
import com.coolApps.MultipleAlarmClock.presentation.onboarding.shared.OnboardingSharedViewModel
import com.coolApps.MultipleAlarmClock.presentation.onboarding.shared.OnboardingShell
import com.coolApps.MultipleAlarmClock.presentation.onboarding.shared.ScheduleSetupCard
import com.coolApps.MultipleAlarmClock.presentation.onboarding.shared.SoftPermissionContent
import com.coolApps.MultipleAlarmClock.presentation.onboarding.shared.formattedRange
import dev.zacsweers.metrox.viewmodel.metroViewModel
import java.util.Locale

private const val FLOW_ID = "set_a_flow5_quick_set"

private enum class QuickSetV5Step(
	@StringRes val primaryLabelRes: Int,
	@StringRes val secondaryLabelRes: Int,
) {
	INSTANT_SETUP(
		primaryLabelRes = R.string.onb_a5_setup_primary,
		secondaryLabelRes = R.string.onb_a5_setup_secondary,
	),
	PERMISSIONS(
		primaryLabelRes = R.string.onb_a5_perm_primary,
		secondaryLabelRes = R.string.onb_a5_perm_secondary,
	),
	PAYWALL(
		primaryLabelRes = R.string.onb_a5_paywall_primary,
		secondaryLabelRes = R.string.onb_a5_paywall_secondary,
	),
}

@Composable
fun QuickSetV5OnboardingScreen(
	onShowPaywall: (PaywallTriggerType) -> Unit,
	onNavigateHome: () -> Unit,
	modifier: Modifier = Modifier,
	viewModel: OnboardingSharedViewModel = metroViewModel(),
) {
	val state by viewModel.uiState.collectAsStateWithLifecycle()
	QuickSetV5OnboardingContent(
		state = state,
		onAction = viewModel::onAction,
		onShowPaywall = onShowPaywall,
		onNavigateHome = onNavigateHome,
		modifier = modifier,
	)
}

@Composable
private fun QuickSetV5OnboardingContent(
	state: OnboardingSharedState,
	onAction: (OnboardingAction) -> Unit,
	onShowPaywall: (PaywallTriggerType) -> Unit,
	onNavigateHome: () -> Unit,
	modifier: Modifier = Modifier,
) {
	var currentStep by rememberSaveable { mutableStateOf(QuickSetV5Step.INSTANT_SETUP) }
	val latestOnAction by rememberUpdatedState(onAction)

	DisposableEffect(currentStep) {
		latestOnAction(
			OnboardingAction.TrackStepViewed(
				flowId = FLOW_ID,
				stepName = currentStep.name.lowercase(Locale.US),
				stepIndex = currentStep.ordinal,
			),
		)
		onDispose {}
	}

	val progress = (currentStep.ordinal + 1).toFloat() / QuickSetV5Step.entries.size.toFloat()

	OnboardingShell(
		stepKey = currentStep,
		progress = progress,
		primaryLabel = stringResource(currentStep.primaryLabelRes),
		onPrimaryClick = {
			handleQuickSetPrimary(
				step = currentStep,
				onAction = onAction,
				onStepChange = { next -> currentStep = next },
				onShowPaywall = onShowPaywall,
			)
		},
		canGoBack = currentStep != QuickSetV5Step.INSTANT_SETUP,
		onBack = {
			val prevIndex = (currentStep.ordinal - 1).coerceAtLeast(0)
			currentStep = QuickSetV5Step.entries[prevIndex]
		},
		secondaryLabel = stringResource(currentStep.secondaryLabelRes),
		onSecondaryClick = {
			handleQuickSetSecondary(
				step = currentStep,
				onAction = onAction,
				onStepChange = { next -> currentStep = next },
				onNavigateHome = onNavigateHome,
			)
		},
		modifier = modifier,
	) { step ->
		QuickSetStepBody(
			step = step,
			state = state,
			onAction = onAction,
		)
	}
}

private fun handleQuickSetPrimary(
	step: QuickSetV5Step,
	onAction: (OnboardingAction) -> Unit,
	onStepChange: (QuickSetV5Step) -> Unit,
	onShowPaywall: (PaywallTriggerType) -> Unit,
) {
	when (step) {
		QuickSetV5Step.INSTANT_SETUP -> {
			onAction(OnboardingAction.SaveAlarm)
			onStepChange(QuickSetV5Step.PERMISSIONS)
		}
		QuickSetV5Step.PERMISSIONS -> {
			onAction(OnboardingAction.FinishOnboarding)
			onStepChange(QuickSetV5Step.PAYWALL)
		}
		QuickSetV5Step.PAYWALL -> onShowPaywall(PaywallTriggerType.OnboardingEnd)
	}
}

private fun handleQuickSetSecondary(
	step: QuickSetV5Step,
	onAction: (OnboardingAction) -> Unit,
	onStepChange: (QuickSetV5Step) -> Unit,
	onNavigateHome: () -> Unit,
) {
	when (step) {
		QuickSetV5Step.INSTANT_SETUP -> onStepChange(QuickSetV5Step.PERMISSIONS)
		QuickSetV5Step.PERMISSIONS -> {
			onAction(OnboardingAction.FinishOnboarding)
			onStepChange(QuickSetV5Step.PAYWALL)
		}
		QuickSetV5Step.PAYWALL -> onNavigateHome()
	}
}

@Composable
private fun QuickSetStepBody(
	step: QuickSetV5Step,
	state: OnboardingSharedState,
	onAction: (OnboardingAction) -> Unit,
) {
	when (step) {
		QuickSetV5Step.INSTANT_SETUP -> QuickSetInstantSetupStep(
			state = state,
			onAction = onAction,
		)
		QuickSetV5Step.PERMISSIONS -> QuickSetPermissionsStep(
			state = state,
			onRefreshPermissions = { onAction(OnboardingAction.RefreshPermissions) },
		)
		QuickSetV5Step.PAYWALL -> QuickSetPaywallStep(
			scheduleSummary = state.formattedRange(),
			isAlarmArmed = state.isAlarmSaved,
		)
	}
}

@Composable
private fun QuickSetInstantSetupStep(
	state: OnboardingSharedState,
	onAction: (OnboardingAction) -> Unit,
) {
	Column(
		modifier = Modifier
			.fillMaxSize()
			.verticalScroll(rememberScrollState())
			.padding(horizontal = 24.dp, vertical = 12.dp),
		verticalArrangement = Arrangement.spacedBy(16.dp),
	) {
		Text(
			text = stringResource(R.string.onb_a5_setup_title),
			style = MaterialTheme.typography.headlineMedium,
			color = MaterialTheme.colorScheme.onSurface,
		)
		Text(
			text = stringResource(R.string.onb_a5_setup_subtitle),
			style = MaterialTheme.typography.bodyMedium,
			color = MaterialTheme.colorScheme.onSurfaceVariant,
		)
		ScheduleSetupCard(
			state = state,
			onStartTimeChange = { hour, minute ->
				onAction(OnboardingAction.SetStartTime(hour = hour, minute = minute))
			},
			onIntervalChange = { minutes ->
				onAction(OnboardingAction.SetIntervalMinutes(minutes))
			},
			onToggleRepeatDay = { day ->
				onAction(OnboardingAction.ToggleRepeatDay(day))
			},
			onSelectRepeatPreset = { days ->
				onAction(OnboardingAction.SetRepeatDays(days))
			},
		)
	}
}

@Composable
private fun QuickSetPermissionsStep(
	state: OnboardingSharedState,
	onRefreshPermissions: () -> Unit,
) {
	Column(
		modifier = Modifier
			.fillMaxSize()
			.verticalScroll(rememberScrollState())
			.padding(horizontal = 24.dp, vertical = 12.dp),
		verticalArrangement = Arrangement.spacedBy(16.dp),
	) {
		Text(
			text = stringResource(R.string.onb_a5_perm_title),
			style = MaterialTheme.typography.headlineMedium,
			color = MaterialTheme.colorScheme.onSurface,
		)
		Text(
			text = stringResource(R.string.onb_a5_perm_subtitle),
			style = MaterialTheme.typography.bodyMedium,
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

@Composable
private fun QuickSetPaywallStep(scheduleSummary: String, isAlarmArmed: Boolean) {
	Column(
		modifier = Modifier
			.fillMaxSize()
			.verticalScroll(rememberScrollState())
			.padding(horizontal = 24.dp, vertical = 12.dp),
	) {
		DaySixTrialPaywallContent(
			scheduleSummary = scheduleSummary,
			isAlarmArmed = isAlarmArmed,
		)
	}
}
