package com.coolApps.MultipleAlarmClock.presentation.onboarding.shared

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalLocale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.coolApps.MultipleAlarmClock.R
import java.time.DayOfWeek
import java.time.format.TextStyle

private val EVERY_DAY_SET: Set<DayOfWeek> = DayOfWeek.entries.toSet()

@Composable
fun WeeklyRepeatSection(
	selectedDays: Set<DayOfWeek>,
	onToggleDay: (DayOfWeek) -> Unit,
	onSelectPreset: (Set<DayOfWeek>) -> Unit,
	modifier: Modifier = Modifier,
) {
	Column(
		modifier = modifier.fillMaxWidth(),
		verticalArrangement = Arrangement.spacedBy(10.dp),
	) {
		Text(
			text = stringResource(R.string.onb_a_repeat_label),
			style = MaterialTheme.typography.labelLarge,
			color = MaterialTheme.colorScheme.onSurfaceVariant,
		)
		RepeatPresetRow(
			selectedDays = selectedDays,
			onSelectPreset = onSelectPreset,
		)
		DayPillsRow(
			selectedDays = selectedDays,
			onToggleDay = onToggleDay,
		)
	}
}

@Composable
private fun RepeatPresetRow(
	selectedDays: Set<DayOfWeek>,
	onSelectPreset: (Set<DayOfWeek>) -> Unit,
) {
	Row(
		modifier = Modifier.fillMaxWidth(),
		horizontalArrangement = Arrangement.spacedBy(8.dp),
	) {
		FilterChip(
			selected = selectedDays == DEFAULT_WEEKDAY_REPEAT,
			onClick = { onSelectPreset(DEFAULT_WEEKDAY_REPEAT) },
			label = { Text(text = stringResource(R.string.onb_a_repeat_weekdays)) },
		)
		FilterChip(
			selected = selectedDays == EVERY_DAY_SET,
			onClick = { onSelectPreset(EVERY_DAY_SET) },
			label = { Text(text = stringResource(R.string.onb_a_repeat_everyday)) },
		)
		FilterChip(
			selected = selectedDays.isEmpty(),
			onClick = { onSelectPreset(emptySet()) },
			label = { Text(text = stringResource(R.string.onb_a_repeat_once)) },
		)
	}
}

@Composable
private fun DayPillsRow(
	selectedDays: Set<DayOfWeek>,
	onToggleDay: (DayOfWeek) -> Unit,
) {
	val locale = LocalLocale.current.platformLocale
	Row(
		modifier = Modifier.fillMaxWidth(),
		horizontalArrangement = Arrangement.SpaceBetween,
	) {
		DayOfWeek.entries.forEach { day ->
			val isSelected = day in selectedDays
			DayPill(
				label = day.getDisplayName(TextStyle.NARROW, locale),
				isSelected = isSelected,
				onClick = { onToggleDay(day) },
			)
		}
	}
}

@Composable
private fun DayPill(
	label: String,
	isSelected: Boolean,
	onClick: () -> Unit,
) {
	val containerColor = if (isSelected) {
		MaterialTheme.colorScheme.primary
	} else {
		MaterialTheme.colorScheme.surfaceContainerHighest
	}
	val contentColor = if (isSelected) {
		MaterialTheme.colorScheme.onPrimary
	} else {
		MaterialTheme.colorScheme.onSurfaceVariant
	}
	Surface(
		onClick = onClick,
		shape = CircleShape,
		color = containerColor,
		modifier = Modifier.size(38.dp),
	) {
		Box(contentAlignment = Alignment.Center) {
			Text(
				text = label,
				style = MaterialTheme.typography.labelMedium,
				color = contentColor,
			)
		}
	}
}
