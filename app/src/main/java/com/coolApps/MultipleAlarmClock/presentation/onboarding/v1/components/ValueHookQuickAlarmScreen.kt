package com.coolApps.MultipleAlarmClock.presentation.onboarding.v1.components

import android.text.format.DateFormat
import android.view.HapticFeedbackConstants
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedContentTransitionScope
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.ContentTransform
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.MaterialTheme.colorScheme
import androidx.compose.material3.MaterialTheme.motionScheme
import androidx.compose.material3.MaterialTheme.shapes
import androidx.compose.material3.MaterialTheme.typography
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.coolApps.MultipleAlarmClock.R
import com.coolApps.MultipleAlarmClock.presentation.onboarding.ButtonState
import com.coolApps.MultipleAlarmClock.presentation.onboarding.components.RepeatAlarmCard
import com.coolApps.MultipleAlarmClock.presentation.onboarding.components.RingingAlarmStack
import com.coolApps.MultipleAlarmClock.presentation.onboarding.v1.WakeUpPreset
import kotlinx.coroutines.delay
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.seconds

private const val HERO_ENTER_OFFSET_Y = 40
private const val TITLE_DELAY_MS = 350L
private const val SUBTITLE_DELAY_MS = 300L
private const val ALTERNATE_INTERVAL_SEC = 3

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun ValueHookQuickAlarmScreen(
	selectedPreset: WakeUpPreset,
	onPresetSelect: (WakeUpPreset) -> Unit,
	modifier: Modifier = Modifier,
	onButtonStateChange: (ButtonState) -> Unit = {},
) {
	val view = LocalView.current
	val timeFormatter = rememberPresetTimeFormatter()
	val currentOnButtonStateChange by rememberUpdatedState(onButtonStateChange)

	var isTitleVisible by remember { mutableStateOf(false) }
	var isSubtitleVisible by remember { mutableStateOf(false) }
	var isHeroVisible by remember { mutableStateOf(false) }
	var isAlternate by remember { mutableStateOf(false) }

	LaunchedEffect(Unit) {
		currentOnButtonStateChange(ButtonState.Enabled)
		isTitleVisible = true
		delay(TITLE_DELAY_MS.milliseconds)
		isSubtitleVisible = true
		delay(SUBTITLE_DELAY_MS.milliseconds)
		isHeroVisible = true
		while (true) {
			delay(ALTERNATE_INTERVAL_SEC.seconds)
			isAlternate = !isAlternate
		}
	}

	val enterReveal = rememberHeroEnterReveal()

	Column(
		modifier = modifier
			.fillMaxSize()
			.verticalScroll(rememberScrollState())
			.padding(horizontal = 24.dp)
			.padding(top = 8.dp, bottom = 180.dp),
		horizontalAlignment = Alignment.CenterHorizontally,
	) {
		ValueHookHeader(
			isTitleVisible = isTitleVisible,
			isSubtitleVisible = isSubtitleVisible,
			isAlternate = isAlternate,
			enterReveal = enterReveal,
		)
		Spacer(Modifier.height(20.dp))
		ValueHookHero(
			isHeroVisible = isHeroVisible,
			enterReveal = enterReveal,
			onAlarmDismiss = { view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK) },
		)
		Spacer(Modifier.height(20.dp))
		QuickWakeUpPresetCard(
			selectedPreset = selectedPreset,
			timeFormatter = timeFormatter,
			onPresetSelect = { preset ->
				view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
				onPresetSelect(preset)
			},
		)
	}
}

