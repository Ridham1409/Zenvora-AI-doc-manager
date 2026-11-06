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
import androidx.compose.material.icons.filled.Schedule
import kotlinx.coroutines.delay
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
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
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
    var referralsCount by remember { mutableIntStateOf(0) }
    var unclaimedReferrals by remember { mutableIntStateOf(AiCreditManager.getUnclaimedReferralCount(context)) }
    var showQuestsCompletedDialog by remember { mutableStateOf(false) }
    val questPrefs = remember { context.getSharedPreferences("zenvora_quest_prefs", Context.MODE_PRIVATE) }
    var referralClaimed by remember {
        mutableStateOf(AiCreditManager.isReferralBonusClaimed(context))
    }
    var isCollapsed by remember { mutableStateOf(questPrefs.getBoolean("is_quest_bar_collapsed", false)) }
    val toggleCollapse: () -> Unit = {
        val next = !isCollapsed
        isCollapsed = next
        questPrefs.edit().putBoolean("is_quest_bar_collapsed", next).apply()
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

    LaunchedEffect(currentCredits) {
        defaultPdfClaimed = AiCreditManager.isDefaultPdfBonusClaimed(context)
        isDefaultPdf = UserTelemetryManager.isDefaultPdfReader(context)
        notifClaimed = AiCreditManager.isNotificationBonusClaimed(context)
        rateUsClaimed = AiCreditManager.isRateUsBonusClaimed(context)
        rateUsStatus = AiCreditManager.getRateUsStatus(context)
        referralClaimed = AiCreditManager.isReferralBonusClaimed(context)
        unclaimedReferrals = AiCreditManager.getUnclaimedReferralCount(context)
    }

    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                hasNotificationPermission = NotificationManagerCompat.from(context).areNotificationsEnabled()
                isDefaultPdf = UserTelemetryManager.isDefaultPdfReaderStrict(context) || UserTelemetryManager.isDefaultPdfReader(context)
                defaultPdfClaimed = AiCreditManager.isDefaultPdfBonusClaimed(context)
                notifClaimed = AiCreditManager.isNotificationBonusClaimed(context)
                rateUsClaimed = AiCreditManager.isRateUsBonusClaimed(context)
                rateUsStatus = AiCreditManager.getRateUsStatus(context)
                }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    LaunchedEffect(rateUsStatus) {
        if (rateUsStatus == AiCreditManager.RateUsStatus.PENDING_REVIEW) {
            while (rateUsStatus == AiCreditManager.RateUsStatus.PENDING_REVIEW) {
                delay(8000L)
                val nextStatus = AiCreditManager.getRateUsStatus(context)
                if (nextStatus != rateUsStatus) {
                    rateUsStatus = nextStatus
                }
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
    if (referralClaimed) completedCount++

    // If all quests are completed, mark as permanently hidden and do not render
    val isAllCompleted = AiCreditManager.isAllQuestsCompleted(context) || completedCount >= totalQuests
    if (isAllCompleted) {
        LaunchedEffect(Unit) {
            AiCreditManager.setAllQuestsCompleted(context)
        }
        return
    }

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
                val isStrictDefault = UserTelemetryManager.isDefaultPdfReaderStrict(context) || isDefaultPdf
                val canClaimDefault = isStrictDefault && !defaultPdfClaimed

                item {
                    SlimQuestChip(
                        icon = Icons.Default.PictureAsPdf,
                        iconTint = Color(0xFFF59E0B),
                        title = "Default PDF",
                        reward = "+2",
                        isClaimed = defaultPdfClaimed,
                        actionLabel = if (defaultPdfClaimed) "Done" else if (canClaimDefault) "Claim" else "Set",
                        onClick = {
                            if (defaultPdfClaimed) return@SlimQuestChip
                            if (canClaimDefault) {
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

                // 3. Rate Zenvora on Google Play (+3 Credits)
                item {
                    val isClaimed = rateUsClaimed || rateUsStatus == AiCreditManager.RateUsStatus.CLAIMED
                    val isPending = !isClaimed && rateUsStatus == AiCreditManager.RateUsStatus.PENDING_REVIEW
                    val isClaimable = !isClaimed && rateUsStatus == AiCreditManager.RateUsStatus.CLAIMABLE

                    SlimQuestChip(
                        icon = if (isPending) Icons.Default.Schedule else Icons.Default.Star,
                        iconTint = if (isClaimed) Color(0xFF10B981) else if (isPending) Color(0xFF38BDF8) else Color(0xFFFBBF24),
                        title = if (isPending) "In Review" else "Rate App",
                        reward = "+3",
                        isClaimed = isClaimed,
                        actionLabel = when {
                            isClaimed -> "Done"
                            isClaimable -> "Claim"
                            isPending -> "Checking"
                            else -> "Rate"
                        },
                        onClick = {
                            when {
                                isClaimed -> {
                                    Toast.makeText(context, "✅ You have already claimed your +3 rating bonus!", Toast.LENGTH_SHORT).show()
                                }
                                isClaimable -> {
                                    val claimed = AiCreditManager.claimRateUsBonus(context)
                                    if (claimed) {
                                        rateUsClaimed = true
                                        rateUsStatus = AiCreditManager.RateUsStatus.CLAIMED
                                        Toast.makeText(context, "🎉 Thank you for reviewing Zenvora! +3 Free AI Credits added!", Toast.LENGTH_LONG).show()
                                    }
                                }
                                isPending -> {
                                    // User re-clicked while under review! Re-open official Play Store page so they can write or edit review!
                                    val activity = context as? android.app.Activity
                                    if (activity != null) {
                                        ReviewPromptManager.openOfficialReviewOrPlayStore(activity)
                                    } else {
                                        ReviewPromptManager.openPlayStore(context)
                                    }
                                    Toast.makeText(
                                        context,
                                        "⏳ Your review is under verification. Opening Google Play to write or edit your review...",
                                        Toast.LENGTH_LONG
                                    ).show()
                                }
                                else -> {
                                    val activity = context as? android.app.Activity
                                    if (activity != null) {
                                        ReviewPromptManager.openOfficialReviewOrPlayStore(activity)
                                    } else {
                                        ReviewPromptManager.openPlayStore(context)
                                    }
                                    AiCreditManager.markRateUsInitiated(context)
                                    rateUsStatus = AiCreditManager.RateUsStatus.PENDING_REVIEW
                                    Toast.makeText(
                                        context,
                                        "⭐ Thank you! Your review is now under verification.",
                                        Toast.LENGTH_LONG
                                    ).show()
                                }
                            }
                        }
                    )
                }

                // 4. Refer Friends (+5 Credits per friend)
                val canClaimReferral = unclaimedReferrals > 0 || (!referralClaimed && referralsCount > 0)
                val isReferralDone = referralClaimed && unclaimedReferrals == 0

                item {
                    SlimQuestChip(
                        icon = if (canClaimReferral) Icons.Default.AutoAwesome else Icons.Default.Share,
                        iconTint = if (canClaimReferral) Color(0xFFFBBF24) else if (isReferralDone) Color(0xFF10B981) else Color(0xFF10B981),
                        title = if (canClaimReferral) "Friend Joined!" else if (referralsCount > 0) "Refer ($referralsCount)" else "Referral",
                        reward = "+5",
                        isClaimed = isReferralDone,
                        actionLabel = when {
                            canClaimReferral -> "Claim"
                            isReferralDone -> "Invite"
                            else -> "Invite"
                        },
                        onClick = {
                            when {
                                canClaimReferral -> {
                                    val claimed = AiCreditManager.claimReferralBonus(context)
                                    if (claimed) {
                                        referralClaimed = true
                                        val newUnclaimed = (unclaimedReferrals - 1).coerceAtLeast(0)
                                        unclaimedReferrals = newUnclaimed
                                        AiCreditManager.setUnclaimedReferralCount(context, newUnclaimed)
                                        val uid = FirebaseAuth.getInstance().currentUser?.uid
                                        if (uid != null) {
                                            FirebaseFirestore.getInstance().collection("users").document(uid)
                                                .update("unclaimedReferralRewardsCount", com.google.firebase.firestore.FieldValue.increment(-1))
                                        }
                                        showQuestsCompletedDialog = true
                                        com.zenvora.app.core.notification.NotificationCenter.initialize(context)
                                        com.zenvora.app.core.notification.NotificationCenter.addNotification(
                                            "🎉 Referral Reward Claimed!",
                                            "You have claimed +5 Free AI Credits for referring a friend!",
                                            "quest"
                                        )
                                        Toast.makeText(context, "🎉 Friend referral verified! +5 Free AI Credits added!", Toast.LENGTH_LONG).show()
                                    }
                                }
                                else -> {
                                    // Invite action: ONLY shares link. NO credits awarded! NO quest completion!
                                    val currentUser = FirebaseAuth.getInstance().currentUser
                                    val currentUid = currentUser?.uid ?: "user"
                                    val currentName = currentUser?.displayName?.takeIf { it.isNotBlank() } ?: "A friend"
                                    val officialLink = "https://play.google.com/store/apps/details?id=com.xpeartz.zenvora&referrer=utm_source%3Dzenvora%26utm_campaign%3D${currentUid}%26utm_content%3D${android.net.Uri.encode(currentName)}"
                                    val shareIntent = Intent().apply {
                                        action = Intent.ACTION_SEND
                                        putExtra(
                                            Intent.EXTRA_TEXT,
                                            "📄 Read, search, and chat with PDFs using AI on Zenvora!\n\nDownload Zenvora directly on Google Play:\n👉 $officialLink"
                                        )
                                        type = "text/plain"
                                    }
                                    context.startActivity(Intent.createChooser(shareIntent, "Refer a Friend & Earn +5 Credits"))
                                    Toast.makeText(context, "📤 Invite link ready to share! When your friend joins, your +5 credits will unlock.", Toast.LENGTH_LONG).show()
                                }
                            }
                        }
                    )
                }
            }
        }
    }
}
}
    // Quests Completed Celebration Dialog with Special Future Offer Slot
    if (showQuestsCompletedDialog) {
        Dialog(onDismissRequest = { showQuestsCompletedDialog = false }) {
            Card(
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(containerColor = colors.surface),
                border = BorderStroke(1.5.dp, Color(0xFFFBBF24)),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(60.dp)
                            .clip(CircleShape)
                            .background(Color(0xFFFBBF24).copy(alpha = 0.15f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.AutoAwesome,
                            contentDescription = null,
                            tint = Color(0xFFFBBF24),
                            modifier = Modifier.size(32.dp)
                        )
                    }

                    Text(
                        text = "🎉 Quests Completed!",
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                        color = colors.textPrimary,
                        textAlign = TextAlign.Center
                    )

                    Text(
                        text = "Successfully completed your all progress bar quests! You have unlocked your full progress bar bonus (+5 Credits).",
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.textSecondary,
                        textAlign = TextAlign.Center
                    )

                    // Special Future Offer Slot (Easily editable by developer)
                    Card(
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = if (colors.isDark) Color(0xFF1E283E) else Color(0xFFEFF6FF)
                        ),
                        border = BorderStroke(1.dp, PrimaryAccent.copy(alpha = 0.35f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Star,
                                    contentDescription = null,
                                    tint = Color(0xFFF59E0B),
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = "🔥 Special Limited Offer",
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                    color = PrimaryAccent
                                )
                            }
                            Text(
                                text = "Get 1 Full Year of Unlimited Zenvora AI for just ₹99!",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                color = colors.textPrimary,
                                textAlign = TextAlign.Center
                            )
                            Text(
                                text = "Unlimited PDF summaries, deep semantic search, and zero ads.",
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.textSecondary,
                                textAlign = TextAlign.Center
                            )
                        }
                    }

                    Button(
                        onClick = {
                            showQuestsCompletedDialog = false
                        },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = PrimaryAccent)
                    ) {
                        Text("Continue", color = Color.White, fontWeight = FontWeight.Bold)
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
