package com.coolApps.MultipleAlarmClock.presentation.onboarding.v4

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularWavyProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RangeSlider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberRangeSliderState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.coolApps.MultipleAlarmClock.R
import com.coolApps.MultipleAlarmClock.presentation.onboarding.expressive.ExpressiveOnboardingState
import com.coolApps.MultipleAlarmClock.presentation.onboarding.expressive.ExpressiveWeekdayChips
import com.coolApps.MultipleAlarmClock.presentation.onboarding.expressive.HoldToArmPill
import com.coolApps.MultipleAlarmClock.presentation.onboarding.expressive.SoliMascot
import com.coolApps.MultipleAlarmClock.presentation.onboarding.expressive.formatMinutesOfDay
import com.coolApps.MultipleAlarmClock.presentation.onboarding.expressive.MAX_WAKE_MINUTES
import com.coolApps.MultipleAlarmClock.presentation.onboarding.expressive.MIN_WAKE_MINUTES
import com.coolApps.MultipleAlarmClock.presentation.onboarding.expressive.MIN_WAKE_WINDOW_MINUTES
import com.coolApps.MultipleAlarmClock.presentation.onboarding.expressive.formattedWindow
import com.coolApps.MultipleAlarmClock.presentation.onboarding.expressive.snapWakeFractionToMinutes
import com.coolApps.MultipleAlarmClock.presentation.onboarding.expressive.ringCount
import kotlinx.coroutines.delay
import java.time.DayOfWeek
import kotlin.math.roundToInt

private const val WAKE_SPAN_MINUTES = (MAX_WAKE_MINUTES - MIN_WAKE_MINUTES).toFloat()
private const val CALIBRATION_DELAY_MS = 1_200L
private const val PERCENT_SCALE = 100
private const val SOLI_WAKE_DEFAULT = 0.45f
private const val SOLI_WAKE_SELECTED = 0.92f
private val INTERVAL_OPTIONS = listOf(3L, 5L, 10L)

