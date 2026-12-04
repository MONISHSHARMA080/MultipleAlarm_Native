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
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.compose.dropUnlessResumed
import androidx.lifecycle.viewmodel.navigation3.rememberViewModelStoreNavEntryDecorator
import androidx.navigation3.runtime.EntryProviderScope
import androidx.navigation3.runtime.NavKey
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
import com.coolApps.MultipleAlarmClock.data.paywall.PaywallEvent
import com.coolApps.MultipleAlarmClock.presentation.onboarding.flow5.QuickSetV5OnboardingScreen
import com.coolApps.MultipleAlarmClock.presentation.onboarding.v1.ExpressiveOnboardingV1Screen
import com.coolApps.MultipleAlarmClock.presentation.onboarding.v2.ExpressiveOnboardingV2Screen
import com.coolApps.MultipleAlarmClock.presentation.onboarding.v3.ExpressiveOnboardingV3Screen
import com.coolApps.MultipleAlarmClock.presentation.onboarding.v4.ExpressiveOnboardingV4Screen
import com.coolApps.MultipleAlarmClock.presentation.onboarding.v5.ExpressiveOnboardingV5Screen
import com.coolApps.MultipleAlarmClock.presentation.picker.EditAlarmFlowScreen
import com.coolApps.MultipleAlarmClock.presentation.picker.NewAlarmFlowScreen
import com.coolApps.MultipleAlarmClock.presentation.settings.PremiumPaywallDialog
import com.coolApps.MultipleAlarmClock.presentation.settings.SettingsScreen
import com.revenuecat.purchases.ui.revenuecatui.Paywall
import com.revenuecat.purchases.ui.revenuecatui.PaywallOptions
import com.revenuecat.purchases.ui.revenuecatui.customercenter.CustomerCenter

@OptIn(ExperimentalSharedTransitionApi::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun NavigationStack(
	navViewModel: NavigationViewModel,
	deepLinkEvent: DeepLinkEvent?,
	onConsumeDeepLink: () -> Unit,
) {
	val isFirstLaunch by navViewModel.firstLaunchState.collectAsStateWithLifecycle()
	val onboardingFlow by navViewModel.onboardingFlow.collectAsStateWithLifecycle()
	if (isFirstLaunch == null) return
	if (isFirstLaunch == true && onboardingFlow == OnboardingFlow.ONBOARDING_FLOW_UNSPECIFIED) return

	val initialScreen = deepLinkEvent?.screen
	val startKeys = remember(isFirstLaunch, onboardingFlow) {
		buildStartKeys(
			initialDeepLink = initialScreen,
			isFirstLaunch = isFirstLaunch == true,
			onboardingFlow = onboardingFlow,
		)
	}
	val backStack = rememberNavBackStack(*startKeys.toTypedArray())
	val latestOnDeepLinkConsumed by rememberUpdatedState(onConsumeDeepLink)

	val popBackStack: () -> Unit = {
		if (backStack.size > 1) backStack.removeLastOrNull()
	}
	val navigateHome: () -> Unit = {
		backStack.clear()
		backStack.add(Screen.AlarmContainer)
	}

	var paywallTriggerType by remember { mutableStateOf<PaywallTriggerType?>(null) }
	val offeringsByPlacement by navViewModel.offeringsByPlacement.collectAsStateWithLifecycle()
	val billingState = paywallTriggerType
		?.let { trigger -> offeringsByPlacement[trigger.placementId] }
		?: OfferingState.Loading

	LaunchedEffect(deepLinkEvent) {
		val event = deepLinkEvent ?: return@LaunchedEffect
		val target = event.screen
		if (backStack.lastOrNull() != target) {
			backStack.clear()
			backStack.add(Screen.AlarmContainer)
			if (target != Screen.AlarmContainer) {
				backStack.add(target)
			}
		}
		latestOnDeepLinkConsumed()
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
			OfferingState.Loading -> Unit
		}
	}

	Surface(
		modifier = Modifier.fillMaxSize(),
		color = MaterialTheme.colorScheme.background,
	) {
		SharedTransitionLayout {
			val sharedTransitionScope = this
			NavDisplay(
				backStack = backStack,
				onBack = popBackStack,
				entryDecorators = listOf(
					rememberSaveableStateHolderNavEntryDecorator(),
					rememberViewModelStoreNavEntryDecorator(),
					rememberResultEventBusNavEntryDecorator(),
				),
				transitionSpec = { NavTransitions.forward() },
				popTransitionSpec = { NavTransitions.pop() },
				predictivePopTransitionSpec = { NavTransitions.pop() },
				entryProvider = entryProvider {
					registerOnboardingEntries(
						onShowPaywall = { paywallTriggerType = it },
						onNavigateHome = navigateHome,
					)
					entry<Screen.SettingsScreen> {
						val onBack = dropUnlessResumed { popBackStack() }
						val onOpenCustomerCenter = dropUnlessResumed {
							backStack.add(Screen.CustomerCenter)
						}
						SettingsScreen(
							onNavigateBack = onBack,
							onShowPaywall = { paywallTriggerType = it },
							onNavigateToCustomerCenter = onOpenCustomerCenter,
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
						},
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
							animatedVisibilityScope = LocalNavAnimatedContentScope.current,
						)
					}
					entry<Screen.AlarmEditRoute>(
						metadata = NavDisplay.transitionSpec {
							AlarmScreenEnterTransition togetherWith AlarmScreenExitTransition
						} + NavDisplay.popTransitionSpec {
							AlarmScreenEnterTransition togetherWith AlarmScreenExitTransition
						} + NavDisplay.predictivePopTransitionSpec {
							AlarmScreenEnterTransition togetherWith AlarmScreenExitTransition
						},
					) { key ->
						val onClose = dropUnlessResumed { popBackStack() }
						EditAlarmFlowScreen(
							alarmData = key.alarmData,
							onCloseFlow = onClose,
							onShowPaywall = { paywallTriggerType = it },
							sharedTransitionScope = sharedTransitionScope,
							animatedVisibilityScope = LocalNavAnimatedContentScope.current,
						)
					}
					entry<Screen.AlarmCreateRoute> {
						val onClose = dropUnlessResumed { popBackStack() }
						NewAlarmFlowScreen(
							onCloseFlow = onClose,
							onShowPaywall = { paywallTriggerType = it },
						)
					}
					entry<Screen.Paywall> {
						val onDismiss = dropUnlessResumed { popBackStack() }
						Paywall(
							options = PaywallOptions.Builder(
								dismissRequest = onDismiss,
							).build(),
						)
					}
					entry<Screen.CustomerCenter> {
						val onDismiss = dropUnlessResumed { popBackStack() }
						CustomerCenter(onDismiss = onDismiss)
					}
				},
			)
		}
	}

	PaywallOverlay(
		isVisible = paywallTriggerType != null,
		billingState = billingState,
		onEvent = navViewModel::onPaywallEvent,
		onDismiss = {
			val isOnboardingEnd = paywallTriggerType == PaywallTriggerType.OnboardingEnd
			paywallTriggerType = null
			navViewModel.captureEvent("paywall_dismissed", emptyMap())
			if (isOnboardingEnd) {
				navigateHome()
			}
		},
	)
}

