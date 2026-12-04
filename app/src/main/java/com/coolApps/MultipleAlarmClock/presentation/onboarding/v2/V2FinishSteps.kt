package com.coolApps.MultipleAlarmClock.presentation.onboarding.v2

import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material3.AssistChip
import androidx.compose.material3.CircularWavyProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.coolApps.MultipleAlarmClock.R
import com.coolApps.MultipleAlarmClock.presentation.onboarding.expressive.ExpressiveOnboardingState
import com.coolApps.MultipleAlarmClock.presentation.onboarding.expressive.ScallopedSunBadge
import com.coolApps.MultipleAlarmClock.presentation.onboarding.expressive.archetype
import com.coolApps.MultipleAlarmClock.presentation.onboarding.expressive.formattedWindow
import com.coolApps.MultipleAlarmClock.presentation.onboarding.expressive.nextRingCountdown
import com.coolApps.MultipleAlarmClock.presentation.onboarding.expressive.ringCount
import kotlinx.coroutines.delay

private const val BLUEPRINT_MORPH_DELAY_MS = 1_200L

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
internal fun V2BlueprintMorphStep(
	state: ExpressiveOnboardingState,
	isReady: Boolean,
	onReady: () -> Unit,
	modifier: Modifier = Modifier,
) {
	val latestOnReady by rememberUpdatedState(onReady)
	LaunchedEffect(isReady) {
		if (!isReady) {
			delay(BLUEPRINT_MORPH_DELAY_MS)
			latestOnReady()
		}
	}

	AnimatedContent(
		targetState = isReady,
		label = "v2BlueprintMorph",
		modifier = modifier.fillMaxSize(),
	) { ready ->
		if (!ready) {
			V2BlueprintLoadingContent()
		} else {
			V2BlueprintSummaryContent(state = state)
		}
	}
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun V2BlueprintLoadingContent(modifier: Modifier = Modifier) {
	Column(
		modifier = modifier
			.fillMaxSize()
			.padding(horizontal = 24.dp),
		horizontalAlignment = Alignment.CenterHorizontally,
		verticalArrangement = Arrangement.spacedBy(18.dp, Alignment.CenterVertically),
	) {
		CircularWavyProgressIndicator(modifier = Modifier.size(64.dp))
		Text(
			text = stringResource(R.string.onb_b2_s9_loading_title),
			style = MaterialTheme.typography.headlineSmall,
			textAlign = TextAlign.Center,
		)
		Text(
			text = stringResource(R.string.onb_b2_s9_loading_sub),
			style = MaterialTheme.typography.bodyMedium,
			color = MaterialTheme.colorScheme.onSurfaceVariant,
			textAlign = TextAlign.Center,
		)
	}
}

@Composable
private fun V2BlueprintSummaryContent(
	state: ExpressiveOnboardingState,
	modifier: Modifier = Modifier,
) {
	val archetype = state.archetype()
	Column(
		modifier = modifier
			.fillMaxSize()
			.verticalScroll(rememberScrollState())
			.padding(horizontal = 24.dp, vertical = 12.dp),
		verticalArrangement = Arrangement.spacedBy(16.dp),
	) {
		Text(
			text = stringResource(R.string.onb_b2_s9_title),
			style = MaterialTheme.typography.headlineMedium,
		)
		Surface(
			shape = RoundedCornerShape(28.dp),
			color = MaterialTheme.colorScheme.surfaceContainerLow,
			modifier = Modifier.fillMaxWidth(),
		) {
			Column(
				modifier = Modifier.padding(20.dp),
				verticalArrangement = Arrangement.spacedBy(12.dp),
			) {
				BlueprintSummaryRow(
					label = stringResource(R.string.onb_b2_s9_row_archetype),
					value = stringResource(archetype.title),
				)
				HorizontalDivider()
				BlueprintSummaryRow(
					label = stringResource(R.string.onb_b2_s9_row_window),
					value = stringResource(R.string.onb_b2_s9_window_val, state.formattedWindow(), state.ringCount()),
				)
				HorizontalDivider()
				BlueprintSummaryRow(
					label = stringResource(R.string.onb_b2_s9_row_sounds),
					value = stringResource(if (state.isRandomSoundEnabled) R.string.onb_b2_s9_on else R.string.onb_b2_s9_off),
				)
				HorizontalDivider()
				BlueprintSummaryRow(
					label = stringResource(R.string.onb_b2_s9_row_override),
					value = stringResource(if (state.isVolumeOverrideEnabled) R.string.onb_b2_s9_on else R.string.onb_b2_s9_off),
				)
			}
		}
	}
}

@Composable
private fun BlueprintSummaryRow(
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
			color = MaterialTheme.colorScheme.onSurface,
		)
	}
}

