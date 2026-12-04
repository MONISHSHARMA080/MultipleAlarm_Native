package com.coolApps.MultipleAlarmClock.presentation.onboarding.v5

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.coolApps.MultipleAlarmClock.R
import com.coolApps.MultipleAlarmClock.presentation.onboarding.expressive.ExpressiveOnboardingState
import com.coolApps.MultipleAlarmClock.presentation.onboarding.expressive.ExpressiveWeekdayChips
import com.coolApps.MultipleAlarmClock.presentation.onboarding.expressive.HoldToArmPill
import com.coolApps.MultipleAlarmClock.presentation.onboarding.expressive.SoliMascot
import com.coolApps.MultipleAlarmClock.presentation.onboarding.expressive.SoundShifterPreview
import com.coolApps.MultipleAlarmClock.presentation.onboarding.expressive.formattedWindow
import com.coolApps.MultipleAlarmClock.presentation.onboarding.expressive.nextRingCountdown
import com.coolApps.MultipleAlarmClock.presentation.onboarding.expressive.ringCount
import java.time.DayOfWeek

private const val SOLI_WAKE_IDLE = 0.48f
private const val SOLI_WAKE_PICKED = 0.94f

@Composable
internal fun V5SoundDemoStep(
	isVolumeOverrideEnabled: Boolean,
	onToggleVolumeOverride: (Boolean) -> Unit,
	onSkipAudio: () -> Unit,
	modifier: Modifier = Modifier,
) {
	Column(
		modifier = modifier
			.fillMaxSize()
			.verticalScroll(rememberScrollState())
			.padding(horizontal = 20.dp, vertical = 12.dp),
		verticalArrangement = Arrangement.spacedBy(16.dp),
	) {
		V5StepHeader(
			title = stringResource(R.string.onb_b5_s5_title),
			subtitle = stringResource(R.string.onb_b5_s5_subtitle),
		)
		SoundShifterPreview(
			isVolumeOverrideEnabled = isVolumeOverrideEnabled,
			onToggleVolumeOverride = onToggleVolumeOverride,
			onSkipAudio = onSkipAudio,
		)
	}
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun V5SoliNoteStep(
	wakeMessage: String,
	onSelectMessage: (String) -> Unit,
	modifier: Modifier = Modifier,
) {
	val dares = listOf(
		stringResource(R.string.onb_b5_s6_dare_1),
		stringResource(R.string.onb_b5_s6_dare_2),
		stringResource(R.string.onb_b5_s6_dare_3),
		stringResource(R.string.onb_b5_s6_dare_4),
	)
	val wakefulness = if (wakeMessage.isBlank()) SOLI_WAKE_IDLE else SOLI_WAKE_PICKED

	Column(
		modifier = modifier
			.fillMaxSize()
			.verticalScroll(rememberScrollState())
			.padding(horizontal = 20.dp, vertical = 12.dp),
		horizontalAlignment = Alignment.CenterHorizontally,
		verticalArrangement = Arrangement.spacedBy(16.dp),
	) {
		SoliMascot(wakefulness = wakefulness, size = 112.dp)
		V5StepHeader(
			title = stringResource(R.string.onb_b5_s6_title),
			subtitle = stringResource(R.string.onb_b5_s6_subtitle),
		)
		FlowRow(
			modifier = Modifier.fillMaxWidth(),
			horizontalArrangement = Arrangement.spacedBy(10.dp),
			verticalArrangement = Arrangement.spacedBy(10.dp),
		) {
			dares.forEach { dare ->
				V5DareChip(
					text = dare,
					isSelected = wakeMessage == dare,
					onClick = { onSelectMessage(dare) },
				)
			}
		}
	}
}

@Composable
private fun V5DareChip(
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

@Composable
internal fun V5ArmDawnStep(
	state: ExpressiveOnboardingState,
	onToggleDay: (DayOfWeek) -> Unit,
	onArmAlarm: () -> Unit,
	modifier: Modifier = Modifier,
) {
	Column(
		modifier = modifier
			.fillMaxSize()
			.verticalScroll(rememberScrollState())
			.padding(horizontal = 20.dp, vertical = 12.dp),
		verticalArrangement = Arrangement.spacedBy(18.dp),
	) {
		V5StepHeader(
			title = stringResource(R.string.onb_b5_s7_title),
			subtitle = stringResource(R.string.onb_b5_s7_subtitle),
		)
		V5ArmSummaryCard(state = state)
		Text(
			text = stringResource(R.string.onb_b5_s7_days_label),
			style = MaterialTheme.typography.titleSmall,
		)
		ExpressiveWeekdayChips(
			selectedDays = state.selectedDays,
			onToggleDay = onToggleDay,
		)
		HoldToArmPill(
			isArming = state.isArming,
			isArmed = state.armedAlarm != null,
			onArm = onArmAlarm,
			label = stringResource(R.string.onb_b5_s7_hold_label),
		)
	}
}

@Composable
private fun V5ArmSummaryCard(
	state: ExpressiveOnboardingState,
	modifier: Modifier = Modifier,
) {
	Surface(
		modifier = modifier.fillMaxWidth(),
		shape = RoundedCornerShape(28.dp),
		color = MaterialTheme.colorScheme.surfaceContainerLow,
	) {
		Column(
			modifier = Modifier
				.fillMaxWidth()
				.padding(20.dp),
			verticalArrangement = Arrangement.spacedBy(8.dp),
		) {
			Text(
				text = stringResource(
					R.string.onb_b5_s7_summary_window,
					state.formattedWindow(),
					state.intervalMinutes,
					state.ringCount(),
				),
				style = MaterialTheme.typography.titleMedium,
			)
			Text(
				text = stringResource(R.string.onb_b5_s7_next_ring, state.nextRingCountdown()),
				style = MaterialTheme.typography.bodyMedium,
				color = MaterialTheme.colorScheme.primary,
			)
			if (state.wakeMessage.isNotBlank()) {
				Text(
					text = state.wakeMessage,
					style = MaterialTheme.typography.bodyMedium,
					color = MaterialTheme.colorScheme.onSurfaceVariant,
				)
			}
		}
	}
}
