package com.zenvora.app.presentation.auth.onboarding

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.Badge
import androidx.compose.material.icons.filled.BusinessCenter
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Cloud
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.DocumentScanner
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Smartphone
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material.icons.filled.WorkspacePremium
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.zenvora.app.R
import com.zenvora.app.core.designsystem.component.ZenvoraBrandLogo
import com.zenvora.app.core.designsystem.component.ZenvoraLogoVariant
import com.zenvora.app.core.designsystem.theme.PrimaryAccent
import com.zenvora.app.core.designsystem.theme.SecondaryAccent
import com.zenvora.app.core.designsystem.theme.ZenvoraTheme
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

/**
 * Zenvora 4-Screen Production Onboarding Flow.
 * Faithfully reproduces the 4 supplied HTML/CSS reference designs:
 * 1. "Private by design" (Shield, local-only document, badges)
 * 2. "Find documents with AI" (Neural OCR, live scan line, typewriter search, match cards)
 * 3. "Works without internet" (Cloud crossed out, ready tools, offline badges)
 * 4. "Organized automatically" (Neural categorization hub, trajectories, 5 destination folders)
 */
@Composable
fun OnboardingScreen(
    onFinishOnboarding: () -> Unit,
    modifier: Modifier = Modifier
) {
    val pagerState = rememberPagerState(pageCount = { 4 })
    val coroutineScope = rememberCoroutineScope()
    val colors = ZenvoraTheme.colors
    val isDark = colors.isDark

    val bgGradient = if (isDark) {
        Brush.verticalGradient(
            colors = listOf(
                Color(0xFF0F172A),
                Color(0xFF131D36),
                Color(0xFF0A0F1D)
            )
        )
    } else {
        Brush.verticalGradient(
            colors = listOf(
                Color(0xFFF6F8FC),
                Color(0xFFEDF2FA),
                Color(0xFFF6F8FC)
            )
        )
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(bgGradient)
    ) {
        // Ambient background glow orbs
        Canvas(modifier = Modifier.fillMaxSize()) {
            val cyanGlow = Color(0xFF4FC3F0).copy(alpha = if (isDark) 0.12f else 0.18f)
            val blueGlow = Color(0xFF2D5FD8).copy(alpha = if (isDark) 0.14f else 0.15f)

            drawCircle(
                color = cyanGlow,
                radius = 160.dp.toPx(),
                center = Offset(size.width * 0.15f, size.height * 0.12f)
            )
            drawCircle(
                color = blueGlow,
                radius = 180.dp.toPx(),
                center = Offset(size.width * 0.9f, size.height * 0.45f)
            )
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 20.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            // Header: Zenvora Logo + Skip Action
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 8.dp, bottom = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                ZenvoraBrandLogo(
                    variant = ZenvoraLogoVariant.HORIZONTAL,
                    modifier = Modifier
                        .height(34.dp)
                        .width(125.dp),
                    contentDescription = "Zenvora"
                )

                TextButton(
                    onClick = onFinishOnboarding,
                    shape = RoundedCornerShape(50)
                ) {
                    Text(
                        text = "Skip",
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = if (isDark) Color(0xFF94A3B8) else Color(0xFF64708A)
                    )
                }
            }

            // Horizontal Pager for 4 Screens
            HorizontalPager(
                state = pagerState,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
            ) { page ->
                when (page) {
                    0 -> OnboardingScreenOne()
                    1 -> OnboardingScreenTwo()
                    2 -> OnboardingScreenThree()
                    3 -> OnboardingScreenFour()
                }
            }

            // Bottom Flow Controls: 4-Dot Pager & Primary CTA Button
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 12.dp, top = 4.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // 4-Dot Pager Indicator
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    repeat(4) { index ->
                        val isSelected = pagerState.currentPage == index
                        Box(
                            modifier = Modifier
                                .height(8.dp)
                                .width(if (isSelected) 32.dp else 8.dp)
                                .clip(RoundedCornerShape(50))
                                .background(
                                    if (isSelected) {
                                        Brush.horizontalGradient(
                                            listOf(Color(0xFF2D5FD8), Color(0xFF4FC3F0))
                                        )
                                    } else {
                                        Brush.horizontalGradient(
                                            if (isDark) listOf(Color(0xFF334155), Color(0xFF334155))
                                            else listOf(Color(0xFFCBD5E1), Color(0xFFCBD5E1))
                                        )
                                    }
                                )
                        )
                    }
                }

                // CTA Button (Next → or Get Started)
                val isLastPage = pagerState.currentPage == 3
                Button(
                    onClick = {
                        if (isLastPage) {
                            onFinishOnboarding()
                        } else {
                            coroutineScope.launch {
                                pagerState.animateScrollToPage(pagerState.currentPage + 1)
                            }
                        }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(54.dp)
                        .shadow(
                            elevation = 10.dp,
                            shape = RoundedCornerShape(18.dp),
                            spotColor = Color(0xFF2D5FD8).copy(alpha = 0.35f)
                        ),
                    shape = RoundedCornerShape(18.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = Color.Transparent)
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.horizontalGradient(
                                    listOf(Color(0xFF2D5FD8), Color(0xFF4FC3F0))
                                ),
                                shape = RoundedCornerShape(18.dp)
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center
                        ) {
                            Text(
                                text = if (isLastPage) "Get Started" else "Next",
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color.White
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

// =========================================================================================
// SCREEN 1: "Private by design"
// =========================================================================================
@Composable
private fun OnboardingScreenOne() {
    val infiniteTransition = rememberInfiniteTransition(label = "screen1_anim")
    val shieldScale by infiniteTransition.animateFloat(
        initialValue = 1f,
        targetValue = 1.05f,
        animationSpec = infiniteRepeatable(
            animation = tween(2800, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "shield_scale"
    )
    val docFloat by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = -6f,
        animationSpec = infiniteRepeatable(
            animation = tween(2200, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "doc_float"
    )

    val isDark = ZenvoraTheme.colors.isDark

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        // Main Visual Container
        Box(
            modifier = Modifier
                .fillMaxWidth(0.92f)
                .height(310.dp)
                .clip(RoundedCornerShape(28.dp))
                .background(
                    if (isDark) Color(0xFF1E293B).copy(alpha = 0.55f)
                    else Color.White.copy(alpha = 0.65f)
                )
                .border(
                    width = 1.dp,
                    color = if (isDark) Color(0xFF334155).copy(alpha = 0.6f)
                    else Color.White.copy(alpha = 0.8f),
                    shape = RoundedCornerShape(28.dp)
                ),
            contentAlignment = Alignment.Center
        ) {
            // Ambient Radial Center Glow
            Canvas(modifier = Modifier.size(200.dp)) {
                drawCircle(
                    brush = Brush.radialGradient(
                        listOf(
                            Color(0xFF4FC3F0).copy(alpha = 0.25f),
                            Color(0xFF2D5FD8).copy(alpha = 0.15f),
                            Color.Transparent
                        )
                    )
                )
            }

            // 3D Frosted Glass Shield Vector
            Box(
                modifier = Modifier
                    .size(190.dp)
                    .scale(shieldScale),
                contentAlignment = Alignment.Center
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val w = size.width
                    val h = size.height
                    val path = Path().apply {
                        moveTo(w * 0.5f, h * 0.04f)
                        lineTo(w * 0.12f, h * 0.2f)
                        lineTo(w * 0.12f, h * 0.52f)
                        cubicTo(w * 0.12f, h * 0.78f, w * 0.28f, h * 0.94f, w * 0.5f, h * 0.98f)
                        cubicTo(w * 0.72f, h * 0.94f, w * 0.88f, h * 0.78f, w * 0.88f, h * 0.52f)
                        lineTo(w * 0.88f, h * 0.2f)
                        close()
                    }

                    drawPath(
                        path = path,
                        brush = Brush.verticalGradient(
                            listOf(
                                Color.White.copy(alpha = 0.85f),
                                Color(0xFFBAE6FD).copy(alpha = 0.45f)
                            )
                        )
                    )
                    drawPath(
                        path = path,
                        brush = Brush.linearGradient(
                            listOf(Color(0xFF4FC3F0), Color(0xFF2D5FD8))
                        ),
                        style = Stroke(width = 3.dp.toPx())
                    )
                }

                // Minimalist Floating Document Inside Shield
                Box(
                    modifier = Modifier
                        .offset(y = docFloat.dp)
                        .size(width = 96.dp, height = 114.dp)
                        .shadow(10.dp, RoundedCornerShape(16.dp))
                        .clip(RoundedCornerShape(16.dp))
                        .background(Color.White)
                        .border(1.dp, Color(0xFFE2E8F0), RoundedCornerShape(16.dp))
                        .padding(10.dp),
                    contentAlignment = Alignment.TopStart
                ) {
                    Column(
                        modifier = Modifier.fillMaxSize(),
                        verticalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(26.dp)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(Color(0xFFDBEAFE)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Lock,
                                    contentDescription = null,
                                    tint = Color(0xFF2D5FD8),
                                    modifier = Modifier.size(15.dp)
                                )
                            }
                            Box(
                                modifier = Modifier
                                    .size(8.dp)
                                    .clip(CircleShape)
                                    .background(Color(0xFF10B981))
                            )
                        }

                        Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth(0.85f)
                                    .height(4.dp)
                                    .clip(RoundedCornerShape(2.dp))
                                    .background(Color(0xFF2D5FD8).copy(alpha = 0.4f))
                            )
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(4.dp)
                                    .clip(RoundedCornerShape(2.dp))
                                    .background(Color(0xFFCBD5E1))
                            )
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth(0.6f)
                                    .height(4.dp)
                                    .clip(RoundedCornerShape(2.dp))
                                    .background(Color(0xFFE2E8F0))
                            )
                        }
                    }
                }
            }

            // Top-Left Badge: "On your phone"
            Box(
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .offset(x = 12.dp, y = 20.dp)
                    .shadow(6.dp, RoundedCornerShape(50))
                    .clip(RoundedCornerShape(50))
                    .background(Color.White)
                    .border(1.dp, Color(0xFF2D5FD8).copy(alpha = 0.2f), RoundedCornerShape(50))
                    .padding(horizontal = 10.dp, vertical = 6.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Smartphone,
                        contentDescription = null,
                        tint = Color(0xFF2D5FD8),
                        modifier = Modifier.size(13.dp)
                    )
                    Text(
                        text = "On your phone",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF1E293B)
                    )
                    Box(
                        modifier = Modifier
                            .size(5.dp)
                            .clip(CircleShape)
                            .background(Color(0xFF2D5FD8))
                    )
                }
            }

            // Bottom-Right Badge: "No upload"
            Box(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .offset(x = (-12).dp, y = (-20).dp)
                    .shadow(6.dp, RoundedCornerShape(50))
                    .clip(RoundedCornerShape(50))
                    .background(Color.White)
                    .border(1.dp, Color(0xFF10B981).copy(alpha = 0.25f), RoundedCornerShape(50))
                    .padding(horizontal = 10.dp, vertical = 6.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(14.dp)
                            .clip(CircleShape)
                            .background(Color(0xFF10B981).copy(alpha = 0.15f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Check,
                            contentDescription = null,
                            tint = Color(0xFF10B981),
                            modifier = Modifier.size(10.dp)
                        )
                    }
                    Text(
                        text = "No upload",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF1E293B)
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(28.dp))

        // Typography Section
        Text(
            text = "Private by design",
            fontSize = 24.sp,
            fontWeight = FontWeight.ExtraBold,
            color = if (isDark) Color.White else Color(0xFF1B2540),
            textAlign = TextAlign.Center
        )

        Spacer(modifier = Modifier.height(8.dp))

        Text(
            text = "Every file is saved and processed locally on this device. Nothing leaves your phone.",
            fontSize = 14.sp,
            fontWeight = FontWeight.Medium,
            color = if (isDark) Color(0xFF94A3B8) else Color(0xFF64708A),
            textAlign = TextAlign.Center,
            lineHeight = 21.sp,
            modifier = Modifier.fillMaxWidth(0.85f)
        )
    }
}

