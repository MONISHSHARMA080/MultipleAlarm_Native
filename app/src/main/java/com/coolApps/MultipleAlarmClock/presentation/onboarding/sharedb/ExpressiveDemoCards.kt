package com.coolApps.MultipleAlarmClock.presentation.onboarding.sharedb

import android.content.Context
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.net.Uri
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.VolumeOff
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.coolApps.MultipleAlarmClock.R
import android.util.Log

private const val LOG_TAG = "ExpressiveDemo"
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.io.IOException
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

private const val BEAT_COUNT = 3
private const val BEAT_DURATION_MS = 1_100L
private const val BEAT_BASE_VIBRATION_MS = 50L
private const val BEAT_STEP_VIBRATION_MS = 35L
private const val BEAT_BASE_AMPLITUDE = 130
private const val BEAT_STEP_AMPLITUDE = 50
private const val BEAT_VOLUME_LOW = 0.55f
private const val BEAT_VOLUME_MID = 0.75f
private const val BEAT_VOLUME_HIGH = 0.95f
private const val MAX_HORIZON_DOTS = 14
private const val ARC_START_DEG = 180f
private const val ARC_SWEEP_DEG = 180f
private const val ARC_STROKE_WIDTH = 14f
private val CRUSH_SAMPLE_TIMES = listOf("6:00", "6:05", "6:10", "6:15", "6:20", "6:25", "6:30")
private val RING_TITLE_RES = listOf(
	R.string.onb_sb_ring_1_title,
	R.string.onb_sb_ring_2_title,
	R.string.onb_sb_ring_3_title,
)
private val RING_SUB_RES = listOf(
	R.string.onb_sb_ring_1_sub,
	R.string.onb_sb_ring_2_sub,
	R.string.onb_sb_ring_3_sub,
)

@Composable
internal fun SoundShifterPreviewCard(
	previewUris: List<Uri>,
	modifier: Modifier = Modifier,
	isAlarmStream: Boolean = true,
	isVolumeToggleVisible: Boolean = true,
	onPreviewPlay: () -> Unit = {},
) {
	val context = LocalContext.current
	val scope = rememberCoroutineScope()
	var isPlaying by remember { mutableStateOf(false) }
	var activeBeat by remember { mutableIntStateOf(0) }
	var isSimulatedMuted by remember { mutableStateOf(false) }
	var activePlayer by remember { mutableStateOf<MediaPlayer?>(null) }
	var playbackJob by remember { mutableStateOf<Job?>(null) }
	fun stopAudio() {
		playbackJob?.cancel(); playbackJob = null
		releasePlayerSafely(activePlayer); activePlayer = null
		isPlaying = false
	}
	DisposableEffect(Unit) { onDispose { stopAudio() } }

	Surface(
		shape = RoundedCornerShape(28.dp),
		color = MaterialTheme.colorScheme.surfaceContainerHigh,
		modifier = modifier.fillMaxWidth(),
	) {
		Column(
			modifier = Modifier.padding(20.dp),
			verticalArrangement = Arrangement.spacedBy(12.dp),
		) {
			SoundShifterHeader(
				activeBeat = activeBeat,
				isVolumeToggleVisible = isVolumeToggleVisible,
				isSimulatedMuted = isSimulatedMuted,
				onToggleMute = { isSimulatedMuted = !isSimulatedMuted },
			)
			SoundShifterControls(
				isPlaying = isPlaying,
				onPlayOrStop = {
					if (isPlaying) { stopAudio(); return@SoundShifterControls }
					onPreviewPlay()
					isPlaying = true
					playbackJob = scope.launch {
						for (beat in 0..<BEAT_COUNT) {
							activeBeat = beat
							releasePlayerSafely(activePlayer)
							activePlayer = playBeatAudio(context, previewUris, beat, isAlarmStream || isSimulatedMuted)
							triggerPulseVibration(context, BEAT_BASE_VIBRATION_MS + beat * BEAT_STEP_VIBRATION_MS, BEAT_BASE_AMPLITUDE + beat * BEAT_STEP_AMPLITUDE)
							delay(BEAT_DURATION_MS)
						}
						stopAudio()
					}
				},
				onCycleBeat = { activeBeat = (activeBeat + 1) % BEAT_COUNT },
			)
		}
	}
}

