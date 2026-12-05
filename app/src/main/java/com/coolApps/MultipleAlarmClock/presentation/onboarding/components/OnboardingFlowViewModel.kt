package com.coolApps.MultipleAlarmClock.presentation.onboarding.components

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.coolApps.MultipleAlarmClock.data.local.AlarmData
import com.coolApps.MultipleAlarmClock.domain.repository.UserPreferencesRepository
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

private const val PARAM_VARIANT = "variant"

@Inject
@ViewModelKey
@ContributesIntoMap(AppScope::class)
class OnboardingFlowViewModel(
	private val userPreferencesRepository: UserPreferencesRepository,
	private val analytics: Analytics,
) : ViewModel() {

	private val _uiState = MutableStateFlow(OnboardingFlowState())
	val uiState: StateFlow<OnboardingFlowState> = _uiState.asStateFlow()

	fun updateState(transform: (OnboardingFlowState) -> OnboardingFlowState) {
		_uiState.update(transform)
	}

	fun recordSavedAlarm(alarm: AlarmData, variant: String) {
		_uiState.update { it.copy(savedAlarm = alarm) }
		analytics.captureEvent(
			event = "onboarding_alarm_created",
			properties = mapOf(
				PARAM_VARIANT to variant,
				"interval_minutes" to alarm.frequencyInMin,
			),
		)
	}

	fun completeOnboarding(variant: String) {
		val hasAlarm = _uiState.value.savedAlarm != null
		analytics.captureEvent(
			event = "onboarding_finished",
			properties = mapOf(
				PARAM_VARIANT to variant,
				"alarm_created" to hasAlarm,
			),
		)
		viewModelScope.launch {
			userPreferencesRepository.markOnboardingFinished(System.currentTimeMillis())
		}
	}

	fun trackStep(variant: String, step: Int, stepName: String) {
		analytics.captureEvent(
			event = "onboarding_step_viewed",
			properties = mapOf(
				PARAM_VARIANT to variant,
				"step" to step,
				"step_name" to stepName,
			),
		)
	}
}
