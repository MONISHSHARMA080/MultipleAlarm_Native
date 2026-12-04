package com.coolApps.MultipleAlarmClock.presentation.onboarding.v2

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

private const val VARIANT_V2 = "v2"
private const val STEP_HOOK = 0
private const val STEP_DEEP_SLEEP = 1
private const val STEP_SABOTEUR = 2
private const val STEP_VOLUME_TRAP = 3
private const val STEP_ARCHETYPE = 4
private const val STEP_SOUND_PREVIEW = 5
private const val STEP_WAKE_TIME = 6
private const val STEP_INTERVAL_CHAIN = 7
private const val STEP_BLUEPRINT = 8
private const val STEP_COMMIT = 9
private const val STEP_PAYWALL = 10
private const val STEP_READY = 11
private const val TOTAL_STEPS = 12
private const val MIN_SPAN_MINUTES = 15

private val V2_STEP_NAMES = listOf(
	"morning_hook",
	"deep_sleep_spectrum",
	"morning_saboteur",
	"volume_trap",
	"sleeper_archetype",
	"sound_shifter_preview",
	"pick_wake_time",
	"shape_interval_chain",
	"personalized_blueprint",
	"alarm_commit",
	"paywall",
	"first_morning_ready",
)

@Composable
fun ExpressiveOnboardingV2Screen(
	onFinish: () -> Unit,
	modifier: Modifier = Modifier,
	viewModel: ExpressiveOnboardingViewModel = metroViewModel(),
) {
	val state by viewModel.uiState.collectAsStateWithLifecycle()
	val context = LocalContext.current
	var currentStep by rememberSaveable { mutableIntStateOf(STEP_HOOK) }
	var isAwaitingArm by rememberSaveable { mutableStateOf(false) }
	var isPermissionSheetVisible by rememberSaveable { mutableStateOf(false) }
	var isBlueprintReady by rememberSaveable { mutableStateOf(false) }
	var paywallOutcome by rememberSaveable { mutableStateOf("dismissed") }

	DisposableEffect(currentStep) {
		viewModel.trackStep(variant = VARIANT_V2, step = currentStep + 1, stepName = V2_STEP_NAMES.getOrElse(currentStep) { "unknown" })
		onDispose {}
	}
	V2ArmCompletionEffect(isAwaitingArm = isAwaitingArm, isArmed = state.armedAlarm != null, context = context) { showPerms ->
		isAwaitingArm = false
		if (showPerms) isPermissionSheetVisible = true else currentStep = STEP_PAYWALL
	}

	if (currentStep == STEP_PAYWALL) {
		TransparentOnboardingPaywall(
			offeringState = state.offeringState,
			armedWindowLabel = state.formattedWindow(),
			onEvent = viewModel::onPaywallEvent,
			onFinish = { outcome ->
				paywallOutcome = outcome
				currentStep = STEP_READY
			},
			modifier = modifier,
		)
		return
	}

	val hasMissingPermissions = PermissionUtils.getRequiredPermissionSteps(context).isNotEmpty()
	V2ScaffoldHost(
		state = state,
		currentStep = currentStep,
		host = V2HostContext(
			isBlueprintReady = isBlueprintReady,
			isPermissionSheetVisible = isPermissionSheetVisible,
			hasMissingPermissions = hasMissingPermissions,
			onBlueprintReady = { isBlueprintReady = true },
			onUpdateState = viewModel::updateState,
			onToggleDay = viewModel::toggleDay,
			onAdvance = { targetStep -> currentStep = targetStep },
			onBack = { if (currentStep > STEP_HOOK) currentStep -= 1 },
			onArmClick = {
				handleV2ArmRequest(
					isAlreadyArmed = state.armedAlarm != null,
					hasMissingPermissions = hasMissingPermissions,
					onStartArming = { isAwaitingArm = true; viewModel.armIntervalAlarm(VARIANT_V2) },
					onShowPermissions = { isPermissionSheetVisible = true },
					onAdvancePaywall = { currentStep = STEP_PAYWALL },
				)
			},
			onOpenPermissions = { isPermissionSheetVisible = true },
			onDismissPermissions = { isPermissionSheetVisible = false; if (currentStep == STEP_COMMIT) currentStep = STEP_PAYWALL },
			onComplete = { viewModel.completeOnboarding(variant = VARIANT_V2, paywallOutcome = paywallOutcome); onFinish() },
		),
		modifier = modifier,
	)
}

