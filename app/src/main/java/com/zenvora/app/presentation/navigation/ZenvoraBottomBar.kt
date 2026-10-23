package com.zenvora.app.presentation.navigation

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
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
    modifier: Modifier = Modifier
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

    // High-density Frosted Glass Body: Rich visionOS frosted glass with optical density preventing text bleed-through
    val glassBrush = if (isDark) {
        Brush.verticalGradient(
            colors = listOf(
                Color(0xF5162238), // ~96% opaque deep smoked obsidian
                Color(0xEE0E1729)  // ~93% opaque deep navy
            )
        )
    } else {
        Brush.verticalGradient(
            colors = listOf(
                Color(0xF8FFFFFF), // ~97% opaque crystalline white
                Color(0xEEF1F5F9)  // ~93% opaque frosty soft periwinkle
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
                        navigateTab(navController, Screen.ZenAi.route, currentRoute)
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

    Column(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 5.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = title,
            tint = color,
            modifier = Modifier.size(22.dp)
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
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isPressed) 0.92f else 1f,
        animationSpec = tween(durationMillis = 100),
        label = "fab_scale"
    )

    val fabGradient = Brush.linearGradient(
        listOf(Color(0xFF2563EB), Color(0xFF1D4ED8))
    )

    Box(
        modifier = modifier
            .scale(scale)
            .size(52.dp)
            .shadow(
                elevation = 10.dp,
                shape = CircleShape,
                ambientColor = Color(0x592563EB),
                spotColor = Color(0x4D1D4ED8)
            )
            .clip(CircleShape)
            .background(fabGradient)
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = onClick
            ),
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
    if (currentRoute != targetRoute) {
        navController.navigate(targetRoute) {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }
}
