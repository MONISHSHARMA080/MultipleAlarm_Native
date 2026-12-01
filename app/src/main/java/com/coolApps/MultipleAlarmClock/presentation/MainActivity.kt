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
import androidx.lifecycle.ViewModelProvider
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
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
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

@Inject
@ContributesIntoMap(AppScope::class, binding<Activity>())
@ActivityKey
class MainActivity(
	private val analytics: Analytics,
	private val notificationHandler: NotificationHandler,
	private val metroViewModelFactory: MetroViewModelFactory,
) : ComponentActivity() {

	override val defaultViewModelProviderFactory: ViewModelProvider.Factory
		get() = metroViewModelFactory

	private val navViewModel: NavigationViewModel by viewModels()
	private val coroutineScope = CoroutineScope(Dispatchers.Main)

	override fun onCreate(savedInstanceState: Bundle?) {
		val splashScreen = installSplashScreen()
		super.onCreate(savedInstanceState)
		val deepLinkScreen: Screen? = parseDeepLinkIntent(intent)

		coroutineScope.launch(Dispatchers.Main) {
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
							deepLinkScreen = deepLinkScreen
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
	}

	fun parseDeepLinkIntent(intent: Intent?): Screen? {
		if (intent == null || intent.action != Intent.ACTION_VIEW) return null
		val data: Uri = intent.data ?: return null
		logD("Deep link is data:$data and intent.data:${intent.data} intent.action: ${intent.action} and intent:$intent")
		return when (data.scheme) {
			"alarmapp" if data.host == "home" -> Screen.AlarmContainer
			"alarmapp" if data.host == "settings" -> Screen.SettingsScreen
			"alarmapp" if data.host == "create" -> Screen.AlarmCreateRoute
			"alarmapp" if data.host == "onboarding" -> Screen.OnboardingScreen
			"alarmapp" if data.host == "settings" -> Screen.SettingsScreen
			"alarmapp" if data.host == "create" -> Screen.AlarmCreateRoute
			"alarmapp" if data.host == "onboarding" -> Screen.OnboardingScreen
			"alarmapp" if data.host == "onboarding4" -> Screen.OnboardingScreen4
			else -> null
		}
	}
}

fun logD(message: String): Unit {
	Log.d("AAAAA", message)
}
