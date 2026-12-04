package com.coolApps.MultipleAlarmClock.presentation.onboarding.flow4

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.coolApps.MultipleAlarmClock.R
import com.coolApps.MultipleAlarmClock.presentation.onboarding.shared.ArchetypeMirrorCard
import com.coolApps.MultipleAlarmClock.presentation.onboarding.shared.OnboardingMascot
import com.coolApps.MultipleAlarmClock.presentation.onboarding.shared.OnboardingSharedState
import com.coolApps.MultipleAlarmClock.presentation.onboarding.shared.RingPreviewButton
import com.coolApps.MultipleAlarmClock.presentation.onboarding.shared.alarmCount
import com.coolApps.MultipleAlarmClock.presentation.onboarding.shared.resolvedArchetype
import com.coolApps.MultipleAlarmClock.presentation.onboarding.shared.scheduleSummary

private const val STEP_LOADING = 9
private const val STEP_MIRROR = 10
private const val STEP_DEMO = 11
private const val STEP_VIBE = 12
private const val STEP_BLUEPRINT = 13

@Composable
internal fun DawnActTwoStep(
	stepIndex: Int,
	state: OnboardingSharedState,
	modifier: Modifier = Modifier,
) {
	Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(16.dp)) {
		when (stepIndex) {
			STEP_LOADING -> DawnLoadingStep()
			STEP_MIRROR -> ArchetypeMirrorCard(archetype = state.resolvedArchetype())
			STEP_DEMO -> DawnDemoStep(state = state)
			STEP_VIBE -> DawnSoundVibeStep()
			STEP_BLUEPRINT -> DawnBlueprintStep(state = state)
			else -> DawnArmedStep(state = state)
		}
	}
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun DawnLoadingStep() {
	Column(
		modifier = Modifier.fillMaxWidth(),
		horizontalAlignment = Alignment.CenterHorizontally,
		verticalArrangement = Arrangement.spacedBy(16.dp),
	) {
		LoadingIndicator()
		Text(
			text = stringResource(R.string.onb_f4_loading_title),
			style = MaterialTheme.typography.headlineSmall,
			fontWeight = FontWeight.Bold,
		)
		Text(
			text = stringResource(R.string.onb_f4_loading_sub),
			style = MaterialTheme.typography.bodyMedium,
			color = MaterialTheme.colorScheme.onSurfaceVariant,
		)
	}
}

@Composable
private fun ColumnScope.DawnDemoStep(state: OnboardingSharedState) {
	val mantra = state.wakeUpMessage.ifBlank { stringResource(state.resolvedArchetype().defaultMantraRes) }
	Text(
		text = stringResource(R.string.onb_f4_demo_title),
		style = MaterialTheme.typography.headlineMedium,
		fontWeight = FontWeight.Bold,
	)
	Text(
		text = stringResource(R.string.onb_f4_demo_summary, state.scheduleSummary(), mantra),
		style = MaterialTheme.typography.bodyLarge,
		color = MaterialTheme.colorScheme.onSurfaceVariant,
	)
	RingPreviewButton(label = stringResource(R.string.onb_f4_demo_cta))
}

@Composable
private fun ColumnScope.DawnSoundVibeStep() {
	var selectedIndex by rememberSaveable { mutableIntStateOf(0) }
	val vibes = listOf(
		R.string.onb_f4_vibe_1_title to R.string.onb_f4_vibe_1_sub,
		R.string.onb_f4_vibe_2_title to R.string.onb_f4_vibe_2_sub,
		R.string.onb_f4_vibe_3_title to R.string.onb_f4_vibe_3_sub,
	)
	Text(
		text = stringResource(R.string.onb_f4_vibe_title),
		style = MaterialTheme.typography.headlineMedium,
		fontWeight = FontWeight.Bold,
	)
	vibes.forEachIndexed { index, (titleRes, subtitleRes) ->
		Card(
			shape = RoundedCornerShape(20.dp),
			colors = CardDefaults.cardColors(
				containerColor = if (selectedIndex == index) {
					MaterialTheme.colorScheme.primaryContainer
				} else {
					MaterialTheme.colorScheme.surfaceContainerHigh
				},
			),
			modifier = Modifier
				.fillMaxWidth()
				.clickable { selectedIndex = index },
		) {
			Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
				Text(text = stringResource(titleRes), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
				Text(text = stringResource(subtitleRes), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
			}
		}
	}
}

@Composable
private fun ColumnScope.DawnBlueprintStep(state: OnboardingSharedState) {
	val archetype = state.resolvedArchetype()
	val mantra = state.wakeUpMessage.ifBlank { stringResource(archetype.defaultMantraRes) }
	Text(
		text = stringResource(R.string.onb_f4_blueprint_title),
		style = MaterialTheme.typography.headlineMedium,
		fontWeight = FontWeight.Bold,
	)
	Card(
		shape = RoundedCornerShape(24.dp),
		colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh),
		modifier = Modifier.fillMaxWidth(),
	) {
		Column(modifier = Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
			Text(text = stringResource(archetype.titleRes), style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
			Text(
				text = stringResource(R.string.onb_f4_blueprint_alarms, state.alarmCount(), state.scheduleSummary()),
				style = MaterialTheme.typography.bodyLarge,
			)
			Text(
				text = stringResource(R.string.onb_f4_blueprint_mantra, mantra),
				style = MaterialTheme.typography.bodyMedium,
				color = MaterialTheme.colorScheme.primary,
			)
		}
	}
}

@Composable
private fun DawnArmedStep(state: OnboardingSharedState) {
	Column(
		modifier = Modifier.fillMaxWidth(),
		horizontalAlignment = Alignment.CenterHorizontally,
		verticalArrangement = Arrangement.spacedBy(14.dp),
	) {
		OnboardingMascot(wakefulness = 1f)
		Text(
			text = stringResource(R.string.onb_f4_armed_title),
			style = MaterialTheme.typography.displaySmall,
			fontWeight = FontWeight.Bold,
		)
		Text(
			text = stringResource(R.string.onb_f4_armed_sub, state.scheduleSummary()),
			style = MaterialTheme.typography.titleMedium,
			color = MaterialTheme.colorScheme.primary,
		)
	}
}
