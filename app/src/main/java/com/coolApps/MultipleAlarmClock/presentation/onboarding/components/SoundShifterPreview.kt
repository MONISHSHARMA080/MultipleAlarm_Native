package com.coolApps.MultipleAlarmClock.presentation.onboarding.components

import android.content.Context
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.media.RingtoneManager
import android.net.Uri
import android.util.Log
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.coolApps.MultipleAlarmClock.R
import kotlinx.coroutines.delay
import java.io.IOException

private const val TAG = "SoundShifterPreview"
private const val RING_PREVIEW_COUNT = 3
private const val RING_STEP_DURATION_MS = 2_400L
private const val MAX_CANDIDATE_TONES = 9
private const val POLITE_VOLUME = 0.45f
private const val PERSISTENT_VOLUME = 0.72f
private const val UNIGNORABLE_VOLUME = 1.0f

@Composable
fun SoundShifterPreview(
	modifier: Modifier = Modifier,
	isVolumeOverrideEnabled: Boolean = true,
	onToggleVolumeOverride: ((Boolean) -> Unit)? = null,
	onSkipAudio: (() -> Unit)? = null,
) {
	val context = LocalContext.current
	val tonePool = remember(context) { loadAlarmToneUris(context) }
	var shuffleSeed by remember { mutableIntStateOf(0) }
	var isPlaying by remember { mutableStateOf(false) }
	var activeRingIndex by remember { mutableIntStateOf(0) }

	SoundPlaybackController(
		tonePool = tonePool,
		isPlaying = isPlaying,
		shuffleSeed = shuffleSeed,
		isVolumeOverrideEnabled = isVolumeOverrideEnabled,
		onRingIndexChange = { ringIndex -> activeRingIndex = ringIndex },
		onStop = { isPlaying = false },
	)

	Surface(
		modifier = modifier.fillMaxWidth(),
		shape = RoundedCornerShape(28.dp),
		color = MaterialTheme.colorScheme.surfaceContainerLow,
	) {
		Column(
			modifier = Modifier
				.fillMaxWidth()
				.padding(20.dp),
			verticalArrangement = Arrangement.spacedBy(14.dp),
		) {
			Text(
				text = stringResource(R.string.onb_b_sound_title),
				style = MaterialTheme.typography.titleMedium,
			)
			RingStageStrip(activeRingIndex = activeRingIndex, isPlaying = isPlaying)
			if (tonePool.isEmpty()) {
				Text(
					text = stringResource(R.string.onb_b_sound_unavailable),
					style = MaterialTheme.typography.bodySmall,
					color = MaterialTheme.colorScheme.onSurfaceVariant,
				)
			}
			SoundPreviewControls(
				isPlaying = isPlaying,
				hasTones = tonePool.isNotEmpty(),
				onTogglePlay = { isPlaying = !isPlaying },
				onShuffle = {
					shuffleSeed = (shuffleSeed + 1) % tonePool.size.coerceAtLeast(1)
					isPlaying = true
				},
			)
			SoundPreviewExtras(
				isVolumeOverrideEnabled = isVolumeOverrideEnabled,
				onToggleVolumeOverride = onToggleVolumeOverride,
				onSkipAudio = onSkipAudio?.let { skip ->
					{
						isPlaying = false
						skip()
					}
				},
			)
		}
	}
}

