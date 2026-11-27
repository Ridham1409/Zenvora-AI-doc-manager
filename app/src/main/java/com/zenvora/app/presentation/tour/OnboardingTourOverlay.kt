package com.zenvora.app.presentation.tour

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.animateOffsetAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Alarm
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Checklist
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.zenvora.app.core.designsystem.component.bouncyClick
import com.zenvora.app.core.designsystem.theme.PrimaryAccent
import com.zenvora.app.core.designsystem.theme.SecondaryAccent
import com.zenvora.app.core.designsystem.theme.ZenvoraTheme

enum class TourStep(val index: Int) {
    HOME_DASHBOARD(1),
    CHECKLISTS(2),
    SMART_REMINDERS(3),
    ASK_WITH_AI(4),
    HIDE_VAULT(5)
}

/**
 * First-time interactive onboarding tour overlay for Zenvora.
 * Highlights:
 * 1. Smart Document Hub
 * 2. Smart Document Checklists (official portal guides & library matching)
 * 3. Smart Expiry Reminders (AI date scan & milestone alerts)
 * 4. Ask with AI (Xpeartz Assistant)
 * 5. Secret Hide Vault (long press Zenvora logo)
 */
@Composable
fun OnboardingTourOverlay(
    onCompleteTour: () -> Unit,
    modifier: Modifier = Modifier
) {
    var currentStep by remember { mutableStateOf(TourStep.HOME_DASHBOARD) }
    val colors = ZenvoraTheme.colors
    val isDark = colors.isDark
    val density = LocalDensity.current

    // Intercept back button to navigate backwards in tour steps or finish gracefully
    BackHandler {
        if (currentStep != TourStep.HOME_DASHBOARD) {
            currentStep = when (currentStep) {
                TourStep.HIDE_VAULT -> TourStep.ASK_WITH_AI
                TourStep.ASK_WITH_AI -> TourStep.SMART_REMINDERS
                TourStep.SMART_REMINDERS -> TourStep.CHECKLISTS
                TourStep.CHECKLISTS -> TourStep.HOME_DASHBOARD
                TourStep.HOME_DASHBOARD -> TourStep.HOME_DASHBOARD
            }
        } else {
            onCompleteTour()
        }
    }

    val statusBarTop = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val navBarBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()

    val infiniteTransition = rememberInfiniteTransition(label = "pulseTransition")
    val pulseProgress by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1600, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "pulseProgress"
    )
    val glowIntensity by infiniteTransition.animateFloat(
        initialValue = 0.4f,
        targetValue = 0.85f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 800, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "glowIntensity"
    )

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = { /* consume background taps */ }
            )
    ) {
        val screenWidthPx = constraints.maxWidth.toFloat()
        val screenHeightPx = constraints.maxHeight.toFloat()

        val statusBarTopPx = with(density) { statusBarTop.toPx() }
        val navBarBottomPx = with(density) { navBarBottom.toPx() }

        // Compute Spotlight coordinates dynamically per step with spring motion transitions
        val (desiredCenter, desiredRadiusPx, desiredColor) = when (currentStep) {
            TourStep.HOME_DASHBOARD -> {
                Triple(
                    Offset(screenWidthPx * 0.5f, screenHeightPx * 0.34f),
                    with(density) { 94.dp.toPx() },
                    PrimaryAccent
                )
            }
            TourStep.CHECKLISTS -> {
                Triple(
                    Offset(with(density) { 38.dp.toPx() }, statusBarTopPx + with(density) { 28.dp.toPx() }),
                    with(density) { 36.dp.toPx() },
                    Color(0xFF10B981) // Emerald green
                )
            }
            TourStep.SMART_REMINDERS -> {
                Triple(
                    Offset(screenWidthPx - with(density) { 88.dp.toPx() }, statusBarTopPx + with(density) { 28.dp.toPx() }),
                    with(density) { 36.dp.toPx() },
                    Color(0xFFF59E0B) // Warm Amber
                )
            }
            TourStep.ASK_WITH_AI -> {
                Triple(
                    Offset(screenWidthPx * 0.70f, screenHeightPx - navBarBottomPx - with(density) { 34.dp.toPx() }),
                    with(density) { 40.dp.toPx() },
                    Color(0xFF8B5CF6) // AI Violet
                )
            }
            TourStep.HIDE_VAULT -> {
                Triple(
                    Offset(with(density) { 136.dp.toPx() }, statusBarTopPx + with(density) { 28.dp.toPx() }),
                    with(density) { 54.dp.toPx() },
                    Color(0xFF38BDF8) // Cyan glow
                )
            }
        }

        val targetCenter by animateOffsetAsState(
            targetValue = desiredCenter,
            animationSpec = spring(dampingRatio = 0.78f, stiffness = Spring.StiffnessMediumLow),
            label = "spotlightCenter"
        )
        val targetRadiusPx by animateFloatAsState(
            targetValue = desiredRadiusPx,
            animationSpec = spring(dampingRatio = 0.75f, stiffness = Spring.StiffnessMediumLow),
            label = "spotlightRadius"
        )
        val spotlightColor by animateColorAsState(
            targetValue = desiredColor,
            animationSpec = tween(durationMillis = 360),
            label = "spotlightColor"
        )

        // 1. Semi-transparent Scrim with Cutout Spotlight and Pulsating Rings
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer(compositingStrategy = CompositingStrategy.Offscreen)
        ) {
            // Dark Backdrop Scrim
            drawRect(
                color = Color.Black.copy(alpha = if (isDark) 0.82f else 0.74f)
            )

            // Cut clear hole so the underlying UI feature is visible
            drawCircle(
                color = Color.Transparent,
                center = targetCenter,
                radius = targetRadiusPx,
                blendMode = BlendMode.Clear
            )

            // Expanding Pulsating Highlight Rings
            val ring1Radius = targetRadiusPx + (pulseProgress * with(density) { 26.dp.toPx() })
            val ring1Alpha = (1f - pulseProgress) * glowIntensity
            drawCircle(
                color = spotlightColor.copy(alpha = ring1Alpha),
                radius = ring1Radius,
                center = targetCenter,
                style = Stroke(width = with(density) { 2.2.dp.toPx() })
            )

            val pulse2Progress = (pulseProgress + 0.5f) % 1f
            val ring2Radius = targetRadiusPx + (pulse2Progress * with(density) { 26.dp.toPx() })
            val ring2Alpha = (1f - pulse2Progress) * glowIntensity * 0.65f
            drawCircle(
                color = Color.White.copy(alpha = ring2Alpha),
                radius = ring2Radius,
                center = targetCenter,
                style = Stroke(width = with(density) { 1.5.dp.toPx() })
            )

            // Subtle inner rim highlight around cutout
            drawCircle(
                color = Color.White.copy(alpha = glowIntensity * 0.9f),
                radius = targetRadiusPx + with(density) { 1.dp.toPx() },
                center = targetCenter,
                style = Stroke(width = with(density) { 1.8.dp.toPx() })
            )
        }

        // 2. Interactive Frosted Glass Explanatory Card
        val cardAlignment = when (currentStep) {
            TourStep.HOME_DASHBOARD,
            TourStep.CHECKLISTS,
            TourStep.SMART_REMINDERS,
            TourStep.HIDE_VAULT -> Alignment.BottomCenter
            TourStep.ASK_WITH_AI -> Alignment.TopCenter
        }

        val cardPaddingModifier = when (currentStep) {
            TourStep.HOME_DASHBOARD,
            TourStep.CHECKLISTS,
            TourStep.SMART_REMINDERS,
            TourStep.HIDE_VAULT -> Modifier.padding(bottom = navBarBottom + 104.dp, start = 20.dp, end = 20.dp)
            TourStep.ASK_WITH_AI -> Modifier.padding(top = statusBarTop + 64.dp, start = 20.dp, end = 20.dp)
        }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .then(cardPaddingModifier),
            contentAlignment = cardAlignment
        ) {
            AnimatedContent(
                targetState = currentStep,
                transitionSpec = {
                    (fadeIn(tween(320)) +
                        scaleIn(
                            initialScale = 0.94f,
                            animationSpec = spring(dampingRatio = 0.78f, stiffness = Spring.StiffnessMedium)
                        ) +
                        slideInVertically(
                            animationSpec = spring(dampingRatio = 0.8f, stiffness = Spring.StiffnessMediumLow)
                        ) { it / 5 })
                        .togetherWith(
                            fadeOut(tween(180)) +
                                slideOutVertically(tween(180)) { -it / 6 }
                        )
                },
                label = "tourCardTransition"
            ) { step ->
                TourCardContent(
                    step = step,
                    isDark = isDark,
                    onNext = {
                        when (step) {
                            TourStep.HOME_DASHBOARD -> currentStep = TourStep.CHECKLISTS
                            TourStep.CHECKLISTS -> currentStep = TourStep.SMART_REMINDERS
                            TourStep.SMART_REMINDERS -> currentStep = TourStep.ASK_WITH_AI
                            TourStep.ASK_WITH_AI -> currentStep = TourStep.HIDE_VAULT
                            TourStep.HIDE_VAULT -> onCompleteTour()
                        }
                    },
                    onBack = {
                        when (step) {
                            TourStep.HIDE_VAULT -> currentStep = TourStep.ASK_WITH_AI
                            TourStep.ASK_WITH_AI -> currentStep = TourStep.SMART_REMINDERS
                            TourStep.SMART_REMINDERS -> currentStep = TourStep.CHECKLISTS
                            TourStep.CHECKLISTS -> currentStep = TourStep.HOME_DASHBOARD
                            TourStep.HOME_DASHBOARD -> { /* first step */ }
                        }
                    },
                    onSkip = onCompleteTour
                )
            }
        }
    }
}

