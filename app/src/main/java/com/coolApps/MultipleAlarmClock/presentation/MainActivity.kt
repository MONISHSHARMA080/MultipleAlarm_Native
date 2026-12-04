package com.coolApps.MultipleAlarmClock.presentation

import android.app.Activity
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.util.Log
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.lifecycle.lifecycleScope
import com.coolApps.MultipleAlarmClock.data.background.EngagementScheduler
import com.coolApps.MultipleAlarmClock.presentation.navigation.DeepLinkEvent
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
import java.util.Locale

private const val DEEP_LINK_SCHEME = "alarmapp"
private const val DEEP_LINK_ONBOARDING_HOST = "onboarding"

private val HOST_ROUTES: Map<String, Screen> = mapOf(
	"home" to Screen.AlarmContainer,
	"settings" to Screen.SettingsScreen,
	"create" to Screen.AlarmCreateRoute,
	"onboarding1" to Screen.OnboardingScreen,
	"onboarding2" to Screen.OnboardingScreen2,
	"onboarding3" to Screen.OnboardingScreen3,
	"onboarding4" to Screen.OnboardingScreen4,
	"onboarding5" to Screen.OnboardingScreen5,
	"onboarding6" to Screen.OnboardingScreenB1,
	"onboarding7" to Screen.OnboardingScreenB2,
	"onboarding8" to Screen.OnboardingScreenB3,
	"onboarding9" to Screen.OnboardingScreenB4,
	"onboarding10" to Screen.OnboardingScreenB5,
)

private val ONBOARDING_PATH_ROUTES: Map<String, Screen> = mapOf(
	"a1" to Screen.OnboardingScreen,
	"a2" to Screen.OnboardingScreen2,
	"a3" to Screen.OnboardingScreen3,
	"a4" to Screen.OnboardingScreen4,
	"a5" to Screen.OnboardingScreen5,
	"b1" to Screen.OnboardingScreenB1,
	"v1" to Screen.OnboardingScreenB1,
	"b2" to Screen.OnboardingScreenB2,
	"v2" to Screen.OnboardingScreenB2,
	"b3" to Screen.OnboardingScreenB3,
	"v3" to Screen.OnboardingScreenB3,
	"b4" to Screen.OnboardingScreenB4,
	"v4" to Screen.OnboardingScreenB4,
	"b5" to Screen.OnboardingScreenB5,
	"v5" to Screen.OnboardingScreenB5,
)

@Inject
@ContributesIntoMap(AppScope::class, binding<Activity>())
@ActivityKey
class MainActivity(
	private val analytics: Analytics,
	private val notificationHandler: NotificationHandler,
	private val metroViewModelFactory: MetroViewModelFactory,
) : ComponentActivity() {

	private val navViewModel: NavigationViewModel by viewModels { metroViewModelFactory }
	private var deepLinkEvent by mutableStateOf<DeepLinkEvent?>(null)

	override fun onCreate(savedInstanceState: Bundle?) {
		val splashScreen = installSplashScreen()
		super.onCreate(savedInstanceState)
		if (savedInstanceState == null) {
			parseDeepLinkIntent(intent)?.let { screen ->
				deepLinkEvent = DeepLinkEvent(screen)
			}
		}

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
							deepLinkEvent = deepLinkEvent,
							onConsumeDeepLink = { deepLinkEvent = null },
						)
					}
				}
			}
		} catch (e: Exception) {
			logD(" \n\n\n\n\n\n [FATAL] --> error occurred in the onCreate, and it is ${e}\n}")
			analytics.captureEvent("main activity class got error", mapOf(
				"error Exception" to e.toString()
			))
		}
	}

	override fun onNewIntent(intent: Intent) {
		super.onNewIntent(intent)
		setIntent(intent)
		parseDeepLinkIntent(intent)?.let { screen ->
			deepLinkEvent = DeepLinkEvent(screen)
		}
	}

	fun parseDeepLinkIntent(intent: Intent?): Screen? {
		if (intent == null || intent.action != Intent.ACTION_VIEW) return null
		val data: Uri = intent.data ?: return null
		if (data.scheme != DEEP_LINK_SCHEME) return null
		val host = data.host?.lowercase(Locale.US) ?: return null
		if (host == DEEP_LINK_ONBOARDING_HOST) {
			val subPath = data.path?.trim('/')?.lowercase(Locale.US).orEmpty()
			return if (subPath.isEmpty()) Screen.OnboardingScreen else ONBOARDING_PATH_ROUTES[subPath]
		}
		return HOST_ROUTES[host]
	}
}

fun logD(message: String) {
	Log.d("AAAAA", message)
}
