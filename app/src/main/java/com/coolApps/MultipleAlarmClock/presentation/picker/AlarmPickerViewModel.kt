package com.coolApps.MultipleAlarmClock.presentation.picker

import android.Manifest
import android.app.Activity
import android.content.Context
import android.content.pm.PackageManager
import androidx.core.content.ContextCompat
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.coolApps.MultipleAlarmClock.ErrorHandling.ErrorHandler
import com.coolApps.MultipleAlarmClock.data.ads.AdManager
import com.coolApps.MultipleAlarmClock.data.billing.EntitlementManager
import com.coolApps.MultipleAlarmClock.data.local.AlarmData
import com.coolApps.MultipleAlarmClock.data.local.AlarmDataValidationResult
import com.coolApps.MultipleAlarmClock.data.local.RepeatDays
import com.coolApps.MultipleAlarmClock.data.local.validate
import com.coolApps.MultipleAlarmClock.data.model.AlarmSound
import com.coolApps.MultipleAlarmClock.data.paywall.PaywallTriggerType
import com.coolApps.MultipleAlarmClock.data.repository.AlarmSoundRepository
import com.coolApps.MultipleAlarmClock.di.ApplicationContext
import com.coolApps.MultipleAlarmClock.domain.usecase.DeleteAlarmUseCase
import com.coolApps.MultipleAlarmClock.domain.usecase.StartAlarmSeriesUseCase
import com.coolApps.MultipleAlarmClock.presentation.logD
import com.coolApps.MultipleAlarmClock.presentation.util.Permissions.PermissionUtils
import com.coolApps.MultipleAlarmClock.receiver.PlayAlarm
import com.coolApps.MultipleAlarmClock.util.Analytics
import com.coolApps.MultipleAlarmClock.util.Result
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.Assisted
import dev.zacsweers.metro.AssistedFactory
import dev.zacsweers.metro.AssistedInject
import dev.zacsweers.metro.ContributesIntoMap
import dev.zacsweers.metrox.viewmodel.ManualViewModelAssistedFactory
import dev.zacsweers.metrox.viewmodel.ManualViewModelAssistedFactoryKey
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZonedDateTime
import java.time.temporal.ChronoUnit

