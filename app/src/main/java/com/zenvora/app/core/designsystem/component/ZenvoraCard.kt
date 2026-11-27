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
    LEVEL_1, // Resting cards & file rows
    LEVEL_2, // Active states, elevated cards
    LEVEL_3  // Floating sheets, modals, elevated surfaces
}

/**
 * Apple Liquid Glass Surface Card (Reverse-Engineered from Apple Liquid Glass Studio & iOS Glass):
 *
 * Visual Characteristics:
 * 1. Super-translucent fluid refraction body that lets background wallpaper/ribbons show through.
 * 2. High-contrast specular rim highlight on the top edge (white glare sheen).
 * 3. Soft ambient colored occlusion glow behind the glass to lift it off the background.
 * 4. In Dark Mode: Translucent smoked obsidian crystal (0x28FFFFFF to 0x14FFFFFF),
 *    never solid flat navy, allowing background nebula gradients to refract.
 * 5. In Light Mode: Crystalline ice white with dual-tone refraction.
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

    // Liquid Glass Translucent Body Brush
    // In Dark Mode: Highly translucent smoked crystal (allows background nebula & shapes to shine through)
    val glassBodyBrush = if (isDark) {
        when (level) {
            ZenvoraElevationLevel.LEVEL_1 -> Brush.verticalGradient(
                listOf(
                    Color(0x33FFFFFF), // 20% frosted ice-glare top
                    Color(0x1CE2E8F0), // 11% neutral crystal core
                    Color(0x52111D38)  // ~32% smoked indigo glass depth
                )
            )
            ZenvoraElevationLevel.LEVEL_2 -> Brush.verticalGradient(
                listOf(
                    Color(0x40FFFFFF),
                    Color(0x26E2E8F0),
                    Color(0x66162444)
                )
            )
            ZenvoraElevationLevel.LEVEL_3 -> Brush.verticalGradient(
                listOf(
                    Color(0x4DFFFFFF),
                    Color(0x30E2E8F0),
                    Color(0x7A1B2C52)
                )
            )
        }
    } else {
        // In Light Mode: Crystal clear fluid refraction (high transparency matching Apple Glass)
        when (level) {
            ZenvoraElevationLevel.LEVEL_1 -> Brush.verticalGradient(
                listOf(
                    Color(0x80FFFFFF), // 50% crystalline glare top
                    Color(0x3DFFFFFF), // 24% clear liquid refraction center
                    Color(0x59EFF6FF)  // 35% icy periwinkle bottom
                )
            )
            ZenvoraElevationLevel.LEVEL_2 -> Brush.verticalGradient(
                listOf(
                    Color(0x94FFFFFF),
                    Color(0x4DFFFFFF),
                    Color(0x66EFF6FF)
                )
            )
            ZenvoraElevationLevel.LEVEL_3 -> Brush.verticalGradient(
                listOf(
                    Color(0xA8FFFFFF),
                    Color(0x5EFFFFFF),
                    Color(0x78EFF6FF)
                )
            )
        }
    }

    // Border Brush: Apple Specular Glare Rim (Crisp highlight on top edge, fade on sides/bottom)
    val specularBorderBrush = if (isDark) {
        Brush.verticalGradient(
            listOf(
                Color(0x78FFFFFF), // 47% bright iOS specular glass rim at top
                Color(0x3393C5FD), // 20% cool sapphire edge sheen
                Color(0x14FFFFFF)  // 8% bottom frost rim
            )
        )
    } else {
        Brush.verticalGradient(
            listOf(
                Color(0xF0FFFFFF), // 94% crisp specular white light on top edge
                Color(0x80FFFFFF), // 50% translucent glass rim
                Color(0x2E94A3B8)  // 18% slate perimeter
            )
        )
    }

    val borderWidth = if (isDark) 1.dp else 1.2.dp

    // Shadow Elevation: Clean ambient occlusion
    val shadowElevation: Dp = if (isDark) {
        when (level) {
            ZenvoraElevationLevel.LEVEL_1 -> 4.dp
            ZenvoraElevationLevel.LEVEL_2 -> 8.dp
            ZenvoraElevationLevel.LEVEL_3 -> 12.dp
        }
    } else {
        when (level) {
            ZenvoraElevationLevel.LEVEL_1 -> 6.dp
            ZenvoraElevationLevel.LEVEL_2 -> 10.dp
            ZenvoraElevationLevel.LEVEL_3 -> 14.dp
        }
    }

    val ambientShadowColor = if (isDark) {
        Color(0x40000000) // Soft dark shadow
    } else {
        Color(0x241E40AF) // Soft chromatic blue ambient occlusion
    }

    val spotShadowColor = if (isDark) {
        Color(0x60000000)
    } else {
        Color(0x140F172A)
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
                    Modifier.bouncyClick(scaleDown = 0.94f, onClick = onClick)
                } else {
                    Modifier
                }
            )
    ) {
        // Specular Glare Sheen Reflection (Liquid glass highlight on upper surface)
        Box(
            modifier = Modifier
                .matchParentSize()
                .clip(shape)
                .background(
                    if (!isDark) {
                        Brush.linearGradient(
                            0.0f to Color.White.copy(alpha = 0.55f),
                            0.20f to Color.White.copy(alpha = 0.18f),
                            0.50f to Color.Transparent,
                            1.0f to Color.Transparent
                        )
                    } else {
                        Brush.linearGradient(
                            0.0f to Color.White.copy(alpha = 0.22f),
                            0.24f to Color(0xFF93C5FD).copy(alpha = 0.08f),
                            0.55f to Color.Transparent,
                            1.0f to Color.Transparent
                        )
                    }
                )
        )

        content()
    }
}
