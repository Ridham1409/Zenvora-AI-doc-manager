package com.zenvora.app.core.designsystem.component

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.rotate
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

data class ConfettiParticle(
    val startX: Float,
    val startY: Float,
    val angle: Double,
    val speed: Float,
    val color: Color,
    val size: Float,
    val rotationSpeed: Float,
    val isCircle: Boolean
)

@Composable
fun ConfettiCelebration(
    isActive: Boolean,
    onFinished: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    if (!isActive) return

    val progress = remember { Animatable(0f) }

    val colors = listOf(
        Color(0xFF2D5FD8), // Royal Blue
        Color(0xFF4FC3F0), // Sky Cyan
        Color(0xFF10B981), // Emerald
        Color(0xFFF59E0B), // Amber
        Color(0xFFEF4444), // Coral
        Color(0xFF8B5CF6), // Purple
        Color(0xFFEC4899)  // Pink
    )

    val particles = remember {
        List(85) {
            val angle = Random.nextDouble(0.0, Math.PI * 2)
            val speed = Random.nextFloat() * 450f + 250f
            ConfettiParticle(
                startX = 0.5f,
                startY = 0.35f,
                angle = angle,
                speed = speed,
                color = colors[Random.nextInt(colors.size)],
                size = Random.nextFloat() * 10f + 6f,
                rotationSpeed = Random.nextFloat() * 720f - 360f,
                isCircle = Random.nextBoolean()
            )
        }
    }

    LaunchedEffect(isActive) {
        progress.snapTo(0f)
        progress.animateTo(
            targetValue = 1f,
            animationSpec = tween(durationMillis = 2200, easing = LinearEasing)
        )
        onFinished()
    }

    Canvas(modifier = modifier.fillMaxSize()) {
        val w = size.width
        val h = size.height
        val t = progress.value
        val alpha = (1f - (t * 0.85f)).coerceIn(0f, 1f)

        particles.forEach { p ->
            val distance = p.speed * t
            // Gravity pulls down as time advances
            val gravity = 350f * t * t
            val currentX = (p.startX * w) + (cos(p.angle) * distance).toFloat()
            val currentY = (p.startY * h) + (sin(p.angle) * distance).toFloat() + gravity

            val currentRotation = p.rotationSpeed * t

            rotate(degrees = currentRotation, pivot = Offset(currentX, currentY)) {
                if (p.isCircle) {
                    drawCircle(
                        color = p.color.copy(alpha = alpha),
                        radius = p.size / 2,
                        center = Offset(currentX, currentY)
                    )
                } else {
                    drawRect(
                        color = p.color.copy(alpha = alpha),
                        topLeft = Offset(currentX - p.size / 2, currentY - p.size / 4),
                        size = Size(p.size, p.size / 2)
                    )
                }
            }
        }
    }
}
