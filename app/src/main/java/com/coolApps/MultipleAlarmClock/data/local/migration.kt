package com.coolApps.MultipleAlarmClock.data.local

import androidx.room3.migration.Migration
import androidx.sqlite.SQLiteConnection
import androidx.sqlite.execSQL

val MIGRATION_1_2 = object : Migration(1, 2) {
	override suspend fun migrate(connection: SQLiteConnection) {
		connection.execSQL("ALTER TABLE AlarmData ADD COLUMN sound TEXT")
	}
}

val MIGRATION_2_3 = object : Migration(2, 3) {
	override suspend fun migrate(connection: SQLiteConnection) {
		connection.execSQL("ALTER TABLE AlarmData ADD COLUMN repeat_days INTEGER DEFAULT NULL")
	}
}

val MIGRATION_3_4 = object : Migration(3, 4) {
	override suspend fun migrate(connection: SQLiteConnection) {
		connection.execSQL("ALTER TABLE AlarmData ADD COLUMN is_force_loud_volume INTEGER NOT NULL DEFAULT 0")
	}
}

val MIGRATION_4_5 = object : Migration(4, 5) {
	override suspend fun migrate(connection: SQLiteConnection) {
		connection.execSQL("ALTER TABLE AlarmData ADD COLUMN ring_duration_in_min INTEGER NOT NULL DEFAULT 2")
	}
}

val MIGRATION_5_6 = object : Migration(5, 6) {
	override suspend fun migrate(connection: SQLiteConnection) {
		connection.execSQL("ALTER TABLE `AlarmData` ADD COLUMN `alarm_volume` REAL DEFAULT NULL")
		connection.execSQL("UPDATE `AlarmData` SET `alarm_volume` = 1.0 WHERE `is_force_loud_volume` = 1")
	}
}

val MIGRATION_6_7 = object : Migration(6, 7) {
	override suspend fun migrate(connection: SQLiteConnection) {
		connection.execSQL("ALTER TABLE `AlarmData` ADD COLUMN `mission` TEXT DEFAULT NULL")
	}
}