@Composable
private fun ColumnScope.SoundShifterHeader(
	activeBeat: Int,
	isVolumeToggleVisible: Boolean,
	isSimulatedMuted: Boolean,
	onToggleMute: () -> Unit,
) {
	val beatIdx = activeBeat.coerceIn(RING_TITLE_RES.indices)
	Row(
		modifier = Modifier.fillMaxWidth(),
		horizontalArrangement = Arrangement.SpaceBetween,
		verticalAlignment = Alignment.CenterVertically,
	) {
		Text(
			text = stringResource(RING_TITLE_RES[beatIdx]),
			style = MaterialTheme.typography.titleSmall,
			fontWeight = FontWeight.Bold,
			modifier = Modifier.weight(1f),
		)
		if (isVolumeToggleVisible) {
			FilterChip(
				selected = isSimulatedMuted,
				onClick = onToggleMute,
				label = {
					Text(
						stringResource(
							if (isSimulatedMuted) R.string.onb_sb_muted_override else R.string.onb_sb_volume_on,
						),
					)
				},
				leadingIcon = {
					Icon(
						imageVector = if (isSimulatedMuted) Icons.Rounded.VolumeOff else Icons.Rounded.VolumeUp,
						contentDescription = null,
						modifier = Modifier.size(16.dp),
					)
				},
			)
		}
	}
	Text(
		text = stringResource(RING_SUB_RES[beatIdx]),
		style = MaterialTheme.typography.bodyMedium,
		color = MaterialTheme.colorScheme.onSurfaceVariant,
	)
}

@Composable
private fun SoundShifterControls(
	isPlaying: Boolean,
	onPlayOrStop: () -> Unit,
	onCycleBeat: () -> Unit,
) {
	Row(
		modifier = Modifier.fillMaxWidth(),
		horizontalArrangement = Arrangement.spacedBy(10.dp),
		verticalAlignment = Alignment.CenterVertically,
	) {
		Button(
			onClick = onPlayOrStop,
			shape = CircleShape,
			modifier = Modifier.weight(1f),
		) {
			Icon(imageVector = if (isPlaying) Icons.Rounded.Stop else Icons.Rounded.PlayArrow, contentDescription = null)
			Spacer(modifier = Modifier.width(6.dp))
			Text(stringResource(if (isPlaying) R.string.onb_sb_stop_preview else R.string.onb_sb_hear_cascade))
		}
		FilledTonalIconButton(onClick = onCycleBeat) {
			Icon(Icons.Rounded.Shuffle, contentDescription = stringResource(R.string.onb_sb_next_sound))
		}
	}
}

private fun releasePlayerSafely(player: MediaPlayer?) {
	if (player == null) return
	try {
		if (player.isPlaying) player.stop()
	} catch (e: IllegalStateException) {
		Log.d(LOG_TAG, "Preview player state error: ${e.message}")
	}
	try {
		player.release()
	} catch (e: IllegalStateException) {
		Log.d(LOG_TAG, "Preview player state error: ${e.message}")
	}
}

