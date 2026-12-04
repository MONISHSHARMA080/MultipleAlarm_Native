package com.coolApps.MultipleAlarmClock.presentation.onboarding.sharedb

import androidx.compose.runtime.Immutable
import com.coolApps.MultipleAlarmClock.presentation.util.Permissions.PermissionStep

@Immutable
internal data class SetBScaffoldState(
	val step: Int,
	val progress: Float,
	val isBackEnabled: Boolean,
	val isProgressVisible: Boolean,
	val variant: String,
	val armedLabel: String,
	val isPermissionSheetOpen: Boolean,
	val missingPermissions: List<PermissionStep>,
	val onStepEntered: (Int) -> Unit,
	val onBack: () -> Unit,
	val onRefreshPermissions: () -> Unit,
	val onPermissionResult: (String, Boolean) -> Unit,
	val onDismissPermissions: () -> Unit,
)