@Composable
internal fun V4RunwayStep(
	state: ExpressiveOnboardingState,
	onUpdateState: ((ExpressiveOnboardingState) -> ExpressiveOnboardingState) -> Unit,
	onToggleDay: (DayOfWeek) -> Unit,
	modifier: Modifier = Modifier,
) {
	Column(
		modifier = modifier
			.fillMaxSize()
			.verticalScroll(rememberScrollState())
			.padding(horizontal = 20.dp, vertical = 12.dp),
		verticalArrangement = Arrangement.spacedBy(16.dp),
	) {
		V4StepHeader(
			title = stringResource(R.string.onb_b4_s8_title),
			subtitle = stringResource(R.string.onb_b4_s8_subtitle),
		)
		RunwayRangeCard(
			state = state,
			onWindowChange = { startMin, endMin ->
				onUpdateState { current ->
					current.copy(startMinutesOfDay = startMin, endMinutesOfDay = endMin)
				}
			},
		)
		V4IntervalSelectorRow(
			selectedInterval = state.intervalMinutes,
			onSelectInterval = { minutes ->
				onUpdateState { current -> current.copy(intervalMinutes = minutes) }
			},
		)
		Text(
			text = stringResource(R.string.onb_b4_s8_days_label),
			style = MaterialTheme.typography.titleSmall,
		)
		ExpressiveWeekdayChips(
			selectedDays = state.selectedDays,
			onToggleDay = onToggleDay,
		)
	}
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun RunwayRangeCard(
	state: ExpressiveOnboardingState,
	onWindowChange: (Int, Int) -> Unit,
	modifier: Modifier = Modifier,
) {
	val startNorm = ((state.startMinutesOfDay - MIN_WAKE_MINUTES) / WAKE_SPAN_MINUTES)
		.coerceIn(minimumValue = 0f, maximumValue = 1f)
	val endNorm = ((state.endMinutesOfDay - MIN_WAKE_MINUTES) / WAKE_SPAN_MINUTES)
		.coerceIn(minimumValue = startNorm, maximumValue = 1f)
	val rangeState = rememberRangeSliderState(
		startValue = startNorm,
		endValue = endNorm,
		trackRange = 0f..1f,
	)
	rangeState.startValue = startNorm
	rangeState.endValue = endNorm

	Surface(
		modifier = modifier.fillMaxWidth(),
		shape = RoundedCornerShape(24.dp),
		color = MaterialTheme.colorScheme.surfaceContainerLow,
	) {
		Column(
			modifier = Modifier
				.fillMaxWidth()
				.padding(18.dp),
			verticalArrangement = Arrangement.spacedBy(10.dp),
		) {
			Text(
				text = stringResource(R.string.onb_b4_s8_rings_summary, state.ringCount(), state.formattedWindow()),
				style = MaterialTheme.typography.titleMedium,
				color = MaterialTheme.colorScheme.primary,
			)
			RangeSlider(
				state = rangeState,
				onValueChange = { fractionRange ->
					val snappedStart = snapWakeFractionToMinutes(fractionRange.start)
						.coerceIn(minimumValue = MIN_WAKE_MINUTES, maximumValue = MAX_WAKE_MINUTES - MIN_WAKE_WINDOW_MINUTES)
					val snappedEnd = snapWakeFractionToMinutes(fractionRange.endInclusive)
						.coerceIn(minimumValue = snappedStart + MIN_WAKE_WINDOW_MINUTES, maximumValue = MAX_WAKE_MINUTES)
					if (snappedStart != state.startMinutesOfDay || snappedEnd != state.endMinutesOfDay) {
						onWindowChange(snappedStart, snappedEnd)
					}
				},
				modifier = Modifier.fillMaxWidth(),
			)
			Row(
				modifier = Modifier.fillMaxWidth(),
				horizontalArrangement = Arrangement.SpaceBetween,
			) {
				Text(
					text = formatMinutesOfDay(state.startMinutesOfDay),
					style = MaterialTheme.typography.labelMedium,
					color = MaterialTheme.colorScheme.onSurfaceVariant,
				)
				Text(
					text = formatMinutesOfDay(state.endMinutesOfDay),
					style = MaterialTheme.typography.labelMedium,
					color = MaterialTheme.colorScheme.onSurfaceVariant,
				)
			}
		}
	}
}

@Composable
private fun V4IntervalSelectorRow(
	selectedInterval: Long,
	onSelectInterval: (Long) -> Unit,
	modifier: Modifier = Modifier,
) {
	Column(
		modifier = modifier.fillMaxWidth(),
		verticalArrangement = Arrangement.spacedBy(8.dp),
	) {
		Text(
			text = stringResource(R.string.onb_b4_s8_interval_label),
			style = MaterialTheme.typography.titleSmall,
		)
		Row(
			modifier = Modifier.fillMaxWidth(),
			horizontalArrangement = Arrangement.spacedBy(10.dp),
		) {
			INTERVAL_OPTIONS.forEach { minutes ->
				FilterChip(
					selected = selectedInterval == minutes,
					onClick = { onSelectInterval(minutes) },
					label = { Text(text = stringResource(R.string.onb_b4_s8_interval_chip, minutes)) },
					modifier = Modifier.weight(1f),
				)
			}
		}
	}
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun V4SoliNoteStep(
	wakeMessage: String,
	onSelectMessage: (String) -> Unit,
	modifier: Modifier = Modifier,
) {
	val dares = listOf(
		stringResource(R.string.onb_b4_s9_dare_1),
		stringResource(R.string.onb_b4_s9_dare_2),
		stringResource(R.string.onb_b4_s9_dare_3),
		stringResource(R.string.onb_b4_s9_dare_4),
	)
	val wakefulness = if (wakeMessage.isBlank()) SOLI_WAKE_DEFAULT else SOLI_WAKE_SELECTED

	Column(
		modifier = modifier
			.fillMaxSize()
			.verticalScroll(rememberScrollState())
			.padding(horizontal = 20.dp, vertical = 12.dp),
		horizontalAlignment = Alignment.CenterHorizontally,
		verticalArrangement = Arrangement.spacedBy(16.dp),
	) {
		SoliMascot(wakefulness = wakefulness, size = 112.dp)
		V4StepHeader(
			title = stringResource(R.string.onb_b4_s9_title),
			subtitle = stringResource(R.string.onb_b4_s9_subtitle),
		)
		FlowRow(
			modifier = Modifier.fillMaxWidth(),
			horizontalArrangement = Arrangement.spacedBy(10.dp),
			verticalArrangement = Arrangement.spacedBy(10.dp),
		) {
			dares.forEach { dare ->
				DareChip(
					text = dare,
					isSelected = wakeMessage == dare,
					onClick = { onSelectMessage(dare) },
				)
			}
		}
	}
}

@Composable
private fun DareChip(
	text: String,
	isSelected: Boolean,
	onClick: () -> Unit,
	modifier: Modifier = Modifier,
) {
	Surface(
		onClick = onClick,
		modifier = modifier,
		shape = CircleShape,
		color = if (isSelected) {
			MaterialTheme.colorScheme.primaryContainer
		} else {
			MaterialTheme.colorScheme.surfaceContainerLow
		},
		contentColor = if (isSelected) {
			MaterialTheme.colorScheme.onPrimaryContainer
		} else {
			MaterialTheme.colorScheme.onSurface
		},
		border = BorderStroke(
			width = if (isSelected) 2.dp else 1.dp,
			color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
		),
	) {
		Text(
			text = text,
			style = MaterialTheme.typography.titleSmall,
			modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
		)
	}
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
internal fun V4CommitmentStep(
	state: ExpressiveOnboardingState,
	onArmAlarm: () -> Unit,
	modifier: Modifier = Modifier,
) {
	var isCalibrated by rememberSaveable { mutableStateOf(false) }

	LaunchedEffect(Unit) {
		if (!isCalibrated) {
			delay(CALIBRATION_DELAY_MS)
			isCalibrated = true
		}
	}

	if (!isCalibrated) {
		Column(
			modifier = modifier
				.fillMaxSize()
				.padding(24.dp),
			horizontalAlignment = Alignment.CenterHorizontally,
			verticalArrangement = Arrangement.spacedBy(18.dp, Alignment.CenterVertically),
		) {
			CircularWavyProgressIndicator()
			Text(
				text = stringResource(R.string.onb_b4_s10_calibrating),
				style = MaterialTheme.typography.titleMedium,
			)
		}
		return
	}

	Column(
		modifier = modifier
			.fillMaxSize()
			.verticalScroll(rememberScrollState())
			.padding(horizontal = 20.dp, vertical = 12.dp),
		verticalArrangement = Arrangement.spacedBy(18.dp),
	) {
		V4StepHeader(
			title = stringResource(R.string.onb_b4_s10_title),
			subtitle = stringResource(R.string.onb_b4_s10_subtitle),
		)
		ProtocolBlueprintCard(state = state)
		HoldToArmPill(
			isArming = state.isArming,
			isArmed = state.armedAlarm != null,
			onArm = onArmAlarm,
			label = stringResource(R.string.onb_b4_s10_hold_label),
		)
	}
}

@Composable
private fun ProtocolBlueprintCard(
	state: ExpressiveOnboardingState,
	modifier: Modifier = Modifier,
) {
	val volumePct = (state.overrideVolume * PERCENT_SCALE).roundToInt()
	Surface(
		modifier = modifier.fillMaxWidth(),
		shape = RoundedCornerShape(28.dp),
		color = MaterialTheme.colorScheme.surfaceContainerLow,
	) {
		Column(
			modifier = Modifier
				.fillMaxWidth()
				.padding(20.dp),
			verticalArrangement = Arrangement.spacedBy(12.dp),
		) {
			BlueprintRow(
				label = stringResource(R.string.onb_b4_s10_window_row),
				value = state.formattedWindow(),
			)
			BlueprintRow(
				label = stringResource(R.string.onb_b4_s10_cadence_row),
				value = stringResource(R.string.onb_b4_s10_cadence_val, state.intervalMinutes, state.ringCount()),
			)
			BlueprintRow(
				label = stringResource(R.string.onb_b4_s10_sound_row),
				value = stringResource(R.string.onb_b4_s10_sound_val, volumePct),
			)
			if (state.wakeMessage.isNotBlank()) {
				BlueprintRow(
					label = stringResource(R.string.onb_b4_s10_note_row),
					value = state.wakeMessage,
				)
			}
		}
	}
}

@Composable
private fun BlueprintRow(
	label: String,
	value: String,
	modifier: Modifier = Modifier,
) {
	Row(
		modifier = modifier.fillMaxWidth(),
		horizontalArrangement = Arrangement.SpaceBetween,
		verticalAlignment = Alignment.CenterVertically,
	) {
		Text(
			text = label,
			style = MaterialTheme.typography.bodyMedium,
			color = MaterialTheme.colorScheme.onSurfaceVariant,
		)
		Text(
			text = value,
			style = MaterialTheme.typography.titleSmall,
		)
	}
}
