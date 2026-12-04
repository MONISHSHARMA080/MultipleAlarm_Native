package com.coolApps.MultipleAlarmClock.presentation.navigation

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.SharedTransitionLayout
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.CircularWavyProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.compose.dropUnlessResumed
import androidx.lifecycle.viewmodel.navigation3.rememberViewModelStoreNavEntryDecorator
import androidx.navigation3.runtime.entryProvider
import androidx.navigation3.runtime.rememberNavBackStack
import androidx.navigation3.runtime.rememberSaveableStateHolderNavEntryDecorator
import androidx.navigation3.runtime.result.rememberResultEventBusNavEntryDecorator
import androidx.navigation3.ui.LocalNavAnimatedContentScope
import androidx.navigation3.ui.NavDisplay
import com.coolApps.MultipleAlarmClock.data.local.AlarmData
import com.coolApps.MultipleAlarmClock.data.paywall.OfferingState
import com.coolApps.MultipleAlarmClock.data.paywall.PaywallTriggerType
import com.coolApps.MultipleAlarmClock.data.preferences.OnboardingFlow
import com.coolApps.MultipleAlarmClock.presentation.AlarmScreenEnterTransition
import com.coolApps.MultipleAlarmClock.presentation.AlarmScreenExitTransition
import com.coolApps.MultipleAlarmClock.presentation.home.AlarmContainer
import com.coolApps.MultipleAlarmClock.presentation.onboarding.flow1.WaveHookOnboardingScreen
import com.coolApps.MultipleAlarmClock.presentation.onboarding.flow2.CascadeOnboardingScreen
import com.coolApps.MultipleAlarmClock.presentation.onboarding.flow3.StretchMorningOnboardingScreen
import com.coolApps.MultipleAlarmClock.presentation.onboarding.flow4.DawnArchitectOnboardingScreen
import com.coolApps.MultipleAlarmClock.presentation.onboarding.flow5.QuickSetV5OnboardingScreen
import com.coolApps.MultipleAlarmClock.presentation.onboarding.v1.OnboardingScreen
import com.coolApps.MultipleAlarmClock.presentation.onboarding.v2.OnboardingScreen2
import com.coolApps.MultipleAlarmClock.presentation.onboarding.v3.OnboardingScreen3
import com.coolApps.MultipleAlarmClock.presentation.onboarding.v4.OnboardingScreen4
import com.coolApps.MultipleAlarmClock.presentation.onboarding.v5.OnboardingScreen5
import com.coolApps.MultipleAlarmClock.presentation.picker.EditAlarmFlowScreen
import com.coolApps.MultipleAlarmClock.presentation.picker.NewAlarmFlowScreen
import com.coolApps.MultipleAlarmClock.presentation.settings.PremiumPaywallDialog
import com.coolApps.MultipleAlarmClock.presentation.settings.SettingsScreen
import com.revenuecat.purchases.ui.revenuecatui.Paywall
import com.revenuecat.purchases.ui.revenuecatui.PaywallOptions
import com.revenuecat.purchases.ui.revenuecatui.customercenter.CustomerCenter

