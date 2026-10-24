package com.zenvora.app.presentation.home

import android.Manifest
import android.content.Context
import android.content.Intent
import android.os.Build
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.app.NotificationManagerCompat
import com.google.firebase.auth.FirebaseAuth
import com.zenvora.app.core.ai.AiCreditManager
import com.zenvora.app.core.designsystem.theme.PrimaryAccent
import com.zenvora.app.core.designsystem.theme.ZenvoraTheme
import com.zenvora.app.core.telemetry.UserTelemetryManager

/**
 * AI Credits Onboarding Quest & Progress Bar.
 *
 * Rewarding users with free AI question credits for completing key engagement steps:
 * 1. Allow Notifications: Claim +1 Credit
 * 2. Make as Default PDF Reader: Claim +3 Credits
 * 3. Refer 1 Friend: Claim +5 Credits
 */
@Composable
fun AiCreditQuestCard(
    modifier: Modifier = Modifier,
    onOpenDefaultPdfDialog: () -> Unit = {}
) {
    val context = LocalContext.current
    val colors = ZenvoraTheme.colors

    var notifClaimed by remember { mutableStateOf(AiCreditManager.isNotificationBonusClaimed(context)) }
    var defaultPdfClaimed by remember { mutableStateOf(AiCreditManager.isDefaultPdfBonusClaimed(context)) }

    var hasNotificationPermission by remember {
        mutableStateOf(NotificationManagerCompat.from(context).areNotificationsEnabled())
    }
    var isDefaultPdf by remember {
        mutableStateOf(UserTelemetryManager.isDefaultPdfReader(context))
    }

    // Permission launcher for Android 13+
    val notifPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasNotificationPermission = granted || NotificationManagerCompat.from(context).areNotificationsEnabled()
        if (hasNotificationPermission && !notifClaimed) {
            val claimed = AiCreditManager.claimNotificationBonus(context)
            if (claimed) {
                notifClaimed = true
                Toast.makeText(context, "🎉 Claimed +1 Free AI Credit!", Toast.LENGTH_LONG).show()
            }
        }
    }

    // Auto-refresh permission status on resume
    LaunchedEffect(Unit) {
        hasNotificationPermission = NotificationManagerCompat.from(context).areNotificationsEnabled()
        isDefaultPdf = UserTelemetryManager.isDefaultPdfReader(context)
    }

    // If notifications were already allowed and user opens this, allow claiming
    val totalQuests = 3
    var completedCount = 0
    if (notifClaimed) completedCount++
    if (defaultPdfClaimed) completedCount++
    // Referral is ongoing

    val progress by animateFloatAsState(
        targetValue = (completedCount.toFloat() / totalQuests.toFloat()).coerceIn(0f, 1f),
        label = "quest_progress"
    )

    // Card background gradient
    val cardGradient = if (colors.isDark) {
        Brush.verticalGradient(
            colors = listOf(
                Color(0xFF161F33),
                Color(0xFF0F172A)
            )
        )
    } else {
        Brush.verticalGradient(
            colors = listOf(
                Color(0xFFF1F5F9),
                Color(0xFFFFFFFF)
            )
        )
    }

    Card(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .border(
                width = 1.dp,
                brush = Brush.linearGradient(
                    colors = listOf(
                        PrimaryAccent.copy(alpha = 0.45f),
                        Color(0xFF8B5CF6).copy(alpha = 0.35f),
                        Color.Transparent
                    )
                ),
                shape = RoundedCornerShape(20.dp)
            ),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = Color.Transparent)
    ) {
        Column(
            modifier = Modifier
                .background(cardGradient)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Header Row: Title, Reward Badge, Progress Fraction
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
                            .size(36.dp)
                            .clip(CircleShape)
                            .background(PrimaryAccent.copy(alpha = 0.16f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.AutoAwesome,
                            contentDescription = null,
                            tint = PrimaryAccent,
                            modifier = Modifier.size(20.dp)
                        )
                    }

                    Column {
                        Text(
                            text = "🎁 Get Free AI Credits",
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontWeight = FontWeight.Bold,
                                fontSize = 15.sp
                            ),
                            color = colors.textPrimary
                        )
                        Text(
                            text = "Complete quick tasks to chat with PDFs",
                            style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.sp),
                            color = colors.textSecondary
                        )
                    }
                }

                // Progress Badge
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .background(
                            if (completedCount >= 2) Color(0xFF059669).copy(alpha = 0.15f)
                            else PrimaryAccent.copy(alpha = 0.12f)
                        )
                        .padding(horizontal = 8.dp, vertical = 4.dp)
                ) {
                    Text(
                        text = "$completedCount / $totalQuests Done",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontWeight = FontWeight.Bold,
                            fontSize = 11.sp
                        ),
                        color = if (completedCount >= 2) Color(0xFF10B981) else PrimaryAccent
                    )
                }
            }

            // Linear Progress Bar
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                LinearProgressIndicator(
                    progress = { progress },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(6.dp)
                        .clip(RoundedCornerShape(3.dp)),
                    color = PrimaryAccent,
                    trackColor = if (colors.isDark) Color(0xFF1E293B) else Color(0xFFE2E8F0),
                )
            }

            // Task 1: Allow Notification (+1 Credit)
            QuestItemRow(
                icon = Icons.Default.Notifications,
                iconTint = Color(0xFFA855F7),
                title = "Allow Notifications",
                subtitle = "Stay updated on converted docs",
                rewardBadge = "+1 Credit",
                isClaimed = notifClaimed,
                buttonText = if (notifClaimed) "Claimed" else if (hasNotificationPermission) "Claim +1" else "Allow & Claim",
                onAction = {
                    if (notifClaimed) return@QuestItemRow
                    if (hasNotificationPermission) {
                        val claimed = AiCreditManager.claimNotificationBonus(context)
                        if (claimed) {
                            notifClaimed = true
                            Toast.makeText(context, "🎉 Claimed +1 Free AI Credit!", Toast.LENGTH_SHORT).show()
                        }
                    } else {
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                            notifPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                        } else {
                            val claimed = AiCreditManager.claimNotificationBonus(context)
                            if (claimed) {
                                notifClaimed = true
                                Toast.makeText(context, "🎉 Claimed +1 Free AI Credit!", Toast.LENGTH_SHORT).show()
                            }
                        }
                    }
                }
            )

            HorizontalDivider(
                color = if (colors.isDark) Color(0xFF1E293B) else Color(0xFFE2E8F0),
                thickness = 0.8.dp
            )

            // Task 2: Make as Default PDF Reader (+3 Credits)
            QuestItemRow(
                icon = Icons.Default.PictureAsPdf,
                iconTint = Color(0xFFF59E0B),
                title = "Make as Default PDF Reader",
                subtitle = "Instant continuous zoom & zero lag",
                rewardBadge = "+3 Credits",
                isClaimed = defaultPdfClaimed,
                buttonText = if (defaultPdfClaimed) "Claimed" else if (isDefaultPdf) "Claim +3" else "Set & Claim +3",
                onAction = {
                    if (defaultPdfClaimed) return@QuestItemRow
                    isDefaultPdf = UserTelemetryManager.isDefaultPdfReader(context)
                    if (isDefaultPdf) {
                        val claimed = AiCreditManager.claimDefaultPdfBonus(context)
                        if (claimed) {
                            defaultPdfClaimed = true
                            Toast.makeText(context, "🎉 Claimed +3 Free AI Credits!", Toast.LENGTH_SHORT).show()
                        }
                    } else {
                        onOpenDefaultPdfDialog()
                    }
                }
            )

            HorizontalDivider(
                color = if (colors.isDark) Color(0xFF1E293B) else Color(0xFFE2E8F0),
                thickness = 0.8.dp
            )

            // Task 3: Refer 1 Friend (+5 Credits)
            val currentUid = FirebaseAuth.getInstance().currentUser?.uid ?: "user"
            QuestItemRow(
                icon = Icons.Default.Share,
                iconTint = Color(0xFF10B981),
                title = "Refer 1 Friend",
                subtitle = "Get credits when friend uploads 1st doc",
                rewardBadge = "+5 Credits",
                isClaimed = false,
                buttonText = "Invite Friend",
                onAction = {
                    val inviteUrl = "https://zenvora-ai-doc-manager.vercel.app/refer?code=$currentUid"
                    val shareIntent = Intent().apply {
                        action = Intent.ACTION_SEND
                        putExtra(
                            Intent.EXTRA_TEXT,
                            "Hey! Try Zenvora - On-Device AI Document Manager! You can read, search, and chat with PDFs instantly with AI.\n\nDownload Zenvora here: $inviteUrl"
                        )
                        type = "text/plain"
                    }
                    context.startActivity(Intent.createChooser(shareIntent, "Refer a Friend & Get +5 Credits"))
                }
            )
        }
    }
}

