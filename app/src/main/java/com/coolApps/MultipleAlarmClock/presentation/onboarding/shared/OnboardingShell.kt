package com.coolApps.MultipleAlarmClock.presentation.onboarding.shared

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material3.Button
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
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.coolApps.MultipleAlarmClock.R

private const val SLIDE_OFFSET_DIVISOR = 4
private const val WARM_BG_FRACTION = WARM_BG_FRACTION

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun OnboardingShell(
	stepIndex: Int,
	totalSteps: Int,
	primaryCtaLabel: String?,
	onPrimaryClick: () -> Unit,
	modifier: Modifier = Modifier,
	showProgress: Boolean = true,
	progressFraction: Float = ((stepIndex + 1).toFloat() / totalSteps.coerceAtLeast(1)).coerceIn(minimumValue = 0f, maximumValue = 1f),
	canGoBack: Boolean = stepIndex > 0,
	onBackClick: () -> Unit = {},
	secondaryCtaLabel: String? = null,
	onSecondaryClick: () -> Unit = {},
	isPrimaryEnabled: Boolean = true,
	isSunriseTintEnabled: Boolean = false,
	content: @Composable (Int) -> Unit,
) {
	val baseBg = MaterialTheme.colorScheme.background
	val warmBg = lerp(start = baseBg, stop = MaterialTheme.colorScheme.primaryContainer, fraction = WARM_BG_FRACTION)
	val animatedBg by animateColorAsState(
		targetValue = if (isSunriseTintEnabled) lerp(start = baseBg, stop = warmBg, fraction = progressFraction) else baseBg,
		animationSpec = MaterialTheme.motionScheme.defaultEffectsSpec(),
		label = "onboarding_bg",
	)
	Column(
		modifier = modifier
			.fillMaxSize()
			.background(animatedBg)
			.statusBarsPadding()
			.navigationBarsPadding()
			.padding(horizontal = 24.dp, vertical = 12.dp),
	) {
		OnboardingTopChrome(showProgress, progressFraction, canGoBack, onBackClick)
		OnboardingBody(stepIndex = stepIndex, modifier = Modifier.weight(1f), content = content)
		OnboardingFooter(primaryCtaLabel, isPrimaryEnabled, onPrimaryClick, secondaryCtaLabel, onSecondaryClick)
	}
}

@Composable
private fun OnboardingBody(
	stepIndex: Int,
	modifier: Modifier = Modifier,
	content: @Composable (Int) -> Unit,
) {
	Box(
		modifier = modifier
			.fillMaxWidth()
			.verticalScroll(rememberScrollState())
			.padding(vertical = 12.dp),
	) {
		AnimatedContent(
			targetState = stepIndex,
			transitionSpec = {
				(slideInHorizontally { it / SLIDE_OFFSET_DIVISOR } + fadeIn()) togetherWith
					(slideOutHorizontally { -it / SLIDE_OFFSET_DIVISOR } + fadeOut())
			},
			label = "onboarding_step",
		) { targetStep ->
			content(targetStep)
		}
	}
}

private const val SLIDE_OFFSET_DIVISOR = 4
private const val WARM_BG_FRACTION = WARM_BG_FRACTION

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun OnboardingTopChrome(
	showProgress: Boolean,
	progress: Float,
	canGoBack: Boolean,
	onBackClick: () -> Unit,
) {
	Row(
		modifier = Modifier
			.fillMaxWidth()
			.height(48.dp),
		verticalAlignment = Alignment.CenterVertically,
		horizontalArrangement = Arrangement.spacedBy(8.dp),
	) {
		if (canGoBack) {
			IconButton(onClick = onBackClick) {
				Icon(imageVector = Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = stringResource(R.string.onb_back))
			}
		}
		if (showProgress) {
			LinearWavyProgressIndicator(progress = { progress.coerceIn(minimumValue = 0f, maximumValue = 1f) }, modifier = Modifier.weight(1f))
		}
	}
}

@Composable
private fun OnboardingFooter(
	primaryCtaLabel: String?,
	isPrimaryEnabled: Boolean,
	onPrimaryClick: () -> Unit,
	secondaryCtaLabel: String?,
	onSecondaryClick: () -> Unit,
) {
	if (primaryCtaLabel == null && secondaryCtaLabel == null) return
	Column(
		modifier = Modifier
			.fillMaxWidth()
			.padding(top = 8.dp),
		horizontalAlignment = Alignment.CenterHorizontally,
	) {
		if (primaryCtaLabel != null) {
			Button(
				onClick = onPrimaryClick,
				enabled = isPrimaryEnabled,
				modifier = Modifier
					.fillMaxWidth()
					.height(56.dp),
			) {
				Text(text = primaryCtaLabel, style = MaterialTheme.typography.titleMedium)
			}
		}
		if (secondaryCtaLabel != null) {
			Spacer(modifier = Modifier.height(6.dp))
			TextButton(onClick = onSecondaryClick, modifier = Modifier.fillMaxWidth()) {
				Text(text = secondaryCtaLabel, style = MaterialTheme.typography.labelLarge)
			}
		}
	}
}
