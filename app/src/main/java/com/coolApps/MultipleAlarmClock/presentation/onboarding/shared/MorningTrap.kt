package com.coolApps.MultipleAlarmClock.presentation.onboarding.shared

import androidx.annotation.StringRes
import com.coolApps.MultipleAlarmClock.R

enum class MorningTrap(
	@param:StringRes val labelRes: Int,
	@param:StringRes val descriptionRes: Int,
) {
	SLEEP_THROUGH(R.string.onb_trap_sleep_through_label, R.string.onb_trap_sleep_through_desc),
	AUTO_PILOT_SNOOZE(R.string.onb_trap_auto_pilot_label, R.string.onb_trap_auto_pilot_desc),
	ADHD_TIME_BLINDNESS(R.string.onb_trap_adhd_label, R.string.onb_trap_adhd_desc),
	GENTLE_RAMP(R.string.onb_trap_gentle_label, R.string.onb_trap_gentle_desc),
}
