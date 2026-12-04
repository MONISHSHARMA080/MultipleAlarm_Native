package com.coolApps.MultipleAlarmClock.presentation.onboarding.v3

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.coolApps.MultipleAlarmClock.R
import com.coolApps.MultipleAlarmClock.presentation.onboarding.expressive.ExpressiveOnboardingState
import com.coolApps.MultipleAlarmClock.presentation.onboarding.expressive.ExpressiveWeekdayChips
import com.coolApps.MultipleAlarmClock.presentation.onboarding.expressive.HoldToArmPill
import com.coolApps.MultipleAlarmClock.presentation.onboarding.expressive.SoundShifterPreview
import com.coolApps.MultipleAlarmClock.presentation.onboarding.expressive.formatMinutesOfDay
import com.coolApps.MultipleAlarmClock.presentation.onboarding.expressive.nextRingCountdown
import java.time.DayOfWeek

@Composable
internal fun V3CascadeStep(
	isVolumeOverrideEnabled: Boolean,
	onToggleVolumeOverride: (Boolean) -> Unit,
	modifier: Modifier = Modifier,
) {
	Column(
		modifier = modifier
			.fillMaxSize()
			.verticalScroll(rememberScrollState())
			.padding(horizontal = 24.dp, vertical = 12.dp),
		verticalArrangement = Arrangement.spacedBy(16.dp),
	) {
		Text(
			text = stringResource(R.string.onb_b3_s5_title),
			style = MaterialTheme.typography.headlineMedium,
		)
		Text(
			text = stringResource(R.string.onb_b3_s5_subtitle),
			style = MaterialTheme.typography.bodyLarge,
			color = MaterialTheme.colorScheme.onSurfaceVariant,
		)
		SoundShifterPreview(
			isVolumeOverrideEnabled = isVolumeOverrideEnabled,
			onToggleVolumeOverride = onToggleVolumeOverride,
		)
	}
}

@Composable
internal fun V3SunriseHandshakeStep(
	state: ExpressiveOnboardingState,
	onToggleDay: (DayOfWeek) -> Unit,
	onArm: () -> Unit,
	modifier: Modifier = Modifier,
) {
	val isArmed = state.armedAlarm != null
	Column(
		modifier = modifier
			.fillMaxSize()
			.verticalScroll(rememberScrollState())
			.padding(horizontal = 24.dp, vertical = 12.dp),
		verticalArrangement = Arrangement.spacedBy(18.dp),
	) {
		Text(
			text = stringResource(R.string.onb_b3_s6_title),
			style = MaterialTheme.typography.headlineMedium,
		)
		Text(
			text = stringResource(R.string.onb_b3_s6_subtitle),
			style = MaterialTheme.typography.bodyLarge,
			color = MaterialTheme.colorScheme.onSurfaceVariant,
		)
		Text(
			text = stringResource(R.string.onb_b3_s6_days_label),
			style = MaterialTheme.typography.titleSmall,
		)
		ExpressiveWeekdayChips(
			selectedDays = state.selectedDays,
			onToggleDay = onToggleDay,
		)
		HoldToArmPill(
			isArming = state.isArming,
			isArmed = isArmed,
			onArm = onArm,
		)
		AnimatedVisibility(visible = isArmed) {
			V3PersonaToastCard(state = state)
		}
	}
}

@Composable
private fun V3PersonaToastCard(
	state: ExpressiveOnboardingState,
	modifier: Modifier = Modifier,
) {
	Surface(
		shape = RoundedCornerShape(24.dp),
		color = MaterialTheme.colorScheme.tertiaryContainer,
		modifier = modifier.fillMaxWidth(),
	) {
		Column(
			modifier = Modifier.padding(18.dp),
			verticalArrangement = Arrangement.spacedBy(6.dp),
		) {
			Text(
				text = stringResource(
					R.string.onb_b3_s6_wry_toast,
					formatMinutesOfDay(state.startMinutesOfDay),
					formatMinutesOfDay(state.endMinutesOfDay),
				),
				style = MaterialTheme.typography.titleSmall,
				color = MaterialTheme.colorScheme.onTertiaryContainer,
			)
			Text(
				text = stringResource(R.string.onb_b3_s6_countdown, state.nextRingCountdown()),
				style = MaterialTheme.typography.labelLarge,
				color = MaterialTheme.colorScheme.primary,
			)
		}
	}
}

@Composable
internal fun V3WakeShieldsStep(
	hasMissingPermissions: Boolean,
	onReviewShields: () -> Unit,
	modifier: Modifier = Modifier,
) {
	Column(
		modifier = modifier
			.fillMaxSize()
			.verticalScroll(rememberScrollState())
			.padding(horizontal = 24.dp, vertical = 20.dp),
		horizontalAlignment = Alignment.CenterHorizontally,
		verticalArrangement = Arrangement.spacedBy(18.dp, Alignment.CenterVertically),
	) {
		Icon(
			imageVector = if (hasMissingPermissions) Icons.Rounded.Shield else Icons.Rounded.VerifiedUser,
			contentDescription = null,
			tint = MaterialTheme.colorScheme.primary,
			modifier = Modifier.size(64.dp),
		)
		Text(
			text = stringResource(
				if (hasMissingPermissions) R.string.onb_b3_s7_missing_title else R.string.onb_b3_s7_all_ready_title,
			),
			style = MaterialTheme.typography.headlineSmall,
			textAlign = TextAlign.Center,
		)
		Text(
			text = stringResource(
				if (hasMissingPermissions) R.string.onb_b3_s7_missing_sub else R.string.onb_b3_s7_all_ready_sub,
			),
			style = MaterialTheme.typography.bodyLarge,
			color = MaterialTheme.colorScheme.onSurfaceVariant,
			textAlign = TextAlign.Center,
		)
		if (hasMissingPermissions) {
			FilledTonalButton(onClick = onReviewShields) {
				Text(text = stringResource(R.string.onb_b3_s7_open_shields))
			}
		}
	}
}
