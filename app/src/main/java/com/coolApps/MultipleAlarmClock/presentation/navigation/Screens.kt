package com.coolApps.MultipleAlarmClock.presentation.navigation

import androidx.navigation3.runtime.NavKey
import com.coolApps.MultipleAlarmClock.data.local.AlarmData
import kotlinx.serialization.Serializable

@Serializable
sealed interface Screen : NavKey {
	val screenName: String

	@Serializable
	data object OnboardingScreen : Screen {
		override val screenName = "OnboardingScreen1"
	}

	@Serializable
	data object OnboardingScreen2 : Screen {
		override val screenName = "OnboardingScreen2"
	}

	@Serializable
	data object OnboardingScreen3 : Screen {
		override val screenName = "OnboardingScreen3"
	}

	@Serializable
	data object OnboardingScreen4 : Screen {
		override val screenName = "OnboardingScreen4"
	}

	@Serializable
	data object OnboardingScreen5 : Screen {
		override val screenName = "OnboardingScreen5"
	}

	@Serializable
	data object OnboardingScreenB1 : Screen {
		override val screenName = "OnboardingScreenB1"
	}

	@Serializable
	data object OnboardingScreenB2 : Screen {
		override val screenName = "OnboardingScreenB2"
	}

	@Serializable
	data object OnboardingScreenB3 : Screen {
		override val screenName = "OnboardingScreenB3"
	}

	@Serializable
	data object OnboardingScreenB4 : Screen {
		override val screenName = "OnboardingScreenB4"
	}

	@Serializable
	data object OnboardingScreenB5 : Screen {
		override val screenName = "OnboardingScreenB5"
	}

	@Serializable
	data object AlarmContainer : Screen {
		override val screenName = "AlarmContainer"
	}

	@Serializable
	data class AlarmEditRoute(
		val alarmData: AlarmData,
	) : Screen {
		override val screenName = "AlarmEditRoute"
	}

	@Serializable
	data object AlarmCreateRoute : Screen {
		override val screenName = "AlarmCreateRoute"
	}

	@Serializable
	data object SettingsScreen : Screen {
		override val screenName = "SettingsScreen"
	}

	@Serializable
	data object Paywall : Screen {
		override val screenName = "Paywall"
	}

	@Serializable
	data object CustomerCenter : Screen {
		override val screenName = "CustomerCenter"
	}
}

@Serializable
sealed interface AlarmFlowRoute : NavKey {
	val screenName: String

	@Serializable
	data object AlarmPicker : AlarmFlowRoute {
		override val screenName = "AlarmPicker"
	}

	@Serializable
	data object AlarmSoundListScreen : AlarmFlowRoute {
		override val screenName = "AlarmSoundListScreen"
	}

	@Serializable
	data object AlarmMissionListScreen : AlarmFlowRoute {
		override val screenName = "AlarmMissionListScreen"
	}
}
