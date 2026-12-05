package com.coolApps.MultipleAlarmClock.presentation.navigation

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.SharedTransitionLayout
import androidx.compose.animation.SharedTransitionScope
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
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.compose.dropUnlessResumed
import androidx.lifecycle.viewmodel.navigation3.rememberViewModelStoreNavEntryDecorator
import androidx.navigation3.runtime.NavBackStack
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.runtime.entryProvider
import androidx.navigation3.runtime.rememberNavBackStack
import androidx.navigation3.runtime.rememberSaveableStateHolderNavEntryDecorator
import androidx.navigation3.runtime.result.rememberResultEventBusNavEntryDecorator
import androidx.navigation3.ui.LocalNavAnimatedContentScope
import androidx.navigation3.ui.NavDisplay
import com.coolApps.MultipleAlarmClock.data.local.AlarmData
import com.coolApps.MultipleAlarmClock.data.paywall.OfferingState
import com.coolApps.MultipleAlarmClock.data.paywall.PaywallEvent
import com.coolApps.MultipleAlarmClock.data.paywall.PaywallTriggerType
import com.coolApps.MultipleAlarmClock.data.preferences.OnboardingFlow
import com.coolApps.MultipleAlarmClock.presentation.AlarmScreenEnterTransition
import com.coolApps.MultipleAlarmClock.presentation.AlarmScreenExitTransition
import com.coolApps.MultipleAlarmClock.presentation.home.AlarmContainer
import com.coolApps.MultipleAlarmClock.presentation.onboarding.v4.OnboardingScreen4
import com.coolApps.MultipleAlarmClock.presentation.onboarding.v4.OnboardingStartVariant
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
	modifier: Modifier = Modifier,
) {
	val isFirstLaunch by navViewModel.firstLaunchState.collectAsStateWithLifecycle()
	val onboardingFlow by navViewModel.onboardingFlow.collectAsStateWithLifecycle()
	val pendingDeepLink by navViewModel.pendingDeepLink.collectAsStateWithLifecycle()
	val paywallTriggerType by navViewModel.paywallTriggerType.collectAsStateWithLifecycle()
	val offeringsByPlacement by navViewModel.offeringsByPlacement.collectAsStateWithLifecycle()

	if (isFirstLaunch == null) return
	if (isFirstLaunch == true && onboardingFlow == OnboardingFlow.ONBOARDING_FLOW_UNSPECIFIED) return

	val startKeys = remember(isFirstLaunch, onboardingFlow) {
		buildStartKeys(
			deepLinkScreen = pendingDeepLink,
			isFirstLaunch = isFirstLaunch == true,
			onboardingFlow = onboardingFlow,
		)
	}
	val backStack = rememberNavBackStack(*startKeys.toTypedArray())

	val billingState = paywallTriggerType
		?.let { trigger -> offeringsByPlacement[trigger.placementId] }
		?: OfferingState.Loading

	LaunchedEffect(pendingDeepLink) {
		val target = pendingDeepLink ?: return@LaunchedEffect
		applyDeepLink(backStack, target)
		navViewModel.consumeDeepLink()
	}

	LaunchedEffect(isFirstLaunch) {
		val current = backStack.lastOrNull() as? Screen
		if (isFirstLaunch == false && current != null && current.isOnboardingRoute()) {
			backStack.clear()
			backStack.add(Screen.AlarmContainer)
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
			is OfferingState.Loaded -> if (billingState.offering == null) navViewModel.dismissPaywall()
			OfferingState.Failed -> navViewModel.dismissPaywall()
			OfferingState.Loading -> Unit
		}
	}

	BackHandler(enabled = paywallTriggerType != null) {
		navViewModel.dismissPaywall()
		navViewModel.captureEvent("paywall_dismissed", emptyMap())
	}

	Box(modifier = modifier.fillMaxSize()) {
		Surface(
			modifier = Modifier.fillMaxSize(),
			color = MaterialTheme.colorScheme.background
		) {
			MainNavDisplay(
				backStack = backStack,
				onShowPaywall = navViewModel::showPaywall,
			)
		}

		PaywallOverlay(
			visible = paywallTriggerType != null,
			billingState = billingState,
			onPaywallEvent = navViewModel::onPaywallEvent,
			onDismiss = {
				navViewModel.dismissPaywall()
				navViewModel.captureEvent("paywall_dismissed", emptyMap())
			},
		)
	}
}

private fun buildStartKeys(
	deepLinkScreen: Screen?,
	isFirstLaunch: Boolean,
	onboardingFlow: OnboardingFlow,
): List<Screen> = when {
	deepLinkScreen != null && deepLinkScreen != Screen.AlarmContainer ->
		listOf(Screen.AlarmContainer, deepLinkScreen)
	deepLinkScreen != null -> listOf(deepLinkScreen)
	isFirstLaunch -> listOf(
		when (onboardingFlow) {
			OnboardingFlow.ONBOARDING_FLOW_VARIANT_V3 -> Screen.OnboardingScreen3
			OnboardingFlow.ONBOARDING_FLOW_VARIANT_V4 -> Screen.OnboardingScreen4
			else -> Screen.OnboardingScreen
		}
	)
	else -> listOf(Screen.AlarmContainer)
}

