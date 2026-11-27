package com.zenvora.app.presentation.auth.unlock

import com.zenvora.app.core.designsystem.component.bouncyClick
import androidx.compose.ui.graphics.Brush
import android.app.Activity
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.offset
import androidx.compose.ui.unit.min
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Backspace
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Fingerprint
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.MailOutline
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import com.google.android.gms.auth.api.signin.GoogleSignIn
import com.google.android.gms.auth.api.signin.GoogleSignInOptions
import com.google.android.gms.common.api.ApiException
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.GoogleAuthProvider
import com.zenvora.app.core.util.AuthPreferenceManager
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
    onResetPinWithGoogle: () -> Unit = {},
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
    val shakeOffset = remember { Animatable(0f) }

    LaunchedEffect(isError) {
        if (isError) {
            repeat(3) {
                shakeOffset.animateTo(14f, animationSpec = tween(40))
                shakeOffset.animateTo(-14f, animationSpec = tween(40))
            }
            shakeOffset.animateTo(0f, animationSpec = tween(40))
        }
    }

    var showRecoveryGuide by remember { mutableStateOf(false) }
    var isVerifyingGoogle by remember { mutableStateOf(false) }
    var recoveryError by remember { mutableStateOf<String?>(null) }

    val storedEmail = remember {
        AuthPreferenceManager.getLastGoogleEmail(context)
            ?: FirebaseAuth.getInstance().currentUser?.email?.takeIf { it.isNotBlank() }?.also {
                AuthPreferenceManager.saveLastGoogleEmail(context, it)
            }
    }
    val maskedEmail = remember(storedEmail) {
        if (!storedEmail.isNullOrBlank()) {
            AuthPreferenceManager.getMaskedGoogleEmail(context) ?: storedEmail
        } else null
    }

    val serverClientId = remember {
        val fromPkg = try {
            val resId = context.resources.getIdentifier("default_web_client_id", "string", context.packageName)
            if (resId != 0) context.getString(resId) else null
        } catch (_: Exception) { null }
        val fromApp = if (fromPkg.isNullOrBlank() || fromPkg.contains("demo") || fromPkg.contains("mock")) {
            try {
                val resId = context.resources.getIdentifier("default_web_client_id", "string", "com.zenvora.app")
                if (resId != 0) context.getString(resId) else null
            } catch (_: Exception) { null }
        } else fromPkg
        if (!fromApp.isNullOrBlank() && !fromApp.contains("demo") && !fromApp.contains("mock")) {
            fromApp.trim()
        } else {
            "199365697765-bj5dp6upmagspver2v801r46seuqrq5u.apps.googleusercontent.com"
        }
    }

    val googleSignInClient = remember(serverClientId) {
        try {
            val gso = GoogleSignInOptions.Builder(GoogleSignInOptions.DEFAULT_SIGN_IN)
                .requestIdToken(serverClientId)
                .requestEmail()
                .build()
            GoogleSignIn.getClient(context, gso)
        } catch (_: Exception) {
            null
        }
    }

    val googleRecoveryLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_CANCELED && result.data == null) {
            isVerifyingGoogle = false
            return@rememberLauncherForActivityResult
        }
        try {
            val account = GoogleSignIn.getSignedInAccountFromIntent(result.data).getResult(ApiException::class.java)
            val pickedEmail = account?.email?.trim()
            val idToken = account?.idToken
            if (pickedEmail.isNullOrBlank() || idToken.isNullOrBlank()) {
                isVerifyingGoogle = false
                recoveryError = "Could not verify Google account. Please try again."
                return@rememberLauncherForActivityResult
            }

            if (!storedEmail.isNullOrBlank() && !pickedEmail.equals(storedEmail, ignoreCase = true)) {
                isVerifyingGoogle = false
                googleSignInClient?.signOut()
                recoveryError = "Wrong Google account selected ($pickedEmail). Please sign in with $maskedEmail."
                return@rememberLauncherForActivityResult
            }

            val credential = GoogleAuthProvider.getCredential(idToken, null)
            FirebaseAuth.getInstance().signInWithCredential(credential)
                .addOnSuccessListener {
                    AuthPreferenceManager.saveLastGoogleEmail(context, pickedEmail)
                    isVerifyingGoogle = false
                    showRecoveryGuide = false
                    recoveryError = null
                    onResetPinWithGoogle()
                }
                .addOnFailureListener { e ->
                    isVerifyingGoogle = false
                    recoveryError = e.localizedMessage ?: "Google verification failed. Check internet connection."
                }
        } catch (e: ApiException) {
            isVerifyingGoogle = false
            if (e.statusCode != 12501) {
                recoveryError = "Google verification failed (Code ${e.statusCode})."
            }
        }
    }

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
                    modifier = Modifier.offset(x = shakeOffset.value.dp),
                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    repeat(targetPinLength) { index ->
                        val isFilled = index < enteredPin.length
                        val dotSize by animateDpAsState(
                            targetValue = if (isFilled) 18.dp else 14.dp,
                            animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy),
                            label = "dotSize"
                        )
                        Box(
                            modifier = Modifier
                                .size(dotSize)
                                .clip(CircleShape)
                                .background(
                                    when {
                                        isError -> MaterialTheme.colorScheme.error
                                        isFilled -> PrimaryAccent
                                        else -> MaterialTheme.colorScheme.surfaceVariant
                                    }
                                )
                                .border(
                                    1.2.dp,
                                    when {
                                        isError -> MaterialTheme.colorScheme.error
                                        isFilled -> PrimaryAccent
                                        else -> MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
                                    },
                                    CircleShape
                                )
                        )
                    }
                }
            }

            val subLetters = mapOf(
                "1" to "",
                "2" to "A B C",
                "3" to "D E F",
                "4" to "G H I",
                "5" to "J K L",
                "6" to "M N O",
                "7" to "P Q R S",
                "8" to "T U V",
                "9" to "W X Y Z",
                "0" to "+"
            )

            // Keypad Section (Bottom 48% with responsive circular Apple-style buttons)
            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(0.48f),
                contentAlignment = Alignment.Center
            ) {
                val buttonSize = min(74.dp, (maxWidth - 56.dp) / 3)

                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    val rows = listOf(
                        listOf("1", "2", "3"),
                        listOf("4", "5", "6"),
                        listOf("7", "8", "9")
                    )

                    val isDark = ZenvoraTheme.colors.isDark
                    val keyShape = CircleShape

                    val keyBodyBrush = if (isDark) {
                        Brush.verticalGradient(listOf(Color(0x3325334D), Color(0x2016233B)))
                    } else {
                        Brush.verticalGradient(listOf(Color(0xF5FFFFFF), Color(0x66E2E8F0)))
                    }

                    val keyBorderBrush = if (isDark) {
                        Brush.verticalGradient(listOf(Color(0x3364748B), Color(0x18475569)))
                    } else {
                        Brush.verticalGradient(listOf(Color(0xF0FFFFFF), Color(0x5094A3B8)))
                    }

                    rows.forEach { row ->
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(18.dp, Alignment.CenterHorizontally),
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            row.forEach { digit ->
                                Box(
                                    modifier = Modifier
                                        .size(buttonSize)
                                        .clip(keyShape)
                                        .background(keyBodyBrush)
                                        .border(1.2.dp, keyBorderBrush, keyShape)
                                        .bouncyClick(scaleDown = 0.88f, enabled = lockoutSeconds == 0) { handleDigit(digit) },
                                    contentAlignment = Alignment.Center
                                ) {
                                    Column(
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.Center
                                    ) {
                                        Text(
                                            text = digit,
                                            fontSize = 24.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                        val letters = subLetters[digit] ?: ""
                                        if (letters.isNotBlank()) {
                                            Text(
                                                text = letters,
                                                fontSize = 9.sp,
                                                fontWeight = FontWeight.Medium,
                                                letterSpacing = 1.sp,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // Row with Biometric, 0, Backspace
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(18.dp, Alignment.CenterHorizontally),
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        // Biometric button
                        Box(
                            modifier = Modifier
                                .size(buttonSize)
                                .clip(keyShape)
                                .bouncyClick(
                                    scaleDown = 0.88f,
                                    enabled = isBiometricEnabled && lockoutSeconds == 0
                                ) {
                                    handleBiometricClick()
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            if (isBiometricEnabled) {
                                Icon(
                                    imageVector = Icons.Default.Fingerprint,
                                    contentDescription = "Unlock with fingerprint",
                                    tint = PrimaryAccent,
                                    modifier = Modifier.size(32.dp)
                                )
                            }
                        }

                        // 0 button
                        Box(
                            modifier = Modifier
                                .size(buttonSize)
                                .clip(keyShape)
                                .background(keyBodyBrush)
                                .border(1.2.dp, keyBorderBrush, keyShape)
                                .bouncyClick(scaleDown = 0.88f, enabled = lockoutSeconds == 0) { handleDigit("0") },
                            contentAlignment = Alignment.Center
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center
                            ) {
                                Text(
                                    text = "0",
                                    fontSize = 24.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = "+",
                                    fontSize = 9.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f)
                                )
                            }
                        }

                        // Backspace button
                        Box(
                            modifier = Modifier
                                .size(buttonSize)
                                .clip(keyShape)
                                .bouncyClick(scaleDown = 0.88f, enabled = lockoutSeconds == 0) { handleBackspace() },
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.Backspace,
                                contentDescription = "Backspace",
                                tint = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.size(24.dp)
                            )
                        }
                    }
                }
            }

            // Forgot Password Recovery Guide (No OTP/Email reset — Re-verify same Google account)
            TextButton(
                onClick = {
                    recoveryError = null
                    showRecoveryGuide = true
                },
                modifier = Modifier.padding(top = 4.dp)
            ) {
                Text(
                    text = "Forgot Password / PIN?",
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

        if (showRecoveryGuide) {
            AlertDialog(
                onDismissRequest = { if (!isVerifyingGoogle) showRecoveryGuide = false },
                title = {
                    Text(
                        text = "Recover App Lock PIN",
                        fontWeight = FontWeight.Bold,
                        fontSize = 18.sp
                    )
                },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(
                            text = "Zenvora has no OTP or server-side password storage. Follow these steps to reset your PIN safely:",
                            fontSize = 13.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )

                        listOf(
                            "1. Check the linked Gmail hint shown below.",
                            "2. Tap Verify with Google and choose that exact Gmail account.",
                            "3. Set a new App PIN right away — all your documents stay safe."
                        ).forEach { stepText ->
                            Row(
                                verticalAlignment = Alignment.Top,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.CheckCircle,
                                    contentDescription = null,
                                    tint = PrimaryAccent,
                                    modifier = Modifier
                                        .padding(top = 2.dp)
                                        .size(15.dp)
                                )
                                Text(
                                    text = stepText,
                                    fontSize = 12.5.sp,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }

                        if (!maskedEmail.isNullOrBlank()) {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = PrimaryAccent.copy(alpha = 0.12f),
                                border = BorderStroke(1.dp, PrimaryAccent.copy(alpha = 0.35f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.MailOutline,
                                        contentDescription = null,
                                        tint = PrimaryAccent,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Column {
                                        Text(
                                            text = "Linked Gmail Hint",
                                            fontSize = 10.5.sp,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        Text(
                                            text = maskedEmail,
                                            fontSize = 13.5.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = PrimaryAccent
                                        )
                                    }
                                }
                            }
                        } else {
                            Text(
                                text = "Tip: If you used Phone / another sign-in option previously, verify with the same account on the Sign-In screen.",
                                fontSize = 12.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        if (!recoveryError.isNullOrBlank()) {
                            Text(
                                text = recoveryError!!,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Medium,
                                color = MaterialTheme.colorScheme.error
                            )
                        }
                    }
                },
                confirmButton = {
                    Button(
                        onClick = {
                            if (storedEmail.isNullOrBlank()) {
                                showRecoveryGuide = false
                                onForgotPassword()
                            } else {
                                val client = googleSignInClient
                                if (client == null) {
                                    onForgotPassword()
                                } else {
                                    recoveryError = null
                                    isVerifyingGoogle = true
                                    client.signOut().addOnCompleteListener {
                                        googleRecoveryLauncher.launch(client.signInIntent)
                                    }
                                }
                            }
                        },
                        enabled = !isVerifyingGoogle,
                        colors = ButtonDefaults.buttonColors(containerColor = PrimaryAccent),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        if (isVerifyingGoogle) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(16.dp),
                                strokeWidth = 2.dp,
                                color = Color.White
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Verifying...", color = Color.White, fontWeight = FontWeight.Bold)
                        } else {
                            Text(
                                text = if (storedEmail.isNullOrBlank()) "Go to Sign In" else "Verify with Google",
                                color = Color.White,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                },
                dismissButton = {
                    TextButton(
                        onClick = { if (!isVerifyingGoogle) showRecoveryGuide = false },
                        enabled = !isVerifyingGoogle
                    ) {
                        Text("Cancel")
                    }
                }
            )
        }
    }
}
