package com.coolApps.MultipleAlarmClock.presentation.onboarding.expressive

import androidx.annotation.StringRes
import com.coolApps.MultipleAlarmClock.R

enum class ExpressiveArchetype(
	@param:StringRes val title: Int,
	@param:StringRes val subtitle: Int,
	@param:StringRes val scienceFact: Int,
	val recommendedIntervalMin: Long,
	val recommendedWindowMin: Int,
	val annualFogMornings: Int,
) {
	AUTOPILOT_ASSASSIN(
		title = R.string.onb_b_archetype_autopilot_title,
		subtitle = R.string.onb_b_archetype_autopilot_subtitle,
		scienceFact = R.string.onb_b_archetype_autopilot_science,
		recommendedIntervalMin = 3L,
		recommendedWindowMin = 24,
		annualFogMornings = 148,
	),
	SNOOZE_NEGOTIATOR(
		title = R.string.onb_b_archetype_snooze_title,
		subtitle = R.string.onb_b_archetype_snooze_subtitle,
		scienceFact = R.string.onb_b_archetype_snooze_science,
		recommendedIntervalMin = 5L,
		recommendedWindowMin = 30,
		annualFogMornings = 172,
	),
	SOUND_BLIND_TANK(
		title = R.string.onb_b_archetype_tank_title,
		subtitle = R.string.onb_b_archetype_tank_subtitle,
		scienceFact = R.string.onb_b_archetype_tank_science,
		recommendedIntervalMin = 3L,
		recommendedWindowMin = 30,
		annualFogMornings = 196,
	),
	MIDNIGHT_DRIFTER(
		title = R.string.onb_b_archetype_drifter_title,
		subtitle = R.string.onb_b_archetype_drifter_subtitle,
		scienceFact = R.string.onb_b_archetype_drifter_science,
		recommendedIntervalMin = 10L,
		recommendedWindowMin = 40,
		annualFogMornings = 134,
	),
}
