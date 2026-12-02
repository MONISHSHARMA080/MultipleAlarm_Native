package com.coolApps.MultipleAlarmClock.domain.repository

import com.coolApps.MultipleAlarmClock.data.paywall.OfferingState

interface BillingRepository {
	suspend fun getOfferingForPlacement(placementId: String): OfferingState
}
