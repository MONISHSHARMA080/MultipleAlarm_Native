package com.coolApps.MultipleAlarmClock.presentation.onboarding.shared

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp

private const val DEFAULT_WAKEFULNESS = 0.7f

@Composable
internal fun ArchetypeMirrorCard(
	archetype: SleeperArchetype,
	modifier: Modifier = Modifier,
	wakefulness: Float = DEFAULT_WAKEFULNESS,
	headerContent: (@Composable () -> Unit)? = null,
	footerContent: (@Composable () -> Unit)? = null,
) {
	Column(
		modifier = modifier.fillMaxWidth(),
		horizontalAlignment = Alignment.CenterHorizontally,
		verticalArrangement = Arrangement.spacedBy(16.dp),
	) {
		OnboardingMascot(wakefulness = wakefulness)
		headerContent?.invoke()
		Card(
			shape = RoundedCornerShape(24.dp),
			colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer),
			modifier = Modifier.fillMaxWidth(),
		) {
			Column(
				modifier = Modifier.padding(20.dp),
				verticalArrangement = Arrangement.spacedBy(8.dp),
			) {
				Text(
					text = stringResource(archetype.titleRes),
					style = MaterialTheme.typography.headlineSmall,
					fontWeight = FontWeight.Bold,
				)
				Text(
					text = stringResource(archetype.taglineRes),
					style = MaterialTheme.typography.bodyLarge,
				)
				footerContent?.invoke()
			}
		}
	}
}
