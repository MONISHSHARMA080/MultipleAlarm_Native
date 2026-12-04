package com.coolApps.MultipleAlarmClock.presentation.onboarding.sharedb

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.coolApps.MultipleAlarmClock.R

private val SNOOZE_TIERS = listOf(
	R.string.onb_sb_tier_1_title to R.string.onb_sb_tier_1_sub,
	R.string.onb_sb_tier_2_title to R.string.onb_sb_tier_2_sub,
	R.string.onb_sb_tier_3_title to R.string.onb_sb_tier_3_sub,
	R.string.onb_sb_tier_4_title to R.string.onb_sb_tier_4_sub,
)

private val ARCHETYPE_RES_BY_TIER = listOf(
	R.string.onb_sb_arch_1,
	R.string.onb_sb_arch_2,
	R.string.onb_sb_arch_3,
	R.string.onb_sb_arch_4,
)

private val LOST_MORNINGS_BY_TIER = listOf(18, 45, 85, 130)

internal val DARE_CHIP_RES = listOf(
	R.string.onb_sb_dare_1,
	R.string.onb_sb_dare_2,
	R.string.onb_sb_dare_3,
	R.string.onb_sb_dare_4,
)

@StringRes
internal fun archetypeResForTier(tierIndex: Int): Int =
	ARCHETYPE_RES_BY_TIER[tierIndex.coerceIn(ARCHETYPE_RES_BY_TIER.indices)]

internal fun lostMorningsForTier(tierIndex: Int): Int =
	LOST_MORNINGS_BY_TIER[tierIndex.coerceIn(LOST_MORNINGS_BY_TIER.indices)]

@Composable
internal fun SnoozeConfessionStep(
	title: String,
	selectedTier: Int,
	onSelectTier: (Int) -> Unit,
	modifier: Modifier = Modifier,
	subtitle: String? = null,
) {
	Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
		Text(text = title, style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
		if (!subtitle.isNullOrBlank()) {
			Text(text = subtitle, style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
		}
		SNOOZE_TIERS.forEachIndexed { idx, (labelRes, descRes) ->
			ExpressiveChoiceCard(
				title = stringResource(labelRes),
				subtitle = stringResource(descRes),
				isSelected = selectedTier == idx,
				onClick = { onSelectTier(idx) },
			)
		}
	}
}
