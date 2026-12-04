package com.coolApps.MultipleAlarmClock.presentation.onboarding.flow4

import androidx.annotation.StringRes
import com.coolApps.MultipleAlarmClock.R

internal enum class DawnArchitectStep(
	@StringRes val primaryLabelRes: Int = R.string.onb_a4_continue,
	@StringRes val secondaryLabelRes: Int? = null,
	val isWarmBackground: Boolean = false,
) {
	HOOK,
	SNOOZE_SPECTRUM,
	BRAIN_BOOT_SPECTRUM,
	PRIMARY_TRAP,
	EMPATHY_VALIDATION,
	MANUAL_ALARM_COUNT,
	WAKE_UP_RUNWAY,
	NUDGE_FREQUENCY,
	DAYS_AND_MANTRA,
	BLUEPRINT_LOADING(primaryLabelRes = R.string.onb_a4_building_cta),
	ARCHETYPE_MIRROR(isWarmBackground = true),
	SEQUENCE_TEST_DRIVE,
	SOUND_VIBE,
	BLUEPRINT_CARD(isWarmBackground = true),
	HOLD_TO_ARM(isWarmBackground = true),
	SOFT_PERMISSIONS(secondaryLabelRes = R.string.onb_a4_set_up_later),
	SOFT_PAYWALL(
		primaryLabelRes = R.string.onb_a4_start_trial,
		secondaryLabelRes = R.string.onb_a4_continue_free,
	),
	BLUEPRINT_ARMED(
		primaryLabelRes = R.string.onb_a4_go_to_alarms,
		isWarmBackground = true,
	),
	;

	fun next(): DawnArchitectStep {
		val nextIndex = (ordinal + 1).coerceAtMost(entries.lastIndex)
		return entries[nextIndex]
	}

	fun previous(): DawnArchitectStep = if (this == ARCHETYPE_MIRROR) {
		DAYS_AND_MANTRA
	} else {
		entries[(ordinal - 1).coerceAtLeast(0)]
	}
}
