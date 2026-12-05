package com.coolApps.MultipleAlarmClock.data.local

import androidx.room3.ColumnInfo
import androidx.room3.Entity
import androidx.room3.Index
import androidx.room3.PrimaryKey
import com.coolApps.MultipleAlarmClock.R
import com.coolApps.MultipleAlarmClock.util.UiText
import kotlinx.serialization.Serializable
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit
import java.util.Locale

private const val MIN_FREQUENCY_MIN = 1L
private const val MAX_FREQUENCY_MIN = 700L
private const val MIN_RING_DURATION_MIN = 1L
private const val MAX_RING_DURATION_MIN = 30L

@Serializable
@Entity(indices = [Index(value = ["startTime", "endTime"])])
data class AlarmData(
	@PrimaryKey(autoGenerate = true) val id: Int = 0,
	@ColumnInfo(name = "startTime") val startTime: Long,
	@ColumnInfo(name = "endTime") val endTime: Long,
	@ColumnInfo(name = "message") val message: String,
	@ColumnInfo(name = "freq_used_to_skip_start_alarm") val frequencyInMin: Long,
	val sound: String?,
	@ColumnInfo(name = "is_ready_to_use") val isReadyToUse: Boolean,
	@ColumnInfo(name = "repeat_days", defaultValue = "NULL") val repeatDays: RepeatDays? = null,
	@ColumnInfo(name = "alarm_volume", defaultValue = "NULL") val alarmVolume: Float? = null,
	@ColumnInfo(name = "ring_duration_in_min", defaultValue = "2") val ringDurationInMin: Long = 2,
) {
	/**
	 * SQLite on API 33 cannot drop columns, so the retired max-volume column stays mapped for
	 * Room's schema check. Nothing reads or writes it.
	 */
	@ColumnInfo(name = "is_force_loud_volume", defaultValue = "0")
	var legacyForceLoudVolume: Boolean = false

	override fun toString(): String {
		return "AlarmData: startTime:${getDateTimeFormatted(startTime)}, endTime:${getDateTimeFormatted(endTime)}, message:$message freqGottenAfterCallback:$frequencyInMin ringDurationInMin:$ringDurationInMin alarmSoundUri:$sound repeatDays:$repeatDays, id:$id, isREadyToUse:$isReadyToUse, alarmVolume:$alarmVolume"
	}

	fun rollOverIfTimeIntervalPassed(
		nowEpochMillis: Long = System.currentTimeMillis(),
	): AlarmData {
		if (startTime >= endTime || frequencyInMin <= 0) return this

		val zone = ZoneId.systemDefault()
		val originalStart = Instant.ofEpochMilli(startTime).atZone(zone)
		val originalEnd = Instant.ofEpochMilli(endTime).atZone(zone)
		val startLocalTime = originalStart.toLocalTime()
		val endLocalTime = originalEnd.toLocalTime()
		val daySpan = ChronoUnit.DAYS.between(originalStart.toLocalDate(), originalEnd.toLocalDate())
		val nowDate = Instant.ofEpochMilli(nowEpochMillis).atZone(zone).toLocalDate()

		var candidateDate = maxOf(a = originalStart.toLocalDate(), b = nowDate.minusDays(1))
		var candidate = atWallClockDate(candidateDate, startLocalTime, endLocalTime, daySpan, zone)
		var attempts = 0
		while (candidate.getNextAlarmTriggerTime(nowEpochMillis) == null && attempts < MAX_ROLLOVER_DAYS) {
			candidateDate = candidateDate.plusDays(1)
			candidate = atWallClockDate(candidateDate, startLocalTime, endLocalTime, daySpan, zone)
			attempts++
		}

		repeatDays?.let { days ->
			val nextValid = days.nextRepeatDate(candidateDate) ?: candidateDate
			if (nextValid != candidateDate) {
				candidate = atWallClockDate(nextValid, startLocalTime, endLocalTime, daySpan, zone)
			}
		}

		return candidate
	}

	fun alarmTimeSequence(): Sequence<Long> = sequence {
		if (frequencyInMin <= 0) return@sequence
		var current = startTime
		val stepMillis = getFreqInMillisecond()
		while (current <= endTime) {
			yield(current)
			current += stepMillis
		}
	}

	fun getNextAlarmTriggerTime(nowEpochMillis: Long = System.currentTimeMillis()): Long? {
		return alarmTimeSequence().firstOrNull { it > nowEpochMillis }
	}

	fun getFreqInMillisecond(): Long {
		return this.frequencyInMin * MILLIS_PER_MINUTE
	}

	companion object {
		private const val MILLIS_PER_MINUTE = 60_000L
		private const val MAX_ROLLOVER_DAYS = 7
	}
}

private fun AlarmData.atWallClockDate(
	date: LocalDate,
	startLocalTime: LocalTime,
	endLocalTime: LocalTime,
	daySpan: Long,
	zone: ZoneId,
): AlarmData {
	val candidateStart = ZonedDateTime.of(date, startLocalTime, zone).toInstant().toEpochMilli()
	val candidateEnd = ZonedDateTime.of(date.plusDays(daySpan), endLocalTime, zone).toInstant().toEpochMilli()
	return copy(startTime = candidateStart, endTime = candidateEnd)
}