@Composable
private fun SoundPlaybackController(
	tonePool: List<Uri>,
	isPlaying: Boolean,
	shuffleSeed: Int,
	isVolumeOverrideEnabled: Boolean,
	onRingIndexChange: (Int) -> Unit,
	onStop: () -> Unit,
) {
	val context = LocalContext.current
	val lifecycleOwner = LocalLifecycleOwner.current
	var activePlayer by remember { mutableStateOf<MediaPlayer?>(null) }
	val latestOnRingChange by rememberUpdatedState(onRingIndexChange)
	val latestOnStop by rememberUpdatedState(onStop)

	DisposableEffect(lifecycleOwner) {
		val observer = LifecycleEventObserver { _, event ->
			if (event == Lifecycle.Event.ON_PAUSE || event == Lifecycle.Event.ON_STOP) {
				activePlayer?.let(::safeReleasePlayer)
				activePlayer = null
				latestOnStop()
			}
		}
		lifecycleOwner.lifecycle.addObserver(observer)
		onDispose {
			lifecycleOwner.lifecycle.removeObserver(observer)
			activePlayer?.let(::safeReleasePlayer)
			activePlayer = null
		}
	}

	LaunchedEffect(isPlaying, shuffleSeed, isVolumeOverrideEnabled) {
		if (!isPlaying || tonePool.isEmpty()) {
			activePlayer?.let(::safeReleasePlayer)
			activePlayer = null
			return@LaunchedEffect
		}
		for (step in 0..<RING_PREVIEW_COUNT) {
			latestOnRingChange(step)
			val uri = tonePool[(step + shuffleSeed) % tonePool.size]
			activePlayer?.let(::safeReleasePlayer)
			activePlayer = startPreviewPlayer(
				context = context,
				uri = uri,
				volume = previewVolumeForStep(step, isVolumeOverrideEnabled),
			)
			delay(RING_STEP_DURATION_MS)
		}
		activePlayer?.let(::safeReleasePlayer)
		activePlayer = null
		latestOnStop()
	}
}

@Composable
private fun RingStageStrip(
	activeRingIndex: Int,
	isPlaying: Boolean,
	modifier: Modifier = Modifier,
) {
	val labels = listOf(
		R.string.onb_b_sound_ring_1,
		R.string.onb_b_sound_ring_2,
		R.string.onb_b_sound_ring_3,
	)
	Column(
		modifier = modifier.fillMaxWidth(),
		verticalArrangement = Arrangement.spacedBy(8.dp),
	) {
		labels.forEachIndexed { index, labelRes ->
			val isActive = isPlaying && index == activeRingIndex
			Surface(
				shape = RoundedCornerShape(16.dp),
				color = if (isActive) {
					MaterialTheme.colorScheme.primaryContainer
				} else {
					MaterialTheme.colorScheme.surfaceContainerHigh
				},
				modifier = Modifier.fillMaxWidth(),
			) {
				Row(
					modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
					verticalAlignment = Alignment.CenterVertically,
					horizontalArrangement = Arrangement.spacedBy(10.dp),
				) {
					Icon(
						imageVector = Icons.Rounded.GraphicEq,
						contentDescription = null,
						tint = if (isActive) {
							MaterialTheme.colorScheme.primary
						} else {
							MaterialTheme.colorScheme.onSurfaceVariant
						},
						modifier = Modifier.size(18.dp),
					)
					Text(
						text = stringResource(labelRes),
						style = MaterialTheme.typography.labelLarge,
					)
				}
			}
		}
	}
}

@Composable
private fun SoundPreviewControls(
	isPlaying: Boolean,
	hasTones: Boolean,
	onTogglePlay: () -> Unit,
	onShuffle: () -> Unit,
	modifier: Modifier = Modifier,
) {
	Row(
		modifier = modifier.fillMaxWidth(),
		horizontalArrangement = Arrangement.spacedBy(10.dp),
	) {
		FilledTonalButton(
			onClick = onTogglePlay,
			enabled = hasTones,
			modifier = Modifier.weight(1f),
		) {
			Icon(
				imageVector = if (isPlaying) Icons.Rounded.Stop else Icons.Rounded.PlayArrow,
				contentDescription = null,
				modifier = Modifier.size(18.dp),
			)
			Text(
				text = stringResource(if (isPlaying) R.string.onb_b_sound_stop else R.string.onb_b_sound_play),
				modifier = Modifier.padding(start = 6.dp),
			)
		}
		OutlinedButton(
			onClick = onShuffle,
			enabled = hasTones,
		) {
			Icon(
				imageVector = Icons.Rounded.Shuffle,
				contentDescription = null,
				modifier = Modifier.size(18.dp),
			)
			Text(
				text = stringResource(R.string.onb_b_sound_shuffle),
				modifier = Modifier.padding(start = 6.dp),
			)
		}
	}
}

