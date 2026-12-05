package com.coolApps.MultipleAlarmClock.receiver

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFocusRequest
import android.media.AudioManager
import android.media.MediaPlayer
import android.net.Uri
import android.os.Build
import android.util.Log
import com.coolApps.MultipleAlarmClock.di.ApplicationContext
import com.coolApps.MultipleAlarmClock.util.Analytics
import dev.zacsweers.metro.Inject
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlin.math.roundToInt
import kotlin.time.Duration.Companion.milliseconds

@Inject
class PlayAlarm(
	@ApplicationContext context: Context,
	private val analytics: Analytics,
) {
	data class PlaybackContext(
		val isForegroundService: Boolean = false,
		val foregroundServiceType: Int = 0,
		val canUseFullScreenIntent: Boolean = false,
		val areNotificationsEnabled: Boolean = false,
	)

	companion object {
		private const val MAX_AUDIO_FOCUS_RETRIES = 5
		private const val AUDIO_FOCUS_RETRY_DELAY_MS = 250L
	}

	private val appContext = context.applicationContext
	private val audioManager =
		appContext.getSystemService(Context.AUDIO_SERVICE) as AudioManager

	private var mediaPlayer: MediaPlayer? = null
	private var hasAudioFocus = false
	private var activeAudioFocusRequest: AudioFocusRequest? = null

	private val audioFocusRequest: AudioFocusRequest by lazy {
		buildAudioFocusRequest(AudioManager.AUDIOFOCUS_GAIN_TRANSIENT_EXCLUSIVE)
	}
	private val fallbackAudioFocusRequest: AudioFocusRequest by lazy {
		buildAudioFocusRequest(AudioManager.AUDIOFOCUS_GAIN_TRANSIENT)
	}

	private var playJob: Job? = null

	private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
	private val mainScope = CoroutineScope(SupervisorJob() + Dispatchers.Main)

	private val audioFocusChangeListener =
		AudioManager.OnAudioFocusChangeListener { focusChange ->
			scope.launch {
				analytics.captureEvent(
					"audio focus changed",
					mapOf("focus_change" to focusChange),
				)
			}

			logD("audio focus changed: $focusChange ,AUDIOFOCUS_GAIN:${AudioManager.AUDIOFOCUS_GAIN}")

			when (focusChange) {
				AudioManager.AUDIOFOCUS_GAIN -> {
					hasAudioFocus = true
					mediaPlayer?.let { player ->
						if (runCatching { !player.isPlaying }.getOrDefault(false)) {
							val startError = startPlayerSafely(player)
							if (startError != null) {
								scope.launch {
									analytics.captureEvent(
										"play alarm delayed start failed",
										mapOf("message" to startError),
									)
								}
							}
						}
					}
				}

				AudioManager.AUDIOFOCUS_LOSS,
				AudioManager.AUDIOFOCUS_LOSS_TRANSIENT,
				AudioManager.AUDIOFOCUS_LOSS_TRANSIENT_CAN_DUCK -> {
					hasAudioFocus = false
				}
			}
		}

	private var originalAlarmVolume: Int? = null

	fun play(
		soundUri: Uri,
		alarmVolume: Float? = null,
		playbackContext: PlaybackContext = PlaybackContext(),
	) {
		stop(abandonFocus = true)
		if (alarmVolume != null) {
			try {
				originalAlarmVolume = audioManager.getStreamVolume(AudioManager.STREAM_ALARM)
				val maxVolume = audioManager.getStreamMaxVolume(AudioManager.STREAM_ALARM)
				val targetVolume = (alarmVolume.coerceIn(0f, 1f) * maxVolume).roundToInt()
				audioManager.setStreamVolume(AudioManager.STREAM_ALARM, targetVolume, 0)
			} catch (e: Exception) {
				logD("Failed to set stream volume: ${e.message}")
			}
		}

		val player = try {
			MediaPlayer().apply {
				setAudioAttributes(
					AudioAttributes.Builder()
						.setUsage(AudioAttributes.USAGE_ALARM)
						.setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
						.build()
				)

				setDataSource(appContext, soundUri)
				isLooping = true

				setOnErrorListener { mp, what, extra ->
					scope.launch {
						analytics.captureEvent(
							"play alarm error",
							mapOf(
								"what" to what,
								"extra" to extra,
							)
						)
					}

					runCatching { mp.release() }

					if (mediaPlayer === mp) {
						mediaPlayer = null
					}

					if (hasAudioFocus) {
						abandonActiveAudioFocus()
					}

					true
				}
				prepare()
			}
		} catch (t: Throwable) {
			scope.launch {
				analytics.captureEvent(
					"play alarm create failed",
					mapOf("message" to (t.message ?: "unknown"))
				)
			}
			return
		}

		mediaPlayer = player

		playJob = mainScope.launch {
			val (focusResult, retriesAttempted) = requestAudioFocusWithRetry(player)

			if (!isActive || mediaPlayer !== player) return@launch

			when (focusResult) {
				AudioManager.AUDIOFOCUS_REQUEST_GRANTED -> {
					hasAudioFocus = true
					activeAudioFocusRequest = audioFocusRequest
					val startError = startPlayerSafely(player)
					if (startError != null) {
						logD("Failed to start alarm playback: $startError")
					}
				}

				AudioManager.AUDIOFOCUS_REQUEST_DELAYED -> {
					hasAudioFocus = false
					activeAudioFocusRequest = audioFocusRequest
				}

				AudioManager.AUDIOFOCUS_REQUEST_FAILED -> {
					handleAudioFocusFailure(
						player = player,
						focusResult = focusResult,
						retriesAttempted = retriesAttempted,
						playbackContext = playbackContext,
					)
				}
			}
		}
	}

	fun stop(abandonFocus: Boolean = true) {
		originalAlarmVolume?.let { originalVolume ->
			try {
				audioManager.setStreamVolume(AudioManager.STREAM_ALARM, originalVolume, 0)
			} catch (e: SecurityException) {
				logD("Failed to restore stream volume: ${e.message}")
			}
			originalAlarmVolume = null
		}

		playJob?.cancel()
		playJob = null

		mediaPlayer?.let { player ->
			runCatching {
				if (player.isPlaying) {
					player.stop()
				}
			}
			runCatching { player.release() }
		}
		mediaPlayer = null

		if (abandonFocus && (hasAudioFocus || activeAudioFocusRequest != null)) {
			abandonActiveAudioFocus()
		}
	}

	fun destroy() {
		stop(abandonFocus = true)
		scope.cancel()
		mainScope.cancel()
	}

	private suspend fun requestAudioFocusWithRetry(player: MediaPlayer): Pair<Int, Int> {
		var focusResult = audioManager.requestAudioFocus(audioFocusRequest)
		if (focusResult != AudioManager.AUDIOFOCUS_REQUEST_FAILED) {
			return focusResult to 0
		}
		var retriesAttempted = 0
		for (attempt in 1..MAX_AUDIO_FOCUS_RETRIES) {
			delay(AUDIO_FOCUS_RETRY_DELAY_MS.milliseconds)
			if (mediaPlayer !== player) {
				return focusResult to retriesAttempted
			}
			retriesAttempted = attempt
			focusResult = audioManager.requestAudioFocus(audioFocusRequest)
			if (focusResult != AudioManager.AUDIOFOCUS_REQUEST_FAILED) {
				break
			}
		}
		return focusResult to retriesAttempted
	}

	private fun handleAudioFocusFailure(
		player: MediaPlayer,
		focusResult: Int,
		retriesAttempted: Int,
		playbackContext: PlaybackContext,
	) {
		val fallbackFocusResult = audioManager.requestAudioFocus(fallbackAudioFocusRequest)
		if (fallbackFocusResult == AudioManager.AUDIOFOCUS_REQUEST_GRANTED) {
			hasAudioFocus = true
			activeAudioFocusRequest = fallbackAudioFocusRequest
			val startError = startPlayerSafely(player)
			if (startError != null) {
				logD("Failed to start alarm playback after transient focus: $startError")
			}
			return
		}
		if (fallbackFocusResult == AudioManager.AUDIOFOCUS_REQUEST_DELAYED) {
			hasAudioFocus = false
			activeAudioFocusRequest = fallbackAudioFocusRequest
			return
		}

		hasAudioFocus = false
		val fallbackPlaybackError = startPlayerSafely(player)
		val properties = mapOf(
			"focus_result" to focusResult,
			"fallback_focus_result" to fallbackFocusResult,
			"retry_count" to retriesAttempted,
			"is_foreground_service" to playbackContext.isForegroundService,
			"foreground_service_type" to playbackContext.foregroundServiceType,
			"can_use_full_screen_intent" to playbackContext.canUseFullScreenIntent,
			"notifications_enabled" to playbackContext.areNotificationsEnabled,
			"audio_mode" to audioManager.mode,
			"sdk_int" to Build.VERSION.SDK_INT,
			"fallback_playback_started" to (fallbackPlaybackError == null),
			"fallback_playback_error" to fallbackPlaybackError.orEmpty(),
		)
		scope.launch {
			analytics.captureEvent("audio focus permanently failed - falling back", properties)
		}
	}

	private fun startPlayerSafely(player: MediaPlayer): String? {
		return try {
			player.start()
			null
		} catch (e: IllegalStateException) {
			e.message.orEmpty().ifBlank { e.javaClass.simpleName }
		}
	}

	private fun abandonActiveAudioFocus() {
		val requestToAbandon = activeAudioFocusRequest ?: audioFocusRequest
		try {
			audioManager.abandonAudioFocusRequest(requestToAbandon)
		} catch (e: IllegalArgumentException) {
			logD("Failed to abandon audio focus: ${e.message}")
		}
		activeAudioFocusRequest = null
		hasAudioFocus = false
	}

	private fun buildAudioFocusRequest(focusGain: Int): AudioFocusRequest {
		return AudioFocusRequest.Builder(focusGain)
			.setAudioAttributes(
				AudioAttributes.Builder()
					.setUsage(AudioAttributes.USAGE_ALARM)
					.setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
					.build()
			)
			.setAcceptsDelayedFocusGain(true)
			.setOnAudioFocusChangeListener(audioFocusChangeListener)
			.build()
	}
}

private fun logD(msg: String) {
	Log.d("AAAA", "[PlayAlarm] $msg")
}
