package com.coolApps.MultipleAlarmClock.presentation.picker

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SelectableDates
import androidx.compose.material3.Text
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.coolApps.MultipleAlarmClock.R
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun DatePickerModal(
	onDateSelect: (LocalDate?) -> Unit,
	onDismiss: () -> Unit,
	modifier: Modifier = Modifier,
) {
	val datePickerState = rememberDatePickerState(
		selectableDates = object : SelectableDates {
			override fun isSelectableDate(utcTimeMillis: Long): Boolean {
				val todayUtcMillis = LocalDate.now()
					.atStartOfDay(ZoneOffset.UTC)
					.toInstant()
					.toEpochMilli()
				return utcTimeMillis >= todayUtcMillis
			}
		}
	)
	val confirmInteraction = remember { MutableInteractionSource() }
	val isConfirmPressed by confirmInteraction.collectIsPressedAsState()
	val confirmCorner by animateDpAsState(
		targetValue = if (isConfirmPressed) 12.dp else 20.dp,
		animationSpec = MaterialTheme.motionScheme.fastSpatialSpec(),
		label = "date_confirm_corner"
	)

	val dismissInteraction = remember { MutableInteractionSource() }
	val isDismissPressed by dismissInteraction.collectIsPressedAsState()
	val dismissCorner by animateDpAsState(
		targetValue = if (isDismissPressed) 12.dp else 20.dp,
		animationSpec = MaterialTheme.motionScheme.fastSpatialSpec(),
		label = "date_dismiss_corner"
	)

	DatePickerDialog(
		onDismissRequest = onDismiss,
		modifier = modifier,
		shape = RoundedCornerShape(32.dp),
		confirmButton = {
			Button(
				onClick = {
					val selectedDate = datePickerState.selectedDateMillis?.let { date ->
						Instant.ofEpochMilli(date).atZone(ZoneOffset.UTC).toLocalDate()
					}
					onDateSelect(selectedDate)
					onDismiss()
				},
				interactionSource = confirmInteraction,
				shape = RoundedCornerShape(confirmCorner)
			) {
				Text(
					text = stringResource(R.string.alarm_picker_ok),
					style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.ExtraBold)
				)
			}
		},
		dismissButton = {
			FilledTonalButton(
				onClick = onDismiss,
				interactionSource = dismissInteraction,
				shape = RoundedCornerShape(dismissCorner)
			) {
				Text(
					text = stringResource(R.string.alarm_picker_cancel),
					style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold)
				)
			}
		}
	) {
		DatePicker(state = datePickerState)
	}
}
