package com.coolApps.MultipleAlarmClock.presentation.onboarding.sharedb

import android.content.Context
import android.media.RingtoneManager
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.coolApps.MultipleAlarmClock.R
import com.coolApps.MultipleAlarmClock.data.local.AlarmData
import com.coolApps.MultipleAlarmClock.data.local.RepeatDays
import com.coolApps.MultipleAlarmClock.data.paywall.OfferingState
import com.coolApps.MultipleAlarmClock.data.paywall.PaywallEvent
import com.coolApps.MultipleAlarmClock.data.paywall.PaywallTriggerType
import com.coolApps.MultipleAlarmClock.data.repository.AlarmSoundRepository
import com.coolApps.MultipleAlarmClock.di.ApplicationContext
import com.coolApps.MultipleAlarmClock.domain.repository.BillingRepository
import com.coolApps.MultipleAlarmClock.domain.repository.UserPreferencesRepository
import com.coolApps.MultipleAlarmClock.domain.usecase.StartAlarmSeriesUseCase
import com.coolApps.MultipleAlarmClock.presentation.util.Permissions.PermissionStep
import com.coolApps.MultipleAlarmClock.presentation.util.Permissions.PermissionUtils
import com.coolApps.MultipleAlarmClock.util.Analytics
import com.coolApps.MultipleAlarmClock.util.Result
import com.coolApps.MultipleAlarmClock.util.TrialReminderScheduler
import android.util.Log

private const val LOG_TAG = "ExpressiveOnboardingVM"
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.ContributesIntoMap
import dev.zacsweers.metro.Inject
import dev.zacsweers.metrox.viewmodel.ViewModelKey
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.util.Locale

private const val OFFERING_TIMEOUT_MS = 3_000L
private const val MAX_PREVIEW_SOUNDS = 5
private const val MINUTES_PER_HOUR = 60
private const val MAX_DAY_MINUTE = 23 * MINUTES_PER_HOUR + 59
private const val PARAM_VARIANT = "variant"

@Inject
@ViewModelKey
@ContributesIntoMap(AppScope::class)
class ExpressiveOnboardingViewModel(
	private val analytics: Analytics,
	private val userPreferencesRepository: UserPreferencesRepository,
	private val billingRepository: BillingRepository,
	private val startAlarmSeriesUseCase: StartAlarmSeriesUseCase,
	private val alarmSoundRepository: AlarmSoundRepository,
	@ApplicationContext private val context: Context,
) : ViewModel() {

	private val _offeringState = MutableStateFlow<OfferingState>(OfferingState.Loading)
	val offeringState: StateFlow<OfferingState> = _offeringState.asStateFlow()

	private val _previewSoundUris = MutableStateFlow<List<Uri>>(emptyList())
	val previewSoundUris: StateFlow<List<Uri>> = _previewSoundUris.asStateFlow()

	private val _missingPermissions = MutableStateFlow<List<PermissionStep>>(emptyList())
	val missingPermissions: StateFlow<List<PermissionStep>> = _missingPermissions.asStateFlow()

	private val _armedAlarm = MutableStateFlow<AlarmData?>(null)
	val armedAlarm: StateFlow<AlarmData?> = _armedAlarm.asStateFlow()

	private var isArming = false

	init {
		refreshPermissions()
		loadOffering()
		loadPreviewSounds()
	}

	fun refreshPermissions() {
		_missingPermissions.value = PermissionUtils.getRequiredPermissionSteps(context)
	}

	fun trackScreen(variant: String, step: String) {
		analytics.screen("Onboarding_${variant}_${step.lowercase(Locale.US)}")
	}

	fun trackStepAdvance(variant: String, step: String, extra: Map<String, Any> = emptyMap()) {
		analytics.captureEvent(
			"onboarding_next_clicked",
			mapOf(PARAM_VARIANT to variant, "step" to step) + extra,
		)
	}

	fun trackStepBack(variant: String, step: String) {
		analytics.captureEvent(
			"onboarding_previous_clicked",
			mapOf(PARAM_VARIANT to variant, "step" to step),
		)
	}

	fun trackPermissionResult(variant: String, permissionId: String, isGranted: Boolean) {
		analytics.captureEvent(
			"onboarding_permission_result",
			mapOf(PARAM_VARIANT to variant, "permission_type" to permissionId, "granted" to isGranted),
		)
	}

	fun armIntervalAlarm(
		request: AlarmArmRequest,
		onResult: (AlarmData?, Boolean) -> Unit = { _, _ -> },
	) {
		if (isArming) return
		_armedAlarm.value?.let { existing ->
			refreshPermissions()
			onResult(existing, _missingPermissions.value.isNotEmpty())
			return
		}
		isArming = true
		viewModelScope.launch {
			try {
				val readyAlarm = buildReadyAlarm(request = request, firstSoundUri = _previewSoundUris.value.firstOrNull()?.toString(), defaultMsg = context.getString(R.string.onb_default_wake_message))
				val result = withContext(NonCancellable) { startAlarmSeriesUseCase(readyAlarm) }
				refreshPermissions()
				val hasMissing = _missingPermissions.value.isNotEmpty()
				when (result) {
					is Result.Success -> {
						_armedAlarm.value = result.value
						trackAlarmArmed(analytics, request, result.value)
						onResult(result.value, hasMissing)
					}
					is Result.Failure -> onResult(null, hasMissing)
				}
			} finally {
				isArming = false
			}
		}
	}

	fun onPaywallEvent(event: PaywallEvent) {
		viewModelScope.launch {
			analytics.captureEvent(event.eventName, event.eventParams)
			when (event) {
				is PaywallEvent.PurchaseCompleted ->
					TrialReminderScheduler.scheduleIfOnTrial(context, event.customerInfo)
				is PaywallEvent.RestoreCompleted ->
					TrialReminderScheduler.scheduleIfOnTrial(context, event.customerInfo)
				is PaywallEvent.PurchaseStarted,
				PaywallEvent.PurchaseCancelled,
				is PaywallEvent.PurchaseError,
				PaywallEvent.RestoreStarted,
				is PaywallEvent.RestoreError -> Unit
			}
		}
	}

	fun finishOnboarding(variant: String, paywallOutcome: String) {
		val hasAlarm = _armedAlarm.value != null
		analytics.captureEvent(
			"onboarding_finished",
			mapOf(
				PARAM_VARIANT to variant,
				"alarm_created" to hasAlarm,
				"paywall_outcome" to paywallOutcome,
			),
		)
		viewModelScope.launch {
			withContext(NonCancellable) {
				userPreferencesRepository.markOnboardingFinished(System.currentTimeMillis())
			}
		}
	}

	private fun loadOffering() {
		viewModelScope.launch {
			_offeringState.value = withTimeoutOrNull(OFFERING_TIMEOUT_MS) {
				billingRepository.getOfferingForPlacement(PaywallTriggerType.OnboardingEnd.placementId)
			} ?: OfferingState.Failed
		}
	}

	private fun loadPreviewSounds() {
		viewModelScope.launch {
			val sounds = try {
				alarmSoundRepository.getAlarmSoundsStream().firstOrNull().orEmpty().map { it.soundUri }
			} catch (e: SecurityException) {
				Log.d(LOG_TAG, "Sound stream permission error: ${e.message}")
				emptyList()
			} catch (e: IllegalStateException) {
				Log.d(LOG_TAG, "Sound stream state error: ${e.message}")
				emptyList()
			}
			val fallback = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM)
				?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
			_previewSoundUris.value = when {
				sounds.isNotEmpty() -> sounds.take(MAX_PREVIEW_SOUNDS)
				fallback != null -> listOf(fallback)
				else -> emptyList()
			}
		}
	}

}

