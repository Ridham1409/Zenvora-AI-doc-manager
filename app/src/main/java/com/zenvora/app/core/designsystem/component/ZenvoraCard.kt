package com.zenvora.app.core.designsystem.component

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.zenvora.app.core.designsystem.theme.PrimaryAccent
import com.zenvora.app.core.designsystem.theme.ShapeCard

enum class ZenvoraElevationLevel {
    LEVEL_1, // Resting cards & file rows (20dp radius, subtle blue occlusion)
    LEVEL_2, // Active states, dropdowns, scrolled app bars
    LEVEL_3  // FAB, modals, bottom sheets
}

/**
 * Modern Tactile Surface Card adhering to DESIGN.md specifications:
 * Smooth 20dp / 24dp curves, chromatic blue occlusion shadows, and dark mode tactile edge lighting.
 */
@Composable
fun ZenvoraCard(
    modifier: Modifier = Modifier,
    shape: RoundedCornerShape = ShapeCard,
    level: ZenvoraElevationLevel = ZenvoraElevationLevel.LEVEL_1,
    onClick: (() -> Unit)? = null,
    content: @Composable BoxScope.() -> Unit
) {
    val colors = com.zenvora.app.core.designsystem.theme.ZenvoraTheme.colors

    val surfaceColor = when (level) {
        ZenvoraElevationLevel.LEVEL_1 -> colors.surface
        ZenvoraElevationLevel.LEVEL_2 -> colors.surfaceVariant
        ZenvoraElevationLevel.LEVEL_3 -> colors.surfaceElevated
    }

    val borderColor = if (colors.isDark) {
        when (level) {
            ZenvoraElevationLevel.LEVEL_1 -> colors.border
            ZenvoraElevationLevel.LEVEL_2 -> colors.borderHighlight
            ZenvoraElevationLevel.LEVEL_3 -> colors.borderHighlight
        }
    } else {
        colors.border
    }

    val shadowElevation: Dp = when (level) {
        ZenvoraElevationLevel.LEVEL_1 -> if (colors.isDark) 2.dp else 3.dp
        ZenvoraElevationLevel.LEVEL_2 -> 6.dp
        ZenvoraElevationLevel.LEVEL_3 -> 12.dp
    }

    val ambientShadowColor = if (colors.isDark) {
        Color.Black.copy(alpha = 0.5f)
    } else {
        PrimaryAccent.copy(alpha = 0.08f)
    }

    val spotShadowColor = if (colors.isDark) {
        Color.Black.copy(alpha = 0.6f)
    } else {
        PrimaryAccent.copy(alpha = 0.06f)
    }

    Box(
        modifier = modifier
            .shadow(
                elevation = shadowElevation,
                shape = shape,
                ambientColor = ambientShadowColor,
                spotColor = spotShadowColor
            )
            .clip(shape)
            .background(surfaceColor)
            .border(
                width = 1.dp,
                color = borderColor,
                shape = shape
            )
            .then(
                if (onClick != null) {
                    Modifier.clickable(onClick = onClick)
                } else {
                    Modifier
                }
            ),
        content = content
    )
}
