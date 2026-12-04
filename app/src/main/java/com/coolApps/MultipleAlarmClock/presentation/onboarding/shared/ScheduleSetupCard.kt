package com.coolApps.MultipleAlarmClock.presentation.onboarding.shared

import android.media.Ringtone
import android.media.RingtoneManager
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.coolApps.MultipleAlarmClock.R
import com.coolApps.MultipleAlarmClock.presentation.logD
import kotlinx.coroutines.delay
import java.time.DayOfWeek
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.util.Locale

private val START_TIME_PRESETS = listOf(
	LocalTime.of(5, 30),
	LocalTime.of(6, 0),
	LocalTime.of(6, 30),
	LocalTime.of(7, 0),
	LocalTime.of(7, 30),
	LocalTime.of(8, 0),
)
private val INTERVAL_CHIPS = listOf(1L, 2L, 3L, 5L, 10L)
private const val PRESET_TIME_PATTERN = "h:mm"
private const val RING_PREVIEW_DURATION_MS = 2_000L

@Composable
fun ScheduleSetupCard(
	state: OnboardingSharedState,
	onStartTimeChange: (Int, Int) -> Unit,
	onIntervalChange: (Long) -> Unit,
	onToggleRepeatDay: (DayOfWeek) -> Unit,
	onSelectRepeatPreset: (Set<DayOfWeek>) -> Unit,
	modifier: Modifier = Modifier,
) {
	Surface(
		shape = RoundedCornerShape(24.dp),
		color = MaterialTheme.colorScheme.surfaceContainer,
		modifier = modifier.fillMaxWidth(),
	) {
		Column(
			modifier = Modifier.padding(20.dp),
			verticalArrangement = Arrangement.spacedBy(16.dp),
		) {
			ScheduleHeroSummary(state = state)
			StartTimePresetSection(
				startHour = state.startHour,
				startMinute = state.startMinute,
				onStartTimeChange = onStartTimeChange,
			)
			IntervalChipSection(
				selectedInterval = state.intervalMinutes,
				onIntervalChange = onIntervalChange,
			)
			WeeklyRepeatSection(
				selectedDays = state.repeatDays,
				onToggleDay = onToggleRepeatDay,
				onSelectPreset = onSelectRepeatPreset,
			)
			RingPreviewButton()
		}
	}
}

@Composable
private fun ScheduleHeroSummary(state: OnboardingSharedState) {
	Surface(
		shape = RoundedCornerShape(18.dp),
		color = MaterialTheme.colorScheme.primaryContainer,
		modifier = Modifier.fillMaxWidth(),
	) {
		Column(
			modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
			verticalArrangement = Arrangement.spacedBy(4.dp),
		) {
			Text(
				text = state.formattedRange(),
				style = MaterialTheme.typography.headlineSmall,
				color = MaterialTheme.colorScheme.onPrimaryContainer,
			)
			Text(
				text = stringResource(
					R.string.onb_a_schedule_summary,
					state.alarmCount(),
					state.intervalMinutes,
				),
				style = MaterialTheme.typography.labelLarge,
				color = MaterialTheme.colorScheme.onPrimaryContainer,
			)
		}
	}
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun StartTimePresetSection(
	startHour: Int,
	startMinute: Int,
	onStartTimeChange: (Int, Int) -> Unit,
) {
	val formatter = remember { DateTimeFormatter.ofPattern(PRESET_TIME_PATTERN, Locale.getDefault()) }
	Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
		Text(
			text = stringResource(R.string.onb_a_schedule_start_label),
			style = MaterialTheme.typography.labelLarge,
			color = MaterialTheme.colorScheme.onSurfaceVariant,
		)
		FlowRow(
			horizontalArrangement = Arrangement.spacedBy(8.dp),
			verticalArrangement = Arrangement.spacedBy(6.dp),
		) {
			START_TIME_PRESETS.forEach { preset ->
				val isSelected = preset.hour == startHour && preset.minute == startMinute
				FilterChip(
					selected = isSelected,
					onClick = { onStartTimeChange(preset.hour, preset.minute) },
					label = { Text(text = preset.format(formatter)) },
				)
			}
		}
	}
}

@Composable
private fun IntervalChipSection(
	selectedInterval: Long,
	onIntervalChange: (Long) -> Unit,
) {
	Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
		Text(
			text = stringResource(R.string.onb_a_schedule_interval_label),
			style = MaterialTheme.typography.labelLarge,
			color = MaterialTheme.colorScheme.onSurfaceVariant,
		)
		Row(
			modifier = Modifier.fillMaxWidth(),
			horizontalArrangement = Arrangement.spacedBy(8.dp),
		) {
			INTERVAL_CHIPS.forEach { minutes ->
				FilterChip(
					selected = selectedInterval == minutes,
					onClick = { onIntervalChange(minutes) },
					label = { Text(text = stringResource(R.string.onb_a_schedule_interval_chip, minutes)) },
				)
			}
		}
	}
}

@Composable
fun RingPreviewButton(modifier: Modifier = Modifier) {
	val context = LocalContext.current
	var isPlaying by remember { mutableStateOf(false) }
	var activeRingtone by remember { mutableStateOf<Ringtone?>(null) }

	DisposableEffect(Unit) {
		onDispose {
			activeRingtone?.stopSafely()
			activeRingtone = null
		}
	}

	LaunchedEffect(isPlaying) {
		if (!isPlaying) return@LaunchedEffect
		val uri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM)
			?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
		val ringtone = uri?.let { RingtoneManager.getRingtone(context, it) }
		activeRingtone = ringtone
		ringtone?.playSafely()
		delay(RING_PREVIEW_DURATION_MS)
		ringtone?.stopSafely()
		activeRingtone = null
		isPlaying = false
	}

	FilledTonalButton(
		onClick = {
			if (isPlaying) {
				activeRingtone?.stopSafely()
				activeRingtone = null
				isPlaying = false
			} else {
				isPlaying = true
			}
		},
		shape = RoundedCornerShape(16.dp),
		modifier = modifier.fillMaxWidth(),
	) {
		Icon(
			imageVector = if (isPlaying) Icons.Rounded.Stop else Icons.AutoMirrored.Rounded.VolumeUp,
			contentDescription = null,
			modifier = Modifier.size(18.dp),
		)
		Spacer(modifier = Modifier.width(8.dp))
		Text(
			text = stringResource(
				if (isPlaying) R.string.onb_a_ring_preview_playing else R.string.onb_a_ring_preview_play,
			),
		)
	}
}

private fun Ringtone.playSafely() {
	try {
		play()
	} catch (e: SecurityException) {
		logD("Ring preview play blocked: ${e.message.orEmpty()}")
	} catch (e: IllegalStateException) {
		logD("Ring preview play failed: ${e.message.orEmpty()}")
	}
}

private fun Ringtone.stopSafely() {
	try {
		if (isPlaying) stop()
	} catch (e: IllegalStateException) {
		logD("Ring preview stop failed: ${e.message.orEmpty()}")
	}
}
