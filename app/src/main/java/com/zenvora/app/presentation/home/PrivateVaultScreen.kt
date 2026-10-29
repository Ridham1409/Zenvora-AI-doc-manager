package com.zenvora.app.presentation.home

import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.offset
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
import androidx.compose.material.icons.automirrored.filled.Backspace
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Fingerprint
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VpnKey
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.roundToInt
import androidx.fragment.app.FragmentActivity
import com.zenvora.app.core.designsystem.component.DocumentThumbnailView
import com.zenvora.app.core.designsystem.component.ZenvoraBackground
import com.zenvora.app.core.designsystem.component.ZenvoraCard
import com.zenvora.app.core.designsystem.component.ZenvoraElevationLevel
import com.zenvora.app.core.designsystem.theme.PrimaryAccent
import com.zenvora.app.core.designsystem.theme.ShapePill
import com.zenvora.app.core.designsystem.theme.ZenvoraTheme
import com.zenvora.app.core.util.AuthPreferenceManager
import com.zenvora.app.core.util.BiometricAuthManager
import com.zenvora.app.core.util.DocumentShareManager
import com.zenvora.app.core.util.Formatters
import com.zenvora.app.data.local.db.entity.DocumentEntity
import com.zenvora.app.data.local.storage.HiddenVaultManager
import com.zenvora.app.data.local.storage.VaultDocument
import kotlinx.coroutines.delay

private enum class VaultAuthState {
    LOCKED,
    CREATE_PIN,
    CONFIRM_PIN,
    RESET_VERIFY_MAIN_PIN,
    UNLOCKED
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PrivateVaultScreen(
    authPreferenceManager: AuthPreferenceManager,
    hiddenVaultManager: HiddenVaultManager,
    onNavigateBack: () -> Unit,
    onOpenPdfViewer: (String) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val colors = ZenvoraTheme.colors
    val vaultItems by hiddenVaultManager.vaultItems.collectAsState()
    val isVaultPinSet by authPreferenceManager.isVaultPinSet.collectAsState()

    var authState by remember {
        mutableStateOf(if (isVaultPinSet) VaultAuthState.LOCKED else VaultAuthState.CREATE_PIN)
    }

    var enteredPin by remember { mutableStateOf("") }
    var tempCreatedPin by remember { mutableStateOf("") }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var samePasswordWarning by remember { mutableStateOf(false) }

    var docToUnhide by remember { mutableStateOf<VaultDocument?>(null) }
    var docToDelete by remember { mutableStateOf<VaultDocument?>(null) }
    var isImporting by remember { mutableStateOf(false) }

    val biometricAuthManager = remember { BiometricAuthManager(context) }

    // Direct File Picker for adding documents straight to Private Vault (Multi-file selection enabled)
    val filePickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenMultipleDocuments()
    ) { uris: List<Uri>? ->
        if (!uris.isNullOrEmpty()) {
            isImporting = true
            val remaining = java.util.concurrent.atomic.AtomicInteger(uris.size)
            val successCounter = java.util.concurrent.atomic.AtomicInteger(0)
            uris.forEach { uri ->
                hiddenVaultManager.importDirectlyToVault(uri) { imported ->
                    if (imported != null) successCounter.incrementAndGet()
                    if (remaining.decrementAndGet() == 0) {
                        isImporting = false
                        val count = successCounter.get()
                        if (count > 0) {
                            val msg = if (count == 1) "Added 1 document to Private Vault" else "Added $count documents to Private Vault"
                            Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
                        } else {
                            Toast.makeText(context, "Failed to import documents", Toast.LENGTH_SHORT).show()
                        }
                    }
                }
            }
        }
    }

