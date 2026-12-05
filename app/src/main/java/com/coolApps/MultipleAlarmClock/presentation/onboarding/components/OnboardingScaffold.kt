package com.coolApps.MultipleAlarmClock.presentation.onboarding.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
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
import androidx.compose.foundation.layout.Spacer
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
import androidx.compose.material3.CircularProgressIndicator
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.coolApps.MultipleAlarmClock.R

private const val TINT_ANIM_MS = 420
private const val STEP_TRANSITION_MS = 280
private const val SLIDE_DIVISOR = 6
private val PRIMARY_CTA_HEIGHT = 64.dp
private val PRIMARY_CTA_CORNER = 28.dp

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun <T> OnboardingScaffold(
	stepKey: T,
	modifier: Modifier = Modifier,
	progress: Float? = null,
	backgroundTint: Color = MaterialTheme.colorScheme.surface,
	onBack: (() -> Unit)? = null,
	primaryCtaText: String? = null,
	onPrimaryCta: (() -> Unit)? = null,
	isPrimaryCtaEnabled: Boolean = true,
	isPrimaryCtaLoading: Boolean = false,
	secondaryCtaText: String? = null,
	onSecondaryCta: (() -> Unit)? = null,
	content: @Composable (T) -> Unit,
) {
	val animatedBg by animateColorAsState(
		targetValue = backgroundTint,
		animationSpec = tween(durationMillis = TINT_ANIM_MS),
		label = "onboardingScaffoldBg",
	)

	Scaffold(
		modifier = modifier.fillMaxSize(),
		containerColor = animatedBg,
		topBar = {
			OnboardingTopBar(
				progress = progress,
				onBack = onBack,
			)
		},
		bottomBar = {
			OnboardingBottomBar(
				primaryCtaText = primaryCtaText,
				onPrimaryCta = onPrimaryCta,
				isPrimaryCtaEnabled = isPrimaryCtaEnabled,
				isPrimaryCtaLoading = isPrimaryCtaLoading,
				secondaryCtaText = secondaryCtaText,
				onSecondaryCta = onSecondaryCta,
			)
		},
	) { innerPadding ->
		AnimatedContent(
			targetState = stepKey,
			transitionSpec = {
				(fadeIn(tween(STEP_TRANSITION_MS)) + slideInHorizontally(tween(STEP_TRANSITION_MS)) { width -> width / SLIDE_DIVISOR })
					.togetherWith(
						fadeOut(tween(STEP_TRANSITION_MS)) + slideOutHorizontally(tween(STEP_TRANSITION_MS)) { width -> -width / SLIDE_DIVISOR }
					)
			},
			label = "onboardingStepTransition",
			modifier = Modifier
				.fillMaxSize()
				.padding(innerPadding),
		) { animatedStep ->
			Box(modifier = Modifier.fillMaxSize()) {
				content(animatedStep)
			}
		}
	}
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun OnboardingTopBar(
	progress: Float?,
	onBack: (() -> Unit)?,
	modifier: Modifier = Modifier,
) {
	if (progress == null && onBack == null) {
		Spacer(modifier = modifier.statusBarsPadding().height(8.dp))
		return
	}
	Row(
		modifier = modifier
			.fillMaxWidth()
			.statusBarsPadding()
			.padding(horizontal = 20.dp, vertical = 12.dp),
		verticalAlignment = Alignment.CenterVertically,
		horizontalArrangement = Arrangement.spacedBy(12.dp),
	) {
		if (onBack != null) {
			FilledTonalIconButton(
				onClick = onBack,
				modifier = Modifier.size(44.dp),
			) {
				Icon(
					imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
					contentDescription = stringResource(R.string.onb_b_back_cd),
				)
			}
		}
		if (progress != null) {
			LinearWavyProgressIndicator(
				progress = { progress.coerceIn(minimumValue = 0f, maximumValue = 1f) },
				modifier = Modifier
					.weight(1f)
					.height(10.dp),
			)
		}
	}
}

@Composable
private fun OnboardingBottomBar(
	primaryCtaText: String?,
	onPrimaryCta: (() -> Unit)?,
	isPrimaryCtaEnabled: Boolean,
	isPrimaryCtaLoading: Boolean,
	secondaryCtaText: String?,
	onSecondaryCta: (() -> Unit)?,
	modifier: Modifier = Modifier,
) {
	val hasPrimary = primaryCtaText != null && onPrimaryCta != null
	val hasSecondary = secondaryCtaText != null && onSecondaryCta != null
	if (!hasPrimary && !hasSecondary) {
		Spacer(modifier = modifier.navigationBarsPadding())
		return
	}
	Column(
		modifier = modifier
			.fillMaxWidth()
			.navigationBarsPadding()
			.padding(horizontal = 20.dp, vertical = 16.dp),
		horizontalAlignment = Alignment.CenterHorizontally,
		verticalArrangement = Arrangement.spacedBy(8.dp),
	) {
		if (hasPrimary) {
			OnboardingPrimaryCtaButton(
				text = primaryCtaText,
				onClick = onPrimaryCta,
				isEnabled = isPrimaryCtaEnabled,
				isLoading = isPrimaryCtaLoading,
			)
		}
		if (hasSecondary) {
			TextButton(onClick = onSecondaryCta) {
				Text(
					text = secondaryCtaText,
					style = MaterialTheme.typography.labelLarge,
				)
			}
		}
	}
}

@Composable
private fun OnboardingPrimaryCtaButton(
	text: String,
	onClick: () -> Unit,
	isEnabled: Boolean,
	isLoading: Boolean,
	modifier: Modifier = Modifier,
) {
	Button(
		onClick = onClick,
		enabled = isEnabled && !isLoading,
		shape = RoundedCornerShape(PRIMARY_CTA_CORNER),
		modifier = modifier
			.fillMaxWidth()
			.height(PRIMARY_CTA_HEIGHT),
	) {
		if (isLoading) {
			CircularProgressIndicator(
				modifier = Modifier.size(24.dp),
				strokeWidth = 2.5.dp,
				color = MaterialTheme.colorScheme.onPrimary,
			)
		} else {
			Text(
				text = text,
				style = MaterialTheme.typography.titleMedium,
			)
		}
	}
}
