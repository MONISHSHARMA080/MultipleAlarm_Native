package com.coolApps.MultipleAlarmClock.presentation.onboarding.sharedb

import android.Manifest
import android.provider.Settings
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.coolApps.MultipleAlarmClock.R
import com.coolApps.MultipleAlarmClock.data.billing.EntitlementManager.RevenueCatEntitlements
import com.coolApps.MultipleAlarmClock.data.paywall.OfferingState
import com.coolApps.MultipleAlarmClock.data.paywall.PaywallEvent
import com.coolApps.MultipleAlarmClock.presentation.onboarding.shared.OnboardingStepEffect
import com.coolApps.MultipleAlarmClock.presentation.onboarding.shared.launchSettingsSafely
import com.coolApps.MultipleAlarmClock.presentation.util.Permissions.PermissionStep
import com.coolApps.MultipleAlarmClock.util.trialPeriodFor
import com.revenuecat.purchases.CustomerInfo
import com.revenuecat.purchases.Offering
import com.revenuecat.purchases.Package
import com.revenuecat.purchases.PurchasesError
import com.revenuecat.purchases.models.StoreTransaction
import com.revenuecat.purchases.ui.revenuecatui.Paywall
import com.revenuecat.purchases.ui.revenuecatui.PaywallListener
import com.revenuecat.purchases.ui.revenuecatui.PaywallOptions
import kotlinx.coroutines.delay

private const val LOADING_FALLBACK_TIMEOUT_MS = 2_200L

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun NonBlockingPermissionSheet(
	variant: String,
	armedLabel: String,
	missingSteps: List<PermissionStep>,
	onRefreshPermissions: () -> Unit,
	onPermissionResult: (String, Boolean) -> Unit,
	onDismiss: () -> Unit,
	modifier: Modifier = Modifier,
) {
	val context = LocalContext.current
	val lifecycleOwner = LocalLifecycleOwner.current
	val currentOnDismiss by rememberUpdatedState(onDismiss)
	val currentOnRefresh by rememberUpdatedState(onRefreshPermissions)
	var hasDismissed by remember { mutableStateOf(false) }
	var hasRequestedNotifications by remember { mutableStateOf(false) }
	fun dismissOnce() { if (!hasDismissed) { hasDismissed = true; currentOnDismiss() } }
	val notificationLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { isGranted ->
		hasRequestedNotifications = true
		onPermissionResult(PermissionStep.PostNotification.id, isGranted)
		currentOnRefresh()
	}
	DisposableEffect(lifecycleOwner) {
		val observer = LifecycleEventObserver { _, event -> if (event == Lifecycle.Event.ON_RESUME) currentOnRefresh() }
		lifecycleOwner.lifecycle.addObserver(observer)
		onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
	}
	OnboardingStepEffect(stepKey = missingSteps) { if (missingSteps.isEmpty()) dismissOnce() }

	ModalBottomSheet(
		onDismissRequest = ::dismissOnce,
		shape = RoundedCornerShape(topStart = 32.dp, topEnd = 32.dp),
		modifier = modifier,
	) {
		PermissionSheetBody(
			armedLabel = armedLabel,
			missingSteps = missingSteps,
			hasRequestedNotifications = hasRequestedNotifications,
			onRequestStep = { step ->
				handlePermissionStepRequest(
					step = step,
					hasRequestedNotifications = hasRequestedNotifications,
					onLaunchNotification = { notificationLauncher.launch(Manifest.permission.POST_NOTIFICATIONS) },
					onLaunchSettings = { action -> launchSettingsSafely(context, action) },
				)
			},
			onSkip = {
				onPermissionResult("skipped_sheet_$variant", false)
				dismissOnce()
			},
		)
	}
}

