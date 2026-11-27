package com.zenvora.app.core.designsystem.component

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SwitchColors
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.zenvora.app.core.designsystem.theme.BrandSignatureGradient
import com.zenvora.app.core.designsystem.theme.PrimaryAccent
import com.zenvora.app.core.designsystem.theme.SecondaryAccent
import com.zenvora.app.core.designsystem.theme.ShapeButton

/**
 * Primary Brand Action Button featuring linear gradient (#2D5FD8 -> #4FC3F0),
 * 16dp curvature, and elastic bouncy spring physics + haptic feedback.
 */
@Composable
fun ZenvoraGradientButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    loading: Boolean = false,
    leadingIcon: ImageVector? = null,
    trailingIcon: ImageVector? = null,
    height: Dp = 52.dp,
    shape: RoundedCornerShape = ShapeButton,
    gradient: Brush = BrandSignatureGradient
) {
    val elevation = if (enabled && !loading) 6.dp else 0.dp

    Box(
        modifier = modifier
            .shadow(
                elevation = elevation,
                shape = shape,
                ambientColor = PrimaryAccent.copy(alpha = 0.25f),
                spotColor = SecondaryAccent.copy(alpha = 0.25f)
            )
            .clip(shape)
            .then(
                if (enabled && !loading) {
                    Modifier.background(gradient)
                } else {
                    Modifier.background(MaterialTheme.colorScheme.surfaceVariant)
                }
            )
            .bouncyClick(
                scaleDown = 0.92f,
                heavyHaptic = true,
                enabled = enabled && !loading,
                onClick = onClick
            )
            .defaultMinSize(minHeight = height)
            .padding(horizontal = 24.dp),
        contentAlignment = Alignment.Center
    ) {
        if (loading) {
            CircularProgressIndicator(
                modifier = Modifier.size(22.dp),
                color = Color.White,
                strokeWidth = 2.5.dp
            )
        } else {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center
            ) {
                if (leadingIcon != null) {
                    Icon(
                        imageVector = leadingIcon,
                        contentDescription = null,
                        tint = if (enabled) Color.White else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f),
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                }

                Text(
                    text = text,
                    style = MaterialTheme.typography.labelLarge.copy(
                        fontSize = 15.sp,
                        fontWeight = FontWeight.SemiBold
                    ),
                    color = if (enabled) Color.White else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f),
                    maxLines = 1
                )

                if (trailingIcon != null) {
                    Spacer(modifier = Modifier.width(8.dp))
                    Icon(
                        imageVector = trailingIcon,
                        contentDescription = null,
                        tint = if (enabled) Color.White else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f),
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }
    }
}

/**
 * Apple Liquid Frosted Glass Action Button:
 * Transparent fluid body with specular highlight and bouncy physics.
 */
