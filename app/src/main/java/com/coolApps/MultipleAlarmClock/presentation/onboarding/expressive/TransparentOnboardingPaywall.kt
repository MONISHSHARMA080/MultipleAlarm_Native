package com.coolApps.MultipleAlarmClock.presentation.onboarding.expressive

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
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
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.coolApps.MultipleAlarmClock.R
import com.coolApps.MultipleAlarmClock.data.paywall.OfferingState
import com.coolApps.MultipleAlarmClock.data.paywall.PaywallEvent
import com.coolApps.MultipleAlarmClock.util.trialPeriodFor
import com.revenuecat.purchases.CustomerInfo
import com.revenuecat.purchases.Offering
import com.revenuecat.purchases.Package
import com.revenuecat.purchases.PurchasesError
import com.revenuecat.purchases.models.StoreTransaction
import com.revenuecat.purchases.ui.revenuecatui.Paywall
import com.revenuecat.purchases.ui.revenuecatui.PaywallListener
import com.revenuecat.purchases.ui.revenuecatui.PaywallOptions

private const val OUTCOME_DISMISSED = "dismissed"
private const val OUTCOME_PURCHASED = "purchased"
private const val OUTCOME_RESTORED = "restored"
private const val OUTCOME_FALLBACK = "fallback_free"
private const val CLOSE_BUTTON_BG_ALPHA = 0.9f
private const val ARMED_PILL_BG_ALPHA = 0.95f

@Composable
fun TransparentOnboardingPaywall(
	offeringState: OfferingState,
	armedWindowLabel: String,
	onEvent: (PaywallEvent) -> Unit,
	onFinish: (paywallOutcome: String) -> Unit,
	modifier: Modifier = Modifier,
) {
	var hasExited by remember { mutableStateOf(false) }
	val latestOnEvent by rememberUpdatedState(onEvent)
	val latestOnFinish by rememberUpdatedState(onFinish)

	val exitOnce: (String) -> Unit = remember {
		{ outcome ->
			if (!hasExited) {
				hasExited = true
				latestOnFinish(outcome)
			}
		}
	}

	Surface(
		modifier = modifier.fillMaxSize(),
		color = MaterialTheme.colorScheme.surface,
	) {
		Box(modifier = Modifier.fillMaxSize()) {
			when (offeringState) {
				is OfferingState.Loaded -> {
					val offering = offeringState.offering
					if (offering != null) {
						RevenueCatPaywallHost(
							offering = offering,
							onEvent = { event -> latestOnEvent(event) },
							onExit = exitOnce,
						)
					} else {
						PaywallFallbackContent(
							armedWindowLabel = armedWindowLabel,
							onContinueFree = { exitOnce(OUTCOME_FALLBACK) },
						)
					}
				}
				OfferingState.Failed -> PaywallFallbackContent(
					armedWindowLabel = armedWindowLabel,
					onContinueFree = { exitOnce(OUTCOME_FALLBACK) },
				)
				OfferingState.Loading -> PaywallLoadingContent(
					onContinueFree = { exitOnce(OUTCOME_DISMISSED) },
				)
			}
			PaywallPinnedOverlay(
				armedWindowLabel = armedWindowLabel,
				onClose = { exitOnce(OUTCOME_DISMISSED) },
				modifier = Modifier.align(Alignment.TopCenter),
			)
		}
	}
}

@Composable
private fun RevenueCatPaywallHost(
	offering: Offering,
	onEvent: (PaywallEvent) -> Unit,
	onExit: (String) -> Unit,
	modifier: Modifier = Modifier,
) {
	val latestOnEvent by rememberUpdatedState(onEvent)
	val latestOnExit by rememberUpdatedState(onExit)
	val paywallOptions = remember(offering) {
		PaywallOptions.Builder(dismissRequest = { latestOnExit(OUTCOME_DISMISSED) })
			.setOffering(offering)
			.setListener(
				object : PaywallListener {
					override fun onPurchaseStarted(rcPackage: Package) {
						latestOnEvent(PaywallEvent.PurchaseStarted(rcPackage))
					}

					override fun onPurchaseCancelled() {
						latestOnEvent(PaywallEvent.PurchaseCancelled)
					}

					override fun onPurchaseError(error: PurchasesError) {
						latestOnEvent(PaywallEvent.PurchaseError(error))
					}

					override fun onRestoreStarted() {
						latestOnEvent(PaywallEvent.RestoreStarted)
					}

					override fun onRestoreError(error: PurchasesError) {
						latestOnEvent(PaywallEvent.RestoreError(error))
					}

					override fun onPurchaseCompleted(
						customerInfo: CustomerInfo,
						storeTransaction: StoreTransaction,
					) {
						latestOnEvent(
							PaywallEvent.PurchaseCompleted(
								customerInfo = customerInfo,
								transaction = storeTransaction,
								trialPeriod = offering.trialPeriodFor(storeTransaction.productIds),
							),
						)
						latestOnExit(OUTCOME_PURCHASED)
					}

					override fun onRestoreCompleted(customerInfo: CustomerInfo) {
						latestOnEvent(PaywallEvent.RestoreCompleted(customerInfo))
						latestOnExit(OUTCOME_RESTORED)
					}
				},
			)
			.build()
	}

	Box(modifier = modifier.fillMaxSize()) {
		Paywall(paywallOptions)
	}
}

