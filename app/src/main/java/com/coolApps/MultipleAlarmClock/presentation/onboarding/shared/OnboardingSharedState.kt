package com.coolApps.MultipleAlarmClock.presentation.onboarding.shared

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.ui.res.stringResource
import com.coolApps.MultipleAlarmClock.R
import java.time.DayOfWeek
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.util.Locale

internal val DEFAULT_WEEKDAYS: Set<DayOfWeek> = setOf(
	DayOfWeek.MONDAY,
	DayOfWeek.TUESDAY,
	DayOfWeek.WEDNESDAY,
	DayOfWeek.THURSDAY,
	DayOfWeek.FRIDAY,
)

private val TIME_FORMATTER: DateTimeFormatter = DateTimeFormatter.ofPattern("h:mm a", Locale.US)
private const val MIN_HOUR = 0
private const val MAX_HOUR = 23
private const val MIN_MINUTE = 0
private const val MAX_MINUTE = 59
private const val DEFAULT_START_HOUR = 6
private const val DEFAULT_START_MINUTE = 30
private const val DEFAULT_WINDOW_MINUTES = 30
private const val DEFAULT_INTERVAL_MINUTES = 3L
private const val DEFAULT_SCORE = 0.6f
private const val HIGH_SCORE_THRESHOLD = 0.65f
private const val MID_SCORE_THRESHOLD = 0.5f

@Immutable
data class OnboardingSharedState(
	val startHour: Int = DEFAULT_START_HOUR,
	val startMinute: Int = DEFAULT_START_MINUTE,
	val windowMinutes: Int = DEFAULT_WINDOW_MINUTES,
	val intervalMinutes: Long = DEFAULT_INTERVAL_MINUTES,
	val repeatDays: Set<DayOfWeek> = DEFAULT_WEEKDAYS,
	val wakeUpMessage: String = "",
	val snoozeScore: Float = DEFAULT_SCORE,
	val brainFogScore: Float = DEFAULT_SCORE,
	val selectedTraps: Set<MorningTrap> = setOf(MorningTrap.AUTO_PILOT_SNOOZE),
	val primaryTrap: MorningTrap = MorningTrap.AUTO_PILOT_SNOOZE,
	val mascotTone: MascotTone = MascotTone.COACH,
	val manualAlarmCountLabel: String = "",
	val isNotificationGranted: Boolean = false,
	val isFullScreenGranted: Boolean = false,
	val isExactAlarmGranted: Boolean = false,
	val isSavingAlarm: Boolean = false,
	val isAlarmSaved: Boolean = false,
	val isOnboardingFinished: Boolean = false,
)

fun OnboardingSharedState.resolvedArchetype(): SleeperArchetype = when {
	primaryTrap == MorningTrap.SLEEP_THROUGH || brainFogScore >= HIGH_SCORE_THRESHOLD -> SleeperArchetype.DEEP_SEA_DIVER
	primaryTrap == MorningTrap.ADHD_TIME_BLINDNESS -> SleeperArchetype.TIME_BLIND_SPRINTER
	primaryTrap == MorningTrap.GENTLE_RAMP -> SleeperArchetype.GENTLE_RISER
	snoozeScore >= MID_SCORE_THRESHOLD -> SleeperArchetype.SNOOZE_NEGOTIATOR
	else -> SleeperArchetype.GENTLE_RISER
}

fun OnboardingSharedState.alarmCount(): Int {
	val step = intervalMinutes.toInt().coerceAtLeast(1)
	return (windowMinutes / step) + 1
}

fun OnboardingSharedState.formattedStartTime(): String = LocalTime.of(
	startHour.coerceIn(minimumValue = MIN_HOUR, maximumValue = MAX_HOUR),
	startMinute.coerceIn(minimumValue = MIN_MINUTE, maximumValue = MAX_MINUTE),
).format(TIME_FORMATTER)

fun OnboardingSharedState.formattedEndTime(): String = LocalTime.of(
	startHour.coerceIn(minimumValue = MIN_HOUR, maximumValue = MAX_HOUR),
	startMinute.coerceIn(minimumValue = MIN_MINUTE, maximumValue = MAX_MINUTE),
).plusMinutes(windowMinutes.toLong()).format(TIME_FORMATTER)

@Composable
fun OnboardingSharedState.scheduleSummary(): String {
	val dayLabel = when {
		repeatDays.size == DayOfWeek.entries.size -> stringResource(R.string.onb_every_day)
		repeatDays == DEFAULT_WEEKDAYS -> stringResource(R.string.onb_mon_fri)
		repeatDays.isEmpty() -> stringResource(R.string.onb_once)
		else -> stringResource(R.string.onb_days_per_week, repeatDays.size)
	}
	return stringResource(
		R.string.onb_schedule_summary,
		formattedStartTime(),
		formattedEndTime(),
		intervalMinutes,
		dayLabel,
	)
}
