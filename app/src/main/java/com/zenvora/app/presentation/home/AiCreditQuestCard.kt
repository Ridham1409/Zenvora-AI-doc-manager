package com.zenvora.app.presentation.home

import android.Manifest
import android.content.Context
import android.content.Intent
import android.os.Build
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.window.Dialog
import androidx.compose.foundation.BorderStroke
import androidx.compose.ui.text.style.TextAlign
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
import com.google.firebase.firestore.FirebaseFirestore
import com.zenvora.app.core.ai.AiCreditManager
import com.zenvora.app.core.designsystem.theme.PrimaryAccent
import com.zenvora.app.core.designsystem.theme.ZenvoraTheme
import com.zenvora.app.core.util.ReviewPromptManager
import com.zenvora.app.core.telemetry.UserTelemetryManager

/**
 * Slim, horizontal, space-saving AI Credits Quest Bar.
 *
 * Ordered as requested:
 * 1. Notification (+1 Credit)
 * 2. Default PDF Reader (+2 Credits)
 * 3. Rate Us (+3 Credits)
 * 4. Referral (+5 Credits)
 */
@Composable
fun AiCreditQuestCard(
    modifier: Modifier = Modifier,
    onOpenDefaultPdfDialog: () -> Unit = {}
) {
    val context = LocalContext.current
    val colors = ZenvoraTheme.colors
    val currentCredits by AiCreditManager.remainingCredits.collectAsState()

    var notifClaimed by remember { mutableStateOf(AiCreditManager.isNotificationBonusClaimed(context)) }
    var defaultPdfClaimed by remember { mutableStateOf(AiCreditManager.isDefaultPdfBonusClaimed(context)) }
    var rateUsClaimed by remember { mutableStateOf(AiCreditManager.isRateUsBonusClaimed(context)) }
    var rateUsStatus by remember { mutableStateOf(AiCreditManager.getRateUsStatus(context)) }
    var remainingWaitSec by remember { mutableIntStateOf(AiCreditManager.getRateUsRemainingSeconds(context)) }
    var referralsCount by remember { mutableIntStateOf(0) }
    var showRateReviewDialog by remember { mutableStateOf(false) }
    var selectedRatingStars by remember { mutableIntStateOf(5) }
    val questPrefs = remember { context.getSharedPreferences("zenvora_quest_prefs", Context.MODE_PRIVATE) }
    var isCollapsed by remember { mutableStateOf(questPrefs.getBoolean("is_quest_bar_collapsed", false)) }
    val toggleCollapse: () -> Unit = {
        val next = !isCollapsed
        isCollapsed = next
        questPrefs.edit().putBoolean("is_quest_bar_collapsed", next).apply()
    }

    // Periodic check for verification countdown while pending
    LaunchedEffect(rateUsStatus) {
        if (rateUsStatus == AiCreditManager.RateUsStatus.PENDING_REVIEW) {
            while (rateUsStatus == AiCreditManager.RateUsStatus.PENDING_REVIEW) {
                kotlinx.coroutines.delay(1500L)
                val sec = AiCreditManager.getRateUsRemainingSeconds(context)
                remainingWaitSec = sec
                if (sec <= 0 || AiCreditManager.getRateUsStatus(context) == AiCreditManager.RateUsStatus.CLAIMABLE) {
                    val claimed = AiCreditManager.claimRateUsBonus(context)
                    if (claimed) {
                        rateUsClaimed = true
                        rateUsStatus = AiCreditManager.RateUsStatus.CLAIMED
                        Toast.makeText(context, "🎉 Review verified! +3 Free AI Credits added to your balance!", Toast.LENGTH_LONG).show()
                    } else {
                        rateUsStatus = AiCreditManager.getRateUsStatus(context)
                    }
                    break
                }
            }
        }
    }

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
                Toast.makeText(context, "🎉 Claimed +1 Free AI Credit!", Toast.LENGTH_SHORT).show()
            }
        }
    }

    // Auto-refresh states and fetch real-time referrals count from Firestore
    LaunchedEffect(Unit) {
        hasNotificationPermission = NotificationManagerCompat.from(context).areNotificationsEnabled()
        isDefaultPdf = UserTelemetryManager.isDefaultPdfReader(context)
        val uid = FirebaseAuth.getInstance().currentUser?.uid
        if (uid != null) {
            FirebaseFirestore.getInstance().collection("users").document(uid).get()
                .addOnSuccessListener { doc ->
                    if (doc != null && doc.exists()) {
                        referralsCount = doc.getLong("totalReferralsCount")?.toInt() ?: 0
                    }
                }
        }
    }

    val totalQuests = 4
    var completedCount = 0
    if (notifClaimed) completedCount++
    if (defaultPdfClaimed) completedCount++
    if (rateUsClaimed) completedCount++
    if (referralsCount > 0) completedCount++

    val progress by animateFloatAsState(
        targetValue = (completedCount.toFloat() / totalQuests.toFloat()).coerceIn(0f, 1f),
        label = "quest_progress_slim"
    )

    val cardBg = if (colors.isDark) Color(0xFF131B2E) else Color(0xFFF8FAFC)
    val borderColor = if (colors.isDark) Color(0xFF1E293B) else Color(0xFFE2E8F0)

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .border(1.dp, borderColor, RoundedCornerShape(16.dp))
            .clickable(enabled = isCollapsed) { toggleCollapse() },
        color = cardBg,
        shape = RoundedCornerShape(16.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = if (isCollapsed) 7.dp else 9.dp),
            verticalArrangement = Arrangement.spacedBy(if (isCollapsed) 0.dp else 8.dp)
        ) {
            // Header Row: Title, Progress (e.g. 2/4 Done), and Credits Balance Chip
            Row(
                modifier = Modifier.fillMaxWidth().clickable { toggleCollapse() },
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.AutoAwesome,
                        contentDescription = null,
                        tint = PrimaryAccent,
                        modifier = Modifier.size(15.dp)
                    )
                    Text(
                        text = "🎁 Free AI Credits",
                        style = MaterialTheme.typography.titleSmall.copy(
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.sp
                        ),
                        color = colors.textPrimary
                    )

                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .background(
                                if (completedCount >= 3) Color(0xFF059669).copy(alpha = 0.15f)
                                else PrimaryAccent.copy(alpha = 0.12f)
                            )
                            .padding(horizontal = 5.dp, vertical = 1.5.dp)
                    ) {
                        Text(
                            text = "$completedCount/$totalQuests Done",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = FontWeight.Bold,
                                fontSize = 10.sp
                            ),
                            color = if (completedCount >= 3) Color(0xFF10B981) else PrimaryAccent
                        )
                    }
                }

                // Balance Chip & Close (✕) / Expand (⌄) Action
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .background(Color(0xFF8B5CF6).copy(alpha = 0.14f))
                            .padding(horizontal = 7.dp, vertical = 2.dp)
                    ) {
                        Text(
                            text = "⚡ $currentCredits Credits",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = FontWeight.Bold,
                                fontSize = 11.sp
                            ),
                            color = Color(0xFFA78BFA)
                        )
                    }

                    // ✕ Close to collapse or ⌄ Down to expand
                    Box(
                        modifier = Modifier
                            .size(22.dp)
                            .clip(CircleShape)
                            .background(if (colors.isDark) Color(0xFF1E293B) else Color(0xFFE2E8F0))
                            .clickable { toggleCollapse() },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = if (isCollapsed) Icons.Default.KeyboardArrowDown else Icons.Default.Close,
                            contentDescription = if (isCollapsed) "Expand Quests" else "Close Quests",
                            tint = colors.textSecondary,
                            modifier = Modifier.size(13.dp)
                        )
                    }
                }
            }

            // Animated Collapsible Area: Slim progress line and Quest Chips
            AnimatedVisibility(
                visible = !isCollapsed,
                enter = fadeIn() + expandVertically(),
                exit = fadeOut() + shrinkVertically()
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    // Slim animated progress line
                    LinearProgressIndicator(
                progress = { progress },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(3.5.dp)
                    .clip(RoundedCornerShape(2.dp)),
                color = PrimaryAccent,
                trackColor = if (colors.isDark) Color(0xFF1E293B) else Color(0xFFE2E8F0)
            )

            // Horizontal Scrollable Quest Chips
            LazyRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                contentPadding = PaddingValues(horizontal = 2.dp, vertical = 1.dp)
            ) {
                // 1. Notification (+1 Credit)
                item {
                    SlimQuestChip(
                        icon = Icons.Default.Notifications,
                        iconTint = Color(0xFFA855F7),
                        title = "Notifications",
                        reward = "+1",
                        isClaimed = notifClaimed,
                        actionLabel = if (notifClaimed) "Done" else if (hasNotificationPermission) "Claim" else "Allow",
                        onClick = {
                            if (notifClaimed) return@SlimQuestChip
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
                }

                // 2. Default PDF Reader (+2 Credits)
                item {
                    SlimQuestChip(
                        icon = Icons.Default.PictureAsPdf,
                        iconTint = Color(0xFFF59E0B),
                        title = "Default PDF",
                        reward = "+2",
                        isClaimed = defaultPdfClaimed,
                        actionLabel = if (defaultPdfClaimed) "Done" else if (isDefaultPdf) "Claim" else "Set",
                        onClick = {
                            if (defaultPdfClaimed) return@SlimQuestChip
                            isDefaultPdf = UserTelemetryManager.isDefaultPdfReader(context)
                            if (isDefaultPdf) {
                                val claimed = AiCreditManager.claimDefaultPdfBonus(context)
                                if (claimed) {
                                    defaultPdfClaimed = true
                                    Toast.makeText(context, "🎉 Claimed +2 Free AI Credits!", Toast.LENGTH_SHORT).show()
                                }
                            } else {
                                onOpenDefaultPdfDialog()
                            }
                        }
                    )
                }

                // 3. Rate Us (+3 Credits) with Review Verification status
                val rateActionLabel = when (rateUsStatus) {
                    AiCreditManager.RateUsStatus.CLAIMED -> "Done"
                    AiCreditManager.RateUsStatus.CLAIMABLE -> "Claim"
                    AiCreditManager.RateUsStatus.PENDING_REVIEW -> "In Review"
                    AiCreditManager.RateUsStatus.NOT_STARTED -> "Rate"
                }

                val rateRewardLabel = "+3"

                item {
                    SlimQuestChip(
                        icon = Icons.Default.Star,
                        iconTint = if (rateUsStatus == AiCreditManager.RateUsStatus.CLAIMABLE) Color(0xFF10B981) else Color(0xFFFBBF24),
                        title = "Rate Us",
                        reward = rateRewardLabel,
                        isClaimed = rateUsStatus == AiCreditManager.RateUsStatus.CLAIMED,
                        actionLabel = rateActionLabel,
                        onClick = {
                            when (rateUsStatus) {
                                AiCreditManager.RateUsStatus.CLAIMED -> return@SlimQuestChip
                                AiCreditManager.RateUsStatus.CLAIMABLE -> {
                                    val claimed = AiCreditManager.claimRateUsBonus(context)
                                    if (claimed) {
                                        rateUsClaimed = true
                                        rateUsStatus = AiCreditManager.RateUsStatus.CLAIMED
                                        Toast.makeText(context, "🎉 Review verified! +3 Free AI Credits added!", Toast.LENGTH_LONG).show()
                                    }
                                }
                                AiCreditManager.RateUsStatus.PENDING_REVIEW -> {
                                    val sec = AiCreditManager.getRateUsRemainingSeconds(context)
                                    if (sec <= 0) {
                                        val claimed = AiCreditManager.claimRateUsBonus(context)
                                        if (claimed) {
                                            rateUsClaimed = true
                                            rateUsStatus = AiCreditManager.RateUsStatus.CLAIMED
                                            Toast.makeText(context, "🎉 Review verified! +3 Free AI Credits added!", Toast.LENGTH_LONG).show()
                                        }
                                    } else {
                                        Toast.makeText(
                                            context,
                                            "⭐ Your review is under review. Credits will be added in 3-4 minutes!",
                                            Toast.LENGTH_LONG
                                        ).show()
                                    }
                                }
                                AiCreditManager.RateUsStatus.NOT_STARTED -> {
                                    showRateReviewDialog = true
                                }
                            }
                        }
                    )
                }

                // 4. Refer 1 Friend (+5 Credits)
                val currentUid = FirebaseAuth.getInstance().currentUser?.uid ?: "user"
                item {
                    SlimQuestChip(
                        icon = Icons.Default.Share,
                        iconTint = Color(0xFF10B981),
                        title = if (referralsCount > 0) "Refer ($referralsCount)" else "Referral",
                        reward = "+5",
                        isClaimed = false,
                        actionLabel = "Invite",
                        onClick = {
                            val officialLink = "https://play.google.com/store/apps/details?id=com.xpeartz.zenvora&referrer=utm_source%3Dzenvora%26utm_campaign%3D$currentUid"
                            val shareIntent = Intent().apply {
                                action = Intent.ACTION_SEND
                                putExtra(
                                    Intent.EXTRA_TEXT,
                                    "📄 Read, search, and chat with PDFs using AI on Zenvora!\n\nDownload Zenvora directly on Google Play:\n👉 $officialLink"
                                )
                                type = "text/plain"
                            }
                            context.startActivity(Intent.createChooser(shareIntent, "Refer a Friend & Get +5 Credits"))
                        }
                    )
                }
            }
                }
            }
        }
    }

    // Interactive Review Rating & Confirmation Dialog
    if (showRateReviewDialog) {
        Dialog(
            onDismissRequest = {
                showRateReviewDialog = false
                Toast.makeText(
                    context,
                    "⚠️ You did not submit your review. Submit a review to claim +3 AI Credits.",
                    Toast.LENGTH_SHORT
                ).show()
            }
        ) {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = cardBg,
                border = BorderStroke(1.dp, borderColor),
                shadowElevation = 8.dp
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(22.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Box(
                        modifier = Modifier
                            .size(54.dp)
                            .clip(CircleShape)
                            .background(Color(0xFFFBBF24).copy(alpha = 0.15f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Star,
                            contentDescription = null,
                            tint = Color(0xFFFBBF24),
                            modifier = Modifier.size(28.dp)
                        )
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    Text(
                        text = "Rate Zenvora & Earn +3 Credits",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = colors.textPrimary,
                        textAlign = TextAlign.Center
                    )

                    Spacer(modifier = Modifier.height(6.dp))

                    Text(
                        text = "Your 5-star review on Google Play helps us grow and keeps free AI features alive for everyone!",
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.textSecondary,
                        textAlign = TextAlign.Center
                    )

                    Spacer(modifier = Modifier.height(18.dp))

                    // 5 Clickable Rating Stars
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        for (star in 1..5) {
                            IconButton(
                                onClick = { selectedRatingStars = star },
                                modifier = Modifier.size(36.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Star,
                                    contentDescription = "$star Stars",
                                    tint = if (star <= selectedRatingStars) Color(0xFFFBBF24) else colors.textTertiary.copy(alpha = 0.35f),
                                    modifier = Modifier.size(28.dp)
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(22.dp))

                    // Submit & Cancel Buttons
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedButton(
                            onClick = {
                                showRateReviewDialog = false
                                Toast.makeText(
                                    context,
                                    "⚠️ You did not submit your review. Submit a review to claim +3 AI Credits.",
                                    Toast.LENGTH_SHORT
                                ).show()
                            },
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Text("Cancel", color = colors.textSecondary)
                        }

                        Button(
                            onClick = {
                                showRateReviewDialog = false
                                ReviewPromptManager.openPlayStore(context)
                                AiCreditManager.submitRateUsForReview(context)
                                rateUsStatus = AiCreditManager.RateUsStatus.PENDING_REVIEW
                                remainingWaitSec = AiCreditManager.getRateUsRemainingSeconds(context)
                                Toast.makeText(
                                    context,
                                    "⭐ Review submitted! Status is now Under Review. Credits will be added in 3-4 minutes.",
                                    Toast.LENGTH_LONG
                                ).show()
                            },
                            modifier = Modifier.weight(1.3f),
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = PrimaryAccent)
                        ) {
                            Text("Submit Review", color = Color.White, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SlimQuestChip(
    icon: ImageVector,
    iconTint: Color,
    title: String,
    reward: String,
    isClaimed: Boolean,
    actionLabel: String,
    onClick: () -> Unit
) {
    val colors = ZenvoraTheme.colors
    val chipBg = if (colors.isDark) Color(0xFF1E283E) else Color(0xFFEFF3F8)
    val borderCol = if (isClaimed) Color(0xFF10B981).copy(alpha = 0.4f) else if (colors.isDark) Color(0xFF2B374F) else Color(0xFFDCE2EA)

    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(12.dp))
            .background(chipBg)
            .border(1.dp, borderCol, RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 9.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(7.dp)
    ) {
        // Icon with colored circle
        Box(
            modifier = Modifier
                .size(24.dp)
                .clip(CircleShape)
                .background(iconTint.copy(alpha = 0.15f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = if (isClaimed) Icons.Default.Check else icon,
                contentDescription = null,
                tint = if (isClaimed) Color(0xFF10B981) else iconTint,
                modifier = Modifier.size(13.dp)
            )
        }

        // Title and Reward
        Column {
            Text(
                text = title,
                style = MaterialTheme.typography.bodySmall.copy(
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 11.sp
                ),
                color = colors.textPrimary
            )
            Text(
                text = "$reward Credits",
                style = MaterialTheme.typography.labelSmall.copy(
                    fontWeight = FontWeight.Bold,
                    fontSize = 9.5.sp
                ),
                color = if (isClaimed) Color(0xFF10B981) else PrimaryAccent
            )
        }

        Spacer(modifier = Modifier.width(2.dp))

        // Mini action button/badge
        Box(
            modifier = Modifier
                .clip(RoundedCornerShape(6.dp))
                .background(
                    if (isClaimed) Color(0xFF10B981).copy(alpha = 0.15f)
                    else PrimaryAccent
                )
                .padding(horizontal = 6.dp, vertical = 2.5.dp)
        ) {
            Text(
                text = actionLabel,
                style = MaterialTheme.typography.labelSmall.copy(
                    fontWeight = FontWeight.Bold,
                    fontSize = 9.5.sp
                ),
                color = if (isClaimed) Color(0xFF10B981) else Color.White
            )
        }
    }
}
