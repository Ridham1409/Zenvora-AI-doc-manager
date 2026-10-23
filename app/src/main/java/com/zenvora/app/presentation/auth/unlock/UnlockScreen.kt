package com.zenvora.app.presentation.auth.unlock

import android.widget.Toast
import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Backspace
import androidx.compose.material.icons.filled.Fingerprint
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.zenvora.app.R
import com.zenvora.app.core.designsystem.component.ZenvoraBackground
import com.zenvora.app.core.designsystem.component.ZenvoraBrandLogo
import com.zenvora.app.core.designsystem.component.ZenvoraLogoVariant
import com.zenvora.app.core.designsystem.theme.PrimaryAccent
import com.zenvora.app.core.designsystem.theme.SecondaryAccent
import com.zenvora.app.core.designsystem.theme.ZenvoraTheme
import kotlinx.coroutines.delay

import androidx.fragment.app.FragmentActivity
import com.zenvora.app.core.util.BiometricAuthManager

import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll

@Composable
fun UnlockScreen(
    onUnlockSuccess: () -> Unit,
    onVerifyPin: (String) -> Boolean,
    onForgotPassword: () -> Unit = {},
    isBiometricEnabled: Boolean = true,
    targetPinLength: Int = 6,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val biometricAuthManager = remember { BiometricAuthManager(context) }
    var enteredPin by remember { mutableStateOf("") }
    var failedAttempts by remember { mutableIntStateOf(0) }
    var lockoutSeconds by remember { mutableIntStateOf(0) }
    var isError by remember { mutableStateOf(false) }
    val scrollState = rememberScrollState()

    fun triggerBiometric() {
        if (lockoutSeconds > 0) return
        val activity = context as? FragmentActivity ?: return
        if (biometricAuthManager.isBiometricEnrolled()) {
            biometricAuthManager.authenticate(
                activity = activity,
                title = "Unlock Zenvora",
                subtitle = "Confirm fingerprint or biometric credential",
                negativeButtonText = "Use PIN",
                onSuccess = {
                    onUnlockSuccess()
                },
                onError = { errorMsg ->
                    Toast.makeText(context, errorMsg, Toast.LENGTH_SHORT).show()
                },
                onCancel = {
                    // User opted for PIN
                }
            )
        }
    }

    // Auto-prompt biometric on first appearance if enabled
    LaunchedEffect(Unit) {
        if (isBiometricEnabled && biometricAuthManager.isBiometricEnrolled()) {
            triggerBiometric()
        }
    }

    // Lockout countdown timer
    LaunchedEffect(lockoutSeconds) {
        if (lockoutSeconds > 0) {
            delay(1000)
            lockoutSeconds -= 1
        }
    }

    fun handleDigit(digit: String) {
        if (lockoutSeconds > 0) return
        if (enteredPin.length < targetPinLength) {
            enteredPin += digit
            isError = false
            if (enteredPin.length == targetPinLength) {
                if (onVerifyPin(enteredPin)) {
                    onUnlockSuccess()
                } else {
                    isError = true
                    failedAttempts += 1
                    enteredPin = ""
                    if (failedAttempts >= 5) {
                        lockoutSeconds = 30
                        failedAttempts = 0
                        Toast.makeText(context, "Too many attempts. Locked for 30 seconds.", Toast.LENGTH_SHORT).show()
                    } else {
                        Toast.makeText(context, "Incorrect PIN. Try again.", Toast.LENGTH_SHORT).show()
                    }
                }
            }
        }
    }

    fun handleBackspace() {
        if (lockoutSeconds > 0) return
        if (enteredPin.isNotEmpty()) {
            enteredPin = enteredPin.dropLast(1)
            isError = false
        }
    }

    fun handleBiometricClick() {
        triggerBiometric()
    }

    ZenvoraBackground(modifier = modifier) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .padding(horizontal = 24.dp)
                .padding(top = 16.dp, bottom = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            // Top Section (Stacked Brand Logo + Subtitle)
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(0.30f)
            ) {
                ZenvoraBrandLogo(
                    variant = ZenvoraLogoVariant.STACKED,
                    modifier = Modifier
                        .height(96.dp)
                        .width(130.dp),
                    contentDescription = "Zenvora"
                )

                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = if (lockoutSeconds > 0) {
                        "Locked out. Try again in $lockoutSeconds seconds"
                    } else {
                        "Enter your $targetPinLength-digit master passcode to access your documents"
                    },
                    fontSize = 13.sp,
                    textAlign = TextAlign.Center,
                    color = if (lockoutSeconds > 0) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            // PIN Dots (Center)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(0.12f),
                contentAlignment = Alignment.Center
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    repeat(targetPinLength) { index ->
                        val isFilled = index < enteredPin.length
                        Box(
                            modifier = Modifier
                                .size(16.dp)
                                .clip(CircleShape)
                                .background(
                                    when {
                                        isError -> MaterialTheme.colorScheme.error
                                        isFilled -> PrimaryAccent
                                        else -> MaterialTheme.colorScheme.surfaceVariant
                                    }
                                )
                                .border(
                                    1.dp,
                                    when {
                                        isError -> MaterialTheme.colorScheme.error
                                        isFilled -> PrimaryAccent
                                        else -> MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)
                                    },
                                    CircleShape
                                )
                        )
                    }
                }
            }

            // Keypad Section (Bottom 45%)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(0.46f),
                verticalArrangement = Arrangement.SpaceEvenly,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                val rows = listOf(
                    listOf("1", "2", "3"),
                    listOf("4", "5", "6"),
                    listOf("7", "8", "9")
                )

                rows.forEach { row ->
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(16.dp),
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        row.forEach { digit ->
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(56.dp)
                                    .clip(CircleShape)
                                    .background(MaterialTheme.colorScheme.surface)
                                    .border(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f), CircleShape)
                                    .clickable(enabled = lockoutSeconds == 0) { handleDigit(digit) },
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = digit,
                                    fontSize = 22.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }
                }

                // Row with Biometric, 0, Backspace
                Row(
                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Biometric button
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(56.dp)
                            .clip(CircleShape)
                            .clickable(enabled = isBiometricEnabled && lockoutSeconds == 0) {
                                handleBiometricClick()
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Fingerprint,
                            contentDescription = "Unlock with fingerprint",
                            tint = if (isBiometricEnabled) PrimaryAccent else Color.Transparent,
                            modifier = Modifier.size(28.dp)
                        )
                    }

                    // 0 button
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(56.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.surface)
                            .border(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f), CircleShape)
                            .clickable(enabled = lockoutSeconds == 0) { handleDigit("0") },
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "0",
                            fontSize = 22.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }

                    // Backspace button
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(56.dp)
                            .clip(CircleShape)
                            .clickable(enabled = lockoutSeconds == 0) { handleBackspace() },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.Backspace,
                            contentDescription = "Backspace",
                            tint = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }
            }

            // Forgot Passcode Reset Action (Option B: Google / OTP Account Verification)
            TextButton(
                onClick = onForgotPassword,
                modifier = Modifier.padding(top = 4.dp)
            ) {
                Text(
                    text = "Forgot Passcode? Reset with Google / OTP",
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = PrimaryAccent
                )
            }

            // Bottom Trust Label (Pinned at bottom)
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 8.dp)
            ) {
                Box(
                    modifier = Modifier.fillMaxWidth(),
                    contentAlignment = Alignment.Center
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Lock,
                            contentDescription = null,
                            tint = if (ZenvoraTheme.colors.isDark) Color(0xFF6EE7B7) else Color(0xFF007751),
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = "Your files never leave your phone",
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }
}
