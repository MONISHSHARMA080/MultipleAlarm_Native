package com.coolApps.MultipleAlarmClock.domain.repository

import com.coolApps.MultipleAlarmClock.data.preferences.OnboardingFlow
import com.coolApps.MultipleAlarmClock.data.preferences.Settings
import kotlinx.coroutines.flow.Flow

interface UserPreferencesRepository {
	val settingsStream: Flow<Settings>
	val firstLaunchStream: Flow<Boolean>
	suspend fun getSettings(): Settings
	suspend fun assignOnboardingFlowIfUnset(flow: OnboardingFlow): OnboardingFlow
	suspend fun markOnboardingFinished(installEpochTimeMs: Long)
	suspend fun recordReviewAttempt(timestampMs: Long)
	suspend fun recordFeedbackPromptAttempt(
		timestampMs: Long,
		alsoMarkReviewAttempted: Boolean = false,
	)
}
