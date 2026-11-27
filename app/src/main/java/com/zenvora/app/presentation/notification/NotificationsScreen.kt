package com.zenvora.app.presentation.notification

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.Alarm
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.DoneAll
import androidx.compose.material.icons.filled.Lightbulb
import androidx.compose.material.icons.filled.NotificationsNone
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Security
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.style.TextOverflow
import coil3.compose.AsyncImage
import com.zenvora.app.core.designsystem.component.bouncyClick
import com.zenvora.app.core.reminder.DocumentExpiryEntryPoint
import com.zenvora.app.data.local.db.entity.DocumentReminderEntity
import dagger.hilt.android.EntryPointAccessors
import java.util.concurrent.TimeUnit
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Surface
import androidx.compose.material3.TextButton
import android.content.Intent
import android.net.Uri
import androidx.compose.ui.platform.LocalContext
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.zenvora.app.R
import com.zenvora.app.core.designsystem.component.ZenvoraBackground
import com.zenvora.app.core.designsystem.theme.LocalZenvoraColors
import com.zenvora.app.core.notification.InAppNotification
import com.zenvora.app.core.notification.NotificationCenter
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Dedicated Full-Screen Notification Center for Zenvora.
 *
 * Provides a clean, distraction-free inbox for all document status updates,
 * tips, security alerts, and system announcements.
 */
