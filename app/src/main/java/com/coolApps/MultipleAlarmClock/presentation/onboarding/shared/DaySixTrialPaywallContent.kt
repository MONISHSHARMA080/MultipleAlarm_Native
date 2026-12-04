package com.coolApps.MultipleAlarmClock.presentation.onboarding.shared

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.coolApps.MultipleAlarmClock.R

private val ARMED_BADGE_CONTAINER = Color(0xFF1B5E20)
private val ARMED_BADGE_CONTENT = Color(0xFFE8F5E9)

@Composable
fun DaySixTrialPaywallContent(
	scheduleSummary: String,
	modifier: Modifier = Modifier,
	isAlarmArmed: Boolean = true,
	headline: String = stringResource(R.string.onb_a_paywall_headline),
	subcopy: String = stringResource(R.string.onb_a_paywall_subcopy),
) {
	Column(
		modifier = modifier.fillMaxWidth(),
		verticalArrangement = Arrangement.spacedBy(16.dp),
	) {
		if (isAlarmArmed) {
			ArmedStatusBadge(scheduleSummary = scheduleSummary)
		}
		Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
			Text(
				text = headline,
				style = MaterialTheme.typography.headlineMedium,
				color = MaterialTheme.colorScheme.onSurface,
			)
			Text(
				text = subcopy,
				style = MaterialTheme.typography.bodyMedium,
				color = MaterialTheme.colorScheme.onSurfaceVariant,
			)
		}
		TrialTimelineCard()
	}
}

@Composable
private fun ArmedStatusBadge(scheduleSummary: String) {
	Surface(
		shape = CircleShape,
		color = ARMED_BADGE_CONTAINER,
	) {
		Row(
			modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
			verticalAlignment = Alignment.CenterVertically,
			horizontalArrangement = Arrangement.spacedBy(8.dp),
		) {
			Icon(
				imageVector = Icons.Rounded.CheckCircle,
				contentDescription = null,
				tint = ARMED_BADGE_CONTENT,
				modifier = Modifier.size(18.dp),
			)
			Text(
				text = stringResource(R.string.onb_a_paywall_armed_badge, scheduleSummary),
				style = MaterialTheme.typography.labelLarge,
				color = ARMED_BADGE_CONTENT,
			)
		}
	}
}

@Composable
private fun TrialTimelineCard() {
	Surface(
		shape = RoundedCornerShape(24.dp),
		color = MaterialTheme.colorScheme.surfaceContainer,
		modifier = Modifier.fillMaxWidth(),
	) {
		Column(
			modifier = Modifier.padding(20.dp),
			verticalArrangement = Arrangement.spacedBy(4.dp),
		) {
			TimelineStepRow(
				icon = Icons.Rounded.AutoAwesome,
				title = stringResource(R.string.onb_a_paywall_day1_title),
				description = stringResource(R.string.onb_a_paywall_day1_desc),
				isLast = false,
			)
			TimelineStepRow(
				icon = Icons.Rounded.NotificationsActive,
				title = stringResource(R.string.onb_a_paywall_day6_title),
				description = stringResource(R.string.onb_a_paywall_day6_desc),
				isLast = false,
			)
			TimelineStepRow(
				icon = Icons.Rounded.Verified,
				title = stringResource(R.string.onb_a_paywall_day7_title),
				description = stringResource(R.string.onb_a_paywall_day7_desc),
				isLast = true,
			)
		}
	}
}

@Composable
private fun TimelineStepRow(
	icon: ImageVector,
	title: String,
	description: String,
	isLast: Boolean,
) {
	Row(
		modifier = Modifier.fillMaxWidth(),
		horizontalArrangement = Arrangement.spacedBy(14.dp),
	) {
		Column(horizontalAlignment = Alignment.CenterHorizontally) {
			TimelineStepBadge(icon = icon)
			if (!isLast) {
				Box(
					modifier = Modifier
						.width(2.dp)
						.height(28.dp)
						.background(MaterialTheme.colorScheme.outlineVariant),
				)
			}
		}
		Column(
			modifier = Modifier
				.weight(1f)
				.padding(bottom = if (isLast) 0.dp else 12.dp),
		) {
			Text(
				text = title,
				style = MaterialTheme.typography.titleSmall,
				color = MaterialTheme.colorScheme.onSurface,
			)
			Spacer(modifier = Modifier.height(2.dp))
			Text(
				text = description,
				style = MaterialTheme.typography.bodySmall,
				color = MaterialTheme.colorScheme.onSurfaceVariant,
			)
		}
	}
}

@Composable
private fun TimelineStepBadge(icon: ImageVector) {
	Surface(
		shape = CircleShape,
		color = MaterialTheme.colorScheme.primaryContainer,
		modifier = Modifier.size(36.dp),
	) {
		Box(contentAlignment = Alignment.Center) {
			Icon(
				imageVector = icon,
				contentDescription = null,
				tint = MaterialTheme.colorScheme.onPrimaryContainer,
				modifier = Modifier.size(18.dp),
			)
		}
	}
}