@Composable
private fun QuestItemRow(
    icon: ImageVector,
    iconTint: Color,
    title: String,
    subtitle: String,
    rewardBadge: String,
    isClaimed: Boolean,
    buttonText: String,
    onAction: () -> Unit
) {
    val colors = ZenvoraTheme.colors

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            modifier = Modifier.weight(1f),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(iconTint.copy(alpha = 0.12f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = iconTint,
                    modifier = Modifier.size(18.dp)
                )
            }

            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.bodyMedium.copy(
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 13.sp
                        ),
                        color = colors.textPrimary
                    )

                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .background(
                                if (isClaimed) Color(0xFF059669).copy(alpha = 0.15f)
                                else Color(0xFFF59E0B).copy(alpha = 0.15f)
                            )
                            .padding(horizontal = 5.dp, vertical = 1.5.dp)
                    ) {
                        Text(
                            text = rewardBadge,
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = FontWeight.Bold,
                                fontSize = 10.sp
                            ),
                            color = if (isClaimed) Color(0xFF10B981) else Color(0xFFF59E0B)
                        )
                    }
                }

                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.sp),
                    color = colors.textSecondary
                )
            }
        }

        Spacer(modifier = Modifier.width(8.dp))

        // Action / Claim Button
        Button(
            onClick = onAction,
            enabled = !isClaimed,
            shape = RoundedCornerShape(10.dp),
            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 0.dp),
            modifier = Modifier.height(32.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = if (isClaimed) Color(0xFF10B981).copy(alpha = 0.2f) else PrimaryAccent,
                contentColor = if (isClaimed) Color(0xFF10B981) else Color.White,
                disabledContainerColor = if (isClaimed) Color(0xFF10B981).copy(alpha = 0.15f) else Color.Gray.copy(alpha = 0.2f),
                disabledContentColor = if (isClaimed) Color(0xFF10B981) else Color.Gray
            )
        ) {
            if (isClaimed) {
                Icon(
                    imageVector = Icons.Default.Check,
                    contentDescription = null,
                    modifier = Modifier.size(13.dp)
                )
                Spacer(modifier = Modifier.width(3.dp))
            }
            Text(
                text = buttonText,
                style = MaterialTheme.typography.labelSmall.copy(
                    fontWeight = FontWeight.Bold,
                    fontSize = 11.sp
                )
            )
        }
    }
}