    // Auto-prompt biometrics if already locked and supported
    LaunchedEffect(authState) {
        if (authState == VaultAuthState.LOCKED && authPreferenceManager.isBiometricEnabled.value) {
            val activity = context as? FragmentActivity
            if (activity != null && biometricAuthManager.isBiometricEnrolled()) {
                biometricAuthManager.authenticate(
                    activity = activity,
                    title = "Unlock Private Vault",
                    subtitle = "Verify fingerprint or face to open vault",
                    negativeButtonText = "Use Vault PIN",
                    onSuccess = {
                        authState = VaultAuthState.UNLOCKED
                    },
                    onError = {},
                    onCancel = {}
                )
            }
        }
    }

    if (authState == VaultAuthState.UNLOCKED) {
        // UNLOCKED VIEW: Full Dedicated Private Vault Screen
        Scaffold(
            topBar = {
                TopAppBar(
                    title = {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Shield,
                                contentDescription = null,
                                tint = PrimaryAccent,
                                modifier = Modifier.size(22.dp)
                            )
                            Text(
                                text = "Private Vault",
                                style = MaterialTheme.typography.titleMedium.copy(
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 18.sp
                                ),
                                color = colors.textPrimary
                            )
                            Box(
                                modifier = Modifier
                                    .clip(ShapePill)
                                    .background(PrimaryAccent.copy(alpha = 0.12f))
                                    .padding(horizontal = 8.dp, vertical = 2.dp)
                            ) {
                                Text(
                                    text = "${vaultItems.size} items",
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 11.sp
                                    ),
                                    color = PrimaryAccent
                                )
                            }
                        }
                    },
                    navigationIcon = {
                        IconButton(onClick = onNavigateBack) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = "Back",
                                tint = colors.textPrimary
                            )
                        }
                    },
                    actions = {
                        IconButton(onClick = {
                            enteredPin = ""
                            authState = VaultAuthState.LOCKED
                        }) {
                            Icon(
                                imageVector = Icons.Default.Lock,
                                contentDescription = "Lock Vault",
                                tint = colors.textSecondary
                            )
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = colors.surface
                    )
                )
            },
            floatingActionButton = {
                FloatingActionButton(
                    onClick = {
                        filePickerLauncher.launch(arrayOf("application/pdf", "image/*"))
                    },
                    containerColor = PrimaryAccent,
                    contentColor = Color.White,
                    shape = CircleShape
                ) {
                    if (isImporting) {
                        CircularProgressIndicator(
                            color = Color.White,
                            modifier = Modifier.size(24.dp),
                            strokeWidth = 2.dp
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Default.Add,
                            contentDescription = "Add Document to Vault",
                            modifier = Modifier.size(28.dp)
                        )
                    }
                }
            },
            containerColor = colors.canvas,
            modifier = modifier.fillMaxSize()
        ) { innerPadding ->
            if (vaultItems.isEmpty()) {
                // Empty Vault State
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                        .padding(24.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Box(
                            modifier = Modifier
                                .size(88.dp)
                                .clip(CircleShape)
                                .background(PrimaryAccent.copy(alpha = 0.12f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.Lock,
                                contentDescription = null,
                                tint = PrimaryAccent,
                                modifier = Modifier.size(44.dp)
                            )
                        }

                        Spacer(modifier = Modifier.height(18.dp))

                        Text(
                            text = "Private Vault is Empty",
                            style = MaterialTheme.typography.titleLarge.copy(
                                fontWeight = FontWeight.Bold,
                                fontSize = 20.sp
                            ),
                            color = colors.textPrimary
                        )

                        Spacer(modifier = Modifier.height(8.dp))

                        Text(
                            text = "Documents added here are 100% hidden and isolated from the rest of the application. Tap '+' to import private files directly from your phone.",
                            style = MaterialTheme.typography.bodyMedium.copy(fontSize = 13.5.sp),
                            color = colors.textSecondary,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.padding(horizontal = 16.dp)
                        )

                        Spacer(modifier = Modifier.height(24.dp))

                        Button(
                            onClick = {
                                filePickerLauncher.launch(arrayOf("application/pdf", "image/*"))
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = PrimaryAccent),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Icon(Icons.Default.Add, contentDescription = null)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Import Document", fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
            } else {
                // Documents List
                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding),
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 96.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(vaultItems, key = { it.id }) { doc ->
                        VaultDocumentRow(
                            doc = doc,
                            onClick = {
                                val isPdf = doc.mimeType.contains("pdf", ignoreCase = true) || doc.displayName.endsWith(".pdf", ignoreCase = true)
                                if (isPdf) {
                                    onOpenPdfViewer(doc.id)
                                } else {
                                    DocumentShareManager.openDocumentWithFallback(
                                        context = context,
                                        uriString = doc.uriString,
                                        mimeType = doc.mimeType,
                                        displayName = doc.displayName
                                    )
                                }
                            },
                            onUnhide = { docToUnhide = doc },
                            onDelete = { docToDelete = doc }
                        )
                    }
                }
            }
        }

        // Unhide Confirmation Dialog
        if (docToUnhide != null) {
            val doc = docToUnhide!!
            AlertDialog(
                onDismissRequest = { docToUnhide = null },
                title = { Text("Unhide Document", fontWeight = FontWeight.Bold) },
                text = {
                    Text("Are you sure you want to restore \"${doc.displayName}\" back to your public document library?")
                },
                confirmButton = {
                    Button(
                        onClick = {
                            hiddenVaultManager.unhideDocument(doc) {
                                Toast.makeText(context, "Document restored to Library", Toast.LENGTH_SHORT).show()
                            }
                            docToUnhide = null
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = PrimaryAccent)
                    ) {
                        Text("Unhide")
                    }
                },
                dismissButton = {
                    TextButton(onClick = { docToUnhide = null }) {
                        Text("Cancel")
                    }
                }
            )
        }

        // Delete Permanently Confirmation Dialog
        if (docToDelete != null) {
            val doc = docToDelete!!
            AlertDialog(
                onDismissRequest = { docToDelete = null },
                title = { Text("Delete Permanently", fontWeight = FontWeight.Bold, color = Color(0xFFEF4444)) },
                text = {
                    Text("This will permanently remove \"${doc.displayName}\" from your Private Vault. This action cannot be undone.")
                },
                confirmButton = {
                    Button(
                        onClick = {
                            hiddenVaultManager.deleteFromVault(doc.id)
                            Toast.makeText(context, "Document permanently deleted", Toast.LENGTH_SHORT).show()
                            docToDelete = null
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFEF4444))
                    ) {
                        Text("Delete", color = Color.White)
                    }
                },
                dismissButton = {
                    TextButton(onClick = { docToDelete = null }) {
                        Text("Cancel")
                    }
                }
            )
        }
    } else {
        // LOCKED / SETUP / RESET PIN KEYPAD VIEW
        VaultKeypadAuthView(
            authState = authState,
            enteredPin = enteredPin,
            errorMessage = errorMessage,
            samePasswordWarning = samePasswordWarning,
            onDigitClick = { digit ->
                errorMessage = null
                val targetLength = if (authState == VaultAuthState.RESET_VERIFY_MAIN_PIN) {
                    authPreferenceManager.getStoredPinLength()
                } else 4

                if (enteredPin.length < targetLength) {
                    val next = enteredPin + digit
                    enteredPin = next

                    if (next.length == targetLength) {
                        when (authState) {
                            VaultAuthState.LOCKED -> {
                                if (authPreferenceManager.verifyVaultPin(next)) {
                                    enteredPin = ""
                                    authState = VaultAuthState.UNLOCKED
                                } else {
                                    errorMessage = "Incorrect Vault PIN. Try again."
                                    enteredPin = ""
                                }
                            }
                            VaultAuthState.CREATE_PIN -> {
                                tempCreatedPin = next
                                samePasswordWarning = authPreferenceManager.isVaultPinSameAsAppPin(next)
                                enteredPin = ""
                                authState = VaultAuthState.CONFIRM_PIN
                            }
                            VaultAuthState.CONFIRM_PIN -> {
                                if (next == tempCreatedPin) {
                                    authPreferenceManager.saveVaultPin(next)
                                    Toast.makeText(context, "Private Vault PIN configured!", Toast.LENGTH_SHORT).show()
                                    enteredPin = ""
                                    authState = VaultAuthState.UNLOCKED
                                } else {
                                    errorMessage = "PINs do not match. Start again."
                                    enteredPin = ""
                                    tempCreatedPin = ""
                                    samePasswordWarning = false
                                    authState = VaultAuthState.CREATE_PIN
                                }
                            }
                            VaultAuthState.RESET_VERIFY_MAIN_PIN -> {
                                if (authPreferenceManager.verifyPin(next)) {
                                    Toast.makeText(context, "Master passcode verified. Set your new Vault PIN.", Toast.LENGTH_SHORT).show()
                                    enteredPin = ""
                                    tempCreatedPin = ""
                                    samePasswordWarning = false
                                    authState = VaultAuthState.CREATE_PIN
                                } else {
                                    errorMessage = "Incorrect Master Passcode. Try again."
                                    enteredPin = ""
                                }
                            }
                            else -> Unit
                        }
                    }
                }
            },
            onBackspace = {
                if (enteredPin.isNotEmpty()) {
                    enteredPin = enteredPin.dropLast(1)
                    errorMessage = null
                }
            },
            onBiometricClick = {
                val activity = context as? FragmentActivity
                if (activity != null && biometricAuthManager.isBiometricEnrolled()) {
                    biometricAuthManager.authenticate(
                        activity = activity,
                        title = "Unlock Private Vault",
                        subtitle = "Confirm fingerprint",
                        negativeButtonText = "Use Vault PIN",
                        onSuccess = {
                            authState = VaultAuthState.UNLOCKED
                        },
                        onError = { msg ->
                            Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
                        },
                        onCancel = {}
                    )
                }
            },
            onForgotVaultPin = {
                enteredPin = ""
                errorMessage = null
                samePasswordWarning = false
                authState = VaultAuthState.RESET_VERIFY_MAIN_PIN
            },
            onCancelReset = {
                enteredPin = ""
                errorMessage = null
                samePasswordWarning = false
                authState = if (isVaultPinSet) VaultAuthState.LOCKED else VaultAuthState.CREATE_PIN
            },
            onBack = onNavigateBack,
            modifier = modifier
        )
    }
}

