package com.coolApps.MultipleAlarmClock.presentation.onboarding.shared

import android.view.HapticFeedbackConstants
import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearWavyProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.coolApps.MultipleAlarmClock.R

private const val STEP_TRANSITION_MS = 240
private const val SLIDE_OFFSET_DIVISOR = 8

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun <T> OnboardingShell(
	stepKey: T,
	progress: Float,
	primaryLabel: String?,
	onPrimaryClick: (() -> Unit)?,
	modifier: Modifier = Modifier,
	canGoBack: Boolean = false,
	onBack: () -> Unit = {},
	isPrimaryEnabled: Boolean = true,
	showBottomBar: Boolean = true,
	secondaryLabel: String? = null,
	onSecondaryClick: (() -> Unit)? = null,
	content: @Composable (T) -> Unit,
) {
	BackHandler(enabled = canGoBack, onBack = onBack)

	Scaffold(
		modifier = modifier.fillMaxSize(),
		containerColor = MaterialTheme.colorScheme.surface,
		topBar = {
			OnboardingTopBar(
				progress = progress,
				canGoBack = canGoBack,
				onBack = onBack,
			)
		},
		bottomBar = {
			if (showBottomBar && primaryLabel != null && onPrimaryClick != null) {
				OnboardingBottomBar(
					primaryLabel = primaryLabel,
					isPrimaryEnabled = isPrimaryEnabled,
					onPrimaryClick = onPrimaryClick,
					secondaryLabel = secondaryLabel,
					onSecondaryClick = onSecondaryClick,
				)
			}
		},
	) { innerPadding ->
		AnimatedContent(
			targetState = stepKey,
			transitionSpec = {
				(fadeIn(tween(STEP_TRANSITION_MS)) + slideInHorizontally(tween(STEP_TRANSITION_MS)) { it / SLIDE_OFFSET_DIVISOR })
					.togetherWith(
						fadeOut(tween(STEP_TRANSITION_MS)) + slideOutHorizontally(tween(STEP_TRANSITION_MS)) { -it / SLIDE_OFFSET_DIVISOR },
					)
			},
			label = "onboardingStepTransition",
			modifier = Modifier
				.fillMaxSize()
				.padding(innerPadding),
		) { targetStep ->
			Box(modifier = Modifier.fillMaxSize()) {
				content(targetStep)
			}
		}
	}
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun OnboardingTopBar(
	progress: Float,
	canGoBack: Boolean,
	onBack: () -> Unit,
) {
	Row(
		modifier = Modifier
			.fillMaxWidth()
			.statusBarsPadding()
			.padding(horizontal = 20.dp, vertical = 12.dp),
		verticalAlignment = Alignment.CenterVertically,
		horizontalArrangement = Arrangement.spacedBy(12.dp),
	) {
		val animatedProgress by animateFloatAsState(
			targetValue = progress.coerceIn(minimumValue = 0f, maximumValue = 1f),
			animationSpec = MaterialTheme.motionScheme.defaultEffectsSpec(),
			label = "onboardingProgress",
		)
		if (canGoBack) {
			FilledTonalIconButton(
				onClick = onBack,
				modifier = Modifier.size(44.dp),
			) {
				Icon(
					imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
					contentDescription = stringResource(R.string.onb_a_back_cd),
				)
			}
		}
		LinearWavyProgressIndicator(
			progress = { animatedProgress },
			modifier = Modifier
				.weight(1f)
				.height(8.dp),
		)
	}
}

@Composable
private fun OnboardingBottomBar(
	primaryLabel: String,
	isPrimaryEnabled: Boolean,
	onPrimaryClick: () -> Unit,
	secondaryLabel: String?,
	onSecondaryClick: (() -> Unit)?,
) {
	val view = LocalView.current
	Column(
		modifier = Modifier
			.fillMaxWidth()
			.navigationBarsPadding()
			.padding(horizontal = 24.dp, vertical = 16.dp),
		horizontalAlignment = Alignment.CenterHorizontally,
		verticalArrangement = Arrangement.spacedBy(8.dp),
	) {
		Button(
			onClick = {
				view.performHapticFeedback(HapticFeedbackConstants.VIRTUAL_KEY)
				onPrimaryClick()
			},
			enabled = isPrimaryEnabled,
			shape = RoundedCornerShape(28.dp),
			modifier = Modifier
				.fillMaxWidth()
				.height(58.dp),
		) {
			Text(
				text = primaryLabel,
				style = MaterialTheme.typography.titleMedium,
			)
		}
		if (secondaryLabel != null && onSecondaryClick != null) {
			TextButton(onClick = onSecondaryClick) {
				Text(
					text = secondaryLabel,
					style = MaterialTheme.typography.labelLarge,
					color = MaterialTheme.colorScheme.onSurfaceVariant,
				)
			}
		}
	}
}
