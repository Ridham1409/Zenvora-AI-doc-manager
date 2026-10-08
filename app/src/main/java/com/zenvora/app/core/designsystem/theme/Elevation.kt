package com.zenvora.app.core.designsystem.theme

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * Zenvora Elevation & Depth System (DESIGN.md)
 * Atmospheric blue chromatic occlusion shadows and surface levels.
 */
object ZenvoraElevation {
    // Level 0: Canvas Base (Flat)
    val Level0: Dp = 0.dp

    // Level 1: Resting Cards & File Rows
    val Level1: Dp = 2.dp
    val Level1Shadow: Dp = 4.dp

    // Level 2: Active States, Filter Dropdowns, Scrolled App Bars
    val Level2: Dp = 6.dp
    val Level2Shadow: Dp = 8.dp

    // Level 3: Floating Action Button, Modals & Bottom Sheets
    val Level3: Dp = 12.dp
    val Level3Shadow: Dp = 16.dp

    // Atmospheric Chromatic Occlusion Shadow Colors
    val OcclusionLight: Color = Color(0x142D5FD8) // rgba(45, 95, 216, 0.08)
    val OcclusionDark: Color = Color(0x99000000)  // rgba(0, 0, 0, 0.60)
    val GlowPrimary: Color = Color(0x332D5FD8)    // rgba(45, 95, 216, 0.20)
    val GlowSecondary: Color = Color(0x264FC3F0)  // rgba(79, 195, 240, 0.15)
}
