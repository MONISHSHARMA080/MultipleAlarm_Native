package com.coolApps.MultipleAlarmClock.di

import android.content.Context
import com.coolApps.MultipleAlarmClock.data.ads.MobileAdsInitializer
import com.coolApps.MultipleAlarmClock.util.NotificationHandler
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.DependencyGraph
import dev.zacsweers.metro.Provides
import dev.zacsweers.metrox.android.MetroAppComponentProviders
import dev.zacsweers.metrox.viewmodel.ViewModelGraph

@DependencyGraph(AppScope::class)
interface AppGraph : MetroAppComponentProviders, ViewModelGraph {
	val workerFactory: MetroWorkerFactory
	val mobileAdsInitializer: MobileAdsInitializer
	val notificationHandler: NotificationHandler

	@DependencyGraph.Factory
	fun interface Factory {
		fun create(@Provides @ApplicationContext applicationContext: Context): AppGraph
	}
}
