package com.coolApps.MultipleAlarmClock.presentation.onboarding.sharedb

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.coolApps.MultipleAlarmClock.R
import com.coolApps.MultipleAlarmClock.presentation.onboarding.shared.OnboardingSlider
import com.coolApps.MultipleAlarmClock.presentation.onboarding.shared.OnboardingStepEffect

private const val SLIDE_OFFSET_DIVISOR = 4
private const val MIN_WAKE_MIN = 4 * 60
private const val MAX_WAKE_MIN = 11 * 60 + 45
private const val SNAP_MINUTES = 5
private const val MIN_WINDOW_SPAN = 10
private val INTERVAL_CHOICES = listOf(3, 5, 10)

@Composable
internal fun SetBOnboardingScaffold(
	state: SetBScaffoldState,
	footer: @Composable ColumnScope.() -> Unit,
	modifier: Modifier = Modifier,
	content: @Composable ColumnScope.(Int) -> Unit,
) {
	OnboardingStepEffect(stepKey = state.step) { state.onStepEntered(state.step) }
	BackHandler(enabled = state.isBackEnabled, onBack = state.onBack)

	Scaffold(
		modifier = modifier.fillMaxSize(),
		containerColor = MaterialTheme.colorScheme.surface,
		topBar = {
			OnboardingTopBar(progress = state.progress, isBackVisible = state.isBackEnabled, isProgressVisible = state.isProgressVisible, onBack = state.onBack, modifier = Modifier.statusBarsPadding())
		},
		bottomBar = {
			Column(
				modifier = Modifier.fillMaxWidth().navigationBarsPadding().padding(horizontal = 24.dp, vertical = 16.dp),
				horizontalAlignment = Alignment.CenterHorizontally,
			) { footer() }
		},
	) { innerPadding ->
		AnimatedContent(
			targetState = state.step,
			transitionSpec = {
				val forward = targetState >= initialState
				(slideInHorizontally { width -> if (forward) width / SLIDE_OFFSET_DIVISOR else -width / SLIDE_OFFSET_DIVISOR } + fadeIn()) togetherWith
					(slideOutHorizontally { width -> if (forward) -width / SLIDE_OFFSET_DIVISOR else width / SLIDE_OFFSET_DIVISOR } + fadeOut())
			},
			label = "setb_step_transition",
			modifier = Modifier
				.fillMaxSize()
				.padding(innerPadding),
		) { activeStep ->
			Column(
				modifier = Modifier
					.fillMaxSize()
					.verticalScroll(rememberScrollState())
					.padding(horizontal = 24.dp, vertical = 12.dp),
				verticalArrangement = Arrangement.spacedBy(16.dp),
			) {
				content(activeStep)
			}
		}
	}

	if (state.isPermissionSheetOpen) {
		NonBlockingPermissionSheet(
			variant = state.variant,
			armedLabel = state.armedLabel,
			missingSteps = state.missingPermissions,
			onRefreshPermissions = state.onRefreshPermissions,
			onPermissionResult = state.onPermissionResult,
			onDismiss = state.onDismissPermissions,
		)
	}
}

@Composable
internal fun WakeWindowRangeSlider(
	startMin: Int,
	endMin: Int,
	intervalMin: Int,
	onRangeChange: (Int, Int) -> Unit,
	modifier: Modifier = Modifier,
) {
	Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
		Text(
			text = stringResource(
				R.string.onb_sb_window_badge,
				ringCount(startMin, endMin, intervalMin),
				formatMinutes(startMin),
				formatMinutes(endMin),
			),
			style = MaterialTheme.typography.titleMedium,
			fontWeight = FontWeight.Bold,
			color = MaterialTheme.colorScheme.primary,
		)
		OnboardingSlider(
			value = startMin.toFloat(),
			valueRange = MIN_WAKE_MIN.toFloat()..(MAX_WAKE_MIN - MIN_WINDOW_SPAN).toFloat(),
			onValueChange = { raw ->
			val nextStart = ((raw.toInt() / SNAP_MINUTES) * SNAP_MINUTES)
				.coerceIn(minimumValue = MIN_WAKE_MIN, maximumValue = MAX_WAKE_MIN - MIN_WINDOW_SPAN)
			val nextEnd = endMin.coerceAtLeast(minimumValue = nextStart + MIN_WINDOW_SPAN)
			onRangeChange(nextStart, nextEnd)
		},
		)
		OnboardingSlider(
			value = endMin.toFloat(),
			valueRange = (startMin + MIN_WINDOW_SPAN).toFloat()..MAX_WAKE_MIN.toFloat(),
			onValueChange = { raw ->
			val nextEnd = ((raw.toInt() / SNAP_MINUTES) * SNAP_MINUTES)
				.coerceIn(minimumValue = startMin + MIN_WINDOW_SPAN, maximumValue = MAX_WAKE_MIN)
			onRangeChange(startMin, nextEnd)
		},
		)
	}
}

@Composable
internal fun IntervalSegmentedSelector(
	intervalMin: Int,
	onSelect: (Int) -> Unit,
	modifier: Modifier = Modifier,
) {
	SingleChoiceSegmentedButtonRow(modifier = modifier.fillMaxWidth()) {
		INTERVAL_CHOICES.forEachIndexed { idx, mins ->
			SegmentedButton(
				selected = intervalMin == mins,
				onClick = { onSelect(mins) },
				shape = SegmentedButtonDefaults.itemShape(index = idx, count = INTERVAL_CHOICES.size),
			) {
				Text(stringResource(R.string.onb_sb_every_n_min, mins))
			}
		}
	}
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun SoliDareChipStep(
	title: String,
	subtitle: String,
	chips: List<String>,
	selectedMessage: String,
	isSoliAwake: Boolean,
	onSelectMessage: (String) -> Unit,
	modifier: Modifier = Modifier,
) {
	Column(
		modifier = modifier.fillMaxWidth(),
		horizontalAlignment = Alignment.CenterHorizontally,
		verticalArrangement = Arrangement.spacedBy(14.dp),
	) {
		SoliCompanionAvatar(isAwake = isSoliAwake)
		Text(text = title, style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
		Text(text = subtitle, style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
		FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
			chips.forEach { chip ->
				FilterChip(
					selected = selectedMessage == chip,
					onClick = { onSelectMessage(chip) },
					label = { Text(chip) },
				)
			}
		}
	}
}
