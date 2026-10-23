package com.zenvora.app.core.designsystem.theme

import android.app.Activity
import android.content.ContextWrapper
import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat

// Accessor object for clean call site ergonomics: ZenvoraTheme.colors
object ZenvoraTheme {
    val colors: ZenvoraColorScheme
        @Composable
        @ReadOnlyComposable
        get() = LocalZenvoraColors.current
}

// ==========================================
// DARK COLOR SCHEME (DESIGN.md)
// ==========================================
internal val DarkColorScheme = darkColorScheme(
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
    surfaceVariant = DarkSurfaceActive,      // #1B2540
    onSurfaceVariant = DarkTextSecondary,    // #94A3B8

    surfaceContainerLowest = DarkCanvas,     // #0E1424
    surfaceContainerLow = DarkCanvas,        // #0E1424
    surfaceContainer = DarkSurfaceCard,      // #161D33
    surfaceContainerHigh = DarkSurfaceActive,// #1B2540
    surfaceContainerHighest = DarkSurfaceElevated, // #1F2947

    outline = Color(0x1FFFFFFF),             // Subtle white outline
    outlineVariant = Color(0x14FFFFFF),
    error = SemanticError,                   // #EF4444
    onError = Color.White,
    errorContainer = Color(0xFF93000A),
    onErrorContainer = Color(0xFFFFDAD6)
)

// ==========================================
// LIGHT COLOR SCHEME (DESIGN.md)
// ==========================================
internal val LightColorScheme = lightColorScheme(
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
    surface = Color(0xFFFFFFFF),             // #FFFFFF (Crisp White Surface Card Level 1)
    onSurface = LightTextPrimary,            // #1B2540
    surfaceVariant = Color(0xFFF1F5F9),      // #F1F5F9 (Level 2 subtle surface)
    onSurfaceVariant = LightTextSecondary,   // #64708A

    surfaceContainerLowest = Color.White,
    surfaceContainerLow = LightCanvas,
    surfaceContainer = Color(0xFFFFFFFF),    // Level 1 Cards
    surfaceContainerHigh = Color(0xFFF1F5F9),// Level 2
    surfaceContainerHighest = Color(0xFFE2E8F0),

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
    val zenvoraColors = if (darkTheme) ZenvoraDarkColors else ZenvoraLightColors

    val colorScheme = when {
        dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            val context = LocalContext.current
            if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        }
        darkTheme -> DarkColorScheme
        else -> LightColorScheme
    }

    val view = LocalView.current
    val activity = remember(view) {
        var context = view.context
        while (context is ContextWrapper) {
            if (context is Activity) break
            context = context.baseContext
        }
        context as? Activity
    }
    if (!view.isInEditMode && activity != null) {
        SideEffect {
            val window = activity.window
            window.statusBarColor = android.graphics.Color.TRANSPARENT
            window.navigationBarColor = android.graphics.Color.TRANSPARENT
            val windowBg = if (darkTheme) {
                android.graphics.Color.parseColor("#070B16")
            } else {
                android.graphics.Color.parseColor("#A1D0FE")
            }
            window.decorView.setBackgroundColor(windowBg)
            window.setBackgroundDrawable(android.graphics.drawable.ColorDrawable(windowBg))
            WindowCompat.setDecorFitsSystemWindows(window, false)
            WindowCompat.getInsetsController(window, view).apply {
                isAppearanceLightStatusBars = !darkTheme
                isAppearanceLightNavigationBars = !darkTheme
            }
        }
    }

    CompositionLocalProvider(
        LocalZenvoraColors provides zenvoraColors
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = ZenvoraTypography,
            shapes = ZenvoraShapes,
            content = content
        )
    }
}

