package com.zenvora.app.presentation.settings

import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.HelpCenter
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.BrightnessAuto
import androidx.compose.material.icons.filled.Category
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.CleaningServices
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.DeleteForever
import androidx.compose.material.icons.filled.DocumentScanner
import androidx.compose.material.icons.filled.Fingerprint
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.Gavel
import androidx.compose.material.icons.filled.HelpCenter
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.filled.Password
import androidx.compose.material.icons.filled.Policy
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.SmartToy
import androidx.compose.material.icons.filled.StarRate
import androidx.compose.material.icons.filled.Translate
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.activity.result.PickVisualMediaRequest
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.filled.AddPhotoAlternate
import androidx.compose.material.icons.filled.Cake
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.ui.layout.ContentScale
import coil3.compose.AsyncImage
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.material.icons.filled.Backup
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material3.LinearProgressIndicator
import com.zenvora.app.data.backup.RestoreStrategy
import com.zenvora.app.R
import com.zenvora.app.core.designsystem.component.ZenvoraBackground
import com.zenvora.app.core.designsystem.component.ZenvoraCard
import com.zenvora.app.core.designsystem.theme.AppThemeMode
import com.zenvora.app.core.designsystem.theme.PrimaryAccent
import com.zenvora.app.core.designsystem.theme.SecondaryAccent
import com.zenvora.app.core.util.Formatters
import androidx.compose.material.icons.filled.SystemUpdate
import com.zenvora.app.BuildConfig
import com.zenvora.app.core.monetization.AdMobInterstitialManager
import com.zenvora.app.core.util.AppUpdateHelper
import com.zenvora.app.core.util.ReviewPromptManager
import com.zenvora.app.core.util.WebLinkHelper

enum class PostBackupAction {
    NONE,
    SIGN_OUT,
    DELETE_ACCOUNT
}