private fun applyDeepLink(backStack: NavBackStack<NavKey>, target: Screen) {
	if (backStack.lastOrNull() == target) return
	if (target == Screen.AlarmContainer) {
		backStack.clear()
		backStack.add(Screen.AlarmContainer)
	} else {
		if (backStack.firstOrNull() != Screen.AlarmContainer) {
			backStack.clear()
			backStack.add(Screen.AlarmContainer)
		}
		backStack.add(target)
	}
}

private fun Screen.isOnboardingRoute(): Boolean =
	this is Screen.OnboardingScreen ||
		this is Screen.OnboardingScreen3 ||
		this is Screen.OnboardingScreen4

@OptIn(ExperimentalSharedTransitionApi::class)
@Composable
private fun MainNavDisplay(
	backStack: NavBackStack<NavKey>,
	onShowPaywall: (PaywallTriggerType) -> Unit,
) {
	val popBackStack: () -> Unit = { if (backStack.size > 1) backStack.removeLastOrNull() }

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
				entry<Screen.OnboardingScreen> { OnboardingScreen4(startVariant = OnboardingStartVariant.ClassicProblem, onShowPaywall = onShowPaywall) }
				entry<Screen.OnboardingScreen3> { OnboardingScreen4(startVariant = OnboardingStartVariant.RepeatingAlarmProblem, onShowPaywall = onShowPaywall) }
				entry<Screen.OnboardingScreen4> { OnboardingScreen4(startVariant = OnboardingStartVariant.Direct, onShowPaywall = onShowPaywall) }
				entry<Screen.SettingsScreen> {
					SettingsScreen(
						onNavigateBack = dropUnlessResumed { popBackStack() },
						onShowPaywall = onShowPaywall,
						onNavigateToCustomerCenter = dropUnlessResumed { backStack.add(Screen.CustomerCenter) },
					)
				}
				entry<Screen.AlarmContainer>(metadata = alarmContainerPopMetadata()) {
					AlarmContainerNavEntry(backStack = backStack, sharedTransitionScope = sharedTransitionScope)
				}
				entry<Screen.AlarmEditRoute>(metadata = alarmEditTransitionMetadata()) { key ->
					EditAlarmFlowScreen(
						alarmData = key.alarmData,
						onCloseFlow = dropUnlessResumed { popBackStack() },
						onShowPaywall = onShowPaywall,
						sharedTransitionScope = sharedTransitionScope,
						animatedVisibilityScope = LocalNavAnimatedContentScope.current,
					)
				}
				entry<Screen.AlarmCreateRoute> { NewAlarmFlowScreen(onCloseFlow = dropUnlessResumed { popBackStack() }, onShowPaywall = onShowPaywall) }
				entry<Screen.Paywall> { Paywall(options = PaywallOptions.Builder(dismissRequest = dropUnlessResumed { popBackStack() }).build()) }
				entry<Screen.CustomerCenter> { CustomerCenter(onDismiss = dropUnlessResumed { popBackStack() }) }
			},
		)
	}
}

private fun alarmContainerPopMetadata() =
	NavDisplay.popTransitionSpec {
		if (initialState.key is Screen.AlarmEditRoute) {
			AlarmScreenEnterTransition togetherWith AlarmScreenExitTransition
		} else null
	} + NavDisplay.predictivePopTransitionSpec {
		if (initialState.key is Screen.AlarmEditRoute) {
			AlarmScreenEnterTransition togetherWith AlarmScreenExitTransition
		} else null
	}

private fun alarmEditTransitionMetadata() =
	NavDisplay.transitionSpec {
		AlarmScreenEnterTransition togetherWith AlarmScreenExitTransition
	} + NavDisplay.popTransitionSpec {
		AlarmScreenEnterTransition togetherWith AlarmScreenExitTransition
	} + NavDisplay.predictivePopTransitionSpec {
		AlarmScreenEnterTransition togetherWith AlarmScreenExitTransition
	}

@OptIn(ExperimentalSharedTransitionApi::class)
@Composable
private fun AlarmContainerNavEntry(
	backStack: NavBackStack<NavKey>,
	sharedTransitionScope: SharedTransitionScope,
) {
	val lifecycleOwner = LocalLifecycleOwner.current
	val onNavigateToEdit = remember(lifecycleOwner, backStack) {
		{ alarm: AlarmData ->
			if (lifecycleOwner.lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)) {
				backStack.add(Screen.AlarmEditRoute(alarm))
			}
		}
	}
	AlarmContainer(
		onNavigateToEdit = onNavigateToEdit,
		onNavigateToCreate = dropUnlessResumed { backStack.add(Screen.AlarmCreateRoute) },
		onNavigateToSettings = dropUnlessResumed { backStack.add(Screen.SettingsScreen) },
		sharedTransitionScope = sharedTransitionScope,
		animatedVisibilityScope = LocalNavAnimatedContentScope.current,
	)
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun PaywallOverlay(
	visible: Boolean,
	billingState: OfferingState,
	onPaywallEvent: (PaywallEvent) -> Unit,
	onDismiss: () -> Unit,
) {
	AnimatedVisibility(
		visible = visible,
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
						onEvent = onPaywallEvent,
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

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun PaywallLoaderScreen() {
	Box(
		modifier = Modifier.fillMaxSize(),
		contentAlignment = Alignment.Center
	) {
		CircularWavyProgressIndicator()
	}
}
