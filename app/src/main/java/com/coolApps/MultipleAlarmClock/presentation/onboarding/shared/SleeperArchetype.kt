package com.coolApps.MultipleAlarmClock.presentation.onboarding.shared

import androidx.annotation.StringRes
import com.coolApps.MultipleAlarmClock.R

enum class SleeperArchetype(
	@param:StringRes val titleRes: Int,
	@param:StringRes val taglineRes: Int,
	val recommendedWindowMinutes: Int,
	val recommendedIntervalMinutes: Long,
	@param:StringRes val defaultMantraRes: Int,
) {
	DEEP_SEA_DIVER(
		titleRes = R.string.onb_archetype_diver_title,
		taglineRes = R.string.onb_archetype_diver_tagline,
		recommendedWindowMinutes = 30,
		recommendedIntervalMinutes = 2L,
		defaultMantraRes = R.string.onb_archetype_diver_mantra,
	),
	SNOOZE_NEGOTIATOR(
		titleRes = R.string.onb_archetype_snooze_title,
		taglineRes = R.string.onb_archetype_snooze_tagline,
		recommendedWindowMinutes = 30,
		recommendedIntervalMinutes = 3L,
		defaultMantraRes = R.string.onb_archetype_snooze_mantra,
	),
	TIME_BLIND_SPRINTER(
		titleRes = R.string.onb_archetype_sprinter_title,
		taglineRes = R.string.onb_archetype_sprinter_tagline,
		recommendedWindowMinutes = 30,
		recommendedIntervalMinutes = 5L,
		defaultMantraRes = R.string.onb_archetype_sprinter_mantra,
	),
	GENTLE_RISER(
		titleRes = R.string.onb_archetype_gentle_title,
		taglineRes = R.string.onb_archetype_gentle_tagline,
		recommendedWindowMinutes = 20,
		recommendedIntervalMinutes = 5L,
		defaultMantraRes = R.string.onb_archetype_gentle_mantra,
	),
}