@Composable
fun SettingsScreen(
    onNavigateToAuth: () -> Unit = {},
    onNavigateToSetPassword: () -> Unit = {},
    onNavigateBack: () -> Unit = {},
    onStartTour: () -> Unit = {
        com.zenvora.app.core.util.OnboardingTourManager.startTourManually()
        onNavigateBack()
    },
    modifier: Modifier = Modifier,
    viewModel: SettingsViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsState()
    val context = LocalContext.current

    var showSignOutDialog by remember { mutableStateOf(false) }
    var showSkipSignOutConfirm by remember { mutableStateOf(false) }
    var showDeleteAccountDialog by remember { mutableStateOf(false) }
    var showSkipDeleteConfirm by remember { mutableStateOf(false) }
    var showAboutDialog by remember { mutableStateOf(false) }
    var postBackupAction by remember { mutableStateOf(PostBackupAction.NONE) }

    val createBackupLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/octet-stream")
    ) { uri ->
        if (uri != null) {
            viewModel.startCreateBackup(uri)
        } else {
            // User cancelled file creation
            postBackupAction = PostBackupAction.NONE
        }
    }

    androidx.compose.runtime.LaunchedEffect(state.backupSummary) {
        if (state.backupSummary != null) {
            when (postBackupAction) {
                PostBackupAction.SIGN_OUT -> {
                    postBackupAction = PostBackupAction.NONE
                    viewModel.signOut {
                        android.widget.Toast.makeText(context, "Backup complete. Signed out safely.", android.widget.Toast.LENGTH_SHORT).show()
                        onNavigateToAuth()
                    }
                }
                PostBackupAction.DELETE_ACCOUNT -> {
                    postBackupAction = PostBackupAction.NONE
                    viewModel.deleteAccount(
                        onSuccess = {
                            android.widget.Toast.makeText(context, "Backup complete. Account deleted. Local library preserved.", android.widget.Toast.LENGTH_LONG).show()
                            onNavigateToAuth()
                        },
                        onError = { err ->
                            android.widget.Toast.makeText(context, "Account deletion failed: $err", android.widget.Toast.LENGTH_LONG).show()
                        }
                    )
                }
                PostBackupAction.NONE -> {}
            }
        }
    }

    androidx.compose.runtime.LaunchedEffect(state.backupError) {
        if (state.backupError != null && postBackupAction != PostBackupAction.NONE) {
            postBackupAction = PostBackupAction.NONE
            android.widget.Toast.makeText(context, "Backup export failed: ${state.backupError}. Session kept active.", android.widget.Toast.LENGTH_LONG).show()
        }
    }

    var pendingRestoreUri by remember { mutableStateOf<Uri?>(null) }
    var showRestoreConfirmDialog by remember { mutableStateOf(false) }

    val openBackupLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            pendingRestoreUri = uri
            viewModel.validateSelectedBackup(uri)
            showRestoreConfirmDialog = true
        }
    }

    var showEditProfileDialog by remember { mutableStateOf(false) }
    var showPrivacyDialog by remember { mutableStateOf(false) }
    var showTermsDialog by remember { mutableStateOf(false) }
    var showPasscodeOptionDialog by remember { mutableStateOf(false) }
    var showResetVaultPinDialog by remember { mutableStateOf(false) }
    var editName by remember { mutableStateOf("") }
    var editPhone by remember { mutableStateOf("") }
    var editDob by remember { mutableStateOf("") }
    var editPhotoUri by remember { mutableStateOf<String?>(null) }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            editPhotoUri = uri.toString()
        }
    }

    val folderPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocumentTree()
    ) { uri ->
        if (uri != null) {
            try {
                val takeFlags = Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION
                context.contentResolver.takePersistableUriPermission(uri, takeFlags)
            } catch (_: Exception) {}
            viewModel.setDefaultSaveFolder(uri)
            Toast.makeText(context, "Default save folder updated!", Toast.LENGTH_SHORT).show()
        }
    }

    ZenvoraBackground(modifier = modifier) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 20.dp, bottom = 136.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            // Header with Back Button
            item {
                Column(modifier = Modifier.padding(bottom = 6.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(
                            onClick = onNavigateBack,
                            modifier = Modifier.size(40.dp)
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = "Back",
                                tint = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.size(24.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Column {
                            Text(
                                text = "Settings",
                                fontSize = 24.sp,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "Account, preferences & offline tools",
                                fontSize = 12.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            // GROUP 1: Account & Identity
            item {
                SettingsSectionHeader(title = "Account & Identity")
                ZenvoraCard(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            com.zenvora.app.core.designsystem.component.ZenvoraUserAvatar(
                                photoUrl = state.userPhotoUri,
                                displayName = state.userName,
                                email = state.userEmail,
                                size = 52.dp,
                                shape = RoundedCornerShape(16.dp),
                                showOnlineDot = false
                            )
                            Spacer(modifier = Modifier.width(14.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Text(
                                        text = state.userName,
                                        fontSize = 15.sp,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        modifier = Modifier.weight(1f, fill = false)
                                    )
                                    Icon(
                                        imageVector = Icons.Default.CheckCircle,
                                        contentDescription = null,
                                        tint = PrimaryAccent,
                                        modifier = Modifier.size(15.dp)
                                    )
                                }
                                Text(
                                    text = state.userEmail,
                                    fontSize = 12.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                if (!state.userPhone.isNullOrBlank() || !state.userDob.isNullOrBlank()) {
                                    Spacer(modifier = Modifier.height(2.dp))
                                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        if (!state.userPhone.isNullOrBlank()) {
                                            Text(
                                                text = state.userPhone ?: "",
                                                fontSize = 11.sp,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f)
                                            )
                                        }
                                        if (!state.userDob.isNullOrBlank()) {
                                            Text(
                                                text = "• ${state.userDob}",
                                                fontSize = 11.sp,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f)
                                            )
                                        }
                                    }
                                }
                            }
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(50))
                                        .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))
                                        .padding(horizontal = 8.dp, vertical = 4.dp)
                                ) {
                                    Text(
                                        text = state.authMethod,
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                IconButton(
                                    onClick = {
                                        editName = state.userName
                                        editPhone = state.userPhone ?: com.zenvora.app.core.telemetry.UserTelemetryManager.getUserPhoneNumber(context)
                                        editDob = state.userDob ?: ""
                                        editPhotoUri = state.userPhotoUri
                                        showEditProfileDialog = true
                                    },
                                    modifier = Modifier.size(36.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Edit,
                                        contentDescription = "Edit Profile",
                                        tint = PrimaryAccent,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }


            // GROUP 3: App Lock & Security
            item {
                SettingsSectionHeader(title = "App Lock & Security")
                ZenvoraCard(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        // App Lock toggle
                        SettingsSwitchRow(
                            icon = Icons.Default.Lock,
                            title = "App Lock",
                            subtitle = "Require authentication on launch",
                            checked = state.appLockEnabled,
                            onCheckedChange = { viewModel.toggleAppLock() }
                        )

                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f))

                        // Reset / Change Passcode (Normal App or Private Vault)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { showPasscodeOptionDialog = true }
                                .padding(vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(38.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Password,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Reset / Change Passcode",
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = "For Normal App Lock or Private Vault",
                                    fontSize = 12.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Icon(
                                imageVector = Icons.Default.ChevronRight,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(20.dp)
                            )
                        }

                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f))

                        // Biometric unlock
                        SettingsSwitchRow(
                            icon = Icons.Default.Fingerprint,
                            title = "Biometric Unlock",
                            subtitle = "Fingerprint & Face Unlock",
                            checked = state.biometricEnabled,
                            onCheckedChange = { viewModel.toggleBiometric() }
                        )
                    }
                }
            }

            // GROUP 4: Appearance & Display
            item {
                val systemInDark = androidx.compose.foundation.isSystemInDarkTheme()
                val isSystem = state.themeMode == AppThemeMode.SYSTEM
                val effectiveDark = if (isSystem) systemInDark else (state.themeMode == AppThemeMode.DARK)

                SettingsSectionHeader(title = "Display & Appearance")
                ZenvoraCard(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        // Toggle 1: App vs System Theme
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(38.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(if (isSystem) PrimaryAccent.copy(alpha = 0.12f) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.BrightnessAuto,
                                    contentDescription = null,
                                    tint = if (isSystem) PrimaryAccent else MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "System Theme",
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = if (isSystem) "Follows Android system appearance" else "Using custom app theme",
                                    fontSize = 12.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = "App",
                                    fontSize = 12.sp,
                                    fontWeight = if (!isSystem) FontWeight.Bold else FontWeight.Normal,
                                    color = if (!isSystem) PrimaryAccent else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f)
                                )
                                Switch(
                                    checked = isSystem,
                                    onCheckedChange = { checked ->
                                        if (checked) {
                                            viewModel.setThemeMode(AppThemeMode.SYSTEM)
                                        } else {
                                            viewModel.setThemeMode(if (systemInDark) AppThemeMode.DARK else AppThemeMode.LIGHT)
                                        }
                                    },
                                    colors = SwitchDefaults.colors(
                                        checkedThumbColor = Color.White,
                                        checkedTrackColor = PrimaryAccent
                                    )
                                )
                                Text(
                                    text = "System",
                                    fontSize = 12.sp,
                                    fontWeight = if (isSystem) FontWeight.Bold else FontWeight.Normal,
                                    color = if (isSystem) PrimaryAccent else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f)
                                )
                            }
                        }

                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f))

                        // Toggle 2: Light vs Dark Theme (Disabled when System Theme is active)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(38.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(
                                        if (isSystem) MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f)
                                        else if (effectiveDark) PrimaryAccent.copy(alpha = 0.12f)
                                        else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = if (effectiveDark) Icons.Default.DarkMode else Icons.Default.LightMode,
                                    contentDescription = null,
                                    tint = if (isSystem) MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f)
                                           else if (effectiveDark) PrimaryAccent
                                           else MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Light / Dark",
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = if (isSystem) MaterialTheme.colorScheme.onSurface.copy(alpha = 0.4f) else MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = if (isSystem) "Disabled when system theme is active"
                                           else if (effectiveDark) "Dark mode enabled"
                                           else "Light mode enabled",
                                    fontSize = 12.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = if (isSystem) 0.5f else 1f)
                                )
                            }
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = "Light",
                                    fontSize = 12.sp,
                                    fontWeight = if (!isSystem && !effectiveDark) FontWeight.Bold else FontWeight.Normal,
                                    color = if (isSystem) MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.3f)
                                           else if (!effectiveDark) PrimaryAccent
                                           else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f)
                                )
                                Switch(
                                    checked = effectiveDark,
                                    enabled = !isSystem,
                                    onCheckedChange = { checked ->
                                        viewModel.setThemeMode(if (checked) AppThemeMode.DARK else AppThemeMode.LIGHT)
                                    },
                                    colors = SwitchDefaults.colors(
                                        checkedThumbColor = Color.White,
                                        checkedTrackColor = PrimaryAccent,
                                        disabledCheckedTrackColor = PrimaryAccent.copy(alpha = 0.3f),
                                        disabledUncheckedTrackColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f)
                                    )
                                )
                                Text(
                                    text = "Dark",
                                    fontSize = 12.sp,
                                    fontWeight = if (!isSystem && effectiveDark) FontWeight.Bold else FontWeight.Normal,
                                    color = if (isSystem) MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.3f)
                                           else if (effectiveDark) PrimaryAccent
                                           else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f)
                                )
                            }
                        }
                    }
                }
            }

            // GROUP 5: Intelligent Filing
            item {
                SettingsSectionHeader(title = "Intelligent Filing")
                ZenvoraCard(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        SettingsSwitchRow(
                            icon = Icons.Default.Category,
                            title = "Auto-categorize",
                            subtitle = "ID, Bills, Legal & Certificates",
                            checked = state.autoCategorize,
                            onCheckedChange = { viewModel.toggleAutoCategorize() }
                        )

                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f))

                        SettingsSwitchRow(
                            icon = Icons.Default.SmartToy,
                            title = "Auto-rename Scans",
                            subtitle = "Suggest titles using OCR headers",
                            checked = state.autoRename,
                            onCheckedChange = { viewModel.toggleAutoRename() }
                        )

                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f))

                        // Changeable Default Save Folder
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .clickable {
                                    folderPickerLauncher.launch(null)
                                }
                                .padding(vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(38.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(PrimaryAccent.copy(alpha = 0.12f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.FolderOpen,
                                    contentDescription = null,
                                    tint = PrimaryAccent,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Default Save Folder",
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = state.defaultSaveFolderPath,
                                    fontSize = 12.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(PrimaryAccent.copy(alpha = 0.1f))
                                    .padding(horizontal = 10.dp, vertical = 6.dp)
                            ) {
                                Text(
                                    text = "Change",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = PrimaryAccent
                                )
                            }
                        }
                    }
                }
            }

            // GROUP: Local Backup & Restore (Compact)
            item {
                SettingsSectionHeader(title = "Local Backup & Restore")
                ZenvoraCard(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(34.dp)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(PrimaryAccent.copy(alpha = 0.15f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Backup,
                                    contentDescription = null,
                                    tint = PrimaryAccent,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Complete Local Archive",
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = "Encrypted offline backup (.zenbackup)",
                                    fontSize = 11.5.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Text(
                                text = "${state.estimatedBackupDocs} docs • ${Formatters.formatFileSize(state.estimatedBackupBytes)}",
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = PrimaryAccent
                            )
                        }

                        // Active Progress Bar
                        if (state.isBackupRunning || state.isRestoreRunning) {
                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                LinearProgressIndicator(
                                    progress = { if (state.isBackupRunning) state.backupProgress else state.restoreProgress },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(4.dp)
                                        .clip(RoundedCornerShape(2.dp)),
                                    color = PrimaryAccent
                                )
                                Text(
                                    text = state.backupStatusMessage ?: state.restoreStatusMessage ?: "Processing...",
                                    fontSize = 11.sp,
                                    color = PrimaryAccent,
                                    fontWeight = FontWeight.Medium
                                )
                            }
                        }

                        // Action Buttons: Create Backup & Restore
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Button(
                                onClick = {
                                    createBackupLauncher.launch(state.suggestedBackupFileName)
                                },
                                enabled = !state.isBackupRunning && !state.isRestoreRunning,
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp),
                                modifier = Modifier
                                    .weight(1.1f)
                                    .height(38.dp),
                                shape = RoundedCornerShape(10.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = PrimaryAccent,
                                    contentColor = Color.White
                                )
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Backup,
                                    contentDescription = null,
                                    modifier = Modifier.size(15.dp)
                                )
                                Spacer(modifier = Modifier.width(5.dp))
                                Text(
                                    text = "Create Backup",
                                    fontSize = 12.sp,
                                    maxLines = 1,
                                    softWrap = false,
                                    fontWeight = FontWeight.Bold
                                )
                            }

                            OutlinedButton(
                                onClick = {
                                    openBackupLauncher.launch(arrayOf("*/*", "application/octet-stream", "application/zip"))
                                },
                                enabled = !state.isBackupRunning && !state.isRestoreRunning,
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp),
                                modifier = Modifier
                                    .weight(0.9f)
                                    .height(38.dp),
                                shape = RoundedCornerShape(10.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Restore,
                                    contentDescription = null,
                                    modifier = Modifier.size(15.dp)
                                )
                                Spacer(modifier = Modifier.width(5.dp))
                                Text(
                                    text = "Restore",
                                    fontSize = 12.sp,
                                    maxLines = 1,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                    }
                }
            }

            // GROUP 8: Support & Legal
            item {
                SettingsSectionHeader(title = "Support & Legal")
                ZenvoraCard(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(8.dp)) {
                        SettingsLinkRow(
                            icon = Icons.Default.StarRate,
                            title = "Rate Zenvora on Play Store",
                            subtitle = "Share your feedback & support us",
                            onClick = {
                                val activity = AdMobInterstitialManager.findActivity(context)
                                if (activity != null) {
                                    ReviewPromptManager.launchReviewFlow(activity)
                                } else {
                                    ReviewPromptManager.openPlayStore(context)
                                }
                            }
                        )
                        SettingsLinkRow(
                            icon = Icons.Default.Share,
                            title = "Share with colleagues",
                            subtitle = "Invite friends to offline document sovereignty",
                            onClick = {
                                val sendIntent = Intent().apply {
                                    action = Intent.ACTION_SEND
                                    putExtra(
                                        Intent.EXTRA_TEXT,
                                        "Manage, scan, and organize your documents securely with Zenvora - On-Device AI Document Manager!\n\nDownload on Google Play: https://play.google.com/store/apps/details?id=com.xpeartz.zenvora"
                                    )
                                    type = "text/plain"
                                }
                                context.startActivity(Intent.createChooser(sendIntent, "Share Zenvora"))
                            }
                        )
                        SettingsLinkRow(
                            icon = Icons.AutoMirrored.Filled.HelpCenter,
                            title = "Send feedback & bugs",
                            subtitle = "help@xpeartz.com",
                            onClick = {
                                val emailIntent = Intent(Intent.ACTION_SENDTO).apply {
                                    data = Uri.parse("mailto:help@xpeartz.com")
                                    putExtra(
                                        Intent.EXTRA_SUBJECT,
                                        "Zenvora Feedback & Bug Report (v${BuildConfig.VERSION_NAME})"
                                    )
                                    putExtra(
                                        Intent.EXTRA_TEXT,
                                        "\n\n---\nApp: Zenvora v${BuildConfig.VERSION_NAME} (Build ${BuildConfig.VERSION_CODE})\nAndroid: ${android.os.Build.VERSION.RELEASE} (API ${android.os.Build.VERSION.SDK_INT})\nDevice: ${android.os.Build.MANUFACTURER} ${android.os.Build.MODEL}"
                                    )
                                }
                                try {
                                    context.startActivity(Intent.createChooser(emailIntent, "Send Feedback & Bugs"))
                                } catch (_: Exception) {
                                    Toast.makeText(context, "Contact: help@xpeartz.com", Toast.LENGTH_LONG).show()
                                }
                            }
                        )
                        SettingsLinkRow(
                            icon = Icons.Default.SystemUpdate,
                            title = "Check for Updates",
                            subtitle = "Installed: v${BuildConfig.VERSION_NAME}",
                            onClick = {
                                val activity = AdMobInterstitialManager.findActivity(context)
                                if (activity != null) {
                                    Toast.makeText(context, "Checking Google Play for updates...", Toast.LENGTH_SHORT).show()
                                    AppUpdateHelper.checkForUpdate(
                                        activity = activity,
                                        onNoUpdateAvailable = {
                                            Toast.makeText(context, "Zenvora is up to date! (v${BuildConfig.VERSION_NAME})", Toast.LENGTH_SHORT).show()
                                        },
                                        onError = {
                                            Toast.makeText(context, "Latest version installed (v${BuildConfig.VERSION_NAME})", Toast.LENGTH_SHORT).show()
                                        }
                                    )
                                } else {
                                    ReviewPromptManager.openPlayStore(context)
                                }
                            }
                        )
                        HorizontalDivider(
                            modifier = Modifier.padding(vertical = 4.dp),
                            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f)
                        )
                        SettingsLinkRow(
                            icon = Icons.Default.Policy,
                            title = "Privacy Policy",
                            onClick = {
                                WebLinkHelper.openPrivacyPolicy(context)
                            }
                        )
                        SettingsLinkRow(
                            icon = Icons.Default.Gavel,
                            title = "Terms of Service",
                            onClick = {
                                WebLinkHelper.openTermsOfService(context)
                            }
                        )
                        SettingsLinkRow(
                            icon = Icons.Default.Info,
                            title = "About Zenvora",
                            subtitle = "v${BuildConfig.VERSION_NAME} (Build ${BuildConfig.VERSION_CODE})",
                            onClick = {
                                showAboutDialog = true
                            }
                        )
                        SettingsLinkRow(
                            icon = Icons.Default.AutoAwesome,
                            title = "App Feature Tour",
                            subtitle = "Revisit Home, AI Assistant, and Secret Vault",
                            onClick = onStartTour
                        )
                    }
                }
            }

            // GROUP 8.5: Account Actions (Sign Out & Delete Account moved below About Zenvora)
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    OutlinedButton(
                        onClick = { showSignOutDialog = true },
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp),
                        shape = RoundedCornerShape(14.dp),
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp)
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.Logout,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "Sign Out",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }

                    Button(
                        onClick = { showDeleteAccountDialog = true },
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp),
                        shape = RoundedCornerShape(14.dp),
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.6f),
                            contentColor = MaterialTheme.colorScheme.error
                        )
                    ) {
                        Icon(
                            imageVector = Icons.Default.DeleteForever,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "Delete Account",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }

            // GROUP 9: App Brand Footer
            item {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 12.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(46.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Image(
                            painter = painterResource(id = R.drawable.zenvora_symbol),
                            contentDescription = "Zenvora Emblem",
                            modifier = Modifier.size(34.dp)
                        )
                    }
                    Text(
                        text = "Zenvora",
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "Build v${BuildConfig.VERSION_NAME} (Release 2026.10) • On-device Engine",
                        fontSize = 11.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    Spacer(modifier = Modifier.height(4.dp))

                    // Official Xpeartz Technologies attribution badge
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(20.dp))
                            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))
                            .border(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f), RoundedCornerShape(20.dp))
                            .clickable {
                                WebLinkHelper.openXpeartzWebsite(context)
                            }
                            .padding(horizontal = 12.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Image(
                            painter = painterResource(id = R.drawable.xpeartz_symbol),
                            contentDescription = "Xpeartz Technologies",
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = "Made by Xpeartz Technologies",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = SecondaryAccent
                        )
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.OpenInNew,
                            contentDescription = null,
                            tint = SecondaryAccent.copy(alpha = 0.8f),
                            modifier = Modifier.size(12.dp)
                        )
                    }
                }
            }
        }

        // Sign Out Dialog (Section 11: Back Up, Skip, Cancel)
        if (showSignOutDialog) {
            AlertDialog(
                onDismissRequest = { showSignOutDialog = false },
                title = { Text(text = "Sign Out", fontWeight = FontWeight.Bold) },
                text = {
                    Text(
                        "Before signing out, would you like to back up your document library?\n\n" +
                        "Your local files will remain safely stored on this device, but creating a backup ensures your data is protected against device loss."
                    )
                },
                confirmButton = {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        TextButton(
                            onClick = {
                                showSignOutDialog = false
                                showSkipSignOutConfirm = true
                            }
                        ) {
                            Text("Skip")
                        }
                        Button(
                            onClick = {
                                showSignOutDialog = false
                                postBackupAction = PostBackupAction.SIGN_OUT
                                createBackupLauncher.launch(state.suggestedBackupFileName)
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = PrimaryAccent)
                        ) {
                            Text("Back Up")
                        }
                    }
                },
                dismissButton = {
                    TextButton(onClick = { showSignOutDialog = false }) {
                        Text("Cancel")
                    }
                }
            )
        }

        // Skip Backup Confirmation Dialog (Section 11)
        if (showSkipSignOutConfirm) {
            AlertDialog(
                onDismissRequest = { showSkipSignOutConfirm = false },
                title = { Text(text = "Sign out without backup?", fontWeight = FontWeight.Bold) },
                text = {
                    Text(
                        "Are you sure you want to sign out without creating a backup?\n\n" +
                        "Your documents will remain stored locally on this device, but you will not have an export archive."
                    )
                },
                confirmButton = {
                    TextButton(
                        onClick = {
                            showSkipSignOutConfirm = false
                            viewModel.signOut {
                                Toast.makeText(context, "Signed out safely. Local files preserved.", Toast.LENGTH_SHORT).show()
                                onNavigateToAuth()
                            }
                        }
                    ) {
                        Text("Sign Out Anyway", color = MaterialTheme.colorScheme.error)
                    }
                },
                dismissButton = {
                    TextButton(onClick = { showSkipSignOutConfirm = false }) {
                        Text("Cancel")
                    }
                }
            )
        }

        // Restore Confirmation & Strategy Dialog
        if (showRestoreConfirmDialog) {
            val validation = state.restoreValidation
            AlertDialog(
                onDismissRequest = {
                    showRestoreConfirmDialog = false
                    viewModel.clearRestoreFeedback()
                },
                title = { Text(text = "Restore Library", fontWeight = FontWeight.Bold) },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        if (validation != null && validation.isValid) {
                            Text(
                                text = "Archive Verified!\n\n• Documents: ${validation.documentCount}\n• Archived Files: ${validation.fileEntriesCount}\n• Format Version: ${validation.formatVersion}",
                                fontSize = 13.sp
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "Choose how you want to restore:",
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 13.sp
                            )
                        } else if (state.isRestoreRunning) {
                            Text("Validating archive integrity...")
                        } else {
                            Text(
                                text = state.restoreError ?: "Invalid or corrupt backup archive.",
                                color = MaterialTheme.colorScheme.error,
                                fontSize = 13.sp
                            )
                        }
                    }
                },
                confirmButton = {
                    if (validation != null && validation.isValid && pendingRestoreUri != null) {
                        Button(
                            onClick = {
                                showRestoreConfirmDialog = false
                                viewModel.startRestoreBackup(pendingRestoreUri!!, RestoreStrategy.MERGE)
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = PrimaryAccent)
                        ) {
                            Text("Merge (Keep existing)")
                        }
                    } else {
                        TextButton(onClick = {
                            showRestoreConfirmDialog = false
                            viewModel.clearRestoreFeedback()
                        }) {
                            Text("Close")
                        }
                    }
                },
                dismissButton = {
                    if (validation != null && validation.isValid && pendingRestoreUri != null) {
                        TextButton(onClick = {
                            showRestoreConfirmDialog = false
                            viewModel.startRestoreBackup(pendingRestoreUri!!, RestoreStrategy.REPLACE)
                        }) {
                            Text("Replace Library", color = MaterialTheme.colorScheme.error)
                        }
                    }
                }
            )
        }

        // Backup Summary Dialog
        if (state.backupSummary != null) {
            val summary = state.backupSummary!!
            AlertDialog(
                onDismissRequest = { viewModel.clearBackupFeedback() },
                title = { Text("Backup Created", fontWeight = FontWeight.Bold) },
                text = {
                    Text(
                        "Backup archive generated successfully!\n\n" +
                        "• Documents: ${summary.totalDocuments}\n" +
                        "• Files Archived: ${summary.filesArchived}\n" +
                        "• Files Skipped: ${summary.filesSkipped}\n" +
                        "• Archive Size: ${Formatters.formatFileSize(summary.totalBytesWritten)}\n\n" +
                        "Saved to: ${summary.outputFileName}"
                    )
                },
                confirmButton = {
                    Button(
                        onClick = { viewModel.clearBackupFeedback() },
                        colors = ButtonDefaults.buttonColors(containerColor = PrimaryAccent)
                    ) {
                        Text("OK")
                    }
                }
            )
        }

        // Backup Error Dialog
        if (state.backupError != null) {
            AlertDialog(
                onDismissRequest = { viewModel.clearBackupFeedback() },
                title = { Text("Backup Error", fontWeight = FontWeight.Bold) },
                text = { Text(state.backupError!!) },
                confirmButton = {
                    Button(onClick = { viewModel.clearBackupFeedback() }) {
                        Text("OK")
                    }
                }
            )
        }

        // Restore Summary Dialog
        if (state.restoreSummary != null) {
            val summary = state.restoreSummary!!
            AlertDialog(
                onDismissRequest = { viewModel.clearRestoreFeedback() },
                title = { Text("Restore Completed", fontWeight = FontWeight.Bold) },
                text = {
                    Text(
                        "Library restored successfully!\n\n" +
                        "• Documents Restored: ${summary.documentsRestored}\n" +
                        "• Folders Restored: ${summary.foldersRestored}\n" +
                        "• Files Extracted: ${summary.filesExtracted}\n" +
                        "• Skipped Duplicates: ${summary.documentsSkipped}\n" +
                        "• Search Indexes: Rebuilt\n\n" +
                        summary.message
                    )
                },
                confirmButton = {
                    Button(
                        onClick = { viewModel.clearRestoreFeedback() },
                        colors = ButtonDefaults.buttonColors(containerColor = PrimaryAccent)
                    ) {
                        Text("Done")
                    }
                }
            )
        }

        // Restore Error Dialog
        if (state.restoreError != null && !showRestoreConfirmDialog) {
            AlertDialog(
                onDismissRequest = { viewModel.clearRestoreFeedback() },
                title = { Text("Restore Notice", fontWeight = FontWeight.Bold) },
                text = { Text(state.restoreError!!) },
                confirmButton = {
                    Button(onClick = { viewModel.clearRestoreFeedback() }) {
                        Text("OK")
                    }
                }
            )
        }

        // Delete Account Dialog (Section 12: Explanation, Backup offer, Confirmations, Local library preservation)
        if (showDeleteAccountDialog) {
            AlertDialog(
                onDismissRequest = { showDeleteAccountDialog = false },
                title = { Text(text = "Delete Account", fontWeight = FontWeight.Bold) },
                text = {
                    Text(
                        "Deleting your Firebase account permanently deletes your authentication credentials and cloud profile.\n\n" +
                        "• Local Data Guarantee:\nYour on-device document library will NOT be deleted and will remain intact on this device.\n\n" +
                        "Would you like to export a local backup before deleting your account?"
                    )
                },
                confirmButton = {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        TextButton(
                            onClick = {
                                showDeleteAccountDialog = false
                                showSkipDeleteConfirm = true
                            }
                        ) {
                            Text("Skip Backup")
                        }
                        Button(
                            onClick = {
                                showDeleteAccountDialog = false
                                postBackupAction = PostBackupAction.DELETE_ACCOUNT
                                createBackupLauncher.launch(state.suggestedBackupFileName)
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = PrimaryAccent)
                        ) {
                            Text("Back Up & Delete")
                        }
                    }
                },
                dismissButton = {
                    TextButton(onClick = { showDeleteAccountDialog = false }) {
                        Text("Cancel")
                    }
                }
            )
        }

        // Skip Backup for Delete Account Confirmation Dialog (Section 12)
        if (showSkipDeleteConfirm) {
            AlertDialog(
                onDismissRequest = { showSkipDeleteConfirm = false },
                title = { Text(text = "Confirm Account Deletion", fontWeight = FontWeight.Bold) },
                text = {
                    Text(
                        "Are you sure you want to delete your account without creating a backup?\n\n" +
                        "This will permanently delete your Firebase account. Your local documents will remain on this phone."
                    )
                },
                confirmButton = {
                    TextButton(
                        onClick = {
                            showSkipDeleteConfirm = false
                            viewModel.deleteAccount(
                                onSuccess = {
                                    Toast.makeText(context, "Account deleted. Local library preserved.", Toast.LENGTH_SHORT).show()
                                    onNavigateToAuth()
                                },
                                onError = { err ->
                                    Toast.makeText(context, "Deletion failed: $err", Toast.LENGTH_LONG).show()
                                }
                            )
                        }
                    ) {
                        Text("Delete Account", color = MaterialTheme.colorScheme.error)
                    }
                },
                dismissButton = {
                    TextButton(onClick = { showSkipDeleteConfirm = false }) {
                        Text("Cancel")
                    }
                }
            )
        }

        // Edit Profile Dialog (Phase 2)
        if (showEditProfileDialog) {
            AlertDialog(
                onDismissRequest = { showEditProfileDialog = false },
                title = {
                    Text(text = "Edit Profile", fontWeight = FontWeight.Bold)
                },
                text = {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        // Profile Photo Preview + Picker
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(60.dp)
                                    .clip(CircleShape)
                                    .background(MaterialTheme.colorScheme.surfaceVariant),
                                contentAlignment = Alignment.Center
                            ) {
                                if (editPhotoUri != null) {
                                    AsyncImage(
                                        model = editPhotoUri,
                                        contentDescription = "Profile Photo",
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .clip(CircleShape),
                                        contentScale = ContentScale.Crop
                                    )
                                } else {
                                    val initial = editName.ifBlank { state.userName }.firstOrNull()?.uppercaseChar()?.toString() ?: "Z"
                                    Text(
                                        text = initial,
                                        fontSize = 24.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = PrimaryAccent
                                    )
                                }
                            }

                            OutlinedButton(
                                onClick = {
                                    photoPickerLauncher.launch(
                                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                    )
                                },
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.AddPhotoAlternate,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(text = if (editPhotoUri != null) "Change Photo" else "Select Photo", fontSize = 12.sp)
                            }
                        }

                        // Display Name
                        OutlinedTextField(
                            value = editName,
                            onValueChange = { editName = it },
                            label = { Text("Display Name") },
                            leadingIcon = {
                                Icon(imageVector = Icons.Default.Person, contentDescription = null, tint = PrimaryAccent)
                            },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(12.dp)
                        )

                        // Read-only Gmail
                        OutlinedTextField(
                            value = state.userEmail,
                            onValueChange = {},
                            readOnly = true,
                            enabled = false,
                            label = { Text("Email (Read-only)") },
                            supportingText = { Text("Managed by Google Account", fontSize = 11.sp) },
                            leadingIcon = {
                                Icon(imageVector = Icons.Default.Email, contentDescription = null, tint = MaterialTheme.colorScheme.outline)
                            },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(12.dp)
                        )

                        // Mobile Number
                        OutlinedTextField(
                            value = editPhone,
                            onValueChange = { editPhone = it },
                            label = { Text("Mobile Number") },
                            placeholder = { Text("+1 (555) 000-0000") },
                            leadingIcon = {
                                Icon(imageVector = Icons.Default.Phone, contentDescription = null, tint = PrimaryAccent)
                            },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(12.dp)
                        )

                        // Date of Birth
                        OutlinedTextField(
                            value = editDob,
                            onValueChange = { editDob = it },
                            label = { Text("Date of Birth") },
                            placeholder = { Text("YYYY-MM-DD") },
                            leadingIcon = {
                                Icon(imageVector = Icons.Default.Cake, contentDescription = null, tint = PrimaryAccent)
                            },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(12.dp)
                        )
                    }
                },
                confirmButton = {
                    Button(
                        onClick = {
                            viewModel.updateProfile(
                                name = editName.ifBlank { state.userName },
                                photoUri = editPhotoUri,
                                phone = editPhone.ifBlank { null },
                                dob = editDob.ifBlank { null }
                            )
                            showEditProfileDialog = false
                            Toast.makeText(context, "Profile updated successfully", Toast.LENGTH_SHORT).show()
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = PrimaryAccent)
                    ) {
                        Text("Save")
                    }
                },
                dismissButton = {
                    TextButton(onClick = { showEditProfileDialog = false }) {
                        Text("Cancel")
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
                            text = "Privacy is at the core of Zenvora.\n\n" +
                                "1. Local Storage: Your documents, photos, and scanned pages are stored strictly in your device's private app storage or Android Storage Access Framework.\n\n" +
                                "2. On-Device AI & OCR: Text recognition and document categorization are processed locally on your device using Google ML Kit models.\n\n" +
                                "3. Authentication & Cloud: Google Sign-In and cloud telemetry are used for authentication and app optimization. Document files remain local on your device.\n\n" +
                                "4. Data Deletion: When you delete documents or folders within Zenvora, they are removed from storage. Account deletion is available under Account Settings.",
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

        // Terms of Service Dialog
        if (showTermsDialog) {
            AlertDialog(
                onDismissRequest = { showTermsDialog = false },
                title = { Text("Terms of Service", fontWeight = FontWeight.Bold) },
                text = {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "1. Acceptance: By using Zenvora, you agree to these Terms of Service.\n\n" +
                                "2. Sovereign Ownership: You retain 100% ownership and intellectual property rights over all documents, images, and content you process with Zenvora.\n\n" +
                                "3. Local Security: You are responsible for maintaining backups of your sensitive documents using Zenvora's local backup and restore feature.\n\n" +
                                "4. Disclaimer: The software is provided as-is without warranty of any kind.",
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

        // About Zenvora Dialog
        if (showAboutDialog) {
            com.zenvora.app.presentation.home.AboutZenvoraDialog(
                context = context,
                onDismissRequest = { showAboutDialog = false }
            )
        }

        // Reset Passcode Option Dialog (Normal App vs Private Vault)
        if (showPasscodeOptionDialog) {
            AlertDialog(
                onDismissRequest = { showPasscodeOptionDialog = false },
                title = {
                    Text(
                        text = "Reset Passcode",
                        fontWeight = FontWeight.Bold,
                        fontSize = 18.sp
                    )
                },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Text(
                            text = "Choose which passcode you would like to change or reset:",
                            fontSize = 13.5.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )

                        // Option 1: Normal Open Application (App Lock PIN)
                        ZenvoraCard(
                            modifier = Modifier.fillMaxWidth(),
                            onClick = {
                                showPasscodeOptionDialog = false
                                onNavigateToSetPassword()
                            }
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
                                        .size(36.dp)
                                        .clip(CircleShape)
                                        .background(PrimaryAccent.copy(alpha = 0.12f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Lock,
                                        contentDescription = null,
                                        tint = PrimaryAccent,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "Normal Open Application",
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 14.sp,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = "Master passcode to unlock app on startup",
                                        fontSize = 12.sp,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }

                        // Option 2: Private Vault
                        ZenvoraCard(
                            modifier = Modifier.fillMaxWidth(),
                            onClick = {
                                showPasscodeOptionDialog = false
                                showResetVaultPinDialog = true
                            }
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
                                        .size(36.dp)
                                        .clip(CircleShape)
                                        .background(Color(0xFF005C3E).copy(alpha = 0.12f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Shield,
                                        contentDescription = null,
                                        tint = Color(0xFF005C3E),
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "Private Vault Passcode",
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 14.sp,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = "Passcode for hidden vault documents",
                                        fontSize = 12.sp,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                },
                confirmButton = {},
                dismissButton = {
                    TextButton(onClick = { showPasscodeOptionDialog = false }) {
                        Text("Cancel")
                    }
                }
            )
        }

        // Reset Vault PIN Dialog
        if (showResetVaultPinDialog) {
            var masterPasscode by remember { mutableStateOf("") }
            var newVaultPin by remember { mutableStateOf("") }
            var isMasterVerified by remember { mutableStateOf(false) }
            var vaultPinError by remember { mutableStateOf<String?>(null) }
            var sameAsAppPinWarning by remember { mutableStateOf(false) }

            AlertDialog(
                onDismissRequest = { showResetVaultPinDialog = false },
                title = {
                    Text(
                        text = if (!isMasterVerified) "Verify Master Passcode" else "New Private Vault PIN",
                        fontWeight = FontWeight.Bold,
                        fontSize = 18.sp
                    )
                },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        if (!isMasterVerified) {
                            Text(
                                text = "Please enter your main app lock master passcode to authorize resetting your Private Vault PIN:",
                                fontSize = 13.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            OutlinedTextField(
                                value = masterPasscode,
                                onValueChange = {
                                    if (it.length <= 6 && it.all { c -> c.isDigit() }) {
                                        masterPasscode = it
                                        vaultPinError = null
                                    }
                                },
                                label = { Text("Master Passcode") },
                                isError = vaultPinError != null,
                                singleLine = true,
                                visualTransformation = androidx.compose.ui.text.input.PasswordVisualTransformation(),
                                keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(
                                    keyboardType = androidx.compose.ui.text.input.KeyboardType.NumberPassword
                                ),
                                modifier = Modifier.fillMaxWidth()
                            )
                            if (vaultPinError != null) {
                                Text(vaultPinError!!, color = MaterialTheme.colorScheme.error, fontSize = 12.sp)
                            }
                        } else {
                            Text(
                                text = "Enter a new 4-digit PIN for your Private Vault:",
                                fontSize = 13.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            OutlinedTextField(
                                value = newVaultPin,
                                onValueChange = {
                                    if (it.length <= 4 && it.all { c -> c.isDigit() }) {
                                        newVaultPin = it
                                        vaultPinError = null
                                        sameAsAppPinWarning = viewModel.isVaultPinSameAsAppPin(it)
                                    }
                                },
                                label = { Text("4-digit Vault PIN") },
                                singleLine = true,
                                visualTransformation = androidx.compose.ui.text.input.PasswordVisualTransformation(),
                                keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(
                                    keyboardType = androidx.compose.ui.text.input.KeyboardType.NumberPassword
                                ),
                                modifier = Modifier.fillMaxWidth()
                            )
                            if (sameAsAppPinWarning) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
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
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                            }
                            if (vaultPinError != null) {
                                Text(vaultPinError!!, color = MaterialTheme.colorScheme.error, fontSize = 12.sp)
                            }
                        }
                    }
                },
                confirmButton = {
                    Button(
                        onClick = {
                            if (!isMasterVerified) {
                                if (viewModel.verifyMainAppPin(masterPasscode)) {
                                    isMasterVerified = true
                                    vaultPinError = null
                                } else {
                                    vaultPinError = "Incorrect master passcode."
                                }
                            } else {
                                if (newVaultPin.length == 4) {
                                    viewModel.saveVaultPin(newVaultPin)
                                    Toast.makeText(context, "Private Vault PIN updated!", Toast.LENGTH_SHORT).show()
                                    showResetVaultPinDialog = false
                                } else {
                                    vaultPinError = "PIN must be exactly 4 digits."
                                }
                            }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = PrimaryAccent)
                    ) {
                        Text(if (!isMasterVerified) "Verify" else "Save PIN")
                    }
                },
                dismissButton = {
                    TextButton(onClick = { showResetVaultPinDialog = false }) {
                        Text("Cancel")
                    }
                }
            )
        }
    }
}

@Composable
private fun SettingsSectionHeader(title: String) {
    Text(
        text = title.uppercase(),
        fontSize = 11.sp,
        fontWeight = FontWeight.Bold,
        color = PrimaryAccent,
        letterSpacing = 0.5.sp,
        modifier = Modifier.padding(start = 4.dp, bottom = 4.dp)
    )
}

@Composable
private fun SettingsSwitchRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onCheckedChange(!checked) }
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(38.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(if (checked) PrimaryAccent.copy(alpha = 0.12f) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (checked) PrimaryAccent else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(20.dp)
            )
        }
        Spacer(modifier = Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                fontSize = 14.sp,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = subtitle,
                fontSize = 12.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = Color.White,
                checkedTrackColor = PrimaryAccent
            )
        )
    }
}

@Composable
private fun SettingsLinkRow(
    icon: ImageVector,
    title: String,
    subtitle: String? = null,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = SecondaryAccent,
            modifier = Modifier.size(20.dp)
        )
        Spacer(modifier = Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                fontSize = 14.sp,
                fontWeight = FontWeight.Medium,
                color = MaterialTheme.colorScheme.onSurface
            )
            if (!subtitle.isNullOrBlank()) {
                Text(
                    text = subtitle,
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        Icon(
            imageVector = Icons.Default.ChevronRight,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
            modifier = Modifier.size(18.dp)
        )
    }
}
