package com.coolApps.MultipleAlarmClock.presentation.onboarding.v1

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.coolApps.MultipleAlarmClock.R
import com.coolApps.MultipleAlarmClock.presentation.onboarding.expressive.ExpressiveOnboardingState
import com.coolApps.MultipleAlarmClock.presentation.onboarding.expressive.ExpressiveOnboardingViewModel
import com.coolApps.MultipleAlarmClock.presentation.onboarding.expressive.ExpressiveScaffold
import com.coolApps.MultipleAlarmClock.presentation.onboarding.expressive.NonBlockingPermissionSheet
import com.coolApps.MultipleAlarmClock.presentation.onboarding.expressive.TransparentOnboardingPaywall
import com.coolApps.MultipleAlarmClock.presentation.onboarding.expressive.formattedWindow
import com.coolApps.MultipleAlarmClock.presentation.util.Permissions.PermissionUtils
import dev.zacsweers.metrox.viewmodel.metroViewModel
import java.time.DayOfWeek

private const val VARIANT_V1 = "v1"
private const val STEP_CONFESSION = 0
private const val STEP_WAKE_WINDOW = 1
private const val STEP_PERSISTENCE = 2
private const val STEP_MIRROR = 3
private const val STEP_SOUND_TASTE = 4
private const val STEP_ARM_ALARM = 5
private const val STEP_PAYWALL = 6
private const val TOTAL_STEPS = 7

private val V1_STEP_NAMES = listOf(
	"snooze_confession",
	"wake_window",
	"persistence",
	"mirror",
	"sound_taste",
	"arm_alarm",
	"paywall",
)

@Composable
fun ExpressiveOnboardingV1Screen(
	onFinish: () -> Unit,
	modifier: Modifier = Modifier,
	viewModel: ExpressiveOnboardingViewModel = metroViewModel(),
) {
	val state by viewModel.uiState.collectAsStateWithLifecycle()
	val context = LocalContext.current
	var currentStep by rememberSaveable { mutableIntStateOf(STEP_CONFESSION) }
	var isAwaitingArm by rememberSaveable { mutableStateOf(false) }
	var isPermissionSheetVisible by rememberSaveable { mutableStateOf(false) }

	DisposableEffect(currentStep) {
		viewModel.trackStep(variant = VARIANT_V1, step = currentStep + 1, stepName = V1_STEP_NAMES.getOrElse(currentStep) { "unknown" })
		onDispose {}
	}
	V1ArmCompletionEffect(
		isAwaitingArm = isAwaitingArm,
		isArmed = state.armedAlarm != null,
		context = context,
		onHandleArm = { shouldShowPermissions ->
			isAwaitingArm = false
			if (shouldShowPermissions) isPermissionSheetVisible = true else currentStep = STEP_PAYWALL
		},
	)

	if (currentStep == STEP_PAYWALL) {
		TransparentOnboardingPaywall(
			offeringState = state.offeringState,
			armedWindowLabel = state.formattedWindow(),
			onEvent = viewModel::onPaywallEvent,
			onFinish = { outcome ->
				viewModel.completeOnboarding(variant = VARIANT_V1, paywallOutcome = outcome)
				onFinish()
			},
			modifier = modifier,
		)
		return
	}

	V1ScaffoldHost(
		state = state,
		currentStep = currentStep,
		isPermissionSheetVisible = isPermissionSheetVisible,
		callbacks = V1Callbacks(
			onUpdateState = viewModel::updateState,
			onToggleDay = viewModel::toggleDay,
			onAdvance = { targetStep -> currentStep = targetStep },
			onBack = { if (currentStep > STEP_CONFESSION) currentStep -= 1 },
			onArmClick = {
				handleV1ArmRequest(
					isAlreadyArmed = state.armedAlarm != null,
					hasMissingPermissions = PermissionUtils.getRequiredPermissionSteps(context).isNotEmpty(),
					onStartArming = { isAwaitingArm = true; viewModel.armIntervalAlarm(VARIANT_V1) },
					onShowPermissions = { isPermissionSheetVisible = true },
					onAdvancePaywall = { currentStep = STEP_PAYWALL },
				)
			},
			onDismissPermissions = {
				isPermissionSheetVisible = false
				currentStep = STEP_PAYWALL
			},
		),
		modifier = modifier,
	)
}

@Composable
private fun V1ArmCompletionEffect(
	isAwaitingArm: Boolean,
	isArmed: Boolean,
	context: Context,
	onHandleArm: (shouldShowPermissions: Boolean) -> Unit,
) {
	val latestOnHandleArm by rememberUpdatedState(onHandleArm)
	DisposableEffect(key1 = isAwaitingArm, key2 = isArmed) {
		if (isAwaitingArm && isArmed) {
			latestOnHandleArm(PermissionUtils.getRequiredPermissionSteps(context).isNotEmpty())
		}
		onDispose {}
	}
}

