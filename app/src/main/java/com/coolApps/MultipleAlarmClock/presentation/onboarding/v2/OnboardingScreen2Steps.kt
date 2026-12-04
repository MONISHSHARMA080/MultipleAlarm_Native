package com.coolApps.MultipleAlarmClock.presentation.onboarding.v2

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
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.coolApps.MultipleAlarmClock.R
import com.coolApps.MultipleAlarmClock.data.local.AlarmData
import com.coolApps.MultipleAlarmClock.presentation.onboarding.shared.OnboardingSlider
import com.coolApps.MultipleAlarmClock.presentation.onboarding.sharedb.ExpressiveChoiceCard
import com.coolApps.MultipleAlarmClock.presentation.onboarding.sharedb.IntervalSegmentedSelector
import com.coolApps.MultipleAlarmClock.presentation.onboarding.sharedb.SoundShifterPreviewCard
import com.coolApps.MultipleAlarmClock.presentation.onboarding.sharedb.WakeWindowRangeSlider
import com.coolApps.MultipleAlarmClock.presentation.onboarding.sharedb.WeekdayChipRow
import com.coolApps.MultipleAlarmClock.presentation.onboarding.sharedb.archetypeResForTier
import com.coolApps.MultipleAlarmClock.presentation.onboarding.sharedb.countdownLabel
import com.coolApps.MultipleAlarmClock.presentation.onboarding.sharedb.formatMinutes
import com.coolApps.MultipleAlarmClock.presentation.onboarding.sharedb.ringCount

private val SABOTEUR_RES = listOf(
	R.string.onb_b2_sab_1,
	R.string.onb_b2_sab_2,
	R.string.onb_b2_sab_3,
	R.string.onb_b2_sab_4,
)

@Composable
internal fun V2StepContent(
	step: Int,
	state: V2FlowState,
	previewUris: List<Uri>,
	armedAlarm: AlarmData?,
	modifier: Modifier = Modifier,
) {
	Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(14.dp)) {
		when (step) {
			V2_STEP_HOOK -> V2HookStep()
			V2_STEP_DEPTH -> V2SliderStep(
				title = stringResource(R.string.onb_b2_depth_title),
				leftLabel = stringResource(R.string.onb_b2_depth_left),
				rightLabel = stringResource(R.string.onb_b2_depth_right),
				value = state.depthScore,
				onChange = { state.depthScore = it },
			)
			V2_STEP_SABOTEUR -> V2SaboteurStep(state = state)
			V2_STEP_VOLUME -> V2SliderStep(
				title = stringResource(R.string.onb_b2_vol_title),
				leftLabel = stringResource(R.string.onb_b2_vol_left),
				rightLabel = stringResource(R.string.onb_b2_vol_right),
				value = state.volumeScore,
				onChange = { state.volumeScore = it },
			)
			V2_STEP_ARCHETYPE -> V2ArchetypeStep(state = state)
			V2_STEP_SOUND -> V2SoundStep(previewUris = previewUris)
			V2_STEP_TIME, V2_STEP_CHAIN -> V2WindowAndDaysStep(step = step, state = state)
			V2_STEP_BLUEPRINT -> V2BlueprintStep(state = state)
			V2_STEP_COMMIT -> V2CommitStep(state = state)
			else -> V2ReadyStep(state = state, armedAlarm = armedAlarm)
		}
	}
}

