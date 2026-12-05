package com.coolApps.MultipleAlarmClock.data.local

import androidx.room3.Dao
import androidx.room3.Delete
import androidx.room3.Insert
import androidx.room3.Query
import androidx.room3.Update
import androidx.room3.Upsert
import kotlinx.coroutines.flow.Flow

@Dao
interface AlarmDao {

	@Insert
	suspend fun insert(alarmData: AlarmData): Long

	@Delete
	suspend fun deleteAlarm(alarm: AlarmData): Int

	@Query("SELECT * FROM AlarmData")
	suspend fun getAllAlarms(): List<AlarmData>

	@Query("SELECT * FROM AlarmData ORDER BY startTime ASC, endTime ASC")
	fun getAllAlarmsFlow(): Flow<List<AlarmData>>

	/** -1L when update occurs, otherwise the inserted row ID. */
	@Upsert
	suspend fun updateOrInsert(alarmData: AlarmData): Long

	@Update
	suspend fun updateAlarm(alarmData: AlarmData): Int

	@Query("SELECT * FROM AlarmData WHERE id = :id")
	suspend fun getAlarmById(id: Int): AlarmData?

	@Query(
		"""
		SELECT *
		FROM AlarmData
		WHERE is_ready_to_use = 1
		  AND endTime > :now
		ORDER BY endTime ASC
		LIMIT 1
		""",
	)
	suspend fun getNextUpcomingAlarm(now: Long): AlarmData?

	@Query(
		"""
		SELECT MAX(endTime)
		FROM AlarmData
		WHERE is_ready_to_use = 0
		  AND endTime <= :now
		""",
	)
	suspend fun getLastCompletedAlarmTime(now: Long): Long?
}