// =========================================================================================
// SCREEN 2: "Find documents with AI"
// =========================================================================================
@Composable
private fun OnboardingScreenTwo() {
    val isDark = ZenvoraTheme.colors.isDark

    val infiniteTransition = rememberInfiniteTransition(label = "screen2_anim")
    val laserProgress by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(3200, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "laser_sweep"
    )

    // Typewriter state for search simulation
    val queryText = "driving licence"
    var typedCharCount by remember { mutableIntStateOf(0) }
    LaunchedEffect(Unit) {
        while (true) {
            typedCharCount = 0
            delay(400)
            for (i in 1..queryText.length) {
                typedCharCount = i
                delay(120)
            }
            delay(1500)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        // Main Search Preview Card
        Box(
            modifier = Modifier
                .fillMaxWidth(0.92f)
                .height(310.dp)
                .clip(RoundedCornerShape(28.dp))
                .background(
                    if (isDark) Color(0xFF1E293B).copy(alpha = 0.65f)
                    else Color.White.copy(alpha = 0.85f)
                )
                .border(
                    width = 1.dp,
                    color = if (isDark) Color(0xFF334155).copy(alpha = 0.6f)
                    else Color(0xFFE2E8F0),
                    shape = RoundedCornerShape(28.dp)
                )
                .padding(14.dp),
            contentAlignment = Alignment.TopCenter
        ) {
            Column(
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                // Search Input Simulation
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(if (isDark) Color(0xFF0F172A) else Color(0xFFEAEDFF).copy(alpha = 0.7f))
                        .border(
                            1.dp,
                            Color(0xFF2D5FD8).copy(alpha = 0.2f),
                            RoundedCornerShape(16.dp)
                        )
                        .padding(horizontal = 12.dp, vertical = 9.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Search,
                                contentDescription = null,
                                tint = Color(0xFF0045BC),
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = queryText.take(typedCharCount),
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = if (isDark) Color.White else Color(0xFF101A35)
                            )
                        }

                        // Neural pill
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(50))
                                .background(Color(0xFF2D5FD8).copy(alpha = 0.12f))
                                .padding(horizontal = 8.dp, vertical = 3.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(6.dp)
                                        .clip(CircleShape)
                                        .background(Color(0xFF0045BC))
                                )
                                Text(
                                    text = "Neural",
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color(0xFF0045BC)
                                )
                            }
                        }
                    }
                }

                // Category Filter Pills
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .background(Color(0xFFDBE1FF))
                            .padding(horizontal = 10.dp, vertical = 4.dp)
                    ) {
                        Text(
                            text = "All records",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFF0045BC)
                        )
                    }
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .background(if (isDark) Color(0xFF334155) else Color(0xFFF1F5F9))
                            .padding(horizontal = 10.dp, vertical = 4.dp)
                    ) {
                        Text(
                            text = "PDFs (12)",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Medium,
                            color = if (isDark) Color(0xFFCBD5E1) else Color(0xFF64748B)
                        )
                    }
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .background(if (isDark) Color(0xFF334155) else Color(0xFFF1F5F9))
                            .padding(horizontal = 10.dp, vertical = 4.dp)
                    ) {
                        Text(
                            text = "ID Badges (4)",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Medium,
                            color = if (isDark) Color(0xFFCBD5E1) else Color(0xFF64748B)
                        )
                    }
                }

                // Two Matched Search Result Cards
                Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
                    // Result 1: Driving License
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(if (isDark) Color(0xFF1E293B) else Color.White)
                            .border(1.dp, Color(0xFF2D5FD8).copy(alpha = 0.35f), RoundedCornerShape(14.dp))
                            .padding(9.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(34.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(Color(0xFF2D5FD8).copy(alpha = 0.12f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = "DL",
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = Color(0xFF0045BC)
                                    )
                                }
                                Column {
                                    Text(
                                        text = "Driving_License.pdf",
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = if (isDark) Color.White else Color(0xFF101A35)
                                    )
                                    Text(
                                        text = "Identity · Verified Card · 142 KB",
                                        fontSize = 10.sp,
                                        color = if (isDark) Color(0xFF94A3B8) else Color(0xFF64748B)
                                    )
                                }
                            }
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(50))
                                    .background(Color(0xFF6FFBBE).copy(alpha = 0.3f))
                                    .padding(horizontal = 7.dp, vertical = 2.dp)
                            ) {
                                Text(
                                    text = "Exact match",
                                    fontSize = 9.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color(0xFF005C3E)
                                )
                            }
                        }
                    }

                    // Result 2: Vehicle RC
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(if (isDark) Color(0xFF1E293B).copy(alpha = 0.7f) else Color.White.copy(alpha = 0.85f))
                            .border(1.dp, Color(0xFFE2E8F0), RoundedCornerShape(14.dp))
                            .padding(9.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(34.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(if (isDark) Color(0xFF334155) else Color(0xFFF1F5F9)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = "RC",
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = if (isDark) Color(0xFFCBD5E1) else Color(0xFF64748B)
                                    )
                                }
                                Column {
                                    Text(
                                        text = "Vehicle_RC_Renewal.jpg",
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = if (isDark) Color.White else Color(0xFF101A35)
                                    )
                                    Text(
                                        text = "Registry OCR query · 88 KB",
                                        fontSize = 10.sp,
                                        color = if (isDark) Color(0xFF94A3B8) else Color(0xFF64748B)
                                    )
                                }
                            }
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(50))
                                    .background(Color(0xFFBEE9FF).copy(alpha = 0.5f))
                                    .padding(horizontal = 7.dp, vertical = 2.dp)
                            ) {
                                Text(
                                    text = "OCR match",
                                    fontSize = 9.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color(0xFF006684)
                                )
                            }
                        }
                    }
                }

                // Processing Benchmark Footer
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .background(Color(0xFF2D5FD8).copy(alpha = 0.08f))
                        .padding(vertical = 5.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "⚡ Processed locally in 18ms",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF0045BC)
                    )
                }
            }

            // Scanning Laser Line Overlay
            Canvas(modifier = Modifier.fillMaxSize()) {
                val yPos = size.height * laserProgress
                drawLine(
                    brush = Brush.horizontalGradient(
                        listOf(
                            Color.Transparent,
                            Color(0xFF5FD0FE),
                            Color(0xFF2D5FD8),
                            Color(0xFF5FD0FE),
                            Color.Transparent
                        )
                    ),
                    start = Offset(0f, yPos),
                    end = Offset(size.width, yPos),
                    strokeWidth = 2.dp.toPx()
                )
            }
        }

        Spacer(modifier = Modifier.height(28.dp))

        // Typography Section
        Text(
            text = "Find documents with AI",
            fontSize = 24.sp,
            fontWeight = FontWeight.ExtraBold,
            color = if (isDark) Color.White else Color(0xFF101A35),
            textAlign = TextAlign.Center
        )

        Spacer(modifier = Modifier.height(8.dp))

        Text(
            text = "On-device neural OCR reads document text in milliseconds so you can search instantly.",
            fontSize = 14.sp,
            fontWeight = FontWeight.Medium,
            color = if (isDark) Color(0xFF94A3B8) else Color(0xFF434654),
            textAlign = TextAlign.Center,
            lineHeight = 21.sp,
            modifier = Modifier.fillMaxWidth(0.85f)
        )
    }
}

