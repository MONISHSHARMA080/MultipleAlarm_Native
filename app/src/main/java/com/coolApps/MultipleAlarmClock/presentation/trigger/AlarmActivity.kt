package com.coolApps.MultipleAlarmClock.presentation.trigger

import android.app.Activity
import android.app.KeyguardManager
import android.content.Intent
import android.os.Bundle
import android.os.SystemClock
import android.text.format.DateFormat
import android.view.HapticFeedbackConstants
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeContent
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Cancel
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MaterialTheme.typography
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLocale
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.IntentCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.lifecycleScope
import com.coolApps.MultipleAlarmClock.BuildConfig
import com.coolApps.MultipleAlarmClock.R
import com.coolApps.MultipleAlarmClock.data.ads.AdManager
import com.coolApps.MultipleAlarmClock.presentation.ExpressiveAlarmTheme
import com.coolApps.MultipleAlarmClock.presentation.ads.AdMobBanner
import com.coolApps.MultipleAlarmClock.presentation.logD
import com.coolApps.MultipleAlarmClock.receiver.AlarmService
import com.coolApps.MultipleAlarmClock.util.Analytics
import com.google.android.libraries.ads.mobile.sdk.common.LoadAdError
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.ContributesIntoMap
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.binding
import dev.zacsweers.metrox.android.ActivityKey
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds

private const val KEY_AUTO_DISMISS_DEADLINE_MS = "auto_dismiss_deadline_ms"

