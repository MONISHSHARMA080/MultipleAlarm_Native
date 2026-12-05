package com.coolApps.MultipleAlarmClock.presentation.onboarding.v4

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.coolApps.MultipleAlarmClock.data.local.AlarmData
import com.coolApps.MultipleAlarmClock.data.paywall.OfferingState
import com.coolApps.MultipleAlarmClock.data.paywall.PaywallEvent
import com.coolApps.MultipleAlarmClock.data.paywall.PaywallTriggerType
import com.coolApps.MultipleAlarmClock.data.preferences.OnboardingFlow
import com.coolApps.MultipleAlarmClock.di.ApplicationContext
import com.coolApps.MultipleAlarmClock.domain.repository.AlarmRepository
import com.coolApps.MultipleAlarmClock.domain.repository.BillingRepository
import com.coolApps.MultipleAlarmClock.domain.repository.UserPreferencesRepository
import com.coolApps.MultipleAlarmClock.domain.usecase.CancelAlarmUseCase
import com.coolApps.MultipleAlarmClock.domain.usecase.RescheduleAlarmUseCase
import com.coolApps.MultipleAlarmClock.presentation.logD
import com.coolApps.MultipleAlarmClock.presentation.picker.AlarmEditorMode
import com.coolApps.MultipleAlarmClock.util.Analytics
import com.coolApps.MultipleAlarmClock.util.TrialReminderScheduler
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.ContributesIntoMap
import dev.zacsweers.metro.Inject
import dev.zacsweers.metrox.viewmodel.ViewModelKey
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId

