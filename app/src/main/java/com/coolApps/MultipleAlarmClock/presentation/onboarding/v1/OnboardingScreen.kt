package com.coolApps.MultipleAlarmClock.presentation.onboarding.v1

import android.view.HapticFeedbackConstants
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedContentTransitionScope
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MaterialTheme.colorScheme
import androidx.compose.material3.MaterialTheme.shapes
import androidx.compose.material3.MaterialTheme.typography
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.coolApps.MultipleAlarmClock.R
import com.coolApps.MultipleAlarmClock.data.paywall.PaywallTriggerType
import com.coolApps.MultipleAlarmClock.presentation.onboarding.ButtonState
import com.coolApps.MultipleAlarmClock.presentation.onboarding.components.PermissionScreen
import com.coolApps.MultipleAlarmClock.presentation.onboarding.v1.components.ValueHookQuickAlarmScreen
import com.google.accompanist.permissions.ExperimentalPermissionsApi
import dev.zacsweers.metrox.viewmodel.metroViewModel

private const val STEP_TRANSITION_MS = 370
private const val PROGRESS_ANIM_MS = 400
private const val TOTAL_STEPS = 3f

@OptIn(ExperimentalMaterial3ExpressiveApi::class, ExperimentalPermissionsApi::class)
@Composable
fun OnboardingScreen(
	onShowPaywall: (PaywallTriggerType) -> Unit = {},
	viewModel: OnboardingViewModel = metroViewModel(),
) {
	val uiState by viewModel.displayState.collectAsStateWithLifecycle()

	LaunchedEffect(uiState.step) {
		viewModel.analytics.screen("Onboarding_${uiState.step.name.lowercase()}")
	}

	var buttonState by remember { mutableStateOf(ButtonState.Enabled) }
	val view = LocalView.current
	val motionScheme = MaterialTheme.motionScheme

	val progress = when (uiState.step) {
		OnboardingStep.ValueHookQuickAlarm -> 1f / TOTAL_STEPS
		OnboardingStep.Permission -> 2f / TOTAL_STEPS
	}

	val animatedProgress by animateFloatAsState(
		targetValue = progress,
		animationSpec = tween(durationMillis = PROGRESS_ANIM_MS),
		label = "progress",
	)

	Scaffold(
		topBar = {
			OnboardingTopBar(
				step = uiState.step,
				animatedProgress = animatedProgress,
				onBackClick = {
					view.performHapticFeedback(HapticFeedbackConstants.VIRTUAL_KEY)
					viewModel.onPreviousClicked()
					buttonState = ButtonState.Enabled
				},
			)
		},
	) { innerPadding ->
		Box(
			modifier = Modifier
				.fillMaxSize()
				.padding(innerPadding)
				.consumeWindowInsets(innerPadding),
		) {
			AnimatedContent(
				targetState = uiState.step,
				modifier = Modifier.fillMaxSize(),
				transitionSpec = {
					val isForward = targetState > initialState
					val direction = if (isForward) {
						AnimatedContentTransitionScope.SlideDirection.Left
					} else {
						AnimatedContentTransitionScope.SlideDirection.Right
					}
					slideIntoContainer(
						towards = direction,
						animationSpec = tween(STEP_TRANSITION_MS, easing = FastOutSlowInEasing),
					) togetherWith slideOutOfContainer(
						towards = direction,
						animationSpec = tween(STEP_TRANSITION_MS, easing = FastOutSlowInEasing),
					)
				},
				label = "onboarding_step",
			) { step ->
				when (step) {
					OnboardingStep.ValueHookQuickAlarm -> ValueHookQuickAlarmScreen(
						selectedPreset = uiState.selectedPreset,
						onPresetSelect = viewModel::onPresetSelected,
						onButtonStateChange = { buttonState = it },
					)

					OnboardingStep.Permission -> PermissionScreen(
						missingSteps = uiState.missingSteps,
						allCriticalGranted = uiState.isNotificationPermissionGranted,
						refreshPermissionUiState = viewModel::refreshPermissions,
						onButtonStateChange = { buttonState = it },
					)
				}
			}

			AnimatedVisibility(
				visible = buttonState != ButtonState.Hidden,
				modifier = Modifier.align(Alignment.BottomCenter),
				enter = fadeIn(motionScheme.defaultEffectsSpec()) +
					slideInVertically(motionScheme.fastSpatialSpec()) { it },
				exit = fadeOut(motionScheme.defaultEffectsSpec<Float>()) +
					slideOutVertically(motionScheme.fastSpatialSpec<IntOffset>()) { it },
			) {
				OnboardingBottomBar(
					step = uiState.step,
					isSavingAlarm = uiState.isSavingAlarm,
					buttonEnabled = buttonState == ButtonState.Enabled && !uiState.isSavingAlarm,
					onPrimaryClick = {
						view.performHapticFeedback(HapticFeedbackConstants.VIRTUAL_KEY)
						when (uiState.step) {
							OnboardingStep.ValueHookQuickAlarm -> viewModel.onSetAlarmAndContinue()
							OnboardingStep.Permission -> viewModel.finishedOnboarding(onShowPaywall)
						}
					},
					onSkipClick = {
						view.performHapticFeedback(HapticFeedbackConstants.VIRTUAL_KEY)
						viewModel.onSkipAlarmCreation()
					},
				)
			}
		}
	}
}

