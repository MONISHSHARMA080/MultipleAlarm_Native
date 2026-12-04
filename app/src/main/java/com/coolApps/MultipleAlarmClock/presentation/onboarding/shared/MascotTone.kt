package com.coolApps.MultipleAlarmClock.presentation.onboarding.shared

import androidx.annotation.StringRes
import com.coolApps.MultipleAlarmClock.R

enum class MascotTone(
	@StringRes val labelRes: Int,
	@StringRes val greetingRes: Int,
) {
	GENTLE(
		labelRes = R.string.onb_a_tone_gentle_label,
		greetingRes = R.string.onb_a_tone_gentle_greeting,
	),
	COACH(
		labelRes = R.string.onb_a_tone_coach_label,
		greetingRes = R.string.onb_a_tone_coach_greeting,
	),
	CHAOTIC(
		labelRes = R.string.onb_a_tone_chaotic_label,
		greetingRes = R.string.onb_a_tone_chaotic_greeting,
	),
}
