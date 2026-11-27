package com.zenvora.app.core.designsystem.component

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path

/**
 * Apple-inspired Liquid Glass Ambient Background System.
 * Renders an organic, lush atmospheric canvas with fluid silk ribbon waves
 * and luminous light diffusion matching Apple visionOS / iOS 18 glass wallpapers.
 */
@Composable
fun ZenvoraBackground(
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit
) {
    val colors = com.zenvora.app.core.designsystem.theme.ZenvoraTheme.colors
    val isDark = colors.isDark

    // Organic Atmospheric Base Gradient
    val canvasGradient = if (isDark) {
        Brush.verticalGradient(
            colors = listOf(
                Color(0xFF070B16), // Deep midnight abyss top
                Color(0xFF0C1326), // Velvety dark navy
                Color(0xFF101934), // Smoked royal space depth
                Color(0xFF0D1429), // Rich obsidian indigo
                Color(0xFF080C18)  // Solid bottom base
            )
        )
    } else {
        Brush.verticalGradient(
            colors = listOf(
                Color(0xFFA1D0FE), // Luminous sky blue top
                Color(0xFFBDDFFE), // Soft periwinkle azure
                Color(0xFFD5E8FE), // Crystal ice blue
                Color(0xFFE8F2FE), // Delicate pearl highlight
                Color(0xFFB8DBFE)  // Dreamy powdery azure bottom
            )
        )
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(canvasGradient)
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val width = size.width
            val height = size.height

            if (isDark) {
                // DARK MODE: Deep Obsidian Canvas with Luminous Sapphire, Violet & Cyan Nebulas
                // High-luminance ambient ribbons make Liquid Glass cards visibly refract depth & edge light

                // 1. Top-Right Radiant Sapphire Aurora Glow
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            Color(0x733B82F6), // Vivid electric sapphire glow behind top bar
                            Color(0x3D1D4ED8),
                            Color.Transparent
                        ),
                        center = Offset(width * 0.88f, height * 0.14f),
                        radius = width * 0.95f
                    )
                )

                // 2. Center-Left Violet & Indigo Liquid Silk Wave
                val darkRibbon1 = Path().apply {
                    moveTo(-width * 0.1f, height * 0.24f)
                    cubicTo(
                        width * 0.42f, height * 0.38f,
                        width * 0.78f, height * 0.50f,
                        width * 1.1f, height * 0.66f
                    )
                    lineTo(width * 1.1f, height * 0.82f)
                    cubicTo(
                        width * 0.72f, height * 0.66f,
                        width * 0.30f, height * 0.52f,
                        -width * 0.1f, height * 0.38f
                    )
                    close()
                }
                drawPath(
                    path = darkRibbon1,
                    brush = Brush.linearGradient(
                        colors = listOf(
                            Color(0x598B5CF6), // Rich violet aura refracting through cards
                            Color(0x454F46E5),
                            Color(0x28312E81),
                            Color.Transparent
                        ),
                        start = Offset(0f, height * 0.28f),
                        end = Offset(width, height * 0.76f)
                    )
                )

                // 3. Mid-Left Teal / Cyan Refraction Bloom
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            Color(0x4D06B6D4),
                            Color(0x240284C7),
                            Color.Transparent
                        ),
                        center = Offset(width * 0.10f, height * 0.52f),
                        radius = width * 0.75f
                    )
                )

                // 4. Bottom-Right Deep Azure Atmospheric Glow behind Bottom Dock
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            Color(0x660EA5E9),
                            Color(0x2E0369A1),
                            Color.Transparent
                        ),
                        center = Offset(width * 0.86f, height * 0.84f),
                        radius = width * 0.92f
                    )
                )
            } else {
                // LIGHT MODE: Silky fluid ribbon waves & luminous pearl glow matching demo mockup
                // 1. Top-Right Luminous Sunlit Pearl Bloom
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            Color.White.copy(alpha = 0.80f),
                            Color(0x60BAE6FD),
                            Color.Transparent
                        ),
                        center = Offset(width * 0.85f, height * 0.12f),
                        radius = width * 0.90f
                    )
                )

                // 2. Curving Silk Ribbon Wave 1 (Top-Right Swoop through Header & Categories)
                val ribbonPath1 = Path().apply {
                    moveTo(width * 0.35f, 0f)
                    cubicTo(
                        width * 0.65f, height * 0.08f,
                        width * 0.88f, height * 0.18f,
                        width * 1.05f, height * 0.32f
                    )
                    lineTo(width * 1.05f, 0f)
                    close()
                }
                drawPath(
                    path = ribbonPath1,
                    brush = Brush.linearGradient(
                        colors = listOf(
                            Color.White.copy(alpha = 0.55f),
                            Color(0x45BAE6FD),
                            Color.Transparent
                        ),
                        start = Offset(width * 0.40f, 0f),
                        end = Offset(width * 1.0f, height * 0.35f)
                    )
                )

                // 3. Diagonal Silk Ribbon Wave 2 (Across Center behind Folders)
                val ribbonPath2 = Path().apply {
                    moveTo(-width * 0.05f, height * 0.30f)
                    cubicTo(
                        width * 0.45f, height * 0.45f,
                        width * 0.80f, height * 0.58f,
                        width * 1.05f, height * 0.72f
                    )
                    lineTo(width * 1.05f, height * 0.85f)
                    cubicTo(
                        width * 0.75f, height * 0.70f,
                        width * 0.35f, height * 0.55f,
                        -width * 0.05f, height * 0.42f
                    )
                    close()
                }
                drawPath(
                    path = ribbonPath2,
                    brush = Brush.linearGradient(
                        colors = listOf(
                            Color(0x40C4B5FD),
                            Color.White.copy(alpha = 0.45f),
                            Color(0x3093C5FD),
                            Color.Transparent
                        ),
                        start = Offset(0f, height * 0.30f),
                        end = Offset(width, height * 0.80f)
                    )
                )

                // 4. Lower Sweeping Silk Ribbon Wave 3 (Behind Unfiled Documents & Bottom Bar)
                val ribbonPath3 = Path().apply {
                    moveTo(-width * 0.05f, height * 0.68f)
                    cubicTo(
                        width * 0.35f, height * 0.76f,
                        width * 0.75f, height * 0.88f,
                        width * 1.05f, height * 0.98f
                    )
                    lineTo(width * 1.05f, height * 1.05f)
                    lineTo(-width * 0.05f, height * 1.05f)
                    close()
                }
                drawPath(
                    path = ribbonPath3,
                    brush = Brush.linearGradient(
                        colors = listOf(
                            Color(0x357DD3FC),
                            Color.White.copy(alpha = 0.40f),
                            Color.Transparent
                        ),
                        start = Offset(0f, height * 0.70f),
                        end = Offset(width, height)
                    )
                )

                // 5. Center-Left Lavender Periwinkle Diffusion
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            Color(0x45C4B5FD),
                            Color(0x2093C5FD),
                            Color.Transparent
                        ),
                        center = Offset(width * 0.08f, height * 0.48f),
                        radius = width * 0.80f
                    )
                )

                // 6. Lower-Right Cyan Waters Bloom
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            Color(0x407DD3FC),
                            Color(0x1A38BDF8),
                            Color.Transparent
                        ),
                        center = Offset(width * 0.92f, height * 0.78f),
                        radius = width * 0.85f
                    )
                )
            }
        }

        content()
    }
}
