package com.zenvora.app.presentation.ai

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.zenvora.app.core.designsystem.theme.PrimaryAccent
import com.zenvora.app.core.designsystem.theme.SecondaryAccent

/**
 * Genuinely Circular Zen AI Floating Action Button.
 * Features:
 * - Equal width & height circular geometry (56dp x 56dp).
 * - Subtle, thin (1.25dp) animated ring rotating smoothly around the perimeter.
 * - Hardware-accelerated graphicsLayer rotation to prevent recomposition overhead.
 * - Restrained Zenvora AI-inspired gradient colors.
 * - Accessibility support with Role.Button semantics.
 */
@Composable
fun ZenAiFloatingButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    // Continuous, gentle ring rotation (6000ms loop for restrained elegance)
    val infiniteTransition = rememberInfiniteTransition(label = "zen_ai_ring_rotation")
    val ringRotation by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 6000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "ring_rotation"
    )

    // Outer container: 56dp x 56dp equal dimensions
    Box(
        modifier = modifier
            .size(56.dp)
            .semantics {
                role = Role.Button
                contentDescription = "Open Zen AI Document Assistant"
            },
        contentAlignment = Alignment.Center
    ) {
        // 1. Subtle, Thin Rotating Animated Outer Ring (1.25dp stroke)
        Box(
            modifier = Modifier
                .size(56.dp)
                .graphicsLayer {
                    rotationZ = ringRotation
                }
                .drawWithCache {
                    val ringBrush = Brush.sweepGradient(
                        colors = listOf(
                            PrimaryAccent.copy(alpha = 0.85f),
                            SecondaryAccent.copy(alpha = 0.65f),
                            Color.Transparent,
                            PrimaryAccent.copy(alpha = 0.35f),
                            PrimaryAccent.copy(alpha = 0.85f)
                        )
                    )
                    val strokeWidthPx = 1.25.dp.toPx()
                    onDrawBehind {
                        drawCircle(
                            brush = ringBrush,
                            radius = (size.minDimension / 2f) - (strokeWidthPx / 2f),
                            style = Stroke(width = strokeWidthPx)
                        )
                    }
                }
        )

        // 2. Inner Circular Tactile Button (46dp circle)
        Box(
            modifier = Modifier
                .size(46.dp)
                .shadow(
                    elevation = 6.dp,
                    shape = CircleShape,
                    spotColor = PrimaryAccent.copy(alpha = 0.40f),
                    ambientColor = PrimaryAccent.copy(alpha = 0.20f)
                )
                .clip(CircleShape)
                .background(
                    Brush.linearGradient(
                        colors = listOf(
                            PrimaryAccent,
                            SecondaryAccent
                        )
                    )
                )
                .clickable(
                    role = Role.Button,
                    onClick = onClick
                )
                .padding(11.dp),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Default.AutoAwesome,
                contentDescription = null, // Handled by parent container semantics
                tint = Color.White,
                modifier = Modifier.size(22.dp)
            )
        }
    }
}
