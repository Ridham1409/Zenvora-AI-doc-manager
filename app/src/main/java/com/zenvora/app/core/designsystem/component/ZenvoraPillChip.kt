package com.zenvora.app.core.designsystem.component

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.zenvora.app.core.designsystem.theme.DarkBorderHighlight
import com.zenvora.app.core.designsystem.theme.DarkSurfaceCard
import com.zenvora.app.core.designsystem.theme.LightBorder
import com.zenvora.app.core.designsystem.theme.LightSurfaceCard
import com.zenvora.app.core.designsystem.theme.PrimaryAccent
import com.zenvora.app.core.designsystem.theme.ShapePill
import com.zenvora.app.core.designsystem.theme.TextSecondaryDark
import com.zenvora.app.core.designsystem.theme.TextSecondaryLight

/**
 * Full-pill (9999px) Filter Chip matching DESIGN.md:
 * Inactive: #FFFFFF / #161D33, border 1px #E2E8F0, text #64708A
 * Active: Tinted background (12% opacity), colored label, matching 1.5px border.
 */
@Composable
fun ZenvoraPillChip(
    label: String,
    isSelected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    accentColor: Color = PrimaryAccent,
    icon: ImageVector? = null,
    count: Int? = null
) {
    ZenvoraFilterChip(
        label = label,
        selected = isSelected,
        onClick = onClick,
        modifier = modifier,
        activeColor = accentColor,
        icon = icon,
        count = count
    )
}

@Composable
fun ZenvoraFilterChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    activeColor: Color = PrimaryAccent,
    icon: ImageVector? = null,
    count: Int? = null,
    minHeight: Dp = 36.dp
) {
    val isDark = isSystemInDarkTheme()

    val targetBgColor = when {
        selected -> activeColor.copy(alpha = 0.12f)
        isDark -> DarkSurfaceCard
        else -> LightSurfaceCard
    }

    val targetBorderColor = when {
        selected -> activeColor
        isDark -> DarkBorderHighlight
        else -> LightBorder
    }

    val targetTextColor = when {
        selected -> activeColor
        isDark -> TextSecondaryDark
        else -> TextSecondaryLight
    }

    val bgColor by animateColorAsState(targetValue = targetBgColor, label = "chip_bg")
    val borderColor by animateColorAsState(targetValue = targetBorderColor, label = "chip_border")
    val textColor by animateColorAsState(targetValue = targetTextColor, label = "chip_text")

    Box(
        modifier = modifier
            .defaultMinSize(minHeight = minHeight)
            .clip(ShapePill)
            .border(
                width = if (selected) 1.5.dp else 1.dp,
                color = borderColor,
                shape = ShapePill
            )
            .background(bgColor)
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 6.dp),
        contentAlignment = Alignment.Center
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            if (icon != null) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = textColor,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
            }

            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium.copy(
                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                    fontSize = 13.sp
                ),
                color = textColor
            )

            if (count != null && count > 0) {
                Spacer(modifier = Modifier.width(6.dp))
                Box(
                    modifier = Modifier
                        .clip(ShapePill)
                        .background(
                            if (selected) activeColor.copy(alpha = 0.2f)
                            else MaterialTheme.colorScheme.surfaceVariant
                        )
                        .padding(horizontal = 6.dp, vertical = 2.dp)
                ) {
                    Text(
                        text = count.toString(),
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold
                        ),
                        color = textColor
                    )
                }
            }
        }
    }
}

/**
 * Compact Category Pill Badge (height ~24dp) for cards and list rows.
 */
@Composable
fun ZenvoraCategoryBadge(
    label: String,
    color: Color,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .clip(ShapePill)
            .background(color.copy(alpha = 0.12f))
            .border(width = 1.dp, color = color.copy(alpha = 0.35f), shape = ShapePill)
            .padding(horizontal = 8.dp, vertical = 3.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(
                fontWeight = FontWeight.SemiBold,
                fontSize = 11.sp
            ),
            color = color
        )
    }
}
