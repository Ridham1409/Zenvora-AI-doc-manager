package com.zenvora.app.core.designsystem.component

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.zenvora.app.core.designsystem.theme.ShapeCard

enum class ZenvoraElevationLevel {
    LEVEL_1, // Resting cards & file rows (translucent liquid glass, soft blue occlusion)
    LEVEL_2, // Active states, dropdowns, elevated cards
    LEVEL_3  // Floating sheets, modals, elevated surfaces
}

/**
 * Apple-inspired Liquid Frosted Glass Surface Card:
 * Smooth 22dp/24dp curves, frosted translucency, crisp top specular rim highlight,
 * and diffused ambient chromatic blue occlusion glow.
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
    val isDark = colors.isDark

    // Liquid Glass Translucent Body Brush (High-translucency crystal glass matching demo mockup)
    val glassBodyBrush = if (isDark) {
        when (level) {
            ZenvoraElevationLevel.LEVEL_1 -> Brush.verticalGradient(
                listOf(Color(0x3819263E), Color(0x2210192A))
            )
            ZenvoraElevationLevel.LEVEL_2 -> Brush.verticalGradient(
                listOf(Color(0x4D1E2D48), Color(0x33131E33))
            )
            ZenvoraElevationLevel.LEVEL_3 -> Brush.verticalGradient(
                listOf(Color(0x66243555), Color(0x4718263E))
            )
        }
    } else {
        when (level) {
            ZenvoraElevationLevel.LEVEL_1 -> Brush.verticalGradient(
                listOf(
                    Color(0x66FFFFFF), // ~40% translucent crystal white top
                    Color(0x2EFFFFFF), // ~18% clear fluid refraction center (lets background shine through)
                    Color(0x47EFF6FF)  // ~28% soft frosty azure bottom
                )
            )
            ZenvoraElevationLevel.LEVEL_2 -> Brush.verticalGradient(
                listOf(
                    Color(0x78FFFFFF),
                    Color(0x3DFFFFFF),
                    Color(0x54EFF6FF)
                )
            )
            ZenvoraElevationLevel.LEVEL_3 -> Brush.verticalGradient(
                listOf(
                    Color(0x8CFFFFFF),
                    Color(0x4DFFFFFF),
                    Color(0x66EFF6FF)
                )
            )
        }
    }

    // Border Brush: In Dark Mode, crisp hairline specular highlight. In Light Mode, crisp specular light on top rim.
    val specularBorderBrush = if (isDark) {
        Brush.verticalGradient(
            listOf(
                Color(0x2EFFFFFF), // subtle specular rim highlight on top edge
                Color(0x12FFFFFF), // soft side perimeter
                Color(0x05FFFFFF)  // faint bottom edge
            )
        )
    } else {
        Brush.verticalGradient(
            listOf(
                Color(0xE6FFFFFF), // crisp specular white light on top edge
                Color(0x66FFFFFF), // soft translucent rim
                Color(0x1F94A3B8)  // invisible bottom perimeter
            )
        )
    }

    val borderWidth = if (isDark) 0.8.dp else 1.2.dp

    // Shadow Elevation: 0dp in dark mode to prevent dirty black box smudges on AMOLED
    val shadowElevation: Dp = if (isDark) {
        0.dp
    } else {
        when (level) {
            ZenvoraElevationLevel.LEVEL_1 -> 6.dp
            ZenvoraElevationLevel.LEVEL_2 -> 10.dp
            ZenvoraElevationLevel.LEVEL_3 -> 14.dp
        }
    }

    val ambientShadowColor = if (isDark) {
        Color.Black.copy(alpha = 0.50f)
    } else {
        Color(0x201E40AF) // Soft chromatic blue ambient occlusion
    }

    val spotShadowColor = if (isDark) {
        Color.Black.copy(alpha = 0.60f)
    } else {
        Color(0x120F172A) // 3D contact drop shadow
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
            .background(glassBodyBrush)
            .border(
                width = borderWidth,
                brush = specularBorderBrush,
                shape = shape
            )
            .then(
                if (onClick != null) {
                    Modifier.clickable(onClick = onClick)
                } else {
                    Modifier
                }
            )
    ) {
        // 3D Liquid convex sheen reflection (adds tactile liquid depth in light mode)
        if (!isDark) {
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .clip(shape)
                    .background(
                        Brush.linearGradient(
                            0.0f to Color.White.copy(alpha = 0.50f),
                            0.25f to Color.White.copy(alpha = 0.15f),
                            0.55f to Color.Transparent,
                            1.0f to Color.Transparent
                        )
                    )
            )
        }

        content()
    }
}
