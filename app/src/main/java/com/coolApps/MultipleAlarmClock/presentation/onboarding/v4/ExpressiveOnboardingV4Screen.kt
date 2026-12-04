package com.coolApps.MultipleAlarmClock.presentation.onboarding.v4

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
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

private const val V4_VARIANT = "v4"
private const val V4_TOTAL_STEPS = 11
private const val STEP_CONFESSION = 0
private const val STEP_RECLAIM_GOAL = 1
private const val STEP_INERTIA_SLIDERS = 2
private const val STEP_SNOOZE_FOG = 3
private const val STEP_ARCHETYPE = 4
private const val STEP_SCIENCE = 5
private const val STEP_SOUND_CHECK = 6
private const val STEP_RUNWAY = 7
private const val STEP_SOLI_NOTE = 8
private const val STEP_COMMITMENT = 9
private const val STEP_PAYWALL = 10
private const val ACT_TINT_FRACTION = 0.16f

private val ACT_ONE_INDIGO = Color(0xFF3949AB)
private val ACT_TWO_PLUM = Color(0xFF9C3D6B)
private val ACT_THREE_AMBER = Color(0xFFE69A28)

private val V4_STEP_NAMES = listOf(
	"morning_confession",
	"reclaim_goal",
	"inertia_sliders",
	"snooze_fog_cost",
	"archetype_mirror",
	"science_validation",
	"sound_check",
	"wake_runway",
	"soli_note",
	"commitment_ritual",
	"paywall",
)

@Composable
fun ExpressiveOnboardingV4Screen(
	onFinish: () -> Unit,
	modifier: Modifier = Modifier,
	viewModel: ExpressiveOnboardingViewModel = metroViewModel(),
) {
	val state by viewModel.uiState.collectAsStateWithLifecycle()
	val context = LocalContext.current
	var step by rememberSaveable { mutableIntStateOf(STEP_CONFESSION) }
	var isPermissionSheetVisible by rememberSaveable { mutableStateOf(false) }
	var hasHandledArmed by rememberSaveable { mutableStateOf(false) }

	DisposableEffect(step) {
		val stepName = V4_STEP_NAMES.getOrElse(step) { "unknown" }
		viewModel.trackStep(variant = V4_VARIANT, step = step + 1, stepName = stepName)
		onDispose {}
	}

	DisposableEffect(state.armedAlarm) {
		if (state.armedAlarm != null && !hasHandledArmed && step == STEP_COMMITMENT) {
			hasHandledArmed = true
			if (PermissionUtils.getRequiredPermissionSteps(context).isNotEmpty()) {
				isPermissionSheetVisible = true
			} else {
				step = STEP_PAYWALL
			}
		}
		onDispose {}
	}

	V4FlowHost(
		step = step,
		state = state,
		host = V4HostContext(
			isPermissionSheetVisible = isPermissionSheetVisible,
			onStepChange = { next -> step = next },
			onUpdateState = viewModel::updateState,
			onToggleDay = viewModel::toggleDay,
			onArmAlarm = { viewModel.armIntervalAlarm(V4_VARIANT) },
			onDismissPermissions = {
				isPermissionSheetVisible = false
				step = STEP_PAYWALL
			},
			onPaywallEvent = viewModel::onPaywallEvent,
			onPaywallFinish = { outcome ->
				viewModel.completeOnboarding(variant = V4_VARIANT, paywallOutcome = outcome)
				onFinish()
			},
		),
		modifier = modifier,
	)
}

private data class V4HostContext(
	val isPermissionSheetVisible: Boolean,
	val onStepChange: (Int) -> Unit,
	val onUpdateState: ((ExpressiveOnboardingState) -> ExpressiveOnboardingState) -> Unit,
	val onToggleDay: (DayOfWeek) -> Unit,
	val onArmAlarm: () -> Unit,
	val onDismissPermissions: () -> Unit,
	val onPaywallEvent: (PaywallEvent) -> Unit,
	val onPaywallFinish: (String) -> Unit,
)

@Composable
private fun V4FlowHost(
	step: Int,
	state: ExpressiveOnboardingState,
	host: V4HostContext,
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

	val primaryCta = v4PrimaryCtaText(step)
	val secondaryCta = if (step == STEP_SOLI_NOTE) stringResource(R.string.onb_b4_cta_skip_note) else null
	ExpressiveScaffold(
		stepKey = step,
		progress = (step + 1).toFloat() / V4_TOTAL_STEPS.toFloat(),
		backgroundTint = v4ActBackgroundTint(step),
		onBack = if (step > STEP_CONFESSION) {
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
				host.onStepChange(STEP_COMMITMENT)
			}
		} else {
			null
		},
		modifier = modifier,
	) { animatedStep ->
		V4StepContent(
			step = animatedStep,
			state = state,
			onAdvance = { host.onStepChange((animatedStep + 1).coerceAtMost(STEP_PAYWALL)) },
			onUpdateState = host.onUpdateState,
			onToggleDay = host.onToggleDay,
			onArmAlarm = host.onArmAlarm,
		)
	}

	if (host.isPermissionSheetVisible) {
		NonBlockingPermissionSheet(onDismiss = host.onDismissPermissions)
	}
}

