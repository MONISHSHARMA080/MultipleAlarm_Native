package com.coolApps.MultipleAlarmClock.presentation.onboarding.flow4

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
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
import com.coolApps.MultipleAlarmClock.presentation.onboarding.shared.DaySixTrialPaywallContent
import com.coolApps.MultipleAlarmClock.presentation.onboarding.shared.HoldToArmRitual
import com.coolApps.MultipleAlarmClock.presentation.onboarding.shared.OnboardingAction
import com.coolApps.MultipleAlarmClock.presentation.onboarding.shared.OnboardingMascot
import com.coolApps.MultipleAlarmClock.presentation.onboarding.shared.OnboardingSharedState
import com.coolApps.MultipleAlarmClock.presentation.onboarding.shared.SoftPermissionContent
import com.coolApps.MultipleAlarmClock.presentation.onboarding.shared.alarmCount
import com.coolApps.MultipleAlarmClock.presentation.onboarding.shared.archetype
import com.coolApps.MultipleAlarmClock.presentation.onboarding.shared.formattedRange

private const val HOLD_TO_ARM_DURATION_MS = 1_500L
private const val RANDOMIZE_VIBE_INDEX = 1
private const val WIDE_AWAKE_WAKEFULNESS = 1f

private val SOUND_VIBE_OPTIONS = listOf(
	R.string.onb_a4_sound_classic_title to R.string.onb_a4_sound_classic_desc,
	R.string.onb_a4_sound_random_title to R.string.onb_a4_sound_random_desc,
	R.string.onb_a4_sound_custom_title to R.string.onb_a4_sound_custom_desc,
)

@Composable
internal fun DawnArchitectFinishStepContent(
	step: DawnArchitectStep,
	state: OnboardingSharedState,
	onAction: (OnboardingAction) -> Unit,
	modifier: Modifier = Modifier,
) {
	when (step) {
		DawnArchitectStep.SOUND_VIBE -> SoundVibeStep(
			selectedIndex = state.selectedSoundVibeIndex,
			onSelectVibe = { index ->
				onAction(OnboardingAction.SetSoundVibe(index))
				onAction(OnboardingAction.SetRandomizeSounds(index == RANDOMIZE_VIBE_INDEX))
			},
			modifier = modifier,
		)
		DawnArchitectStep.BLUEPRINT_CARD -> BlueprintSummaryStep(
			state = state,
			modifier = modifier,
		)
		DawnArchitectStep.HOLD_TO_ARM -> HoldToArmStep(
			state = state,
			onArm = { onAction(OnboardingAction.SaveAlarm) },
			modifier = modifier,
		)
		DawnArchitectStep.SOFT_PERMISSIONS -> SoftPermissionsStep(
			state = state,
			onRefreshPermissions = { onAction(OnboardingAction.RefreshPermissions) },
			modifier = modifier,
		)
		DawnArchitectStep.SOFT_PAYWALL -> SoftPaywallStep(
			scheduleSummary = state.formattedRange(),
			modifier = modifier,
		)
		DawnArchitectStep.BLUEPRINT_ARMED -> BlueprintArmedStep(
			scheduleSummary = state.formattedRange(),
			modifier = modifier,
		)
		DawnArchitectStep.HOOK,
		DawnArchitectStep.SNOOZE_SPECTRUM,
		DawnArchitectStep.BRAIN_BOOT_SPECTRUM,
		DawnArchitectStep.PRIMARY_TRAP,
		DawnArchitectStep.EMPATHY_VALIDATION,
		DawnArchitectStep.MANUAL_ALARM_COUNT,
		DawnArchitectStep.WAKE_UP_RUNWAY,
		DawnArchitectStep.NUDGE_FREQUENCY,
		DawnArchitectStep.DAYS_AND_MANTRA,
		DawnArchitectStep.BLUEPRINT_LOADING,
		DawnArchitectStep.ARCHETYPE_MIRROR,
		DawnArchitectStep.SEQUENCE_TEST_DRIVE,
		-> Unit
	}
}

