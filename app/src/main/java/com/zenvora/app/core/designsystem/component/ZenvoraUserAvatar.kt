package com.zenvora.app.core.designsystem.component

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage

/**
 * Universal dynamic user avatar with Google-style deterministic color hashing.
 *
 * Guarantees:
 * 1. Zero Blank / White Circles: Never renders an empty white background for new or guest users.
 * 2. Deterministic Vibrant Palette: Same initial always maps to the same vibrant Material color.
 * 3. Graceful Network Fallback: Instantly renders the dynamic letter if the network image is null or fails to load.
 */
@Composable
fun ZenvoraUserAvatar(
    photoUrl: String?,
    displayName: String?,
    email: String?,
    modifier: Modifier = Modifier,
    size: Dp = 36.dp,
    shape: Shape = CircleShape,
    showOnlineDot: Boolean = false
) {
    val initial = remember(displayName, email) {
        val candidate = displayName?.firstOrNull { it.isLetter() }
            ?: email?.substringBefore('@')?.firstOrNull { it.isLetter() }
            ?: 'Z'
        candidate.uppercaseChar()
    }

    val (bgGradient, initialColor) = remember(initial) {
        when (initial) {
            'A', 'I', 'Q', 'Y' -> Pair(
                listOf(Color(0xFF6366F1), Color(0xFF4338CA)), // Indigo
                Color.White
            )
            'B', 'J', 'R', 'Z' -> Pair(
                listOf(Color(0xFF14B8A6), Color(0xFF0F766E)), // Teal
                Color.White
            )
            'C', 'K', 'S' -> Pair(
                listOf(Color(0xFF38BDF8), Color(0xFF0284C7)), // Cerulean
                Color.White
            )
            'D', 'L', 'T' -> Pair(
                listOf(Color(0xFFFBBF24), Color(0xFFD97706)), // Amber
                Color.White
            )
            'E', 'M', 'U' -> Pair(
                listOf(Color(0xFFFB7185), Color(0xFFE11D48)), // Rose
                Color.White
            )
            'F', 'N', 'V' -> Pair(
                listOf(Color(0xFFA855F7), Color(0xFF7E22CE)), // Purple
                Color.White
            )
            'G', 'O', 'W' -> Pair(
                listOf(Color(0xFF34D399), Color(0xFF059669)), // Emerald
                Color.White
            )
            'H', 'P', 'X' -> Pair(
                listOf(Color(0xFFFB923C), Color(0xFFC2410C)), // Orange
                Color.White
            )
            else -> Pair(
                listOf(Color(0xFF4F46E5), Color(0xFF3730A3)),
                Color.White
            )
        }
    }

    var isImageError by remember(photoUrl) { mutableStateOf(false) }

    Box(
        modifier = modifier.size(size),
        contentAlignment = Alignment.Center
    ) {
        // Base Avatar Container with Google-style dynamic gradient
        Box(
            modifier = Modifier
                .fillMaxSize()
                .clip(shape)
                .background(Brush.linearGradient(bgGradient)),
            contentAlignment = Alignment.Center
        ) {
            if (!photoUrl.isNullOrBlank() && !isImageError) {
                AsyncImage(
                    model = photoUrl,
                    contentDescription = displayName ?: "Profile Photo",
                    modifier = Modifier
                        .fillMaxSize()
                        .clip(shape),
                    contentScale = ContentScale.Crop,
                    onError = { isImageError = true }
                )
            } else {
                val fontSizeSp = with(LocalDensity.current) { (size * 0.44f).toSp() }
                Text(
                    text = initial.toString(),
                    fontSize = fontSizeSp,
                    fontWeight = FontWeight.Bold,
                    color = initialColor
                )
            }
        }

        if (showOnlineDot) {
            val dotSize = (size * 0.32f).coerceIn(8.dp, 14.dp)
            Box(
                modifier = Modifier
                    .size(dotSize)
                    .align(Alignment.BottomEnd)
                    .clip(CircleShape)
                    .background(Color(0xFF22C55E))
                    .border(1.5.dp, Color.White, CircleShape)
            )
        }
    }
}
