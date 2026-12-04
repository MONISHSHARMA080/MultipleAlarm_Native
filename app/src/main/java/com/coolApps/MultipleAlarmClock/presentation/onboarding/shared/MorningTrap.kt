package com.coolApps.MultipleAlarmClock.presentation.onboarding.shared

import androidx.annotation.StringRes
import com.coolApps.MultipleAlarmClock.R

enum class MorningTrap(
	@StringRes val labelRes: Int,
	@StringRes val descriptionRes: Int,
) {
	SLEEP_THROUGH(
		labelRes = R.string.onb_a_trap_sleep_through_label,
		descriptionRes = R.string.onb_a_trap_sleep_through_desc,
	),
	AUTO_PILOT_SNOOZE(
		labelRes = R.string.onb_a_trap_auto_pilot_snooze_label,
		descriptionRes = R.string.onb_a_trap_auto_pilot_snooze_desc,
	),
	ADHD_TIME_BLINDNESS(
		labelRes = R.string.onb_a_trap_adhd_time_blindness_label,
		descriptionRes = R.string.onb_a_trap_adhd_time_blindness_desc,
	),
	GENTLE_RAMP(
		labelRes = R.string.onb_a_trap_gentle_ramp_label,
		descriptionRes = R.string.onb_a_trap_gentle_ramp_desc,
	),
}