@Composable
private fun SoundPreviewExtras(
	isVolumeOverrideEnabled: Boolean,
	onToggleVolumeOverride: ((Boolean) -> Unit)?,
	onSkipAudio: (() -> Unit)?,
	modifier: Modifier = Modifier,
) {
	Column(
		modifier = modifier.fillMaxWidth(),
		verticalArrangement = Arrangement.spacedBy(8.dp),
	) {
		if (onToggleVolumeOverride != null) {
			Row(
				modifier = Modifier.fillMaxWidth(),
				verticalAlignment = Alignment.CenterVertically,
				horizontalArrangement = Arrangement.spacedBy(12.dp),
			) {
				Column(modifier = Modifier.weight(1f)) {
					Text(
						text = stringResource(R.string.onb_b_sound_override_label),
						style = MaterialTheme.typography.titleSmall,
					)
					Text(
						text = stringResource(R.string.onb_b_sound_override_hint),
						style = MaterialTheme.typography.bodySmall,
						color = MaterialTheme.colorScheme.onSurfaceVariant,
					)
				}
				Switch(
					checked = isVolumeOverrideEnabled,
					onCheckedChange = onToggleVolumeOverride,
				)
			}
		}
		if (onSkipAudio != null) {
			TextButton(
				onClick = onSkipAudio,
				modifier = Modifier.align(Alignment.End),
			) {
				Text(text = stringResource(R.string.onb_b_sound_skip))
			}
		}
	}
}

private fun previewVolumeForStep(step: Int, isOverrideEnabled: Boolean): Float {
	if (!isOverrideEnabled) return POLITE_VOLUME
	return when (step) {
		0 -> POLITE_VOLUME
		1 -> PERSISTENT_VOLUME
		else -> UNIGNORABLE_VOLUME
	}
}

private fun loadAlarmToneUris(context: Context): List<Uri> {
	val uris = mutableListOf<Uri>()
	try {
		val manager = RingtoneManager(context).apply { setType(RingtoneManager.TYPE_ALARM) }
		manager.cursor.use { cursor ->
			while (cursor.moveToNext() && uris.size < MAX_CANDIDATE_TONES) {
				manager.getRingtoneUri(cursor.position)?.let(uris::add)
			}
		}
	} catch (error: SecurityException) {
		Log.w(TAG, "Unable to query device alarm ringtones", error)
	} catch (error: IllegalStateException) {
		Log.w(TAG, "RingtoneManager unavailable", error)
	}
	if (uris.isEmpty()) {
		RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM)?.let(uris::add)
	}
	return uris
}

private fun startPreviewPlayer(
	context: Context,
	uri: Uri,
	volume: Float,
): MediaPlayer? {
	val player = MediaPlayer()
	return try {
		player.setAudioAttributes(
			AudioAttributes.Builder()
				.setUsage(AudioAttributes.USAGE_ALARM)
				.setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
				.build(),
		)
		player.setDataSource(context, uri)
		player.setVolume(volume, volume)
		player.setOnPreparedListener { prepared ->
			try {
				prepared.start()
			} catch (error: IllegalStateException) {
				Log.w(TAG, "MediaPlayer start failed after prepare", error)
			}
		}
		player.prepareAsync()
		player
	} catch (error: IOException) {
		Log.w(TAG, "Failed to load preview tone", error)
		safeReleasePlayer(player)
		null
	} catch (error: IllegalStateException) {
		Log.w(TAG, "Invalid MediaPlayer state during preview setup", error)
		safeReleasePlayer(player)
		null
	} catch (error: SecurityException) {
		Log.w(TAG, "Missing permission to read preview tone", error)
		safeReleasePlayer(player)
		null
	}
}

private fun safeReleasePlayer(player: MediaPlayer) {
	try {
		if (player.isPlaying) {
			player.stop()
		}
	} catch (error: IllegalStateException) {
		Log.w(TAG, "MediaPlayer stop ignored during release", error)
	} finally {
		player.release()
	}
}
