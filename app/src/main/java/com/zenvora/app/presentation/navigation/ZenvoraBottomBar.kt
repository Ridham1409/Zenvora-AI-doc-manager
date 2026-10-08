package com.zenvora.app.presentation.navigation

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavController
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.currentBackStackEntryAsState
import com.zenvora.app.core.designsystem.theme.BrandSignatureGradient
import com.zenvora.app.core.designsystem.theme.DarkBorderHighlight
import com.zenvora.app.core.designsystem.theme.DarkSurfaceCard
import com.zenvora.app.core.designsystem.theme.LightBorderTranslucent
import com.zenvora.app.core.designsystem.theme.LightSurfaceCard
import com.zenvora.app.core.designsystem.theme.PrimaryAccent
import com.zenvora.app.core.designsystem.theme.SecondaryAccent
import com.zenvora.app.core.designsystem.theme.TextSecondaryDark
import com.zenvora.app.core.designsystem.theme.TextSecondaryLight

/**
 * Modern Floating Dock Navigation Bar adhering to home_dashboard_refined_v1:
 * Rounded 28dp pill container with Home, Files, Center "+" Quick Scan FAB, Tools, and Settings.
 */
@Composable
fun ZenvoraBottomBar(
    navController: NavController,
    onAddClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val navBackStackEntry = navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry.value?.destination?.route

    // Only display bottom navigation bar on top-level tabs
    val isTopLevelDestination = Screen.bottomNavItems.any {
        currentRoute == it.route || (it == Screen.Documents && currentRoute?.startsWith("documents") == true)
    }
    if (!isTopLevelDestination) return

    val isDark = isSystemInDarkTheme()
    val barShape = RoundedCornerShape(28.dp)

    val surfaceBg = if (isDark) DarkSurfaceCard.copy(alpha = 0.90f) else LightSurfaceCard.copy(alpha = 0.92f)
    val borderColor = if (isDark) DarkBorderHighlight else LightBorderTranslucent

    Box(
        modifier = modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 16.dp, vertical = 8.dp),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .widthIn(max = 500.dp)
                .fillMaxWidth()
                .shadow(
                    elevation = 12.dp,
                    shape = barShape,
                    ambientColor = PrimaryAccent.copy(alpha = 0.18f),
                    spotColor = PrimaryAccent.copy(alpha = 0.12f)
                )
                .clip(barShape)
                .background(surfaceBg)
                .border(width = 1.dp, color = borderColor, shape = barShape)
                .padding(horizontal = 6.dp, vertical = 6.dp)
        ) {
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

                // 2. Files / Documents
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

                // 4. Tools
                BottomNavItem(
                    title = Screen.Tools.title,
                    icon = if (currentRoute == Screen.Tools.route) Screen.Tools.selectedIcon else Screen.Tools.unselectedIcon,
                    isSelected = currentRoute == Screen.Tools.route,
                    onClick = {
                        navigateTab(navController, Screen.Tools.route, currentRoute)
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
    val isDark = isSystemInDarkTheme()
    val inactiveColor = if (isDark) TextSecondaryDark else TextSecondaryLight
    val activeColor = PrimaryAccent

    val targetColor = if (isSelected) activeColor else inactiveColor
    val color by animateColorAsState(targetValue = targetColor, label = "tab_color")

    Column(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = title,
            tint = color,
            modifier = Modifier.size(22.dp)
        )
        Text(
            text = title,
            style = MaterialTheme.typography.labelSmall.copy(
                fontSize = 11.sp,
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

    Box(
        modifier = modifier
            .scale(scale)
            .size(54.dp)
            .shadow(
                elevation = 8.dp,
                shape = CircleShape,
                ambientColor = PrimaryAccent.copy(alpha = 0.35f),
                spotColor = SecondaryAccent.copy(alpha = 0.35f)
            )
            .clip(CircleShape)
            .background(BrandSignatureGradient)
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