@Composable
private fun rememberPresetTimeFormatter(): DateTimeFormatter {
	val context = LocalContext.current
	val is24Hour = remember(context) { DateFormat.is24HourFormat(context) }
	return remember(is24Hour) {
		DateTimeFormatter.ofPattern(
			if (is24Hour) "HH:mm" else "h:mm a",
			Locale.getDefault(),
		)
	}
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun rememberHeroEnterReveal(): EnterTransition = fadeIn(motionScheme.slowEffectsSpec()) +
	slideInVertically(
		animationSpec = motionScheme.slowSpatialSpec(),
		initialOffsetY = { HERO_ENTER_OFFSET_Y },
	) +
	scaleIn(
		initialScale = 0.95f,
		animationSpec = motionScheme.slowSpatialSpec(),
	)

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun ValueHookHeader(
	isTitleVisible: Boolean,
	isSubtitleVisible: Boolean,
	isAlternate: Boolean,
	enterReveal: EnterTransition,
) {
	val slowEffects = motionScheme.slowEffectsSpec<Float>()
	val slideSpec = motionScheme.defaultEffectsSpec<IntOffset>()
	val titleTransition: AnimatedContentTransitionScope<Boolean>.() -> ContentTransform = {
		(fadeIn(slowEffects) + slideInVertically(slideSpec) { (it * 0.6).toInt() }) togetherWith
			(fadeOut(slowEffects) + slideOutVertically(slideSpec) { (-it * 0.6).toInt() })
	}
	val subtitleTransition: AnimatedContentTransitionScope<Boolean>.() -> ContentTransform = {
		(fadeIn(slowEffects) + scaleIn(initialScale = 0.98f, animationSpec = slowEffects)) togetherWith
			fadeOut(slowEffects)
	}

	AnimatedVisibility(visible = isTitleVisible, enter = enterReveal) {
		AnimatedContent(targetState = isAlternate, transitionSpec = titleTransition, label = "title_transition") { alt ->
			Text(
				text = stringResource(if (alt) R.string.onboarding_problem3_title_alternate else R.string.onboarding_problem3_title),
				textAlign = TextAlign.Center,
				style = typography.headlineLarge.copy(fontWeight = FontWeight.ExtraBold),
				color = colorScheme.onBackground,
			)
		}
	}
	Spacer(Modifier.height(8.dp))
	AnimatedVisibility(visible = isSubtitleVisible, enter = enterReveal) {
		AnimatedContent(targetState = isAlternate, transitionSpec = subtitleTransition, label = "subtitle_transition") { alt ->
			Text(
				text = stringResource(if (alt) R.string.onboarding_problem3_subtitle_alternate else R.string.onboarding_problem3_subtitle),
				textAlign = TextAlign.Center,
				style = typography.titleMedium,
				color = colorScheme.onBackground.copy(alpha = 0.65f),
				modifier = Modifier.widthIn(max = 360.dp),
			)
		}
	}
}

@Composable
private fun ValueHookHero(
	isHeroVisible: Boolean,
	enterReveal: EnterTransition,
	onAlarmDismiss: () -> Unit,
) {
	AnimatedVisibility(
		visible = isHeroVisible,
		enter = enterReveal,
		modifier = Modifier.widthIn(max = 480.dp),
	) {
		Column(
			modifier = Modifier.fillMaxWidth(),
			horizontalAlignment = Alignment.CenterHorizontally,
			verticalArrangement = Arrangement.spacedBy(12.dp),
		) {
			RepeatAlarmCard()
			RingingAlarmStack(onAlarmDismissed = { onAlarmDismiss() })
		}
	}
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun QuickWakeUpPresetCard(
	selectedPreset: WakeUpPreset,
	timeFormatter: DateTimeFormatter,
	onPresetSelect: (WakeUpPreset) -> Unit,
) {
	Surface(
		shape = shapes.extraLarge,
		color = colorScheme.surfaceContainerLow,
		modifier = Modifier
			.widthIn(max = 480.dp)
			.fillMaxWidth(),
	) {
		Column(
			modifier = Modifier
				.fillMaxWidth()
				.padding(horizontal = 16.dp, vertical = 16.dp),
			horizontalAlignment = Alignment.CenterHorizontally,
			verticalArrangement = Arrangement.spacedBy(10.dp),
		) {
			Text(
				text = stringResource(R.string.onboarding_quick_alarm_title),
				style = typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
				color = colorScheme.onSurface,
				textAlign = TextAlign.Center,
			)
			Text(
				text = stringResource(R.string.onboarding_quick_alarm_schedule),
				style = typography.bodyMedium,
				color = colorScheme.onSurfaceVariant,
				textAlign = TextAlign.Center,
			)
			FlowRow(
				modifier = Modifier.fillMaxWidth(),
				horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
				verticalArrangement = Arrangement.spacedBy(8.dp),
			) {
				WakeUpPreset.entries.forEach { preset ->
					val isSelected = preset == selectedPreset
					val label = remember(preset, timeFormatter) {
						LocalTime.of(preset.hour, preset.minute).format(timeFormatter)
					}
					FilterChip(
						selected = isSelected,
						onClick = { onPresetSelect(preset) },
						label = {
							Text(
								text = label,
								style = typography.labelLarge.copy(
									fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
								),
							)
						},
						shape = shapes.large,
						colors = FilterChipDefaults.filterChipColors(
							selectedContainerColor = colorScheme.primaryContainer,
							selectedLabelColor = colorScheme.onPrimaryContainer,
						),
					)
				}
			}
		}
	}
}
