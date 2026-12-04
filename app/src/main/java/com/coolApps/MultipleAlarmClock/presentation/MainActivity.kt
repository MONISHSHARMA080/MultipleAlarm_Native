package com.coolApps.MultipleAlarmClock.presentation

import android.app.Activity
import android.content.Intent
import android.net.Uri
import java.util.Locale
import android.os.Bundle
import android.util.Log
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.lifecycle.lifecycleScope
import com.coolApps.MultipleAlarmClock.data.background.EngagementScheduler
import com.coolApps.MultipleAlarmClock.presentation.navigation.NavigationStack
import com.coolApps.MultipleAlarmClock.presentation.navigation.NavigationViewModel
import com.coolApps.MultipleAlarmClock.presentation.navigation.Screen
import com.coolApps.MultipleAlarmClock.util.Analytics
import com.coolApps.MultipleAlarmClock.util.NotificationHandler
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.ContributesIntoMap
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.binding
import dev.zacsweers.metrox.android.ActivityKey
import dev.zacsweers.metrox.viewmodel.LocalMetroViewModelFactory
import dev.zacsweers.metrox.viewmodel.MetroViewModelFactory
import kotlinx.coroutines.launch

@Inject
@ContributesIntoMap(AppScope::class, binding<Activity>())
@ActivityKey
class MainActivity(
	private val analytics: Analytics,
	private val notificationHandler: NotificationHandler,
	private val metroViewModelFactory: MetroViewModelFactory,
) : ComponentActivity() {

	private val navViewModel: NavigationViewModel by viewModels { metroViewModelFactory }
	private var deepLinkScreen by mutableStateOf<Screen?>(null)
	private var deepLinkVersion by mutableIntStateOf(0)

	override fun onCreate(savedInstanceState: Bundle?) {
		installSplashScreen()
		super.onCreate(savedInstanceState)
		deepLinkScreen = parseDeepLinkIntent(intent)

		lifecycleScope.launch {
			notificationHandler.createNotificationChannels()
			EngagementScheduler.ensureScheduled(this@MainActivity, analytics.getEngagementConfig())
		}

		try {
			enableEdgeToEdge()

			setContent {
				CompositionLocalProvider(LocalMetroViewModelFactory provides metroViewModelFactory) {
					ExpressiveAlarmTheme {
						NavigationStack(
							navViewModel = navViewModel,
							deepLinkScreen = deepLinkScreen,
							deepLinkVersion = deepLinkVersion,
						)
					}
				}
			}
		} catch (e: Exception) {
			logD(" \n\n\n\n\n\n [FATAL] --> error occurred in the onCreate, and it is ${e}\n}")
			analytics.captureEvent(
				"main activity class got error",
				mapOf("error Exception" to e.toString()),
			)
		}
	}

	override fun onNewIntent(intent: Intent) {
		super.onNewIntent(intent)
		setIntent(intent)
		parseDeepLinkIntent(intent)?.let { target ->
			deepLinkScreen = target
			deepLinkVersion++
		}
	}

	fun parseDeepLinkIntent(intent: Intent?): Screen? {
		if (intent == null || intent.action != Intent.ACTION_VIEW) return null
		val data: Uri = intent.data ?: return null
		logD("Deep link is data:$data and intent.data:${intent.data} intent.action: ${intent.action} and intent:$intent")
		if (data.scheme != "alarmapp") return null
		val host = data.host?.lowercase(Locale.US) ?: return null
		val pathSegment = data.pathSegments.firstOrNull()?.lowercase(Locale.US)
		return when (host) {
			"home" -> Screen.AlarmContainer
			"settings" -> Screen.SettingsScreen
			"create" -> Screen.AlarmCreateRoute
			"onboarding" -> resolveOnboardingPath(pathSegment)
			else -> resolveOnboardingHost(host)
		}
	}

	private fun resolveOnboardingPath(segment: String?): Screen = when (segment) {
		"a1", "1" -> Screen.OnboardingScreen
		"a2", "2" -> Screen.OnboardingScreen2
		"a3", "3" -> Screen.OnboardingScreen3
		"a4", "4" -> Screen.OnboardingScreen4
		"a5", "5" -> Screen.OnboardingScreen5
		"b1", "v1", "6" -> Screen.OnboardingScreenB1
		"b2", "v2", "7" -> Screen.OnboardingScreenB2
		"b3", "v3", "8" -> Screen.OnboardingScreenB3
		"b4", "v4", "9" -> Screen.OnboardingScreenB4
		"b5", "v5", "10" -> Screen.OnboardingScreenB5
		else -> Screen.OnboardingScreen5
	}

	private fun resolveOnboardingHost(host: String): Screen? = when (host) {
		"onboarding1" -> Screen.OnboardingScreen
		"onboarding2" -> Screen.OnboardingScreen2
		"onboarding3" -> Screen.OnboardingScreen3
		"onboarding4" -> Screen.OnboardingScreen4
		"onboarding5" -> Screen.OnboardingScreen5
		"onboarding6" -> Screen.OnboardingScreenB1
		"onboarding7" -> Screen.OnboardingScreenB2
		"onboarding8" -> Screen.OnboardingScreenB3
		"onboarding9" -> Screen.OnboardingScreenB4
		"onboarding10" -> Screen.OnboardingScreenB5
		else -> null
	}
}

fun logD(message: String) {
	Log.d("AAAAA", message)
}