@Inject
@ContributesIntoMap(AppScope::class, binding<Activity>())
@ActivityKey
class AlarmActivity(
	private val analytics: Analytics,
	private val adManager: AdManager,
) : ComponentActivity() {
	private val defaultAlarmDismissDuration = 2.minutes
	private var alarmIntentData by mutableStateOf<AlarmActivityIntentData?>(null)
	private var dismissIntent: Intent? = null
	private var isDismissed = false
	private var autoDismissDeadlineMs = 0L
	private var autoDismissJob: Job? = null

	override fun onCreate(savedInstanceState: Bundle?) {
		logD("about to create a new alarm")
		enableEdgeToEdge()
		super.onCreate(savedInstanceState)

		setShowWhenLocked(true)
		setTurnScreenOn(true)
		window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)

		alarmIntentData = parseTheIntent(intent)
		dismissIntent = makeDismissIntent(intent)

		val restoredDeadline = savedInstanceState?.getLong(KEY_AUTO_DISMISS_DEADLINE_MS, 0L) ?: 0L
		val deadline = if (restoredDeadline > 0L) restoredDeadline else computeDeadline(alarmIntentData)
		scheduleAutoDismiss(deadline)

		setContent {
			ExpressiveAlarmTheme {
				val message = alarmIntentData?.message.orEmpty()
				val shouldShowBannerAds by adManager.shouldShowBannerAds.collectAsStateWithLifecycle()
				val keyguardManager = remember { getSystemService(KeyguardManager::class.java) }
				var isDeviceLocked by remember { mutableStateOf(keyguardManager?.isKeyguardLocked == true) }
				LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
					isDeviceLocked = keyguardManager?.isKeyguardLocked == true
				}
				TimeDisplay(
					onFinish = { stopAlarmAndFinish() },
					message = message,
					shouldShowAds = shouldShowBannerAds && !isDeviceLocked,
					onAdLoaded = {
						analytics.captureEvent(
							"ad_banner_loaded",
							mapOf("placement" to AdManager.PLACEMENT_ALARM_RING, "ad_format" to "banner"),
						)
					},
					onAdImpression = {
						analytics.captureEvent(
							"ad_banner_impression",
							mapOf("placement" to AdManager.PLACEMENT_ALARM_RING, "ad_format" to "banner"),
						)
					},
					onAdFailedToLoad = { error ->
						analytics.captureEvent(
							"ad_banner_load_failed",
							mapOf(
								"placement" to AdManager.PLACEMENT_ALARM_RING,
								"ad_format" to "banner",
								"error_code" to error.code.name,
								"error_message" to error.message,
							),
						)
					},
				)
			}
		}
	}

	override fun onSaveInstanceState(outState: Bundle) {
		super.onSaveInstanceState(outState)
		outState.putLong(KEY_AUTO_DISMISS_DEADLINE_MS, autoDismissDeadlineMs)
	}

	override fun onNewIntent(intent: Intent) {
		logD("New Intent received in AlarmActivity")
		super.onNewIntent(intent)
		setIntent(intent)
		isDismissed = false
		dismissIntent = makeDismissIntent(intent)
		alarmIntentData = parseTheIntent(intent)
		scheduleAutoDismiss(computeDeadline(alarmIntentData))
	}

	override fun onDestroy() {
		super.onDestroy()
		autoDismissJob?.cancel()
		if (isFinishing && !isDismissed) {
			dismissTheAlarm()
		}
	}

	private fun parseTheIntent(targetIntent: Intent): AlarmActivityIntentData? {
		val parsedIntentData = IntentCompat.getParcelableExtra(
			targetIntent,
			"intentData",
			AlarmActivityIntentData::class.java
		)
		logD("the message present in the intent is $parsedIntentData")
		return parsedIntentData
	}

	private fun computeDeadline(data: AlarmActivityIntentData?): Long {
		val duration = data?.ringDurationInMin?.minutes ?: defaultAlarmDismissDuration
		return SystemClock.elapsedRealtime() + duration.inWholeMilliseconds
	}

	private fun scheduleAutoDismiss(deadlineMs: Long) {
		autoDismissDeadlineMs = deadlineMs
		autoDismissJob?.cancel()
		autoDismissJob = lifecycleScope.launch {
			val remainingMs = (deadlineMs - SystemClock.elapsedRealtime()).coerceAtLeast(0L)
			if (remainingMs > 0L) {
				delay(remainingMs)
			}
			stopAlarmAndFinish()
		}
	}

	private fun makeDismissIntent(sourceIntent: Intent): Intent =
		Intent(sourceIntent).apply {
			action = AlarmService.ACTION_DISMISS_ALARM
			setClass(this@AlarmActivity, AlarmService::class.java)
		}

	private fun dismissTheAlarm() {
		if (isDismissed) return
		isDismissed = true
		val target = dismissIntent ?: makeDismissIntent(intent).also { dismissIntent = it }
		startService(target)
	}

	private fun stopAlarmAndFinish() {
		dismissTheAlarm()
		finishAndRemoveTask()
	}
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun TimeDisplay(
	onFinish: () -> Unit,
	message: String,
	modifier: Modifier = Modifier,
	shouldShowAds: Boolean = false,
	onAdLoaded: () -> Unit = {},
	onAdFailedToLoad: (LoadAdError) -> Unit = {},
	onAdImpression: () -> Unit = {},
) {
	val context = LocalContext.current
	val is24Hour = DateFormat.is24HourFormat(context)
	val locale = LocalLocale.current.platformLocale
	val timeFormatter = remember(locale, is24Hour) {
		DateTimeFormatter.ofPattern(if (is24Hour) "HH:mm:ss" else "h:mm:ss", locale)
	}
	val amPmFormatter = remember(locale) {
		DateTimeFormatter.ofPattern("a", locale)
	}

	var currentTime by remember(timeFormatter) { mutableStateOf(formatCurrentTime(timeFormatter)) }
	var amPm by remember(amPmFormatter) { mutableStateOf(formatAmPm(amPmFormatter)) }
	val colorScheme = MaterialTheme.colorScheme

	LaunchedEffect(timeFormatter) {
		while (true) {
			currentTime = formatCurrentTime(timeFormatter)
			delay(1.seconds)
		}
	}
	LaunchedEffect(amPmFormatter, is24Hour) {
		if (!is24Hour) {
			while (true) {
				amPm = formatAmPm(amPmFormatter)
				delay(30.seconds)
			}
		}
	}
	Scaffold(
		modifier = modifier.fillMaxSize(),
		contentWindowInsets = WindowInsets.safeContent,
		containerColor = colorScheme.surface,
		bottomBar = { AlarmStopButtonBar(onFinish = onFinish) },
	) { innerPadding ->
		BoxWithConstraints(
			modifier = Modifier
				.fillMaxSize()
				.padding(innerPadding)
				.padding(horizontal = 12.dp),
			contentAlignment = Alignment.Center,
		) {
			val isCompactHeight = maxHeight < 460.dp
			val textMeasurer = rememberTextMeasurer()
			val density = LocalDensity.current
			val baseStyle = typography.displayLarge.copy(letterSpacing = (-2).sp, fontFeatureSettings = "tnum")

			val timeFontSize = remember(maxWidth, maxHeight, is24Hour) {
				val availableWidthPx = with(density) { (minOf(a = maxWidth, b = 640.dp) - 16.dp).toPx() }
				val refSize = 100.sp
				val sampleText = if (is24Hour) "00:00:00" else "00:00:00 AM"
				val measured = textMeasurer.measure(
					text = sampleText,
					style = baseStyle.copy(fontSize = refSize),
					maxLines = 1,
					softWrap = false,
				).size.width
				val scaled = refSize.value * availableWidthPx / measured
				minOf(a = scaled, b = maxHeight.value * 0.38f).coerceIn(minimumValue = 32f, maximumValue = 168f).sp
			}
			val amPmFontSize = (timeFontSize.value * 0.22f).coerceIn(minimumValue = 16f, maximumValue = 34f).sp
			val defaultSpatialSpec = MaterialTheme.motionScheme.defaultSpatialSpec<Float>()
			val defaultEffectsSpec = MaterialTheme.motionScheme.defaultEffectsSpec<Float>()

			AnimatedContent(
				targetState = message.isEmpty(),
				transitionSpec = {
					(scaleIn(
						initialScale = 0.95f,
						animationSpec = defaultSpatialSpec,
					) + fadeIn(
						animationSpec = defaultEffectsSpec,
					)) togetherWith (scaleOut(
						targetScale = 0.95f,
						animationSpec = defaultSpatialSpec,
					) + fadeOut(
						animationSpec = defaultEffectsSpec,
					))
				},
				label = "AlarmHeroContent",
			) { messageIsEmpty ->
				Column(
					modifier = Modifier
						.fillMaxSize()
						.widthIn(max = 640.dp)
						.padding(top = if (isCompactHeight) 12.dp else 28.dp),
					horizontalAlignment = Alignment.CenterHorizontally,
					verticalArrangement = if (messageIsEmpty) Arrangement.Center else Arrangement.Top,
				) {
					AlarmClockRow(
						currentTime = currentTime,
						amPm = amPm,
						is24Hour = is24Hour,
						timeFontSize = timeFontSize,
						amPmFontSize = amPmFontSize,
					)

					if (shouldShowAds) {
						Spacer(modifier = Modifier.height(if (messageIsEmpty) 24.dp else 16.dp))
						AdMobBanner(
							adUnitId = BuildConfig.ADMOB_BANNER_ALARM_AD_UNIT_ID,
							placement = AdManager.PLACEMENT_ALARM_RING,
							onAdLoaded = onAdLoaded,
							onAdFailedToLoad = onAdFailedToLoad,
							onAdImpression = onAdImpression,
							modifier = Modifier.padding(horizontal = 4.dp),
						)
					}

					if (!messageIsEmpty) {
						AlarmMessageSection(
							message = message,
							shouldShowAds = shouldShowAds,
							modifier = Modifier.weight(1f).fillMaxWidth(),
						)
					}
				}
			}
		}
	}
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun AlarmStopButtonBar(onFinish: () -> Unit) {
	val colorScheme = MaterialTheme.colorScheme
	val view = LocalView.current
	val stopInteractionSource = remember { MutableInteractionSource() }
	val isStopPressed by stopInteractionSource.collectIsPressedAsState()
	val stopButtonScale by animateFloatAsState(
		targetValue = if (isStopPressed) 0.94f else 1f,
		animationSpec = MaterialTheme.motionScheme.fastSpatialSpec(),
		label = "stopButtonScale",
	)
	val stopButtonCorner by animateDpAsState(
		targetValue = if (isStopPressed) 22.dp else 44.dp,
		animationSpec = MaterialTheme.motionScheme.fastSpatialSpec(),
		label = "stopButtonCorner",
	)

	Box(
		modifier = Modifier
			.fillMaxWidth()
			.navigationBarsPadding()
			.padding(horizontal = 16.dp, vertical = 14.dp),
		contentAlignment = Alignment.Center,
	) {
		Button(
			onClick = {
				view.performHapticFeedback(HapticFeedbackConstants.VIRTUAL_KEY)
				onFinish()
			},
			interactionSource = stopInteractionSource,
			colors = ButtonDefaults.buttonColors(
				containerColor = colorScheme.primaryContainer,
				contentColor = colorScheme.onPrimaryContainer,
			),
			shape = RoundedCornerShape(stopButtonCorner),
			elevation = ButtonDefaults.buttonElevation(
				defaultElevation = 0.dp,
				pressedElevation = 0.dp,
				focusedElevation = 0.dp,
				hoveredElevation = 0.dp,
			),
			modifier = Modifier
				.scale(stopButtonScale)
				.height(74.dp)
				.widthIn(max = 520.dp)
				.fillMaxWidth(0.94f),
		) {
			Icon(
				imageVector = Icons.Filled.Cancel,
				modifier = Modifier.size(28.dp),
				contentDescription = null,
			)
			Spacer(modifier = Modifier.width(4.dp))
			Text(
				text = stringResource(R.string.stop_button),
				style = typography.headlineSmall,
				fontWeight = FontWeight.Medium,
			)
		}
	}
}

@Composable
private fun AlarmClockRow(
	currentTime: String,
	amPm: String,
	is24Hour: Boolean,
	timeFontSize: TextUnit,
	amPmFontSize: TextUnit,
) {
	val colorScheme = MaterialTheme.colorScheme
	Row(verticalAlignment = Alignment.Bottom) {
		Text(
			text = currentTime,
			color = colorScheme.onSurface,
			maxLines = 1,
			softWrap = false,
			style = typography.displayLarge.copy(
				fontSize = timeFontSize,
				lineHeight = timeFontSize,
				letterSpacing = (-2).sp,
				fontFeatureSettings = "tnum",
			),
		)
		if (!is24Hour) {
			Spacer(modifier = Modifier.width(8.dp))
			Text(
				text = amPm,
				color = colorScheme.onSurfaceVariant.copy(alpha = 0.9f),
				fontWeight = FontWeight.Medium,
				letterSpacing = 2.sp,
				modifier = Modifier.padding(bottom = (timeFontSize.value * 0.12f).dp),
				style = typography.headlineMedium.copy(fontSize = amPmFontSize),
			)
		}
	}
}

@Composable
private fun AlarmMessageSection(
	message: String,
	shouldShowAds: Boolean,
	modifier: Modifier = Modifier,
) {
	val colorScheme = MaterialTheme.colorScheme
	Column(modifier = modifier) {
		Spacer(modifier = Modifier.height(if (shouldShowAds) 12.dp else 20.dp))
		Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
			Column(
				modifier = Modifier
					.fillMaxSize()
					.verticalScroll(rememberScrollState())
					.padding(vertical = 20.dp),
				horizontalAlignment = Alignment.CenterHorizontally,
			) {
				Text(
					text = message,
					color = colorScheme.onSurface.copy(alpha = 0.85f),
					style = typography.titleLarge,
					fontWeight = FontWeight.Normal,
					textAlign = TextAlign.Center,
				)
				Spacer(modifier = Modifier.height(24.dp))
			}
			Box(
				modifier = Modifier
					.align(Alignment.BottomCenter)
					.fillMaxWidth()
					.height(36.dp)
					.background(
						brush = Brush.verticalGradient(
							colors = listOf(Color.Transparent, colorScheme.surface)
						)
					),
			)
		}
	}
}

private fun formatCurrentTime(formatter: DateTimeFormatter): String =
	LocalTime.now().format(formatter)

private fun formatAmPm(formatter: DateTimeFormatter): String =
	LocalTime.now().format(formatter)

fun getCurrentTime(is24Hour: Boolean = false, locale: Locale = Locale.getDefault()): String =
	LocalTime.now().format(DateTimeFormatter.ofPattern(if (is24Hour) "HH:mm:ss" else "h:mm:ss", locale))

fun getAmPm(locale: Locale = Locale.getDefault()): String =
	LocalTime.now().format(DateTimeFormatter.ofPattern("a", locale))
