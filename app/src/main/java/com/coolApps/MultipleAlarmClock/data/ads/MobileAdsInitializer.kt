package com.coolApps.MultipleAlarmClock.data.ads

import android.content.Context
import com.coolApps.MultipleAlarmClock.BuildConfig
import com.coolApps.MultipleAlarmClock.di.ApplicationContext
import com.coolApps.MultipleAlarmClock.di.ApplicationScope
import com.coolApps.MultipleAlarmClock.di.IoDispatcher
import com.google.android.libraries.ads.mobile.sdk.MobileAds
import com.google.android.libraries.ads.mobile.sdk.initialization.InitializationConfig
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.SingleIn
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.util.concurrent.atomic.AtomicBoolean

@SingleIn(AppScope::class)
@Inject
class MobileAdsInitializer(
	@ApplicationContext private val context: Context,
	@ApplicationScope private val applicationScope: CoroutineScope,
	@IoDispatcher private val ioDispatcher: CoroutineDispatcher,
) {
	private val started = AtomicBoolean(false)
	private val _adsInitialized = MutableStateFlow(false)
	val adsInitialized: StateFlow<Boolean> = _adsInitialized.asStateFlow()

	fun initialize() {
		if (!started.compareAndSet(false, true)) return
		applicationScope.launch(ioDispatcher) {
			if (!MobileAds.isInitialized) {
				MobileAds.initialize(
					context,
					InitializationConfig.Builder(BuildConfig.ADMOB_APP_ID).build(),
				)
			}
			_adsInitialized.value = true
		}
	}
}