// =========================================================================================
// SCREEN 3: "Works without internet"
// =========================================================================================
@Composable
private fun OnboardingScreenThree() {
    val isDark = ZenvoraTheme.colors.isDark

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        // Visual Card
        Box(
            modifier = Modifier
                .fillMaxWidth(0.92f)
                .height(310.dp)
                .clip(RoundedCornerShape(28.dp))
                .background(
                    if (isDark) Color(0xFF1E293B).copy(alpha = 0.65f)
                    else Color.White.copy(alpha = 0.85f)
                )
                .border(
                    width = 1.dp,
                    color = if (isDark) Color(0xFF334155).copy(alpha = 0.6f)
                    else Color.White,
                    shape = RoundedCornerShape(28.dp)
                )
                .padding(16.dp),
            contentAlignment = Alignment.Center
        ) {
            Column(
                modifier = Modifier.fillMaxSize(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                // Center Icon: Cloud with Diagonal Red Strikethrough & Green Checkmark
                Box(
                    modifier = Modifier
                        .size(110.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Box(
                        modifier = Modifier
                            .size(95.dp)
                            .clip(RoundedCornerShape(22.dp))
                            .background(if (isDark) Color(0xFF0F172A) else Color.White)
                            .border(1.dp, Color(0xFFE2E8F0), RoundedCornerShape(22.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Default.Cloud,
                                contentDescription = null,
                                tint = if (isDark) Color(0xFF475569) else Color(0xFF94A3B8),
                                modifier = Modifier.size(54.dp)
                            )
                            // Diagonal Red Crossout Line
                            Canvas(modifier = Modifier.size(60.dp)) {
                                drawLine(
                                    color = Color(0xFFEF4444),
                                    start = Offset(size.width * 0.15f, size.height * 0.85f),
                                    end = Offset(size.width * 0.85f, size.height * 0.15f),
                                    strokeWidth = 3.5.dp.toPx()
                                )
                            }
                        }
                    }

                    // Green Checkmark Badge in bottom corner
                    Box(
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .offset(x = 4.dp, y = 4.dp)
                            .size(28.dp)
                            .clip(CircleShape)
                            .background(Color(0xFF10B981))
                            .border(2.dp, Color.White, CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Check,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }

                // 2 Offline Capability Tiles
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    // Tile 1: PDF Compress & Merge
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(if (isDark) Color(0xFF0F172A) else Color.White.copy(alpha = 0.9f))
                            .border(1.dp, Color(0xFFE2E8F0), RoundedCornerShape(14.dp))
                            .padding(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(32.dp)
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(Color(0xFF2D5FD8).copy(alpha = 0.12f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = "PDF",
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = Color(0xFF2D5FD8)
                                    )
                                }
                                Column {
                                    Text(
                                        text = "Compress & Merge",
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = if (isDark) Color.White else Color(0xFF1B2540)
                                    )
                                    Text(
                                        text = "Runs 100% on device",
                                        fontSize = 10.sp,
                                        color = if (isDark) Color(0xFF94A3B8) else Color(0xFF64748B)
                                    )
                                }
                            }
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(50))
                                    .background(Color(0xFF10B981).copy(alpha = 0.15f))
                                    .padding(horizontal = 8.dp, vertical = 2.dp)
                            ) {
                                Text(
                                    text = "Ready",
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color(0xFF10B981)
                                )
                            }
                        }
                    }

                    // Tile 2: Doc Scanner & OCR
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(if (isDark) Color(0xFF0F172A) else Color.White.copy(alpha = 0.9f))
                            .border(1.dp, Color(0xFFE2E8F0), RoundedCornerShape(14.dp))
                            .padding(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(32.dp)
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(Color(0xFF10B981).copy(alpha = 0.15f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.DocumentScanner,
                                        contentDescription = null,
                                        tint = Color(0xFF005C3E),
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                                Column {
                                    Text(
                                        text = "Doc Scanner & OCR",
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = if (isDark) Color.White else Color(0xFF1B2540)
                                    )
                                    Text(
                                        text = "No network required",
                                        fontSize = 10.sp,
                                        color = if (isDark) Color(0xFF94A3B8) else Color(0xFF64748B)
                                    )
                                }
                            }
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(50))
                                    .background(Color(0xFF10B981).copy(alpha = 0.15f))
                                    .padding(horizontal = 8.dp, vertical = 2.dp)
                            ) {
                                Text(
                                    text = "Ready",
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color(0xFF10B981)
                                )
                            }
                        }
                    }
                }
            }

            // Floating Badge Top-Left: "No cloud"
            Box(
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .offset(x = 4.dp, y = 8.dp)
                    .shadow(4.dp, RoundedCornerShape(50))
                    .clip(RoundedCornerShape(50))
                    .background(Color.White)
                    .border(1.dp, Color(0xFF2D5FD8).copy(alpha = 0.2f), RoundedCornerShape(50))
                    .padding(horizontal = 10.dp, vertical = 5.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(6.dp)
                            .clip(CircleShape)
                            .background(Color(0xFF3B82F6))
                    )
                    Text(
                        text = "No cloud",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF1B2540)
                    )
                }
            }

            // Floating Badge Top-Right: "Works anywhere"
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .offset(x = (-4).dp, y = 8.dp)
                    .shadow(4.dp, RoundedCornerShape(50))
                    .clip(RoundedCornerShape(50))
                    .background(Color.White)
                    .border(1.dp, Color(0xFF10B981).copy(alpha = 0.25f), RoundedCornerShape(50))
                    .padding(horizontal = 10.dp, vertical = 5.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(6.dp)
                            .clip(CircleShape)
                            .background(Color(0xFF10B981))
                    )
                    Text(
                        text = "Works anywhere",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF1B2540)
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(28.dp))

        // Typography Section
        Text(
            text = "Works without internet",
            fontSize = 24.sp,
            fontWeight = FontWeight.ExtraBold,
            color = if (isDark) Color.White else Color(0xFF1B2540),
            textAlign = TextAlign.Center
        )

        Spacer(modifier = Modifier.height(8.dp))

        Text(
            text = "All PDF tools, scanners, and file compressors run seamlessly on airplane mode.",
            fontSize = 14.sp,
            fontWeight = FontWeight.Medium,
            color = if (isDark) Color(0xFF94A3B8) else Color(0xFF475569),
            textAlign = TextAlign.Center,
            lineHeight = 21.sp,
            modifier = Modifier.fillMaxWidth(0.85f)
        )
    }
}

