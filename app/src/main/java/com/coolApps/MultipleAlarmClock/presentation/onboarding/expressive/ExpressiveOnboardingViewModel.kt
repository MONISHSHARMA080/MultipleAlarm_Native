package com.coolApps.MultipleAlarmClock.presentation.onboarding.expressive

import android.content.Context
import android.media.RingtoneManager
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.coolApps.MultipleAlarmClock.data.local.AlarmData
import com.coolApps.MultipleAlarmClock.data.local.RepeatDays
import com.coolApps.MultipleAlarmClock.data.paywall.OfferingState
import com.coolApps.MultipleAlarmClock.data.paywall.PaywallEvent
import com.coolApps.MultipleAlarmClock.data.paywall.PaywallTriggerType
import com.coolApps.MultipleAlarmClock.di.ApplicationContext
import com.coolApps.MultipleAlarmClock.domain.repository.BillingRepository
import com.coolApps.MultipleAlarmClock.domain.repository.UserPreferencesRepository
import com.coolApps.MultipleAlarmClock.domain.usecase.StartAlarmSeriesUseCase
import com.coolApps.MultipleAlarmClock.util.Analytics
import com.coolApps.MultipleAlarmClock.util.Result
import com.coolApps.MultipleAlarmClock.util.TrialReminderScheduler
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.ContributesIntoMap
import dev.zacsweers.metro.Inject
import dev.zacsweers.metrox.viewmodel.ViewModelKey
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.time.ZonedDateTime

private const val OFFERING_PREFETCH_TIMEOUT_MS = 3_000L
private const val MINUTES_PER_HOUR = 60
private const val LAST_MINUTE_OF_DAY = 23 * MINUTES_PER_HOUR + 59
private const val MIN_WINDOW_FALLBACK_MINUTES = 15
private const val PARAM_VARIANT = "variant"

