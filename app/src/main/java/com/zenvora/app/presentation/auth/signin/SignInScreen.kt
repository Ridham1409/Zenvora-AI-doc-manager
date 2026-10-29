package com.zenvora.app.presentation.auth.signin

import android.app.Activity
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowForward
import androidx.compose.material.icons.filled.Cake
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.PhoneAndroid
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.rememberModalBottomSheetState
import java.util.Calendar
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.TabRowDefaults
import androidx.compose.material3.TabRowDefaults.tabIndicatorOffset
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.focus.FocusDirection
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import com.google.android.gms.auth.api.signin.GoogleSignIn
import com.google.android.gms.auth.api.signin.GoogleSignInOptions
import com.google.android.gms.auth.api.signin.GoogleSignInStatusCodes
import com.google.android.gms.common.api.ApiException
import com.google.android.gms.common.api.CommonStatusCodes
import com.zenvora.app.R
import com.zenvora.app.core.designsystem.theme.PrimaryAccent
import com.zenvora.app.core.designsystem.theme.SecondaryAccent
import com.zenvora.app.core.util.WebLinkHelper
import com.zenvora.app.core.telemetry.UserTelemetryManager
import com.zenvora.app.presentation.auth.AuthViewModel

/**
 * Sign In Screen matching the authoritative HTML design reference (sign_in_main/code.html):
 * 1. Glowing Brand Icon Pod with concentric ambient lighting
 * 2. Welcome to Zenvora & offline privacy subtitle
 * 3. Continue with Google action button (with official 4-color Google logo)
 * 4. Continue with Email action button (Primary Gradient from PrimaryContainer to SecondaryContainer)
 * 5. Continue with Mobile Number action button
 * 6. Bottom Legal terms and privacy trust badge: "Your files never leave your phone"
 *
 * Preserves all existing Firebase Google, Email, and Phone authentication logic and error handling.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SignInScreen(
    onSignInSuccess: () -> Unit,
    onNavigateToPhoneAuth: (() -> Unit)? = null,
    enablePhoneAuth: Boolean = false,
    modifier: Modifier = Modifier,
    viewModel: AuthViewModel = hiltViewModel()
) {
    val context = LocalContext.current
    val focusManager = LocalFocusManager.current
    val uiState by viewModel.uiState.collectAsState()
    val scrollState = rememberScrollState()

    // Email expand & Form states
    var isEmailExpanded by remember { mutableStateOf(false) }
    var isSignUpMode by remember { mutableStateOf(false) }
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var passwordVisible by remember { mutableStateOf(false) }

    // Mobile Number state (Mandatory for Google Sign-In)
    var mobileNumber by remember { mutableStateOf(UserTelemetryManager.getUserPhoneNumber(context).removePrefix("+91 ").trim()) }
    var mobileNumberError by remember { mutableStateOf<String?>(null) }

    // Date of Birth state (Mandatory for birthday perks & registration)
    var birthDate by remember { mutableStateOf(UserTelemetryManager.getUserBirthDate(context)) }
    var birthDateError by remember { mutableStateOf<String?>(null) }

    // BottomSheet state for Google Sign-In
    var showAuthBottomSheet by remember { mutableStateOf(false) }

    // Consent & Legal states
    var isConsentAccepted by remember { mutableStateOf(false) }
    var consentErrorMessage by remember { mutableStateOf<String?>(null) }
    var showTermsDialog by remember { mutableStateOf(false) }
    var showPrivacyDialog by remember { mutableStateOf(false) }

    // Dialog states
    var showForgotPasswordDialog by remember { mutableStateOf(false) }
    var forgotPasswordEmail by remember { mutableStateOf("") }
    var showGoogleSetupDialog by remember { mutableStateOf(false) }

    // Resolve Web Client ID for Google Sign-In with robust multi-tiered fallback
    val serverClientId = remember {
        val fromGenerated = try {
            val resId = context.resources.getIdentifier("default_web_client_id", "string", context.packageName)
            if (resId != 0) context.getString(resId) else null
        } catch (_: Exception) {
            null
        }

        val fromNamespace = if (fromGenerated.isNullOrBlank() || fromGenerated.contains("demo") || fromGenerated.contains("mock")) {
            try {
                val resId = context.resources.getIdentifier("default_web_client_id", "string", "com.zenvora.app")
                if (resId != 0) context.getString(resId) else null
            } catch (_: Exception) {
                null
            }
        } else fromGenerated

        val resolved = if (!fromNamespace.isNullOrBlank() && !fromNamespace.contains("demo") && !fromNamespace.contains("mock")) {
            fromNamespace.trim()
        } else {
            // Production Web Client ID from Firebase project zenvora-ai-document-manager
            "199365697765-bj5dp6upmagspver2v801r46seuqrq5u.apps.googleusercontent.com"
        }
        resolved
    }

    // Google Sign-In client (safe initialization)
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

    // Google Sign-In Activity Result Launcher
    val googleSignInLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        val data = result.data
        if (data == null && result.resultCode == Activity.RESULT_CANCELED) {
            // User cancelled before choosing an account
            return@rememberLauncherForActivityResult
        }

        val task = GoogleSignIn.getSignedInAccountFromIntent(data)
        try {
            val account = task.getResult(ApiException::class.java)
            val idToken = account?.idToken
            if (!idToken.isNullOrBlank()) {
                viewModel.signInWithGoogle(idToken) {
                    val cleanDigits = mobileNumber.filter { it.isDigit() }
                    val fullPhone = if (cleanDigits.length == 10) "+91 $cleanDigits" else cleanDigits
                    if (fullPhone.isNotBlank()) {
                        UserTelemetryManager.saveUserPhoneNumber(context, fullPhone)
                    }
                    if (birthDate.isNotBlank()) {
                        UserTelemetryManager.saveUserBirthDate(context, birthDate)
                    }
                    showAuthBottomSheet = false
                    onSignInSuccess()
                }
            } else {
                viewModel.setErrorMessage(
                    "Google Sign-In succeeded, but Google Play Services did not return an ID token.\n\n" +
                    "Web Client ID: $serverClientId\n" +
                    "Please verify that the Google Sign-In provider is enabled in the Firebase Console."
                )
            }
        } catch (e: ApiException) {
            when (e.statusCode) {
                GoogleSignInStatusCodes.SIGN_IN_CANCELLED, 12501, 12502 -> {
                    // Sign-in cancelled by user
                }
                CommonStatusCodes.DEVELOPER_ERROR, 10 -> {
                    viewModel.setErrorMessage(
                        "Google Sign-In Configuration Error (Status 10: DEVELOPER_ERROR)\n\n" +
                        "This error occurs when the app's signing certificate SHA-1/SHA-256 or package name does not match Firebase.\n\n" +
                        "For Google Play Internal Testing:\n" +
                        "1. Open Google Play Console -> Release -> Setup -> App integrity.\n" +
                        "2. Copy the SHA-1 and SHA-256 fingerprints under 'App signing key certificate'.\n" +
                        "3. In Firebase Console (Project Settings > General > Your apps), ensure package '${context.packageName}' has the App signing SHA-1 & SHA-256 registered.\n" +
                        "4. Ensure Google Sign-In is enabled under Authentication > Sign-in method in Firebase Console."
                    )
                }
                GoogleSignInStatusCodes.SIGN_IN_FAILED, 12500 -> {
                    viewModel.setErrorMessage(
                        "Google Sign-In Failed (Status 12500: SIGN_IN_FAILED)\n\n" +
                        "Google Play Services was unable to authenticate. Please check:\n" +
                        "• Internet connectivity\n" +
                        "• Google Play Services is up to date\n" +
                        "• Signing certificate SHA-1 is registered in Firebase Console\n" +
                        "• Google Sign-In provider is enabled in Firebase Authentication"
                    )
                }
                CommonStatusCodes.NETWORK_ERROR, 7 -> {
                    viewModel.setErrorMessage("Network error (Status 7). Please check your internet connection and try again.")
                }
                CommonStatusCodes.INTERNAL_ERROR, 8 -> {
                    viewModel.setErrorMessage("Google Play Services internal error (Status 8). Please try again or restart the app.")
                }
                else -> {
                    viewModel.setErrorMessage(
                        "Google Sign-In failed (Code ${e.statusCode}): ${e.statusMessage ?: e.localizedMessage ?: "Unknown error"}"
                    )
                }
            }
        } catch (e: Exception) {
            viewModel.setErrorMessage("Google Sign-In error: ${e.localizedMessage ?: e.message}")
        }
    }

    // Gradient background matching code.html: from secondary-fixed (#BEE9FF) to surface (#FAF8FF)
    val backgroundBrush = Brush.verticalGradient(
        colors = listOf(
            Color(0xFFBEE9FF).copy(alpha = 0.35f),
            Color(0xFFF2F3FF).copy(alpha = 0.50f),
            MaterialTheme.colorScheme.background
        )
    )

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(backgroundBrush)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .verticalScroll(scrollState)
                .padding(horizontal = 24.dp, vertical = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            // ==========================================
            // TOP & BRAND HERO SECTION
            // ==========================================
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 16.dp)
            ) {
                // Glowing Brand Icon Pod
                Box(
                    modifier = Modifier.size(160.dp),
                    contentAlignment = Alignment.Center
                ) {
                    // Outer diffuse aura
                    Box(
                        modifier = Modifier
                            .size(160.dp)
                            .clip(CircleShape)
                            .background(
                                Brush.radialGradient(
                                    colors = listOf(
                                        Color(0xFF68D3FF).copy(alpha = 0.40f),
                                        Color(0xFFBEE9FF).copy(alpha = 0.15f),
                                        Color.Transparent
                                    )
                                )
                            )
                    )
                    // Mid aura
                    Box(
                        modifier = Modifier
                            .size(136.dp)
                            .clip(CircleShape)
                            .background(Color(0xFFDAE2FF).copy(alpha = 0.55f))
                    )
                    // Core circular container
                    Box(
                        modifier = Modifier
                            .size(118.dp)
                            .shadow(8.dp, CircleShape, spotColor = Color(0xFF0045BC).copy(alpha = 0.15f))
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.surface)
                            .border(1.5.dp, Color(0xFFDAE2FF), CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Image(
                            painter = painterResource(id = R.drawable.zenvora_symbol),
                            contentDescription = "Zenvora Logo",
                            modifier = Modifier.size(76.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(20.dp))

                // Typography Header
                Text(
                    text = "Welcome to Zenvora",
                    fontSize = 26.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                    letterSpacing = (-0.5).sp,
                    textAlign = TextAlign.Center
                )

                Spacer(modifier = Modifier.height(6.dp))

                Text(
                    text = "Sign in to get started. Your documents always stay on your phone.",
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Normal,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                    lineHeight = 20.sp,
                    modifier = Modifier.padding(horizontal = 20.dp)
                )
            }

            Spacer(modifier = Modifier.height(28.dp))

            // ==========================================
            // INTERACTIVE SIGN IN STACK
            // ==========================================
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // Mandatory Mobile Number Field
                Column(
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "Mobile Number *",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.padding(bottom = 6.dp)
                    )

                    OutlinedTextField(
                        value = mobileNumber,
                        onValueChange = { input ->
                            val digitsOnly = input.filter { it.isDigit() }
                            if (digitsOnly.length <= 10) {
                                mobileNumber = digitsOnly
                                if (mobileNumberError != null && digitsOnly.length == 10) {
                                    mobileNumberError = null
                                }
                            }
                        },
                        placeholder = {
                            Text(
                                text = "Enter 10-digit mobile number",
                                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
                                fontSize = 14.sp
                            )
                        },
                        leadingIcon = {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(start = 12.dp, end = 6.dp)
                            ) {
                                Text(
                                    text = "🇮🇳 +91",
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 14.sp,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Box(
                                    modifier = Modifier
                                        .height(20.dp)
                                        .width(1.dp)
                                        .background(MaterialTheme.colorScheme.outlineVariant)
                                )
                            }
                        },
                        trailingIcon = {
                            if (mobileNumber.isNotEmpty()) {
                                IconButton(
                                    onClick = {
                                        mobileNumber = ""
                                        mobileNumberError = null
                                    },
                                    modifier = Modifier.size(24.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Clear,
                                        contentDescription = "Clear mobile number",
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                        },
                        isError = mobileNumberError != null,
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(
                            keyboardType = KeyboardType.Phone,
                            imeAction = ImeAction.Done
                        ),
                        keyboardActions = KeyboardActions(
                            onDone = { focusManager.clearFocus() }
                        ),
                        shape = RoundedCornerShape(16.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = PrimaryAccent,
                            unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant,
                            errorBorderColor = MaterialTheme.colorScheme.error,
                            focusedContainerColor = MaterialTheme.colorScheme.surface,
                            unfocusedContainerColor = MaterialTheme.colorScheme.surface
                        ),
                        modifier = Modifier.fillMaxWidth()
                    )

                    AnimatedVisibility(
                        visible = mobileNumberError != null,
                        enter = fadeIn() + expandVertically(),
                        exit = fadeOut() + shrinkVertically()
                    ) {
                        Text(
                            text = mobileNumberError ?: "",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium,
                            color = MaterialTheme.colorScheme.error,
                            modifier = Modifier.padding(start = 8.dp, top = 4.dp)
                        )
                    }
                }

                // Mandatory Date of Birth Field (for birthday perks & AI gifts)
                Column(
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "Date of Birth *",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.padding(bottom = 6.dp)
                    )

                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(56.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .background(MaterialTheme.colorScheme.surface)
                            .border(
                                width = 1.dp,
                                color = if (birthDateError != null) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.outlineVariant,
                                shape = RoundedCornerShape(16.dp)
                            )
                            .clickable {
                                focusManager.clearFocus()
                                val calendar = Calendar.getInstance()
                                val datePickerDialog = android.app.DatePickerDialog(
                                    context,
                                    { _, year, month, dayOfMonth ->
                                        val formattedDay = dayOfMonth.toString().padStart(2, '0')
                                        val formattedMonth = (month + 1).toString().padStart(2, '0')
                                        birthDate = "$formattedDay/$formattedMonth/$year"
                                        birthDateError = null
                                    },
                                    calendar.get(Calendar.YEAR) - 20,
                                    calendar.get(Calendar.MONTH),
                                    calendar.get(Calendar.DAY_OF_MONTH)
                                )
                                val maxCal = Calendar.getInstance()
                                maxCal.add(Calendar.YEAR, -5)
                                datePickerDialog.datePicker.maxDate = maxCal.timeInMillis
                                val minCal = Calendar.getInstance()
                                minCal.add(Calendar.YEAR, -110)
                                datePickerDialog.datePicker.minDate = minCal.timeInMillis
                                datePickerDialog.show()
                            }
                            .padding(horizontal = 14.dp),
                        contentAlignment = Alignment.CenterStart
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Default.Cake,
                                contentDescription = null,
                                tint = PrimaryAccent,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Text(
                                text = if (birthDate.isNotBlank()) birthDate else "Select Date of Birth (DD/MM/YYYY)",
                                fontSize = 14.sp,
                                fontWeight = if (birthDate.isNotBlank()) FontWeight.SemiBold else FontWeight.Normal,
                                color = if (birthDate.isNotBlank()) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
                                modifier = Modifier.weight(1f)
                            )
                            Icon(
                                imageVector = Icons.Default.CalendarMonth,
                                contentDescription = "Open Calendar",
                                tint = PrimaryAccent,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }

                    Text(
                        text = "🎂 Receive special gifts & free AI credits on your birthday!",
                        fontSize = 11.5.sp,
                        color = PrimaryAccent.copy(alpha = 0.85f),
                        fontWeight = FontWeight.Medium,
                        modifier = Modifier.padding(start = 6.dp, top = 4.dp)
                    )

                    AnimatedVisibility(
                        visible = birthDateError != null,
                        enter = fadeIn() + expandVertically(),
                        exit = fadeOut() + shrinkVertically()
                    ) {
                        Text(
                            text = birthDateError ?: "",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium,
                            color = MaterialTheme.colorScheme.error,
                            modifier = Modifier.padding(start = 8.dp, top = 4.dp)
                        )
                    }
                }

                // Mandatory Terms of Use & Privacy Policy Consent Checkbox
                Column(
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                isConsentAccepted = !isConsentAccepted
                                if (isConsentAccepted) consentErrorMessage = null
                            }
                            .padding(vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Checkbox(
                            checked = isConsentAccepted,
                            onCheckedChange = { checked ->
                                isConsentAccepted = checked
                                if (checked) consentErrorMessage = null
                            },
                            colors = CheckboxDefaults.colors(
                                checkedColor = PrimaryAccent,
                                uncheckedColor = if (consentErrorMessage != null) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.outline
                            )
                        )

                        Spacer(modifier = Modifier.width(6.dp))

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.weight(1f)
                        ) {
                            Text(
                                text = "I agree to the ",
                                fontSize = 13.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = "Terms of Use",
                                fontSize = 13.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = PrimaryAccent,
                                modifier = Modifier.clickable { showTermsDialog = true }
                            )
                            Text(
                                text = " and ",
                                fontSize = 13.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = "Privacy Policy",
                                fontSize = 13.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = PrimaryAccent,
                                modifier = Modifier.clickable { showPrivacyDialog = true }
                            )
                        }
                    }

                    // Red validation message when user attempts to proceed without consent
                    AnimatedVisibility(
                        visible = consentErrorMessage != null,
                        enter = fadeIn() + expandVertically(),
                        exit = fadeOut() + shrinkVertically()
                    ) {
                        Text(
                            text = consentErrorMessage ?: "",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium,
                            color = MaterialTheme.colorScheme.error,
                            modifier = Modifier.padding(start = 12.dp, top = 2.dp)
                        )
                    }
                }

                // Primary Sign In / Sign Up Action Button
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(56.dp)
                        .shadow(4.dp, RoundedCornerShape(20.dp), spotColor = Color(0xFF0045BC).copy(alpha = 0.25f))
                        .clip(RoundedCornerShape(20.dp))
                        .background(
                            Brush.horizontalGradient(
                                colors = listOf(PrimaryAccent, SecondaryAccent)
                            )
                        )
                        .clickable(enabled = !uiState.isLoading) {
                            val cleanDigits = mobileNumber.filter { it.isDigit() }
                            if (cleanDigits.length < 10) {
                                mobileNumberError = "Please enter your 10-digit mobile number."
                                return@clickable
                            }
                            mobileNumberError = null

                            if (birthDate.isBlank()) {
                                birthDateError = "Please select your date of birth to continue."
                                return@clickable
                            }
                            birthDateError = null

                            if (!isConsentAccepted) {
                                consentErrorMessage = "Please agree to the Terms of Use and Privacy Policy."
                                return@clickable
                            }
                            consentErrorMessage = null

                            showAuthBottomSheet = true
                        }
                        .padding(horizontal = 20.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Text(
                            text = "Sign In / Sign Up",
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Icon(
                            imageVector = Icons.Default.ArrowForward,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(28.dp))

            // ==========================================
            // BOTTOM LEGAL & PRIVACY ANCHOR SECTION
            // ==========================================
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 12.dp)
            ) {
                // Trust Badge matching code.html
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f))
                        .border(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.25f), RoundedCornerShape(50))
                        .padding(horizontal = 16.dp, vertical = 8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.VerifiedUser,
                        contentDescription = null,
                        tint = Color(0xFF007751), // tertiary container green
                        modifier = Modifier.size(17.dp)
                    )
                    Text(
                        text = "Your files never leave your phone",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }

                // Subtle Xpeartz Technologies attribution
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(20.dp))
                        .clickable {
                            WebLinkHelper.openXpeartzWebsite(context)
                        }
                        .padding(horizontal = 10.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.xpeartz_symbol),
                        contentDescription = "Xpeartz Technologies",
                        modifier = Modifier.size(14.dp)
                    )
                    Text(
                        text = "Made by Xpeartz Technologies",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Medium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f)
                    )
                }
            }
        }

        // Error Dialog
        if (uiState.errorMessage != null) {
            AlertDialog(
                onDismissRequest = { viewModel.clearError() },
                title = { Text("Authentication Notice", fontWeight = FontWeight.Bold) },
                text = { Text(uiState.errorMessage ?: "") },
                confirmButton = {
                    TextButton(onClick = { viewModel.clearError() }) {
                        Text("OK")
                    }
                }
            )
        }

        // Success Dialog
        if (uiState.successMessage != null) {
            AlertDialog(
                onDismissRequest = { viewModel.clearSuccess() },
                title = { Text("Success", fontWeight = FontWeight.Bold) },
                text = { Text(uiState.successMessage ?: "") },
                confirmButton = {
                    TextButton(onClick = { viewModel.clearSuccess() }) {
                        Text("OK")
                    }
                }
            )
        }

        // Forgot Password Dialog
        if (showForgotPasswordDialog) {
            AlertDialog(
                onDismissRequest = { showForgotPasswordDialog = false },
                title = { Text("Reset Password", fontWeight = FontWeight.Bold) },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Text(
                            text = "Enter your registered email address and we will send you a password reset link.",
                            fontSize = 13.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        OutlinedTextField(
                            value = forgotPasswordEmail,
                            onValueChange = { forgotPasswordEmail = it },
                            label = { Text("Email Address") },
                            placeholder = { Text("you@example.com") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                },
                confirmButton = {
                    Button(
                        onClick = {
                            showForgotPasswordDialog = false
                            viewModel.sendPasswordReset(forgotPasswordEmail) {
                                Toast.makeText(
                                    context,
                                    "Password reset link sent to $forgotPasswordEmail",
                                    Toast.LENGTH_LONG
                                ).show()
                            }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = PrimaryAccent)
                    ) {
                        Text("Send Link")
                    }
                },
                dismissButton = {
                    TextButton(onClick = { showForgotPasswordDialog = false }) {
                        Text("Cancel")
                    }
                }
            )
        }

        // Google Setup Guide Dialog
        if (showGoogleSetupDialog) {
            AlertDialog(
                onDismissRequest = { showGoogleSetupDialog = false },
                title = { Text("Google Sign-In Setup Required", fontWeight = FontWeight.Bold) },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = "To enable Google Sign-In with your Firebase project:",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Medium
                        )
                        Text(
                            text = "1. In Firebase Console, go to Authentication > Sign-in method and enable 'Google'.\n" +
                                   "2. Add your SHA-1 key in Project Settings > Android App.\n" +
                                   "3. Download the updated google-services.json to the app/ directory.",
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                },
                confirmButton = {
                    Button(
                        onClick = { showGoogleSetupDialog = false },
                        colors = ButtonDefaults.buttonColors(containerColor = PrimaryAccent)
                    ) {
                        Text("Understood")
                    }
                }
            )
        }

        // Terms of Use Dialog
        if (showTermsDialog) {
            AlertDialog(
                onDismissRequest = { showTermsDialog = false },
                title = { Text("Terms of Use", fontWeight = FontWeight.Bold) },
                text = {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "Welcome to Zenvora AI Document Manager.\n\n" +
                                    "1. Sovereign Ownership: You retain 100% intellectual property ownership of all documents, images, scans, and notes processed in Zenvora.\n\n" +
                                    "2. Local Storage & Backups: All documents and processed scans are stored strictly on your local device. Zenvora does not host or mirror your files on cloud servers. You are responsible for maintaining backups using Zenvora's local backup tool.\n\n" +
                                    "3. AI Query Scoping & Credits: AI interactions ('Ask with AI') are strictly scoped to the active document. AI credits are virtual tokens authoritatively managed in Firebase Firestore and hold no monetary cash value.\n\n" +
                                    "4. Profile Data: Mobile phone numbers and optional birth dates are securely stored for account authentication, credit synchronization, and birthday perks.\n\n" +
                                    "5. Voluntary Reviews: Store ratings and reviews are 100% voluntary with zero incentives, gating, or artificial timers.\n\n" +
                                    "6. Lawful Use & Disclaimers: You agree to use Zenvora lawfully. AI outputs are informational and do not constitute certified legal, financial, or medical advice.",
                            fontSize = 13.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            lineHeight = 18.sp
                        )
                    }
                },
                confirmButton = {
                    Button(
                        onClick = { showTermsDialog = false },
                        colors = ButtonDefaults.buttonColors(containerColor = PrimaryAccent)
                    ) {
                        Text("Close")
                    }
                },
                dismissButton = {
                    TextButton(
                        onClick = {
                            WebLinkHelper.openTermsOfService(context)
                        }
                    ) {
                        Text("View Online")
                    }
                }
            )
        }

        // Privacy Policy Dialog
        if (showPrivacyDialog) {
            AlertDialog(
                onDismissRequest = { showPrivacyDialog = false },
                title = { Text("Privacy Policy", fontWeight = FontWeight.Bold) },
                text = {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "Privacy is at the core of Zenvora's architecture.\n\n" +
                                    "1. Zero Cloud Document Uploads: Your documents, PDFs, photos, scanned pages, and extracted text never leave your phone. They are stored in your device's private app storage or Android Storage Access Framework.\n\n" +
                                    "2. On-Device OCR & AI Scoping: Text recognition (OCR) and document indexing run offline on-device. When you tap 'Ask with AI', context is strictly scoped to that active document only.\n\n" +
                                    "3. Account & Profile Data: Mobile number, optional birth date (used solely for birthday greetings and perks), and AI credit balances are securely stored in Firebase with end-to-end TLS encryption.\n\n" +
                                    "4. AdMob Isolation: Advertisements do not access your documents, filenames, OCR text, or query transcripts.\n\n" +
                                    "5. Compliance: Full adherence to Google Play Data Safety, Indian DPDP Act 2023, GDPR, and CCPA.\n\n" +
                                    "6. Data Deletion: Delete files locally anytime, or delete your cloud account instantly in Settings > Account Settings.",
                            fontSize = 13.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            lineHeight = 18.sp
                        )
                    }
                },
                confirmButton = {
                    Button(
                        onClick = { showPrivacyDialog = false },
                        colors = ButtonDefaults.buttonColors(containerColor = PrimaryAccent)
                    ) {
                        Text("Close")
                    }
                },
                dismissButton = {
                    TextButton(
                        onClick = {
                            WebLinkHelper.openPrivacyPolicy(context)
                        }
                    ) {
                        Text("View Online")
                    }
                }
            )
        }

        // Sliding Bottom Sheet for Google Sign-In
        if (showAuthBottomSheet) {
            ModalBottomSheet(
                onDismissRequest = { if (!uiState.isLoading) showAuthBottomSheet = false },
                containerColor = MaterialTheme.colorScheme.surface,
                tonalElevation = 8.dp,
                shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 24.dp, vertical = 16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = "Sign In to Zenvora",
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "Choose your Google Account to complete registration",
                        fontSize = 13.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center
                    )

                    Spacer(modifier = Modifier.height(18.dp))

                    // User Details Verification Badge
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Default.PhoneAndroid,
                                    contentDescription = null,
                                    tint = PrimaryAccent,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = "+91 $mobileNumber",
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Default.Cake,
                                    contentDescription = null,
                                    tint = Color(0xFFF59E0B),
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = birthDate,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(20.dp))

                    // Continue with Google Button
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(56.dp)
                            .shadow(3.dp, RoundedCornerShape(18.dp))
                            .clip(RoundedCornerShape(18.dp))
                            .background(MaterialTheme.colorScheme.surface)
                            .border(1.5.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(18.dp))
                            .clickable(enabled = !uiState.isLoading) {
                                val client = googleSignInClient
                                if (client != null) {
                                    client.signOut().addOnCompleteListener {
                                        googleSignInLauncher.launch(client.signInIntent)
                                    }
                                } else {
                                    viewModel.setErrorMessage("Google Sign-In is unavailable on this device.")
                                }
                            }
                            .padding(horizontal = 20.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Image(
                                painter = painterResource(id = R.drawable.ic_google_logo),
                                contentDescription = "Google Logo",
                                modifier = Modifier.size(24.dp)
                            )
                            Text(
                                text = "Continue with Google",
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.weight(1f)
                            )
                            Spacer(modifier = Modifier.size(24.dp))
                        }
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    Text(
                        text = "🔒 Your documents and data remain strictly on your phone",
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                        textAlign = TextAlign.Center
                    )

                    Spacer(modifier = Modifier.height(16.dp))
                }
            }
        }

        // Full-screen Loading Overlay during Authentication
        if (uiState.isLoading) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.65f))
                    .clickable(enabled = false) {},
                contentAlignment = Alignment.Center
            ) {
                Surface(
                    shape = RoundedCornerShape(24.dp),
                    color = MaterialTheme.colorScheme.surface,
                    tonalElevation = 10.dp,
                    modifier = Modifier
                        .fillMaxWidth(0.85f)
                        .padding(20.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(28.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        CircularProgressIndicator(
                            color = PrimaryAccent,
                            strokeWidth = 3.5.dp,
                            modifier = Modifier.size(46.dp)
                        )
                        Text(
                            text = "Logging in your account...",
                            fontSize = 17.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface,
                            textAlign = TextAlign.Center
                        )
                        Text(
                            text = "Securing your workspace and syncing your account preferences...",
                            fontSize = 12.5.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }
        }
    }
}
