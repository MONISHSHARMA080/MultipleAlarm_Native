package com.coolApps.MultipleAlarmClock.presentation.onboarding.v1

import android.net.Uri
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.coolApps.MultipleAlarmClock.R
import com.coolApps.MultipleAlarmClock.presentation.onboarding.shared.DEFAULT_WEEKDAYS
import com.coolApps.MultipleAlarmClock.presentation.onboarding.sharedb.AlarmArmRequest
import com.coolApps.MultipleAlarmClock.presentation.onboarding.sharedb.ExpressiveOnboardingViewModel
import com.coolApps.MultipleAlarmClock.presentation.onboarding.sharedb.ExpressivePrimaryCta
import com.coolApps.MultipleAlarmClock.presentation.onboarding.sharedb.HoldToArmPill
import com.coolApps.MultipleAlarmClock.presentation.onboarding.sharedb.IntervalSegmentedSelector
import com.coolApps.MultipleAlarmClock.presentation.onboarding.sharedb.SetBOnboardingScaffold
import com.coolApps.MultipleAlarmClock.presentation.onboarding.sharedb.SetBScaffoldState
import com.coolApps.MultipleAlarmClock.presentation.onboarding.sharedb.SnoozeConfessionStep
import com.coolApps.MultipleAlarmClock.presentation.onboarding.sharedb.SoundShifterPreviewCard
import com.coolApps.MultipleAlarmClock.presentation.onboarding.sharedb.TransparentOnboardingPaywall
import com.coolApps.MultipleAlarmClock.presentation.onboarding.sharedb.WakeWindowRangeSlider
import com.coolApps.MultipleAlarmClock.presentation.onboarding.sharedb.WeekdayChipRow
import com.coolApps.MultipleAlarmClock.presentation.onboarding.sharedb.archetypeResForTier
import com.coolApps.MultipleAlarmClock.presentation.onboarding.sharedb.formatMinutes
import com.coolApps.MultipleAlarmClock.presentation.onboarding.sharedb.ringCount
import com.coolApps.MultipleAlarmClock.presentation.util.Permissions.PermissionStep
import dev.zacsweers.metrox.viewmodel.metroViewModel
import java.time.DayOfWeek

private const val VARIANT = "v1"
private const val STEP_SNOOZE = 0
private const val STEP_WINDOW = 1
private const val STEP_PERSISTENCE = 2
private const val STEP_MIRROR = 3
private const val STEP_SOUND = 4
private const val STEP_ARM = 5
private const val STEP_PAYWALL = 6
private const val DEFAULT_START_MIN = 6 * 60 + 30
private const val DEFAULT_END_MIN = 7 * 60
private const val DEFAULT_INTERVAL_MIN = 5
private const val OVERRIDE_VOLUME = 0.85f
private val STEP_NAMES = listOf("snooze_confession", "wake_window", "persistence", "mirror", "sound_taste", "arm_plan", "paywall")

private class V1FlowState {
	var currentStep by mutableIntStateOf(STEP_SNOOZE)
	var snoozeTier by mutableIntStateOf(1)
	var startMin by mutableIntStateOf(DEFAULT_START_MIN)
	var endMin by mutableIntStateOf(DEFAULT_END_MIN)
	var intervalMin by mutableIntStateOf(DEFAULT_INTERVAL_MIN)
	var isRandomSound by mutableStateOf(true)
	var isVolumeOverride by mutableStateOf(true)
	var repeatDays by mutableStateOf<Set<DayOfWeek>>(DEFAULT_WEEKDAYS)
	var isArmed by mutableStateOf(false)
	var isPermissionSheetOpen by mutableStateOf(false)
}

@Composable
fun OnboardingScreen(
	modifier: Modifier = Modifier,
	viewModel: ExpressiveOnboardingViewModel = metroViewModel(),
	onFinish: () -> Unit = {},
) {
	val state = remember { V1FlowState() }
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
		state = buildV1ScaffoldState(state, missingPermissions, viewModel),
		footer = { V1Footer(step = state.currentStep, isArmed = state.isArmed, onNext = advance, onArm = { armV1Alarm(state, viewModel) }) },
		modifier = modifier,
	) { step -> V1StepBody(step = step, state = state, previewUris = previewUris) }
}

