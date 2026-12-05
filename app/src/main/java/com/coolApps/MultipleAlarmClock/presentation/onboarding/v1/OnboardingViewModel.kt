package com.coolApps.MultipleAlarmClock.presentation.onboarding.v1

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.coolApps.MultipleAlarmClock.R
import com.coolApps.MultipleAlarmClock.data.local.AlarmData
import com.coolApps.MultipleAlarmClock.data.paywall.PaywallTriggerType
import com.coolApps.MultipleAlarmClock.di.ApplicationContext
import com.coolApps.MultipleAlarmClock.domain.repository.AlarmRepository
import com.coolApps.MultipleAlarmClock.domain.repository.UserPreferencesRepository
import com.coolApps.MultipleAlarmClock.domain.usecase.StartAlarmSeriesUseCase
import com.coolApps.MultipleAlarmClock.presentation.util.Permissions.PermissionStep
import com.coolApps.MultipleAlarmClock.presentation.util.Permissions.PermissionUtils
import com.coolApps.MultipleAlarmClock.util.Analytics
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.ContributesIntoMap
import dev.zacsweers.metro.Inject
import dev.zacsweers.metrox.viewmodel.ViewModelKey
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId

private const val DEFAULT_FREQUENCY_MIN = 2L
private const val DEFAULT_WINDOW_MINUTES = 30
private const val MAX_END_MINUTE_OF_DAY = 23 * 60 + 59

@Inject
@ViewModelKey
@ContributesIntoMap(AppScope::class)
class OnboardingViewModel(
	val analytics: Analytics,
	alarmRepository: AlarmRepository,
	private val userPreferencesRepository: UserPreferencesRepository,
	private val startAlarmSeries: StartAlarmSeriesUseCase,
	@ApplicationContext val context: Context,
) : ViewModel() {

	private val _displayState = MutableStateFlow(OnboardingUiState())

	val displayState: StateFlow<OnboardingUiState> = combine(
		_displayState,
		alarmRepository.getAlarmsStream(),
	) { uiState, alarmList ->
		uiState.copy(alarmData = alarmList.firstOrNull() ?: uiState.alarmData)
	}.stateIn(
		scope = viewModelScope,
		started = SharingStarted.WhileSubscribed(5_000),
		initialValue = OnboardingUiState(),
	)

	init {
		refreshPermissions()
	}

	fun refreshPermissions() {
		val isNotificationGranted = PermissionUtils.isPostNotificationsGranted(context)
		val missing = if (isNotificationGranted) {
			emptyList()
		} else {
			listOf(PermissionStep.PostNotification)
		}
		_displayState.update { state ->
			state.copy(
				missingSteps = missing,
				isNotificationPermissionGranted = isNotificationGranted,
			)
		}
	}

	fun onPresetSelected(preset: WakeUpPreset) {
		_displayState.update { state -> state.copy(selectedPreset = preset) }
	}

	fun onSetAlarmAndContinue() {
		if (_displayState.value.isSavingAlarm) return
		val preset = _displayState.value.selectedPreset
		analytics.captureEvent(
			"onboarding_next_clicked",
			mapOf(
				"step" to OnboardingStep.ValueHookQuickAlarm.name,
				"preset_hour" to preset.hour,
				"preset_minute" to preset.minute,
			),
		)
		viewModelScope.launch {
			_displayState.update { state -> state.copy(isSavingAlarm = true) }
			val alarmToSchedule = buildPresetAlarm(preset)
			val result = withContext(NonCancellable) {
				startAlarmSeries(alarmToSchedule)
			}
			result.fold(
				onSuccess = { savedAlarm ->
					analytics.captureEvent(
						"new_alarm_set",
						mapOf(
							"alarmData" to savedAlarm.toString(),
							"oldAlarm" to "null",
							"source" to "onboarding_quick_set",
						),
					)
					_displayState.update { state ->
						state.copy(
							isSavingAlarm = false,
							alarmData = savedAlarm,
							step = OnboardingStep.Permission,
						)
					}
				},
				onError = { _ ->
					_displayState.update { state ->
						state.copy(
							isSavingAlarm = false,
							step = OnboardingStep.Permission,
						)
					}
				},
			)
		}
	}

	fun onSkipAlarmCreation() {
		analytics.captureEvent(
			"onboarding_alarm_skipped",
			mapOf("step" to OnboardingStep.ValueHookQuickAlarm.name),
		)
		_displayState.update { state -> state.copy(step = OnboardingStep.Permission) }
	}

	fun onPreviousClicked() {
		val currentStep = _displayState.value.step
		if (currentStep == OnboardingStep.ValueHookQuickAlarm) return
		analytics.captureEvent("onboarding_previous_clicked", mapOf("step" to currentStep.name))
		_displayState.update { state -> state.copy(step = OnboardingStep.ValueHookQuickAlarm) }
	}

	fun finishedOnboarding(onShowPaywall: (PaywallTriggerType) -> Unit) {
		val current = displayState.value
		analytics.captureEvent(
			"onboarding_next_clicked",
			mapOf(
				"step" to OnboardingStep.Permission.name,
				"notification_permission_granted" to current.isNotificationPermissionGranted,
			),
		)
		analytics.captureEvent(
			"onboarding_finished",
			mapOf(
				"alarm_set" to (current.alarmData != null),
				"notification_permission_granted" to current.isNotificationPermissionGranted,
			),
		)
		viewModelScope.launch {
			withContext(NonCancellable) {
				userPreferencesRepository.markOnboardingFinished(System.currentTimeMillis())
			}
			onShowPaywall(PaywallTriggerType.OnboardingEnd)
		}
	}

	internal fun buildPresetAlarm(preset: WakeUpPreset): AlarmData {
		val defaultMessage = context.getString(R.string.onboarding_quick_alarm_default_message)
		val minSpan = DEFAULT_FREQUENCY_MIN.toInt().coerceAtLeast(1)
		val rawStartMin = preset.hour * 60 + preset.minute
		val startTotalMin = rawStartMin.coerceAtMost(MAX_END_MINUTE_OF_DAY - minSpan)
		val endTotalMin = (startTotalMin + DEFAULT_WINDOW_MINUTES).coerceAtMost(MAX_END_MINUTE_OF_DAY)

		val zoneId = ZoneId.systemDefault()
		val today = LocalDate.now(zoneId)
		val startMillis = today.atTime(LocalTime.of(startTotalMin / 60, startTotalMin % 60))
			.atZone(zoneId)
			.toInstant()
			.toEpochMilli()
		val endMillis = today.atTime(LocalTime.of(endTotalMin / 60, endTotalMin % 60))
			.atZone(zoneId)
			.toInstant()
			.toEpochMilli()

		val rolled = AlarmData(
			startTime = startMillis,
			endTime = endMillis,
			message = defaultMessage,
			frequencyInMin = DEFAULT_FREQUENCY_MIN,
			sound = null,
			isReadyToUse = true,
		).rollOverIfTimeIntervalPassed()

		if (rolled.getNextAlarmTriggerTime() != null) return rolled

		val tomorrowStart = Instant.ofEpochMilli(rolled.startTime).atZone(zoneId).plusDays(1).toInstant().toEpochMilli()
		val tomorrowEnd = Instant.ofEpochMilli(rolled.endTime).atZone(zoneId).plusDays(1).toInstant().toEpochMilli()
		return rolled.copy(startTime = tomorrowStart, endTime = tomorrowEnd)
	}
}
