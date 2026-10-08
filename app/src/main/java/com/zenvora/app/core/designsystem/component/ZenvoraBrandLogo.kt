package com.zenvora.app.core.designsystem.component

import androidx.compose.foundation.Image
import androidx.compose.foundation.isSystemInDarkTheme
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
    isDarkTheme: Boolean = isSystemInDarkTheme(),
    contentDescription: String = "Zenvora"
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
        contentScale = ContentScale.Fit
    )
}
