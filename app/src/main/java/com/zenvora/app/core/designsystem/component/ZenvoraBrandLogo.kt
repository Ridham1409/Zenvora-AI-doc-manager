package com.zenvora.app.core.designsystem.component

import androidx.compose.foundation.Image
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import com.zenvora.app.R

enum class ZenvoraLogoVariant {
    STACKED,
    HORIZONTAL,
    SYMBOL
}

@Composable
fun ZenvoraBrandLogo(
    variant: ZenvoraLogoVariant = ZenvoraLogoVariant.HORIZONTAL,
    modifier: Modifier = Modifier,
    isDarkTheme: Boolean = com.zenvora.app.core.designsystem.theme.ZenvoraTheme.colors.isDark,
    contentDescription: String = "Zenvora",
    alignment: androidx.compose.ui.Alignment = when (variant) {
        ZenvoraLogoVariant.STACKED -> androidx.compose.ui.Alignment.Center
        ZenvoraLogoVariant.SYMBOL -> androidx.compose.ui.Alignment.Center
        ZenvoraLogoVariant.HORIZONTAL -> androidx.compose.ui.Alignment.CenterStart
    },
    contentScale: ContentScale = ContentScale.Fit
) {
    val drawableRes = when (variant) {
        ZenvoraLogoVariant.STACKED -> {
            if (isDarkTheme) R.drawable.zenvora_logo_stacked_dark else R.drawable.zenvora_logo_stacked
        }
        ZenvoraLogoVariant.HORIZONTAL -> {
            if (isDarkTheme) R.drawable.zenvora_logo_horizontal_dark else R.drawable.zenvora_logo_horizontal
        }
        ZenvoraLogoVariant.SYMBOL -> {
            R.drawable.zenvora_symbol
        }
    }

    Image(
        painter = painterResource(id = drawableRes),
        contentDescription = contentDescription,
        modifier = modifier,
        alignment = alignment,
        contentScale = contentScale
    )
}

