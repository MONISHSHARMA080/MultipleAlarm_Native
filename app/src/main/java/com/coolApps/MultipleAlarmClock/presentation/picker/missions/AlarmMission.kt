package com.coolApps.MultipleAlarmClock.presentation.picker.missions

import androidx.annotation.StringRes
import com.coolApps.MultipleAlarmClock.R
import com.coolApps.MultipleAlarmClock.domain.mission.MissionType

enum class AlarmMission(
	val id: String,
	val analyticsName: String,
	@param:StringRes val titleRes: Int,
	@param:StringRes val descriptionRes: Int,
	val missionType: MissionType? = null,
) {
	SHAKE(
		id = "shake",
		analyticsName = "Shake",
		titleRes = R.string.mission_shake_title,
		descriptionRes = R.string.mission_shake_desc,
		missionType = MissionType.SHAKE,
	),
	TYPING(
		id = "typing",
		analyticsName = "Typing",
		titleRes = R.string.mission_typing_title,
		descriptionRes = R.string.mission_typing_desc,
		missionType = MissionType.TYPING,
	),
	MATH(
		id = "math",
		analyticsName = "Math",
		titleRes = R.string.mission_math_title,
		descriptionRes = R.string.mission_math_desc,
		missionType = MissionType.MATH,
	),
	ITEM_HUNT(
		id = "item_hunt",
		analyticsName = "Item hunt",
		titleRes = R.string.mission_item_hunt_title,
		descriptionRes = R.string.mission_item_hunt_desc,
	),
	STEPS(
		id = "steps",
		analyticsName = "Steps",
		titleRes = R.string.mission_steps_title,
		descriptionRes = R.string.mission_steps_desc,
	),
	PUSH_UPS(
		id = "push_ups",
		analyticsName = "Push-ups",
		titleRes = R.string.mission_push_ups_title,
		descriptionRes = R.string.mission_push_ups_desc,
	);

	companion object {
		fun fromType(type: MissionType): AlarmMission =
			entries.first { it.missionType == type }
	}
}
