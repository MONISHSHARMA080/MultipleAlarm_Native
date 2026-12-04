package com.coolApps.MultipleAlarmClock.presentation.onboarding.v3

import android.net.Uri
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.coolApps.MultipleAlarmClock.R
import com.coolApps.MultipleAlarmClock.presentation.onboarding.shared.DEFAULT_WEEKDAYS
import com.coolApps.MultipleAlarmClock.presentation.onboarding.sharedb.AlarmArmRequest
import com.coolApps.MultipleAlarmClock.presentation.onboarding.sharedb.ExpressiveChoiceCard
import com.coolApps.MultipleAlarmClock.presentation.onboarding.sharedb.ExpressiveOnboardingViewModel
import com.coolApps.MultipleAlarmClock.presentation.onboarding.sharedb.ExpressivePrimaryCta
import com.coolApps.MultipleAlarmClock.presentation.onboarding.sharedb.HoldToArmPill
import com.coolApps.MultipleAlarmClock.presentation.onboarding.sharedb.HorizonWakeArc
import com.coolApps.MultipleAlarmClock.presentation.onboarding.sharedb.IntervalSegmentedSelector
import com.coolApps.MultipleAlarmClock.presentation.onboarding.sharedb.SetBOnboardingScaffold
import com.coolApps.MultipleAlarmClock.presentation.onboarding.sharedb.SetBScaffoldState
import com.coolApps.MultipleAlarmClock.presentation.onboarding.sharedb.SoundShifterPreviewCard
import com.coolApps.MultipleAlarmClock.presentation.onboarding.sharedb.TenAlarmCrushCard
import com.coolApps.MultipleAlarmClock.presentation.onboarding.sharedb.TransparentOnboardingPaywall
import com.coolApps.MultipleAlarmClock.presentation.onboarding.sharedb.WakeWindowRangeSlider
import com.coolApps.MultipleAlarmClock.presentation.onboarding.sharedb.WeekdayChipRow
import com.coolApps.MultipleAlarmClock.presentation.onboarding.sharedb.formatMinutes
import com.coolApps.MultipleAlarmClock.presentation.util.Permissions.PermissionStep
import dev.zacsweers.metrox.viewmodel.metroViewModel
import java.time.DayOfWeek

private const val VARIANT = "v3"
private const val STEP_CRUSH = 0
private const val STEP_IDENTITY = 1
private const val STEP_HORIZON = 2
private const val STEP_MIRROR = 3
private const val STEP_CASCADE = 4
private const val STEP_HANDSHAKE = 5
private const val STEP_PAYWALL = 6
private const val DEFAULT_START_MIN = 6 * 60 + 30
private const val DEFAULT_END_MIN = 7 * 60
private const val DEFAULT_INTERVAL_MIN = 5
private const val OVERRIDE_VOLUME = 0.85f
private val STEP_NAMES = listOf("ten_alarm_crush", "sleeper_identity", "horizon_wake_window", "sleep_mirror", "feel_the_cascade", "sunrise_handshake", "dawn_pass")
private val IDENTITIES = listOf(
	R.string.onb_b3_id_1_title to R.string.onb_b3_id_1_sub,
	R.string.onb_b3_id_2_title to R.string.onb_b3_id_2_sub,
	R.string.onb_b3_id_3_title to R.string.onb_b3_id_3_sub,
)

private class V3FlowState {
	var currentStep by mutableIntStateOf(STEP_CRUSH)
	var isCrushed by mutableStateOf(false)
	var identityIdx by mutableIntStateOf(1)
	var startMin by mutableIntStateOf(DEFAULT_START_MIN)
	var endMin by mutableIntStateOf(DEFAULT_END_MIN)
	var intervalMin by mutableIntStateOf(DEFAULT_INTERVAL_MIN)
	var repeatDays by mutableStateOf<Set<DayOfWeek>>(DEFAULT_WEEKDAYS)
	var isArmed by mutableStateOf(false)
	var isPermissionSheetOpen by mutableStateOf(false)
}

