package com.coolApps.MultipleAlarmClock.presentation.onboarding.v4

import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.coolApps.MultipleAlarmClock.R
import com.coolApps.MultipleAlarmClock.presentation.onboarding.shared.DEFAULT_WEEKDAYS
import com.coolApps.MultipleAlarmClock.presentation.onboarding.sharedb.AlarmArmRequest
import com.coolApps.MultipleAlarmClock.presentation.onboarding.sharedb.ExpressiveOnboardingViewModel
import com.coolApps.MultipleAlarmClock.presentation.onboarding.sharedb.ExpressivePrimaryCta
import com.coolApps.MultipleAlarmClock.presentation.onboarding.sharedb.HoldToArmPill
import com.coolApps.MultipleAlarmClock.presentation.onboarding.sharedb.SetBOnboardingScaffold
import com.coolApps.MultipleAlarmClock.presentation.onboarding.sharedb.SetBScaffoldState
import com.coolApps.MultipleAlarmClock.presentation.onboarding.sharedb.TransparentOnboardingPaywall
import com.coolApps.MultipleAlarmClock.presentation.onboarding.sharedb.formatMinutes
import dev.zacsweers.metrox.viewmodel.metroViewModel
import com.coolApps.MultipleAlarmClock.presentation.util.Permissions.PermissionStep
import java.time.DayOfWeek

internal const val V4_VARIANT = "v4"
internal const val V4_STEP_CONFESS = 0
internal const val V4_STEP_GOAL = 1
internal const val V4_STEP_INERTIA = 2
internal const val V4_STEP_FOG = 3
internal const val V4_STEP_ARCHETYPE = 4
internal const val V4_STEP_SCIENCE = 5
internal const val V4_STEP_SOUND = 6
internal const val V4_STEP_WINDOW = 7
internal const val V4_STEP_DARE = 8
internal const val V4_STEP_PROTOCOL = 9
internal const val V4_STEP_PAYWALL = 10
private const val DEFAULT_START_MIN = 6 * 60 + 30
private const val DEFAULT_END_MIN = 7 * 60
private const val DEFAULT_INTERVAL = 5
private const val DEFAULT_SLIDER = 0.5f
private const val DEFAULT_VOLUME = 0.85f
private val V4_STEP_NAMES = listOf(
	"morning_confession", "reclaim_goal", "inertia_sliders", "snooze_fog_cost",
	"archetype_mirror", "science_validation", "sound_check", "wake_window",
	"soli_dare", "commitment_ritual", "transparent_unlock",
)

internal class V4FlowState {
	var currentStep by mutableIntStateOf(V4_STEP_CONFESS)
	var snoozeTier by mutableIntStateOf(1)
	var goalIndex by mutableIntStateOf(0)
	var dismissScore by mutableFloatStateOf(DEFAULT_SLIDER)
	var soundScore by mutableFloatStateOf(DEFAULT_SLIDER)
	var styleScore by mutableFloatStateOf(DEFAULT_SLIDER)
	var overrideVolume by mutableFloatStateOf(DEFAULT_VOLUME)
	var startMin by mutableIntStateOf(DEFAULT_START_MIN)
	var endMin by mutableIntStateOf(DEFAULT_END_MIN)
	var intervalMin by mutableIntStateOf(DEFAULT_INTERVAL)
	var repeatDays by mutableStateOf<Set<DayOfWeek>>(DEFAULT_WEEKDAYS)
	var dareMessage by mutableStateOf("")
	var isSoliAwake by mutableStateOf(false)
	var isArmed by mutableStateOf(false)
	var isPermissionSheetOpen by mutableStateOf(false)
}

