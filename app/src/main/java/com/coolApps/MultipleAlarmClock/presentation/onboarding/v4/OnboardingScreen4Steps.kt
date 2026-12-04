package com.coolApps.MultipleAlarmClock.presentation.onboarding.v4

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
import com.coolApps.MultipleAlarmClock.presentation.onboarding.shared.OnboardingSlider
import com.coolApps.MultipleAlarmClock.presentation.onboarding.sharedb.DARE_CHIP_RES
import com.coolApps.MultipleAlarmClock.presentation.onboarding.sharedb.ExpressiveChoiceCard
import com.coolApps.MultipleAlarmClock.presentation.onboarding.sharedb.IntervalSegmentedSelector
import com.coolApps.MultipleAlarmClock.presentation.onboarding.sharedb.SnoozeConfessionStep
import com.coolApps.MultipleAlarmClock.presentation.onboarding.sharedb.SoliDareChipStep
import com.coolApps.MultipleAlarmClock.presentation.onboarding.sharedb.SoundShifterPreviewCard
import com.coolApps.MultipleAlarmClock.presentation.onboarding.sharedb.WakeWindowRangeSlider
import com.coolApps.MultipleAlarmClock.presentation.onboarding.sharedb.WeekdayChipRow
import com.coolApps.MultipleAlarmClock.presentation.onboarding.sharedb.archetypeResForTier
import com.coolApps.MultipleAlarmClock.presentation.onboarding.sharedb.formatMinutes
import com.coolApps.MultipleAlarmClock.presentation.onboarding.sharedb.lostMorningsForTier
import com.coolApps.MultipleAlarmClock.presentation.onboarding.sharedb.ringCount

private const val PERCENT_SCALE = 100
private const val MIN_OVERRIDE_VOL = 0.5f
private val GOAL_RES = listOf(
	R.string.onb_b4_goal_1,
	R.string.onb_b4_goal_2,
	R.string.onb_b4_goal_3,
	R.string.onb_b4_goal_4,
)

@Composable
internal fun V4StepContent(
	step: Int,
	state: V4FlowState,
	previewUris: List<Uri>,
	modifier: Modifier = Modifier,
) {
	Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(14.dp)) {
		when (step) {
			V4_STEP_CONFESS -> SnoozeConfessionStep(
				title = stringResource(R.string.onb_b4_confess_title),
				selectedTier = state.snoozeTier,
				onSelectTier = { state.snoozeTier = it },
			)
			V4_STEP_GOAL -> V4GoalStep(state = state)
			V4_STEP_INERTIA -> V4InertiaStep(state = state)
			V4_STEP_FOG -> V4FogStep(state = state)
			V4_STEP_ARCHETYPE -> V4ArchetypeStep(state = state)
			V4_STEP_SCIENCE -> V4ScienceStep()
			V4_STEP_SOUND -> V4SoundStep(state = state, previewUris = previewUris)
			V4_STEP_WINDOW -> V4WindowStep(state = state)
			V4_STEP_DARE -> SoliDareChipStep(
				title = stringResource(R.string.onb_b4_dare_title),
				subtitle = stringResource(R.string.onb_b4_dare_sub),
				chips = DARE_CHIP_RES.map { resId -> stringResource(resId) },
				selectedMessage = state.dareMessage,
				isSoliAwake = state.isSoliAwake,
				onSelectMessage = { state.dareMessage = it },
			)
			else -> V4ProtocolStep(state = state)
		}
	}
}