private fun handleV1ArmRequest(
	isAlreadyArmed: Boolean,
	hasMissingPermissions: Boolean,
	onStartArming: () -> Unit,
	onShowPermissions: () -> Unit,
	onAdvancePaywall: () -> Unit,
) {
	when {
		!isAlreadyArmed -> onStartArming()
		hasMissingPermissions -> onShowPermissions()
		else -> onAdvancePaywall()
	}
}

private data class V1Callbacks(
	val onUpdateState: ((ExpressiveOnboardingState) -> ExpressiveOnboardingState) -> Unit,
	val onToggleDay: (DayOfWeek) -> Unit,
	val onAdvance: (Int) -> Unit,
	val onBack: () -> Unit,
	val onArmClick: () -> Unit,
	val onDismissPermissions: () -> Unit,
)

@Composable
private fun V1ScaffoldHost(
	state: ExpressiveOnboardingState,
	currentStep: Int,
	isPermissionSheetVisible: Boolean,
	callbacks: V1Callbacks,
	modifier: Modifier = Modifier,
) {
	val primaryCta = v1PrimaryCtaLabel(currentStep)
	val onPrimary: (() -> Unit)? = when (currentStep) {
		STEP_CONFESSION -> null
		STEP_ARM_ALARM -> callbacks.onArmClick
		else -> {
			{ callbacks.onAdvance(currentStep + 1) }
		}
	}

	ExpressiveScaffold(
		stepKey = currentStep,
		modifier = modifier,
		progress = (currentStep + 1).toFloat() / TOTAL_STEPS.toFloat(),
		onBack = if (currentStep > STEP_CONFESSION) callbacks.onBack else null,
		primaryCtaText = primaryCta,
		onPrimaryCta = onPrimary,
		isPrimaryCtaLoading = currentStep == STEP_ARM_ALARM && state.isArming,
	) { animatedStep ->
		V1StepContent(
			step = animatedStep,
			state = state,
			onUpdateState = callbacks.onUpdateState,
			onToggleDay = callbacks.onToggleDay,
			onAdvance = callbacks.onAdvance,
		)
		if (isPermissionSheetVisible) {
			NonBlockingPermissionSheet(onDismiss = callbacks.onDismissPermissions)
		}
	}
}

@Composable
private fun V1StepContent(
	step: Int,
	state: ExpressiveOnboardingState,
	onUpdateState: ((ExpressiveOnboardingState) -> ExpressiveOnboardingState) -> Unit,
	onToggleDay: (DayOfWeek) -> Unit,
	onAdvance: (Int) -> Unit,
) {
	when (step) {
		STEP_CONFESSION -> V1ConfessionStep(
			selectedBucket = state.alarmCountBucket,
			onSelectBucket = { bucket, startMin, endMin, intervalMin ->
				onUpdateState { current ->
					current.copy(
						alarmCountBucket = bucket,
						startMinutesOfDay = startMin,
						endMinutesOfDay = endMin,
						intervalMinutes = intervalMin,
					)
				}
				onAdvance(STEP_WAKE_WINDOW)
			},
		)
		STEP_WAKE_WINDOW -> V1WakeWindowStep(
			state = state,
			onWindowChange = { startMin, endMin ->
				onUpdateState { current ->
					current.copy(startMinutesOfDay = startMin, endMinutesOfDay = endMin)
				}
			},
		)
		STEP_PERSISTENCE -> V1PersistenceStep(
			state = state,
			onIntervalChange = { interval ->
				onUpdateState { current -> current.copy(intervalMinutes = interval) }
			},
			onRandomSoundChange = { enabled ->
				onUpdateState { current -> current.copy(isRandomSoundEnabled = enabled) }
			},
			onVolumeOverrideChange = { enabled ->
				onUpdateState { current -> current.copy(isVolumeOverrideEnabled = enabled) }
			},
		)
		STEP_MIRROR -> V1MirrorStep(state = state)
		STEP_SOUND_TASTE -> V1SoundTasteStep(
			isVolumeOverrideEnabled = state.isVolumeOverrideEnabled,
			onSkipAudio = { onAdvance(STEP_ARM_ALARM) },
		)
		STEP_ARM_ALARM -> V1ArmAlarmStep(
			state = state,
			onToggleDay = onToggleDay,
		)
	}
}

@Composable
@ReadOnlyComposable
private fun v1PrimaryCtaLabel(step: Int): String? = when (step) {
	STEP_CONFESSION -> null
	STEP_WAKE_WINDOW, STEP_PERSISTENCE -> stringResource(R.string.onb_b1_cta_continue)
	STEP_MIRROR -> stringResource(R.string.onb_b1_cta_hear)
	STEP_SOUND_TASTE -> stringResource(R.string.onb_b1_cta_next_arm)
	STEP_ARM_ALARM -> stringResource(R.string.onb_b1_cta_arm)
	else -> null
}