@Composable
fun OnboardingScreen3(
	modifier: Modifier = Modifier,
	viewModel: ExpressiveOnboardingViewModel = metroViewModel(),
	onFinish: () -> Unit = {},
) {
	val state = remember { V3FlowState() }
	val offeringState by viewModel.offeringState.collectAsStateWithLifecycle()
	val previewUris by viewModel.previewSoundUris.collectAsStateWithLifecycle()
	val missingPermissions by viewModel.missingPermissions.collectAsStateWithLifecycle()

	if (state.currentStep == STEP_PAYWALL) {
		TransparentOnboardingPaywall(
			armedAlarmSummary = if (state.isArmed) formatMinutes(state.startMin) else null,
			offeringState = offeringState,
			onPaywallEvent = viewModel::onPaywallEvent,
			onContinueFree = { viewModel.finishOnboarding(variant = VARIANT, paywallOutcome = "free"); onFinish() },
			onPurchase = { viewModel.finishOnboarding(variant = VARIANT, paywallOutcome = "purchased"); onFinish() },
			modifier = modifier,
		)
		return
	}
	val advance = {
		viewModel.trackStepAdvance(variant = VARIANT, step = STEP_NAMES[state.currentStep])
		state.currentStep = (state.currentStep + 1).coerceAtMost(maximumValue = STEP_PAYWALL)
	}
	SetBOnboardingScaffold(
		state = buildV3ScaffoldState(state, missingPermissions, viewModel),
		footer = { V3Footer(state = state, onNext = advance, onArm = { armV3Alarm(state, viewModel) }) },
		modifier = modifier,
	) { step -> V3StepBody(step = step, state = state, previewUris = previewUris) }
}

private fun buildV3ScaffoldState(
	state: V3FlowState,
	missingPermissions: List<PermissionStep>,
	viewModel: ExpressiveOnboardingViewModel,
): SetBScaffoldState = SetBScaffoldState(
	step = state.currentStep,
	progress = (state.currentStep + 1).toFloat() / STEP_PAYWALL,
	isBackEnabled = state.currentStep in STEP_IDENTITY..STEP_HANDSHAKE,
	isProgressVisible = true,
	variant = VARIANT,
	armedLabel = formatMinutes(state.startMin),
	isPermissionSheetOpen = state.isPermissionSheetOpen,
	missingPermissions = missingPermissions,
	onStepEntered = { step -> viewModel.trackScreen(variant = VARIANT, step = STEP_NAMES[step]) },
	onBack = {
		viewModel.trackStepBack(variant = VARIANT, step = STEP_NAMES[state.currentStep])
		state.currentStep = (state.currentStep - 1).coerceAtLeast(minimumValue = STEP_CRUSH)
	},
	onRefreshPermissions = viewModel::refreshPermissions,
	onPermissionResult = { id, granted -> viewModel.trackPermissionResult(variant = VARIANT, permissionId = id, isGranted = granted) },
	onDismissPermissions = { state.isPermissionSheetOpen = false; state.currentStep = STEP_PAYWALL },
)