@Composable
private fun SoundVibeStep(
	selectedIndex: Int,
	onSelectVibe: (Int) -> Unit,
	modifier: Modifier = Modifier,
) {
	Column(
		modifier = modifier
			.fillMaxSize()
			.verticalScroll(rememberScrollState())
			.padding(horizontal = 24.dp, vertical = 12.dp),
		verticalArrangement = Arrangement.spacedBy(12.dp),
	) {
		Text(
			text = stringResource(R.string.onb_a4_sound_title),
			style = MaterialTheme.typography.headlineMedium,
			color = MaterialTheme.colorScheme.onSurface,
		)
		Text(
			text = stringResource(R.string.onb_a4_sound_subtitle),
			style = MaterialTheme.typography.bodyMedium,
			color = MaterialTheme.colorScheme.onSurfaceVariant,
		)
		SOUND_VIBE_OPTIONS.forEachIndexed { index, (titleRes, descRes) ->
			SoundVibeOptionCard(
				title = stringResource(titleRes),
				description = stringResource(descRes),
				isSelected = selectedIndex == index,
				onClick = { onSelectVibe(index) },
			)
		}
	}
}

@Composable
private fun SoundVibeOptionCard(
	title: String,
	description: String,
	isSelected: Boolean,
	onClick: () -> Unit,
) {
	val containerColor = if (isSelected) {
		MaterialTheme.colorScheme.primaryContainer
	} else {
		MaterialTheme.colorScheme.surfaceContainer
	}
	val border = if (isSelected) {
		BorderStroke(2.dp, MaterialTheme.colorScheme.primary)
	} else {
		null
	}
	Surface(
		onClick = onClick,
		shape = RoundedCornerShape(20.dp),
		color = containerColor,
		border = border,
		modifier = Modifier.fillMaxWidth(),
	) {
		Column(
			modifier = Modifier.padding(16.dp),
			verticalArrangement = Arrangement.spacedBy(4.dp),
		) {
			Text(
				text = title,
				style = MaterialTheme.typography.titleMedium,
				color = MaterialTheme.colorScheme.onSurface,
			)
			Text(
				text = description,
				style = MaterialTheme.typography.bodySmall,
				color = MaterialTheme.colorScheme.onSurfaceVariant,
			)
		}
	}
}

@Composable
private fun BlueprintSummaryStep(
	state: OnboardingSharedState,
	modifier: Modifier = Modifier,
) {
	val archetype = state.archetype()
	val mantraText = state.wakeUpMessage.ifBlank { stringResource(archetype.defaultMantraRes) }

	Column(
		modifier = modifier
			.fillMaxSize()
			.verticalScroll(rememberScrollState())
			.padding(horizontal = 24.dp, vertical = 12.dp),
		verticalArrangement = Arrangement.spacedBy(16.dp),
	) {
		Text(
			text = stringResource(R.string.onb_a4_blueprint_title),
			style = MaterialTheme.typography.headlineMedium,
			color = MaterialTheme.colorScheme.onSurface,
		)
		Text(
			text = stringResource(R.string.onb_a4_blueprint_subtitle),
			style = MaterialTheme.typography.bodyMedium,
			color = MaterialTheme.colorScheme.onSurfaceVariant,
		)
		Surface(
			shape = RoundedCornerShape(28.dp),
			color = MaterialTheme.colorScheme.surfaceContainer,
			modifier = Modifier.fillMaxWidth(),
		) {
			Column(
				modifier = Modifier.padding(22.dp),
				verticalArrangement = Arrangement.spacedBy(14.dp),
			) {
				BlueprintDetailRow(
					label = stringResource(R.string.onb_a4_label_archetype),
					value = stringResource(archetype.titleRes),
				)
				BlueprintDetailRow(
					label = stringResource(R.string.onb_a4_label_alarms),
					value = stringResource(
						R.string.onb_a4_blueprint_alarm_count,
						state.alarmCount(),
						state.intervalMinutes,
					),
				)
				BlueprintDetailRow(
					label = stringResource(R.string.onb_a4_label_schedule),
					value = state.formattedRange(),
				)
				BlueprintDetailRow(
					label = stringResource(R.string.onb_a4_label_mantra),
					value = mantraText,
				)
			}
		}
	}
}

