package com.coolApps.MultipleAlarmClock.presentation.navigation

data class DeepLinkEvent(
	val screen: Screen,
	val id: Long = System.nanoTime(),
)