private fun buildV1ScaffoldState(
	state: V1FlowState,
	missingPermissions: List<PermissionStep>,
	viewModel: ExpressiveOnboardingViewModel,
): SetBScaffoldState = SetBScaffoldState(
	step = state.currentStep,
	progress = (state.currentStep + 1).toFloat() / STEP_PAYWALL,
	isBackEnabled = state.currentStep in STEP_WINDOW..STEP_ARM,
	isProgressVisible = true,
	variant = VARIANT,
	armedLabel = formatMinutes(state.startMin),
	isPermissionSheetOpen = state.isPermissionSheetOpen,
	missingPermissions = missingPermissions,
	onStepEntered = { step -> viewModel.trackScreen(variant = VARIANT, step = STEP_NAMES[step]) },
	onBack = {
		viewModel.trackStepBack(variant = VARIANT, step = STEP_NAMES[state.currentStep])
		state.currentStep = (state.currentStep - 1).coerceAtLeast(minimumValue = STEP_SNOOZE)
	},
	onRefreshPermissions = viewModel::refreshPermissions,
	onPermissionResult = { id, granted -> viewModel.trackPermissionResult(variant = VARIANT, permissionId = id, isGranted = granted) },
	onDismissPermissions = { state.isPermissionSheetOpen = false; state.currentStep = STEP_PAYWALL },
)

private fun armV1Alarm(state: V1FlowState, viewModel: ExpressiveOnboardingViewModel) {
	viewModel.armIntervalAlarm(
		request = AlarmArmRequest(
			variant = VARIANT,
			startTotalMin = state.startMin,
			endTotalMin = state.endMin,
			intervalMin = state.intervalMin,
			repeatDays = state.repeatDays,
			message = "",
			isRandomSound = state.isRandomSound,
			volumeOverride = if (state.isVolumeOverride) OVERRIDE_VOLUME else null,
		),
	) { saved, hasMissing ->
		if (saved != null) state.isArmed = true
		if (hasMissing) state.isPermissionSheetOpen = true else state.currentStep = STEP_PAYWALL
	}
}

