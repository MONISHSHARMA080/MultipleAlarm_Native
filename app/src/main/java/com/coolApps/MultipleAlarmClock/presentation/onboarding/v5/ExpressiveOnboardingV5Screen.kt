package com.coolApps.MultipleAlarmClock.presentation.onboarding.v5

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
import com.coolApps.MultipleAlarmClock.data.paywall.PaywallEvent
import com.coolApps.MultipleAlarmClock.presentation.onboarding.expressive.ExpressiveOnboardingState
import com.coolApps.MultipleAlarmClock.presentation.onboarding.expressive.ExpressiveOnboardingViewModel
import com.coolApps.MultipleAlarmClock.presentation.onboarding.expressive.ExpressiveScaffold
import com.coolApps.MultipleAlarmClock.presentation.onboarding.expressive.NonBlockingPermissionSheet
import com.coolApps.MultipleAlarmClock.presentation.onboarding.expressive.TransparentOnboardingPaywall
import com.coolApps.MultipleAlarmClock.presentation.onboarding.expressive.formattedWindow
import com.coolApps.MultipleAlarmClock.presentation.util.Permissions.PermissionUtils
import dev.zacsweers.metrox.viewmodel.metroViewModel
import java.time.DayOfWeek

private const val V5_VARIANT = "v5"
private const val V5_TOTAL_STEPS = 8
private const val STEP_CRUSH = 0
private const val STEP_CONFESSION = 1
private const val STEP_SCULPT = 2
private const val STEP_ARCHETYPE = 3
private const val STEP_SOUND = 4
private const val STEP_SOLI_NOTE = 5
private const val STEP_ARM = 6
private const val STEP_PAYWALL = 7

private val V5_STEP_NAMES = listOf(
	"ten_alarm_crush",
	"snooze_confession",
	"sculpt_wake_window",
	"archetype_mirror",
	"sound_shifter_demo",
	"soli_note",
	"arm_tomorrows_dawn",
	"paywall",
)

@Composable
fun ExpressiveOnboardingV5Screen(
	onFinish: () -> Unit,
	modifier: Modifier = Modifier,
	viewModel: ExpressiveOnboardingViewModel = metroViewModel(),
) {
	val state by viewModel.uiState.collectAsStateWithLifecycle()
	val context = LocalContext.current
	var step by rememberSaveable { mutableIntStateOf(STEP_CRUSH) }
	var isCrushed by rememberSaveable { mutableStateOf(false) }
	var isPermissionSheetVisible by rememberSaveable { mutableStateOf(false) }
	var hasHandledArmed by rememberSaveable { mutableStateOf(false) }

	DisposableEffect(step) {
		val stepName = V5_STEP_NAMES.getOrElse(step) { "unknown" }
		viewModel.trackStep(variant = V5_VARIANT, step = step + 1, stepName = stepName)
		onDispose {}
	}

	DisposableEffect(state.armedAlarm) {
		if (state.armedAlarm != null && !hasHandledArmed && step == STEP_ARM) {
			hasHandledArmed = true
			if (PermissionUtils.getRequiredPermissionSteps(context).isNotEmpty()) {
				isPermissionSheetVisible = true
			} else {
				step = STEP_PAYWALL
			}
		}
		onDispose {}
	}

	V5FlowHost(
		step = step,
		state = state,
		host = V5HostContext(
			isCrushed = isCrushed,
			isPermissionSheetVisible = isPermissionSheetVisible,
			onCrushChange = { crushed -> isCrushed = crushed },
			onStepChange = { next -> step = next },
			onUpdateState = viewModel::updateState,
			onToggleDay = viewModel::toggleDay,
			onArmAlarm = { viewModel.armIntervalAlarm(V5_VARIANT) },
			onDismissPermissions = {
				isPermissionSheetVisible = false
				step = STEP_PAYWALL
			},
			onPaywallEvent = viewModel::onPaywallEvent,
			onPaywallFinish = { outcome ->
				viewModel.completeOnboarding(variant = V5_VARIANT, paywallOutcome = outcome)
				onFinish()
			},
		),
		modifier = modifier,
	)
}

private data class V5HostContext(
	val isCrushed: Boolean,
	val isPermissionSheetVisible: Boolean,
	val onCrushChange: (Boolean) -> Unit,
	val onStepChange: (Int) -> Unit,
	val onUpdateState: ((ExpressiveOnboardingState) -> ExpressiveOnboardingState) -> Unit,
	val onToggleDay: (DayOfWeek) -> Unit,
	val onArmAlarm: () -> Unit,
	val onDismissPermissions: () -> Unit,
	val onPaywallEvent: (PaywallEvent) -> Unit,
	val onPaywallFinish: (String) -> Unit,
)

