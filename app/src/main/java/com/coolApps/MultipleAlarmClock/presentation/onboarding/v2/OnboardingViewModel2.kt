package com.coolApps.MultipleAlarmClock.presentation.onboarding.v2

import android.content.Context
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.coolApps.MultipleAlarmClock.data.paywall.OfferingState
import com.coolApps.MultipleAlarmClock.data.paywall.PaywallEvent
import com.coolApps.MultipleAlarmClock.data.paywall.PaywallTriggerType
import com.coolApps.MultipleAlarmClock.data.preferences.OnboardingFlow
import com.coolApps.MultipleAlarmClock.di.ApplicationContext
import com.coolApps.MultipleAlarmClock.domain.repository.BillingRepository
import com.coolApps.MultipleAlarmClock.domain.repository.UserPreferencesRepository
import com.coolApps.MultipleAlarmClock.presentation.util.Permissions.PermissionUtils
import com.coolApps.MultipleAlarmClock.util.Analytics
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

@Inject
@ViewModelKey
@ContributesIntoMap(AppScope::class)
class OnboardingViewModel2(
	val analytics: Analytics,
	private val userPreferencesRepository: UserPreferencesRepository,
	private val billingRepository: BillingRepository,
	@ApplicationContext val context: Context,
) : ViewModel() {

	private val _displayState = MutableStateFlow(OnboardingUiState2())
	val displayState: StateFlow<OnboardingUiState2> = _displayState.asStateFlow()

	private val _onboardingOffering = MutableStateFlow<OfferingState>(OfferingState.Loading)
	val onboardingOffering: StateFlow<OfferingState> = _onboardingOffering.asStateFlow()

	init {
		viewModelScope.launch {
			assignOnboardingFlow()
			refreshPermissions()
			_onboardingOffering.value = billingRepository.getOfferingForPlacement(
				PaywallTriggerType.OnboardingEnd.placementId
			)
		}
	}

	private suspend fun assignOnboardingFlow() {
		val stored = userPreferencesRepository.getSettings().onboardingFlow
		if (stored == OnboardingFlow.ONBOARDING_FLOW_UNSPECIFIED) return
		logD("onboarding flow: assigned $stored")
		_displayState.update { it.copy(onboardingFlow = stored) }
	}

	fun refreshPermissions() {
		val missing = PermissionUtils.getRequiredPermissionSteps(context)
		val allCriticalGranted = PermissionUtils.allCriticalPermissionsGranted(context)
		_displayState.update { it.copy(missingSteps = missing, allCriticalGranted = allCriticalGranted) }
	}

	private var selectedStruggles = emptySet<String>()
	private var selectedProfile: String? = null
	private val navigationBackStack = mutableListOf<DisplaySate2>()

	fun onStrugglesSelected(struggles: Set<String>) {
		selectedStruggles = struggles
	}

	fun onProfileSelected(profile: String?) {
		selectedProfile = profile
	}

	fun onNextClicked() {
		val currentStep = _displayState.value.displaySate.name
		analytics.captureEvent("onboarding_next_clicked", mapOf("step" to currentStep, "onBoardingUiState" to displayState.value.toString()))

		if (_displayState.value.displaySate == DisplaySate2.UserStruggles && selectedStruggles.isNotEmpty()) {
			analytics.captureEvent("onboarding_struggles_submitted", mapOf("struggles" to selectedStruggles.toList()))
		}
		if (_displayState.value.displaySate == DisplaySate2.UserProfile) {
			selectedProfile?.let { analytics.captureEvent("onboarding_profile_submitted", mapOf("profile" to it)) }
		}
		dispatchNavigationAction(OnboardingNavigationAction.Next)
	}

	fun onPreviousClicked() {
		val currentStep = _displayState.value.displaySate.name
		analytics.captureEvent("onboarding_previous_clicked", mapOf("step" to currentStep))
		dispatchNavigationAction(OnboardingNavigationAction.Back)
	}

	private fun dispatchNavigationAction(action: OnboardingNavigationAction) {
		when (action) {
			OnboardingNavigationAction.Back -> navigateBack()
			OnboardingNavigationAction.Next -> {
				val currentStep = _displayState.value.displaySate
				val nextStep = reduceNavigation(
					currentStep = currentStep,
					isHardPaywallEnabled = analytics.featureFlagsData.value?.isHardPaywallEnabled == true,
				)
				if (nextStep != currentStep) {
					navigationBackStack += currentStep
					_displayState.update { it.copy(displaySate = nextStep) }
				}
			}
		}
	}

	private fun navigateBack() {
		val previousStep = navigationBackStack.removeLastOrNull() ?: return
		_displayState.update { it.copy(displaySate = previousStep) }
	}

	private fun reduceNavigation(
		currentStep: DisplaySate2,
		isHardPaywallEnabled: Boolean,
	): DisplaySate2 {
		return when (currentStep) {
			DisplaySate2.Problem -> DisplaySate2.UserStruggles
			DisplaySate2.UserStruggles -> DisplaySate2.UserProfile
			DisplaySate2.UserProfile -> DisplaySate2.Permission
			DisplaySate2.Permission -> if (isHardPaywallEnabled) DisplaySate2.PrePaywall else DisplaySate2.OnboardingPaywall
			DisplaySate2.PrePaywall -> DisplaySate2.OnboardingPaywall
			DisplaySate2.OnboardingPaywall -> DisplaySate2.OnboardingPaywall
		}
	}

	private sealed interface OnboardingNavigationAction {
		data object Next : OnboardingNavigationAction
		data object Back : OnboardingNavigationAction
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

	fun finishedOnboarding() {
		analytics.captureEvent("onboarding_finished", emptyMap())
		viewModelScope.launch {
			userPreferencesRepository.markOnboardingFinished(System.currentTimeMillis())
		}
	}

	private fun logD(msg: String) {
		Log.d("AAAAA", "[OnboardingViewModel2] $msg")
	}
}
