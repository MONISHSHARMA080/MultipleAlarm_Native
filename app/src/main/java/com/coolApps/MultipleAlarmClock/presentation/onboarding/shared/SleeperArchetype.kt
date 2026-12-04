package com.coolApps.MultipleAlarmClock.presentation.onboarding.shared

import androidx.annotation.StringRes
import com.coolApps.MultipleAlarmClock.R

enum class SleeperArchetype(
	@StringRes val titleRes: Int,
	@StringRes val taglineRes: Int,
	@StringRes val defaultMantraRes: Int,
	val recommendedWindowMinutes: Int,
	val recommendedIntervalMinutes: Long,
) {
	DEEP_SEA_DIVER(
		titleRes = R.string.onb_a_archetype_deep_sea_diver_title,
		taglineRes = R.string.onb_a_archetype_deep_sea_diver_tagline,
		defaultMantraRes = R.string.onb_a_archetype_deep_sea_diver_mantra,
		recommendedWindowMinutes = 30,
		recommendedIntervalMinutes = 2L,
	),
	SNOOZE_NEGOTIATOR(
		titleRes = R.string.onb_a_archetype_snooze_negotiator_title,
		taglineRes = R.string.onb_a_archetype_snooze_negotiator_tagline,
		defaultMantraRes = R.string.onb_a_archetype_snooze_negotiator_mantra,
		recommendedWindowMinutes = 30,
		recommendedIntervalMinutes = 3L,
	),
	TIME_BLIND_SPRINTER(
		titleRes = R.string.onb_a_archetype_time_blind_sprinter_title,
		taglineRes = R.string.onb_a_archetype_time_blind_sprinter_tagline,
		defaultMantraRes = R.string.onb_a_archetype_time_blind_sprinter_mantra,
		recommendedWindowMinutes = 30,
		recommendedIntervalMinutes = 5L,
	),
	GENTLE_RISER(
		titleRes = R.string.onb_a_archetype_gentle_riser_title,
		taglineRes = R.string.onb_a_archetype_gentle_riser_tagline,
		defaultMantraRes = R.string.onb_a_archetype_gentle_riser_mantra,
		recommendedWindowMinutes = 20,
		recommendedIntervalMinutes = 5L,
	),
}