// =========================================================================================
// SCREEN 4: "Organized automatically"
// =========================================================================================
@Composable
private fun OnboardingScreenFour() {
    val isDark = ZenvoraTheme.colors.isDark

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        // Visual Card: Smart Auto-Filing Hub + 5 Destination Folders
        Box(
            modifier = Modifier
                .fillMaxWidth(0.92f)
                .height(310.dp)
                .clip(RoundedCornerShape(28.dp))
                .background(
                    if (isDark) Color(0xFF1E293B).copy(alpha = 0.65f)
                    else Color.White.copy(alpha = 0.85f)
                )
                .border(
                    width = 1.dp,
                    color = if (isDark) Color(0xFF334155).copy(alpha = 0.6f)
                    else Color.White,
                    shape = RoundedCornerShape(28.dp)
                )
                .padding(14.dp),
            contentAlignment = Alignment.TopCenter
        ) {
            Column(
                modifier = Modifier.fillMaxSize(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                // Top Hub: Auto-Categorization Neural Tag
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(if (isDark) Color(0xFF0F172A) else Color(0xFFF2F3FF))
                        .border(1.dp, Color(0xFF2D5FD8).copy(alpha = 0.25f), RoundedCornerShape(50))
                        .padding(horizontal = 12.dp, vertical = 6.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Star,
                            contentDescription = null,
                            tint = Color(0xFF2D5FD8),
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = "Auto-Categorization",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFF2D5FD8)
                        )
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(50))
                                .background(Color(0xFF0D9488).copy(alpha = 0.15f))
                                .padding(horizontal = 6.dp, vertical = 2.dp)
                        ) {
                            Text(
                                text = "NEURAL",
                                fontSize = 9.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = Color(0xFF0D9488)
                            )
                        }
                    }
                }

                // Vector linking trajectories
                Canvas(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(80.dp)
                ) {
                    val w = size.width
                    val h = size.height
                    val startX = w * 0.5f
                    val startY = 4.dp.toPx()

                    val stroke = Stroke(
                        width = 1.5.dp.toPx(),
                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 10f), 0f)
                    )

                    // Trajectories to 5 folders: 0.1, 0.3, 0.5, 0.7, 0.9
                    val endPoints = listOf(
                        Triple(w * 0.1f, Color(0xFF8B5CF6), "Education"),
                        Triple(w * 0.3f, Color(0xFF2D5FD8), "Identity"),
                        Triple(w * 0.5f, Color(0xFF10B981), "Finance"),
                        Triple(w * 0.7f, Color(0xFFF97316), "Business"),
                        Triple(w * 0.9f, Color(0xFF0D9488), "Certs")
                    )

                    endPoints.forEach { (endX, color) ->
                        val path = Path().apply {
                            moveTo(startX, startY)
                            cubicTo(
                                startX + (endX - startX) * 0.3f, startY + h * 0.4f,
                                endX, h * 0.6f,
                                endX, h
                            )
                        }
                        drawPath(path = path, color = color.copy(alpha = 0.5f), style = stroke)
                    }
                }

                // Bottom 5 Destination Folder Tiles
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    FolderTile(name = "Education", count = "4", color = Color(0xFF8B5CF6), bgColor = Color(0xFFF5F3FF), icon = Icons.Default.School)
                    FolderTile(name = "Identity", count = "6", color = Color(0xFF2D5FD8), bgColor = Color(0xFFEFF6FF), icon = Icons.Default.Badge)
                    FolderTile(name = "Finance", count = "3", color = Color(0xFF10B981), bgColor = Color(0xFFF0FDF4), icon = Icons.Default.AccountBalance)
                    FolderTile(name = "Business", count = "2", color = Color(0xFFF97316), bgColor = Color(0xFFFFF7ED), icon = Icons.Default.BusinessCenter)
                    FolderTile(name = "Certs", count = "5", color = Color(0xFF0D9488), bgColor = Color(0xFFF0FDFA), icon = Icons.Default.WorkspacePremium)
                }
            }
        }

        Spacer(modifier = Modifier.height(28.dp))

        // Typography Section
        Text(
            text = "Organized automatically",
            fontSize = 24.sp,
            fontWeight = FontWeight.ExtraBold,
            color = if (isDark) Color.White else Color(0xFF1B2540),
            textAlign = TextAlign.Center
        )

        Spacer(modifier = Modifier.height(8.dp))

        Text(
            text = "Smart on-device tags file your IDs, bills, marks cards, and receipts instantly.",
            fontSize = 14.sp,
            fontWeight = FontWeight.Medium,
            color = if (isDark) Color(0xFF94A3B8) else Color(0xFF475569),
            textAlign = TextAlign.Center,
            lineHeight = 21.sp,
            modifier = Modifier.fillMaxWidth(0.85f)
        )
    }
}