@Composable
private fun V4StepContent(
	step: Int,
	state: ExpressiveOnboardingState,
	onAdvance: () -> Unit,
	onUpdateState: ((ExpressiveOnboardingState) -> ExpressiveOnboardingState) -> Unit,
	onToggleDay: (DayOfWeek) -> Unit,
	onArmAlarm: () -> Unit,
	modifier: Modifier = Modifier,
) {
	when (step) {
		STEP_CONFESSION -> V4ConfessionStep(
			selectedIndex = state.saboteurIndex,
			onSelect = { index ->
				onUpdateState { current ->
					current.copy(saboteurIndex = index, alarmCountBucket = index)
				}
				onAdvance()
			},
			modifier = modifier,
		)
		STEP_RECLAIM_GOAL -> V4ReclaimGoalStep(
			selectedIndex = state.reclaimGoalIndex,
			onSelect = { index -> onUpdateState { current -> current.copy(reclaimGoalIndex = index) } },
			modifier = modifier,
		)
		STEP_INERTIA_SLIDERS -> V4InertiaSlidersStep(
			state = state,
			onUpdateState = onUpdateState,
			modifier = modifier,
		)
		STEP_SNOOZE_FOG,
		STEP_ARCHETYPE,
		STEP_SCIENCE,
		STEP_SOUND_CHECK,
		-> V4ActTwoRouter(step = step, state = state, onUpdateState = onUpdateState, modifier = modifier)
		else -> V4ActThreeRouter(
			step = step,
			state = state,
			onUpdateState = onUpdateState,
			onToggleDay = onToggleDay,
			onArmAlarm = onArmAlarm,
			modifier = modifier,
		)
	}
}

@Composable
private fun V4ActTwoRouter(
	step: Int,
	state: ExpressiveOnboardingState,
	onUpdateState: ((ExpressiveOnboardingState) -> ExpressiveOnboardingState) -> Unit,
	modifier: Modifier = Modifier,
) {
	when (step) {
		STEP_SNOOZE_FOG -> V4SnoozeFogStep(state = state, modifier = modifier)
		STEP_ARCHETYPE -> V4ArchetypeMirrorStep(state = state, modifier = modifier)
		STEP_SCIENCE -> V4ScienceValidationStep(state = state, modifier = modifier)
		else -> V4SoundCheckStep(state = state, onUpdateState = onUpdateState, modifier = modifier)
	}
}

@Composable
private fun V4ActThreeRouter(
	step: Int,
	state: ExpressiveOnboardingState,
	onUpdateState: ((ExpressiveOnboardingState) -> ExpressiveOnboardingState) -> Unit,
	onToggleDay: (DayOfWeek) -> Unit,
	onArmAlarm: () -> Unit,
	modifier: Modifier = Modifier,
) {
	when (step) {
		STEP_RUNWAY -> V4RunwayStep(
			state = state,
			onUpdateState = onUpdateState,
			onToggleDay = onToggleDay,
			modifier = modifier,
		)
		STEP_SOLI_NOTE -> V4SoliNoteStep(
			wakeMessage = state.wakeMessage,
			onSelectMessage = { note -> onUpdateState { current -> current.copy(wakeMessage = note) } },
			modifier = modifier,
		)
		else -> V4CommitmentStep(
			state = state,
			onArmAlarm = onArmAlarm,
			modifier = modifier,
		)
	}
}

@ReadOnlyComposable
@Composable
private fun v4ActBackgroundTint(step: Int): Color {
	val base = MaterialTheme.colorScheme.surface
	val accent = when (step) {
		in STEP_CONFESSION..STEP_INERTIA_SLIDERS -> ACT_ONE_INDIGO
		in STEP_SNOOZE_FOG..STEP_SOUND_CHECK -> ACT_TWO_PLUM
		else -> ACT_THREE_AMBER
	}
	return lerp(start = base, stop = accent, fraction = ACT_TINT_FRACTION)
}

@ReadOnlyComposable
@Composable
private fun v4PrimaryCtaText(step: Int): String? = when (step) {
	STEP_CONFESSION, STEP_COMMITMENT -> null
	STEP_RECLAIM_GOAL -> stringResource(R.string.onb_b4_cta_continue)
	STEP_INERTIA_SLIDERS -> stringResource(R.string.onb_b4_cta_see_cost)
	STEP_SNOOZE_FOG -> stringResource(R.string.onb_b4_cta_meet_archetype)
	STEP_ARCHETYPE -> stringResource(R.string.onb_b4_cta_see_science)
	STEP_SCIENCE -> stringResource(R.string.onb_b4_cta_test_sound)
	STEP_SOUND_CHECK -> stringResource(R.string.onb_b4_cta_build_runway)
	STEP_RUNWAY -> stringResource(R.string.onb_b4_cta_add_note)
	STEP_SOLI_NOTE -> stringResource(R.string.onb_b4_cta_prepare_protocol)
	else -> null
}