fun AlarmData.validate(nowEpochMillis: Long = System.currentTimeMillis()): AlarmDataValidationResult {
	if (startTime >= endTime) {
		return AlarmDataValidationResult.TimeIntervalError(
			errorMessage = "StartTime:${formatTimeForUserDisplay(startTime)} must be less than endTime:${formatTimeForUserDisplay(endTime)}.",
			errorMessageToDisplayToUser = UiText.StringResource(
				resId = R.string.alarm_error_fix_alarm_time,
				args = arrayOf(formatTimeForUserDisplay(startTime)),
			),
		)
	}
	if (frequencyInMin !in MIN_FREQUENCY_MIN..MAX_FREQUENCY_MIN) {
		return AlarmDataValidationResult.Frequency("Expected a value between 1 to 700 minutes, but Got $frequencyInMin")
	}
	if (ringDurationInMin !in MIN_RING_DURATION_MIN..MAX_RING_DURATION_MIN) {
		return AlarmDataValidationResult.RingDuration("Expected a value between 1 to 30 minutes, but Got $ringDurationInMin")
	}

	val zone = ZoneId.systemDefault()
	val startDate = Instant.ofEpochMilli(startTime).atZone(zone).toLocalDate()
	val endDate = Instant.ofEpochMilli(endTime).atZone(zone).toLocalDate()

	if (startDate != endDate) {
		return AlarmDataValidationResult.DifferentDate("StartTime:${timeFormatted(startTime)} and endTime:${timeFormatted(endTime)} must have same date")
	}
	if (endTime < nowEpochMillis) {
		return AlarmDataValidationResult.IntervalNotInFuture("StartTime:${timeFormatted(startTime)} should be in future ahead of now:${timeFormatted(nowEpochMillis)}.")
	}
	if (repeatDays != null && !repeatDays.isSet(startDate.dayOfWeek)) {
		return AlarmDataValidationResult.WeekdayMismatch("Start date weekday (${startDate.dayOfWeek}) is not in configured repeatDays ($repeatDays)")
	}

	return AlarmDataValidationResult.Success
}

private fun getDateTimeFormatted(time: Long): String {
	val formatter = DateTimeFormatter.ofPattern("hh:mm a dd/MM/yyyy", Locale.getDefault())
	return Instant.ofEpochMilli(time).atZone(ZoneId.systemDefault()).format(formatter)
}

private fun formatTimeForUserDisplay(time: Long): String {
	val formatter = DateTimeFormatter.ofPattern("h:mm:ss a", Locale.getDefault())
	return Instant.ofEpochMilli(time).atZone(ZoneId.systemDefault()).format(formatter)
}

private fun timeFormatted(time: Long): String {
	val formatter = DateTimeFormatter.ofPattern("h:mm:ss a yyyy-MM-dd", Locale.getDefault())
	return Instant.ofEpochMilli(time).atZone(ZoneId.systemDefault()).format(formatter)
}

/**[IntervalNotInFuture]-increment the date to fix that*/
sealed class AlarmDataValidationResult(
	private val errorMessage: String? = null,
) {
	data object Success : AlarmDataValidationResult()

	/** startTime must be less than end time*/
	data class TimeIntervalError(
		val errorMessage: String,
		val errorMessageToDisplayToUser: UiText.StringResource,
	) : AlarmDataValidationResult(errorMessage)

	data class IntervalNotInFuture(val errorMessage: String) : AlarmDataValidationResult(errorMessage)
	data class DifferentDate(val errorMessage: String) : AlarmDataValidationResult(errorMessage)
	data class Frequency(val errorMessage: String) : AlarmDataValidationResult(errorMessage)
	data class RingDuration(val errorMessage: String) : AlarmDataValidationResult(errorMessage)
	data class WeekdayMismatch(val errorMessage: String) : AlarmDataValidationResult(errorMessage)

	override fun toString(): String {
		val err = if (errorMessage.isNullOrEmpty()) "" else "ErrorMessage: $errorMessage"
		val className = when (this) {
			Success -> "Success"
			is TimeIntervalError -> "TimeIntervalError"
			is IntervalNotInFuture -> "IntervalNotInFuture"
			is DifferentDate -> "DifferentDate"
			is Frequency -> "Frequency"
			is RingDuration -> "RingDuration"
			is WeekdayMismatch -> "WeekdayMismatch"
		}
		return "$className, $err "
	}

	fun isFailure(): Boolean {
		return this !is Success
	}

	fun errorMessage(): String {
		return when (this) {
			Success -> ""
			is TimeIntervalError -> this.errorMessage
			is IntervalNotInFuture -> this.errorMessage
			is DifferentDate -> this.errorMessage
			is Frequency -> this.errorMessage
			is RingDuration -> this.errorMessage
			is WeekdayMismatch -> this.errorMessage
		}
	}
}