@Composable
private fun FolderTile(
    name: String,
    count: String,
    color: Color,
    bgColor: Color,
    icon: androidx.compose.ui.graphics.vector.ImageVector
) {
    val isDark = ZenvoraTheme.colors.isDark

    Column(
        modifier = Modifier
            .width(52.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(if (isDark) Color(0xFF0F172A) else bgColor)
            .border(1.dp, color.copy(alpha = 0.3f), RoundedCornerShape(12.dp))
            .padding(vertical = 8.dp, horizontal = 2.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Box(
            modifier = Modifier
                .size(26.dp)
                .clip(RoundedCornerShape(7.dp))
                .background(color.copy(alpha = 0.2f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = color,
                modifier = Modifier.size(15.dp)
            )
        }

        Text(
            text = name,
            fontSize = 9.sp,
            fontWeight = FontWeight.Bold,
            color = if (isDark) Color.White else color,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )

        Box(
            modifier = Modifier
                .clip(RoundedCornerShape(50))
                .background(if (isDark) Color(0xFF1E293B) else Color.White)
                .padding(horizontal = 6.dp, vertical = 1.dp)
        ) {
            Text(
                text = count,
                fontSize = 9.sp,
                fontWeight = FontWeight.ExtraBold,
                color = color
            )
        }
    }
}
