package com.zenvora.app.core.designsystem.component

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.zenvora.app.R
import com.zenvora.app.core.designsystem.theme.ZenvoraTheme

enum class ZenvoraLogoVariant {
    STACKED,
    HORIZONTAL,
    SYMBOL
}

@Composable
fun ZenvoraBrandLogo(
    variant: ZenvoraLogoVariant = ZenvoraLogoVariant.HORIZONTAL,
    modifier: Modifier = Modifier,
    isDarkTheme: Boolean = ZenvoraTheme.colors.isDark,
    contentDescription: String = "Zenvora",
    alignment: Alignment = when (variant) {
        ZenvoraLogoVariant.STACKED -> Alignment.Center
        ZenvoraLogoVariant.SYMBOL -> Alignment.Center
        ZenvoraLogoVariant.HORIZONTAL -> Alignment.CenterStart
    },
    contentScale: ContentScale = ContentScale.Fit
) {
    val canvasLuminance = ZenvoraTheme.colors.canvas.luminance()
    val resolvedDark = canvasLuminance < 0.5f

    when (variant) {
        ZenvoraLogoVariant.HORIZONTAL -> {
            Row(
                modifier = modifier,
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Image(
                    painter = painterResource(id = R.drawable.zenvora_symbol),
                    contentDescription = contentDescription,
                    modifier = Modifier.fillMaxHeight(),
                    contentScale = ContentScale.Fit
                )
                Text(
                    text = "Zenvora",
                    style = MaterialTheme.typography.titleLarge.copy(
                        fontWeight = FontWeight.Bold,
                        fontSize = 24.sp,
                        letterSpacing = (-0.5).sp
                    ),
                    color = if (resolvedDark) Color.White else Color(0xFF1E293B)
                )
            }
        }
        ZenvoraLogoVariant.STACKED -> {
            val drawableRes = if (resolvedDark) R.drawable.zenvora_logo_stacked_dark else R.drawable.zenvora_logo_stacked
            Image(
                painter = painterResource(id = drawableRes),
                contentDescription = contentDescription,
                modifier = modifier,
                alignment = alignment,
                contentScale = contentScale
            )
        }
        ZenvoraLogoVariant.SYMBOL -> {
            Image(
                painter = painterResource(id = R.drawable.zenvora_symbol),
                contentDescription = contentDescription,
                modifier = modifier,
                alignment = alignment,
                contentScale = contentScale
            )
        }
    }
}
