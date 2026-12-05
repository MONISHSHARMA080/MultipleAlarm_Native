package com.coolApps.MultipleAlarmClock.di

import android.app.Application
import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.core.DataStoreFactory
import androidx.datastore.core.handlers.ReplaceFileCorruptionHandler
import androidx.datastore.dataStoreFile
import androidx.room3.Room
import androidx.sqlite.driver.AndroidSQLiteDriver
import com.coolApps.MultipleAlarmClock.FakeAlarmRepository
import com.coolApps.MultipleAlarmClock.data.background.EngagementWorker
import com.coolApps.MultipleAlarmClock.data.background.ResetAlarmAfterBoot
import com.coolApps.MultipleAlarmClock.data.local.AlarmDatabase
import com.coolApps.MultipleAlarmClock.data.preferences.Settings
import com.coolApps.MultipleAlarmClock.data.preferences.SettingsSerializer
import com.coolApps.MultipleAlarmClock.data.repository.AlarmRepositoryImpl
import com.coolApps.MultipleAlarmClock.domain.repository.AlarmRepository
import com.coolApps.MultipleAlarmClock.domain.usecase.RescheduleAlarmUseCase
import com.coolApps.MultipleAlarmClock.domain.usecase.StartAlarmSeriesUseCase
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.DependencyGraph
import dev.zacsweers.metro.Provides
import dev.zacsweers.metro.SingleIn
import dev.zacsweers.metro.createGraphFactory
import dev.zacsweers.metrox.android.MetroAppComponentProviders
import dev.zacsweers.metrox.android.MetroApplication
import dev.zacsweers.metrox.viewmodel.ViewModelGraph
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestDispatcher

@DependencyGraph(
	scope = AppScope::class,
	excludes = [
		StorageModule::class,
		DispatcherModule::class,
		AlarmRepositoryImpl::class,
		EngagementWorker.Factory::class,
		ResetAlarmAfterBoot.Factory::class,
	],
)
interface TestAppGraph : MetroAppComponentProviders, ViewModelGraph {
	val startAlarmSeriesUseCase: StartAlarmSeriesUseCase
	val rescheduleAlarmUseCase: RescheduleAlarmUseCase

	@Provides
	@SingleIn(AppScope::class)
	fun provideDatabase(
		@ApplicationContext context: Context,
	): AlarmDatabase =
		Room.inMemoryDatabaseBuilder<AlarmDatabase>(context)
			.setDriver(AndroidSQLiteDriver())
			.allowMainThreadQueries()
			.build()

	@Provides
	@SingleIn(AppScope::class)
	fun provideProtoDataStore(
		@ApplicationContext context: Context,
	): DataStore<Settings> =
		DataStoreFactory.create(
			serializer = SettingsSerializer,
			produceFile = { context.dataStoreFile("test_user_settings.pb") },
			corruptionHandler = ReplaceFileCorruptionHandler { SettingsSerializer.defaultValue },
		)

	@Provides
	@DefaultDispatcher
	fun provideDefaultDispatcher(
		@IoDispatcher testDispatcher: CoroutineDispatcher,
	): CoroutineDispatcher = testDispatcher

	@Provides
	@MainDispatcher
	fun provideMainDispatcher(
		@IoDispatcher testDispatcher: CoroutineDispatcher,
	): CoroutineDispatcher = testDispatcher

	@Provides
	@SingleIn(AppScope::class)
	@ApplicationScope
	fun provideApplicationScope(
		@IoDispatcher testDispatcher: CoroutineDispatcher,
	): CoroutineScope = CoroutineScope(SupervisorJob() + testDispatcher)

	@DependencyGraph.Factory
	fun interface Factory {
		fun create(
			@Provides @ApplicationContext context: Context,
			@Provides alarmRepository: AlarmRepository,
			@Provides @IoDispatcher ioDispatcher: CoroutineDispatcher,
		): TestAppGraph
	}
}

class TestAlarmApp : Application(), MetroApplication {
	val fakeAlarmRepository: FakeAlarmRepository = FakeAlarmRepository()
	val testDispatcher: TestDispatcher = StandardTestDispatcher()

	val testGraph: TestAppGraph by lazy {
		createGraphFactory<TestAppGraph.Factory>().create(
			context = this,
			alarmRepository = fakeAlarmRepository,
			ioDispatcher = testDispatcher,
		)
	}

	override val appComponentProviders: MetroAppComponentProviders
		get() = testGraph
}
