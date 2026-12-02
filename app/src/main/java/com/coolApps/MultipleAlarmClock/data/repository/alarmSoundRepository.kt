package com.coolApps.MultipleAlarmClock.data.repository

import android.content.Context
import android.media.RingtoneManager
import androidx.core.net.toUri
import com.coolApps.MultipleAlarmClock.data.model.AlarmSound
import com.coolApps.MultipleAlarmClock.di.ApplicationContext
import com.coolApps.MultipleAlarmClock.di.IoDispatcher
import dev.zacsweers.metro.Inject
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.withContext

@Inject
class AlarmSoundRepository(
	@ApplicationContext private val context: Context,
	@IoDispatcher private val ioDispatcher: CoroutineDispatcher,
) {
	fun getAlarmSoundsStream(): Flow<List<AlarmSound>> = flow {
		emit(withContext(ioDispatcher) { queryRingtones() })
	}

	private fun queryRingtones(): List<AlarmSound> {
		val ringtoneManager = RingtoneManager(context).apply { setType(RingtoneManager.TYPE_ALARM) }
		val cursor = ringtoneManager.cursor
		val sounds = mutableListOf<AlarmSound>()
		cursor.use { alarmCursor ->
			while (alarmCursor.moveToNext()) {
				val position = alarmCursor.position
				val title = ringtoneManager.getRingtone(position)?.getTitle(context) ?: "Unknown"
				sounds += AlarmSound(title = title, soundUri = ringtoneManager.getRingtoneUri(position))
			}
		}
		return sounds
	}

	suspend fun resolveSound(uriString: String?): AlarmSound? {
		if (uriString == null) return null
		return withContext(ioDispatcher) {
			val uri = uriString.toUri()
			val title = RingtoneManager.getRingtone(context, uri)?.getTitle(context) ?: return@withContext null
			AlarmSound(title = title, soundUri = uri)
		}
	}
}
