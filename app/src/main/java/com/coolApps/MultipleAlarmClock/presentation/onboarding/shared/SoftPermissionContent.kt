package com.coolApps.MultipleAlarmClock.presentation.onboarding.shared

import android.Manifest
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.net.toUri
import androidx.lifecycle.compose.LifecycleResumeEffect
import com.coolApps.MultipleAlarmClock.R
import android.util.Log

private const val LOG_TAG = "SoftPermission"

@Composable
internal fun SoftPermissionContent(
	state: OnboardingSharedState,
	onRefreshPermissions: () -> Unit,
	modifier: Modifier = Modifier,
	headline: String = stringResource(R.string.onb_perm_headline_default),
	subcopy: String = stringResource(R.string.onb_perm_subcopy_default),
) {
	val context = LocalContext.current
	val currentRefresh by rememberUpdatedState(onRefreshPermissions)
	val notificationLauncher = rememberLauncherForActivityResult(
		contract = ActivityResultContracts.RequestPermission(),
	) { currentRefresh() }

	LifecycleResumeEffect(Unit) {
		currentRefresh()
		onPauseOrDispose {}
	}

	Column(
		modifier = modifier.fillMaxWidth(),
		verticalArrangement = Arrangement.spacedBy(14.dp),
	) {
		Text(text = headline, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
		Text(text = subcopy, style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
		PermissionRowCard(
			title = stringResource(R.string.onb_perm_notifications_title),
			subtitle = stringResource(R.string.onb_perm_notifications_subtitle),
			isGranted = state.isNotificationGranted,
			onRequest = { notificationLauncher.launch(Manifest.permission.POST_NOTIFICATIONS) },
		)
		if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
			PermissionRowCard(
				title = stringResource(R.string.onb_perm_fullscreen_title),
				subtitle = stringResource(R.string.onb_perm_fullscreen_subtitle),
				isGranted = state.isFullScreenGranted,
				onRequest = { launchSettingsSafely(context, Settings.ACTION_MANAGE_APP_USE_FULL_SCREEN_INTENT) },
			)
		}
		PermissionRowCard(
			title = stringResource(R.string.onb_perm_exact_title),
			subtitle = stringResource(R.string.onb_perm_exact_subtitle),
			isGranted = state.isExactAlarmGranted,
			onRequest = { launchSettingsSafely(context, Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM) },
		)
	}
}

@Composable
private fun PermissionRowCard(
	title: String,
	subtitle: String,
	isGranted: Boolean,
	onRequest: () -> Unit,
) {
	val containerColor = if (isGranted) MaterialTheme.colorScheme.secondaryContainer else MaterialTheme.colorScheme.surfaceContainerHigh
	val icon = if (isGranted) Icons.Rounded.CheckCircle else Icons.Rounded.NotificationsActive
	val tint = if (isGranted) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
	Card(shape = RoundedCornerShape(20.dp), colors = CardDefaults.cardColors(containerColor = containerColor), modifier = Modifier.fillMaxWidth()) {
		Row(modifier = Modifier.fillMaxWidth().padding(16.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
			Icon(imageVector = icon, contentDescription = null, tint = tint)
			Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
				Text(text = title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
				Text(text = subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
			}
			if (!isGranted) FilledTonalButton(onClick = onRequest) { Text(stringResource(R.string.onb_allow)) }
		}
	}
}

internal fun launchSettingsSafely(context: Context, action: String?) {
	val packageUri = "package:${context.packageName}".toUri()
	val targetAction = action ?: Settings.ACTION_APPLICATION_DETAILS_SETTINGS
	val primaryIntent = Intent(targetAction, packageUri).apply {
		addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
	}
	try {
		context.startActivity(primaryIntent)
	} catch (e: ActivityNotFoundException) {
		Log.d(LOG_TAG, "Settings activity unavailable for $targetAction: ${e.message}")
		val fallbackIntent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, packageUri).apply {
			addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
		}
		try {
			context.startActivity(fallbackIntent)
		} catch (fallbackError: ActivityNotFoundException) {
			Log.d(LOG_TAG, "App details settings unavailable: ${fallbackError.message}")
		}
	}
}
