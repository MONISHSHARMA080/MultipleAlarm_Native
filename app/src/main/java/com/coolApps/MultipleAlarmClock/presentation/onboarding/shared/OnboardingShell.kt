package com.coolApps.MultipleAlarmClock.presentation.onboarding.shared

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearWavyProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.coolApps.MultipleAlarmClock.R

private const val WARM_TOP_ALPHA = 0.28f
private const val WARM_MID_ALPHA = 0.12f
private const val SLIDE_OFFSET_DIVISOR = 4

@Composable
fun <T> OnboardingShell(
	stepKey: T,
	progress: Float,
	primaryLabel: String,
	onPrimaryClick: () -> Unit,
	modifier: Modifier = Modifier,
	canGoBack: Boolean = false,
	onBack: (() -> Unit)? = null,
	isPrimaryEnabled: Boolean = true,
	isWarmBackground: Boolean = false,
	secondaryLabel: String? = null,
	onSecondaryClick: (() -> Unit)? = null,
	content: @Composable (T) -> Unit,
) {
	Column(
		modifier = modifier
			.fillMaxSize()
			.shellBackground(MaterialTheme.colorScheme, isWarmBackground)
			.statusBarsPadding()
			.navigationBarsPadding(),
	) {
		OnboardingTopBar(
			progress = progress.coerceIn(minimumValue = 0f, maximumValue = 1f),
			canGoBack = canGoBack,
			onBack = onBack,
		)
		Box(
			modifier = Modifier
				.weight(1f)
				.fillMaxWidth(),
		) {
			OnboardingStepTransition(stepKey = stepKey, content = content)
		}
		OnboardingBottomBar(
			primaryLabel = primaryLabel,
			onPrimaryClick = onPrimaryClick,
			isPrimaryEnabled = isPrimaryEnabled,
			secondaryLabel = secondaryLabel,
			onSecondaryClick = onSecondaryClick,
		)
	}
}

private fun Modifier.shellBackground(
	colorScheme: ColorScheme,
	isWarmBackground: Boolean,
): Modifier = if (isWarmBackground) {
	background(
		Brush.verticalGradient(
			colors = listOf(
				colorScheme.tertiaryContainer.copy(alpha = WARM_TOP_ALPHA),
				colorScheme.primaryContainer.copy(alpha = WARM_MID_ALPHA),
				colorScheme.background,
			),
		),
	)
} else {
	background(colorScheme.background)
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun OnboardingTopBar(
	progress: Float,
	canGoBack: Boolean,
	onBack: (() -> Unit)?,
) {
	val animatedProgress by animateFloatAsState(
		targetValue = progress,
		animationSpec = MaterialTheme.motionScheme.defaultEffectsSpec(),
		label = "onboardingProgress",
	)
	Row(
		modifier = Modifier
			.fillMaxWidth()
			.padding(horizontal = 16.dp, vertical = 12.dp),
		verticalAlignment = Alignment.CenterVertically,
		horizontalArrangement = Arrangement.spacedBy(8.dp),
	) {
		if (canGoBack && onBack != null) {
			IconButton(onClick = onBack) {
				Icon(
					imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
					contentDescription = stringResource(R.string.onb_a_back_cd),
					tint = MaterialTheme.colorScheme.onSurface,
				)
			}
		}
		LinearWavyProgressIndicator(
			progress = { animatedProgress },
			modifier = Modifier
				.weight(1f)
				.padding(horizontal = 4.dp),
		)
	}
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun <T> OnboardingStepTransition(
	stepKey: T,
	content: @Composable (T) -> Unit,
) {
	val effectsSpec = MaterialTheme.motionScheme.defaultEffectsSpec<Float>()
	AnimatedContent(
		targetState = stepKey,
		transitionSpec = {
			(slideInHorizontally { width -> width / SLIDE_OFFSET_DIVISOR } + fadeIn(effectsSpec))
				.togetherWith(
					slideOutHorizontally { width -> -width / SLIDE_OFFSET_DIVISOR } + fadeOut(effectsSpec),
				)
		},
		label = "onboardingStepContent",
	) { target ->
		content(target)
	}
}

@Composable
private fun OnboardingBottomBar(
	primaryLabel: String,
	onPrimaryClick: () -> Unit,
	isPrimaryEnabled: Boolean,
	secondaryLabel: String?,
	onSecondaryClick: (() -> Unit)?,
) {
	Column(
		modifier = Modifier
			.fillMaxWidth()
			.background(Color.Transparent)
			.padding(horizontal = 24.dp, vertical = 16.dp),
		horizontalAlignment = Alignment.CenterHorizontally,
	) {
		Button(
			onClick = onPrimaryClick,
			enabled = isPrimaryEnabled,
			shape = RoundedCornerShape(20.dp),
			modifier = Modifier
				.fillMaxWidth()
				.height(56.dp),
		) {
			Text(
				text = primaryLabel,
				style = MaterialTheme.typography.titleMedium,
			)
		}
		if (secondaryLabel != null && onSecondaryClick != null) {
			Spacer(modifier = Modifier.height(6.dp))
			TextButton(
				onClick = onSecondaryClick,
				modifier = Modifier.fillMaxWidth(),
			) {
				Text(
					text = secondaryLabel,
					style = MaterialTheme.typography.labelLarge,
					color = MaterialTheme.colorScheme.onSurfaceVariant,
				)
			}
		}
	}
}
