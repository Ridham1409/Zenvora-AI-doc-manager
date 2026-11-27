package com.zenvora.app.core.designsystem.component

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.unit.dp
import com.zenvora.app.core.util.HapticPreferenceManager
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.HazeStyle
import dev.chrisbanes.haze.HazeTint
import dev.chrisbanes.haze.hazeEffect
import kotlinx.coroutines.launch

/**
 * CompositionLocal for Haptic Feedback toggle state.
 */
val LocalHapticEnabled = compositionLocalOf { true }

/**
 * Global HazeState CompositionLocal so floating navigation bars, drawers,
 * top headers, and bottom sheets automatically blur scrolling content behind them.
 */
val LocalHazeState = compositionLocalOf<HazeState?> { null }

/**
 * Apple iOS / Telegram Elastic Bouncy Spring Click Modifier.
 *
 * Physics Specifications:
 * - On Finger Down: Instant tactile squash compression down to [scaleDown] (default 0.92f = 8% compression).
 * - On Finger Release / Tap Up: Fires haptic feedback (if enabled), triggers [onClick],
 *   and bounces back with an energetic physics overshoot to ~1.04f before settling cleanly at 1.0f.
 *
 * This guarantees the user's eye clearly perceives the snappy physical bounce.
 */
fun Modifier.bouncyClick(
    scaleDown: Float = 0.92f,
    heavyHaptic: Boolean = false,
    enabled: Boolean = true,
    onClick: () -> Unit
): Modifier = composed {
    val scale = remember { Animatable(1f) }
    val scope = rememberCoroutineScope()
    val haptic = LocalHapticFeedback.current
    val currentOnClick by rememberUpdatedState(onClick)
    val currentHapticEnabled by rememberUpdatedState(
        LocalHapticEnabled.current && HapticPreferenceManager.globalHapticEnabled
    )

    this
        .graphicsLayer {
            scaleX = scale.value
            scaleY = scale.value
        }
        .pointerInput(enabled) {
            if (!enabled) return@pointerInput
            awaitEachGesture {
                val down = awaitFirstDown(requireUnconsumed = false)
                // Down compression: fast responsive squash
                scope.launch {
                    scale.animateTo(
                        targetValue = scaleDown,
                        animationSpec = spring(
                            dampingRatio = Spring.DampingRatioNoBouncy,
                            stiffness = Spring.StiffnessHigh
                        )
                    )
                }

                val upOrCancel = waitForUpOrCancellation()
                if (upOrCancel != null) {
                    // Read volatile globalHapticEnabled directly so toggling in Settings takes effect in 0ms
                    if (HapticPreferenceManager.globalHapticEnabled && currentHapticEnabled) {
                        haptic.performHapticFeedback(
                            if (heavyHaptic) HapticFeedbackType.LongPress else HapticFeedbackType.TextHandleMove
                        )
                    } else if (HapticPreferenceManager.globalHapticEnabled && !currentHapticEnabled) {
                        // Fallback when LocalHapticEnabled wrapper hasn't recomposed on an older backstack screen
                        haptic.performHapticFeedback(
                            if (heavyHaptic) HapticFeedbackType.LongPress else HapticFeedbackType.TextHandleMove
                        )
                    }
                    currentOnClick()

                    // Release spring with visible bouncy overshoot (DampingRatioMediumBouncy)
                    scope.launch {
                        scale.animateTo(
                            targetValue = 1f,
                            animationSpec = spring(
                                dampingRatio = Spring.DampingRatioMediumBouncy,
                                stiffness = Spring.StiffnessMediumLow
                            )
                        )
                    }
                } else {
                    // Gesture was cancelled (e.g. user dragged away): restore smoothly
                    scope.launch {
                        scale.animateTo(
                            targetValue = 1f,
                            animationSpec = spring(
                                dampingRatio = Spring.DampingRatioLowBouncy,
                                stiffness = Spring.StiffnessMedium
                            )
                        )
                    }
                }
            }
        }
}

/**
 * Applies real-time GPU frosted glass blur using Haze when a HazeState is active.
 * Apple Liquid Glass Spec:
 * - In Dark Mode: Deep smoked obsidian glass with soft noise.
 * - In Light Mode: Crystalline translucent white with clear refraction.
 */
@Composable
fun Modifier.zenvoraFrostedGlass(
    hazeState: HazeState? = LocalHazeState.current,
    isDark: Boolean = com.zenvora.app.core.designsystem.theme.ZenvoraTheme.colors.isDark,
    blurRadiusDp: Float = 24f
): Modifier {
    if (hazeState == null) return this
    val tintColor = if (isDark) Color(0x990D1526) else Color(0x99F8FAFC)
    val backgroundColor = if (isDark) Color(0x660A0F1C) else Color(0x66F1F5F9)
    return this.hazeEffect(
        state = hazeState,
        style = HazeStyle(
            backgroundColor = backgroundColor,
            tint = HazeTint(color = tintColor),
            blurRadius = blurRadiusDp.dp,
            noiseFactor = if (isDark) 0.03f else 0.015f
        )
    )
}
