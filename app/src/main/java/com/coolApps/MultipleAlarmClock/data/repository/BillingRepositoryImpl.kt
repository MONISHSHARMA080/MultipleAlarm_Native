package com.coolApps.MultipleAlarmClock.data.repository

import android.util.Log
import com.coolApps.MultipleAlarmClock.data.paywall.OfferingState
import com.coolApps.MultipleAlarmClock.di.IoDispatcher
import com.coolApps.MultipleAlarmClock.domain.repository.BillingRepository
import com.revenuecat.purchases.Purchases
import com.revenuecat.purchases.PurchasesException
import com.revenuecat.purchases.awaitOfferings
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.ContributesBinding
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.SingleIn
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.withContext

@Inject
@SingleIn(AppScope::class)
@ContributesBinding(AppScope::class)
class BillingRepositoryImpl(
	@IoDispatcher private val ioDispatcher: CoroutineDispatcher,
) : BillingRepository {

	override suspend fun getOfferingForPlacement(placementId: String): OfferingState =
		withContext(ioDispatcher) {
			if (!Purchases.isConfigured) return@withContext OfferingState.Failed
			try {
				val offerings = Purchases.sharedInstance.awaitOfferings()
				val serving = offerings.getCurrentOfferingForPlacement(placementId)
					?: offerings.current
				OfferingState.Loaded(serving)
			} catch (e: PurchasesException) {
				Log.w(TAG, "Failed to fetch offerings for placement=$placementId", e)
				OfferingState.Failed
			}
		}

	private companion object {
		const val TAG = "BillingRepository"
	}
}
