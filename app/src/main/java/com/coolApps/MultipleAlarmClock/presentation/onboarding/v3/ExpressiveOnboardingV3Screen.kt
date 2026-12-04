package com.coolApps.MultipleAlarmClock.presentation.onboarding.v3

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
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

private const val VARIANT_V3 = "v3"
private const val STEP_CRUSH = 0
private const val STEP_IDENTITY = 1
private const val STEP_SCULPT = 2
private const val STEP_MIRROR = 3
private const val STEP_CASCADE = 4
private const val STEP_HANDSHAKE = 5
private const val STEP_SHIELDS = 6
private const val STEP_DAWN_PASS = 7
private const val TOTAL_STEPS = 8

@Composable
fun ExpressiveOnboardingV3Screen(
	onFinish: () -> Unit,
	modifier: Modifier = Modifier,
	viewModel: ExpressiveOnboardingViewModel = metroViewModel(),
) {
	val state by viewModel.uiState.collectAsStateWithLifecycle()
	val context = LocalContext.current
	var currentStep by rememberSaveable { mutableIntStateOf(STEP_CRUSH) }
	var isCrushed by rememberSaveable { mutableStateOf(false) }
	var isPermissionSheetVisible by rememberSaveable { mutableStateOf(false) }
	var hasAutoOpenedShields by rememberSaveable { mutableStateOf(false) }

	DisposableEffect(currentStep) {
		viewModel.trackStep(variant = VARIANT_V3, step = currentStep + 1, stepName = v3StepName(currentStep))
		if (currentStep == STEP_SHIELDS && !hasAutoOpenedShields) {
			hasAutoOpenedShields = true
			if (PermissionUtils.getRequiredPermissionSteps(context).isNotEmpty()) {
				isPermissionSheetVisible = true
			}
		}
		onDispose {}
	}

	if (currentStep == STEP_DAWN_PASS) {
		TransparentOnboardingPaywall(
			offeringState = state.offeringState,
			armedWindowLabel = state.formattedWindow(),
			onEvent = viewModel::onPaywallEvent,
			onFinish = { outcome ->
				viewModel.completeOnboarding(variant = VARIANT_V3, paywallOutcome = outcome)
				onFinish()
			},
			modifier = modifier,
		)
		return
	}

	V3ScaffoldHost(
		state = state,
		currentStep = currentStep,
		host = V3HostContext(
			isCrushed = isCrushed,
			isPermissionSheetVisible = isPermissionSheetVisible,
			hasMissingPermissions = PermissionUtils.getRequiredPermissionSteps(context).isNotEmpty(),
			onCrushChange = { crushed -> isCrushed = crushed },
			onUpdateState = viewModel::updateState,
			onToggleDay = viewModel::toggleDay,
			onArm = { viewModel.armIntervalAlarm(VARIANT_V3) },
			onAdvance = { targetStep -> currentStep = targetStep },
			onBack = { if (currentStep > STEP_CRUSH) currentStep -= 1 },
			onOpenShields = { isPermissionSheetVisible = true },
			onDismissShields = { isPermissionSheetVisible = false },
		),
		modifier = modifier,
	)
}

private data class V3HostContext(
	val isCrushed: Boolean,
	val isPermissionSheetVisible: Boolean,
	val hasMissingPermissions: Boolean,
	val onCrushChange: (Boolean) -> Unit,
	val onUpdateState: ((ExpressiveOnboardingState) -> ExpressiveOnboardingState) -> Unit,
	val onToggleDay: (DayOfWeek) -> Unit,
	val onArm: () -> Unit,
	val onAdvance: (Int) -> Unit,
	val onBack: () -> Unit,
	val onOpenShields: () -> Unit,
	val onDismissShields: () -> Unit,
)

@Composable
private fun V3ScaffoldHost(
	state: ExpressiveOnboardingState,
	currentStep: Int,
	host: V3HostContext,
	modifier: Modifier = Modifier,
) {
	val primaryCta = v3PrimaryCtaLabel(step = currentStep, isArmed = state.armedAlarm != null)
	val onPrimary: (() -> Unit)? = when {
		currentStep == STEP_IDENTITY -> null
		currentStep == STEP_HANDSHAKE && state.armedAlarm == null -> null
		else -> {
			{ host.onAdvance(currentStep + 1) }
		}
	}

	ExpressiveScaffold(
		stepKey = currentStep,
		modifier = modifier,
		progress = (currentStep + 1).toFloat() / TOTAL_STEPS.toFloat(),
		onBack = if (currentStep > STEP_CRUSH) host.onBack else null,
		primaryCtaText = primaryCta,
		onPrimaryCta = onPrimary,
	) { animatedStep ->
		V3StepRouter(
			step = animatedStep,
			state = state,
			host = host,
		)
		if (host.isPermissionSheetVisible) {
			NonBlockingPermissionSheet(onDismiss = host.onDismissShields)
		}
	}
}

