package com.coolApps.MultipleAlarmClock.receiver

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFocusRequest
import android.media.AudioManager
import android.media.MediaPlayer
import android.net.Uri
import android.util.Log
import com.coolApps.MultipleAlarmClock.di.ApplicationContext
import com.coolApps.MultipleAlarmClock.di.IoDispatcher
import com.coolApps.MultipleAlarmClock.di.MainDispatcher
import com.coolApps.MultipleAlarmClock.util.Analytics
import dev.zacsweers.metro.Inject
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.IOException
import kotlin.math.roundToInt
import kotlin.time.Duration.Companion.milliseconds

@Inject
class PlayAlarm(
	@ApplicationContext context: Context,
	private val analytics: Analytics,
	@IoDispatcher private val ioDispatcher: CoroutineDispatcher,
	@MainDispatcher mainDispatcher: CoroutineDispatcher,
) {
	private val appContext = context.applicationContext
	private val audioManager =
		appContext.getSystemService(Context.AUDIO_SERVICE) as AudioManager

	private var mediaPlayer: MediaPlayer? = null
	private var hasAudioFocus = false
	private var isFocusRequested = false
	private var originalAlarmVolume: Int? = null

	private val alarmAudioAttributes: AudioAttributes = AudioAttributes.Builder()
		.setUsage(AudioAttributes.USAGE_ALARM)
		.setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
		.build()

	private val audioFocusRequest: AudioFocusRequest by lazy {
		AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN_TRANSIENT_EXCLUSIVE)
			.setAudioAttributes(alarmAudioAttributes)
			.setAcceptsDelayedFocusGain(true)
			.setOnAudioFocusChangeListener(audioFocusChangeListener)
			.build()
	}

	private var playJob: Job? = null

	private val mainScope = CoroutineScope(SupervisorJob() + mainDispatcher)

	private val audioFocusChangeListener =
		AudioManager.OnAudioFocusChangeListener { focusChange ->
			mainScope.launch(ioDispatcher) {
				analytics.captureEvent(
					"audio focus changed",
					mapOf("focus_change" to focusChange),
				)
			}

			when (focusChange) {
				AudioManager.AUDIOFOCUS_GAIN -> {
					hasAudioFocus = true
					mediaPlayer?.let { player ->
						startPlayerSafely(player, "play alarm delayed start failed")
					}
				}

				AudioManager.AUDIOFOCUS_LOSS,
				AudioManager.AUDIOFOCUS_LOSS_TRANSIENT,
				AudioManager.AUDIOFOCUS_LOSS_TRANSIENT_CAN_DUCK -> {
					hasAudioFocus = false
				}
			}
		}

	private val mediaPlayerErrorListener =
		MediaPlayer.OnErrorListener { mp, what, extra ->
			mainScope.launch(ioDispatcher) {
				analytics.captureEvent("play alarm error", mapOf("what" to what, "extra" to extra))
			}
			releasePlayerSafely(mp)
			if (mediaPlayer === mp) mediaPlayer = null
			if (hasAudioFocus || isFocusRequested) {
				try {
					audioManager.abandonAudioFocusRequest(audioFocusRequest)
				} catch (e: IllegalArgumentException) {
					Log.d(TAG, "Failed to abandon audio focus on error: ${e.message}")
				}
				hasAudioFocus = false
				isFocusRequested = false
			}
			true
		}

	fun play(soundUri: Uri, alarmVolume: Float? = null) {
		stop(abandonFocus = true)
		if (alarmVolume != null) {
			try {
				originalAlarmVolume = audioManager.getStreamVolume(AudioManager.STREAM_ALARM)
				val maxVolume = audioManager.getStreamMaxVolume(AudioManager.STREAM_ALARM)
				val targetVolume = (alarmVolume.coerceIn(0f, 1f) * maxVolume).roundToInt()
				audioManager.setStreamVolume(AudioManager.STREAM_ALARM, targetVolume, 0)
			} catch (e: SecurityException) {
				Log.d(TAG, "Failed to set stream volume: ${e.message}")
			} catch (e: IllegalArgumentException) {
				Log.d(TAG, "Failed to set stream volume: ${e.message}")
			}
		}

		playJob = mainScope.launch {
			val player = preparePlayerOrNull(soundUri)
			if (player == null) {
				if (playJob === currentCoroutineContext()[Job]) restoreAlarmVolume()
				return@launch
			}
			if (!isActive) {
				releasePlayerSafely(player)
				return@launch
			}

			mediaPlayer = player
			val focusResult = requestAudioFocusWithRetry(player)
			if (!isActive || mediaPlayer !== player) return@launch

			when (focusResult) {
				AudioManager.AUDIOFOCUS_REQUEST_GRANTED -> {
					hasAudioFocus = true
					startPlayerSafely(player, "play alarm start failed")
				}

				AudioManager.AUDIOFOCUS_REQUEST_DELAYED -> {
					hasAudioFocus = false
				}

				AudioManager.AUDIOFOCUS_REQUEST_FAILED -> {
					hasAudioFocus = false
					mainScope.launch(ioDispatcher) {
						analytics.captureEvent("audio focus permanently failed - falling back", emptyMap())
					}
					startPlayerSafely(player, "play alarm fallback start failed")
				}
			}
		}
	}

	fun stop(abandonFocus: Boolean = true) {
		restoreAlarmVolume()

		playJob?.cancel()
		playJob = null

		mediaPlayer?.let { player ->
			try {
				if (player.isPlaying) {
					player.stop()
				}
			} catch (e: IllegalStateException) {
				Log.d(TAG, "Failed to stop media player: ${e.message}")
			}
			releasePlayerSafely(player)
		}
		mediaPlayer = null

		if (abandonFocus && (hasAudioFocus || isFocusRequested)) {
			try {
				audioManager.abandonAudioFocusRequest(audioFocusRequest)
			} catch (e: IllegalArgumentException) {
				Log.d(TAG, "Failed to abandon audio focus: ${e.message}")
			}
			hasAudioFocus = false
			isFocusRequested = false
		}
	}

	fun destroy() {
		stop(abandonFocus = true)
		mainScope.cancel()
	}

	private fun restoreAlarmVolume() {
		originalAlarmVolume?.let { originalVolume ->
			try {
				audioManager.setStreamVolume(AudioManager.STREAM_ALARM, originalVolume, 0)
			} catch (e: SecurityException) {
				Log.d(TAG, "Failed to restore stream volume: ${e.message}")
			} catch (e: IllegalArgumentException) {
				Log.d(TAG, "Failed to restore stream volume: ${e.message}")
			}
			originalAlarmVolume = null
		}
	}

	private suspend fun preparePlayerOrNull(soundUri: Uri): MediaPlayer? {
		val player = MediaPlayer()
		var isSetupComplete = false
		return try {
			withContext(ioDispatcher) {
				configureAndPreparePlayer(player, soundUri)
			}.also {
				isSetupComplete = true
			}
		} finally {
			if (!isSetupComplete) {
				releasePlayerSafely(player)
			}
		}
	}

	private fun configureAndPreparePlayer(player: MediaPlayer, soundUri: Uri): MediaPlayer? {
		return try {
			player.setAudioAttributes(alarmAudioAttributes)
			player.setDataSource(appContext, soundUri)
			player.isLooping = true
			player.setOnErrorListener(mediaPlayerErrorListener)
			player.prepare()
			player
		} catch (e: IOException) {
			onPlayerSetupFailed(player, e)
			null
		} catch (e: IllegalArgumentException) {
			onPlayerSetupFailed(player, e)
			null
		} catch (e: SecurityException) {
			onPlayerSetupFailed(player, e)
			null
		} catch (e: IllegalStateException) {
			onPlayerSetupFailed(player, e)
			null
		}
	}

	private fun onPlayerSetupFailed(player: MediaPlayer, exception: Exception) {
		releasePlayerSafely(player)
		mainScope.launch(ioDispatcher) {
			analytics.captureEvent(
				EVENT_CREATE_FAILED,
				mapOf(KEY_MESSAGE to (exception.message ?: UNKNOWN_ERROR)),
			)
		}
	}

	private suspend fun requestAudioFocusWithRetry(player: MediaPlayer): Int {
		isFocusRequested = true
		var focusResult = audioManager.requestAudioFocus(audioFocusRequest)
		if (focusResult == AudioManager.AUDIOFOCUS_REQUEST_FAILED) {
			for (attempt in 1..MAX_FOCUS_RETRY_ATTEMPTS) {
				delay(FOCUS_RETRY_DELAY_MS.milliseconds)
				if (mediaPlayer !== player) return focusResult
				focusResult = audioManager.requestAudioFocus(audioFocusRequest)
				Log.d(TAG, "repeat audio focus res:$focusResult (attempt=$attempt)")
				if (focusResult != AudioManager.AUDIOFOCUS_REQUEST_FAILED) {
					break
				}
			}
		}
		return focusResult
	}

	private fun startPlayerSafely(player: MediaPlayer, analyticsEvent: String) {
		try {
			if (!player.isPlaying) {
				player.start()
			}
		} catch (e: IllegalStateException) {
			mainScope.launch(ioDispatcher) {
				analytics.captureEvent(
					analyticsEvent,
					mapOf(KEY_MESSAGE to (e.message ?: UNKNOWN_ERROR)),
				)
			}
		}
	}

	private fun releasePlayerSafely(player: MediaPlayer) {
		try {
			player.release()
		} catch (e: IllegalStateException) {
			Log.d(TAG, "Failed to release media player: ${e.message}")
		}
	}

	private companion object {
		const val TAG = "PlayAlarm"
		const val EVENT_CREATE_FAILED = "play alarm create failed"
		const val KEY_MESSAGE = "message"
		const val UNKNOWN_ERROR = "unknown"
		const val MAX_FOCUS_RETRY_ATTEMPTS = 7
		const val FOCUS_RETRY_DELAY_MS = 350L
	}
}