@Composable
private fun ColumnScope.V4GoalStep(state: V4FlowState) {
	Text(text = stringResource(R.string.onb_b4_goal_title), style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
	Text(text = stringResource(R.string.onb_b4_goal_sub), style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
	GOAL_RES.forEachIndexed { idx, resId ->
		ExpressiveChoiceCard(title = stringResource(resId), isSelected = state.goalIndex == idx, onClick = { state.goalIndex = idx })
	}
}

@Composable
private fun ColumnScope.V4InertiaStep(state: V4FlowState) {
	Text(text = stringResource(R.string.onb_b4_inertia_title), style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
	V4AnchorSlider(titleRes = R.string.onb_b4_inertia_1, leftRes = R.string.onb_b4_inertia_1_l, rightRes = R.string.onb_b4_inertia_1_r, value = state.dismissScore) { state.dismissScore = it }
	V4AnchorSlider(titleRes = R.string.onb_b4_inertia_2, leftRes = R.string.onb_b4_inertia_2_l, rightRes = R.string.onb_b4_inertia_2_r, value = state.soundScore) { state.soundScore = it }
	V4AnchorSlider(titleRes = R.string.onb_b4_inertia_3, leftRes = R.string.onb_b4_inertia_3_l, rightRes = R.string.onb_b4_inertia_3_r, value = state.styleScore) { state.styleScore = it }
}

@Composable
private fun ColumnScope.V4AnchorSlider(titleRes: Int, leftRes: Int, rightRes: Int, value: Float, onChange: (Float) -> Unit) {
	Text(text = stringResource(titleRes), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
	OnboardingSlider(value = value, valueRange = 0f..1f, onValueChange = onChange)
	Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
		Text(text = stringResource(leftRes), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
		Text(text = stringResource(rightRes), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
	}
}

@Composable
private fun ColumnScope.V4FogStep(state: V4FlowState) {
	val lost = lostMorningsForTier(state.snoozeTier)
	Text(text = lost.toString(), style = MaterialTheme.typography.displayLarge, fontWeight = FontWeight.ExtraBold, color = MaterialTheme.colorScheme.primary)
	Text(text = stringResource(R.string.onb_b4_fog_text, lost), style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
}

@Composable
private fun ColumnScope.V4ArchetypeStep(state: V4FlowState) {
	Text(text = stringResource(R.string.onb_b4_arch_title), style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
	Text(text = stringResource(archetypeResForTier(state.snoozeTier)), style = MaterialTheme.typography.displaySmall, fontWeight = FontWeight.Bold)
}

@Composable
private fun ColumnScope.V4ScienceStep() {
	Text(text = stringResource(R.string.onb_b4_sci_title), style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
	Surface(shape = RoundedCornerShape(20.dp), color = MaterialTheme.colorScheme.surfaceContainerLow, modifier = Modifier.fillMaxWidth()) {
		Text(text = stringResource(R.string.onb_b4_sci_old), style = MaterialTheme.typography.bodyLarge, modifier = Modifier.padding(16.dp))
	}
	Surface(shape = RoundedCornerShape(20.dp), color = MaterialTheme.colorScheme.primaryContainer, modifier = Modifier.fillMaxWidth()) {
		Text(text = stringResource(R.string.onb_b4_sci_new), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, modifier = Modifier.padding(16.dp))
	}
}

@Composable
private fun ColumnScope.V4SoundStep(state: V4FlowState, previewUris: List<Uri>) {
	Text(text = stringResource(R.string.onb_b4_sound_title), style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
	SoundShifterPreviewCard(previewUris = previewUris)
	Text(text = stringResource(R.string.onb_b4_override_vol, (state.overrideVolume * PERCENT_SCALE).toInt()), style = MaterialTheme.typography.titleSmall)
	OnboardingSlider(value = state.overrideVolume, valueRange = MIN_OVERRIDE_VOL..1f, onValueChange = { state.overrideVolume = it })
}

@Composable
private fun ColumnScope.V4WindowStep(state: V4FlowState) {
	Text(text = stringResource(R.string.onb_b4_runway_title), style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
	Text(text = stringResource(R.string.onb_b4_runway_meta, ringCount(startMin = state.startMin, endMin = state.endMin, intervalMin = state.intervalMin)), style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
	WakeWindowRangeSlider(startMin = state.startMin, endMin = state.endMin, intervalMin = state.intervalMin, onRangeChange = { s, e -> state.startMin = s; state.endMin = e })
	IntervalSegmentedSelector(intervalMin = state.intervalMin, onSelect = { state.intervalMin = it })
	WeekdayChipRow(selectedDays = state.repeatDays, onToggle = { day -> state.repeatDays = if (day in state.repeatDays) state.repeatDays - day else state.repeatDays + day })
}

@Composable
private fun ColumnScope.V4ProtocolStep(state: V4FlowState) {
	val note = state.dareMessage.ifBlank { stringResource(R.string.onb_default_wake_message) }
	Text(text = stringResource(R.string.onb_b4_protocol_title), style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
	Surface(shape = RoundedCornerShape(24.dp), color = MaterialTheme.colorScheme.surfaceContainerHigh, modifier = Modifier.fillMaxWidth()) {
		Column(modifier = Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
			Text(text = stringResource(R.string.onb_b2_bp_arch, stringResource(archetypeResForTier(state.snoozeTier))), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
			Text(text = stringResource(R.string.onb_b4_protocol_window, formatMinutes(state.startMin), formatMinutes(state.endMin), state.intervalMin), style = MaterialTheme.typography.bodyLarge)
			Text(text = stringResource(R.string.onb_b4_protocol_sound, (state.overrideVolume * PERCENT_SCALE).toInt()), style = MaterialTheme.typography.bodyMedium)
			Text(text = stringResource(R.string.onb_b4_protocol_note, note), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.primary)
		}
	}
}
