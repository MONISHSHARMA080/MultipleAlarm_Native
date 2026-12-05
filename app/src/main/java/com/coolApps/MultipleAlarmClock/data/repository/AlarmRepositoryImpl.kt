package com.coolApps.MultipleAlarmClock.data.repository

import com.coolApps.MultipleAlarmClock.data.local.AlarmDao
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
	private val alarmDao: AlarmDao,
) : AlarmRepository {
	override fun getAlarmsStream(): Flow<List<AlarmData>> = alarmDao.getAllAlarmsFlow()

	override suspend fun getAllAlarms(): List<AlarmData> = alarmDao.getAllAlarms()

	override suspend fun getAlarmById(id: Int): AlarmData? = alarmDao.getAlarmById(id)

	override suspend fun saveAlarm(alarm: AlarmData): Long = alarmDao.insert(alarm)

	override suspend fun upsertAlarm(alarm: AlarmData): Long = alarmDao.updateOrInsert(alarm)

	override suspend fun deleteAlarm(alarm: AlarmData): Int = alarmDao.deleteAlarm(alarm)

	override suspend fun updateAlarm(alarm: AlarmData): Int = alarmDao.updateAlarm(alarm)

	override suspend fun getNextUpcomingAlarm(now: Long): AlarmData? = alarmDao.getNextUpcomingAlarm(now)

	override suspend fun getLastCompletedAlarmTime(now: Long): Long? = alarmDao.getLastCompletedAlarmTime(now)
}