private fun playBeatAudio(
	context: Context,
	previewUris: List<Uri>,
	beatIndex: Int,
	isAlarmUsage: Boolean,
): MediaPlayer? {
	val uri = previewUris.getOrNull(beatIndex % previewUris.size.coerceAtLeast(1)) ?: return null
	val usage = if (isAlarmUsage) AudioAttributes.USAGE_ALARM else AudioAttributes.USAGE_MEDIA
	val vol = when (beatIndex) {
		0 -> BEAT_VOLUME_LOW
		1 -> BEAT_VOLUME_MID
		else -> BEAT_VOLUME_HIGH
	}
	return try {
		MediaPlayer().apply {
			setAudioAttributes(
				AudioAttributes.Builder()
					.setUsage(usage)
					.setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
					.build(),
			)
			setDataSource(context, uri)
			setVolume(vol, vol)
			prepare()
			start()
		}
	} catch (e: IOException) {
		Log.d(LOG_TAG, "Preview audio IO error: ${e.message}")
		null
	} catch (e: IllegalStateException) {
		Log.d(LOG_TAG, "Preview audio state error: ${e.message}")
		null
	} catch (e: SecurityException) {
		Log.d(LOG_TAG, "Preview audio permission error: ${e.message}")
		null
	}
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun TenAlarmCrushCard(
	isCrushed: Boolean,
	onCrush: () -> Unit,
	modifier: Modifier = Modifier,
) {
	val haptic = LocalHapticFeedback.current
	Surface(
		onClick = {
			haptic.performHapticFeedback(HapticFeedbackType.LongPress)
			onCrush()
		},
		shape = RoundedCornerShape(28.dp),
		color = if (isCrushed) {
			MaterialTheme.colorScheme.primaryContainer
		} else {
			MaterialTheme.colorScheme.surfaceContainerHigh
		},
		modifier = modifier.fillMaxWidth(),
	) {
		AnimatedContent(targetState = isCrushed, label = "crush_card") { crushed ->
			if (!crushed) UncrushedAlarmsBody() else CrushedAlarmBody()
		}
	}
}

@Composable
internal fun HorizonWakeArc(
	startMin: Int,
	endMin: Int,
	intervalMin: Int,
	modifier: Modifier = Modifier,
) {
	val totalRings = ringCount(startMin, endMin, intervalMin)
	val dots = totalRings.coerceIn(minimumValue = 1, maximumValue = MAX_HORIZON_DOTS)
	val animatedDots by animateFloatAsState(targetValue = dots.toFloat(), label = "horizon_dots")
	val trackColor = MaterialTheme.colorScheme.surfaceContainerHighest
	val arcColor = MaterialTheme.colorScheme.primary
	val dotColor = MaterialTheme.colorScheme.tertiary

	Surface(
		shape = RoundedCornerShape(28.dp),
		color = MaterialTheme.colorScheme.surfaceContainerLow,
		modifier = modifier.fillMaxWidth(),
	) {
		Column(
			modifier = Modifier.padding(20.dp),
			horizontalAlignment = Alignment.CenterHorizontally,
			verticalArrangement = Arrangement.spacedBy(8.dp),
		) {
			Canvas(modifier = Modifier.fillMaxWidth().height(110.dp)) {
				val arcSize = Size(width = size.width * 0.84f, height = size.height * 1.6f)
				val topLeft = Offset(x = (size.width - arcSize.width) / 2f, y = size.height * 0.15f)
				drawArc(color = trackColor, startAngle = ARC_START_DEG, sweepAngle = ARC_SWEEP_DEG, useCenter = false, topLeft = topLeft, size = arcSize, style = Stroke(width = ARC_STROKE_WIDTH, cap = StrokeCap.Round))
				drawArc(color = arcColor, startAngle = ARC_START_DEG, sweepAngle = ARC_SWEEP_DEG, useCenter = false, topLeft = topLeft, size = arcSize, style = Stroke(width = ARC_STROKE_WIDTH, cap = StrokeCap.Round))
				val count = animatedDots.toInt().coerceAtLeast(1)
				val rx = arcSize.width / 2f
				val ry = arcSize.height / 2f
				val cx = topLeft.x + rx
				val cy = topLeft.y + ry
				for (i in 0..<count) {
					val frac = if (count == 1) 0.5f else i.toFloat() / (count - 1)
					val rad = PI + PI * frac
					drawCircle(dotColor, radius = 8f, center = Offset(x = cx + (rx * cos(rad)).toFloat(), y = cy + (ry * sin(rad)).toFloat()))
				}
			}
			Text(
				text = stringResource(R.string.onb_time_range_arrow, formatMinutes(startMin), formatMinutes(endMin)),
				style = MaterialTheme.typography.titleLarge,
				fontWeight = FontWeight.Bold,
			)
			Text(
				text = stringResource(R.string.onb_sb_rings_interval, totalRings),
				style = MaterialTheme.typography.labelLarge,
				color = MaterialTheme.colorScheme.primary,
			)
		}
	}
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun UncrushedAlarmsBody() {
	Column(modifier = Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
		FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
			CRUSH_SAMPLE_TIMES.forEach { t ->
				Surface(shape = CircleShape, color = MaterialTheme.colorScheme.surfaceContainerLowest) {
					Text(text = stringResource(R.string.onb_sb_crush_time_am, t), style = MaterialTheme.typography.labelLarge, modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp))
				}
			}
		}
		Text(text = stringResource(R.string.onb_sb_crush_prompt), style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
	}
}

@Composable
private fun CrushedAlarmBody() {
	Column(modifier = Modifier.padding(24.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
		Text(text = stringResource(R.string.onb_sb_crush_done_range), style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onPrimaryContainer)
		Text(text = stringResource(R.string.onb_sb_crush_done_sub), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onPrimaryContainer)
	}
}
