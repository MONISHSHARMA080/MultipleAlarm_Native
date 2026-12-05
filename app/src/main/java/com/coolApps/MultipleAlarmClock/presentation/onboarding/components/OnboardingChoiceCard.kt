package com.coolApps.MultipleAlarmClock.presentation.onboarding.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.coolApps.MultipleAlarmClock.R

private val UNSELECTED_CORNER = 28.dp
private val SELECTED_CORNER = 14.dp
private val SELECTED_BORDER_WIDTH = 2.dp
private val UNSELECTED_BORDER_WIDTH = 1.dp
private const val SELECTED_SUBTITLE_ALPHA = 0.8f

@Composable
fun OnboardingChoiceCard(
	title: String,
	isSelected: Boolean,
	onClick: () -> Unit,
	modifier: Modifier = Modifier,
	subtitle: String? = null,
	leadingIcon: ImageVector? = null,
	badgeText: String? = null,
) {
	val haptics = LocalHapticFeedback.current
	val cornerRadius by animateDpAsState(
		targetValue = if (isSelected) SELECTED_CORNER else UNSELECTED_CORNER,
		animationSpec = spring(
			dampingRatio = Spring.DampingRatioMediumBouncy,
			stiffness = Spring.StiffnessMediumLow,
		),
		label = "choiceCardCorner",
	)
	val containerColor by animateColorAsState(
		targetValue = if (isSelected) {
			MaterialTheme.colorScheme.primaryContainer
		} else {
			MaterialTheme.colorScheme.surfaceContainerLow
		},
		label = "choiceCardContainer",
	)
	val contentColor by animateColorAsState(
		targetValue = if (isSelected) {
			MaterialTheme.colorScheme.onPrimaryContainer
		} else {
			MaterialTheme.colorScheme.onSurface
		},
		label = "choiceCardContent",
	)
	val borderColor = if (isSelected) {
		MaterialTheme.colorScheme.primary
	} else {
		MaterialTheme.colorScheme.outlineVariant
	}

	Surface(
		onClick = {
			haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
			onClick()
		},
		modifier = modifier.fillMaxWidth(),
		shape = RoundedCornerShape(cornerRadius),
		color = containerColor,
		contentColor = contentColor,
		border = BorderStroke(
			width = if (isSelected) SELECTED_BORDER_WIDTH else UNSELECTED_BORDER_WIDTH,
			color = borderColor,
		),
	) {
		ChoiceCardBody(
			title = title,
			subtitle = subtitle,
			leadingIcon = leadingIcon,
			badgeText = badgeText,
			isSelected = isSelected,
		)
	}
}

@Composable
private fun ChoiceCardBody(
	title: String,
	subtitle: String?,
	leadingIcon: ImageVector?,
	badgeText: String?,
	isSelected: Boolean,
	modifier: Modifier = Modifier,
) {
	Row(
		modifier = modifier
			.fillMaxWidth()
			.padding(horizontal = 20.dp, vertical = 18.dp),
		verticalAlignment = Alignment.CenterVertically,
		horizontalArrangement = Arrangement.spacedBy(14.dp),
	) {
		if (leadingIcon != null) {
			Icon(
				imageVector = leadingIcon,
				contentDescription = null,
				modifier = Modifier.size(26.dp),
			)
		}
		Column(
			modifier = Modifier.weight(1f),
			verticalArrangement = Arrangement.spacedBy(4.dp),
		) {
			Text(
				text = title,
				style = MaterialTheme.typography.titleMedium,
			)
			if (!subtitle.isNullOrBlank()) {
				ChoiceCardSubtitle(subtitle = subtitle, isSelected = isSelected)
			}
		}
		if (!badgeText.isNullOrBlank()) {
			Text(
				text = badgeText,
				style = MaterialTheme.typography.labelMedium,
				color = MaterialTheme.colorScheme.primary,
			)
		}
		if (isSelected) {
			Icon(
				imageVector = Icons.Rounded.CheckCircle,
				contentDescription = stringResource(R.string.onb_b_selected_cd),
				tint = MaterialTheme.colorScheme.primary,
				modifier = Modifier.size(24.dp),
			)
		}
	}
}

@Composable
private fun ChoiceCardSubtitle(
	subtitle: String,
	isSelected: Boolean,
) {
	val subtitleColor = if (isSelected) {
		MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = SELECTED_SUBTITLE_ALPHA)
	} else {
		MaterialTheme.colorScheme.onSurfaceVariant
	}
	Text(
		text = subtitle,
		style = MaterialTheme.typography.bodyMedium,
		color = subtitleColor,
	)
}