@Composable
fun ZenvoraGlassButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    leadingIcon: ImageVector? = null,
    trailingIcon: ImageVector? = null,
    height: Dp = 48.dp,
    shape: RoundedCornerShape = ShapeButton
) {
    val colors = com.zenvora.app.core.designsystem.theme.ZenvoraTheme.colors
    val isDark = colors.isDark

    val bodyBrush = if (isDark) {
        Brush.verticalGradient(
            listOf(
                Color(0x523B82F6),
                Color(0x331E40AF)
            )
        )
    } else {
        Brush.verticalGradient(
            listOf(
                Color(0x99FFFFFF),
                Color(0x59EFF6FF)
            )
        )
    }

    val borderBrush = if (isDark) {
        Brush.verticalGradient(
            listOf(
                Color(0x70FFFFFF),
                Color(0x2893C5FD)
            )
        )
    } else {
        Brush.verticalGradient(
            listOf(
                Color(0xF0FFFFFF),
                Color(0x6694A3B8)
            )
        )
    }

    val contentColor = if (isDark) Color.White else PrimaryAccent

    Box(
        modifier = modifier
            .shadow(
                elevation = if (isDark) 4.dp else 6.dp,
                shape = shape,
                ambientColor = if (isDark) Color.Black.copy(alpha = 0.4f) else Color(0x201E40AF),
                spotColor = if (isDark) Color.Black.copy(alpha = 0.5f) else Color(0x140F172A)
            )
            .clip(shape)
            .background(bodyBrush)
            .border(width = 1.dp, brush = borderBrush, shape = shape)
            .bouncyClick(
                scaleDown = 0.92f,
                heavyHaptic = false,
                enabled = enabled,
                onClick = onClick
            )
            .defaultMinSize(minHeight = height)
            .padding(horizontal = 20.dp),
        contentAlignment = Alignment.Center
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            if (leadingIcon != null) {
                Icon(
                    imageVector = leadingIcon,
                    contentDescription = null,
                    tint = contentColor,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
            }

            Text(
                text = text,
                style = MaterialTheme.typography.labelLarge.copy(
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold
                ),
                color = contentColor,
                maxLines = 1
            )

            if (trailingIcon != null) {
                Spacer(modifier = Modifier.width(8.dp))
                Icon(
                    imageVector = trailingIcon,
                    contentDescription = null,
                    tint = contentColor,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}

/**
 * High-contrast Apple-inspired Switch colors ensuring the OFF thumb & track stay clearly visible in Light & Dark themes.
 */
@Composable
fun zenvoraSwitchColors(): SwitchColors {
    val isDark = com.zenvora.app.core.designsystem.theme.ZenvoraTheme.colors.isDark
    return SwitchDefaults.colors(
        checkedThumbColor = Color.White,
        checkedTrackColor = PrimaryAccent,
        checkedBorderColor = Color.Transparent,
        uncheckedThumbColor = if (isDark) Color(0xFFF1F5F9) else Color.White,
        uncheckedTrackColor = if (isDark) Color(0xFF334155) else Color(0xFFCBD5E1),
        uncheckedBorderColor = if (isDark) Color(0xFF64748B) else Color(0xFF94A3B8),
        disabledCheckedThumbColor = Color.White.copy(alpha = 0.7f),
        disabledCheckedTrackColor = PrimaryAccent.copy(alpha = 0.35f),
        disabledUncheckedThumbColor = if (isDark) Color(0xFF94A3B8) else Color(0xFFF8FAFC),
        disabledUncheckedTrackColor = if (isDark) Color(0xFF1E293B) else Color(0xFFE2E8F0),
        disabledUncheckedBorderColor = if (isDark) Color(0xFF334155) else Color(0xFFCBD5E1)
    )
}

/**
 * Secondary Tonal Button with bouncy spring physics.
 */
@Composable
fun ZenvoraSecondaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    leadingIcon: ImageVector? = null,
    trailingIcon: ImageVector? = null,
    height: Dp = 48.dp,
    shape: RoundedCornerShape = ShapeButton
) {
    val colors = com.zenvora.app.core.designsystem.theme.ZenvoraTheme.colors
    val bgColor = if (colors.isDark) {
        colors.primary.copy(alpha = 0.16f)
    } else {
        colors.primary.copy(alpha = 0.08f)
    }

    val contentColor = if (colors.isDark) colors.secondary else colors.primary

    Box(
        modifier = modifier
            .clip(shape)
            .background(if (enabled) bgColor else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))
            .bouncyClick(
                scaleDown = 0.92f,
                heavyHaptic = false,
                enabled = enabled,
                onClick = onClick
            )
            .defaultMinSize(minHeight = height)
            .padding(horizontal = 20.dp),
        contentAlignment = Alignment.Center
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            if (leadingIcon != null) {
                Icon(
                    imageVector = leadingIcon,
                    contentDescription = null,
                    tint = if (enabled) contentColor else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f),
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
            }

            Text(
                text = text,
                style = MaterialTheme.typography.labelLarge.copy(
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold
                ),
                color = if (enabled) contentColor else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f),
                maxLines = 1
            )

            if (trailingIcon != null) {
                Spacer(modifier = Modifier.width(8.dp))
                Icon(
                    imageVector = trailingIcon,
                    contentDescription = null,
                    tint = if (enabled) contentColor else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f),
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}

/**
 * Destructive Action Button with bouncy spring physics.
 */
@Composable
fun ZenvoraDestructiveButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    leadingIcon: ImageVector? = null,
    height: Dp = 48.dp,
    shape: RoundedCornerShape = ShapeButton
) {
    val redColor = Color(0xFFEF4444)
    val bgColor = redColor.copy(alpha = 0.10f)

    Box(
        modifier = modifier
            .clip(shape)
            .background(if (enabled) bgColor else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))
            .bouncyClick(
                scaleDown = 0.92f,
                heavyHaptic = true,
                enabled = enabled,
                onClick = onClick
            )
            .defaultMinSize(minHeight = height)
            .padding(horizontal = 20.dp),
        contentAlignment = Alignment.Center
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            if (leadingIcon != null) {
                Icon(
                    imageVector = leadingIcon,
                    contentDescription = null,
                    tint = redColor,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
            }

            Text(
                text = text,
                style = MaterialTheme.typography.labelLarge.copy(
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold
                ),
                color = redColor,
                maxLines = 1
            )
        }
    }
}
