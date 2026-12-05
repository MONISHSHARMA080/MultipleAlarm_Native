package com.coolApps.MultipleAlarmClock

import android.app.Application
import androidx.work.Configuration
import com.coolApps.MultipleAlarmClock.di.AppGraph
import com.revenuecat.purchases.LogLevel
import com.revenuecat.purchases.Purchases
import com.revenuecat.purchases.PurchasesConfiguration
import dev.zacsweers.metro.createGraphFactory
import dev.zacsweers.metrox.android.MetroAppComponentProviders
import dev.zacsweers.metrox.android.MetroApplication
import java.util.Locale

class AlarmApp : Application(), Configuration.Provider, MetroApplication {

	private val appGraph: AppGraph by lazy {
		createGraphFactory<AppGraph.Factory>().create(this)
	}

	override val appComponentProviders: MetroAppComponentProviders
		get() = appGraph

	override fun onCreate() {
		super.onCreate()
		appGraph.notificationHandler.createNotificationChannels()
		if (!Purchases.isConfigured) {
			Purchases.logLevel = if (BuildConfig.DEBUG) LogLevel.DEBUG else LogLevel.WARN
			Purchases.configure(
				PurchasesConfiguration.Builder(this, BuildConfig.REVENUECAT_API_KEY)
					.preferredUILocaleOverride(Locale.getDefault().language)
					.build()
			)
		}
		appGraph.mobileAdsInitializer.initialize()
	}

	override val workManagerConfiguration: Configuration
		get() = Configuration.Builder()
			.setWorkerFactory(appGraph.workerFactory)
			.build()
}
