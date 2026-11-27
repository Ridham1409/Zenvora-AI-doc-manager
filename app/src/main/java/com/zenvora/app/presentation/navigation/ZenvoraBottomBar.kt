package com.zenvora.app.presentation.navigation

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import com.zenvora.app.core.designsystem.component.LocalHazeState
import com.zenvora.app.core.designsystem.component.bouncyClick
import com.zenvora.app.core.designsystem.component.zenvoraFrostedGlass
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavController
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.currentBackStackEntryAsState
import com.zenvora.app.core.designsystem.theme.BrandSignatureGradient
import com.zenvora.app.core.designsystem.theme.PrimaryAccent
import com.zenvora.app.core.designsystem.theme.SecondaryAccent
import com.zenvora.app.core.designsystem.theme.ZenvoraTheme

/**
 * Modern Floating "Liquid Glass" Dock Navigation Bar:
 * Floating translucent pill capsule with top specular highlight, frosted depth,
 * Home, Folders, Center "+" Quick Scan FAB, Xpeartz, and Settings.
 * Allows underlying scrollable cards to be seen through the glass capsule.
 */
@Composable
fun ZenvoraBottomBar(
    navController: NavController,
    onAddClick: () -> Unit,
    modifier: Modifier = Modifier,
    onAiClick: (() -> Unit)? = null
) {
    val navBackStackEntry = navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry.value?.destination?.route

    // Only display bottom navigation bar on top-level tabs, and hide on Expert AI screen
    val isTopLevelDestination = Screen.bottomNavItems.filterNotNull().any {
        currentRoute == it.route || (it == Screen.Documents && currentRoute?.startsWith("documents") == true)
    }
    if (!isTopLevelDestination || currentRoute == Screen.ZenAi.route) return

    val colors = ZenvoraTheme.colors
    val isDark = colors.isDark
    val barShape = CircleShape
    val hazeState = LocalHazeState.current

    // Frosted Glass Body optimized for real-time Haze backdrop blur in both Dark & Light modes
    val glassBrush = if (isDark) {
        Brush.verticalGradient(
            colors = listOf(
                Color(0xAD162238), // ~68% smoked obsidian letting Haze blur shine
                Color(0xBD0E1729)
            )
        )
    } else {
        Brush.verticalGradient(
            colors = listOf(
                Color(0xC2FFFFFF), // ~76% crystalline white letting Haze blur shine
                Color(0xB5F1F5F9)
            )
        )
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 6.dp),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .widthIn(max = 480.dp)
                .fillMaxWidth()
                .shadow(
                    elevation = if (isDark) 8.dp else 12.dp,
                    shape = barShape,
                    ambientColor = if (isDark) Color.Black.copy(alpha = 0.5f) else Color(0x201E40AF),
                    spotColor = if (isDark) Color.Black.copy(alpha = 0.6f) else Color(0x140F172A)
                )
                .clip(barShape)
                .zenvoraFrostedGlass(hazeState = hazeState, isDark = isDark, blurRadiusDp = 24f)
                .background(glassBrush)
                .border(
                    width = if (isDark) 0.8.dp else 1.2.dp,
                    brush = if (isDark) {
                        Brush.verticalGradient(
                            listOf(
                                Color(0x33FFFFFF),
                                Color(0x10FFFFFF)
                            )
                        )
                    } else {
                        Brush.verticalGradient(
                            listOf(
                                Color(0xE6FFFFFF), // crisp specular top white rim
                                Color(0x66FFFFFF),
                                Color(0x1A94A3B8)
                            )
                        )
                    },
                    shape = barShape
                )
                .padding(horizontal = 8.dp, vertical = 6.dp)
        ) {
            // Specular liquid reflection sheen on upper half (Light mode only)
            if (!isDark) {
                Box(
                    modifier = Modifier
                        .matchParentSize()
                        .clip(barShape)
                        .background(
                            Brush.verticalGradient(
                                0.0f to Color.White.copy(alpha = 0.45f),
                                0.40f to Color.Transparent,
                                1.0f to Color.Transparent
                            )
                        )
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                // 1. Home
                BottomNavItem(
                    title = Screen.Home.title,
                    icon = if (currentRoute == Screen.Home.route) Screen.Home.selectedIcon else Screen.Home.unselectedIcon,
                    isSelected = currentRoute == Screen.Home.route,
                    onClick = {
                        navigateTab(navController, Screen.Home.route, currentRoute)
                    },
                    modifier = Modifier.weight(1f)
                )

                // 2. Folders / Documents
                val isDocsSelected = currentRoute == Screen.Documents.route || currentRoute?.startsWith("documents") == true
                BottomNavItem(
                    title = Screen.Documents.title,
                    icon = if (isDocsSelected) Screen.Documents.selectedIcon else Screen.Documents.unselectedIcon,
                    isSelected = isDocsSelected,
                    onClick = {
                        navigateTab(navController, Screen.Documents.route, currentRoute)
                    },
                    modifier = Modifier.weight(1f)
                )

                // 3. Center Floating Action Button ("+")
                CenterAddFab(
                    onClick = onAddClick,
                    modifier = Modifier.padding(horizontal = 4.dp)
                )

                // 4. Zen AI / Xpeartz
                val isAiSelected = currentRoute == Screen.ZenAi.route
                BottomNavItem(
                    title = Screen.ZenAi.title,
                    icon = if (isAiSelected) Screen.ZenAi.selectedIcon else Screen.ZenAi.unselectedIcon,
                    isSelected = isAiSelected,
                    onClick = {
                        if (onAiClick != null) {
                            onAiClick()
                        } else {
                            navigateTab(navController, Screen.ZenAi.route, currentRoute)
                        }
                    },
                    modifier = Modifier.weight(1f)
                )

                // 5. Settings
                BottomNavItem(
                    title = Screen.Settings.title,
                    icon = if (currentRoute == Screen.Settings.route) Screen.Settings.selectedIcon else Screen.Settings.unselectedIcon,
                    isSelected = currentRoute == Screen.Settings.route,
                    onClick = {
                        navigateTab(navController, Screen.Settings.route, currentRoute)
                    },
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@Composable
private fun BottomNavItem(
    title: String,
    icon: ImageVector,
    isSelected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isDark = ZenvoraTheme.colors.isDark
    val inactiveColor = if (isDark) Color(0xFF94A3B8) else Color(0xFF475569)
    val activeColor = PrimaryAccent

    val targetColor = if (isSelected) activeColor else inactiveColor
    val color by animateColorAsState(targetValue = targetColor, label = "tab_color")
    val iconScale by animateFloatAsState(
        targetValue = if (isSelected) 1.12f else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMediumLow
        ),
        label = "tab_icon_scale"
    )
    val activePillBg by animateColorAsState(
        targetValue = if (isSelected) {
            if (isDark) PrimaryAccent.copy(alpha = 0.18f) else PrimaryAccent.copy(alpha = 0.10f)
        } else Color.Transparent,
        label = "tab_pill_bg"
    )

    Column(
        modifier = modifier
            .clip(RoundedCornerShape(18.dp))
            .background(activePillBg, RoundedCornerShape(18.dp))
            .bouncyClick(scaleDown = 0.90f, onClick = onClick)
            .padding(vertical = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = title,
            tint = color,
            modifier = Modifier
                .size(22.dp)
                .scale(iconScale)
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = title,
            style = MaterialTheme.typography.labelSmall.copy(
                fontSize = 10.5.sp,
                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
            ),
            color = color,
            maxLines = 1
        )
    }
}

@Composable
private fun CenterAddFab(
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val fabGradient = Brush.linearGradient(
        listOf(Color(0xFF2563EB), Color(0xFF1D4ED8))
    )

    Box(
        modifier = modifier
            .size(52.dp)
            .shadow(
                elevation = 10.dp,
                shape = CircleShape,
                ambientColor = Color(0x592563EB),
                spotColor = Color(0x4D1D4ED8)
            )
            .clip(CircleShape)
            .background(fabGradient)
            .bouncyClick(scaleDown = 0.88f, heavyHaptic = true, onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = Icons.Default.Add,
            contentDescription = "Add Document",
            tint = Color.White,
            modifier = Modifier.size(28.dp)
        )
    }
}

private fun navigateTab(navController: NavController, targetRoute: String, currentRoute: String?) {
    val liveRoute = navController.currentBackStackEntry?.destination?.route ?: currentRoute
    val isAlreadyTarget = when {
        targetRoute == Screen.Documents.route -> liveRoute == Screen.Documents.route
        else -> liveRoute == targetRoute
    }
    if (isAlreadyTarget) return

    val hasHomeInBackStack = runCatching {
        navController.getBackStackEntry(Screen.Home.route)
        true
    }.getOrDefault(false)

    navController.navigate(targetRoute) {
        if (targetRoute == Screen.Home.route && hasHomeInBackStack) {
            popUpTo(Screen.Home.route) {
                inclusive = false
                saveState = true
            }
        } else if (hasHomeInBackStack) {
            popUpTo(Screen.Home.route) {
                saveState = true
            }
        } else {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = true
            }
        }
        launchSingleTop = true
        restoreState = true
    }
}