@Composable
private fun V5FlowHost(
	step: Int,
	state: ExpressiveOnboardingState,
	host: V5HostContext,
	modifier: Modifier = Modifier,
) {
	if (step == STEP_PAYWALL) {
		TransparentOnboardingPaywall(
			offeringState = state.offeringState,
			armedWindowLabel = state.formattedWindow(),
			onEvent = host.onPaywallEvent,
			onFinish = host.onPaywallFinish,
			modifier = modifier,
		)
		return
	}

	val primaryCta = v5PrimaryCtaText(step)
	val secondaryCta = if (step == STEP_SOLI_NOTE) stringResource(R.string.onb_b5_cta_skip_note) else null
	ExpressiveScaffold(
		stepKey = step,
		progress = (step + 1).toFloat() / V5_TOTAL_STEPS.toFloat(),
		onBack = if (step > STEP_CRUSH) {
			{ host.onStepChange(step - 1) }
		} else {
			null
		},
		primaryCtaText = primaryCta,
		onPrimaryCta = if (primaryCta != null) {
			{ host.onStepChange((step + 1).coerceAtMost(STEP_PAYWALL)) }
		} else {
			null
		},
		secondaryCtaText = secondaryCta,
		onSecondaryCta = if (secondaryCta != null) {
			{
				host.onUpdateState { current -> current.copy(wakeMessage = "") }
				host.onStepChange(STEP_ARM)
			}
		} else {
			null
		},
		modifier = modifier,
	) { animatedStep ->
		V5StepRouter(
			step = animatedStep,
			state = state,
			host = host,
		)
	}

	if (host.isPermissionSheetVisible) {
		NonBlockingPermissionSheet(onDismiss = host.onDismissPermissions)
	}
}

@Composable
private fun V5StepRouter(
	step: Int,
	state: ExpressiveOnboardingState,
	host: V5HostContext,
	modifier: Modifier = Modifier,
) {
	when (step) {
		STEP_CRUSH -> V5TenAlarmCrushStep(
			isCrushed = host.isCrushed,
			onCrush = { host.onCrushChange(true) },
			onReset = { host.onCrushChange(false) },
			modifier = modifier,
		)
		STEP_CONFESSION -> V5SnoozeConfessionStep(
			selectedBucket = state.alarmCountBucket,
			onSelectBucket = { bucket ->
				host.onUpdateState { current -> current.copy(alarmCountBucket = bucket) }
				host.onStepChange((step + 1).coerceAtMost(STEP_PAYWALL))
			},
			modifier = modifier,
		)
		STEP_SCULPT -> V5SculptWindowStep(
			state = state,
			onUpdateState = host.onUpdateState,
			modifier = modifier,
		)
		STEP_ARCHETYPE -> V5ArchetypeStatStep(state = state, modifier = modifier)
		STEP_SOUND -> V5SoundDemoStep(
			isVolumeOverrideEnabled = state.isVolumeOverrideEnabled,
			onToggleVolumeOverride = { enabled ->
				host.onUpdateState { current -> current.copy(isVolumeOverrideEnabled = enabled) }
			},
			onSkipAudio = { host.onStepChange((step + 1).coerceAtMost(STEP_PAYWALL)) },
			modifier = modifier,
		)
		STEP_SOLI_NOTE -> V5SoliNoteStep(
			wakeMessage = state.wakeMessage,
			onSelectMessage = { note -> host.onUpdateState { current -> current.copy(wakeMessage = note) } },
			modifier = modifier,
		)
		else -> V5ArmDawnStep(
			state = state,
			onToggleDay = host.onToggleDay,
			onArmAlarm = host.onArmAlarm,
			modifier = modifier,
		)
	}
}

@ReadOnlyComposable
@Composable
private fun v5PrimaryCtaText(step: Int): String? = when (step) {
	STEP_CRUSH -> stringResource(R.string.onb_b5_cta_start)
	STEP_CONFESSION, STEP_ARM -> null
	STEP_SCULPT -> stringResource(R.string.onb_b5_cta_profile)
	STEP_ARCHETYPE -> stringResource(R.string.onb_b5_cta_sound)
	STEP_SOUND -> stringResource(R.string.onb_b5_cta_note)
	STEP_SOLI_NOTE -> stringResource(R.string.onb_b5_cta_review)
	else -> null
}
