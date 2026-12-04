package com.coolApps.MultipleAlarmClock.presentation.onboarding.v2

import androidx.activity.compose.BackHandler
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
import com.coolApps.MultipleAlarmClock.presentation.onboarding.sharedb.SetBOnboardingScaffold
import com.coolApps.MultipleAlarmClock.presentation.onboarding.sharedb.SetBScaffoldState
import com.coolApps.MultipleAlarmClock.presentation.onboarding.sharedb.TransparentOnboardingPaywall
import com.coolApps.MultipleAlarmClock.presentation.onboarding.sharedb.formatMinutes
import dev.zacsweers.metrox.viewmodel.metroViewModel
import com.coolApps.MultipleAlarmClock.presentation.util.Permissions.PermissionStep
import java.time.DayOfWeek

internal const val V2_VARIANT = "v2"
internal const val V2_STEP_HOOK = 0
internal const val V2_STEP_DEPTH = 1
internal const val V2_STEP_SABOTEUR = 2
internal const val V2_STEP_VOLUME = 3
internal const val V2_STEP_ARCHETYPE = 4
internal const val V2_STEP_SOUND = 5
internal const val V2_STEP_TIME = 6
internal const val V2_STEP_CHAIN = 7
internal const val V2_STEP_BLUEPRINT = 8
internal const val V2_STEP_COMMIT = 9
internal const val V2_STEP_PAYWALL = 10
internal const val V2_STEP_READY = 11
private const val DEFAULT_START_MIN = 6 * 60 + 30
private const val DEFAULT_END_MIN = 7 * 60
private const val DEFAULT_INTERVAL = 5
private const val DEFAULT_SCORE = 0.6f
private const val OVERRIDE_VOLUME = 0.85f
private val V2_STEP_NAMES = listOf(
	"morning_hook", "deep_sleep_spectrum", "morning_saboteur", "volume_trap",
	"sleeper_archetype", "sound_shifter_preview", "pick_wake_time", "shape_interval_chain",
	"personalized_blueprint", "alarm_commit", "paywall", "first_morning_ready",
)

internal class V2FlowState {
	var currentStep by mutableIntStateOf(V2_STEP_HOOK)
	var depthScore by mutableFloatStateOf(DEFAULT_SCORE)
	var volumeScore by mutableFloatStateOf(DEFAULT_SCORE)
	var saboteurIndex by mutableIntStateOf(0)
	var startMin by mutableIntStateOf(DEFAULT_START_MIN)
	var endMin by mutableIntStateOf(DEFAULT_END_MIN)
	var intervalMin by mutableIntStateOf(DEFAULT_INTERVAL)
	var repeatDays by mutableStateOf<Set<DayOfWeek>>(DEFAULT_WEEKDAYS)
	var isArmed by mutableStateOf(false)
	var isPermissionSheetOpen by mutableStateOf(false)
	var paywallOutcome by mutableStateOf("free")
}

@Composable
fun OnboardingScreen2(
	modifier: Modifier = Modifier,
	viewModel: ExpressiveOnboardingViewModel = metroViewModel(),
	onFinish: () -> Unit = {},
) {
	val state = remember { V2FlowState() }
	val offeringState by viewModel.offeringState.collectAsStateWithLifecycle()
	val previewUris by viewModel.previewSoundUris.collectAsStateWithLifecycle()
	val missingPermissions by viewModel.missingPermissions.collectAsStateWithLifecycle()
	val armedAlarm by viewModel.armedAlarm.collectAsStateWithLifecycle()

	if (state.currentStep == V2_STEP_PAYWALL) {
		TransparentOnboardingPaywall(
			armedAlarmSummary = if (state.isArmed) formatMinutes(state.startMin) else null,
			offeringState = offeringState,
			onPaywallEvent = viewModel::onPaywallEvent,
			onContinueFree = { state.paywallOutcome = "free"; state.currentStep = V2_STEP_READY },
			onPurchase = { state.paywallOutcome = "purchased"; state.currentStep = V2_STEP_READY },
			modifier = modifier,
		)
		return
	}
	val finishNow = {
		viewModel.finishOnboarding(variant = V2_VARIANT, paywallOutcome = state.paywallOutcome)
		onFinish()
	}
	BackHandler(enabled = state.currentStep == V2_STEP_READY, onBack = finishNow)
	val scaffoldState = buildV2ScaffoldState(state, missingPermissions, viewModel)
	SetBOnboardingScaffold(
		state = scaffoldState,
		footer = {
			V2Footer(
				state = state,
				hasMissingPerms = missingPermissions.isNotEmpty(),
				onAdvance = {
					viewModel.trackStepAdvance(variant = V2_VARIANT, step = V2_STEP_NAMES[state.currentStep])
					state.currentStep = (state.currentStep + 1).coerceAtMost(maximumValue = V2_STEP_READY)
				},
				onArm = { armV2Alarm(state, viewModel) },
				onFinish = finishNow,
			)
		},
		modifier = modifier,
	) { step -> V2StepContent(step = step, state = state, previewUris = previewUris, armedAlarm = armedAlarm) }
}