@Inject
@ViewModelKey
@ContributesIntoMap(AppScope::class)
class ExpressiveOnboardingViewModel(
	private val startAlarmSeriesUseCase: StartAlarmSeriesUseCase,
	private val userPreferencesRepository: UserPreferencesRepository,
	private val billingRepository: BillingRepository,
	private val analytics: Analytics,
	@ApplicationContext private val context: Context,
) : ViewModel() {

	private val _uiState = MutableStateFlow(ExpressiveOnboardingState())
	val uiState: StateFlow<ExpressiveOnboardingState> = _uiState.asStateFlow()

	init {
		prefetchOnboardingOffering()
	}

	fun updateState(transform: (ExpressiveOnboardingState) -> ExpressiveOnboardingState) {
		_uiState.update(transform)
	}

	fun toggleDay(day: DayOfWeek) {
		_uiState.update { current ->
			val updated = if (day in current.selectedDays) {
				current.selectedDays - day
			} else {
				current.selectedDays + day
			}
			current.copy(selectedDays = updated)
		}
	}

	fun armIntervalAlarm(variant: String) {
		val snapshot = _uiState.value
		if (snapshot.isArming || snapshot.armedAlarm != null) return
		_uiState.update { it.copy(isArming = true) }

		viewModelScope.launch {
			val now = System.currentTimeMillis()
			val finalAlarm = buildRolledAlarm(state = snapshot, nowEpochMillis = now)
			when (val outcome = startAlarmSeriesUseCase(alarm = finalAlarm, nowEpochMillis = now)) {
				is Result.Success -> {
					_uiState.update { it.copy(isArming = false, armedAlarm = outcome.value) }
					userPreferencesRepository.markOnboardingFinished(System.currentTimeMillis())
					analytics.captureEvent(
						event = "onboarding_alarm_armed",
						properties = mapOf(
							PARAM_VARIANT to variant,
							"interval_minutes" to snapshot.intervalMinutes,
							"ring_count" to snapshot.ringCount(),
							"random_sound" to snapshot.isRandomSoundEnabled,
							"volume_override" to snapshot.isVolumeOverrideEnabled,
						),
					)
				}
				is Result.Failure -> {
					_uiState.update { it.copy(isArming = false) }
					analytics.captureEvent(
						event = "onboarding_alarm_arm_failed",
						properties = mapOf(
							PARAM_VARIANT to variant,
							"error" to outcome.errorClass.toString(),
						),
					)
				}
			}
		}
	}

	fun completeOnboarding(variant: String, paywallOutcome: String) {
		val hasAlarm = _uiState.value.armedAlarm != null
		analytics.captureEvent(
			event = "onboarding_finished",
			properties = mapOf(
				PARAM_VARIANT to variant,
				"alarm_created" to hasAlarm,
				"paywall_outcome" to paywallOutcome,
			),
		)
		viewModelScope.launch {
			userPreferencesRepository.markOnboardingFinished(System.currentTimeMillis())
		}
	}

	fun onPaywallEvent(event: PaywallEvent) {
		analytics.captureEvent(event = event.eventName, properties = event.eventParams)
		when (event) {
			is PaywallEvent.PurchaseCompleted ->
				TrialReminderScheduler.scheduleIfOnTrial(context, event.customerInfo)
			is PaywallEvent.RestoreCompleted ->
				TrialReminderScheduler.scheduleIfOnTrial(context, event.customerInfo)
			is PaywallEvent.PurchaseStarted,
			PaywallEvent.PurchaseCancelled,
			is PaywallEvent.PurchaseError,
			PaywallEvent.RestoreStarted,
			is PaywallEvent.RestoreError,
			-> Unit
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

	private fun prefetchOnboardingOffering() {
		viewModelScope.launch {
			val resolved = withTimeoutOrNull(OFFERING_PREFETCH_TIMEOUT_MS) {
				billingRepository.getOfferingForPlacement(PaywallTriggerType.OnboardingEnd.placementId)
			} ?: OfferingState.Failed
			_uiState.update { it.copy(offeringState = resolved) }
		}
	}

	private fun buildRolledAlarm(
		state: ExpressiveOnboardingState,
		nowEpochMillis: Long,
	): AlarmData {
		val zone = ZoneId.systemDefault()
		val today = LocalDate.now(zone)
		val clampedStart = state.startMinutesOfDay.coerceIn(
			minimumValue = 0,
			maximumValue = LAST_MINUTE_OF_DAY - 1,
		)
		val minEnd = (clampedStart + state.intervalMinutes.toInt().coerceAtLeast(MIN_WINDOW_FALLBACK_MINUTES))
			.coerceAtMost(LAST_MINUTE_OF_DAY)
		val clampedEnd = state.endMinutesOfDay.coerceIn(
			minimumValue = minEnd,
			maximumValue = LAST_MINUTE_OF_DAY,
		)

		val startMillis = ZonedDateTime.of(
			today,
			LocalTime.of(clampedStart / MINUTES_PER_HOUR, clampedStart % MINUTES_PER_HOUR),
			zone,
		).toInstant().toEpochMilli()
		val endMillis = ZonedDateTime.of(
			today,
			LocalTime.of(clampedEnd / MINUTES_PER_HOUR, clampedEnd % MINUTES_PER_HOUR),
			zone,
		).toInstant().toEpochMilli()

		val soundUri = if (state.isRandomSoundEnabled) {
			null
		} else {
			RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM)?.toString()
		}

		val baseAlarm = AlarmData(
			startTime = startMillis,
			endTime = endMillis,
			message = state.wakeMessage,
			frequencyInMin = state.intervalMinutes,
			sound = soundUri,
			isReadyToUse = true,
			repeatDays = RepeatDays.of(state.selectedDays),
			alarmVolume = if (state.isVolumeOverrideEnabled) state.overrideVolume else null,
		)
		val rolled = baseAlarm.rollOverIfTimeIntervalPassed(nowEpochMillis)
		return if (rolled.getNextAlarmTriggerTime(nowEpochMillis) == null) {
			rolled.rollOverIfTimeIntervalPassed(nowEpochMillis = rolled.endTime + 1L)
		} else {
			rolled
		}
	}
}