@Composable
fun OnboardingScreen4(
	modifier: Modifier = Modifier,
	viewModel: ExpressiveOnboardingViewModel = metroViewModel(),
	onFinish: () -> Unit = {},
) {
	val state = remember { V4FlowState() }
	val offeringState by viewModel.offeringState.collectAsStateWithLifecycle()
	val previewUris by viewModel.previewSoundUris.collectAsStateWithLifecycle()
	val missingPermissions by viewModel.missingPermissions.collectAsStateWithLifecycle()

	if (state.currentStep == V4_STEP_PAYWALL) {
		TransparentOnboardingPaywall(
			armedAlarmSummary = if (state.isArmed) formatMinutes(state.startMin) else null,
			offeringState = offeringState,
			onPaywallEvent = viewModel::onPaywallEvent,
			onContinueFree = {
				viewModel.finishOnboarding(variant = V4_VARIANT, paywallOutcome = "free")
				onFinish()
			},
			onPurchase = {
				viewModel.finishOnboarding(variant = V4_VARIANT, paywallOutcome = "purchased")
				onFinish()
			},
			modifier = modifier,
		)
		return
	}

	val advance = {
		viewModel.trackStepAdvance(variant = V4_VARIANT, step = V4_STEP_NAMES[state.currentStep])
		state.currentStep = (state.currentStep + 1).coerceAtMost(maximumValue = V4_STEP_PAYWALL)
	}
	val scaffoldState = buildV4ScaffoldState(state, missingPermissions, viewModel)
	SetBOnboardingScaffold(
		state = scaffoldState,
		footer = { V4Footer(state = state, onNext = advance, onArm = { armV4Alarm(state, viewModel) }) },
		modifier = modifier,
	) { step ->
		V4StepContent(step = step, state = state, previewUris = previewUris)
	}
}

@Composable
private fun V4Footer(state: V4FlowState, onNext: () -> Unit, onArm: () -> Unit) {
	when (state.currentStep) {
		V4_STEP_SOUND -> {
			ExpressivePrimaryCta(text = stringResource(R.string.onb_b4_build_runway_cta), onClick = onNext)
			TextButton(onClick = onNext) { Text(stringResource(R.string.onb_sb_skip_audio)) }
		}
		V4_STEP_DARE -> {
			ExpressivePrimaryCta(
				text = stringResource(R.string.onb_sb_seal_for, formatMinutes(state.startMin)),
				onClick = { state.isSoliAwake = true; onNext() },
			)
			TextButton(onClick = onNext) { Text(stringResource(R.string.onb_sb_skip_note)) }
		}
		V4_STEP_PROTOCOL -> HoldToArmPill(
			idleText = stringResource(R.string.onb_sb_hold_arm_idle),
			armedText = stringResource(R.string.onb_sb_hold_arm_done),
			isArmed = state.isArmed,
			onArm = onArm,
		)
		else -> ExpressivePrimaryCta(text = stringResource(R.string.onb_continue), onClick = onNext)
	}
}

private fun armV4Alarm(state: V4FlowState, viewModel: ExpressiveOnboardingViewModel) {
	viewModel.armIntervalAlarm(
		request = AlarmArmRequest(
			variant = V4_VARIANT,
			startTotalMin = state.startMin,
			endTotalMin = state.endMin,
			intervalMin = state.intervalMin,
			repeatDays = state.repeatDays,
			message = state.dareMessage,
			isRandomSound = true,
			volumeOverride = state.overrideVolume,
		),
	) { saved, hasMissing ->
		if (saved != null) state.isArmed = true
		if (hasMissing) state.isPermissionSheetOpen = true else state.currentStep = V4_STEP_PAYWALL
	}
}

private fun buildV4ScaffoldState(
	state: V4FlowState,
	missingPermissions: List<PermissionStep>,
	viewModel: ExpressiveOnboardingViewModel,
): SetBScaffoldState = SetBScaffoldState(
	step = state.currentStep,
	progress = (state.currentStep + 1).toFloat() / V4_STEP_PAYWALL,
	isBackEnabled = state.currentStep in V4_STEP_GOAL..V4_STEP_PROTOCOL,
	isProgressVisible = true,
	variant = V4_VARIANT,
	armedLabel = formatMinutes(state.startMin),
	isPermissionSheetOpen = state.isPermissionSheetOpen,
	missingPermissions = missingPermissions,
	onStepEntered = { step -> viewModel.trackScreen(variant = V4_VARIANT, step = V4_STEP_NAMES[step]) },
	onBack = {
		viewModel.trackStepBack(variant = V4_VARIANT, step = V4_STEP_NAMES[state.currentStep])
		state.currentStep = (state.currentStep - 1).coerceAtLeast(minimumValue = V4_STEP_CONFESS)
	},
	onRefreshPermissions = viewModel::refreshPermissions,
	onPermissionResult = { id, granted -> viewModel.trackPermissionResult(variant = V4_VARIANT, permissionId = id, isGranted = granted) },
	onDismissPermissions = {
		state.isPermissionSheetOpen = false
		state.currentStep = V4_STEP_PAYWALL
	},
)