@Composable
private fun TourCardContent(
    step: TourStep,
    isDark: Boolean,
    onNext: () -> Unit,
    onBack: () -> Unit,
    onSkip: () -> Unit
) {
    val (stepBadge, stepTitle, stepDescription, shortcutCue, stepIcon) = when (step) {
        TourStep.HOME_DASHBOARD -> {
            TourStepData(
                badge = "1 OF 5 · TAP + TO ADD",
                title = "Scan. Auto-Sort. Offline.",
                description = "Your IDs, bills & PDFs stay 100% private on your phone.",
                shortcutCue = "📁 Folders  •  🏷️ Smart Categories",
                icon = Icons.Default.Dashboard
            )
        }
        TourStep.CHECKLISTS -> {
            TourStepData(
                badge = "2 OF 5 · MENU › CHECKLISTS",
                title = "Ready for Any Application",
                description = "Build docs list for Passport, Licence & Visa — see missing files fast.",
                shortcutCue = "☰ Menu › Checklists › Scan My Docs",
                icon = Icons.Default.Checklist
            )
        }
        TourStep.SMART_REMINDERS -> {
            TourStepData(
                badge = "3 OF 5 · EXPIRY RADAR",
                title = "Zero Missed Renewals",
                description = "AI detects expiry dates & alerts you before PUC or Insurance lapses.",
                shortcutCue = "⏰ Auto Date Scan  •  Pin to Home",
                icon = Icons.Default.Alarm
            )
        }
        TourStep.ASK_WITH_AI -> {
            TourStepData(
                badge = "4 OF 5 · XPEARTZ AI",
                title = "Ask Anything Inside Docs",
                description = "Summarize PDFs or pull numbers in seconds without opening files.",
                shortcutCue = "✨ Tap Xpeartz AI Bottom Tab",
                icon = Icons.Default.AutoAwesome
            )
        }
        TourStep.HIDE_VAULT -> {
            TourStepData(
                badge = "5 OF 5 · SECRET GESTURE",
                title = "Long-Press Logo = Secret Vault",
                description = "Hold the Zenvora logo for 1 second to lock away ultra-private docs.",
                shortcutCue = "🔒 Hold Zenvora Logo at Top",
                icon = Icons.Default.Lock
            )
        }
    }

    val cardShape = RoundedCornerShape(26.dp)
    val cardBrush = if (isDark) {
        Brush.verticalGradient(
            listOf(
                Color(0xF5131C30),
                Color(0xEB0E1526),
                Color(0xF00A101E)
            )
        )
    } else {
        Brush.verticalGradient(
            listOf(
                Color(0xF7FFFFFF),
                Color(0xEBF0F7FF),
                Color(0xF2E8F2FC)
            )
        )
    }

    val cardBorder = if (isDark) {
        Brush.verticalGradient(
            listOf(
                Color(0x38FFFFFF),
                Color(0x14FFFFFF),
                Color.Transparent
            )
        )
    } else {
        Brush.verticalGradient(
            listOf(
                Color(0xFFFFFFFF),
                Color(0x99FFFFFF),
                Color(0x3394A3B8)
            )
        )
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .shadow(
                elevation = if (isDark) 0.dp else 16.dp,
                shape = cardShape,
                ambientColor = Color(0x332563EB),
                spotColor = Color(0x261E40AF)
            )
            .clip(cardShape)
            .background(cardBrush)
            .border(width = if (isDark) 0.8.dp else 1.4.dp, brush = cardBorder, shape = cardShape)
            .padding(horizontal = 22.dp, vertical = 20.dp)
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            // Header Row: Badge & Step Indicator
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(32.dp)
                            .clip(CircleShape)
                            .background(PrimaryAccent.copy(alpha = 0.14f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = stepIcon,
                            contentDescription = null,
                            tint = PrimaryAccent,
                            modifier = Modifier.size(17.dp)
                        )
                    }

                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .background(PrimaryAccent.copy(alpha = 0.12f))
                            .padding(horizontal = 10.dp, vertical = 3.dp)
                    ) {
                        Text(
                            text = stepBadge,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = PrimaryAccent
                        )
                    }
                }

                // Dot progress indicator with spring width
                Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                    TourStep.entries.forEach { s ->
                        val isActive = s == step
                        val dotWidth by animateDpAsState(
                            targetValue = if (isActive) 20.dp else 6.dp,
                            animationSpec = spring(dampingRatio = 0.7f, stiffness = Spring.StiffnessMedium),
                            label = "tourDotWidth"
                        )
                        Box(
                            modifier = Modifier
                                .height(6.dp)
                                .width(dotWidth)
                                .clip(RoundedCornerShape(50))
                                .background(
                                    if (isActive) PrimaryAccent else Color.Gray.copy(alpha = 0.35f)
                                )
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Step Title
            Text(
                text = stepTitle,
                style = MaterialTheme.typography.titleMedium.copy(
                    fontWeight = FontWeight.Bold,
                    fontSize = 19.sp
                ),
                color = if (isDark) Color.White else Color(0xFF0F172A)
            )

            Spacer(modifier = Modifier.height(6.dp))

            // Step Description
            Text(
                text = stepDescription,
                style = MaterialTheme.typography.bodyMedium.copy(
                    fontSize = 13.5.sp,
                    lineHeight = 19.sp
                ),
                color = if (isDark) Color(0xFFCBD5E1) else Color(0xFF475569)
            )

            Spacer(modifier = Modifier.height(10.dp))

            // Visual Memory Cue Pill
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(10.dp))
                    .background(PrimaryAccent.copy(alpha = if (isDark) 0.18f else 0.10f))
                    .border(
                        width = 1.dp,
                        color = PrimaryAccent.copy(alpha = if (isDark) 0.35f else 0.22f),
                        shape = RoundedCornerShape(10.dp)
                    )
                    .padding(horizontal = 10.dp, vertical = 6.dp)
            ) {
                Text(
                    text = shortcutCue,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = if (isDark) Color(0xFF93C5FD) else PrimaryAccent
                )
            }

            Spacer(modifier = Modifier.height(18.dp))

            // Action Buttons Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Left: Back or Skip Button
                if (step != TourStep.HOME_DASHBOARD) {
                    TextButton(onClick = onBack) {
                        Text(
                            text = "Back",
                            color = if (isDark) Color(0xFF94A3B8) else Color(0xFF64748B),
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                } else {
                    TextButton(onClick = onSkip) {
                        Text(
                            text = "Skip Tour",
                            color = if (isDark) Color(0xFF94A3B8) else Color(0xFF64748B),
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }

                // Right: Next or Get Started Button
                val isLastStep = step == TourStep.HIDE_VAULT
                Button(
                    onClick = onNext,
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = PrimaryAccent),
                    contentPadding = ButtonDefaults.ButtonWithIconContentPadding,
                    modifier = Modifier.bouncyClick(scaleDown = 0.94f, onClick = onNext)
                ) {
                    Text(
                        text = if (isLastStep) "Get Started" else "Next",
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.5.sp,
                        color = Color.White
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Icon(
                        imageVector = if (isLastStep) Icons.Default.Check else Icons.AutoMirrored.Filled.ArrowForward,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
        }
    }
}

private data class TourStepData(
    val badge: String,
    val title: String,
    val description: String,
    val shortcutCue: String,
    val icon: ImageVector
)