@Composable
private fun V2ArmCompletionEffect(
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

private fun handleV2ArmRequest(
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

private data class V2HostContext(
	val isBlueprintReady: Boolean,
	val isPermissionSheetVisible: Boolean,
	val hasMissingPermissions: Boolean,
	val onBlueprintReady: () -> Unit,
	val onUpdateState: ((ExpressiveOnboardingState) -> ExpressiveOnboardingState) -> Unit,
	val onToggleDay: (DayOfWeek) -> Unit,
	val onAdvance: (Int) -> Unit,
	val onBack: () -> Unit,
	val onArmClick: () -> Unit,
	val onOpenPermissions: () -> Unit,
	val onDismissPermissions: () -> Unit,
	val onComplete: () -> Unit,
)

@Composable
private fun V2ScaffoldHost(
	state: ExpressiveOnboardingState,
	currentStep: Int,
	host: V2HostContext,
	modifier: Modifier = Modifier,
) {
	val primaryCta = v2PrimaryCtaLabel(currentStep)
	val onPrimary: (() -> Unit)? = when (currentStep) {
		STEP_SABOTEUR -> null
		STEP_COMMIT -> host.onArmClick
		STEP_READY -> host.onComplete
		else -> {
			{ host.onAdvance(currentStep + 1) }
		}
	}

	ExpressiveScaffold(
		stepKey = currentStep,
		modifier = modifier,
		progress = if (currentStep == STEP_HOOK) null else (currentStep + 1).toFloat() / TOTAL_STEPS.toFloat(),
		onBack = if (currentStep > STEP_HOOK && currentStep != STEP_READY) host.onBack else null,
		primaryCtaText = primaryCta,
		onPrimaryCta = onPrimary,
		isPrimaryCtaEnabled = currentStep != STEP_BLUEPRINT || host.isBlueprintReady,
		isPrimaryCtaLoading = currentStep == STEP_COMMIT && state.isArming,
	) { animatedStep ->
		V2StepRouter(
			step = animatedStep,
			state = state,
			host = host,
		)
		if (host.isPermissionSheetVisible) {
			NonBlockingPermissionSheet(onDismiss = host.onDismissPermissions)
		}
	}
}

@Composable
private fun V2StepRouter(
	step: Int,
	state: ExpressiveOnboardingState,
	host: V2HostContext,
) {
	if (step <= STEP_SOUND_PREVIEW) {
		V2EarlyStepRouter(
			step = step,
			state = state,
			onUpdateState = host.onUpdateState,
			onAdvance = host.onAdvance,
		)
	} else {
		V2LateStepRouter(
			step = step,
			state = state,
			host = host,
		)
	}
}

@Composable
private fun V2EarlyStepRouter(
	step: Int,
	state: ExpressiveOnboardingState,
	onUpdateState: ((ExpressiveOnboardingState) -> ExpressiveOnboardingState) -> Unit,
	onAdvance: (Int) -> Unit,
) {
	when (step) {
		STEP_HOOK -> V2HookStep()
		STEP_DEEP_SLEEP -> V2DeepSleepStep(
			deepSleepLevel = state.deepSleepLevel,
			onLevelChange = { level -> onUpdateState { it.copy(deepSleepLevel = level) } },
		)
		STEP_SABOTEUR -> V2SaboteurStep(
			selectedIndex = state.saboteurIndex,
			onSelectSaboteur = { index ->
				onUpdateState { current -> applySaboteurChoice(current, index) }
				onAdvance(STEP_VOLUME_TRAP)
			},
		)
		STEP_VOLUME_TRAP -> V2VolumeTrapStep(
			volumeTrapLevel = state.volumeTrapLevel,
			onLevelChange = { level ->
				onUpdateState { it.copy(volumeTrapLevel = level, isVolumeOverrideEnabled = level >= 2) }
			},
		)
		STEP_ARCHETYPE -> V2ArchetypeMirrorStep(state = state)
		STEP_SOUND_PREVIEW -> V2SoundPreviewStep(
			isVolumeOverrideEnabled = state.isVolumeOverrideEnabled,
			onToggleVolumeOverride = { enabled ->
				onUpdateState { it.copy(isVolumeOverrideEnabled = enabled) }
			},
		)
	}
}

@Composable
private fun V2LateStepRouter(
	step: Int,
	state: ExpressiveOnboardingState,
	host: V2HostContext,
) {
	when (step) {
		STEP_WAKE_TIME -> V2PickWakeTimeStep(
			state = state,
			onSelectStartMinutes = { startMin ->
				host.onUpdateState { current ->
					val span = (current.endMinutesOfDay - current.startMinutesOfDay).coerceAtLeast(MIN_SPAN_MINUTES)
					current.copy(startMinutesOfDay = startMin, endMinutesOfDay = startMin + span)
				}
			},
			onToggleDay = host.onToggleDay,
		)
		STEP_INTERVAL_CHAIN -> V2IntervalChainStep(
			state = state,
			onSelectChain = { intervalMin, windowMin ->
				host.onUpdateState { current ->
					current.copy(
						intervalMinutes = intervalMin,
						endMinutesOfDay = current.startMinutesOfDay + windowMin,
					)
				}
			},
		)
		STEP_BLUEPRINT -> V2BlueprintMorphStep(
			state = state,
			isReady = host.isBlueprintReady,
			onReady = host.onBlueprintReady,
		)
		STEP_COMMIT -> V2CommitStep(state = state)
		STEP_READY -> V2FirstMorningReadyStep(
			state = state,
			hasMissingPermissions = host.hasMissingPermissions,
			onBoostReliability = host.onOpenPermissions,
		)
	}
}

private fun applySaboteurChoice(
	current: ExpressiveOnboardingState,
	index: Int,
): ExpressiveOnboardingState = when (index) {
	0 -> current.copy(saboteurIndex = index, alarmCountBucket = 2, intervalMinutes = 5L)
	1 -> current.copy(saboteurIndex = index, isRandomSoundEnabled = true, soundSensitivity = 3)
	2 -> current.copy(saboteurIndex = index, isVolumeOverrideEnabled = true, volumeTrapLevel = 3)
	else -> current.copy(saboteurIndex = index, dismissalHabit = 3, deepSleepLevel = 3)
}

@Composable
@ReadOnlyComposable
private fun v2PrimaryCtaLabel(step: Int): String? = when (step) {
	STEP_HOOK -> stringResource(R.string.onb_b2_s1_cta)
	STEP_SABOTEUR -> null
	STEP_ARCHETYPE -> stringResource(R.string.onb_b2_s5_cta)
	STEP_INTERVAL_CHAIN -> stringResource(R.string.onb_b2_s8_cta)
	STEP_COMMIT -> stringResource(R.string.onb_b2_s10_cta)
	STEP_READY -> stringResource(R.string.onb_b2_s12_cta)
	else -> stringResource(R.string.onb_b2_cta_continue)
}