@Composable
private fun PermissionSheetBody(
	armedLabel: String,
	missingSteps: List<PermissionStep>,
	hasRequestedNotifications: Boolean,
	onRequestStep: (PermissionStep) -> Unit,
	onSkip: () -> Unit,
) {
	Column(
		modifier = Modifier
			.fillMaxWidth()
			.navigationBarsPadding()
			.padding(horizontal = 24.dp, vertical = 12.dp),
		verticalArrangement = Arrangement.spacedBy(12.dp),
	) {
		Row(
			verticalAlignment = Alignment.CenterVertically,
			horizontalArrangement = Arrangement.spacedBy(10.dp),
		) {
			Icon(Icons.Rounded.NotificationsActive, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
			Text(
				text = stringResource(R.string.onb_sb_perm_title, armedLabel),
				style = MaterialTheme.typography.titleLarge,
				fontWeight = FontWeight.Bold,
			)
		}
		Text(
			text = stringResource(R.string.onb_sb_perm_sub),
			style = MaterialTheme.typography.bodyMedium,
			color = MaterialTheme.colorScheme.onSurfaceVariant,
		)
		missingSteps.forEach { step ->
			PermissionStepRow(
				step = step,
				isInitialNotification = step == PermissionStep.PostNotification && !hasRequestedNotifications,
				onClick = { onRequestStep(step) },
			)
		}
		Spacer(modifier = Modifier.height(4.dp))
		TextButton(onClick = onSkip, modifier = Modifier.align(Alignment.CenterHorizontally)) {
			Text(stringResource(R.string.onb_skip_for_now))
		}
	}
}

@Composable
private fun PermissionStepRow(
	step: PermissionStep,
	isInitialNotification: Boolean,
	onClick: () -> Unit,
) {
	Surface(
		shape = RoundedCornerShape(20.dp),
		color = MaterialTheme.colorScheme.surfaceContainerLow,
		modifier = Modifier.fillMaxWidth(),
	) {
		Row(
			modifier = Modifier
				.fillMaxWidth()
				.padding(horizontal = 16.dp, vertical = 12.dp),
			verticalAlignment = Alignment.CenterVertically,
			horizontalArrangement = Arrangement.SpaceBetween,
		) {
			Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
				Text(text = stringResource(step.titleRes), style = MaterialTheme.typography.titleSmall)
				Text(
					text = stringResource(step.rationaleRes),
					style = MaterialTheme.typography.bodySmall,
					color = MaterialTheme.colorScheme.onSurfaceVariant,
				)
			}
			FilledTonalButton(onClick = onClick, shape = CircleShape) {
				Text(stringResource(if (isInitialNotification) R.string.onb_allow else R.string.onb_open))
			}
		}
	}
}

@Composable
internal fun TransparentOnboardingPaywall(
	armedAlarmSummary: String?,
	offeringState: OfferingState,
	onPaywallEvent: (PaywallEvent) -> Unit,
	onContinueFree: () -> Unit,
	onPurchase: () -> Unit,
	modifier: Modifier = Modifier,
) {
	val currentOnEvent by rememberUpdatedState(onPaywallEvent)
	val currentOnFree by rememberUpdatedState(onContinueFree)
	val currentOnPurchased by rememberUpdatedState(onPurchase)
	var hasExited by remember { mutableStateOf(false) }

	fun exitFreeOnce() {
		if (hasExited) return
		hasExited = true
		currentOnFree()
	}

	fun exitPurchasedOnce() {
		if (hasExited) return
		hasExited = true
		currentOnPurchased()
	}

	BackHandler { exitFreeOnce() }

	when (offeringState) {
		is OfferingState.Loaded -> {
			val offering = offeringState.offering
			if (offering == null) {
				OnboardingStepEffect(stepKey = Unit) { exitFreeOnce() }
			} else {
				LoadedPaywallView(
					offering = offering,
					armedAlarmSummary = armedAlarmSummary,
					onEvent = currentOnEvent,
					onDismiss = ::exitFreeOnce,
					onPurchase = ::exitPurchasedOnce,
					modifier = modifier,
				)
			}
		}
		OfferingState.Loading -> {
			LaunchedEffect(Unit) {
				delay(LOADING_FALLBACK_TIMEOUT_MS)
				exitFreeOnce()
			}
			FallbackTransparentOfferCard(
				armedAlarmSummary = armedAlarmSummary,
				onContinueFree = ::exitFreeOnce,
				modifier = modifier,
			)
		}
		OfferingState.Failed -> OnboardingStepEffect(stepKey = Unit) { exitFreeOnce() }
	}
}

@Composable
private fun LoadedPaywallView(
	offering: Offering,
	armedAlarmSummary: String?,
	onEvent: (PaywallEvent) -> Unit,
	onDismiss: () -> Unit,
	onPurchase: () -> Unit,
	modifier: Modifier = Modifier,
) {
	val paywallOptions = remember(offering) {
		buildPaywallOptions(
			offering = offering,
			onEvent = onEvent,
			onDismiss = onDismiss,
			onPurchase = onPurchase,
		)
	}
	Box(modifier = modifier.fillMaxSize()) {
		Paywall(options = paywallOptions)
		PaywallOverlayHeader(armedAlarmSummary = armedAlarmSummary, onDismiss = onDismiss)
	}
}

