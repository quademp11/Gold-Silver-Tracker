package com.quademp11.goldsilvertracker.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ArrowDownward
import androidx.compose.material.icons.outlined.ArrowUpward
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.quademp11.goldsilvertracker.R
import com.quademp11.goldsilvertracker.ui.format.PriceFormatter
import com.quademp11.goldsilvertracker.ui.theme.AppThemeColors

/** Grey block used while a value is loading. */
@Composable
fun SkeletonBlock(
    modifier: Modifier = Modifier,
    height: Int = 16
) {
    Box(
        modifier = modifier
            .height(height.dp)
            .clip(RoundedCornerShape(6.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant)
    )
}

/**
 * Small pill that shows the daily change. A null change shows a neutral
 * placeholder instead of a number.
 */
@Composable
fun ChangeBadge(
    percent: Double?,
    modifier: Modifier = Modifier,
    onHero: Boolean = false
) {
    val colors = AppThemeColors
    val positive = percent != null && percent > 0
    val negative = percent != null && percent < 0
    val tint = when {
        positive -> colors.positive
        negative -> colors.negative
        else -> if (onHero) colors.onHeroMuted else MaterialTheme.colorScheme.onSurfaceVariant
    }
    val background = when {
        onHero -> Color.White.copy(alpha = 0.08f)
        positive || negative -> tint.copy(alpha = 0.12f)
        else -> MaterialTheme.colorScheme.surfaceVariant
    }

    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(percent = 50),
        color = background,
        border = if (onHero) null else BorderStroke(1.dp, tint.copy(alpha = 0.18f))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            when {
                positive -> Icon(
                    imageVector = Icons.Outlined.ArrowUpward,
                    contentDescription = null,
                    tint = tint,
                    modifier = Modifier.size(12.dp)
                )

                negative -> Icon(
                    imageVector = Icons.Outlined.ArrowDownward,
                    contentDescription = null,
                    tint = tint,
                    modifier = Modifier.size(12.dp)
                )
            }
            Text(
                text = if (percent == null) {
                    stringResource(id = R.string.rate_no_change)
                } else {
                    PriceFormatter.formatPercent(percent)
                },
                style = MaterialTheme.typography.labelMedium.copy(fontSize = 11.sp),
                color = tint,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

/** Label + value row used inside cards. */
@Composable
fun ValueRow(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
    isPlaceholder: Boolean = value == PriceFormatter.PLACEHOLDER,
    valueColor: Color = MaterialTheme.colorScheme.onSurface
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.weight(1f)
        )
        Text(
            text = value,
            style = MaterialTheme.typography.titleSmall,
            color = if (isPlaceholder) MaterialTheme.colorScheme.onSurfaceVariant else valueColor,
            maxLines = 1
        )
    }
}
