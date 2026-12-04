package com.coolApps.MultipleAlarmClock.presentation.onboarding.shared

import android.media.AudioAttributes
import android.media.RingtoneManager
import android.view.HapticFeedbackConstants
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.coolApps.MultipleAlarmClock.R
import java.time.format.TextStyle
import java.util.Locale
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.time.DayOfWeek

private const val RING_PREVIEW_MS = 2_200L
private val START_PRESETS = listOf(6 to 0, 6 to 30, 7 to 0, 7 to 30, 8 to 0)
private val INTERVAL_PRESETS = listOf(2L, 3L, 5L, 10L)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ScheduleSetupCard(
	state: OnboardingSharedState,
	onAction: (OnboardingAction) -> Unit,
	modifier: Modifier = Modifier,
	showRepeatPicker: Boolean = true,
	showAudioPreview: Boolean = true,
) {
	val view = LocalView.current
	Card(
		modifier = modifier.fillMaxWidth(),
		shape = RoundedCornerShape(28.dp),
		colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh),
	) {
		Column(
			modifier = Modifier.padding(20.dp),
			verticalArrangement = Arrangement.spacedBy(16.dp),
		) {
			ScheduleHeroSummary(state = state)
			StartPresetRow(
				startHour = state.startHour,
				startMinute = state.startMinute,
				onSelect = { h, m ->
					view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
					onAction(OnboardingAction.SetStartTime(h, m))
				},
			)
			IntervalPresetRow(
				intervalMinutes = state.intervalMinutes,
				onSelect = { minutes ->
					view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
					onAction(OnboardingAction.SetIntervalMinutes(minutes))
				},
			)
			if (showRepeatPicker) {
				WeeklyRepeatSection(repeatDays = state.repeatDays, onAction = onAction)
			}
			if (showAudioPreview) {
				RingPreviewButton()
			}
		}
	}
}

@Composable
private fun ScheduleHeroSummary(state: OnboardingSharedState) {
	Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
		Text(
			text = stringResource(R.string.onb_time_range_arrow, state.formattedStartTime(), state.formattedEndTime()),
			style = MaterialTheme.typography.headlineMedium,
			color = MaterialTheme.colorScheme.onSurface,
		)
		Text(
			text = stringResource(R.string.onb_alarms_every_min, state.alarmCount(), state.intervalMinutes),
			style = MaterialTheme.typography.titleSmall,
			color = MaterialTheme.colorScheme.primary,
		)
	}
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun StartPresetRow(
	startHour: Int,
	startMinute: Int,
	onSelect: (Int, Int) -> Unit,
) {
	Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
		Text(text = stringResource(R.string.onb_start_time_label), style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
		FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
			START_PRESETS.forEach { (hour, minute) ->
				val label = if (minute == 0) "$hour:00" else "$hour:$minute"
				FilterChip(
					selected = startHour == hour && startMinute == minute,
					onClick = { onSelect(hour, minute) },
					label = { Text(text = label) },
				)
			}
		}
	}
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun IntervalPresetRow(
	intervalMinutes: Long,
	onSelect: (Long) -> Unit,
) {
	Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
		Text(text = stringResource(R.string.onb_repeat_every_label), style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
		FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
			INTERVAL_PRESETS.forEach { minutes ->
				FilterChip(
					selected = intervalMinutes == minutes,
					onClick = { onSelect(minutes) },
					label = { Text(text = stringResource(R.string.onb_minutes_short, minutes)) },
				)
			}
		}
	}
}

@Composable
fun WeeklyRepeatSection(
	repeatDays: Set<DayOfWeek>,
	onAction: (OnboardingAction) -> Unit,
	modifier: Modifier = Modifier,
) {
	val view = LocalView.current
	Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
		Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
			FilterChip(selected = repeatDays == DEFAULT_WEEKDAYS, onClick = { onAction(OnboardingAction.SelectWeekdays) }, label = { Text(stringResource(R.string.onb_weekdays)) })
			FilterChip(selected = repeatDays.size == DayOfWeek.entries.size, onClick = { onAction(OnboardingAction.SelectEveryDay) }, label = { Text(stringResource(R.string.onb_every_day)) })
			FilterChip(selected = repeatDays.isEmpty(), onClick = { onAction(OnboardingAction.SelectOnce) }, label = { Text(stringResource(R.string.onb_once)) })
		}
		Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
			DayOfWeek.entries.forEach { day ->
				RepeatDayPill(
					label = day.getDisplayName(TextStyle.NARROW, Locale.getDefault()),
					isSelected = day in repeatDays,
					onClick = {
						view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
						onAction(OnboardingAction.ToggleRepeatDay(day))
					},
				)
			}
		}
	}
}

@Composable
private fun RepeatDayPill(label: String, isSelected: Boolean, onClick: () -> Unit) {
	val shape = if (isSelected) RoundedCornerShape(12.dp) else CircleShape
	val bg = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceContainerLowest
	val fg = if (isSelected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant
	Surface(onClick = onClick, shape = shape, color = bg) {
		Text(text = label, style = MaterialTheme.typography.labelLarge, color = fg, modifier = Modifier.padding(horizontal = 13.dp, vertical = 10.dp))
	}
}

@Composable
fun RingPreviewButton(
	modifier: Modifier = Modifier,
	label: String = stringResource(R.string.onb_preview_ring_default),
) {
	val context = LocalContext.current
	val view = LocalView.current
	val scope = rememberCoroutineScope()
	var isPlaying by remember { mutableStateOf(false) }
	val ringtone = remember {
		val uri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM)
			?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
		RingtoneManager.getRingtone(context, uri)?.apply {
			audioAttributes = AudioAttributes.Builder()
				.setUsage(AudioAttributes.USAGE_ALARM)
				.setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
				.build()
		}
	}
	DisposableEffect(ringtone) {
		onDispose { ringtone?.stop() }
	}
	OutlinedButton(
		onClick = {
			view.performHapticFeedback(HapticFeedbackConstants.CONFIRM)
			if (isPlaying) {
				ringtone?.stop()
				isPlaying = false
			} else {
				isPlaying = true
				ringtone?.play()
				scope.launch {
					delay(RING_PREVIEW_MS)
					ringtone?.stop()
					isPlaying = false
				}
			}
		},
		modifier = modifier.fillMaxWidth(),
	) {
		Icon(
			imageVector = if (isPlaying) Icons.Rounded.Stop else Icons.Rounded.PlayArrow,
			contentDescription = null,
		)
		Text(
			text = if (isPlaying) stringResource(R.string.onb_preview_ring_playing) else label,
			modifier = Modifier.padding(start = 8.dp),
		)
	}
}