@Composable
private fun PaywallOverlayHeader(
	armedAlarmSummary: String?,
	onDismiss: () -> Unit,
) {
	Row(
		modifier = Modifier
			.fillMaxWidth()
			.statusBarsPadding()
			.padding(horizontal = 16.dp, vertical = 12.dp),
		horizontalArrangement = Arrangement.SpaceBetween,
		verticalAlignment = Alignment.CenterVertically,
	) {
		if (armedAlarmSummary != null) {
			Surface(shape = CircleShape, color = MaterialTheme.colorScheme.secondaryContainer) {
				Row(
					modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
					verticalAlignment = Alignment.CenterVertically,
					horizontalArrangement = Arrangement.spacedBy(6.dp),
				) {
					Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(16.dp))
					Text(
						text = stringResource(R.string.onb_sb_armed_chip, armedAlarmSummary),
						style = MaterialTheme.typography.labelMedium,
						color = MaterialTheme.colorScheme.onSecondaryContainer,
					)
				}
			}
		} else {
			Spacer(modifier = Modifier.size(1.dp))
		}
		FilledTonalIconButton(onClick = onDismiss) {
			Icon(Icons.Rounded.Close, contentDescription = stringResource(R.string.onb_continue_free))
		}
	}
}

private fun buildPaywallOptions(
	offering: Offering,
	onEvent: (PaywallEvent) -> Unit,
	onDismiss: () -> Unit,
	onPurchase: () -> Unit,
): PaywallOptions = PaywallOptions.Builder(dismissRequest = onDismiss)
	.setOffering(offering)
	.setListener(object : PaywallListener {
		override fun onPurchaseStarted(rcPackage: Package) = onEvent(PaywallEvent.PurchaseStarted(rcPackage))
		override fun onPurchaseCancelled() = onEvent(PaywallEvent.PurchaseCancelled)
		override fun onPurchaseError(error: PurchasesError) = onEvent(PaywallEvent.PurchaseError(error))
		override fun onRestoreStarted() = onEvent(PaywallEvent.RestoreStarted)
		override fun onRestoreError(error: PurchasesError) = onEvent(PaywallEvent.RestoreError(error))
		override fun onPurchaseCompleted(customerInfo: CustomerInfo, storeTransaction: StoreTransaction) {
			onEvent(
				PaywallEvent.PurchaseCompleted(
					customerInfo = customerInfo,
					transaction = storeTransaction,
					trialPeriod = offering.trialPeriodFor(storeTransaction.productIds),
				),
			)
			onPurchase()
		}

		override fun onRestoreCompleted(customerInfo: CustomerInfo) {
			onEvent(PaywallEvent.RestoreCompleted(customerInfo))
			if (customerInfo.entitlements[RevenueCatEntitlements.PREMIUM]?.isActive == true) {
				onPurchase()
			}
		}
	})
	.build()

@Composable
private fun FallbackTransparentOfferCard(
	armedAlarmSummary: String?,
	onContinueFree: () -> Unit,
	modifier: Modifier = Modifier,
) {
	Column(
		modifier = modifier
			.fillMaxSize()
			.statusBarsPadding()
			.navigationBarsPadding()
			.padding(24.dp),
		verticalArrangement = Arrangement.SpaceBetween,
	) {
		Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
			if (armedAlarmSummary != null) {
				Surface(shape = CircleShape, color = MaterialTheme.colorScheme.secondaryContainer) {
					Text(
						text = stringResource(R.string.onb_sb_armed_check, armedAlarmSummary),
						style = MaterialTheme.typography.labelLarge,
						modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
					)
				}
			}
			Text(
				text = stringResource(R.string.onb_sb_pro_headline),
				style = MaterialTheme.typography.headlineMedium,
				fontWeight = FontWeight.ExtraBold,
			)
			Text(
				text = stringResource(R.string.onb_sb_pro_sub),
				style = MaterialTheme.typography.bodyLarge,
				color = MaterialTheme.colorScheme.onSurfaceVariant,
			)
		}
		ExpressivePrimaryCta(text = stringResource(R.string.onb_continue_free), onClick = onContinueFree)
	}
}

private fun handlePermissionStepRequest(
	step: PermissionStep,
	hasRequestedNotifications: Boolean,
	onLaunchNotification: () -> Unit,
	onLaunchSettings: (String?) -> Unit,
) {
	when (step) {
		PermissionStep.PostNotification -> if (hasRequestedNotifications) {
			onLaunchSettings(Settings.ACTION_APPLICATION_DETAILS_SETTINGS)
		} else {
			onLaunchNotification()
		}
		PermissionStep.ExactAlarm,
		PermissionStep.FullScreenIntent -> onLaunchSettings(step.action)
	}
}
