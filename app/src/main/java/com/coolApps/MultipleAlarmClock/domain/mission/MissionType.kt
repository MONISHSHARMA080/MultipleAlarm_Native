package com.coolApps.MultipleAlarmClock.domain.mission

import kotlinx.serialization.Serializable

const val DEFAULT_SHAKES = 20
const val DEFAULT_MATH_PROBLEMS = 3
const val DEFAULT_TYPING_PHRASES = 1

@Serializable
enum class MissionType {
	SHAKE,
	MATH,
	TYPING,
}

fun isTypingMatch(input: String, target: String): Boolean =
	input.trim().equals(target.trim(), ignoreCase = true)
