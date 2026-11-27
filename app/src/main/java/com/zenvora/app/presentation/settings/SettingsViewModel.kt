package com.zenvora.app.presentation.settings

import android.content.Context
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.zenvora.app.core.designsystem.theme.AppThemeMode
import com.zenvora.app.core.designsystem.theme.ThemeManager
import com.zenvora.app.core.util.AuthPreferenceManager
import com.zenvora.app.core.util.BiometricAuthManager
import com.zenvora.app.core.util.DispatcherProvider
import com.zenvora.app.core.util.ProfilePhotoManager
import com.zenvora.app.data.auth.FirebaseAuthRepository
import com.zenvora.app.data.backup.BackupManager
import com.zenvora.app.data.backup.BackupProgress
import com.zenvora.app.data.backup.BackupSummary
import com.zenvora.app.data.backup.BackupValidationResult
import com.zenvora.app.data.backup.RestoreProgress
import com.zenvora.app.data.backup.RestoreStrategy
import com.zenvora.app.data.backup.RestoreSummary
import com.zenvora.app.data.local.storage.FileStorageManager
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.io.File
import javax.inject.Inject

data class SettingsUiState(
    val themeMode: AppThemeMode = AppThemeMode.SYSTEM,
    val cacheSizeBytes: Long = 0L,
    val derivedSizeBytes: Long = 0L,
    val appVersion: String = "1.0.0",
    val buildNumber: String = "2026.10",
    val isCacheCleared: Boolean = false,
    val userName: String = "Authenticated User",
    val userEmail: String = "local@zenvora.local",
    val userPhone: String? = null,
    val userDob: String? = null,
    val userPhotoUri: String? = null,
    val authMethod: String = "Google",
    val isUserSignedIn: Boolean = true,
    val appLockEnabled: Boolean = true,
    val biometricEnabled: Boolean = true,
    val isBiometricAvailable: Boolean = true,
    val autoLockTimer: String = "Instantly",
    val hideInAppSwitcher: Boolean = true,
    val autoCategorize: Boolean = true,
    val autoRename: Boolean = true,
    val defaultSaveFolderPath: String = "Android / Documents / Zenvora",
    val defaultSaveFolderUri: String? = null,
    val hapticEnabled: Boolean = true,

    // Local Backup & Restore state
    val isBackupRunning: Boolean = false,
    val backupProgress: Float = 0f,
    val backupStatusMessage: String? = null,
    val backupSummary: BackupSummary? = null,
    val backupError: String? = null,

    val isRestoreRunning: Boolean = false,
    val restoreProgress: Float = 0f,
    val restoreStatusMessage: String? = null,
    val restoreSummary: RestoreSummary? = null,
    val restoreValidation: BackupValidationResult? = null,
    val restoreError: String? = null,

    val estimatedBackupDocs: Int = 0,
    val estimatedBackupBytes: Long = 0L,
    val suggestedBackupFileName: String = "Zenvora_Backup.zenbackup"
)

