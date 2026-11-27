package com.zenvora.app.core.designsystem.component

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * Premium glass card surface with translucent fill, soft border,
 * and optional category or accent color highlight.
 */
@Composable
fun ZenvoraGlassCard(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(16.dp),
    backgroundColor: Color = MaterialTheme.colorScheme.surface,
    borderColor: Color = MaterialTheme.colorScheme.outline,
    accentBorderColor: Color? = null,
    accentGlow: Color? = null,
    borderWidth: Dp = 1.dp,
    borderStroke: BorderStroke? = null,
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val finalBorder = borderStroke ?: (accentGlow ?: accentBorderColor)?.let {
        BorderStroke(borderWidth, it.copy(alpha = 0.5f))
    } ?: BorderStroke(borderWidth, borderColor)

    val cardModifier = if (onClick != null) {
        modifier
            .clip(shape)
            .bouncyClick(scaleDown = 0.97f, onClick = onClick)
    } else {
        modifier
    }

    Card(
        modifier = cardModifier,
        shape = shape,
        colors = CardDefaults.cardColors(containerColor = backgroundColor),
        border = finalBorder,
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
    ) {
        content()
    }
}