@Composable
private fun PaywallPinnedOverlay(
	armedWindowLabel: String,
	onClose: () -> Unit,
	modifier: Modifier = Modifier,
) {
	Row(
		modifier = modifier
			.fillMaxWidth()
			.statusBarsPadding()
			.padding(horizontal = 16.dp, vertical = 12.dp),
		horizontalArrangement = Arrangement.SpaceBetween,
		verticalAlignment = Alignment.CenterVertically,
	) {
		FilledTonalIconButton(
			onClick = onClose,
			colors = IconButtonDefaults.filledTonalIconButtonColors(
				containerColor = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = CLOSE_BUTTON_BG_ALPHA),
				contentColor = MaterialTheme.colorScheme.onSurface,
			),
			modifier = Modifier.size(44.dp),
		) {
			Icon(
				imageVector = Icons.Rounded.Close,
				contentDescription = stringResource(R.string.onb_b_close_cd),
			)
		}
		Surface(
			shape = CircleShape,
			color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = ARMED_PILL_BG_ALPHA),
			contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
		) {
			Text(
				text = stringResource(R.string.onb_b_paywall_armed_pill, armedWindowLabel),
				style = MaterialTheme.typography.labelLarge,
				modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
			)
		}
	}
}

@Composable
private fun PaywallLoadingContent(
	onContinueFree: () -> Unit,
	modifier: Modifier = Modifier,
) {
	Column(
		modifier = modifier
			.fillMaxSize()
			.navigationBarsPadding()
			.padding(24.dp),
		horizontalAlignment = Alignment.CenterHorizontally,
		verticalArrangement = Arrangement.spacedBy(16.dp, Alignment.CenterVertically),
	) {
		CircularProgressIndicator()
		Text(
			text = stringResource(R.string.onb_b_paywall_loading),
			style = MaterialTheme.typography.bodyMedium,
			color = MaterialTheme.colorScheme.onSurfaceVariant,
		)
		TextButton(onClick = onContinueFree) {
			Text(text = stringResource(R.string.onb_b_paywall_continue_free))
		}
	}
}

@Composable
private fun PaywallFallbackContent(
	armedWindowLabel: String,
	onContinueFree: () -> Unit,
	modifier: Modifier = Modifier,
) {
	Column(
		modifier = modifier
			.fillMaxSize()
			.navigationBarsPadding()
			.padding(horizontal = 24.dp, vertical = 32.dp),
		horizontalAlignment = Alignment.CenterHorizontally,
		verticalArrangement = Arrangement.spacedBy(18.dp, Alignment.CenterVertically),
	) {
		ScallopedSunBadge(
			size = 64.dp,
			color = MaterialTheme.colorScheme.tertiary,
		)
		Text(
			text = stringResource(R.string.onb_b_paywall_fallback_title),
			style = MaterialTheme.typography.headlineSmall,
			textAlign = TextAlign.Center,
		)
		Text(
			text = stringResource(R.string.onb_b_paywall_armed_pill, armedWindowLabel),
			style = MaterialTheme.typography.titleMedium,
			color = MaterialTheme.colorScheme.primary,
		)
		Text(
			text = stringResource(R.string.onb_b_paywall_fallback_body),
			style = MaterialTheme.typography.bodyMedium,
			color = MaterialTheme.colorScheme.onSurfaceVariant,
			textAlign = TextAlign.Center,
		)
		Button(
			onClick = onContinueFree,
			shape = RoundedCornerShape(28.dp),
			modifier = Modifier
				.fillMaxWidth()
				.height(64.dp),
		) {
			Text(
				text = stringResource(R.string.onb_b_paywall_continue_free),
				style = MaterialTheme.typography.titleMedium,
			)
		}
	}
}