@HiltViewModel
class SettingsViewModel @Inject constructor(
    @ApplicationContext private val context: Context,
    private val themeManager: ThemeManager,
    private val fileStorageManager: FileStorageManager,
    private val authPreferenceManager: AuthPreferenceManager,
    private val biometricAuthManager: BiometricAuthManager,
    private val firebaseAuthRepository: FirebaseAuthRepository,
    private val backupManager: BackupManager,
    private val hapticPreferenceManager: com.zenvora.app.core.util.HapticPreferenceManager,
    private val dispatchers: DispatcherProvider
) : ViewModel() {

    private val _uiState = MutableStateFlow(
        SettingsUiState(
            appLockEnabled = authPreferenceManager.isAppLockEnabled.value && authPreferenceManager.isPinSet.value,
            biometricEnabled = authPreferenceManager.isBiometricEnabled.value,
            isBiometricAvailable = biometricAuthManager.isBiometricHardwareAvailable(),
            userName = authPreferenceManager.customDisplayName.value
                ?: firebaseAuthRepository.currentUser?.displayName
                ?: firebaseAuthRepository.currentUser?.email?.substringBefore('@')?.replaceFirstChar { it.uppercase() }
                ?: firebaseAuthRepository.currentUser?.phoneNumber
                ?: "Zenvora User",
            userEmail = firebaseAuthRepository.currentUser?.email
                ?: firebaseAuthRepository.currentUser?.phoneNumber
                ?: "Private On-Device Account",
            userPhone = authPreferenceManager.userPhone.value
                ?: firebaseAuthRepository.currentUser?.phoneNumber
                ?: com.zenvora.app.core.telemetry.UserTelemetryManager.getUserPhoneNumber(context).ifBlank { null },
            userDob = authPreferenceManager.userDob.value,
            userPhotoUri = authPreferenceManager.customPhotoUri.value
                ?: firebaseAuthRepository.currentUser?.photoUrl?.toString(),
            authMethod = firebaseAuthRepository.userAuthMethod,
            isUserSignedIn = firebaseAuthRepository.isUserSignedIn || authPreferenceManager.isSignedIn.value,
            defaultSaveFolderPath = try {
                context.getSharedPreferences(PREFS_STORAGE, Context.MODE_PRIVATE)
                    .getString(KEY_DEFAULT_SAVE_FOLDER_PATH, DEFAULT_FOLDER_DISPLAY) ?: DEFAULT_FOLDER_DISPLAY
            } catch (_: Exception) { DEFAULT_FOLDER_DISPLAY },
            defaultSaveFolderUri = try {
                context.getSharedPreferences(PREFS_STORAGE, Context.MODE_PRIVATE)
                    .getString(KEY_DEFAULT_SAVE_FOLDER_URI, null)
            } catch (_: Exception) { null },
            suggestedBackupFileName = backupManager.generateBackupFileName(),
            hapticEnabled = hapticPreferenceManager.isHapticEnabled.value
        )
    )
    val uiState: StateFlow<SettingsUiState> = _uiState.asStateFlow()

    init {
        // Observe haptic feedback preference
        viewModelScope.launch {
            hapticPreferenceManager.isHapticEnabled.collect { enabled ->
                _uiState.update { it.copy(hapticEnabled = enabled) }
                com.zenvora.app.core.util.HapticPreferenceManager.globalHapticEnabled = enabled
            }
        }
        // Observe theme changes
        viewModelScope.launch {
            themeManager.themeMode.collect { mode ->
                _uiState.update { it.copy(themeMode = mode) }
            }
        }

        // Observe auth state changes
        viewModelScope.launch {
            firebaseAuthRepository.authStateFlow.collect { user ->
                _uiState.update {
                    it.copy(
                        userName = authPreferenceManager.customDisplayName.value
                            ?: user?.displayName
                            ?: user?.email?.substringBefore('@')?.replaceFirstChar { it.uppercase() }
                            ?: user?.phoneNumber
                            ?: "Zenvora User",
                        userEmail = user?.email ?: user?.phoneNumber ?: "Private On-Device Account",
                        userPhone = authPreferenceManager.userPhone.value ?: user?.phoneNumber,
                        userDob = authPreferenceManager.userDob.value,
                        userPhotoUri = authPreferenceManager.customPhotoUri.value ?: user?.photoUrl?.toString(),
                        authMethod = firebaseAuthRepository.userAuthMethod,
                        isUserSignedIn = user != null || authPreferenceManager.isSignedIn.value
                    )
                }
            }
        }

        calculateStorageUsage()
        prepareBackupEstimate()
    }

    fun updateProfile(name: String, photoUri: String?, phone: String?, dob: String?) {
        viewModelScope.launch(dispatchers.io) {
            val persistentPhotoUri = if (photoUri != null) {
                try {
                    ProfilePhotoManager.persistProfilePhoto(context, Uri.parse(photoUri)) ?: photoUri
                } catch (e: Exception) {
                    photoUri
                }
            } else {
                null
            }
            authPreferenceManager.updateProfile(name, persistentPhotoUri, phone, dob)
            if (!phone.isNullOrBlank()) {
                com.zenvora.app.core.telemetry.UserTelemetryManager.updateUserPhoneNumber(context, phone)
            }
            _uiState.update {
                it.copy(
                    userName = name,
                    userPhotoUri = persistentPhotoUri,
                    userPhone = phone,
                    userDob = dob
                )
            }
        }
    }

    fun setThemeMode(mode: AppThemeMode) {
        themeManager.setThemeMode(mode)
    }

    fun calculateStorageUsage() {
        viewModelScope.launch(dispatchers.io) {
            val cacheSize = getDirSize(fileStorageManager.tempDir) + getDirSize(fileStorageManager.thumbnailDir)
            val derivedSize = getDirSize(fileStorageManager.derivedDir)
            _uiState.update {
                it.copy(
                    cacheSizeBytes = cacheSize,
                    derivedSizeBytes = derivedSize
                )
            }
        }
    }

    fun clearCache() {
        viewModelScope.launch(dispatchers.io) {
            fileStorageManager.clearThumbnailCache()
            fileStorageManager.clearTempFiles()
            val newCacheSize = getDirSize(fileStorageManager.tempDir) + getDirSize(fileStorageManager.thumbnailDir)
            _uiState.update {
                it.copy(
                    cacheSizeBytes = newCacheSize,
                    isCacheCleared = true
                )
            }
        }
    }

    fun toggleAppLock() {
        val next = !_uiState.value.appLockEnabled
        _uiState.update { it.copy(appLockEnabled = next) }
        authPreferenceManager.setAppLockEnabled(next)
        if (next && !authPreferenceManager.isPinSet.value) {
            authPreferenceManager.savePin("123456")
        }
    }

    fun saveNewPin(pin: String) {
        authPreferenceManager.savePin(pin)
        _uiState.update { it.copy(appLockEnabled = true) }
    }

    fun verifyMainAppPin(pin: String): Boolean = authPreferenceManager.verifyPin(pin)

    fun saveVaultPin(pin: String) = authPreferenceManager.saveVaultPin(pin)

    fun isVaultPinSameAsAppPin(pin: String): Boolean = authPreferenceManager.isVaultPinSameAsAppPin(pin)

    fun isVaultPinSet(): Boolean = authPreferenceManager.isVaultPinSet.value

    fun toggleHapticFeedback() {
        val next = !_uiState.value.hapticEnabled
        hapticPreferenceManager.setHapticEnabled(next)
        com.zenvora.app.core.util.HapticPreferenceManager.globalHapticEnabled = next
        _uiState.update { it.copy(hapticEnabled = next) }
    }

    fun toggleBiometric() {
        val next = !_uiState.value.biometricEnabled
        _uiState.update { it.copy(biometricEnabled = next) }
        authPreferenceManager.setBiometricEnabled(next)
    }

    fun setAutoLockTimer(timer: String) {
        _uiState.update { it.copy(autoLockTimer = timer) }
    }

    fun toggleHideInAppSwitcher() {
        _uiState.update { it.copy(hideInAppSwitcher = !_uiState.value.hideInAppSwitcher) }
    }

    fun toggleAutoCategorize() {
        _uiState.update { it.copy(autoCategorize = !_uiState.value.autoCategorize) }
    }

    fun toggleAutoRename() {
        _uiState.update { it.copy(autoRename = !_uiState.value.autoRename) }
    }

    fun signOut(onComplete: () -> Unit) {
        firebaseAuthRepository.signOut()
        authPreferenceManager.setSignedIn(false)
        _uiState.update {
            it.copy(
                isUserSignedIn = false,
                userName = "Guest User",
                userEmail = "Local Only"
            )
        }
        onComplete()
    }

    fun deleteAccount(onSuccess: () -> Unit, onError: (String) -> Unit) {
        viewModelScope.launch {
            val res = firebaseAuthRepository.deleteAccount()
            if (res.isSuccess) {
                authPreferenceManager.setSignedIn(false)
                _uiState.update {
                    it.copy(
                        isUserSignedIn = false,
                        userName = "Guest User",
                        userEmail = "Local Only"
                    )
                }
                onSuccess()
            } else {
                val err = res.exceptionOrNull()?.localizedMessage ?: "Failed to delete Firebase account"
                onError(err)
            }
        }
    }

    // --- Local Backup & Restore Operations ---

    fun prepareBackupEstimate() {
        viewModelScope.launch {
            val (docsCount, bytes) = backupManager.calculateEstimatedSize()
            _uiState.update {
                it.copy(
                    estimatedBackupDocs = docsCount,
                    estimatedBackupBytes = bytes,
                    suggestedBackupFileName = backupManager.generateBackupFileName()
                )
            }
        }
    }

    fun startCreateBackup(destinationUri: Uri) {
        viewModelScope.launch {
            backupManager.createBackup(destinationUri).collect { progress ->
                when (progress) {
                    is BackupProgress.InProgress -> {
                        _uiState.update {
                            it.copy(
                                isBackupRunning = true,
                                backupProgress = progress.progress,
                                backupStatusMessage = progress.currentTask,
                                backupError = null
                            )
                        }
                    }
                    is BackupProgress.Completed -> {
                        _uiState.update {
                            it.copy(
                                isBackupRunning = false,
                                backupProgress = 1f,
                                backupStatusMessage = "Backup completed successfully!",
                                backupSummary = progress.summary,
                                backupError = null
                            )
                        }
                    }
                    is BackupProgress.Error -> {
                        _uiState.update {
                            it.copy(
                                isBackupRunning = false,
                                backupError = progress.message,
                                backupStatusMessage = null
                            )
                        }
                    }
                }
            }
        }
    }

    fun validateSelectedBackup(archiveUri: Uri) {
        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    isRestoreRunning = true,
                    restoreStatusMessage = "Inspecting backup archive...",
                    restoreError = null
                )
            }
            val result = backupManager.validateBackupArchive(archiveUri)
            _uiState.update {
                it.copy(
                    isRestoreRunning = false,
                    restoreStatusMessage = if (result.isValid) "Archive verified: ${result.documentCount} documents found." else null,
                    restoreValidation = result,
                    restoreError = if (!result.isValid) result.errors.joinToString("\n") else null
                )
            }
        }
    }

    fun startRestoreBackup(archiveUri: Uri, strategy: RestoreStrategy) {
        viewModelScope.launch {
            backupManager.restoreBackup(archiveUri, strategy).collect { progress ->
                when (progress) {
                    is RestoreProgress.InProgress -> {
                        _uiState.update {
                            it.copy(
                                isRestoreRunning = true,
                                restoreProgress = progress.progress,
                                restoreStatusMessage = progress.currentTask,
                                restoreError = null
                            )
                        }
                    }
                    is RestoreProgress.Completed -> {
                        _uiState.update {
                            it.copy(
                                isRestoreRunning = false,
                                restoreProgress = 1f,
                                restoreStatusMessage = "Restore completed successfully!",
                                restoreSummary = progress.summary,
                                restoreError = null
                            )
                        }
                        calculateStorageUsage()
                        prepareBackupEstimate()
                    }
                    is RestoreProgress.Error -> {
                        _uiState.update {
                            it.copy(
                                isRestoreRunning = false,
                                restoreError = progress.message,
                                restoreStatusMessage = null
                            )
                        }
                    }
                }
            }
        }
    }

    fun clearBackupFeedback() {
        _uiState.update {
            it.copy(
                backupSummary = null,
                backupError = null,
                backupStatusMessage = null
            )
        }
    }

    fun clearRestoreFeedback() {
        _uiState.update {
            it.copy(
                restoreSummary = null,
                restoreValidation = null,
                restoreError = null,
                restoreStatusMessage = null
            )
        }
    }

    fun setDefaultSaveFolder(uri: Uri) {
        val displayPath = formatFolderDisplayPath(uri)
        try {
            context.getSharedPreferences(PREFS_STORAGE, Context.MODE_PRIVATE)
                .edit()
                .putString(KEY_DEFAULT_SAVE_FOLDER_URI, uri.toString())
                .putString(KEY_DEFAULT_SAVE_FOLDER_PATH, displayPath)
                .apply()
        } catch (_: Exception) {}
        _uiState.update {
            it.copy(
                defaultSaveFolderUri = uri.toString(),
                defaultSaveFolderPath = displayPath
            )
        }
    }

    private fun formatFolderDisplayPath(uri: Uri): String {
        val raw = Uri.decode(uri.toString())
        val docSegment = Uri.decode(uri.lastPathSegment ?: "")
        return when {
            raw.contains("primary:") -> {
                val sub = raw.substringAfter("primary:").trim('/')
                if (sub.isNotBlank()) "Storage / " + sub.replace("/", " / ") else "Internal Storage"
            }
            docSegment.contains(":") -> {
                val sub = docSegment.substringAfter(":").trim('/')
                if (sub.isNotBlank()) "Storage / " + sub.replace("/", " / ") else "Internal Storage"
            }
            docSegment.isNotBlank() -> docSegment.replace("/", " / ")
            else -> "Selected Folder"
        }
    }

    private fun getDirSize(dir: File): Long {
        if (!dir.exists()) return 0L
        return try {
            dir.walkTopDown()
                .filter { it.isFile }
                .map { it.length() }
                .sum()
        } catch (_: Exception) {
            0L
        }
    }

    companion object {
        private const val PREFS_STORAGE = "zenvora_storage_prefs"
        private const val KEY_DEFAULT_SAVE_FOLDER_PATH = "key_default_save_folder_path"
        private const val KEY_DEFAULT_SAVE_FOLDER_URI = "key_default_save_folder_uri"
        private const val DEFAULT_FOLDER_DISPLAY = "Android / Documents / Zenvora"
    }
}
