package com.coolApps.MultipleAlarmClock.presentation.trigger

sealed interface AlarmRingingUiState {
	data object Loading : AlarmRingingUiState
	data class NormalRinging(val message: String) : AlarmRingingUiState
	data class ShakeMission(
		val message: String,
		val currentShakes: Int,
		val targetShakes: Int,
	) : AlarmRingingUiState
	data class MathMission(
		val message: String,
		val currentProblemIndex: Int,
		val totalProblems: Int,
		val expression: String,
		val input: String = "",
		val isWrongAnswer: Boolean = false,
	) : AlarmRingingUiState
	data class TypingMission(
		val message: String,
		val currentPhraseIndex: Int,
		val totalPhrases: Int,
		val targetPhrase: String,
		val input: String = "",
	) : AlarmRingingUiState
	data object Dismissed : AlarmRingingUiState
}