@Inject
@ViewModelKey
@ContributesIntoMap(AppScope::class)
class OnboardingViewModel4(
	val analytics: Analytics,
	alarmRepository: AlarmRepository,
	private val userPreferencesRepository: UserPreferencesRepository,
	private val billingRepository: BillingRepository,
	private val cancelAlarm: CancelAlarmUseCase,
	private val rescheduleAlarm: RescheduleAlarmUseCase,
	@ApplicationContext val context: Context,
) : ViewModel() {

	private val _displayState = MutableStateFlow(OnboardingUiState4())

	val displayState: StateFlow<OnboardingUiState4> = combine(
		_displayState,
		alarmRepository.getAlarmsStream(),
	) { uiState, alarmList ->
		val alarm = uiState.savedAlarmId?.let { id ->
			alarmList.firstOrNull { it.id == id } ?: uiState.alarmData
		}
		val previewTimes = alarm?.let { data ->
			data.alarmTimeSequence().toList().ifEmpty { listOf(data.startTime) }
		}.orEmpty()
		uiState.copy(alarmData = alarm, previewAlarmTimes = previewTimes)
	}.stateIn(
		scope = viewModelScope,
		started = SharingStarted.WhileSubscribed(5_000),
		initialValue = OnboardingUiState4(),
	)

	private val _onboardingOffering = MutableStateFlow<OfferingState>(OfferingState.Loading)
	val onboardingOffering: StateFlow<OfferingState> = _onboardingOffering.asStateFlow()

	init {
		viewModelScope.launch {
			assignOnboardingFlow()
			_onboardingOffering.value = billingRepository.getOfferingForPlacement(
				PaywallTriggerType.OnboardingEnd.placementId
			)
		}
	}

	private suspend fun assignOnboardingFlow() {
		val stored = userPreferencesRepository.getSettings().onboardingFlow
		if (
			stored == OnboardingFlow.ONBOARDING_FLOW_UNSPECIFIED ||
			stored == OnboardingFlow.UNRECOGNIZED
		) {
			return
		}
		logD("[OnboardingViewModel4] onboarding flow: assigned $stored")
		_displayState.update { it.copy(onboardingFlow = stored) }
	}

	fun onStrugglesSelected(struggles: Set<String>) {
		val primary = OnboardingStruggle.resolvePrimary(struggles)
		_displayState.update {
			it.copy(selectedStruggles = struggles, primaryStruggle = primary)
		}
	}

	fun onProfileSelected(profile: String?) {
		_displayState.update { it.copy(selectedProfile = profile) }
	}

	fun onWakeUpTimeChanged(hour: Int, minute: Int) {
		_displayState.update { it.copy(wakeUpHour = hour, wakeUpMinute = minute) }
	}

	fun onAlarmSaved(alarm: AlarmData) {
		val previewTimes = alarm.alarmTimeSequence().toList().ifEmpty { listOf(alarm.startTime) }
		_displayState.update {
			it.copy(savedAlarmId = alarm.id, alarmData = alarm, previewAlarmTimes = previewTimes)
		}
	}

	fun markRestoreAlarmOnFinish() {
		_displayState.update { it.copy(shouldRestoreAlarmOnFinish = true) }
	}

	fun resolveEditorMode(): AlarmEditorMode {
		val saved = displayState.value.alarmData ?: _displayState.value.alarmData
		return if (saved != null) AlarmEditorMode.Edit(saved) else AlarmEditorMode.Create(buildPresetAlarm())
	}

	private fun buildPresetAlarm(): AlarmData {
		val state = _displayState.value
		val defaultMessage = context.getString(state.primaryStruggle.toPersonalization().defaultAlarmMessageRes)
		val minSpan = state.defaultFrequencyMin.toInt().coerceAtLeast(1)
		val maxEndMin = 23 * 60 + 59
		val rawStartMin = state.wakeUpHour * 60 + state.wakeUpMinute
		val startTotalMin = rawStartMin.coerceAtMost(maxEndMin - minSpan)
		val endTotalMin = (startTotalMin + state.defaultWindowMinutes).coerceAtMost(maxEndMin)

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
			frequencyInMin = state.defaultFrequencyMin,
			sound = null,
			isReadyToUse = true,
		).rollOverIfTimeIntervalPassed()

		if (rolled.getNextAlarmTriggerTime() != null) return rolled

		val tomorrowStart = Instant.ofEpochMilli(rolled.startTime).atZone(zoneId).plusDays(1).toInstant().toEpochMilli()
		val tomorrowEnd = Instant.ofEpochMilli(rolled.endTime).atZone(zoneId).plusDays(1).toInstant().toEpochMilli()
		return rolled.copy(startTime = tomorrowStart, endTime = tomorrowEnd)
	}

	fun onNextClicked(currentStep: Onboarding4Route): Onboarding4Route? {
		val currentState = _displayState.value
		analytics.captureEvent(
			"onboarding_next_clicked",
			mapOf("step" to currentStep.stepName, "onBoardingUiState" to displayState.value.toString()),
		)

		when (currentStep) {
			Onboarding4Route.UserStruggles -> {
				if (currentState.selectedStruggles.isNotEmpty()) {
					val props = buildMap<String, Any> {
						put("struggles", currentState.selectedStruggles.toList())
						currentState.primaryStruggle?.let { put("primary_struggle", it.analyticsKey) }
					}
					analytics.captureEvent("onboarding_struggles_submitted", props)
				}
			}
			Onboarding4Route.UserProfile -> {
				currentState.selectedProfile?.let {
					analytics.captureEvent("onboarding_profile_submitted", mapOf("profile" to it))
				}
			}
			Onboarding4Route.WakeUpTime -> {
				val props = buildMap<String, Any> {
					put("hour", currentState.wakeUpHour)
					put("minute", currentState.wakeUpMinute)
					currentState.primaryStruggle?.let { put("primary_struggle", it.analyticsKey) }
				}
				analytics.captureEvent("onboarding_wakeup_time_submitted", props)
			}
			Onboarding4Route.Problem,
			Onboarding4Route.Problem3,
			Onboarding4Route.CreateFirstAlarm,
			Onboarding4Route.AlarmPreview,
			Onboarding4Route.PrePaywall,
			Onboarding4Route.OnboardingPaywall -> Unit
		}

		val isHardPaywallEnabled = analytics.featureFlagsData.value?.isHardPaywallEnabled == true
		return when (currentStep) {
			Onboarding4Route.Problem,
			Onboarding4Route.Problem3 -> Onboarding4Route.UserStruggles
			Onboarding4Route.UserStruggles -> Onboarding4Route.UserProfile
			Onboarding4Route.UserProfile -> Onboarding4Route.WakeUpTime
			Onboarding4Route.WakeUpTime -> Onboarding4Route.CreateFirstAlarm
			Onboarding4Route.CreateFirstAlarm -> Onboarding4Route.AlarmPreview
			Onboarding4Route.AlarmPreview -> if (isHardPaywallEnabled) Onboarding4Route.PrePaywall else Onboarding4Route.OnboardingPaywall
			Onboarding4Route.PrePaywall -> Onboarding4Route.OnboardingPaywall
			Onboarding4Route.OnboardingPaywall -> null
		}
	}

	fun onPreviousClicked(currentStep: Onboarding4Route) {
		analytics.captureEvent("onboarding_previous_clicked", mapOf("step" to currentStep.stepName))
	}

	fun onPaywallEvent(event: PaywallEvent) {
		viewModelScope.launch {
			analytics.captureEvent(event.eventName, event.eventParams)
			when (event) {
				is PaywallEvent.PurchaseCompleted -> {
					TrialReminderScheduler.scheduleIfOnTrial(context, event.customerInfo)
				}
				is PaywallEvent.RestoreCompleted -> {
					TrialReminderScheduler.scheduleIfOnTrial(context, event.customerInfo)
				}
				else -> Unit
			}
		}
	}

	fun stopAlarm(alarmData: AlarmData) {
		viewModelScope.launch {
			cancelAlarm(alarmData)
		}
	}

	fun finishedOnboarding(restoreAlarm: AlarmData? = null) {
		analytics.captureEvent("onboarding_finished", emptyMap())
		val alarmToRestore = restoreAlarm ?: if (_displayState.value.shouldRestoreAlarmOnFinish) {
			displayState.value.alarmData ?: _displayState.value.alarmData
		} else {
			null
		}
		viewModelScope.launch {
			if (alarmToRestore != null) {
				withContext(NonCancellable) {
					rescheduleAlarm(alarmToRestore)
				}
			}
			userPreferencesRepository.markOnboardingFinished(System.currentTimeMillis())
		}
	}
}