@Composable
private fun OnboardingTopBar(
	step: OnboardingStep,
	animatedProgress: Float,
	onBackClick: () -> Unit,
) {
	Row(
		modifier = Modifier
			.fillMaxWidth()
			.statusBarsPadding()
			.padding(horizontal = 8.dp, vertical = 8.dp),
		verticalAlignment = Alignment.CenterVertically,
	) {
		if (step == OnboardingStep.Permission) {
			IconButton(onClick = onBackClick) {
				Icon(
					imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
					contentDescription = "Back",
				)
			}
			Spacer(modifier = Modifier.width(8.dp))
		} else {
			Spacer(modifier = Modifier.width(12.dp))
		}
		LinearProgressIndicator(
			progress = { animatedProgress },
			modifier = Modifier
				.fillMaxWidth()
				.padding(end = 12.dp),
		)
	}
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun OnboardingBottomBar(
	step: OnboardingStep,
	isSavingAlarm: Boolean,
	buttonEnabled: Boolean,
	onPrimaryClick: () -> Unit,
	onSkipClick: () -> Unit,
) {
	val motionScheme = MaterialTheme.motionScheme
	Box(
		modifier = Modifier
			.fillMaxWidth()
			.background(
				brush = Brush.verticalGradient(
					0f to colorScheme.background.copy(alpha = 0f),
					0.35f to colorScheme.background,
					1f to colorScheme.background,
				),
			)
			.navigationBarsPadding()
			.padding(horizontal = 26.dp, vertical = 20.dp),
		contentAlignment = Alignment.Center,
	) {
		Column(
			modifier = Modifier
				.widthIn(max = 560.dp)
				.fillMaxWidth(),
			horizontalAlignment = Alignment.CenterHorizontally,
			verticalArrangement = Arrangement.spacedBy(8.dp),
		) {
			OnboardingPrimaryButton(
				step = step,
				isSavingAlarm = isSavingAlarm,
				buttonEnabled = buttonEnabled,
				onClick = onPrimaryClick,
			)

			AnimatedVisibility(
				visible = step == OnboardingStep.ValueHookQuickAlarm,
				enter = fadeIn(motionScheme.defaultEffectsSpec<Float>()) +
					expandVertically(motionScheme.defaultSpatialSpec<IntSize>()),
				exit = fadeOut(motionScheme.defaultEffectsSpec<Float>()) +
					shrinkVertically(motionScheme.defaultSpatialSpec<IntSize>()),
			) {
				TextButton(
					onClick = onSkipClick,
					enabled = buttonEnabled,
					modifier = Modifier
						.fillMaxWidth()
						.height(48.dp),
				) {
					Text(
						text = stringResource(R.string.onboarding_skip_alarm_creation),
						style = typography.bodyLarge.copy(
							color = colorScheme.onBackground.copy(alpha = 0.5f),
						),
					)
				}
			}
		}
	}
}

@Composable
private fun OnboardingPrimaryButton(
	step: OnboardingStep,
	isSavingAlarm: Boolean,
	buttonEnabled: Boolean,
	onClick: () -> Unit,
) {
	Button(
		onClick = onClick,
		enabled = buttonEnabled,
		modifier = Modifier
			.fillMaxWidth()
			.height(56.dp),
		shape = shapes.extraLarge,
		colors = ButtonDefaults.buttonColors(
			containerColor = colorScheme.primaryContainer,
			contentColor = colorScheme.onPrimaryContainer,
		),
	) {
		if (isSavingAlarm) {
			CircularProgressIndicator(
				modifier = Modifier.size(22.dp),
				strokeWidth = 2.5.dp,
				color = colorScheme.onPrimaryContainer,
			)
		} else {
			Text(
				text = stringResource(
					when (step) {
						OnboardingStep.ValueHookQuickAlarm -> R.string.onboarding_quick_alarm_cta
						OnboardingStep.Permission -> R.string.permission_continue
					},
				),
				style = typography.titleMedium,
			)
		}
	}
}
