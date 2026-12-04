package com.coolApps.MultipleAlarmClock.presentation.onboarding.shared

import android.Manifest
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Alarm
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Fullscreen
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LifecycleResumeEffect
import com.coolApps.MultipleAlarmClock.R
import com.coolApps.MultipleAlarmClock.presentation.logD

@Composable
fun SoftPermissionContent(
	hasNotificationPermission: Boolean,
	hasFullScreenIntentPermission: Boolean,
	hasExactAlarmPermission: Boolean,
	onRefreshPermissions: () -> Unit,
	modifier: Modifier = Modifier,
	isShowOptionalSystemCards: Boolean = true,
) {
	val context = LocalContext.current
	val currentOnRefresh by rememberUpdatedState(onRefreshPermissions)
	val notificationLauncher = rememberLauncherForActivityResult(
		contract = ActivityResultContracts.RequestPermission(),
	) {
		currentOnRefresh()
	}

	LifecycleResumeEffect(Unit) {
		currentOnRefresh()
		onPauseOrDispose {}
	}

	Column(
		modifier = modifier.fillMaxWidth(),
		verticalArrangement = Arrangement.spacedBy(12.dp),
	) {
		PermissionCard(
			icon = Icons.Rounded.NotificationsActive,
			title = stringResource(R.string.onb_a_perm_notifications_title),
			description = stringResource(R.string.onb_a_perm_notifications_desc),
			actionLabel = stringResource(R.string.onb_a_perm_allow),
			isGranted = hasNotificationPermission,
			onClick = { notificationLauncher.launch(Manifest.permission.POST_NOTIFICATIONS) },
		)
		if (isShowOptionalSystemCards && Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
			PermissionCard(
				icon = Icons.Rounded.Fullscreen,
				title = stringResource(R.string.onb_a_perm_fsi_title),
				description = stringResource(R.string.onb_a_perm_fsi_desc),
				actionLabel = stringResource(R.string.onb_a_perm_open_settings),
				isGranted = hasFullScreenIntentPermission,
				onClick = {
					openSettingsSafely(context, Settings.ACTION_MANAGE_APP_USE_FULL_SCREEN_INTENT)
				},
			)
		}
		if (isShowOptionalSystemCards) {
			PermissionCard(
				icon = Icons.Rounded.Alarm,
				title = stringResource(R.string.onb_a_perm_exact_title),
				description = stringResource(R.string.onb_a_perm_exact_desc),
				actionLabel = stringResource(R.string.onb_a_perm_open_settings),
				isGranted = hasExactAlarmPermission,
				onClick = {
					openSettingsSafely(context, Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM)
				},
			)
		}
	}
}

@Composable
private fun PermissionCard(
	icon: ImageVector,
	title: String,
	description: String,
	actionLabel: String,
	isGranted: Boolean,
	onClick: () -> Unit,
) {
	val containerColor = if (isGranted) {
		MaterialTheme.colorScheme.secondaryContainer
	} else {
		MaterialTheme.colorScheme.surfaceContainer
	}
	Surface(
		shape = RoundedCornerShape(20.dp),
		color = containerColor,
		modifier = Modifier.fillMaxWidth(),
	) {
		Row(
			modifier = Modifier
				.fillMaxWidth()
				.padding(16.dp),
			verticalAlignment = Alignment.CenterVertically,
			horizontalArrangement = Arrangement.spacedBy(12.dp),
		) {
			Icon(
				imageVector = icon,
				contentDescription = null,
				tint = MaterialTheme.colorScheme.primary,
				modifier = Modifier.size(26.dp),
			)
			Column(modifier = Modifier.weight(1f)) {
				Text(
					text = title,
					style = MaterialTheme.typography.titleSmall,
					color = MaterialTheme.colorScheme.onSurface,
				)
				Text(
					text = description,
					style = MaterialTheme.typography.bodySmall,
					color = MaterialTheme.colorScheme.onSurfaceVariant,
				)
			}
			PermissionStatusAction(
				isGranted = isGranted,
				actionLabel = actionLabel,
				onClick = onClick,
			)
		}
	}
}

@Composable
private fun PermissionStatusAction(
	isGranted: Boolean,
	actionLabel: String,
	onClick: () -> Unit,
) {
	if (isGranted) {
		Row(verticalAlignment = Alignment.CenterVertically) {
			Icon(
				imageVector = Icons.Rounded.CheckCircle,
				contentDescription = stringResource(R.string.onb_a_perm_granted),
				tint = MaterialTheme.colorScheme.primary,
				modifier = Modifier.size(20.dp),
			)
			Spacer(modifier = Modifier.width(4.dp))
			Text(
				text = stringResource(R.string.onb_a_perm_granted),
				style = MaterialTheme.typography.labelMedium,
				color = MaterialTheme.colorScheme.primary,
			)
		}
	} else {
		FilledTonalButton(
			onClick = onClick,
			shape = RoundedCornerShape(14.dp),
		) {
			Text(
				text = actionLabel,
				style = MaterialTheme.typography.labelLarge,
			)
		}
	}
}

private fun openSettingsSafely(context: Context, action: String) {
	val packageUri = Uri.fromParts("package", context.packageName, null)
	try {
		context.startActivity(Intent(action, packageUri))
	} catch (e: ActivityNotFoundException) {
		logD("Settings action $action unavailable, falling back to app details: ${e.message.orEmpty()}")
		try {
			context.startActivity(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, packageUri))
		} catch (fallbackError: ActivityNotFoundException) {
			logD("App details settings unavailable: ${fallbackError.message.orEmpty()}")
		}
	}
}
