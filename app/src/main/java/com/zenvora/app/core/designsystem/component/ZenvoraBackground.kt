package com.zenvora.app.core.designsystem.component

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import com.zenvora.app.core.designsystem.theme.ZenvoraCyan
import com.zenvora.app.core.designsystem.theme.ZenvoraElectricBlue
import com.zenvora.app.core.designsystem.theme.ZenvoraViolet

/**
 * Reusable ambient background system.
 * Renders an ultra-fast hardware-accelerated ambient glow field
 * with top-left soft blue, top-right soft violet, and bottom teal influences.
 * Low opacity guarantees strict accessibility contrast while delivering premium depth.
 */
@Composable
fun ZenvoraBackground(
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit
) {
    val baseBg = MaterialTheme.colorScheme.background
    val isDark = MaterialTheme.colorScheme.background.red < 0.2f // Check dark theme via background luminance

    val glowBlue = if (isDark) Color(0x1F2563EB) else Color(0x0F2563EB)
    val glowViolet = if (isDark) Color(0x177C3AED) else Color(0x0D7C3AED)
    val glowCyan = if (isDark) Color(0x1406B6D4) else Color(0x0C0D9488)

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(baseBg)
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val width = size.width
            val height = size.height

            // Top-left soft blue ambient glow
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(glowBlue, Color.Transparent),
                    center = Offset(width * 0.15f, height * 0.1f),
                    radius = width * 0.8f
                )
            )

            // Top-right soft violet ambient glow
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(glowViolet, Color.Transparent),
                    center = Offset(width * 0.85f, height * 0.25f),
                    radius = width * 0.75f
                )
            )

            // Bottom subtle cyan/teal ambient glow
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(glowCyan, Color.Transparent),
                    center = Offset(width * 0.35f, height * 0.85f),
                    radius = width * 0.85f
                )
            )
        }

        content()
    }
}
