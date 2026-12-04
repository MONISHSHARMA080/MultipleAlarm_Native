package com.coolApps.MultipleAlarmClock.presentation.onboarding.shared

import android.app.AlarmManager
import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.coolApps.MultipleAlarmClock.data.local.AlarmData
import com.coolApps.MultipleAlarmClock.data.local.RepeatDays
import com.coolApps.MultipleAlarmClock.di.ApplicationContext
import com.coolApps.MultipleAlarmClock.domain.repository.UserPreferencesRepository
import com.coolApps.MultipleAlarmClock.domain.usecase.StartAlarmSeriesUseCase
import com.coolApps.MultipleAlarmClock.presentation.util.Permissions.PermissionUtils
import com.coolApps.MultipleAlarmClock.util.Analytics
import com.coolApps.MultipleAlarmClock.util.Result
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.ContributesIntoMap
import dev.zacsweers.metro.Inject
import dev.zacsweers.metrox.viewmodel.ViewModelKey
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.time.ZonedDateTime

private const val MIN_HOUR = 0
private const val MAX_HOUR = 23
private const val MIN_MINUTE = 0
private const val MAX_MINUTE = 59
private const val MIN_WINDOW_MINUTES = 10
private const val MAX_WINDOW_MINUTES = 60
private const val MIN_INTERVAL_MINUTES = 1L
private const val MAX_INTERVAL_MINUTES = 10L
private const val ROLLOVER_OFFSET_MILLIS = 1L

