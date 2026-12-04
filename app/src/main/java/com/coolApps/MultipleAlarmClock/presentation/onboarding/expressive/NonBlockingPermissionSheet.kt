package com.coolApps.MultipleAlarmClock.presentation.onboarding.expressive

import android.Manifest
import android.app.AlarmManager
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import android.util.Log
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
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
import com.coolApps.MultipleAlarmClock.presentation.util.Permissions.PermissionUtils
import com.google.accompanist.permissions.ExperimentalPermissionsApi
import com.google.accompanist.permissions.isGranted
import com.google.accompanist.permissions.rememberPermissionState
import com.google.accompanist.permissions.shouldShowRationale

private const val PERM_TAG = "NonBlockingPermSheet"

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NonBlockingPermissionSheet(
	onDismiss: () -> Unit,
	modifier: Modifier = Modifier,
) {
	val context = LocalContext.current
	var hasDismissed by remember { mutableStateOf(false) }
	var isNotifGranted by remember { mutableStateOf(PermissionUtils.isPostNotificationsGranted(context)) }
	var isFsiGranted by remember { mutableStateOf(PermissionUtils.isFullScreenIntentGranted(context)) }
	var isExactGranted by remember { mutableStateOf(isExactAlarmGranted(context)) }

	val dismissOnce: () -> Unit = {
		if (!hasDismissed) {
			hasDismissed = true
			onDismiss()
		}
	}

	PermissionResumeObserver {
		isNotifGranted = PermissionUtils.isPostNotificationsGranted(context)
		isFsiGranted = PermissionUtils.isFullScreenIntentGranted(context)
		isExactGranted = isExactAlarmGranted(context)
	}

	ModalBottomSheet(
		onDismissRequest = dismissOnce,
		modifier = modifier,
	) {
		Column(
			modifier = Modifier
				.fillMaxWidth()
				.navigationBarsPadding()
				.padding(horizontal = 24.dp, vertical = 12.dp),
			verticalArrangement = Arrangement.spacedBy(14.dp),
		) {
			PermissionSheetHeader()
			NotificationPermissionRow(
				isGranted = isNotifGranted,
				onGrantedChange = { granted -> isNotifGranted = granted },
			)
			OptionalSystemPermissionRows(
				context = context,
				isFsiGranted = isFsiGranted,
				isExactGranted = isExactGranted,
			)
			PermissionSheetFooter(
				isAllReady = isNotifGranted && isFsiGranted && isExactGranted,
				onDismiss = dismissOnce,
			)
		}
	}
}

@OptIn(ExperimentalPermissionsApi::class)
@Composable
private fun NotificationPermissionRow(
	isGranted: Boolean,
	onGrantedChange: (Boolean) -> Unit,
	modifier: Modifier = Modifier,
) {
	val context = LocalContext.current
	var hasRequested by rememberSaveable { mutableStateOf(false) }
	val permissionState = rememberPermissionState(Manifest.permission.POST_NOTIFICATIONS, onGrantedChange)
	val isEffectiveGranted = isGranted || permissionState.status.isGranted
	val isPermanentlyDenied = hasRequested &&
		!permissionState.status.isGranted &&
		!permissionState.status.shouldShowRationale

	PermissionRowItem(
		title = stringResource(R.string.onb_b_perm_notif_title),
		description = stringResource(R.string.onb_b_perm_notif_desc),
		isGranted = isEffectiveGranted,
		actionLabel = stringResource(
			if (isPermanentlyDenied) R.string.onb_b_perm_open_settings else R.string.onb_b_perm_enable,
		),
		onAction = {
			if (isPermanentlyDenied) {
				openPackageSettingsIntent(context, Settings.ACTION_APPLICATION_DETAILS_SETTINGS)
			} else {
				hasRequested = true
				permissionState.launchPermissionRequest()
			}
		},
		modifier = modifier,
	)
}

@Composable
private fun PermissionResumeObserver(onResume: () -> Unit) {
	val lifecycleOwner = LocalLifecycleOwner.current
	val latestOnResume by rememberUpdatedState(onResume)
	DisposableEffect(lifecycleOwner) {
		val observer = LifecycleEventObserver { _, event ->
			if (event == Lifecycle.Event.ON_RESUME) {
				latestOnResume()
			}
		}
		lifecycleOwner.lifecycle.addObserver(observer)
		onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
	}
}

