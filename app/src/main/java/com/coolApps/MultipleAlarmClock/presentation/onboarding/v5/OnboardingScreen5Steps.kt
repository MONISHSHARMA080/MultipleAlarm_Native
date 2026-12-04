package com.coolApps.MultipleAlarmClock.presentation.onboarding.v5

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
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.coolApps.MultipleAlarmClock.R
import com.coolApps.MultipleAlarmClock.presentation.onboarding.sharedb.DARE_CHIP_RES
import com.coolApps.MultipleAlarmClock.presentation.onboarding.sharedb.HorizonWakeArc
import com.coolApps.MultipleAlarmClock.presentation.onboarding.sharedb.IntervalSegmentedSelector
import com.coolApps.MultipleAlarmClock.presentation.onboarding.sharedb.SnoozeConfessionStep
import com.coolApps.MultipleAlarmClock.presentation.onboarding.sharedb.SoliDareChipStep
import com.coolApps.MultipleAlarmClock.presentation.onboarding.sharedb.SoundShifterPreviewCard
import com.coolApps.MultipleAlarmClock.presentation.onboarding.sharedb.TenAlarmCrushCard
import com.coolApps.MultipleAlarmClock.presentation.onboarding.sharedb.WakeWindowRangeSlider
import com.coolApps.MultipleAlarmClock.presentation.onboarding.sharedb.WeekdayChipRow
import com.coolApps.MultipleAlarmClock.presentation.onboarding.sharedb.archetypeResForTier
import com.coolApps.MultipleAlarmClock.presentation.onboarding.sharedb.formatMinutes
import com.coolApps.MultipleAlarmClock.presentation.onboarding.sharedb.lostMorningsForTier

@Composable
internal fun V5StepContent(
	step: Int,
	state: V5FlowState,
	previewUris: List<Uri>,
	modifier: Modifier = Modifier,
) {
	Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(14.dp)) {
		when (step) {
			V5_STEP_CRUSH -> {
				Text(text = stringResource(R.string.onb_b5_crush_title), style = MaterialTheme.typography.displaySmall, fontWeight = FontWeight.Bold)
				Text(text = stringResource(R.string.onb_b5_crush_sub), style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
				TenAlarmCrushCard(isCrushed = state.isCrushed, onCrush = { state.isCrushed = true })
			}
			V5_STEP_SNOOZE -> SnoozeConfessionStep(
				title = stringResource(R.string.onb_b5_snooze_title),
				selectedTier = state.snoozeTier,
				onSelectTier = { state.snoozeTier = it },
			)
			V5_STEP_WINDOW -> {
				Text(text = stringResource(R.string.onb_b3_sculpt_title), style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
				HorizonWakeArc(startMin = state.startMin, endMin = state.endMin, intervalMin = state.intervalMin)
				WakeWindowRangeSlider(startMin = state.startMin, endMin = state.endMin, intervalMin = state.intervalMin, onRangeChange = { s, e -> state.startMin = s; state.endMin = e })
				IntervalSegmentedSelector(intervalMin = state.intervalMin, onSelect = { state.intervalMin = it })
			}
			V5_STEP_MIRROR -> V5MirrorStep(state = state)
			V5_STEP_SOUND -> {
				Text(text = stringResource(R.string.onb_b5_sound_title), style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
				Text(text = stringResource(R.string.onb_b5_sound_sub), style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
				SoundShifterPreviewCard(previewUris = previewUris)
			}
			V5_STEP_DARE -> SoliDareChipStep(
				title = stringResource(R.string.onb_b5_dare_title, formatMinutes(state.startMin)),
				subtitle = stringResource(R.string.onb_b5_dare_sub),
				chips = DARE_CHIP_RES.map { resId -> stringResource(resId) },
				selectedMessage = state.dareMessage,
				isSoliAwake = state.isSoliAwake,
				onSelectMessage = { state.dareMessage = it },
			)
			else -> V5ArmStep(state = state)
		}
	}
}

@Composable
private fun ColumnScope.V5MirrorStep(state: V5FlowState) {
	val lost = lostMorningsForTier(state.snoozeTier)
	Text(text = stringResource(R.string.onb_b5_mirror_days, lost), style = MaterialTheme.typography.displayMedium, fontWeight = FontWeight.ExtraBold, color = MaterialTheme.colorScheme.primary)
	Text(text = stringResource(R.string.onb_b1_mirror_title, stringResource(archetypeResForTier(state.snoozeTier))), style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
	HorizonWakeArc(startMin = state.startMin, endMin = state.endMin, intervalMin = state.intervalMin)
}

@Composable
private fun ColumnScope.V5ArmStep(state: V5FlowState) {
	Text(text = stringResource(R.string.onb_b5_arm_title), style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
	Surface(shape = RoundedCornerShape(24.dp), color = MaterialTheme.colorScheme.surfaceContainerHigh, modifier = Modifier.fillMaxWidth()) {
		Column(modifier = Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
			Text(text = stringResource(R.string.onb_time_range_arrow, formatMinutes(state.startMin), formatMinutes(state.endMin)), style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
			Text(text = stringResource(R.string.onb_b3_handshake_meta, state.intervalMin), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
		}
	}
	WeekdayChipRow(selectedDays = state.repeatDays, onToggle = { day -> state.repeatDays = if (day in state.repeatDays) state.repeatDays - day else state.repeatDays + day })
}
