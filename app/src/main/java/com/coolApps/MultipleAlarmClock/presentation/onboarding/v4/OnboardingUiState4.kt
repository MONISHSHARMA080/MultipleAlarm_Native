package com.coolApps.MultipleAlarmClock.presentation.onboarding.v4

import androidx.annotation.StringRes
import androidx.navigation3.runtime.NavKey
import com.coolApps.MultipleAlarmClock.R
import com.coolApps.MultipleAlarmClock.data.local.AlarmData
import com.coolApps.MultipleAlarmClock.data.preferences.OnboardingFlow
import kotlinx.serialization.Serializable

private const val STEP_INTRO = 0
private const val STEP_STRUGGLES = 1
private const val STEP_PROFILE = 2
private const val STEP_WAKE_UP = 3
private const val STEP_CREATE_ALARM = 4
private const val STEP_PREVIEW = 5
private const val STEP_PAYWALL = 6
private const val TOTAL_STEPS_DIRECT = 6f
private const val TOTAL_STEPS_WITH_INTRO = 7f

@Serializable
sealed interface Onboarding4Route : NavKey {
	val stepName: String
	val baseStep: Int

	fun progressFor(startVariant: OnboardingStartVariant): Float {
		val hasIntro = startVariant != OnboardingStartVariant.Direct
		val stepNumber = if (hasIntro) baseStep + 1 else baseStep
		val totalSteps = if (hasIntro) TOTAL_STEPS_WITH_INTRO else TOTAL_STEPS_DIRECT
		return stepNumber / totalSteps
	}

	@Serializable
	data object Problem : Onboarding4Route {
		override val stepName = "Problem"
		override val baseStep = STEP_INTRO
	}

	@Serializable
	data object Problem3 : Onboarding4Route {
		override val stepName = "Problem3"
		override val baseStep = STEP_INTRO
	}

	@Serializable
	data object UserStruggles : Onboarding4Route {
		override val stepName = "UserStruggles"
		override val baseStep = STEP_STRUGGLES
	}

	@Serializable
	data object UserProfile : Onboarding4Route {
		override val stepName = "UserProfile"
		override val baseStep = STEP_PROFILE
	}

	@Serializable
	data object WakeUpTime : Onboarding4Route {
		override val stepName = "WakeUpTime"
		override val baseStep = STEP_WAKE_UP
	}

	@Serializable
	data object CreateFirstAlarm : Onboarding4Route {
		override val stepName = "CreateFirstAlarm"
		override val baseStep = STEP_CREATE_ALARM
	}

	@Serializable
	data object AlarmPreview : Onboarding4Route {
		override val stepName = "AlarmPreview"
		override val baseStep = STEP_PREVIEW
	}

	@Serializable
	data object PrePaywall : Onboarding4Route {
		override val stepName = "PrePaywall"
		override val baseStep = STEP_PREVIEW
	}

	@Serializable
	data object OnboardingPaywall : Onboarding4Route {
		override val stepName = "OnboardingPaywall"
		override val baseStep = STEP_PAYWALL
	}
}

enum class OnboardingStruggle(
	val analyticsKey: String,
	val priority: Int,
) {
	WakingUpOnTime("Waking up on time", 1),
	HeavySleeper("Heavy sleeper", 2),
	IgnoringAlarms("Ignoring alarms", 3),
	BeingOnTime("Being on time", 4),
	ForgettingThings("Forgetting things", 5);

	companion object {
		fun resolvePrimary(selectedStruggles: Set<String>): OnboardingStruggle? {
			return entries
				.filter { it.analyticsKey in selectedStruggles }
				.minByOrNull { it.priority }
		}
	}
}

data class OnboardingPersonalization(
	@param:StringRes val wakeUpTitleRes: Int,
	@param:StringRes val defaultAlarmMessageRes: Int,
	@param:StringRes val lockScreenTitleRes: Int,
	@param:StringRes val lockScreenSubtitleRes: Int,
)

fun OnboardingStruggle?.toPersonalization(): OnboardingPersonalization {
	return when (this ?: OnboardingStruggle.WakingUpOnTime) {
		OnboardingStruggle.WakingUpOnTime -> OnboardingPersonalization(
			wakeUpTitleRes = R.string.onboarding_v4_wakeup_title_waking_up,
			defaultAlarmMessageRes = R.string.onboarding_v4_default_msg_waking_up,
			lockScreenTitleRes = R.string.onboarding_v4_preview_title_waking_up,
			lockScreenSubtitleRes = R.string.onboarding_v4_preview_subtitle_waking_up,
		)
		OnboardingStruggle.HeavySleeper -> OnboardingPersonalization(
			wakeUpTitleRes = R.string.onboarding_v4_wakeup_title_heavy_sleeper,
			defaultAlarmMessageRes = R.string.onboarding_v4_default_msg_heavy_sleeper,
			lockScreenTitleRes = R.string.onboarding_v4_preview_title_heavy_sleeper,
			lockScreenSubtitleRes = R.string.onboarding_v4_preview_subtitle_heavy_sleeper,
		)
		OnboardingStruggle.IgnoringAlarms -> OnboardingPersonalization(
			wakeUpTitleRes = R.string.onboarding_v4_wakeup_title_ignoring,
			defaultAlarmMessageRes = R.string.onboarding_v4_default_msg_ignoring,
			lockScreenTitleRes = R.string.onboarding_v4_preview_title_ignoring,
			lockScreenSubtitleRes = R.string.onboarding_v4_preview_subtitle_ignoring,
		)
		OnboardingStruggle.BeingOnTime -> OnboardingPersonalization(
			wakeUpTitleRes = R.string.onboarding_v4_wakeup_title_being_on_time,
			defaultAlarmMessageRes = R.string.onboarding_v4_default_msg_being_on_time,
			lockScreenTitleRes = R.string.onboarding_v4_preview_title_being_on_time,
			lockScreenSubtitleRes = R.string.onboarding_v4_preview_subtitle_being_on_time,
		)
		OnboardingStruggle.ForgettingThings -> OnboardingPersonalization(
			wakeUpTitleRes = R.string.onboarding_v4_wakeup_title_forgetting,
			defaultAlarmMessageRes = R.string.onboarding_v4_default_msg_forgetting,
			lockScreenTitleRes = R.string.onboarding_v4_preview_title_forgetting,
			lockScreenSubtitleRes = R.string.onboarding_v4_preview_subtitle_forgetting,
		)
	}
}

data class OnboardingUiState4(
	val selectedStruggles: Set<String> = emptySet(),
	val primaryStruggle: OnboardingStruggle? = null,
	val selectedProfile: String? = null,
	val wakeUpHour: Int = 7,
	val wakeUpMinute: Int = 0,
	val defaultFrequencyMin: Long = 2L,
	val defaultWindowMinutes: Int = 30,
	val savedAlarmId: Int? = null,
	val alarmData: AlarmData? = null,
	val previewAlarmTimes: List<Long> = emptyList(),
	val shouldRestoreAlarmOnFinish: Boolean = false,
	val onboardingFlow: OnboardingFlow = OnboardingFlow.ONBOARDING_FLOW_UNSPECIFIED,
) {
	override fun toString(): String {
		return "OnboardingUiState4: primaryStruggle=$primaryStruggle, wakeUp=${wakeUpHour}:${wakeUpMinute}, alarmData=$alarmData, onboardingFlow=$onboardingFlow"
	}
}
