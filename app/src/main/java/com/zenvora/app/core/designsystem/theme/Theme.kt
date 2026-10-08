package com.zenvora.app.core.designsystem.theme

import android.app.Activity
import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat

// ==========================================
// DARK COLOR SCHEME (DESIGN.md)
// ==========================================
private val DarkColorScheme = darkColorScheme(
    primary = PrimaryAccent,                 // #2D5FD8
    onPrimary = Color.White,
    primaryContainer = DarkSurfaceElevated,  // #1F2947
    onPrimaryContainer = Color(0xFFE2E6FF),
    inversePrimary = M3InversePrimary,       // #B4C5FF

    secondary = SecondaryAccent,             // #4FC3F0
    onSecondary = DarkCanvas,                // #0E1424
    secondaryContainer = Color(0xFF004D64),
    onSecondaryContainer = Color(0xFFBEE9FF),

    tertiary = Color(0xFF4EDEA3),
    onTertiary = Color(0xFF002113),
    tertiaryContainer = Color(0xFF005236),
    onTertiaryContainer = Color(0xFF6FFBBE),

    background = DarkCanvas,                 // #0E1424 (Deep Space Navy Level 0)
    onBackground = DarkTextPrimary,          // #F8FAFC
    surface = DarkSurfaceCard,               // #161D33 (Dark Surface Container Level 1)
    onSurface = DarkTextPrimary,
    surfaceVariant = DarkSurfaceElevated,    // #1F2947
    onSurfaceVariant = DarkTextSecondary,    // #94A3B8

    outline = DarkBorderHighlight,           // rgba(255, 255, 255, 0.08)
    outlineVariant = Color(0x33475569),
    error = SemanticError,                   // #EF4444
    onError = Color.White,
    errorContainer = Color(0xFF93000A),
    onErrorContainer = Color(0xFFFFDAD6)
)

// ==========================================
// LIGHT COLOR SCHEME (DESIGN.md)
// ==========================================
private val LightColorScheme = lightColorScheme(
    primary = PrimaryAccent,                 // #2D5FD8 (Royal Blue)
    onPrimary = Color.White,
    primaryContainer = Color(0xFFE2E6FF),
    onPrimaryContainer = PrimaryAccent,
    inversePrimary = M3InversePrimary,       // #B4C5FF

    secondary = Color(0xFF006684),
    onSecondary = Color.White,
    secondaryContainer = Color(0xFF5FD0FE),
    onSecondaryContainer = Color(0xFF005872),

    tertiary = Color(0xFF005C3E),
    onTertiary = Color.White,
    tertiaryContainer = Color(0xFF007751),
    onTertiaryContainer = Color(0xFF83FFC6),

    background = LightCanvas,                // #F6F8FC (Cool Off-White Canvas Level 0)
    onBackground = LightTextPrimary,         // #1B2540
    surface = LightSurfaceCard,              // #FFFFFF (Surface Card Level 1)
    onSurface = LightTextPrimary,
    surfaceVariant = Color(0xFFF1F5F9),
    onSurfaceVariant = LightTextSecondary,   // #64708A

    outline = LightBorder,                   // #E2E8F0
    outlineVariant = Color(0xFFCBD5E1),
    error = SemanticError,                   // #EF4444
    onError = Color.White,
    errorContainer = Color(0xFFFFDAD6),
    onErrorContainer = Color(0xFF93000A)
)

@Composable
fun ZenvoraTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    dynamicColor: Boolean = false, // Keep calm Zenvora brand palette by default
    content: @Composable () -> Unit
) {
    val colorScheme = when {
        dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            val context = LocalContext.current
            if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        }
        darkTheme -> DarkColorScheme
        else -> LightColorScheme
    }

    val view = LocalView.current
    if (!view.isInEditMode && view.context is Activity) {
        SideEffect {
            val window = (view.context as Activity).window
            WindowCompat.getInsetsController(window, view).apply {
                isAppearanceLightStatusBars = !darkTheme
                isAppearanceLightNavigationBars = !darkTheme
            }
        }
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = ZenvoraTypography,
        shapes = ZenvoraShapes,
        content = content
    )
}
