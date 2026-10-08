package com.zenvora.app.core.designsystem.component

import android.graphics.RenderEffect
import android.graphics.Shader
import android.os.Build
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asComposeRenderEffect
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.zenvora.app.core.designsystem.theme.GlassOverlayDark
import com.zenvora.app.core.designsystem.theme.GlassOverlayLight
import com.zenvora.app.core.designsystem.theme.SlateBorderDark
import com.zenvora.app.core.designsystem.theme.SlateBorderLight

/**
 * Tactile glassmorphism modifier with graceful fallback on Android < 12 (DEC-012).
 * On API 31+, applies native hardware RenderEffect blur.
 * On API < 31, renders semi-transparent solid background to avoid crash.
 */
@Composable
fun Modifier.zenvoraGlass(
    cornerRadius: Dp = 16.dp,
    blurRadius: Dp = 20.dp,
    borderWidth: Dp = 1.dp
): Modifier {
    val isDark = isSystemInDarkTheme()
    val overlayColor = if (isDark) GlassOverlayDark else GlassOverlayLight
    val borderColor = if (isDark) SlateBorderDark.copy(alpha = 0.4f) else SlateBorderLight.copy(alpha = 0.6f)
    val shape = RoundedCornerShape(cornerRadius)

    val baseModifier = this
        .clip(shape)
        .background(overlayColor, shape)
        .border(borderWidth, borderColor, shape)

    return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        baseModifier.graphicsLayer {
            renderEffect = RenderEffect
                .createBlurEffect(
                    blurRadius.toPx(),
                    blurRadius.toPx(),
                    Shader.TileMode.CLAMP
                )
                .asComposeRenderEffect()
        }
    } else {
        baseModifier
    }
}
