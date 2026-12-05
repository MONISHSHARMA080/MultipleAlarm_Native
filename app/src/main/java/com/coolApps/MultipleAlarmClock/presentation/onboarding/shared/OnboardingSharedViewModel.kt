package com.coolApps.MultipleAlarmClock.presentation.onboarding.shared

import android.app.AlarmManager
import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.coolApps.MultipleAlarmClock.data.local.AlarmData
import com.coolApps.MultipleAlarmClock.di.ApplicationContext
import com.coolApps.MultipleAlarmClock.domain.repository.UserPreferencesRepository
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

private const val MAX_HOUR = 23
private const val MAX_MINUTE = 59
private const val MIN_WINDOW_MINUTES = 10
private const val MAX_WINDOW_MINUTES = 60
private const val MIN_INTERVAL_MINUTES = 1L
private const val MAX_INTERVAL_MINUTES = 10L
private const val BUCKET_LIGHT = 0
private const val BUCKET_MEDIUM = 1
private const val BUCKET_HEAVY = 2
private const val WINDOW_LIGHT = 20
private const val WINDOW_MEDIUM = 25
private const val WINDOW_HEAVY = 30
private const val WINDOW_EXTREME = 30
private const val INTERVAL_LIGHT = 10L
private const val INTERVAL_STANDARD = 5L
private const val INTERVAL_RAPID = 3L
private const val INTERVAL_EXTREME = 2L

@Inject
@ViewModelKey
@ContributesIntoMap(AppScope::class)
class OnboardingSharedViewModel(
	@ApplicationContext private val context: Context,
	private val userPreferencesRepository: UserPreferencesRepository,
	private val analytics: Analytics,
) : ViewModel() {

	private val _uiState = MutableStateFlow(OnboardingSharedState())
	val uiState: StateFlow<OnboardingSharedState> = _uiState.asStateFlow()

	init {
		refreshPermissions()
	}

	fun onAction(action: OnboardingAction) {
		when (action) {
			is OnboardingAction.SetStartTime -> _uiState.update { current ->
				current.copy(
					startHour = action.hour.coerceIn(minimumValue = 0, maximumValue = MAX_HOUR),
					startMinute = action.minute.coerceIn(minimumValue = 0, maximumValue = MAX_MINUTE),
				)
			}
			is OnboardingAction.SetWindowMinutes -> _uiState.update { current ->
				current.copy(
					windowMinutes = action.minutes.coerceIn(
						minimumValue = MIN_WINDOW_MINUTES,
						maximumValue = MAX_WINDOW_MINUTES,
					),
				)
			}
			is OnboardingAction.SetIntervalMinutes -> _uiState.update { current ->
				current.copy(
					intervalMinutes = action.minutes.coerceIn(
						minimumValue = MIN_INTERVAL_MINUTES,
						maximumValue = MAX_INTERVAL_MINUTES,
					),
				)
			}
			is OnboardingAction.SetAlarmCountBucket -> applyAlarmCountBucket(action.bucket)
			is OnboardingAction.SelectTrap -> _uiState.update { it.copy(selectedTrap = action.trap) }
			is OnboardingAction.SetSavedAlarm -> handleSavedAlarm(action.alarm, action.flowId)
			OnboardingAction.RefreshPermissions -> refreshPermissions()
			is OnboardingAction.FinishOnboarding -> finishOnboarding(action.flowId)
			is OnboardingAction.TrackStepViewed -> trackStepViewed(action)
		}
	}

	private fun applyAlarmCountBucket(bucket: Int) {
		val (windowMin, intervalMin) = when (bucket) {
			BUCKET_LIGHT -> WINDOW_LIGHT to INTERVAL_LIGHT
			BUCKET_MEDIUM -> WINDOW_MEDIUM to INTERVAL_STANDARD
			BUCKET_HEAVY -> WINDOW_HEAVY to INTERVAL_RAPID
			else -> WINDOW_EXTREME to INTERVAL_EXTREME
		}
		_uiState.update { current ->
			current.copy(
				alarmCountBucket = bucket,
				windowMinutes = windowMin,
				intervalMinutes = intervalMin,
			)
		}
	}

	private fun handleSavedAlarm(alarm: AlarmData, flowId: String) {
		_uiState.update { it.copy(savedAlarm = alarm) }
		analytics.captureEvent(
			event = "onboarding_alarm_saved",
			properties = mapOf(
				"flow_id" to flowId,
				"interval_minutes" to alarm.frequencyInMin,
			),
		)
	}

	private fun refreshPermissions() {
		val alarmManager = context.getSystemService(AlarmManager::class.java)
		_uiState.update { current ->
			current.copy(
				hasNotificationPermission = PermissionUtils.isPostNotificationsGranted(context),
				hasFullScreenIntentPermission = PermissionUtils.isFullScreenIntentGranted(context),
				hasExactAlarmPermission = alarmManager?.canScheduleExactAlarms() ?: true,
			)
		}
	}

	private fun finishOnboarding(flowId: String) {
		if (_uiState.value.isOnboardingFinished) return
		_uiState.update { it.copy(isOnboardingFinished = true) }
		analytics.captureEvent(
			event = "onboarding_finished",
			properties = mapOf(
				"flow_id" to flowId,
				"alarm_saved" to (_uiState.value.savedAlarm != null),
			),
		)
		viewModelScope.launch {
			userPreferencesRepository.markOnboardingFinished(System.currentTimeMillis())
		}
	}

	private fun trackStepViewed(action: OnboardingAction.TrackStepViewed) {
		analytics.captureEvent(
			event = "onboarding_step_viewed",
			properties = mapOf(
				"flow_id" to action.flowId,
				"step_name" to action.stepName,
				"step_index" to action.stepIndex,
			),
		)
	}
}
