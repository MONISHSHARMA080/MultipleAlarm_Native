package com.coolApps.MultipleAlarmClock.di

import android.app.AlarmManager
import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.core.DataStoreFactory
import androidx.datastore.core.handlers.ReplaceFileCorruptionHandler
import androidx.datastore.dataStoreFile
import androidx.room3.Room
import androidx.sqlite.driver.AndroidSQLiteDriver
import com.coolApps.MultipleAlarmClock.data.local.AlarmDao
import com.coolApps.MultipleAlarmClock.data.local.AlarmDatabase
import com.coolApps.MultipleAlarmClock.data.local.MIGRATION_1_2
import com.coolApps.MultipleAlarmClock.data.local.MIGRATION_2_3
import com.coolApps.MultipleAlarmClock.data.local.MIGRATION_3_4
import com.coolApps.MultipleAlarmClock.data.local.MIGRATION_4_5
import com.coolApps.MultipleAlarmClock.data.local.MIGRATION_5_6
import com.coolApps.MultipleAlarmClock.data.preferences.Settings
import com.coolApps.MultipleAlarmClock.data.preferences.SettingsSerializer
import com.coolApps.MultipleAlarmClock.util.Analytics
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.BindingContainer
import dev.zacsweers.metro.ContributesTo
import dev.zacsweers.metro.Provides
import dev.zacsweers.metro.Qualifier
import dev.zacsweers.metro.SingleIn
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob

@Qualifier
@Retention(AnnotationRetention.BINARY)
annotation class ApplicationContext

@Qualifier
@Retention(AnnotationRetention.BINARY)
annotation class IoDispatcher

@Qualifier
@Retention(AnnotationRetention.BINARY)
annotation class DefaultDispatcher

@Qualifier
@Retention(AnnotationRetention.BINARY)
annotation class MainDispatcher

@Qualifier
@Retention(AnnotationRetention.BINARY)
annotation class ApplicationScope

@BindingContainer
@ContributesTo(AppScope::class)
object StorageModule {

	@Provides
	@SingleIn(AppScope::class)
	fun provideDatabase(@ApplicationContext context: Context): AlarmDatabase {
		return Room.databaseBuilder<AlarmDatabase>(
			context = context,
			name = "alarm-database"
		)
			.setDriver(AndroidSQLiteDriver())
			.addMigrations(MIGRATION_1_2, MIGRATION_2_3, MIGRATION_3_4, MIGRATION_4_5, MIGRATION_5_6)
			.build()
	}

	@Provides
	@SingleIn(AppScope::class)
	fun provideProtoDataStore(@ApplicationContext context: Context): DataStore<Settings> {
		return DataStoreFactory.create(
			serializer = SettingsSerializer,
			produceFile = { context.dataStoreFile("user_settings.pb") },
			corruptionHandler = ReplaceFileCorruptionHandler { SettingsSerializer.defaultValue },
		)
	}
}

@BindingContainer
@ContributesTo(AppScope::class)
object AppModule {

	@Provides
	fun provideAlarmDao(db: AlarmDatabase): AlarmDao = db.alarmDao()

	@Provides
	fun provideAlarmManager(@ApplicationContext context: Context): AlarmManager {
		return context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
	}

	@Provides
	@SingleIn(AppScope::class)
	fun provideAnalytics(
		@ApplicationContext context: Context,
		settingsDataStore: DataStore<Settings>,
		@ApplicationScope applicationScope: CoroutineScope,
		@IoDispatcher ioDispatcher: CoroutineDispatcher,
	): Analytics {
		return Analytics(context, settingsDataStore, applicationScope, ioDispatcher)
	}
}

@BindingContainer
@ContributesTo(AppScope::class)
object DispatcherModule {

	@Provides
	@IoDispatcher
	fun provideIoDispatcher(): CoroutineDispatcher =
		Dispatchers.IO

	@Provides
	@DefaultDispatcher
	@Suppress("InjectDispatcher")
	fun provideDefaultDispatcher(): CoroutineDispatcher =
		Dispatchers.Default

	@Provides
	@MainDispatcher
	@Suppress("InjectDispatcher")
	fun provideMainDispatcher(): CoroutineDispatcher =
		Dispatchers.Main

	@Provides
	@SingleIn(AppScope::class)
	@ApplicationScope
	fun provideApplicationScope(
		@DefaultDispatcher defaultDispatcher: CoroutineDispatcher,
	): CoroutineScope =
		CoroutineScope(SupervisorJob() + defaultDispatcher)
}