private fun buildV2ScaffoldState(
	state: V2FlowState,
	missingPermissions: List<PermissionStep>,
	viewModel: ExpressiveOnboardingViewModel,
): SetBScaffoldState = SetBScaffoldState(
	step = state.currentStep,
	progress = (state.currentStep + 1).toFloat() / V2_STEP_READY,
	isBackEnabled = state.currentStep in V2_STEP_DEPTH..V2_STEP_COMMIT,
	isProgressVisible = state.currentStep != V2_STEP_HOOK,
	variant = V2_VARIANT,
	armedLabel = formatMinutes(state.startMin),
	isPermissionSheetOpen = state.isPermissionSheetOpen,
	missingPermissions = missingPermissions,
	onStepEntered = { step -> viewModel.trackScreen(variant = V2_VARIANT, step = V2_STEP_NAMES[step]) },
	onBack = {
		viewModel.trackStepBack(variant = V2_VARIANT, step = V2_STEP_NAMES[state.currentStep])
		state.currentStep = (state.currentStep - 1).coerceAtLeast(minimumValue = V2_STEP_HOOK)
	},
	onRefreshPermissions = viewModel::refreshPermissions,
	onPermissionResult = { id, granted -> viewModel.trackPermissionResult(variant = V2_VARIANT, permissionId = id, isGranted = granted) },
	onDismissPermissions = {
		state.isPermissionSheetOpen = false
		if (state.currentStep == V2_STEP_COMMIT) state.currentStep = V2_STEP_PAYWALL
	},
)

@Composable
private fun V2Footer(
	state: V2FlowState,
	hasMissingPerms: Boolean,
	onAdvance: () -> Unit,
	onArm: () -> Unit,
	onFinish: () -> Unit,
) {
	when (state.currentStep) {
		V2_STEP_HOOK -> ExpressivePrimaryCta(text = stringResource(R.string.onb_b2_hook_cta), onClick = onAdvance)
		V2_STEP_COMMIT -> ExpressivePrimaryCta(text = stringResource(R.string.onb_b2_commit_cta, formatMinutes(state.startMin)), onClick = onArm)
		V2_STEP_READY -> {
			if (hasMissingPerms) {
				TextButton(onClick = { state.isPermissionSheetOpen = true }) { Text(stringResource(R.string.onb_b2_ready_boost)) }
			}
			ExpressivePrimaryCta(text = stringResource(R.string.onb_b2_ready_done), onClick = onFinish)
		}
		else -> ExpressivePrimaryCta(text = stringResource(R.string.onb_continue), onClick = onAdvance)
	}
}

private fun armV2Alarm(state: V2FlowState, viewModel: ExpressiveOnboardingViewModel) {
	viewModel.armIntervalAlarm(
		request = AlarmArmRequest(
			variant = V2_VARIANT,
			startTotalMin = state.startMin,
			endTotalMin = state.endMin,
			intervalMin = state.intervalMin,
			repeatDays = state.repeatDays,
			message = "",
			isRandomSound = true,
			volumeOverride = OVERRIDE_VOLUME,
		),
	) { saved, hasMissing ->
		if (saved != null) state.isArmed = true
		if (hasMissing) state.isPermissionSheetOpen = true else state.currentStep = V2_STEP_PAYWALL
	}
}