@OptIn(ExperimentalSharedTransitionApi::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable fun NavigationStack(navViewModel: NavigationViewModel, deepLinkScreen: Screen?, deepLinkVersion: Int = 0) {
	val isFirstLaunch by navViewModel.firstLaunchState.collectAsStateWithLifecycle()
	val onboardingFlow by navViewModel.onboardingFlow.collectAsStateWithLifecycle()
	if (isFirstLaunch == null) return
	if (isFirstLaunch == true && onboardingFlow == OnboardingFlow.ONBOARDING_FLOW_UNSPECIFIED) return

	val startKeys = remember(deepLinkScreen, isFirstLaunch, onboardingFlow) {
		when {
			deepLinkScreen != null && deepLinkScreen != Screen.AlarmContainer ->
				listOf(Screen.AlarmContainer, deepLinkScreen)
			deepLinkScreen != null -> listOf(deepLinkScreen)
			isFirstLaunch == true -> listOf(
				when (onboardingFlow) {
					OnboardingFlow.ONBOARDING_FLOW_VARIANT_SHORT -> Screen.OnboardingScreen2
					OnboardingFlow.ONBOARDING_FLOW_VARIANT_V3 -> Screen.OnboardingScreen3
					OnboardingFlow.ONBOARDING_FLOW_VARIANT_V4 -> Screen.OnboardingScreen4
					OnboardingFlow.ONBOARDING_FLOW_VARIANT_V5 -> Screen.OnboardingScreen5
					else -> Screen.OnboardingScreen
				}
			)
			else -> listOf<Screen>(Screen.AlarmContainer)
		}
	}
	val backStack = rememberNavBackStack(*startKeys.toTypedArray())

	val popBackStack: () -> Unit = {
		if (backStack.size > 1) backStack.removeLastOrNull()
	}
	val navigateToHome: () -> Unit = {
		backStack.clear()
		backStack.add(Screen.AlarmContainer)
	}

	var paywallTriggerType by remember { mutableStateOf<PaywallTriggerType?>(null) }
	val offeringsByPlacement by navViewModel.offeringsByPlacement.collectAsStateWithLifecycle()

	val billingState = paywallTriggerType
		?.let { trigger -> offeringsByPlacement[trigger.placementId] }
		?: OfferingState.Loading

	LaunchedEffect(isFirstLaunch) {
		if (isFirstLaunch == false && deepLinkScreen == null) {
			navigateToHome()
		}
	}
	LaunchedEffect(deepLinkVersion) {
		if (deepLinkVersion > 0 && deepLinkScreen != null) {
			backStack.clear()
			if (deepLinkScreen != Screen.AlarmContainer) {
				backStack.add(Screen.AlarmContainer)
			}
			backStack.add(deepLinkScreen)
		}
	}
	val currentScreen = backStack.lastOrNull() as? Screen
	LaunchedEffect(currentScreen) {
		currentScreen?.let { navViewModel.screen(it.screenName) }
	}
	LaunchedEffect(paywallTriggerType) {
		val trigger = paywallTriggerType ?: return@LaunchedEffect
		navViewModel.screen("Paywall", mapOf("placement" to trigger.placementId))
		navViewModel.requestPaywallOffering(trigger)
	}
	LaunchedEffect(billingState) {
		when (billingState) {
			is OfferingState.Loaded -> if (billingState.offering == null) paywallTriggerType = null
			OfferingState.Failed -> paywallTriggerType = null
			OfferingState.Loading -> {}
		}
	}
	Surface(
		modifier = Modifier.fillMaxSize(),
		color = MaterialTheme.colorScheme.background
	) {

		SharedTransitionLayout {
			val sharedTransitionScope = this

			NavDisplay(
				backStack = backStack,
				onBack = popBackStack,

				entryDecorators = listOf(
					rememberSaveableStateHolderNavEntryDecorator(),
					rememberViewModelStoreNavEntryDecorator(),
					rememberResultEventBusNavEntryDecorator()
				),

				transitionSpec = { NavTransitions.forward() },
				popTransitionSpec = { NavTransitions.pop() },
				predictivePopTransitionSpec = { NavTransitions.pop() },

				entryProvider = entryProvider {

					entry<Screen.OnboardingScreen> {
						WaveHookOnboardingScreen(
							onNavigateHome = navigateToHome,
							onShowPaywall = { paywallTriggerType = it },
						)
					}

					entry<Screen.OnboardingScreen2> {
						CascadeOnboardingScreen(
							onNavigateHome = navigateToHome,
							onShowPaywall = { paywallTriggerType = it },
						)
					}

					entry<Screen.OnboardingScreen3> {
						StretchMorningOnboardingScreen(
							onNavigateHome = navigateToHome,
							onShowPaywall = { paywallTriggerType = it },
						)
					}

					entry<Screen.OnboardingScreen4> {
						DawnArchitectOnboardingScreen(
							onNavigateHome = navigateToHome,
							onShowPaywall = { paywallTriggerType = it },
						)
					}

					entry<Screen.OnboardingScreen5> {
						QuickSetV5OnboardingScreen(
							onNavigateHome = navigateToHome,
							onShowPaywall = { paywallTriggerType = it },
						)
					}

					entry<Screen.OnboardingScreenB1> {
						OnboardingScreen(onFinish = navigateToHome)
					}

					entry<Screen.OnboardingScreenB2> {
						OnboardingScreen2(onFinish = navigateToHome)
					}

					entry<Screen.OnboardingScreenB3> {
						OnboardingScreen3(onFinish = navigateToHome)
					}

					entry<Screen.OnboardingScreenB4> {
						OnboardingScreen4(onFinish = navigateToHome)
					}

					entry<Screen.OnboardingScreenB5> {
						OnboardingScreen5(onFinish = navigateToHome)
					}

					entry<Screen.SettingsScreen> {
						val onBack = dropUnlessResumed { popBackStack() }
						val onOpenCustomerCenter = dropUnlessResumed {
							backStack.add(Screen.CustomerCenter)
						}
						SettingsScreen(
							onNavigateBack = onBack,
							onShowPaywall = {
								paywallTriggerType = it
							},
							onNavigateToCustomerCenter = onOpenCustomerCenter
						)
					}

					entry<Screen.AlarmContainer>(
						metadata = NavDisplay.popTransitionSpec {
							if (initialState.key is Screen.AlarmEditRoute) {
								AlarmScreenEnterTransition togetherWith AlarmScreenExitTransition
							} else null
						} + NavDisplay.predictivePopTransitionSpec {
							if (initialState.key is Screen.AlarmEditRoute) {
								AlarmScreenEnterTransition togetherWith AlarmScreenExitTransition
							} else null
						}
					) {
						val lifecycleOwner = LocalLifecycleOwner.current
						val onNavigateToEdit = remember(lifecycleOwner, backStack) {
							{ alarm: AlarmData ->
								if (lifecycleOwner.lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)) {
									backStack.add(Screen.AlarmEditRoute(alarm))
								}
							}
						}
						val onNavigateToCreate = dropUnlessResumed {
							backStack.add(Screen.AlarmCreateRoute)
						}
						val onNavigateToSettings = dropUnlessResumed {
							backStack.add(Screen.SettingsScreen)
						}
						AlarmContainer(
							onNavigateToEdit = onNavigateToEdit,
							onNavigateToCreate = onNavigateToCreate,
							onNavigateToSettings = onNavigateToSettings,
							sharedTransitionScope = sharedTransitionScope,
							animatedVisibilityScope = LocalNavAnimatedContentScope.current
						)
					}

					entry<Screen.AlarmEditRoute>(
						metadata = NavDisplay.transitionSpec {
							AlarmScreenEnterTransition togetherWith AlarmScreenExitTransition
						} + NavDisplay.popTransitionSpec {
							AlarmScreenEnterTransition togetherWith AlarmScreenExitTransition
						} + NavDisplay.predictivePopTransitionSpec {
							AlarmScreenEnterTransition togetherWith AlarmScreenExitTransition
						}
					) { key ->
						val onClose = dropUnlessResumed { popBackStack() }
						EditAlarmFlowScreen(
							alarmData = key.alarmData,
							onCloseFlow = onClose,
							onShowPaywall = { paywallTriggerType = it },
							sharedTransitionScope = sharedTransitionScope,
							animatedVisibilityScope = LocalNavAnimatedContentScope.current
						)
					}

					entry<Screen.AlarmCreateRoute> {
						val onClose = dropUnlessResumed { popBackStack() }
						NewAlarmFlowScreen(
							onCloseFlow = onClose,
							onShowPaywall = { paywallTriggerType = it }
						)
					}

					entry<Screen.Paywall> {
						val onDismiss = dropUnlessResumed { popBackStack() }
						Paywall(
							options = PaywallOptions.Builder(
								dismissRequest = onDismiss
							).build()
						)
					}

					entry<Screen.CustomerCenter> {
						val onDismiss = dropUnlessResumed { popBackStack() }
						CustomerCenter(
							onDismiss = onDismiss
						)
					}
				}
			)
		}
	}
	AnimatedVisibility(
		paywallTriggerType != null,
		enter = slideInVertically(
			animationSpec = MaterialTheme.motionScheme.defaultSpatialSpec(),
			initialOffsetY = { it }
		) + fadeIn(
			animationSpec = MaterialTheme.motionScheme.defaultEffectsSpec()
		),
		exit = slideOutVertically(
			animationSpec = MaterialTheme.motionScheme.defaultSpatialSpec(),
			targetOffsetY = { it }
		) + fadeOut(
			animationSpec = MaterialTheme.motionScheme.defaultEffectsSpec()
		)
	) {
		when (billingState) {
			is OfferingState.Loaded -> {
				val offering = billingState.offering
				if (offering != null) {
					PremiumPaywallDialog(
						isPlus = false,
						offering = offering,
						onEvent = navViewModel::onPaywallEvent
					) {
						paywallTriggerType = null
						navViewModel.captureEvent("paywall_dismissed", emptyMap())
					}
				} else {
					PaywallLoaderScreen()
				}
			}
			OfferingState.Loading -> PaywallLoaderScreen()
			OfferingState.Failed -> Unit
		}
	}
}

@Composable
private fun PaywallLoaderScreen() {
	Box(
		modifier = Modifier.fillMaxSize(),
		contentAlignment = Alignment.Center
	) {
		CircularWavyProgressIndicator()
	}
}