@Composable
private fun ColumnScope.V2HookStep() {
	Surface(shape = RoundedCornerShape(24.dp), color = MaterialTheme.colorScheme.secondaryContainer) {
		Text(
			text = stringResource(R.string.onb_b2_hook_stack),
			style = MaterialTheme.typography.titleLarge,
			fontWeight = FontWeight.Bold,
			modifier = Modifier.padding(20.dp),
		)
	}
	Text(text = stringResource(R.string.onb_b2_hook_title), style = MaterialTheme.typography.displaySmall, fontWeight = FontWeight.Bold)
	Text(text = stringResource(R.string.onb_b2_hook_sub), style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
}

@Composable
private fun ColumnScope.V2SliderStep(
	title: String,
	leftLabel: String,
	rightLabel: String,
	value: Float,
	onChange: (Float) -> Unit,
) {
	Text(text = title, style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
	OnboardingSlider(value = value, valueRange = 0f..1f, onValueChange = onChange)
	Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
		Text(text = leftLabel, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
		Text(text = rightLabel, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
	}
}

@Composable
private fun ColumnScope.V2SaboteurStep(state: V2FlowState) {
	Text(text = stringResource(R.string.onb_b2_sab_title), style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
	SABOTEUR_RES.forEachIndexed { idx, resId ->
		ExpressiveChoiceCard(title = stringResource(resId), isSelected = state.saboteurIndex == idx, onClick = { state.saboteurIndex = idx })
	}
}

@Composable
private fun ColumnScope.V2ArchetypeStep(state: V2FlowState) {
	Text(text = stringResource(R.string.onb_b2_arch_title), style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
	Text(text = stringResource(archetypeResForTier(state.saboteurIndex)), style = MaterialTheme.typography.displaySmall, fontWeight = FontWeight.Bold)
	Text(text = stringResource(SABOTEUR_RES[state.saboteurIndex.coerceIn(SABOTEUR_RES.indices)]), style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
}

@Composable
private fun ColumnScope.V2SoundStep(previewUris: List<Uri>) {
	Text(text = stringResource(R.string.onb_b2_sound_title), style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
	Text(text = stringResource(R.string.onb_b2_sound_sub), style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
	SoundShifterPreviewCard(previewUris = previewUris)
}

@Composable
private fun ColumnScope.V2WindowAndDaysStep(step: Int, state: V2FlowState) {
	val titleRes = if (step == V2_STEP_TIME) R.string.onb_b2_time_title else R.string.onb_b2_chain_title
	Text(text = stringResource(titleRes), style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
	WakeWindowRangeSlider(startMin = state.startMin, endMin = state.endMin, intervalMin = state.intervalMin, onRangeChange = { s, e -> state.startMin = s; state.endMin = e })
	if (step == V2_STEP_TIME) {
		Text(text = stringResource(R.string.onb_b2_time_days), style = MaterialTheme.typography.labelLarge)
		WeekdayChipRow(selectedDays = state.repeatDays, onToggle = { day -> state.repeatDays = if (day in state.repeatDays) state.repeatDays - day else state.repeatDays + day })
	} else {
		IntervalSegmentedSelector(intervalMin = state.intervalMin, onSelect = { state.intervalMin = it })
		Text(
			text = stringResource(R.string.onb_b2_chain_meta, ringCount(startMin = state.startMin, endMin = state.endMin, intervalMin = state.intervalMin), state.intervalMin),
			style = MaterialTheme.typography.titleMedium,
			color = MaterialTheme.colorScheme.primary,
		)
	}
}

@Composable
private fun ColumnScope.V2BlueprintStep(state: V2FlowState) {
	Text(text = stringResource(R.string.onb_b2_bp_title), style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
	Surface(shape = RoundedCornerShape(24.dp), color = MaterialTheme.colorScheme.surfaceContainerHigh, modifier = Modifier.fillMaxWidth()) {
		Column(modifier = Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
			Text(text = stringResource(R.string.onb_b2_bp_arch, stringResource(archetypeResForTier(state.saboteurIndex))), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
			Text(text = stringResource(R.string.onb_b2_bp_chain, formatMinutes(state.startMin), formatMinutes(state.endMin), state.intervalMin), style = MaterialTheme.typography.bodyLarge)
			Text(text = stringResource(R.string.onb_b2_bp_sound), style = MaterialTheme.typography.bodyMedium)
			Text(text = stringResource(R.string.onb_b2_bp_vol), style = MaterialTheme.typography.bodyMedium)
		}
	}
}

@Composable
private fun ColumnScope.V2CommitStep(state: V2FlowState) {
	Text(text = stringResource(R.string.onb_b2_commit_title), style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
	Text(text = stringResource(R.string.onb_b2_commit_sub), style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
	Surface(shape = RoundedCornerShape(24.dp), color = MaterialTheme.colorScheme.primaryContainer, modifier = Modifier.fillMaxWidth()) {
		Column(modifier = Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
			Text(text = stringResource(R.string.onb_time_range_arrow, formatMinutes(state.startMin), formatMinutes(state.endMin)), style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
			Text(text = stringResource(R.string.onb_b2_commit_meta, state.intervalMin), style = MaterialTheme.typography.bodyMedium)
		}
	}
}

@Composable
private fun ColumnScope.V2ReadyStep(state: V2FlowState, armedAlarm: AlarmData?) {
	Text(text = stringResource(R.string.onb_b2_ready_title), style = MaterialTheme.typography.displaySmall, fontWeight = FontWeight.Bold)
	Text(text = stringResource(R.string.onb_time_range_arrow, formatMinutes(state.startMin), formatMinutes(state.endMin)), style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.primary)
	Text(text = countdownLabel(armedAlarm), style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
}
