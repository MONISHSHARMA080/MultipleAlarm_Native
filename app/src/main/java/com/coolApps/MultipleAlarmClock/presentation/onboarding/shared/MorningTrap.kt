package com.coolApps.MultipleAlarmClock.presentation.onboarding.shared

import androidx.annotation.StringRes
import com.coolApps.MultipleAlarmClock.R

enum class MorningTrap(
	@param:StringRes val labelRes: Int,
	@param:StringRes val descriptionRes: Int,
	@param:StringRes val defaultMessageRes: Int,
) {
	SLEEP_THROUGH(
		labelRes = R.string.onb_a_trap_sleep_through_label,
		descriptionRes = R.string.onb_a_trap_sleep_through_desc,
		defaultMessageRes = R.string.onb_trap_msg_sleep_through,
	),
	AUTO_PILOT_SNOOZE(
		labelRes = R.string.onb_a_trap_auto_pilot_snooze_label,
		descriptionRes = R.string.onb_a_trap_auto_pilot_snooze_desc,
		defaultMessageRes = R.string.onb_trap_msg_snooze,
	),
	ADHD_TIME_BLINDNESS(
		labelRes = R.string.onb_a_trap_adhd_time_blindness_label,
		descriptionRes = R.string.onb_a_trap_adhd_time_blindness_desc,
		defaultMessageRes = R.string.onb_trap_msg_time_blind,
	),
	GENTLE_RAMP(
		labelRes = R.string.onb_a_trap_gentle_ramp_label,
		descriptionRes = R.string.onb_a_trap_gentle_ramp_desc,
		defaultMessageRes = R.string.onb_trap_msg_gentle,
	),
}
