package com.coolApps.MultipleAlarmClock.presentation.onboarding.common

import android.text.format.DateFormat
import android.view.HapticFeedbackConstants
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import com.coolApps.MultipleAlarmClock.presentation.picker.TimePicker

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun InlineWakeTimePicker(
	initialHour: Int,
	initialMinute: Int,
	onTimeChange: (hour: Int, minute: Int) -> Unit,
	modifier: Modifier = Modifier,
) {
	val context = LocalContext.current
	val view = LocalView.current
	val is24Hour = remember(context) { DateFormat.is24HourFormat(context) }
	val pickerState = rememberTimePickerState(
		initialHour = initialHour,
		initialMinute = initialMinute,
		is24Hour = is24Hour,
	)
	val latestOnTimeChange by rememberUpdatedState(onTimeChange)
	var hasInitialized by remember { mutableStateOf(false) }

	DisposableEffect(key1 = pickerState.hour, key2 = pickerState.minute) {
		if (hasInitialized) {
			view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
		} else {
			hasInitialized = true
		}
		latestOnTimeChange(pickerState.hour, pickerState.minute)
		onDispose {}
	}

	Surface(
		modifier = modifier.fillMaxWidth(),
		shape = RoundedCornerShape(28.dp),
		color = MaterialTheme.colorScheme.surfaceContainerLow,
	) {
		Box(
			modifier = Modifier
				.fillMaxWidth()
				.padding(horizontal = 12.dp, vertical = 18.dp),
			contentAlignment = Alignment.Center,
		) {
			TimePicker(state = pickerState)
		}
	}
}
