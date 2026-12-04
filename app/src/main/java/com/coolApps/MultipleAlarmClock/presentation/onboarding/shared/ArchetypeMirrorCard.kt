package com.coolApps.MultipleAlarmClock.presentation.onboarding.shared

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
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

private const val ARCHETYPE_MASCOT_WAKEFULNESS = 0.85f

@Composable
fun ArchetypeMirrorCard(
	archetype: SleeperArchetype,
	modifier: Modifier = Modifier,
	wakefulness: Float = ARCHETYPE_MASCOT_WAKEFULNESS,
	footer: (@Composable () -> Unit)? = null,
) {
	Surface(
		shape = RoundedCornerShape(28.dp),
		color = MaterialTheme.colorScheme.surfaceContainer,
		modifier = modifier.fillMaxWidth(),
	) {
		Column(
			modifier = Modifier
				.fillMaxWidth()
				.padding(24.dp),
			horizontalAlignment = Alignment.CenterHorizontally,
			verticalArrangement = Arrangement.spacedBy(12.dp),
		) {
			OnboardingMascot(
				wakefulness = wakefulness,
				size = 96.dp,
			)
			Text(
				text = stringResource(R.string.onb_a_archetype_badge),
				style = MaterialTheme.typography.labelLarge,
				color = MaterialTheme.colorScheme.primary,
			)
			Text(
				text = stringResource(archetype.titleRes),
				style = MaterialTheme.typography.headlineSmall,
				color = MaterialTheme.colorScheme.onSurface,
				textAlign = TextAlign.Center,
			)
			Text(
				text = stringResource(archetype.taglineRes),
				style = MaterialTheme.typography.bodyMedium,
				color = MaterialTheme.colorScheme.onSurfaceVariant,
				textAlign = TextAlign.Center,
			)
			ArchetypeRecommendationPill(archetype = archetype)
			footer?.invoke()
		}
	}
}

@Composable
private fun ArchetypeRecommendationPill(archetype: SleeperArchetype) {
	Surface(
		shape = CircleShape,
		color = MaterialTheme.colorScheme.secondaryContainer,
	) {
		Text(
			text = stringResource(
				R.string.onb_a_archetype_recommended,
				archetype.recommendedWindowMinutes,
				archetype.recommendedIntervalMinutes,
			),
			style = MaterialTheme.typography.labelMedium,
			color = MaterialTheme.colorScheme.onSecondaryContainer,
			modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
		)
	}
}