@Composable
internal fun V2CommitStep(
	state: ExpressiveOnboardingState,
	modifier: Modifier = Modifier,
) {
	Column(
		modifier = modifier
			.fillMaxSize()
			.verticalScroll(rememberScrollState())
			.padding(horizontal = 24.dp, vertical = 16.dp),
		horizontalAlignment = Alignment.CenterHorizontally,
		verticalArrangement = Arrangement.spacedBy(18.dp, Alignment.CenterVertically),
	) {
		ScallopedSunBadge(size = 80.dp, color = MaterialTheme.colorScheme.tertiary)
		Text(
			text = stringResource(R.string.onb_b2_s10_title),
			style = MaterialTheme.typography.headlineMedium,
			textAlign = TextAlign.Center,
		)
		Text(
			text = stringResource(R.string.onb_b2_s10_subtitle),
			style = MaterialTheme.typography.bodyLarge,
			color = MaterialTheme.colorScheme.onSurfaceVariant,
			textAlign = TextAlign.Center,
		)
		Surface(
			shape = RoundedCornerShape(24.dp),
			color = MaterialTheme.colorScheme.primaryContainer,
			modifier = Modifier.fillMaxWidth(),
		) {
			Column(
				modifier = Modifier.padding(20.dp),
				horizontalAlignment = Alignment.CenterHorizontally,
				verticalArrangement = Arrangement.spacedBy(6.dp),
			) {
				Text(
					text = state.formattedWindow(),
					style = MaterialTheme.typography.headlineSmall,
					color = MaterialTheme.colorScheme.onPrimaryContainer,
				)
				Text(
					text = stringResource(
						R.string.onb_b2_s12_window_meta,
						stringResource(state.archetype().title),
						state.intervalMinutes,
						state.ringCount(),
					),
					style = MaterialTheme.typography.bodyMedium,
					color = MaterialTheme.colorScheme.onPrimaryContainer,
				)
			}
		}
	}
}

@Composable
internal fun V2FirstMorningReadyStep(
	state: ExpressiveOnboardingState,
	hasMissingPermissions: Boolean,
	onBoostReliability: () -> Unit,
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
		ScallopedSunBadge(size = 84.dp, color = MaterialTheme.colorScheme.tertiary)
		Text(
			text = stringResource(R.string.onb_b2_s12_title),
			style = MaterialTheme.typography.headlineMedium,
			textAlign = TextAlign.Center,
		)
		Text(
			text = stringResource(R.string.onb_b2_s12_subtitle),
			style = MaterialTheme.typography.bodyLarge,
			color = MaterialTheme.colorScheme.onSurfaceVariant,
			textAlign = TextAlign.Center,
		)
		V2ReadyCountdownCard(state = state)
		if (hasMissingPermissions) {
			AssistChip(
				onClick = onBoostReliability,
				leadingIcon = {
					Icon(
						imageVector = Icons.Rounded.Shield,
						contentDescription = null,
						modifier = Modifier.size(18.dp),
					)
				},
				label = { Text(text = stringResource(R.string.onb_b2_s12_boost_chip)) },
			)
		}
	}
}

@Composable
private fun V2ReadyCountdownCard(
	state: ExpressiveOnboardingState,
	modifier: Modifier = Modifier,
) {
	Surface(
		shape = RoundedCornerShape(28.dp),
		color = MaterialTheme.colorScheme.primaryContainer,
		modifier = modifier.fillMaxWidth(),
	) {
		Column(
			modifier = Modifier.padding(24.dp),
			horizontalAlignment = Alignment.CenterHorizontally,
			verticalArrangement = Arrangement.spacedBy(6.dp),
		) {
			Text(
				text = stringResource(R.string.onb_b2_s12_countdown, state.nextRingCountdown()),
				style = MaterialTheme.typography.headlineSmall,
				color = MaterialTheme.colorScheme.onPrimaryContainer,
				textAlign = TextAlign.Center,
			)
			Text(
				text = stringResource(
					R.string.onb_b2_s12_window_meta,
					state.formattedWindow(),
					state.intervalMinutes,
					state.ringCount(),
				),
				style = MaterialTheme.typography.bodyMedium,
				color = MaterialTheme.colorScheme.onPrimaryContainer,
				textAlign = TextAlign.Center,
			)
		}
	}
}
