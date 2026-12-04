package com.coolApps.MultipleAlarmClock.presentation.onboarding.v5

import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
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

internal const val V5_VARIANT = "v5"
internal const val V5_STEP_CRUSH = 0
internal const val V5_STEP_SNOOZE = 1
internal const val V5_STEP_WINDOW = 2
internal const val V5_STEP_MIRROR = 3
internal const val V5_STEP_SOUND = 4
internal const val V5_STEP_DARE = 5
internal const val V5_STEP_ARM = 6
internal const val V5_STEP_PAYWALL = 7
private const val DEFAULT_START_MIN = 6 * 60 + 30
private const val DEFAULT_END_MIN = 7 * 60
private const val DEFAULT_INTERVAL = 5
private const val OVERRIDE_VOLUME = 0.85f
private val V5_STEP_NAMES = listOf(
	"ten_alarm_crush", "snooze_confession", "wake_window", "archetype_mirror",
	"sound_shifter_demo", "soli_morning_dare", "arm_dawn", "pro_unlock",
)

internal class V5FlowState {
	var currentStep by mutableIntStateOf(V5_STEP_CRUSH)
	var isCrushed by mutableStateOf(false)
	var snoozeTier by mutableIntStateOf(1)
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
fun OnboardingScreen5(
	modifier: Modifier = Modifier,
	viewModel: ExpressiveOnboardingViewModel = metroViewModel(),
	onFinish: () -> Unit = {},
) {
	val state = remember { V5FlowState() }
	val offeringState by viewModel.offeringState.collectAsStateWithLifecycle()
	val previewUris by viewModel.previewSoundUris.collectAsStateWithLifecycle()
	val missingPermissions by viewModel.missingPermissions.collectAsStateWithLifecycle()

	if (state.currentStep == V5_STEP_PAYWALL) {
		TransparentOnboardingPaywall(
			armedAlarmSummary = if (state.isArmed) formatMinutes(state.startMin) else null,
			offeringState = offeringState,
			onPaywallEvent = viewModel::onPaywallEvent,
			onContinueFree = {
				viewModel.finishOnboarding(variant = V5_VARIANT, paywallOutcome = "free")
				onFinish()
			},
			onPurchase = {
				viewModel.finishOnboarding(variant = V5_VARIANT, paywallOutcome = "purchased")
				onFinish()
			},
			modifier = modifier,
		)
		return
	}

	val advance = {
		viewModel.trackStepAdvance(variant = V5_VARIANT, step = V5_STEP_NAMES[state.currentStep])
		state.currentStep = (state.currentStep + 1).coerceAtMost(maximumValue = V5_STEP_PAYWALL)
	}
	val scaffoldState = buildV5ScaffoldState(state, missingPermissions, viewModel)
	SetBOnboardingScaffold(
		state = scaffoldState,
		footer = { V5Footer(state = state, onNext = advance, onArm = { armV5Alarm(state, viewModel) }) },
		modifier = modifier,
	) { step ->
		V5StepContent(step = step, state = state, previewUris = previewUris)
	}
}

@Composable
private fun V5Footer(state: V5FlowState, onNext: () -> Unit, onArm: () -> Unit) {
	when (state.currentStep) {
		V5_STEP_CRUSH -> ExpressivePrimaryCta(
			text = stringResource(if (state.isCrushed) R.string.onb_continue else R.string.onb_sb_crush_cta),
			onClick = { state.isCrushed = true; onNext() },
		)
		V5_STEP_MIRROR -> ExpressivePrimaryCta(text = stringResource(R.string.onb_b5_mirror_cta), onClick = onNext)
		V5_STEP_SOUND -> {
			ExpressivePrimaryCta(text = stringResource(R.string.onb_continue), onClick = onNext)
			TextButton(onClick = onNext) { Text(stringResource(R.string.onb_sb_skip_audio)) }
		}
		V5_STEP_DARE -> {
			ExpressivePrimaryCta(
				text = stringResource(R.string.onb_sb_seal_for, formatMinutes(state.startMin)),
				onClick = { state.isSoliAwake = true; onNext() },
			)
			TextButton(onClick = onNext) { Text(stringResource(R.string.onb_sb_skip_note)) }
		}
		V5_STEP_ARM -> HoldToArmPill(
			idleText = stringResource(R.string.onb_sb_hold_arm_idle),
			armedText = stringResource(R.string.onb_sb_hold_arm_done),
			isArmed = state.isArmed,
			onArm = onArm,
		)
		else -> ExpressivePrimaryCta(text = stringResource(R.string.onb_continue), onClick = onNext)
	}
}

private fun armV5Alarm(state: V5FlowState, viewModel: ExpressiveOnboardingViewModel) {
	viewModel.armIntervalAlarm(
		request = AlarmArmRequest(
			variant = V5_VARIANT,
			startTotalMin = state.startMin,
			endTotalMin = state.endMin,
			intervalMin = state.intervalMin,
			repeatDays = state.repeatDays,
			message = state.dareMessage,
			isRandomSound = true,
			volumeOverride = OVERRIDE_VOLUME,
		),
	) { saved, hasMissing ->
		if (saved != null) state.isArmed = true
		if (hasMissing) state.isPermissionSheetOpen = true else state.currentStep = V5_STEP_PAYWALL
	}
}

private fun buildV5ScaffoldState(
	state: V5FlowState,
	missingPermissions: List<PermissionStep>,
	viewModel: ExpressiveOnboardingViewModel,
): SetBScaffoldState = SetBScaffoldState(
	step = state.currentStep,
	progress = (state.currentStep + 1).toFloat() / V5_STEP_PAYWALL,
	isBackEnabled = state.currentStep in V5_STEP_SNOOZE..V5_STEP_ARM,
	isProgressVisible = true,
	variant = V5_VARIANT,
	armedLabel = formatMinutes(state.startMin),
	isPermissionSheetOpen = state.isPermissionSheetOpen,
	missingPermissions = missingPermissions,
	onStepEntered = { step -> viewModel.trackScreen(variant = V5_VARIANT, step = V5_STEP_NAMES[step]) },
	onBack = {
		viewModel.trackStepBack(variant = V5_VARIANT, step = V5_STEP_NAMES[state.currentStep])
		state.currentStep = (state.currentStep - 1).coerceAtLeast(minimumValue = V5_STEP_CRUSH)
	},
	onRefreshPermissions = viewModel::refreshPermissions,
	onPermissionResult = { id, granted -> viewModel.trackPermissionResult(variant = V5_VARIANT, permissionId = id, isGranted = granted) },
	onDismissPermissions = {
		state.isPermissionSheetOpen = false
		state.currentStep = V5_STEP_PAYWALL
	},
)