private fun armV3Alarm(state: V3FlowState, viewModel: ExpressiveOnboardingViewModel) {
	viewModel.armIntervalAlarm(
		request = AlarmArmRequest(
			variant = VARIANT,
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
		if (hasMissing) state.isPermissionSheetOpen = true else state.currentStep = STEP_PAYWALL
	}
}

@Composable
private fun ColumnScope.V3StepBody(step: Int, state: V3FlowState, previewUris: List<Uri>) {
	when (step) {
		STEP_CRUSH -> {
			Text(text = stringResource(R.string.onb_b3_crush_title), style = MaterialTheme.typography.displaySmall, fontWeight = FontWeight.Bold)
			Text(text = stringResource(R.string.onb_b3_crush_sub), style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
			TenAlarmCrushCard(isCrushed = state.isCrushed, onCrush = { state.isCrushed = true })
		}
		STEP_IDENTITY -> V3IdentityStep(state.identityIdx) { state.identityIdx = it }
		STEP_HORIZON -> {
			Text(text = stringResource(R.string.onb_b3_sculpt_title), style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
			HorizonWakeArc(startMin = state.startMin, endMin = state.endMin, intervalMin = state.intervalMin)
			WakeWindowRangeSlider(startMin = state.startMin, endMin = state.endMin, intervalMin = state.intervalMin, onRangeChange = { s, e -> state.startMin = s; state.endMin = e })
			IntervalSegmentedSelector(intervalMin = state.intervalMin, onSelect = { state.intervalMin = it })
		}
		STEP_MIRROR -> {
			val (titleRes, subRes) = IDENTITIES[state.identityIdx.coerceIn(IDENTITIES.indices)]
			Text(text = stringResource(R.string.onb_b1_mirror_title, stringResource(titleRes)), style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
			Text(text = stringResource(subRes), style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
			HorizonWakeArc(startMin = state.startMin, endMin = state.endMin, intervalMin = state.intervalMin)
		}
		STEP_CASCADE -> {
			Text(text = stringResource(R.string.onb_b3_cascade_title), style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
			Text(text = stringResource(R.string.onb_b3_cascade_sub), style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
			SoundShifterPreviewCard(previewUris = previewUris)
		}
		else -> V3HandshakeStep(state)
	}
}

@Composable
private fun ColumnScope.V3Footer(state: V3FlowState, onNext: () -> Unit, onArm: () -> Unit) {
	when (state.currentStep) {
		STEP_CRUSH -> ExpressivePrimaryCta(
			text = stringResource(if (state.isCrushed) R.string.onb_continue else R.string.onb_sb_crush_cta),
			onClick = { state.isCrushed = true; onNext() },
		)
		STEP_MIRROR -> ExpressivePrimaryCta(text = stringResource(R.string.onb_b3_mirror_cta), onClick = onNext)
		STEP_CASCADE -> {
			ExpressivePrimaryCta(text = stringResource(R.string.onb_b3_cascade_cta), onClick = onNext)
			TextButton(onClick = onNext) { Text(stringResource(R.string.onb_sb_skip_demo)) }
		}
		STEP_HANDSHAKE -> HoldToArmPill(
			idleText = stringResource(R.string.onb_sb_hold_arm_idle),
			armedText = stringResource(R.string.onb_sb_hold_arm_done),
			isArmed = state.isArmed,
			onArm = onArm,
		)
		else -> ExpressivePrimaryCta(text = stringResource(R.string.onb_continue), onClick = onNext)
	}
}

@Composable
private fun ColumnScope.V3IdentityStep(identityIdx: Int, onSelect: (Int) -> Unit) {
	Text(text = stringResource(R.string.onb_b3_id_title), style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
	IDENTITIES.forEachIndexed { idx, (titleRes, subRes) ->
		ExpressiveChoiceCard(title = stringResource(titleRes), subtitle = stringResource(subRes), isSelected = identityIdx == idx, onClick = { onSelect(idx) })
	}
}

@Composable
private fun ColumnScope.V3HandshakeStep(state: V3FlowState) {
	Text(text = stringResource(R.string.onb_b3_handshake_title), style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
	Surface(shape = RoundedCornerShape(24.dp), color = MaterialTheme.colorScheme.surfaceContainerHigh, modifier = Modifier.fillMaxWidth()) {
		Column(modifier = Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
			Text(text = stringResource(R.string.onb_time_range_arrow, formatMinutes(state.startMin), formatMinutes(state.endMin)), style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
			Text(text = stringResource(R.string.onb_b3_handshake_meta, state.intervalMin), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
		}
	}
	WeekdayChipRow(selectedDays = state.repeatDays, onToggle = { day -> state.repeatDays = if (day in state.repeatDays) state.repeatDays - day else state.repeatDays + day })
}