@Composable
fun NotificationsScreen(
    onNavigateBack: () -> Unit,
    onOpenReminders: () -> Unit = {},
    onOpenChecklists: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val colors = LocalZenvoraColors.current
    val context = LocalContext.current
    val notifications by NotificationCenter.notifications.collectAsState()
    val unreadCount by NotificationCenter.unreadCount.collectAsState()

    val entryPoint = remember(context) {
        EntryPointAccessors.fromApplication(context.applicationContext, DocumentExpiryEntryPoint::class.java)
    }
    val reminders by remember(entryPoint) { entryPoint.reminderDao().getActiveReminders() }
        .collectAsState(initial = emptyList())
    var selectedTab by rememberSaveable { mutableIntStateOf(0) }

    androidx.compose.runtime.LaunchedEffect(Unit) {
        NotificationCenter.reload(context)
        NotificationCenter.syncFromCloud(context)
    }

    ZenvoraBackground(
        modifier = modifier.fillMaxSize()
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
        ) {
            // Top App Bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f, fill = false)
                ) {
                    // Back Arrow Button with 44dp frosted touch target
                    Box(
                        modifier = Modifier
                            .size(42.dp)
                            .clip(CircleShape)
                            .background(
                                if (colors.isDark) {
                                    Brush.verticalGradient(listOf(Color(0x33FFFFFF), Color(0x1AFFFFFF)))
                                } else {
                                    Brush.verticalGradient(listOf(Color(0x66FFFFFF), Color(0x38FFFFFF)))
                                }
                            )
                            .clickable(onClick = onNavigateBack),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back",
                            tint = colors.textPrimary,
                            modifier = Modifier.size(20.dp)
                        )
                    }

                    Spacer(modifier = Modifier.width(12.dp))

                    Text(
                        text = "Notifications",
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Bold,
                        color = colors.textPrimary
                    )

                    if (unreadCount > 0) {
                        Spacer(modifier = Modifier.width(8.dp))
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(12.dp))
                                .background(Color(0xFFEF4444))
                                .padding(horizontal = 7.dp, vertical = 2.dp)
                        ) {
                            Text(
                                text = if (unreadCount > 9) "9+" else "$unreadCount",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color.White
                            )
                        }
                    }
                }

                // Actions: Mark all as read & Clear All
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    if (notifications.any { !it.isRead }) {
                        Surface(
                            onClick = { NotificationCenter.markAllAsRead() },
                            shape = RoundedCornerShape(18.dp),
                            color = colors.primary.copy(alpha = 0.12f),
                            border = BorderStroke(1.dp, colors.primary.copy(alpha = 0.3f))
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.DoneAll,
                                    contentDescription = "Mark all as read",
                                    tint = colors.primary,
                                    modifier = Modifier.size(15.dp)
                                )
                                Text(
                                    text = "Read All",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = colors.primary
                                )
                            }
                        }
                    }
                }
            }

            HorizontalDivider(
                color = colors.textSecondary.copy(alpha = 0.08f),
                thickness = 1.dp
            )

            // Segmented Toggle: Notifications | Reminders
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = colors.surfaceVariant.copy(alpha = if (colors.isDark) 0.55f else 0.7f),
                border = BorderStroke(1.dp, colors.textSecondary.copy(alpha = 0.14f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 10.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(4.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    listOf(
                        "Notifications (${notifications.size})",
                        "Reminders (${reminders.size})"
                    ).forEachIndexed { idx, label ->
                        val active = selectedTab == idx
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = if (active) colors.primary else Color.Transparent,
                            modifier = Modifier
                                .weight(1f)
                                .bouncyClick(scaleDown = 0.97f) { selectedTab = idx }
                        ) {
                            Box(
                                modifier = Modifier.padding(vertical = 8.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = label,
                                    fontSize = 13.sp,
                                    fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                                    color = if (active) Color.White else colors.textSecondary
                                )
                            }
                        }
                    }
                }
            }

            if (selectedTab == 1) {
                if (reminders.isEmpty()) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 32.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Alarm,
                                contentDescription = null,
                                tint = colors.primary,
                                modifier = Modifier.size(42.dp)
                            )
                            Text(
                                text = "No Active Expiry Reminders",
                                fontSize = 17.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = colors.textPrimary
                            )
                            Text(
                                text = "Scan or add reminders for Driving Licence, PUC, Insurance or Passport so Zenvora alerts you on time.",
                                fontSize = 13.sp,
                                color = colors.textSecondary,
                                textAlign = androidx.compose.ui.text.style.TextAlign.Center
                            )
                            Button(
                                onClick = onOpenReminders,
                                shape = RoundedCornerShape(12.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = colors.primary)
                            ) {
                                Text("Open My Reminders", color = Color.White, fontWeight = FontWeight.SemiBold)
                            }
                        }
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        items(reminders, key = { it.id }) { reminder ->
                            NotificationTabReminderCard(
                                reminder = reminder,
                                onClick = onOpenReminders
                            )
                        }
                    }
                }
            } else if (notifications.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 32.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Box(
                            modifier = Modifier
                                .size(72.dp)
                                .clip(CircleShape)
                                .background(colors.surfaceVariant.copy(alpha = 0.5f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.NotificationsNone,
                                contentDescription = null,
                                tint = colors.textSecondary,
                                modifier = Modifier.size(36.dp)
                            )
                        }
                        Spacer(modifier = Modifier.height(16.dp))
                        Text(
                            text = "No Notifications",
                            fontSize = 17.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = colors.textPrimary
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "You're all caught up! New document reminders and announcements will appear here.",
                            fontSize = 13.sp,
                            color = colors.textSecondary,
                            textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                            lineHeight = 18.sp
                        )
                    }
                }
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(notifications, key = { it.id }) { notif ->
                        NotificationScreenItemCard(
                            notification = notif,
                            onDelete = { NotificationCenter.deleteNotification(notif.id) },
                            onMarkRead = {
                                if (!notif.isRead) {
                                    NotificationCenter.markAsRead(notif.id)
                                }
                            },
                            onOpenReminders = onOpenReminders,
                            onOpenChecklists = onOpenChecklists
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun NotificationScreenItemCard(
    notification: InAppNotification,
    onDelete: () -> Unit,
    onMarkRead: () -> Unit,
    onOpenReminders: () -> Unit = {},
    onOpenChecklists: () -> Unit = {}
) {
    val colors = LocalZenvoraColors.current
    val sdf = SimpleDateFormat("dd MMM, hh:mm a", Locale.getDefault())
    val dateStr = sdf.format(Date(notification.timestamp))

    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (notification.isRead) colors.surfaceVariant.copy(alpha = 0.42f)
            else colors.surfaceVariant
        ),
        border = BorderStroke(
            width = 1.dp,
            color = if (!notification.isRead) colors.primary.copy(alpha = 0.35f)
            else colors.textSecondary.copy(alpha = 0.08f)
        ),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onMarkRead)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
        ) {
            // Header Row: Category Icon + Title + Unread Dot + Top-Right Delete Action
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(CircleShape)
                        .background(
                            when (notification.type) {
                                "security" -> Color(0xFF10B981).copy(alpha = 0.15f)
                                "tip" -> Color(0xFFF59E0B).copy(alpha = 0.15f)
                                else -> colors.primary.copy(alpha = 0.15f)
                            }
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    when (notification.type) {
                        "security" -> Icon(
                            imageVector = Icons.Default.Security,
                            contentDescription = null,
                            tint = Color(0xFF10B981),
                            modifier = Modifier.size(19.dp)
                        )
                        "tip" -> Icon(
                            imageVector = Icons.Default.Lightbulb,
                            contentDescription = null,
                            tint = Color(0xFFF59E0B),
                            modifier = Modifier.size(19.dp)
                        )
                        else -> Icon(
                            painter = painterResource(id = R.drawable.ic_notification_bell),
                            contentDescription = null,
                            tint = colors.primary,
                            modifier = Modifier.size(19.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.width(12.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        if (!notification.isRead) {
                            Box(
                                modifier = Modifier
                                    .size(7.dp)
                                    .clip(CircleShape)
                                    .background(colors.primary)
                            )
                        }
                        Text(
                            text = notification.title,
                            fontSize = 14.5.sp,
                            fontWeight = if (notification.isRead) FontWeight.SemiBold else FontWeight.Bold,
                            color = colors.textPrimary,
                            maxLines = 2
                        )
                    }
                    Text(
                        text = dateStr,
                        fontSize = 10.5.sp,
                        color = colors.textSecondary.copy(alpha = 0.65f)
                    )
                }

                IconButton(
                    onClick = onDelete,
                    modifier = Modifier.size(32.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.DeleteOutline,
                        contentDescription = "Delete notification",
                        tint = colors.textSecondary.copy(alpha = 0.6f),
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            // Rich Image / Banner Block (Optional from Admin Campaign)
            if (!notification.imageUrl.isNullOrBlank()) {
                Spacer(modifier = Modifier.height(10.dp))
                AsyncImage(
                    model = notification.imageUrl,
                    contentDescription = notification.title,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(if (notification.bannerStyle == "banner") 148.dp else 185.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(colors.surfaceVariant)
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Notification Message Body
            Text(
                text = notification.message,
                fontSize = 13.sp,
                color = colors.textSecondary,
                lineHeight = 19.sp
            )

            // Bottom Action Row: Cleanly Aligned Action CTA
            if (!notification.buttonText.isNullOrBlank()) {
                Spacer(modifier = Modifier.height(12.dp))
                val context = LocalContext.current
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End
                ) {
                    Button(
                        onClick = {
                            onMarkRead()
                            val target = notification.targetUrl
                            if (!target.isNullOrBlank()) {
                                if (target == "zenvora://settings/default_pdf") {
                                    com.zenvora.app.core.telemetry.UserTelemetryManager.openDefaultPdfSettings(context)
                                } else if (target == "zenvora://reminders") {
                                    onOpenReminders()
                                } else if (target == "zenvora://checklists") {
                                    onOpenChecklists()
                                } else if (target == "market://details?id=com.xpeartz.zenvora" || target.startsWith("https://play.google.com/")) {
                                    com.zenvora.app.core.util.ReviewPromptManager.openPlayStore(context)
                                } else if (com.zenvora.app.core.security.UriSecurityValidator.isSafeActionUrl(target)) {
                                    try {
                                        context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(target)).apply {
                                            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                        })
                                    } catch (_: Exception) {}
                                }
                            }
                        },
                        shape = RoundedCornerShape(10.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = colors.primary),
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
                        modifier = Modifier.height(34.dp)
                    ) {
                        Text(
                            text = notification.buttonText,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = Color.White
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.OpenInNew,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(14.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun NotificationTabReminderCard(
    reminder: DocumentReminderEntity,
    onClick: () -> Unit
) {
    val colors = LocalZenvoraColors.current
    val diffMs = reminder.expiryTimestamp - System.currentTimeMillis()
    val daysLeft = TimeUnit.MILLISECONDS.toDays(diffMs)
    val urgencyColor = when {
        diffMs < 0L || daysLeft <= 3L -> Color(0xFFEF4444)
        daysLeft <= 15L -> Color(0xFFF59E0B)
        else -> Color(0xFF10B981)
    }
    val statusText = when {
        diffMs < 0L -> "Expired"
        daysLeft == 0L -> "Expires Today"
        daysLeft == 1L -> "Tomorrow"
        else -> "$daysLeft days left"
    }
    val dateStr = SimpleDateFormat("dd MMM yyyy", Locale.getDefault()).format(Date(reminder.expiryTimestamp))

    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = colors.surfaceVariant.copy(alpha = 0.72f)),
        border = BorderStroke(1.dp, urgencyColor.copy(alpha = 0.25f)),
        modifier = Modifier
            .fillMaxWidth()
            .bouncyClick(scaleDown = 0.97f, onClick = onClick)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(urgencyColor.copy(alpha = 0.14f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.Schedule,
                    contentDescription = null,
                    tint = urgencyColor,
                    modifier = Modifier.size(20.dp)
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = reminder.documentTitle,
                    fontSize = 14.5.sp,
                    fontWeight = FontWeight.Bold,
                    color = colors.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "${reminder.reminderType.replace("_", " ")} • $dateStr",
                    fontSize = 11.5.sp,
                    color = colors.textSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Surface(
                shape = RoundedCornerShape(8.dp),
                color = urgencyColor.copy(alpha = 0.15f)
            ) {
                Text(
                    text = statusText,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    color = urgencyColor,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                )
            }
        }
    }
}
