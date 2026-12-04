package com.coolApps.MultipleAlarmClock.presentation.onboarding.shared

import androidx.annotation.StringRes
import com.coolApps.MultipleAlarmClock.R

enum class MascotTone(
	@param:StringRes val labelRes: Int,
	@param:StringRes val greetingRes: Int,
) {
	GENTLE(R.string.onb_mascot_tone_gentle_label, R.string.onb_mascot_tone_gentle_greeting),
	COACH(R.string.onb_mascot_tone_coach_label, R.string.onb_mascot_tone_coach_greeting),
	CHAOTIC(R.string.onb_mascot_tone_chaotic_label, R.string.onb_mascot_tone_chaotic_greeting),
}