@Composable
private fun ColumnScope.V1StepBody(step: Int, state: V1FlowState, previewUris: List<Uri>) {
	when (step) {
		STEP_SNOOZE -> SnoozeConfessionStep(
			title = stringResource(R.string.onb_b1_snooze_title),
			subtitle = stringResource(R.string.onb_b1_snooze_sub),
			selectedTier = state.snoozeTier,
			onSelectTier = { state.snoozeTier = it },
		)
		STEP_WINDOW -> {
			Text(text = stringResource(R.string.onb_b1_window_title), style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
			Text(text = stringResource(R.string.onb_b1_window_sub), style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
			WakeWindowRangeSlider(startMin = state.startMin, endMin = state.endMin, intervalMin = state.intervalMin, onRangeChange = { s, e -> state.startMin = s; state.endMin = e })
		}
		STEP_PERSISTENCE -> V1PersistenceStep(state)
		STEP_MIRROR -> V1MirrorStep(state)
		STEP_SOUND -> {
			Text(text = stringResource(R.string.onb_b1_sound_title), style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
			Text(text = stringResource(R.string.onb_b1_sound_sub), style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
			SoundShifterPreviewCard(previewUris = previewUris)
		}
		else -> V1ArmSummaryStep(state)
	}
}

@Composable
private fun ColumnScope.V1Footer(step: Int, isArmed: Boolean, onNext: () -> Unit, onArm: () -> Unit) {
	when (step) {
		STEP_SOUND -> {
			ExpressivePrimaryCta(text = stringResource(R.string.onb_continue), onClick = onNext)
			TextButton(onClick = onNext) { Text(stringResource(R.string.onb_sb_skip_audio)) }
		}
		STEP_ARM -> HoldToArmPill(
			idleText = stringResource(R.string.onb_sb_hold_arm_idle),
			armedText = stringResource(R.string.onb_sb_hold_arm_done),
			isArmed = isArmed,
			onArm = onArm,
		)
		else -> ExpressivePrimaryCta(text = stringResource(R.string.onb_continue), onClick = onNext)
	}
}

@Composable
private fun ColumnScope.V1PersistenceStep(state: V1FlowState) {
	Text(text = stringResource(R.string.onb_b1_persist_title), style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
	IntervalSegmentedSelector(intervalMin = state.intervalMin, onSelect = { state.intervalMin = it })
	V1ToggleRow(title = stringResource(R.string.onb_b1_random_title), subtitle = stringResource(R.string.onb_b1_random_sub), isChecked = state.isRandomSound) { state.isRandomSound = it }
	V1ToggleRow(title = stringResource(R.string.onb_b1_vol_title), subtitle = stringResource(R.string.onb_b1_vol_sub), isChecked = state.isVolumeOverride) { state.isVolumeOverride = it }
}

@Composable
private fun V1ToggleRow(title: String, subtitle: String, isChecked: Boolean, onCheckedChange: (Boolean) -> Unit) {
	Surface(shape = RoundedCornerShape(20.dp), color = MaterialTheme.colorScheme.surfaceContainerLow, modifier = Modifier.fillMaxWidth()) {
		Row(modifier = Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
			Column(modifier = Modifier.weight(1f)) {
				Text(text = title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
				Text(text = subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
			}
			Switch(checked = isChecked, onCheckedChange = onCheckedChange)
		}
	}
}

@Composable
private fun ColumnScope.V1MirrorStep(state: V1FlowState) {
	val count = ringCount(startMin = state.startMin, endMin = state.endMin, intervalMin = state.intervalMin)
	Text(text = stringResource(R.string.onb_b1_mirror_badge, count), style = MaterialTheme.typography.displayMedium, fontWeight = FontWeight.ExtraBold, color = MaterialTheme.colorScheme.primary)
	Text(text = stringResource(R.string.onb_b1_mirror_title, stringResource(archetypeResForTier(state.snoozeTier))), style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
	Surface(shape = RoundedCornerShape(24.dp), color = MaterialTheme.colorScheme.secondaryContainer, modifier = Modifier.fillMaxWidth()) {
		Column(modifier = Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
			Text(text = stringResource(R.string.onb_b1_mirror_old), style = MaterialTheme.typography.bodyMedium)
			Text(text = stringResource(R.string.onb_b1_mirror_new), style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
			Text(text = stringResource(R.string.onb_time_range_arrow, formatMinutes(state.startMin), formatMinutes(state.endMin)), style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
		}
	}
}

@Composable
private fun ColumnScope.V1ArmSummaryStep(state: V1FlowState) {
	Text(text = stringResource(R.string.onb_b1_arm_title), style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
	Surface(shape = RoundedCornerShape(24.dp), color = MaterialTheme.colorScheme.surfaceContainerHigh, modifier = Modifier.fillMaxWidth()) {
		Column(modifier = Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
			Text(text = stringResource(R.string.onb_time_range_arrow, formatMinutes(state.startMin), formatMinutes(state.endMin)), style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
			Text(
				text = stringResource(R.string.onb_b1_arm_meta, state.intervalMin, stringResource(if (state.isRandomSound) R.string.onb_b1_random_on else R.string.onb_b1_single_tone)),
				style = MaterialTheme.typography.bodyMedium,
				color = MaterialTheme.colorScheme.onSurfaceVariant,
			)
		}
	}
	Text(text = stringResource(R.string.onb_sb_repeat_days), style = MaterialTheme.typography.labelLarge)
	WeekdayChipRow(selectedDays = state.repeatDays, onToggle = { day -> state.repeatDays = if (day in state.repeatDays) state.repeatDays - day else state.repeatDays + day })
}