@Inject
@ViewModelKey
@ContributesIntoMap(AppScope::class)
class OnboardingSharedViewModel(
	private val startAlarmSeriesUseCase: StartAlarmSeriesUseCase,
	private val userPreferencesRepository: UserPreferencesRepository,
	private val analytics: Analytics,
	@ApplicationContext private val context: Context,
) : ViewModel() {

	private val _uiState = MutableStateFlow(OnboardingSharedState())
	val uiState: StateFlow<OnboardingSharedState> = _uiState.asStateFlow()

	init {
		refreshPermissions()
	}

	fun onAction(action: OnboardingAction) {
		when (action) {
			is OnboardingAction.Schedule -> _uiState.update { reduceSchedule(it, action) }
			is OnboardingAction.Profile -> _uiState.update { reduceProfile(it, action) }
			is OnboardingAction.Effect -> handleEffect(action)
		}
	}

	private fun reduceSchedule(
		state: OnboardingSharedState,
		action: OnboardingAction.Schedule,
	): OnboardingSharedState = when (action) {
		is OnboardingAction.SetStartTime -> state.copy(
			startHour = action.hour.coerceIn(minimumValue = MIN_HOUR, maximumValue = MAX_HOUR),
			startMinute = action.minute.coerceIn(minimumValue = MIN_MINUTE, maximumValue = MAX_MINUTE),
		)
		is OnboardingAction.SetWindowMinutes -> state.copy(
			windowMinutes = action.minutes.coerceIn(minimumValue = MIN_WINDOW_MINUTES, maximumValue = MAX_WINDOW_MINUTES),
		)
		is OnboardingAction.SetIntervalMinutes -> state.copy(
			intervalMinutes = action.minutes.coerceIn(minimumValue = MIN_INTERVAL_MINUTES, maximumValue = MAX_INTERVAL_MINUTES),
		)
		is OnboardingAction.ToggleRepeatDay -> {
			val updated = if (action.day in state.repeatDays) {
				state.repeatDays - action.day
			} else {
				state.repeatDays + action.day
			}
			state.copy(repeatDays = updated)
		}
		is OnboardingAction.SetRepeatDays -> state.copy(repeatDays = action.days)
		is OnboardingAction.SetWakeUpMessage -> state.copy(wakeUpMessage = action.message)
		OnboardingAction.ApplyArchetypeDefaults -> {
			val archetype = state.archetype()
			state.copy(
				windowMinutes = archetype.recommendedWindowMinutes,
				intervalMinutes = archetype.recommendedIntervalMinutes,
			)
		}
	}

	private fun reduceProfile(
		state: OnboardingSharedState,
		action: OnboardingAction.Profile,
	): OnboardingSharedState = when (action) {
		is OnboardingAction.SetSnoozeScore -> state.copy(snoozeScore = action.score.coerceIn(minimumValue = 0f, maximumValue = 1f))
		is OnboardingAction.SetBrainFogScore -> state.copy(brainFogScore = action.score.coerceIn(minimumValue = 0f, maximumValue = 1f))
		is OnboardingAction.ToggleTrap -> {
			val updated = if (action.trap in state.selectedTraps) {
				state.selectedTraps - action.trap
			} else {
				state.selectedTraps + action.trap
			}
			state.copy(
				selectedTraps = updated,
				primaryTrap = updated.firstOrNull() ?: state.primaryTrap,
			)
		}
		is OnboardingAction.SelectPrimaryTrap -> state.copy(
			primaryTrap = action.trap,
			selectedTraps = setOf(action.trap),
		)
		is OnboardingAction.SetMascotTone -> state.copy(mascotTone = action.tone)
		is OnboardingAction.SetManualAlarmCount -> state.copy(manualAlarmCountLabel = action.label)
		is OnboardingAction.SetSoundVibe -> state.copy(selectedSoundVibeIndex = action.index)
		is OnboardingAction.SetRandomizeSounds -> state.copy(isRandomizeSounds = action.isEnabled)
	}

	private fun handleEffect(action: OnboardingAction.Effect) {
		when (action) {
			OnboardingAction.RefreshPermissions -> refreshPermissions()
			is OnboardingAction.TrackStepViewed -> analytics.captureEvent(
				event = "onboarding_step_viewed",
				properties = mapOf(
					"flow_id" to action.flowId,
					"step_name" to action.stepName,
					"step_index" to action.stepIndex,
				),
			)
			OnboardingAction.SaveAlarm -> saveAlarm()
			OnboardingAction.FinishOnboarding -> finishOnboarding()
		}
	}

	private fun refreshPermissions() {
		val alarmManager = context.getSystemService(AlarmManager::class.java)
		_uiState.update { state ->
			state.copy(
				hasNotificationPermission = PermissionUtils.isPostNotificationsGranted(context),
				hasFullScreenIntentPermission = PermissionUtils.isFullScreenIntentGranted(context),
				hasExactAlarmPermission = alarmManager?.canScheduleExactAlarms() == true,
			)
		}
	}

	private fun saveAlarm() {
		val current = _uiState.value
		if (current.isSavingAlarm || current.isAlarmSaved) return
		_uiState.update { it.copy(isSavingAlarm = true) }
		viewModelScope.launch {
			val now = System.currentTimeMillis()
			val alarm = buildRolledAlarmData(current, now)
			val result = startAlarmSeriesUseCase(alarm = alarm, nowEpochMillis = now)
			val isSuccess = result is Result.Success
			if (isSuccess) {
				analytics.captureEvent(
					event = "new_alarm_set",
					properties = mapOf(
						"source" to "onboarding",
						"window_minutes" to current.windowMinutes,
						"interval_minutes" to current.intervalMinutes,
						"alarm_count" to current.alarmCount(),
						"repeat_day_count" to current.repeatDays.size,
						"archetype" to current.archetype().name,
					),
				)
			}
			_uiState.update { state ->
				state.copy(
					isSavingAlarm = false,
					isAlarmSaved = isSuccess,
				)
			}
		}
	}

	private fun buildRolledAlarmData(state: OnboardingSharedState, now: Long): AlarmData {
		val zone = ZoneId.systemDefault()
		val startZdt = ZonedDateTime.of(
			LocalDate.now(zone),
			LocalTime.of(state.startHour, state.startMinute),
			zone,
		)
		val endZdt = startZdt.plusMinutes(state.windowMinutes.toLong())
		val rawAlarm = AlarmData(
			startTime = startZdt.toInstant().toEpochMilli(),
			endTime = endZdt.toInstant().toEpochMilli(),
			message = state.wakeUpMessage.ifBlank { context.getString(state.archetype().defaultMantraRes) },
			frequencyInMin = state.intervalMinutes,
			sound = null,
			isReadyToUse = true,
			repeatDays = RepeatDays.of(state.repeatDays),
		)
		val rolled = rawAlarm.rollOverIfTimeIntervalPassed(now)
		return if (rolled.getNextAlarmTriggerTime(now) == null) {
			rolled.rollOverIfTimeIntervalPassed(rolled.endTime + ROLLOVER_OFFSET_MILLIS)
		} else {
			rolled
		}
	}

	private fun finishOnboarding() {
		viewModelScope.launch {
			userPreferencesRepository.markOnboardingFinished(System.currentTimeMillis())
			val state = _uiState.value
			analytics.captureEvent(
				event = "onboarding_finished",
				properties = mapOf(
					"alarm_saved" to state.isAlarmSaved,
					"archetype" to state.archetype().name,
					"mascot_tone" to state.mascotTone.name,
				),
			)
			_uiState.update { it.copy(isOnboardingFinished = true) }
		}
	}
}
