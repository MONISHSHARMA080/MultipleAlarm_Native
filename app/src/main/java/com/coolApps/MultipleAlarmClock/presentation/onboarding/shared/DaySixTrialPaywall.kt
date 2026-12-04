package com.coolApps.MultipleAlarmClock.presentation.onboarding.shared

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.coolApps.MultipleAlarmClock.R

@Composable
internal fun DaySixTrialPaywallContent(
	scheduleSummary: String,
	modifier: Modifier = Modifier,
	headline: String = stringResource(R.string.onb_paywall_headline_default),
	subcopy: String = stringResource(R.string.onb_paywall_subcopy_default),
) {
	Column(
		modifier = modifier.fillMaxWidth(),
		verticalArrangement = Arrangement.spacedBy(16.dp),
	) {
		ArmedBadgeCard(scheduleSummary = scheduleSummary)
		Text(
			text = headline,
			style = MaterialTheme.typography.headlineMedium,
			fontWeight = FontWeight.Bold,
		)
		Text(
			text = subcopy,
			style = MaterialTheme.typography.bodyLarge,
			color = MaterialTheme.colorScheme.onSurfaceVariant,
		)
		TrialTimelineCard()
	}
}

@Composable
private fun ArmedBadgeCard(scheduleSummary: String) {
	Surface(
		shape = RoundedCornerShape(20.dp),
		color = MaterialTheme.colorScheme.tertiaryContainer,
		modifier = Modifier.fillMaxWidth(),
	) {
		Row(
			modifier = Modifier.padding(14.dp),
			verticalAlignment = Alignment.CenterVertically,
			horizontalArrangement = Arrangement.spacedBy(10.dp),
		) {
			Icon(
				imageVector = Icons.Rounded.CheckCircle,
				contentDescription = null,
				tint = MaterialTheme.colorScheme.onTertiaryContainer,
			)
			Column {
				Text(
					text = stringResource(R.string.onb_paywall_armed_badge),
					style = MaterialTheme.typography.labelLarge,
					fontWeight = FontWeight.Bold,
					color = MaterialTheme.colorScheme.onTertiaryContainer,
				)
				Text(
					text = scheduleSummary,
					style = MaterialTheme.typography.bodySmall,
					color = MaterialTheme.colorScheme.onTertiaryContainer,
				)
			}
		}
	}
}

@Composable
private fun TrialTimelineCard() {
	Card(
		shape = RoundedCornerShape(24.dp),
		colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh),
		modifier = Modifier.fillMaxWidth(),
	) {
		Column(
			modifier = Modifier.padding(18.dp),
			verticalArrangement = Arrangement.spacedBy(14.dp),
		) {
			TimelineRow(
				badgeText = stringResource(R.string.onb_paywall_day1_badge),
				title = stringResource(R.string.onb_paywall_day1_title),
				subtitle = stringResource(R.string.onb_paywall_day1_subtitle),
			)
			TimelineRow(
				badgeText = stringResource(R.string.onb_paywall_day6_badge),
				title = stringResource(R.string.onb_paywall_day6_title),
				subtitle = stringResource(R.string.onb_paywall_day6_subtitle),
			)
			TimelineRow(
				badgeText = stringResource(R.string.onb_paywall_day7_badge),
				title = stringResource(R.string.onb_paywall_day7_title),
				subtitle = stringResource(R.string.onb_paywall_day7_subtitle),
			)
		}
	}
}

@Composable
private fun TimelineRow(
	badgeText: String,
	title: String,
	subtitle: String,
) {
	Row(
		verticalAlignment = Alignment.Top,
		horizontalArrangement = Arrangement.spacedBy(12.dp),
	) {
		Box(
			modifier = Modifier
				.size(28.dp)
				.clip(CircleShape)
				.background(MaterialTheme.colorScheme.primary),
			contentAlignment = Alignment.Center,
		) {
			Text(
				text = badgeText,
				style = MaterialTheme.typography.labelMedium,
				color = MaterialTheme.colorScheme.onPrimary,
				fontWeight = FontWeight.Bold,
			)
		}
		Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
			Text(text = title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
			Text(
				text = subtitle,
				style = MaterialTheme.typography.bodySmall,
				color = MaterialTheme.colorScheme.onSurfaceVariant,
			)
		}
	}
}