@Composable
private fun VaultKeypadAuthView(
    authState: VaultAuthState,
    enteredPin: String,
    errorMessage: String?,
    samePasswordWarning: Boolean,
    onDigitClick: (String) -> Unit,
    onBackspace: () -> Unit,
    onBiometricClick: () -> Unit,
    onForgotVaultPin: () -> Unit,
    onCancelReset: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = ZenvoraTheme.colors
    val isDark = colors.isDark
    val targetLength = if (authState == VaultAuthState.RESET_VERIFY_MAIN_PIN) 6 else 4

    // Ambient floating bobbing animation for floating security buttons
    val infiniteTransition = rememberInfiniteTransition(label = "vault_ambient_float")
    val floatOffset1 by infiniteTransition.animateFloat(
        initialValue = -7f,
        targetValue = 7f,
        animationSpec = infiniteRepeatable(
            animation = tween(2200, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "vault_float_1"
    )
    val floatOffset2 by infiniteTransition.animateFloat(
        initialValue = 6f,
        targetValue = -6f,
        animationSpec = infiniteRepeatable(
            animation = tween(2600, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "vault_float_2"
    )

    ZenvoraBackground(modifier = modifier) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 24.dp, vertical = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            // Top Navigation Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.Start
            ) {
                IconButton(onClick = onBack) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Back",
                        tint = colors.textPrimary
                    )
                }
            }

            // Header Section
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(0.34f)
            ) {
                // Interactive Ambient Floating Lock Presentation
                Box(
                    modifier = Modifier.size(136.dp),
                    contentAlignment = Alignment.Center
                ) {
                    // Floating Frosted Button 1 (Top-Start): Shield
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .offset { IntOffset(0, floatOffset1.roundToInt()) }
                            .size(34.dp)
                            .shadow(elevation = 6.dp, shape = CircleShape)
                            .clip(CircleShape)
                            .background(
                                Brush.verticalGradient(
                                    listOf(
                                        if (isDark) Color(0x661E293B) else Color(0xCCFFFFFF),
                                        if (isDark) Color(0x400F172A) else Color(0x99F1F5F9)
                                    )
                                )
                            )
                            .border(
                                width = 1.dp,
                                color = if (isDark) Color(0x33FFFFFF) else Color(0x99FFFFFF),
                                shape = CircleShape
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Shield,
                            contentDescription = null,
                            tint = PrimaryAccent,
                            modifier = Modifier.size(16.dp)
                        )
                    }

                    // Floating Frosted Button 2 (Top-End): Key
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .offset { IntOffset(0, floatOffset2.roundToInt()) }
                            .size(36.dp)
                            .shadow(elevation = 6.dp, shape = CircleShape)
                            .clip(CircleShape)
                            .background(
                                Brush.verticalGradient(
                                    listOf(
                                        if (isDark) Color(0x661E293B) else Color(0xCCFFFFFF),
                                        if (isDark) Color(0x400F172A) else Color(0x99F1F5F9)
                                    )
                                )
                            )
                            .border(
                                width = 1.dp,
                                color = if (isDark) Color(0x33FFFFFF) else Color(0x99FFFFFF),
                                shape = CircleShape
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.VpnKey,
                            contentDescription = null,
                            tint = PrimaryAccent,
                            modifier = Modifier.size(17.dp)
                        )
                    }

                    // Floating Frosted Button 3 (Bottom-End): Sparkles
                    Box(
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .offset { IntOffset(0, floatOffset1.roundToInt()) }
                            .size(28.dp)
                            .shadow(elevation = 4.dp, shape = CircleShape)
                            .clip(CircleShape)
                            .background(
                                Brush.verticalGradient(
                                    listOf(
                                        if (isDark) Color(0x661E293B) else Color(0xCCFFFFFF),
                                        if (isDark) Color(0x400F172A) else Color(0x99F1F5F9)
                                    )
                                )
                            )
                            .border(
                                width = 1.dp,
                                color = if (isDark) Color(0x33FFFFFF) else Color(0x99FFFFFF),
                                shape = CircleShape
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.AutoAwesome,
                            contentDescription = null,
                            tint = PrimaryAccent,
                            modifier = Modifier.size(14.dp)
                        )
                    }

                    // Central Glowing Pedestal with Main Lock Icon
                    Box(
                        modifier = Modifier
                            .size(76.dp)
                            .shadow(
                                elevation = if (isDark) 12.dp else 16.dp,
                                shape = CircleShape,
                                ambientColor = PrimaryAccent.copy(alpha = 0.4f),
                                spotColor = PrimaryAccent.copy(alpha = 0.5f)
                            )
                            .clip(CircleShape)
                            .background(
                                if (isDark) {
                                    Brush.verticalGradient(
                                        listOf(
                                            Color(0x333B82F6),
                                            Color(0x1A1E3A8A),
                                            Color(0x4D0F172A)
                                        )
                                    )
                                } else {
                                    Brush.verticalGradient(
                                        listOf(
                                            Color(0xE6FFFFFF),
                                            Color(0xD9EFF6FF),
                                            Color(0xB3DBEAFE)
                                        )
                                    )
                                }
                            )
                            .border(
                                width = 1.3.dp,
                                brush = Brush.verticalGradient(
                                    listOf(
                                        Color.White.copy(alpha = if (isDark) 0.35f else 0.85f),
                                        Color.White.copy(alpha = 0.10f)
                                    )
                                ),
                                shape = CircleShape
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = if (authState == VaultAuthState.RESET_VERIFY_MAIN_PIN) Icons.Default.LockOpen else Icons.Default.Lock,
                            contentDescription = null,
                            tint = PrimaryAccent,
                            modifier = Modifier.size(38.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                Text(
                    text = when (authState) {
                        VaultAuthState.LOCKED -> "Private Vault"
                        VaultAuthState.CREATE_PIN -> "Create Vault PIN"
                        VaultAuthState.CONFIRM_PIN -> "Confirm Vault PIN"
                        VaultAuthState.RESET_VERIFY_MAIN_PIN -> "Verify Master Passcode"
                        else -> "Private Vault"
                    },
                    style = MaterialTheme.typography.titleLarge.copy(
                        fontWeight = FontWeight.Bold,
                        fontSize = 22.sp
                    ),
                    color = colors.textPrimary
                )

                Spacer(modifier = Modifier.height(6.dp))

                Text(
                    text = when (authState) {
                        VaultAuthState.LOCKED -> "Enter your 4-digit passcode to access hidden files"
                        VaultAuthState.CREATE_PIN -> "Set a 4-digit PIN for your Private Vault"
                        VaultAuthState.CONFIRM_PIN -> "Re-enter the 4-digit PIN to confirm"
                        VaultAuthState.RESET_VERIFY_MAIN_PIN -> "Enter your Main App Lock PIN to reset your Vault PIN"
                        else -> ""
                    },
                    fontSize = 13.sp,
                    color = colors.textSecondary,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(horizontal = 20.dp)
                )

                // Prominent Red Warning when Vault PIN matches Main Lock Screen PIN
                if (samePasswordWarning) {
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        modifier = Modifier.padding(horizontal = 16.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Warning,
                            contentDescription = null,
                            tint = Color(0xFFEF4444),
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = "This is the same password which you create on lock screen.",
                            color = Color(0xFFEF4444),
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            textAlign = TextAlign.Center
                        )
                    }
                }

                // Error message
                if (errorMessage != null) {
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = errorMessage,
                        color = MaterialTheme.colorScheme.error,
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.Medium
                    )
                }
            }

            // PIN Dots (Center)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(0.10f),
                contentAlignment = Alignment.Center
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    repeat(targetLength) { index ->
                        val isFilled = index < enteredPin.length
                        Box(
                            modifier = Modifier
                                .size(16.dp)
                                .clip(CircleShape)
                                .background(
                                    when {
                                        errorMessage != null -> MaterialTheme.colorScheme.error
                                        isFilled -> PrimaryAccent
                                        else -> colors.surfaceElevated
                                    }
                                )
                                .border(
                                    1.dp,
                                    when {
                                        errorMessage != null -> MaterialTheme.colorScheme.error
                                        isFilled -> PrimaryAccent
                                        else -> MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
                                    },
                                    CircleShape
                                )
                        )
                    }
                }
            }

            // Keypad Section (Bottom 46%)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(0.48f),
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
                                    .background(colors.surface)
                                    .border(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f), CircleShape)
                                    .clickable { onDigitClick(digit) },
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = digit,
                                    fontSize = 22.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = colors.textPrimary
                                )
                            }
                        }
                    }
                }

                // Bottom Keypad Row: Biometric / 0 / Backspace
                Row(
                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Biometric button (Only in LOCKED state)
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(56.dp)
                            .clip(CircleShape)
                            .clickable(enabled = authState == VaultAuthState.LOCKED) {
                                if (authState == VaultAuthState.LOCKED) onBiometricClick()
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        if (authState == VaultAuthState.LOCKED) {
                            Icon(
                                imageVector = Icons.Default.Fingerprint,
                                contentDescription = "Fingerprint",
                                tint = PrimaryAccent,
                                modifier = Modifier.size(28.dp)
                            )
                        }
                    }

                    // 0 button
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(56.dp)
                            .clip(CircleShape)
                            .background(colors.surface)
                            .border(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f), CircleShape)
                            .clickable { onDigitClick("0") },
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "0",
                            fontSize = 22.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = colors.textPrimary
                        )
                    }

                    // Backspace button
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(56.dp)
                            .clip(CircleShape)
                            .clickable { onBackspace() },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.Backspace,
                            contentDescription = "Backspace",
                            tint = colors.textPrimary,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }
            }

            // Bottom Actions (Forgot PIN or Cancel Reset)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 8.dp),
                contentAlignment = Alignment.Center
            ) {
                if (authState == VaultAuthState.LOCKED) {
                    TextButton(onClick = onForgotVaultPin) {
                        Text(
                            text = "Forgot Vault PIN? Reset with Master Passcode",
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = PrimaryAccent
                        )
                    }
                } else if (authState == VaultAuthState.RESET_VERIFY_MAIN_PIN) {
                    TextButton(onClick = onCancelReset) {
                        Text(
                            text = "Cancel",
                            fontSize = 13.sp,
                            color = colors.textSecondary
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun VaultDocumentRow(
    doc: VaultDocument,
    onClick: () -> Unit,
    onUnhide: () -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = ZenvoraTheme.colors

    // Convert VaultDocument to transient DocumentEntity for thumbnail rendering
    val transientEntity = remember(doc.id) {
        DocumentEntity(
            id = doc.id,
            uriString = doc.uriString,
            displayName = doc.displayName,
            originalName = doc.originalName,
            mimeType = doc.mimeType,
            sizeBytes = doc.sizeBytes,
            categoryId = doc.categoryId,
            folderId = doc.folderId,
            localCopyPath = doc.localCopyPath,
            createdAt = doc.hiddenAt,
            modifiedAt = doc.hiddenAt,
            extractedText = doc.extractedText,
            processingStatus = "COMPLETED"
        )
    }

    ZenvoraCard(
        modifier = modifier.fillMaxWidth(),
        level = ZenvoraElevationLevel.LEVEL_1,
        onClick = null
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                modifier = Modifier
                    .weight(1f)
                    .clickable(onClick = onClick),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                DocumentThumbnailView(
                    document = transientEntity,
                    width = 40.dp,
                    height = 46.dp
                )

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = doc.displayName,
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.5.sp
                        ),
                        color = colors.textPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )

                    Spacer(modifier = Modifier.height(2.dp))

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .clip(ShapePill)
                                .background(Color(0xFF005C3E).copy(alpha = 0.12f))
                                .padding(horizontal = 6.dp, vertical = 1.5.dp)
                        ) {
                            Text(
                                text = "Vault",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 10.sp
                                ),
                                color = Color(0xFF005C3E),
                                maxLines = 1
                            )
                        }

                        Text(
                            text = "${Formatters.formatShortTimestamp(doc.hiddenAt)} • ${Formatters.formatFileSize(doc.sizeBytes)}",
                            style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.sp),
                            color = colors.textSecondary,
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            Row(verticalAlignment = Alignment.CenterVertically) {
                // Unhide / Restore button
                IconButton(
                    onClick = onUnhide,
                    modifier = Modifier.size(34.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.LockOpen,
                        contentDescription = "Unhide to Library",
                        tint = PrimaryAccent,
                        modifier = Modifier.size(20.dp)
                    )
                }

                // Permanent Delete button
                IconButton(
                    onClick = onDelete,
                    modifier = Modifier.size(34.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Delete,
                        contentDescription = "Delete Permanently",
                        tint = Color(0xFFEF4444),
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }
    }
}
