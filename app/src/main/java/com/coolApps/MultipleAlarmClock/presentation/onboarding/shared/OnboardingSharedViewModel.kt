package com.coolApps.MultipleAlarmClock.presentation.onboarding.shared

import android.app.AlarmManager
import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.coolApps.MultipleAlarmClock.R
import com.coolApps.MultipleAlarmClock.data.local.AlarmData
import com.coolApps.MultipleAlarmClock.data.local.RepeatDays
import com.coolApps.MultipleAlarmClock.di.ApplicationContext
import com.coolApps.MultipleAlarmClock.domain.repository.UserPreferencesRepository
import com.coolApps.MultipleAlarmClock.domain.usecase.StartAlarmSeriesUseCase
import com.coolApps.MultipleAlarmClock.presentation.util.Permissions.PermissionUtils
import com.coolApps.MultipleAlarmClock.util.Analytics
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.ContributesIntoMap
import dev.zacsweers.metro.Inject
import dev.zacsweers.metrox.viewmodel.ViewModelKey
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId

private const val MINUTES_PER_HOUR = 60
private const val MAX_END_MINUTE = 23 * MINUTES_PER_HOUR + 59
private const val PARAM_VARIANT = "variant"

@Inject
@ViewModelKey
@ContributesIntoMap(AppScope::class)
class OnboardingSharedViewModel(
	private val analytics: Analytics,
	private val userPreferencesRepository: UserPreferencesRepository,
	private val startAlarmSeries: StartAlarmSeriesUseCase,
	@ApplicationContext private val context: Context,
) : ViewModel() {

	private val _uiState = MutableStateFlow(OnboardingSharedState())
	val uiState: StateFlow<OnboardingSharedState> = _uiState.asStateFlow()

	init {
		refreshPermissions()
	}

	fun onAction(action: OnboardingAction) {
		when (action) {
			OnboardingAction.RefreshPermissions -> refreshPermissions()
			is OnboardingAction.SaveAlarm -> saveAlarm(action.variantTag)
			is OnboardingAction.MarkFinished -> markFinished(action.variantTag)
			is OnboardingAction.TrackStep -> analytics.captureEvent(
				"onboarding_step_viewed",
				mapOf(PARAM_VARIANT to action.variantTag, "step" to action.stepName),
			)
			else -> _uiState.update { state -> reduceOnboardingState(state, action) }
		}
	}

	private fun refreshPermissions() {
		val alarmManager = context.getSystemService(AlarmManager::class.java)
		_uiState.update { state ->
			state.copy(
				isNotificationGranted = PermissionUtils.isPostNotificationsGranted(context),
				isFullScreenGranted = PermissionUtils.isFullScreenIntentGranted(context),
				isExactAlarmGranted = alarmManager?.canScheduleExactAlarms() == true,
			)
		}
	}

	private fun saveAlarm(variantTag: String) {
		if (_uiState.value.isSavingAlarm || _uiState.value.isAlarmSaved) return
		_uiState.update { it.copy(isSavingAlarm = true) }
		viewModelScope.launch {
			val alarm = buildAlarmData(_uiState.value)
			val isSuccess = startAlarmSeries(alarm).isOk()
			_uiState.update { it.copy(isSavingAlarm = false, isAlarmSaved = isSuccess) }
			if (isSuccess) {
				analytics.captureEvent(
					"new_alarm_set",
					mapOf(
						"source" to "onboarding",
						PARAM_VARIANT to variantTag,
						"has_repeat_days" to _uiState.value.repeatDays.isNotEmpty(),
						"interval_min" to _uiState.value.intervalMinutes,
					),
				)
			}
		}
	}

	private fun markFinished(variantTag: String) {
		if (_uiState.value.isOnboardingFinished) return
		_uiState.update { it.copy(isOnboardingFinished = true) }
		analytics.captureEvent(
			"onboarding_finished",
			mapOf(
				PARAM_VARIANT to variantTag,
				"alarm_created" to _uiState.value.isAlarmSaved,
				"has_repeat_days" to _uiState.value.repeatDays.isNotEmpty(),
			),
		)
		viewModelScope.launch {
			userPreferencesRepository.markOnboardingFinished(System.currentTimeMillis())
		}
	}

	private fun buildAlarmData(state: OnboardingSharedState): AlarmData {
		val minSpan = state.intervalMinutes.toInt().coerceAtLeast(1)
		val startMin = (state.startHour * MINUTES_PER_HOUR + state.startMinute).coerceAtMost(MAX_END_MINUTE - minSpan)
		val endMin = (startMin + state.windowMinutes).coerceAtMost(MAX_END_MINUTE)
		val zone = ZoneId.systemDefault()
		val today = LocalDate.now(zone)
		val startMs = today.atTime(LocalTime.of(startMin / MINUTES_PER_HOUR, startMin % MINUTES_PER_HOUR))
			.atZone(zone).toInstant().toEpochMilli()
		val endMs = today.atTime(LocalTime.of(endMin / MINUTES_PER_HOUR, endMin % MINUTES_PER_HOUR))
			.atZone(zone).toInstant().toEpochMilli()
		val defaultMessage = context.getString(R.string.onb_default_wake_message)
		val rolled = AlarmData(
			startTime = startMs,
			endTime = endMs,
			message = state.wakeUpMessage.ifBlank { defaultMessage },
			frequencyInMin = state.intervalMinutes,
			sound = null,
			isReadyToUse = true,
			repeatDays = RepeatDays.of(state.repeatDays),
		).rollOverIfTimeIntervalPassed()
		if (rolled.getNextAlarmTriggerTime() != null) return rolled
		val nextStart = Instant.ofEpochMilli(rolled.startTime).atZone(zone).plusDays(1L).toInstant().toEpochMilli()
		val nextEnd = Instant.ofEpochMilli(rolled.endTime).atZone(zone).plusDays(1L).toInstant().toEpochMilli()
		return rolled.copy(startTime = nextStart, endTime = nextEnd)
	}
}