@Composable
private fun V3StepRouter(
	step: Int,
	state: ExpressiveOnboardingState,
	host: V3HostContext,
) {
	when (step) {
		STEP_CRUSH -> V3CrushStep(
			isCrushed = host.isCrushed,
			onCrush = { host.onCrushChange(true) },
			onReset = { host.onCrushChange(false) },
		)
		STEP_IDENTITY -> V3SleeperIdentityStep(
			selectedLevel = state.deepSleepLevel,
			onSelectIdentity = { level, intervalMin ->
				host.onUpdateState { current -> applyV3Identity(current, level, intervalMin) }
				host.onAdvance(STEP_SCULPT)
			},
		)
		STEP_SCULPT -> V3SculptWindowStep(
			state = state,
			onWindowChange = { startMin, endMin ->
				host.onUpdateState { current -> current.copy(startMinutesOfDay = startMin, endMinutesOfDay = endMin) }
			},
			onIntervalChange = { interval ->
				host.onUpdateState { current -> current.copy(intervalMinutes = interval) }
			},
		)
		STEP_MIRROR -> V3SleepMirrorStep(state = state)
		STEP_CASCADE -> V3CascadeStep(
			isVolumeOverrideEnabled = state.isVolumeOverrideEnabled,
			onToggleVolumeOverride = { enabled ->
				host.onUpdateState { current -> current.copy(isVolumeOverrideEnabled = enabled) }
			},
		)
		STEP_HANDSHAKE -> V3SunriseHandshakeStep(
			state = state,
			onToggleDay = host.onToggleDay,
			onArm = host.onArm,
		)
		STEP_SHIELDS -> V3WakeShieldsStep(
			hasMissingPermissions = host.hasMissingPermissions,
			onReviewShields = host.onOpenShields,
		)
	}
}

private fun applyV3Identity(
	current: ExpressiveOnboardingState,
	level: Int,
	intervalMin: Long,
): ExpressiveOnboardingState = when (level) {
	0 -> current.copy(deepSleepLevel = level, intervalMinutes = intervalMin, wakeRunway = 3)
	1 -> current.copy(deepSleepLevel = level, intervalMinutes = intervalMin, alarmCountBucket = 2)
	2 -> current.copy(deepSleepLevel = level, intervalMinutes = intervalMin, dismissalHabit = 3)
	else -> current.copy(
		deepSleepLevel = level,
		intervalMinutes = intervalMin,
		soundSensitivity = 3,
		volumeTrapLevel = 3,
		isRandomSoundEnabled = true,
		isVolumeOverrideEnabled = true,
	)
}

@Composable
@ReadOnlyComposable
private fun v3PrimaryCtaLabel(step: Int, isArmed: Boolean): String? = when (step) {
	STEP_CRUSH -> stringResource(R.string.onb_b3_s1_cta)
	STEP_IDENTITY -> null
	STEP_MIRROR -> stringResource(R.string.onb_b3_s4_cta)
	STEP_CASCADE -> stringResource(R.string.onb_b3_s5_cta)
	STEP_HANDSHAKE -> if (isArmed) stringResource(R.string.onb_b3_s6_cta) else null
	STEP_SHIELDS -> stringResource(R.string.onb_b3_s7_cta)
	else -> stringResource(R.string.onb_b3_cta_continue)
}

private fun v3StepName(step: Int): String = when (step) {
	STEP_CRUSH -> "ten_alarm_crush"
	STEP_IDENTITY -> "heavy_sleeper_identity"
	STEP_SCULPT -> "sculpt_wake_window"
	STEP_MIRROR -> "sleep_mirror"
	STEP_CASCADE -> "feel_the_cascade"
	STEP_HANDSHAKE -> "sunrise_handshake"
	STEP_SHIELDS -> "wake_shields"
	STEP_DAWN_PASS -> "dawn_pass"
	else -> "unknown"
}