@Composable
private fun BlueprintDetailRow(
	label: String,
	value: String,
) {
	Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
		Text(
			text = label,
			style = MaterialTheme.typography.labelMedium,
			color = MaterialTheme.colorScheme.primary,
		)
		Text(
			text = value,
			style = MaterialTheme.typography.titleMedium,
			color = MaterialTheme.colorScheme.onSurface,
		)
	}
}

@Composable
private fun HoldToArmStep(
	state: OnboardingSharedState,
	onArm: () -> Unit,
	modifier: Modifier = Modifier,
) {
	Column(
		modifier = modifier
			.fillMaxSize()
			.padding(horizontal = 24.dp, vertical = 16.dp),
		horizontalAlignment = Alignment.CenterHorizontally,
		verticalArrangement = Arrangement.Center,
	) {
		Text(
			text = stringResource(R.string.onb_a4_arm_title),
			style = MaterialTheme.typography.headlineMedium,
			color = MaterialTheme.colorScheme.onSurface,
			textAlign = TextAlign.Center,
		)
		Spacer(modifier = Modifier.height(8.dp))
		Text(
			text = stringResource(R.string.onb_a4_arm_subtitle, state.formattedRange()),
			style = MaterialTheme.typography.bodyMedium,
			color = MaterialTheme.colorScheme.onSurfaceVariant,
			textAlign = TextAlign.Center,
		)
		Spacer(modifier = Modifier.height(28.dp))
		HoldToArmRitual(
			isArmed = state.isAlarmSaved,
			onArm = onArm,
			durationMillis = HOLD_TO_ARM_DURATION_MS,
		)
	}
}

@Composable
private fun SoftPermissionsStep(
	state: OnboardingSharedState,
	onRefreshPermissions: () -> Unit,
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
			text = stringResource(R.string.onb_a4_perm_title),
			style = MaterialTheme.typography.headlineMedium,
			color = MaterialTheme.colorScheme.onSurface,
		)
		Text(
			text = stringResource(R.string.onb_a4_perm_subtitle),
			style = MaterialTheme.typography.bodyMedium,
			color = MaterialTheme.colorScheme.onSurfaceVariant,
		)
		SoftPermissionContent(
			hasNotificationPermission = state.hasNotificationPermission,
			hasFullScreenIntentPermission = state.hasFullScreenIntentPermission,
			hasExactAlarmPermission = state.hasExactAlarmPermission,
			onRefreshPermissions = onRefreshPermissions,
		)
	}
}

@Composable
private fun SoftPaywallStep(
	scheduleSummary: String,
	modifier: Modifier = Modifier,
) {
	Column(
		modifier = modifier
			.fillMaxSize()
			.verticalScroll(rememberScrollState())
			.padding(horizontal = 24.dp, vertical = 12.dp),
	) {
		DaySixTrialPaywallContent(scheduleSummary = scheduleSummary)
	}
}

@Composable
private fun BlueprintArmedStep(
	scheduleSummary: String,
	modifier: Modifier = Modifier,
) {
	Column(
		modifier = modifier
			.fillMaxSize()
			.padding(horizontal = 24.dp),
		horizontalAlignment = Alignment.CenterHorizontally,
		verticalArrangement = Arrangement.Center,
	) {
		OnboardingMascot(
			wakefulness = WIDE_AWAKE_WAKEFULNESS,
			size = 132.dp,
		)
		Spacer(modifier = Modifier.height(24.dp))
		Text(
			text = stringResource(R.string.onb_a4_armed_title),
			style = MaterialTheme.typography.headlineLarge,
			color = MaterialTheme.colorScheme.onSurface,
			textAlign = TextAlign.Center,
		)
		Spacer(modifier = Modifier.height(10.dp))
		Text(
			text = stringResource(R.string.onb_a4_armed_subtitle, scheduleSummary),
			style = MaterialTheme.typography.bodyLarge,
			color = MaterialTheme.colorScheme.onSurfaceVariant,
			textAlign = TextAlign.Center,
		)
	}
}