@Composable
private fun PermissionSheetHeader(modifier: Modifier = Modifier) {
	Column(
		modifier = modifier.fillMaxWidth(),
		verticalArrangement = Arrangement.spacedBy(6.dp),
	) {
		Text(
			text = stringResource(R.string.onb_b_perm_title),
			style = MaterialTheme.typography.headlineSmall,
		)
		Text(
			text = stringResource(R.string.onb_b_perm_subtitle),
			style = MaterialTheme.typography.bodyMedium,
			color = MaterialTheme.colorScheme.onSurfaceVariant,
		)
	}
}

@Composable
private fun OptionalSystemPermissionRows(
	context: Context,
	isFsiGranted: Boolean,
	isExactGranted: Boolean,
	modifier: Modifier = Modifier,
) {
	Column(
		modifier = modifier.fillMaxWidth(),
		verticalArrangement = Arrangement.spacedBy(12.dp),
	) {
		if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
			PermissionRowItem(
				title = stringResource(R.string.onb_b_perm_fsi_title),
				description = stringResource(R.string.onb_b_perm_fsi_desc),
				isGranted = isFsiGranted,
				actionLabel = stringResource(R.string.onb_b_perm_open_settings),
				onAction = {
					openPackageSettingsIntent(context, Settings.ACTION_MANAGE_APP_USE_FULL_SCREEN_INTENT)
				},
			)
		}
		PermissionRowItem(
			title = stringResource(R.string.onb_b_perm_exact_title),
			description = stringResource(R.string.onb_b_perm_exact_desc),
			isGranted = isExactGranted,
			actionLabel = stringResource(R.string.onb_b_perm_open_settings),
			onAction = {
				openPackageSettingsIntent(context, Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM)
			},
		)
	}
}

@Composable
private fun PermissionSheetFooter(
	isAllReady: Boolean,
	onDismiss: () -> Unit,
	modifier: Modifier = Modifier,
) {
	Column(
		modifier = modifier.fillMaxWidth(),
		horizontalAlignment = Alignment.CenterHorizontally,
		verticalArrangement = Arrangement.spacedBy(6.dp),
	) {
		Button(
			onClick = onDismiss,
			shape = RoundedCornerShape(28.dp),
			modifier = Modifier
				.fillMaxWidth()
				.height(56.dp),
		) {
			Text(
				text = stringResource(if (isAllReady) R.string.onb_b_perm_continue else R.string.onb_b_perm_skip),
				style = MaterialTheme.typography.titleMedium,
			)
		}
		if (!isAllReady) {
			TextButton(onClick = onDismiss) {
				Text(text = stringResource(R.string.onb_b_perm_continue))
			}
		}
	}
}

@Composable
private fun PermissionRowItem(
	title: String,
	description: String,
	isGranted: Boolean,
	actionLabel: String,
	onAction: () -> Unit,
	modifier: Modifier = Modifier,
) {
	Surface(
		modifier = modifier.fillMaxWidth(),
		shape = RoundedCornerShape(20.dp),
		color = MaterialTheme.colorScheme.surfaceContainerLow,
	) {
		Row(
			modifier = Modifier
				.fillMaxWidth()
				.padding(14.dp),
			verticalAlignment = Alignment.CenterVertically,
			horizontalArrangement = Arrangement.spacedBy(12.dp),
		) {
			Column(modifier = Modifier.weight(1f)) {
				Text(text = title, style = MaterialTheme.typography.titleSmall)
				Text(
					text = description,
					style = MaterialTheme.typography.bodySmall,
					color = MaterialTheme.colorScheme.onSurfaceVariant,
				)
			}
			if (isGranted) {
				Text(
					text = stringResource(R.string.onb_b_perm_granted),
					style = MaterialTheme.typography.labelLarge,
					color = MaterialTheme.colorScheme.primary,
				)
			} else {
				FilledTonalButton(onClick = onAction) {
					Text(text = actionLabel)
				}
			}
		}
	}
}

private fun isExactAlarmGranted(context: Context): Boolean {
	val alarmManager = context.getSystemService(AlarmManager::class.java) ?: return true
	return alarmManager.canScheduleExactAlarms()
}

private fun openPackageSettingsIntent(context: Context, action: String) {
	val intent = Intent(action).apply {
		data = Uri.fromParts("package", context.packageName, null)
		addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
	}
	try {
		context.startActivity(intent)
	} catch (error: ActivityNotFoundException) {
		Log.w(PERM_TAG, "Settings activity not found for action=$action", error)
		val fallback = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
			data = Uri.fromParts("package", context.packageName, null)
			addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
		}
		try {
			context.startActivity(fallback)
		} catch (fallbackError: ActivityNotFoundException) {
			Log.w(PERM_TAG, "Fallback app details settings unavailable", fallbackError)
		}
	}
}
