package com.coolApps.MultipleAlarmClock.presentation.onboarding.expressive

import androidx.annotation.StringRes
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.coolApps.MultipleAlarmClock.R
import java.time.DayOfWeek

private val CHIP_SIZE = 42.dp
private val CIRCLE_CORNER = 21.dp
private val SQUIRCLE_CORNER = 12.dp

@Composable
fun ExpressiveWeekdayChips(
	selectedDays: Set<DayOfWeek>,
	onToggleDay: (DayOfWeek) -> Unit,
	modifier: Modifier = Modifier,
) {
	Row(
		modifier = modifier.fillMaxWidth(),
		horizontalArrangement = Arrangement.SpaceBetween,
		verticalAlignment = Alignment.CenterVertically,
	) {
		DayOfWeek.entries.forEach { day ->
			WeekdayChipItem(
				day = day,
				isSelected = day in selectedDays,
				onClick = { onToggleDay(day) },
			)
		}
	}
}

@Composable
private fun WeekdayChipItem(
	day: DayOfWeek,
	isSelected: Boolean,
	onClick: () -> Unit,
	modifier: Modifier = Modifier,
) {
	val haptics = LocalHapticFeedback.current
	val corner by animateDpAsState(
		targetValue = if (isSelected) SQUIRCLE_CORNER else CIRCLE_CORNER,
		animationSpec = spring(
			dampingRatio = Spring.DampingRatioMediumBouncy,
			stiffness = Spring.StiffnessMedium,
		),
		label = "weekdayChipCorner",
	)
	val containerColor by animateColorAsState(
		targetValue = if (isSelected) {
			MaterialTheme.colorScheme.primary
		} else {
			MaterialTheme.colorScheme.surfaceContainerHigh
		},
		label = "weekdayChipBg",
	)
	val contentColor by animateColorAsState(
		targetValue = if (isSelected) {
			MaterialTheme.colorScheme.onPrimary
		} else {
			MaterialTheme.colorScheme.onSurfaceVariant
		},
		label = "weekdayChipFg",
	)

	Surface(
		onClick = {
			haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
			onClick()
		},
		modifier = modifier.size(CHIP_SIZE),
		shape = RoundedCornerShape(corner),
		color = containerColor,
		contentColor = contentColor,
		border = if (isSelected) null else BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
	) {
		Box(contentAlignment = Alignment.Center) {
			Text(
				text = stringResource(dayLabelRes(day)),
				style = MaterialTheme.typography.titleSmall,
			)
		}
	}
}

@StringRes
private fun dayLabelRes(day: DayOfWeek): Int = when (day) {
	DayOfWeek.MONDAY -> R.string.onb_b_weekday_mon
	DayOfWeek.TUESDAY -> R.string.onb_b_weekday_tue
	DayOfWeek.WEDNESDAY -> R.string.onb_b_weekday_wed
	DayOfWeek.THURSDAY -> R.string.onb_b_weekday_thu
	DayOfWeek.FRIDAY -> R.string.onb_b_weekday_fri
	DayOfWeek.SATURDAY -> R.string.onb_b_weekday_sat
	DayOfWeek.SUNDAY -> R.string.onb_b_weekday_sun
}
