package com.coolApps.MultipleAlarmClock.presentation.onboarding.v3

import android.content.Context
import android.util.Log
import androidx.datastore.core.DataStore
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.coolApps.MultipleAlarmClock.data.paywall.OfferingState
import com.coolApps.MultipleAlarmClock.data.paywall.PaywallEvent
import com.coolApps.MultipleAlarmClock.data.paywall.PaywallTriggerType
import com.coolApps.MultipleAlarmClock.data.preferences.OnboardingFlow
import com.coolApps.MultipleAlarmClock.data.preferences.Settings
import com.coolApps.MultipleAlarmClock.data.preferences.copy
import com.coolApps.MultipleAlarmClock.presentation.util.Permissions.PermissionUtils
import com.coolApps.MultipleAlarmClock.util.Analytics
import com.coolApps.MultipleAlarmClock.util.TrialReminderScheduler
import com.revenuecat.purchases.Purchases
import com.revenuecat.purchases.PurchasesException
import com.revenuecat.purchases.awaitOfferings
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.ContributesIntoMap
import dev.zacsweers.metrox.viewmodel.ViewModelKey
import com.coolApps.MultipleAlarmClock.di.ApplicationContext
import dev.zacsweers.metro.Inject
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch


@Inject
@ViewModelKey
@ContributesIntoMap(AppScope::class)
class OnboardingViewModel3(
	val analytics: Analytics,
	private val settingsDataStore: DataStore<Settings>,
	@ApplicationContext val context: Context
) : ViewModel() {

	private val _displayState = MutableStateFlow(OnboardingUiState3())

	val displayState: StateFlow<OnboardingUiState3> = _displayState.asStateFlow()

	init {
		viewModelScope.launch {
			assignOnboardingFlow()
			refreshPermissions()
		}
		viewModelScope.launch(Dispatchers.IO) {
			fetchOnboardingEndOffering()
		}
	}

	private suspend fun assignOnboardingFlow() {
		val stored = settingsDataStore.data.first().onboardingFlow
		if (stored == OnboardingFlow.ONBOARDING_FLOW_UNSPECIFIED) return
		logD("onboarding flow: assigned $stored")
		_displayState.update { it.copy(onboardingFlow = stored) }
	}

	private val _onboardingOffering = MutableStateFlow<OfferingState>(OfferingState.Loading)

	val onboardingOffering: StateFlow<OfferingState> = _onboardingOffering.asStateFlow()

	private suspend fun fetchOnboardingEndOffering() {
		try {
			val offerings = Purchases.sharedInstance.awaitOfferings()
			// Placement offering first; `current` as fallback (covers the
			// case before the placement has any "for all other cases" rule).
			val serving = offerings
				.getCurrentOfferingForPlacement(PaywallTriggerType.OnboardingEnd.placementId)
				?: offerings.current
			logD("Paywall: offering(${PaywallTriggerType.OnboardingEnd.placementId}) = ${serving?.identifier ?: "none"}, serving:$serving, offerings:$offerings")
			_onboardingOffering.value = OfferingState.Loaded(serving)
		} catch (e: PurchasesException) {
			logD("Paywall: failed to fetch offerings for ${PaywallTriggerType.OnboardingEnd.placementId}: $e")
			_onboardingOffering.value = OfferingState.Failed
		}
	}

	fun refreshPermissions() {
		val missing = PermissionUtils.getRequiredPermissionSteps(context)
		val allCriticalGranted = PermissionUtils.allCriticalPermissionsGranted(context)
		_displayState.update { it.copy(missingSteps = missing, allCriticalGranted = allCriticalGranted ) }
	}

	private var selectedStruggles = emptySet<String>()
	private var selectedProfile: String? = null
	private val navigationBackStack = mutableListOf<DisplaySate3>()

	fun onStrugglesSelected(struggles: Set<String>) {
		selectedStruggles = struggles
	}

	fun onProfileSelected(profile: String?) {
		selectedProfile = profile
	}

	fun onNextClicked()  {
		val currentStep = _displayState.value.displaySate.name
		analytics.captureEvent("onboarding_next_clicked", mapOf("step" to currentStep, "onBoardingUiState" to displayState.value.toString() ))

		if (_displayState.value.displaySate == DisplaySate3.UserStruggles && selectedStruggles.isNotEmpty()) {
			analytics.captureEvent("onboarding_struggles_submitted", mapOf("struggles" to selectedStruggles.toList()))
		}
		if (_displayState.value.displaySate == DisplaySate3.UserProfile) {
			selectedProfile?.let {analytics.captureEvent("onboarding_profile_submitted", mapOf("profile" to it))   }
		}
		dispatchNavigationAction(OnboardingNavigationAction.Next)
	}


	fun onPreviousClicked()  {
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
				logD("hard paywall enabled ${analytics.featureFlagsData.value?.isHardPaywallEnabled} nextStep: $nextStep")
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
		currentStep: DisplaySate3,
		isHardPaywallEnabled: Boolean,
	): DisplaySate3 {
		return when (currentStep) {
			DisplaySate3.Problem -> DisplaySate3.UserStruggles
			DisplaySate3.UserStruggles -> DisplaySate3.UserProfile
			DisplaySate3.UserProfile -> DisplaySate3.Permission
			DisplaySate3.Permission -> if (isHardPaywallEnabled) DisplaySate3.PrePaywall else DisplaySate3.OnboardingPaywall
			DisplaySate3.PrePaywall -> DisplaySate3.OnboardingPaywall
			DisplaySate3.OnboardingPaywall -> DisplaySate3.OnboardingPaywall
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



	  fun finishedOnboarding(){
		 analytics.captureEvent("onboarding_finished", emptyMap())
		 viewModelScope.launch {
			 settingsDataStore.updateData { data ->
				 if (data.installEpochTimeMs == 0L){
					 data.copy {
						 isFirstLaunch = false
						 installEpochTimeMs = System.currentTimeMillis()
					 }
				 }else{
					 data.copy {
						 isFirstLaunch = false
					 }
				 }
			 }
		 }
	}
	private fun logD(msg: String){
		Log.d("AAAAA", "[OnboardingViewModel3] $msg")
	}
}
