package com.coolApps.MultipleAlarmClock.data.repository

import androidx.datastore.core.DataStore
import com.coolApps.MultipleAlarmClock.data.preferences.OnboardingFlow
import com.coolApps.MultipleAlarmClock.data.preferences.Settings
import com.coolApps.MultipleAlarmClock.domain.repository.UserPreferencesRepository
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.ContributesBinding
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.SingleIn
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

@Inject
@SingleIn(AppScope::class)
@ContributesBinding(AppScope::class)
class UserPreferencesRepositoryImpl(
	private val dataStore: DataStore<Settings>,
) : UserPreferencesRepository {

	override val settingsStream: Flow<Settings> = dataStore.data

	override val firstLaunchStream: Flow<Boolean> = dataStore.data.map { it.isFirstLaunch }

	override suspend fun getSettings(): Settings = dataStore.data.first()

	override suspend fun assignOnboardingFlowIfUnset(flow: OnboardingFlow): OnboardingFlow {
		return dataStore.updateData { prefs ->
			if (
				prefs.onboardingFlow == OnboardingFlow.ONBOARDING_FLOW_UNSPECIFIED ||
				prefs.onboardingFlow == OnboardingFlow.UNRECOGNIZED
			) {
				prefs.toBuilder().setOnboardingFlow(flow).build()
			} else {
				prefs
			}
		}.onboardingFlow
	}

	override suspend fun markOnboardingFinished(installEpochTimeMs: Long) {
		dataStore.updateData { prefs ->
			prefs.toBuilder().apply {
				isFirstLaunch = false
				if (prefs.installEpochTimeMs == 0L) {
					this.installEpochTimeMs = installEpochTimeMs
				}
			}.build()
		}
	}

	override suspend fun recordReviewAttempt(timestampMs: Long) {
		dataStore.updateData { prefs ->
			prefs.toBuilder().setLastReviewAttemptedAt(timestampMs).build()
		}
	}

	override suspend fun recordFeedbackPromptAttempt(
		timestampMs: Long,
		alsoMarkReviewAttempted: Boolean,
	) {
		dataStore.updateData { prefs ->
			prefs.toBuilder().apply {
				lastFeedbackPromptAttemptedAt = timestampMs
				if (alsoMarkReviewAttempted) {
					lastReviewAttemptedAt = timestampMs
				}
			}.build()
		}
	}
}
