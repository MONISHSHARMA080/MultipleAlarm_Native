package com.coolApps.MultipleAlarmClock.presentation.navigation

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.coolApps.MultipleAlarmClock.data.paywall.OfferingState
import com.coolApps.MultipleAlarmClock.data.paywall.PaywallEvent
import com.coolApps.MultipleAlarmClock.data.paywall.PaywallTriggerType
import com.coolApps.MultipleAlarmClock.data.preferences.OnboardingFlow
import com.coolApps.MultipleAlarmClock.di.ApplicationContext
import com.coolApps.MultipleAlarmClock.domain.repository.BillingRepository
import com.coolApps.MultipleAlarmClock.domain.repository.UserPreferencesRepository
import com.coolApps.MultipleAlarmClock.presentation.logD
import com.coolApps.MultipleAlarmClock.util.Analytics
import com.coolApps.MultipleAlarmClock.util.TrialReminderScheduler
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.ContributesIntoMap
import dev.zacsweers.metro.Inject
import dev.zacsweers.metrox.viewmodel.ViewModelKey
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlin.random.Random

@Inject
@ViewModelKey
@ContributesIntoMap(AppScope::class)
class NavigationViewModel(
	private val userPreferencesRepository: UserPreferencesRepository,
	private val billingRepository: BillingRepository,
	private val analytics: Analytics,
	@ApplicationContext private val context: Context,
) : ViewModel() {

	val firstLaunchState: StateFlow<Boolean?> = userPreferencesRepository.firstLaunchStream
		.stateIn(
			scope = viewModelScope,
			started = SharingStarted.WhileSubscribed(5_000),
			initialValue = null,
		)

	private val _onboardingFlow = MutableStateFlow(OnboardingFlow.ONBOARDING_FLOW_UNSPECIFIED)
	val onboardingFlow: StateFlow<OnboardingFlow> = _onboardingFlow.asStateFlow()

	private val _pendingDeepLink = MutableStateFlow<Screen?>(null)
	val pendingDeepLink: StateFlow<Screen?> = _pendingDeepLink.asStateFlow()

	private val _paywallTriggerType = MutableStateFlow<PaywallTriggerType?>(null)
	val paywallTriggerType: StateFlow<PaywallTriggerType?> = _paywallTriggerType.asStateFlow()

	val isStartDestinationReady: Boolean
		get() {
			val isFirstLaunch = firstLaunchState.value ?: return false
			return !isFirstLaunch || onboardingFlow.value != OnboardingFlow.ONBOARDING_FLOW_UNSPECIFIED
		}

	init {
		viewModelScope.launch {
			if (userPreferencesRepository.getSettings().isFirstLaunch) selectOnboardingFlow()
		}
	}

	fun onDeepLink(screen: Screen) {
		_pendingDeepLink.value = screen
	}

	fun consumeDeepLink() {
		_pendingDeepLink.value = null
	}

	fun showPaywall(trigger: PaywallTriggerType) {
		_paywallTriggerType.value = trigger
	}

	fun dismissPaywall() {
		_paywallTriggerType.value = null
	}

	suspend fun selectOnboardingFlow(): OnboardingFlow {
		val stored = userPreferencesRepository.getSettings().onboardingFlow
		if (
			stored != OnboardingFlow.ONBOARDING_FLOW_UNSPECIFIED &&
			stored != OnboardingFlow.UNRECOGNIZED
		) {
			_onboardingFlow.value = stored
			return stored
		}
		val candidate = when (Random.nextInt(3)) {
			0 -> OnboardingFlow.ONBOARDING_FLOW_VARIANT_LONG
			1 -> OnboardingFlow.ONBOARDING_FLOW_VARIANT_V3
			else -> OnboardingFlow.ONBOARDING_FLOW_VARIANT_V4
		}
		val assigned = userPreferencesRepository.assignOnboardingFlowIfUnset(candidate)
		_onboardingFlow.value = assigned
		logD("onboarding flow: assigned $assigned")
		analytics.captureEvent("onboarding_variant_assigned", mapOf("variant" to assigned.name))
		return assigned
	}

	private val _offeringsByPlacement = MutableStateFlow<Map<String, OfferingState>>(emptyMap())
	val offeringsByPlacement: StateFlow<Map<String, OfferingState>> = _offeringsByPlacement.asStateFlow()

	fun requestPaywallOffering(trigger: PaywallTriggerType) {
		when (_offeringsByPlacement.value[trigger.placementId]) {
			is OfferingState.Loaded, OfferingState.Loading -> return
			OfferingState.Failed, null -> Unit
		}
		viewModelScope.launch {
			_offeringsByPlacement.update { it + (trigger.placementId to OfferingState.Loading) }
			val state = billingRepository.getOfferingForPlacement(trigger.placementId)
			_offeringsByPlacement.update { it + (trigger.placementId to state) }
		}
	}

	fun captureEvent(eventName: String, properties: Map<String, Any>) {
		viewModelScope.launch {
			analytics.captureEvent(eventName, properties)
		}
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

	fun screen(screenName: String, properties: Map<String, Any>? = null) {
		viewModelScope.launch {
			analytics.screen(screenName, properties)
		}
	}
}