private fun buildReadyAlarm(request: AlarmArmRequest, firstSoundUri: String?, defaultMsg: String): AlarmData {
	val safeInterval = request.intervalMin.coerceAtLeast(1)
	val safeStart = request.startTotalMin.coerceIn(
		minimumValue = 0,
		maximumValue = (MAX_DAY_MINUTE - safeInterval).coerceAtLeast(0),
	)
	val safeEnd = request.endTotalMin.coerceIn(
		minimumValue = safeStart + safeInterval,
		maximumValue = MAX_DAY_MINUTE,
	)
	val zoneId = ZoneId.systemDefault()
	val today = LocalDate.now(zoneId)
	val startMillis = today.atTime(LocalTime.of(safeStart / MINUTES_PER_HOUR, safeStart % MINUTES_PER_HOUR))
		.atZone(zoneId).toInstant().toEpochMilli()
	val endMillis = today.atTime(LocalTime.of(safeEnd / MINUTES_PER_HOUR, safeEnd % MINUTES_PER_HOUR))
		.atZone(zoneId).toInstant().toEpochMilli()
	val selectedSound = if (request.isRandomSound) null else firstSoundUri
	val baseAlarm = AlarmData(
		startTime = startMillis,
		endTime = endMillis,
		message = request.message.ifBlank { defaultMsg },
		frequencyInMin = safeInterval.toLong(),
		sound = selectedSound,
		isReadyToUse = true,
		repeatDays = RepeatDays.of(request.repeatDays),
		alarmVolume = request.volumeOverride,
	).rollOverIfTimeIntervalPassed()
	return if (baseAlarm.getNextAlarmTriggerTime() == null) {
		baseAlarm.rollOverIfTimeIntervalPassed(nowEpochMillis = baseAlarm.endTime + 1L)
	} else {
		baseAlarm
	}
}

private fun trackAlarmArmed(analytics: Analytics, request: AlarmArmRequest, saved: AlarmData) {
	analytics.captureEvent(
		"new_alarm_set",
		mapOf(
			"source" to "onboarding",
			PARAM_VARIANT to request.variant,
			"interval_min" to request.intervalMin.coerceAtLeast(1),
			"random_sound" to request.isRandomSound,
			"alarmData" to saved.toString(),
		),
	)
}
