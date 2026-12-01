package com.coolApps.MultipleAlarmClock.data.repository

import com.coolApps.MultipleAlarmClock.data.repository.AlarmLocalDataSource
import com.coolApps.MultipleAlarmClock.data.local.AlarmData
import com.coolApps.MultipleAlarmClock.domain.repository.AlarmRepository
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.ContributesBinding
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.SingleIn
import kotlinx.coroutines.flow.Flow

@Inject
@SingleIn(AppScope::class)
@ContributesBinding(AppScope::class)
class AlarmRepositoryImpl(
	private val localDataSource: AlarmLocalDataSource
) : AlarmRepository {
	override fun getAlarmsStream(): Flow<List<AlarmData>> {
		return localDataSource.getAlarmsStream()
	}

	override suspend fun getAllAlarms(): List<AlarmData> {
		return localDataSource.getAllAlarms()
	}

	override suspend fun getAlarmById(id: Int): AlarmData? {
		return localDataSource.getAlarmById(id)
	}

	override suspend fun saveAlarm(alarm: AlarmData): Long {
		return localDataSource.insertAlarm(alarm)
	}

	override suspend fun upsertAlarm(alarm: AlarmData): Long {
		return localDataSource.upsertAlarm(alarm)
	}

	override suspend fun deleteAlarm(alarm: AlarmData): Int {
		return  localDataSource.deleteAlarm(alarm)
	}

	override suspend fun updateAlarm(alarm: AlarmData): Int {
		return localDataSource.updateAlarm(alarm)
	}

}