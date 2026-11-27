package com.zenvora.app.presentation.ai

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.PlayCircle
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.google.firebase.auth.FirebaseAuth
import com.zenvora.app.core.ai.AiCreditManager
import com.zenvora.app.core.designsystem.theme.PrimaryAccent
import com.zenvora.app.core.designsystem.theme.SecondaryAccent
import com.zenvora.app.core.designsystem.theme.ZenvoraTheme
import com.zenvora.app.core.monetization.AdMobRewardedManager
import com.zenvora.app.core.util.NetworkAdblockDetector
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.getValue
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.TextButton

@Composable
fun AiCreditRefillDialog(
    onDismissRequest: () -> Unit,
    onCreditAdded: () -> Unit = {}
) {
    val context = LocalContext.current
    val colors = ZenvoraTheme.colors
    val activity = context as? Activity
    var showDnsWarningDialog by remember { mutableStateOf(false) }
    var isAdLoading by remember { mutableStateOf(false) }

    // Proactively preload rewarded ad in memory so it opens instantly with zero delay
    LaunchedEffect(Unit) {
        AdMobRewardedManager.preloadAd(context)
    }

    Dialog(
        onDismissRequest = onDismissRequest,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth(0.92f)
                .clip(RoundedCornerShape(24.dp))
                .border(1.dp, colors.border, RoundedCornerShape(24.dp)),
            color = if (colors.isDark) Color(0xFF0F172A) else Color.White,
            tonalElevation = 8.dp
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(22.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // Top Close button
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End
                ) {
                    IconButton(
                        onClick = onDismissRequest,
                        modifier = Modifier.size(32.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = "Close",
                            tint = colors.textSecondary,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }

                // Header Sparkle Icon
                Box(
                    modifier = Modifier
                        .size(60.dp)
                        .clip(CircleShape)
                        .background(
                            Brush.linearGradient(
                                listOf(PrimaryAccent.copy(alpha = 0.2f), SecondaryAccent.copy(alpha = 0.2f))
                            )
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.AutoAwesome,
                        contentDescription = null,
                        tint = PrimaryAccent,
                        modifier = Modifier.size(32.dp)
                    )
                }

                Spacer(modifier = Modifier.height(14.dp))

                Text(
                    text = "AI Free Limit Reached",
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold,
                    color = colors.textPrimary,
                    textAlign = TextAlign.Center
                )

                Spacer(modifier = Modifier.height(6.dp))

                Text(
                    text = "You have used your 3 free questions with Xpeartz AI. Refill your credits instantly using either option below to continue chatting!",
                    fontSize = 13.sp,
                    color = colors.textSecondary,
                    textAlign = TextAlign.Center,
                    lineHeight = 18.sp
                )

                Spacer(modifier = Modifier.height(20.dp))

                // Option 1: Watch Rewarded Ad (+1 Credit)
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .border(
                            1.dp,
                            PrimaryAccent.copy(alpha = if (isAdLoading) 0.8f else 0.4f),
                            RoundedCornerShape(16.dp)
                        )
                        .clickable(enabled = !isAdLoading) {
                            if (isAdLoading) return@clickable

                            if (NetworkAdblockDetector.isPrivateDnsOrAdBlockActive(context)) {
                                showDnsWarningDialog = true
                                return@clickable
                            }

                            if (activity != null) {
                                isAdLoading = true
                                AdMobRewardedManager.showRewardedAd(
                                    activity = activity,
                                    onRewardEarned = {
                                        isAdLoading = false
                                        AiCreditManager.addCredits(context, AiCreditManager.REWARDED_AD_BONUS)
                                        com.zenvora.app.core.telemetry.UserTelemetryManager.logUserAction(
                                            "REWARDED_AD_COMPLETED",
                                            "Completed rewarded video ad; +1 credit awarded"
                                        )
                                        Toast.makeText(
                                            context,
                                            "🎉 +1 AI Credit added successfully!",
                                            Toast.LENGTH_SHORT
                                        ).show()
                                        onCreditAdded()
                                        onDismissRequest()
                                    },
                                    onAdDismissed = {
                                        isAdLoading = false
                                    },
                                    onAdUnavailable = {
                                        isAdLoading = false
                                        if (NetworkAdblockDetector.isPrivateDnsOrAdBlockActive(context)) {
                                            showDnsWarningDialog = true
                                        } else {
                                            Toast.makeText(
                                                context,
                                                "⚠️ Video ad is currently unavailable. Please disable any ad-blockers / Private DNS and try again.",
                                                Toast.LENGTH_LONG
                                            ).show()
                                        }
                                    }
                                )
                            }
                        },
                    color = if (colors.isDark) Color(0xFF1E293B) else Color(0xFFF1F5F9)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(40.dp)
                                    .clip(CircleShape)
                                    .background(PrimaryAccent.copy(alpha = 0.15f)),
                                contentAlignment = Alignment.Center
                            ) {
                                if (isAdLoading) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(20.dp),
                                        strokeWidth = 2.5.dp,
                                        color = PrimaryAccent
                                    )
                                } else {
                                    Icon(
                                        imageVector = Icons.Default.PlayCircle,
                                        contentDescription = null,
                                        tint = PrimaryAccent,
                                        modifier = Modifier.size(22.dp)
                                    )
                                }
                            }

                            Column {
                                Text(
                                    text = if (isAdLoading) "Opening Video Ad..." else "Watch 1 Short Video Ad",
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = colors.textPrimary
                                )
                                Text(
                                    text = if (isAdLoading) "Please wait a moment" else "Instant +1 AI Question Credit",
                                    fontSize = 11.sp,
                                    color = PrimaryAccent,
                                    fontWeight = FontWeight.Medium
                                )
                            }
                        }

                        if (!isAdLoading) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                                contentDescription = null,
                                tint = colors.textSecondary,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                // Option 2: Refer a Friend via WhatsApp (+5 Credits)
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .border(
                            1.dp,
                            Color(0xFF25D366).copy(alpha = 0.4f),
                            RoundedCornerShape(16.dp)
                        )
                        .clickable {
                            val uid = FirebaseAuth.getInstance().currentUser?.uid ?: "user"
                            val referralText = "⚡ Read, summarize & chat with any PDF using AI with 100% privacy!\n👉 Download Zenvora AI Document Manager: https://play.google.com/store/apps/details?id=com.xpeartz.zenvora&referrer=utm_source%3Dzenvora%26utm_campaign%3D$uid"
                            
                            val whatsappIntent = Intent(Intent.ACTION_SEND).apply {
                                type = "text/plain"
                                setPackage("com.whatsapp")
                                putExtra(Intent.EXTRA_TEXT, referralText)
                            }

                            try {
                                context.startActivity(whatsappIntent)
                            } catch (e: Exception) {
                                // Fallback to general share chooser if WhatsApp is not installed
                                val shareIntent = Intent(Intent.ACTION_SEND).apply {
                                    type = "text/plain"
                                    putExtra(Intent.EXTRA_TEXT, referralText)
                                }
                                context.startActivity(Intent.createChooser(shareIntent, "Share Zenvora via"))
                            }

                            // Fraud-safe referral: credit is awarded ONLY when friend installs & imports 1st document
                            com.zenvora.app.core.telemetry.UserTelemetryManager.logUserAction(
                                "REFERRAL_LINK_SHARED",
                                "Shared referral invite with UID $uid via WhatsApp"
                            )
                            Toast.makeText(
                                context,
                                "🚀 Referral invite shared! You'll receive +5 AI credits once your friend installs Zenvora and imports their first document.",
                                Toast.LENGTH_LONG
                            ).show()
                            onDismissRequest()
                        },
                    color = if (colors.isDark) Color(0xFF1E293B) else Color(0xFFF1F5F9)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(40.dp)
                                    .clip(CircleShape)
                                    .background(Color(0xFF25D366).copy(alpha = 0.15f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Share,
                                    contentDescription = null,
                                    tint = Color(0xFF25D366),
                                    modifier = Modifier.size(20.dp)
                                )
                            }

                            Column {
                                Text(
                                    text = "Share on WhatsApp",
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = colors.textPrimary
                                )
                                Text(
                                    text = "Get +5 Credits for 1 Friend",
                                    fontSize = 11.sp,
                                    color = Color(0xFF25D366),
                                    fontWeight = FontWeight.Medium
                                )
                            }
                        }

                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                            contentDescription = null,
                            tint = colors.textSecondary,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(18.dp))

                Text(
                    text = "Zero Cloud Leak: All questions remain 100% private and on-device.",
                    fontSize = 10.sp,
                    color = colors.textSecondary.copy(alpha = 0.7f),
                    textAlign = TextAlign.Center
                )
            }
        }
    }

    if (showDnsWarningDialog) {
        AlertDialog(
            onDismissRequest = { showDnsWarningDialog = false },
            title = {
                Text(
                    text = "⚠️ Private DNS / Ad-Blocker Active",
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    color = colors.textPrimary
                )
            },
            text = {
                Text(
                    text = "Rewarded video ads cannot load because Private DNS or an ad-blocker is currently enabled on your phone.\n\nTo unlock free AI credits with ads:\n1. Open Android Settings\n2. Go to Connections > More connection settings\n3. Set 'Private DNS' to 'Off'\n4. Return here to watch the ad and claim your credit!",
                    fontSize = 13.sp,
                    color = colors.textSecondary,
                    lineHeight = 18.sp
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showDnsWarningDialog = false
                        try {
                            val intent = Intent(android.provider.Settings.ACTION_WIRELESS_SETTINGS).apply {
                                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                            }
                            context.startActivity(intent)
                        } catch (e: Exception) {
                            try {
                                context.startActivity(Intent(android.provider.Settings.ACTION_SETTINGS).apply {
                                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                })
                            } catch (_: Exception) {}
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = PrimaryAccent)
                ) {
                    Text("Open Settings")
                }
            },
            dismissButton = {
                TextButton(onClick = { showDnsWarningDialog = false }) {
                    Text("Cancel")
                }
            }
        )
    }
}