@AssistedInject
class AlarmPickerViewModel(
	val analytics: Analytics,
	private val startAlarmSeries: StartAlarmSeriesUseCase,
	private val deleteAlarm: DeleteAlarmUseCase,
	private val entitlementManager: EntitlementManager,
	private val adManager: AdManager,
	private val errorHandler: ErrorHandler,
	private val alarmSoundRepository: AlarmSoundRepository,
	private val playAlarm: PlayAlarm,
	@ApplicationContext val context: Context,
	@Assisted private val mode: AlarmEditorMode,
) : ViewModel() {

	@AssistedFactory
	@ManualViewModelAssistedFactoryKey
	@ContributesIntoMap(AppScope::class)
	fun interface Factory : ManualViewModelAssistedFactory {
		fun create(mode: AlarmEditorMode): AlarmPickerViewModel
	}

	private val _uiState = MutableStateFlow(
		AlarmPickerUiState(
			alarmData = when (mode) {
				is AlarmEditorMode.Create -> createDefaultAlarm(mode.preset)
				is AlarmEditorMode.Edit -> mode.alarm
			},
			initialAlarm = (mode as? AlarmEditorMode.Edit)?.alarm,
			areAllPermissionsGranted = PermissionUtils.allCriticalPermissionsGranted(context),
		)
	)
	val uiState: StateFlow<AlarmPickerUiState> = _uiState.asStateFlow()

	val listOfAlarms: StateFlow<List<AlarmSound>> = alarmSoundRepository
		.getAlarmSoundsStream()
		.stateIn(
			scope = viewModelScope,
			started = SharingStarted.WhileSubscribed(5_000),
			initialValue = emptyList()
		)

	private val _previewingSound = MutableStateFlow<AlarmSound?>(null)
	val previewingSound = _previewingSound.asStateFlow()

	private val _previewingRandom = MutableStateFlow(false)
	val previewingRandom = _previewingRandom.asStateFlow()

	private val _selectedAlarmSound = MutableStateFlow<AlarmSound?>(null)
	val selectedAlarmSound = _selectedAlarmSound.asStateFlow()

	val isPremium: StateFlow<Boolean> = entitlementManager.isPremium
	val shouldShowInterstitialAds: StateFlow<Boolean> = adManager.shouldShowInterstitialAds

	init {
		_uiState.value.alarmData.sound?.let { initialSoundUri ->
			viewModelScope.launch {
				_selectedAlarmSound.value = alarmSoundRepository.resolveSound(initialSoundUri)
			}
		}
		observePremiumAccess()
	}

	fun onEvent(event: AlarmPickerEvent) {
		when (event) {
			is AlarmPickerEvent.Field -> onFieldEvent(event)
			is AlarmPickerEvent.Action -> onActionEvent(event)
		}
	}

	private fun onFieldEvent(event: AlarmPickerEvent.Field) {
		when (event) {
			is AlarmPickerEvent.StartTimeChanged -> updateStartTime(event.millis)
			is AlarmPickerEvent.EndTimeChanged -> updateEndTime(event.millis)
			is AlarmPickerEvent.FrequencyChanged -> updateFrequency(event.minutes)
			is AlarmPickerEvent.RingDurationChanged -> updateRingDuration(event.minutes)
			is AlarmPickerEvent.MessageChanged -> updateMessage(event.message)
			is AlarmPickerEvent.AlarmVolumeChanged -> updateAlarmVolume(event.volume)
			is AlarmPickerEvent.RepeatDayToggled -> onRepeatDayClicked(event.day)
			is AlarmPickerEvent.DateSelected -> updateDate(event.date)
		}
	}

	private fun onActionEvent(event: AlarmPickerEvent.Action) {
		when (event) {
			AlarmPickerEvent.SetAlarmClicked -> onSetAlarmClicked()
			AlarmPickerEvent.DeleteClicked -> onDeleteClicked()
			AlarmPickerEvent.PermissionsChecked -> checkPermissions(context)
			AlarmPickerEvent.PermissionDialogDismissed -> dismissPermissionDialog()
			AlarmPickerEvent.OperationConsumed -> consumeAlarmOperationCompleted()
			AlarmPickerEvent.PaywallTriggerConsumed -> consumePaywallTrigger()
			is AlarmPickerEvent.MissionRowClicked -> {
				captureEvent("mission_row_clicked", mapOf("is_edit" to event.isEdit))
			}
			is AlarmPickerEvent.EventTracked -> captureEvent(event.name, event.properties)
		}
	}

	fun consumePaywallTrigger() {
		_uiState.update { it.copy(paywallTriggerType = null) }
	}

	fun onSetAlarmClicked() {
		val current = _uiState.value
		if (current.isLoading) return
		analytics.captureEvent("set alarm clicked", mapOf("Ui state" to current.toString()))

		val alarmToUse = current.alarmData.rollOverIfTimeIntervalPassed()
		val validationResult = alarmToUse.validate()

		_uiState.update { it.copy(alarmData = alarmToUse, validationResult = validationResult) }
		logD("[AlarmPickerViewModel] validation result after setAlarmClicked is $validationResult, areAllPermissionsGranted:${current.areAllPermissionsGranted}")

		if (validationResult !is AlarmDataValidationResult.Success) {
			captureUiStateAndSendAnalytics(_uiState.value)
			return
		}
		if (!PermissionUtils.allCriticalPermissionsGranted(context)) {
			val missing = PermissionUtils.getRequiredPermissionSteps(context)
			_uiState.update { it.copy(showPermissionDialog = true, missingSteps = missing) }
			captureUiStateAndSendAnalytics(_uiState.value)
			return
		}

		_uiState.update { it.copy(isLoading = true) }
		viewModelScope.launch {
			try {
				val savedAlarm = setNewOrUpdateAlarm(alarmToUse, current.initialAlarm)
				if (savedAlarm != null) {
					_uiState.update {
						it.copy(
							alarmData = savedAlarm,
							initialAlarm = savedAlarm,
							completedAction = AlarmCompletionAction.Saved(savedAlarm),
						)
					}
				}
				captureUiStateAndSendAnalytics(_uiState.value)
			} finally {
				_uiState.update { it.copy(isLoading = false) }
			}
		}
	}

	fun preloadSetAlarmAd() {
		adManager.preloadSetAlarmInterstitial()
	}

	fun showSetAlarmAd(activity: Activity?, onFinished: () -> Unit) {
		adManager.showSetAlarmInterstitial(activity, onFinished)
	}

	fun consumeAlarmOperationCompleted() {
		_uiState.update { it.copy(completedAction = null) }
	}

	fun consumeSoundSelectionCompleted() {
		_uiState.update { it.copy(soundSelectionCompletedGoBack = false) }
	}

	fun previewSound(sound: AlarmSound?) {
		val soundToPlay = sound ?: listOfAlarms.value.randomOrNull() ?: return
		val sameItemTapped = (sound == null && _previewingRandom.value) ||
			(sound != null && _previewingSound.value?.soundUri == sound.soundUri)

		if (sameItemTapped) {
			stopPreview()
			return
		}

		stopPreview()
		playAlarm.play(soundToPlay.soundUri)
		_previewingSound.value = soundToPlay
		_previewingRandom.value = (sound == null)
	}

	fun stopPreview() {
		playAlarm.stop()
		_previewingSound.value = null
		_previewingRandom.value = false
	}

	fun captureUiStateAndSendAnalytics(state: AlarmPickerUiState) {
		val isNotificationsEnabled = ContextCompat.checkSelfPermission(
			context,
			Manifest.permission.POST_NOTIFICATIONS
		) == PackageManager.PERMISSION_GRANTED
		captureEvent(
			"alarmPickerUi_state_change",
			mapOf(
				"are all permission granted" to state.areAllPermissionsGranted,
				"validation error message" to state.validationResult.toString(),
				"ui_state" to uiState.value.toString(),
				"did user choose random alarmSound" to (state.alarmData.sound == null),
				"notification permission granted" to isNotificationsEnabled,
			)
		)
	}

	private fun updateAlarmData(transform: (AlarmData) -> AlarmData) {
		_uiState.update { state ->
			val transformed = transform(state.alarmData)
			val corrected = transformed.rollOverIfTimeIntervalPassed()

			val newStartTime = corrected.startTime.truncatedToMinuteMillis()
			val newEndTime = corrected.endTime.truncatedToMinuteMillis()

			val finalAlarm = corrected.copy(startTime = newStartTime, endTime = newEndTime)
			state.copy(
				alarmData = finalAlarm,
				validationResult = finalAlarm.validate()
			)
		}
	}

	fun updateStartTime(newStartTimeMillis: Long) {
		updateAlarmData {
			it.copy(startTime = newStartTimeMillis.truncatedToMinuteMillis())
		}
		captureUiStateAndSendAnalytics(_uiState.value)
	}

	fun updateEndTime(newEndTimeMillis: Long) {
		updateAlarmData {
			it.copy(endTime = newEndTimeMillis.truncatedToMinuteMillis())
		}
		captureUiStateAndSendAnalytics(_uiState.value)
	}

	fun onAlarmSoundSelected(sound: AlarmSound?) {
		val isSoundPickerPremium = analytics.featureFlagsData.value?.isSoundPickerPremium ?: true
		if (isSoundPickerPremium && !isPremium.value && sound != null) {
			_uiState.update {
				it.copy(
					paywallTriggerType = PaywallTriggerType.PremiumFeature,
					pendingSound = sound
				)
			}
			return
		}

		_selectedAlarmSound.value = sound
		_uiState.update {
			it.copy(
				alarmData = it.alarmData.copy(sound = sound?.soundUri?.toString()),
				soundSelectionCompletedGoBack = true
			)
		}
		captureUiStateAndSendAnalytics(_uiState.value)
		previewSound(sound)
	}

	private fun createDefaultAlarm(alarm: AlarmData?): AlarmData {
		if (alarm != null) return alarm

		val zoneId = ZoneId.systemDefault()
		val now = ZonedDateTime.now(zoneId)
		val startTime = now.plusMinutes(1).truncatedTo(ChronoUnit.MINUTES)
		val endOfDay = now.withHour(23).withMinute(59).truncatedTo(ChronoUnit.MINUTES)

		val durationMin = 45L
		val (selectedStartTime, selectedEndTime) = if (startTime.isAfter(endOfDay)) {
			val start = now.toLocalDate().plusDays(1).atStartOfDay(zoneId)
			val end = start.plusMinutes(durationMin)
			start.toInstant().toEpochMilli() to end.toInstant().toEpochMilli()
		} else {
			val requestedEnd = startTime.plusMinutes(durationMin)
			val clampedEnd = if (requestedEnd.isAfter(endOfDay)) endOfDay else requestedEnd
			startTime.toInstant().toEpochMilli() to clampedEnd.toInstant().toEpochMilli()
		}

		return AlarmData(
			startTime = selectedStartTime,
			endTime = selectedEndTime,
			message = "",
			frequencyInMin = 5,
			sound = null,
			isReadyToUse = true
		)
	}

	fun checkPermissions(context: Context) {
		viewModelScope.launch {
			val liveCheck = PermissionUtils.allCriticalPermissionsGranted(context)
			_uiState.update { it.copy(areAllPermissionsGranted = liveCheck) }
			captureUiStateAndSendAnalytics(_uiState.value)
		}
	}

	fun dismissPermissionDialog() {
		_uiState.update { it.copy(showPermissionDialog = false) }
		captureUiStateAndSendAnalytics(_uiState.value)
		checkPermissions(context)
	}

	fun onDeleteClicked() {
		val alarmData: AlarmData = uiState.value.initialAlarm ?: return
		viewModelScope.launch {
			withContext(NonCancellable) {
				deleteAlarm(alarmData).fold(
					onSuccess = {
						analytics.captureEvent("alarm successfully deleted", mapOf("alarmId" to alarmData.id))
						_uiState.update { it.copy(completedAction = AlarmCompletionAction.Deleted) }
						captureUiStateAndSendAnalytics(_uiState.value)
					},
					onError = { error ->
						logD("[AlarmPickerViewModel] error while deleting alarm: ${error.internalErrorMessage}")
						errorHandler.handleError(Result.Failure(error))
					}
				)
			}
		}
	}

	fun updateDate(selectedDate: LocalDate) {
		val zoneId = ZoneId.systemDefault()
		val currentAlarm = _uiState.value.alarmData
		val newStartMillis = currentAlarm.startTime.withLocalDate(selectedDate, zoneId)
		val newEndMillis = currentAlarm.endTime.withLocalDate(selectedDate, zoneId)

		val updated = currentAlarm.copy(
			startTime = newStartMillis,
			endTime = newEndMillis,
			repeatDays = null
		).rollOverIfTimeIntervalPassed()

		_uiState.update {
			it.copy(
				alarmData = updated,
				validationResult = updated.validate()
			)
		}
		captureUiStateAndSendAnalytics(_uiState.value)
	}

	fun updateFrequency(newFreq: Long) {
		_uiState.update { state ->
			val updated = state.alarmData.copy(frequencyInMin = newFreq).rollOverIfTimeIntervalPassed()
			state.copy(
				alarmData = updated,
				validationResult = updated.validate()
			)
		}
	}

	fun updateRingDuration(newDuration: Long) {
		val isSnoozePremium = analytics.featureFlagsData.value?.isSnoozePremium ?: false
		if (isSnoozePremium && !isPremium.value) {
			_uiState.update {
				it.copy(
					paywallTriggerType = PaywallTriggerType.PremiumFeature,
					pendingRingDuration = newDuration
				)
			}
			return
		}
		applyRingDuration(newDuration)
	}

	private fun applyRingDuration(newDuration: Long) {
		_uiState.update { state ->
			val updated = state.alarmData.copy(ringDurationInMin = newDuration).rollOverIfTimeIntervalPassed()
			state.copy(
				alarmData = updated,
				validationResult = updated.validate()
			)
		}
	}

	fun updateMessage(newMessage: String) {
		_uiState.update { it.copy(alarmData = it.alarmData.copy(message = newMessage)) }
	}

	fun updateAlarmVolume(alarmVolume: Float?) {
		val isCustomAlarmVolumePremium = analytics.featureFlagsData.value?.isCustomAlarmVolumePremium ?: true
		if (!isCustomAlarmVolumePremium || isPremium.value) {
			_uiState.update {
				it.copy(alarmData = it.alarmData.copy(alarmVolume = alarmVolume?.coerceIn(0f, 1f)))
			}
		} else {
			_uiState.update { it.copy(paywallTriggerType = PaywallTriggerType.PremiumFeature) }
		}
	}

	fun captureEvent(name: String, properties: Map<String, Any>) {
		viewModelScope.launch {
			analytics.captureEvent(name, properties)
		}
	}

	fun screen(screenName: String, properties: Map<String, Any>? = null) {
		viewModelScope.launch {
			analytics.screen(screenName, properties)
		}
	}

	private suspend fun setNewOrUpdateAlarm(newAlarmData: AlarmData, oldAlarm: AlarmData?): AlarmData? {
		val alarmScheduledResult = withContext(NonCancellable) {
			startAlarmSeries(newAlarmData.copy(id = oldAlarm?.id ?: newAlarmData.id))
		}
		return alarmScheduledResult.fold(
			onSuccess = { savedAlarm ->
				val eventText = if (oldAlarm != null) "alarm_edited" else "new_alarm_set"
				analytics.captureEvent(
					eventText,
					mapOf(
						"alarmData" to savedAlarm.toString(),
						"oldAlarm" to oldAlarm.toString(),
					)
				)
				savedAlarm
			},
			onError = { error ->
				errorHandler.handleError(Result.Failure(error))
				logD("[AlarmPickerViewModel] error editing alarm: ${error.internalErrorMessage}")
				null
			}
		)
	}

	fun onRepeatDayClicked(day: DayOfWeek) {
		viewModelScope.launch {
			val isWeeklyRepeatPremium = analytics.featureFlagsData.value?.isWeeklyRepeatPremium ?: true
			if (!isWeeklyRepeatPremium || isPremium.value) {
				toggleRepeatDay(day)
			} else {
				_uiState.update {
					it.copy(
						paywallTriggerType = PaywallTriggerType.PremiumFeature,
						pendingRepeatDay = day
					)
				}
			}
		}
	}

	fun toggleRepeatDay(day: DayOfWeek) {
		val zoneId = ZoneId.systemDefault()
		_uiState.update { state ->
			val current = state.alarmData
			val currentSet = current.repeatDays?.toSet() ?: emptySet()
			val newSet = if (day in currentSet) currentSet - day else currentSet + day
			val newRepeatDays = RepeatDays.of(newSet)

			val targetDate = if (newRepeatDays == null) {
				LocalDate.now(zoneId)
			} else {
				newRepeatDays.nextRepeatDate(LocalDate.now(zoneId)) ?: LocalDate.now(zoneId)
			}
			val newStartMillis = current.startTime.withLocalDate(targetDate, zoneId)
			val newEndMillis = current.endTime.withLocalDate(targetDate, zoneId)

			val rebasedAlarm = current.copy(
				startTime = newStartMillis,
				endTime = newEndMillis,
				repeatDays = newRepeatDays
			)
			val corrected = rebasedAlarm.rollOverIfTimeIntervalPassed()
			state.copy(alarmData = corrected, validationResult = corrected.validate())
		}
		captureUiStateAndSendAnalytics(_uiState.value)
	}

	private fun observePremiumAccess() {
		viewModelScope.launch {
			entitlementManager.isPremium.collect { isPremium ->
				if (isPremium) {
					val pendingDay = _uiState.value.pendingRepeatDay
					val pendingSound = _uiState.value.pendingSound
					val pendingRingDuration = _uiState.value.pendingRingDuration

					if (pendingDay != null) toggleRepeatDay(pendingDay)
					if (pendingRingDuration != null) applyRingDuration(pendingRingDuration)
					if (pendingSound != null) {
						_selectedAlarmSound.value = pendingSound
						_uiState.update {
							it.copy(
								alarmData = it.alarmData.copy(sound = pendingSound.soundUri.toString()),
								soundSelectionCompletedGoBack = true
							)
						}
					}

					if (pendingDay != null || pendingSound != null || pendingRingDuration != null) {
						_uiState.update {
							it.copy(
								paywallTriggerType = null,
								pendingRepeatDay = null,
								pendingSound = null,
								pendingRingDuration = null
							)
						}
					}
				}
			}
		}
	}

	override fun onCleared() {
		super.onCleared()
		stopPreview()
		playAlarm.destroy()
	}

	private fun Long.truncatedToMinuteMillis(): Long =
		Instant.ofEpochMilli(this)
			.truncatedTo(ChronoUnit.MINUTES)
			.toEpochMilli()

	private fun Long.withLocalDate(date: LocalDate, zoneId: ZoneId): Long =
		Instant.ofEpochMilli(this)
			.atZone(zoneId)
			.withYear(date.year)
			.withMonth(date.monthValue)
			.withDayOfMonth(date.dayOfMonth)
			.truncatedTo(ChronoUnit.MINUTES)
			.toInstant()
			.toEpochMilli()
}