private fun buildStartKeys(
	initialDeepLink: Screen?,
	isFirstLaunch: Boolean,
	onboardingFlow: OnboardingFlow,
): List<Screen> = when {
	initialDeepLink != null && initialDeepLink != Screen.AlarmContainer ->
		listOf(Screen.AlarmContainer, initialDeepLink)
	initialDeepLink != null -> listOf(initialDeepLink)
	isFirstLaunch -> listOf(onboardingScreenFor(onboardingFlow))
	else -> listOf(Screen.AlarmContainer)
}

private fun onboardingScreenFor(onboardingFlow: OnboardingFlow): Screen = when (onboardingFlow) {
	OnboardingFlow.ONBOARDING_FLOW_VARIANT_SHORT -> Screen.OnboardingScreen2
	OnboardingFlow.ONBOARDING_FLOW_VARIANT_V3 -> Screen.OnboardingScreen3
	OnboardingFlow.ONBOARDING_FLOW_VARIANT_V4 -> Screen.OnboardingScreen4
	OnboardingFlow.ONBOARDING_FLOW_VARIANT_V5 -> Screen.OnboardingScreen5
	else -> Screen.OnboardingScreen
}

private fun EntryProviderScope<NavKey>.registerOnboardingEntries(
	onShowPaywall: (PaywallTriggerType) -> Unit,
	onNavigateHome: () -> Unit,
) {
	entry<Screen.OnboardingScreen> {
		WaveHookOnboardingScreen(
			onShowPaywall = onShowPaywall,
			onNavigateHome = onNavigateHome,
		)
	}
	entry<Screen.OnboardingScreen2> {
		CascadeOnboardingScreen(
			onShowPaywall = onShowPaywall,
			onNavigateHome = onNavigateHome,
		)
	}
	entry<Screen.OnboardingScreen3> {
		StretchMorningOnboardingScreen(
			onShowPaywall = onShowPaywall,
			onNavigateHome = onNavigateHome,
		)
	}
	entry<Screen.OnboardingScreen4> {
		DawnArchitectOnboardingScreen(
			onShowPaywall = onShowPaywall,
			onNavigateHome = onNavigateHome,
		)
	}
	entry<Screen.OnboardingScreen5> {
		QuickSetV5OnboardingScreen(
			onShowPaywall = onShowPaywall,
			onNavigateHome = onNavigateHome,
		)
	}
	entry<Screen.OnboardingScreenB1> {
		ExpressiveOnboardingV1Screen(onFinish = onNavigateHome)
	}
	entry<Screen.OnboardingScreenB2> {
		ExpressiveOnboardingV2Screen(onFinish = onNavigateHome)
	}
	entry<Screen.OnboardingScreenB3> {
		ExpressiveOnboardingV3Screen(onFinish = onNavigateHome)
	}
	entry<Screen.OnboardingScreenB4> {
		ExpressiveOnboardingV4Screen(onFinish = onNavigateHome)
	}
	entry<Screen.OnboardingScreenB5> {
		ExpressiveOnboardingV5Screen(onFinish = onNavigateHome)
	}
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun PaywallOverlay(
	isVisible: Boolean,
	billingState: OfferingState,
	onEvent: (PaywallEvent) -> Unit,
	onDismiss: () -> Unit,
) {
	AnimatedVisibility(
		visible = isVisible,
		enter = slideInVertically(
			animationSpec = MaterialTheme.motionScheme.defaultSpatialSpec(),
			initialOffsetY = { it },
		) + fadeIn(
			animationSpec = MaterialTheme.motionScheme.defaultEffectsSpec(),
		),
		exit = slideOutVertically(
			animationSpec = MaterialTheme.motionScheme.defaultSpatialSpec(),
			targetOffsetY = { it },
		) + fadeOut(
			animationSpec = MaterialTheme.motionScheme.defaultEffectsSpec(),
		),
	) {
		when (billingState) {
			is OfferingState.Loaded -> {
				val offering = billingState.offering
				if (offering != null) {
					PremiumPaywallDialog(
						isPlus = false,
						offering = offering,
						onEvent = onEvent,
						onDismiss = onDismiss,
					)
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
		contentAlignment = Alignment.Center,
	) {
		CircularWavyProgressIndicator()
	}
}
