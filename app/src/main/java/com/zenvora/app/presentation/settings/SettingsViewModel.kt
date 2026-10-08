package com.zenvora.app.presentation.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.zenvora.app.core.designsystem.theme.AppThemeMode
import com.zenvora.app.core.designsystem.theme.ThemeManager
import com.zenvora.app.core.util.DispatcherProvider
import com.zenvora.app.data.local.storage.FileStorageManager
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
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
    val userName: String = "Ridham Shah",
    val userEmail: String = "ridham.shah@example.com",
    val appLockEnabled: Boolean = true,
    val biometricEnabled: Boolean = true,
    val autoLockTimer: String = "Instantly",
    val hideInAppSwitcher: Boolean = true,
    val autoCategorize: Boolean = true,
    val autoRename: Boolean = true
)

@HiltViewModel
class SettingsViewModel @Inject constructor(
    private val themeManager: ThemeManager,
    private val fileStorageManager: FileStorageManager,
    private val dispatchers: DispatcherProvider
) : ViewModel() {

    private val _uiState = MutableStateFlow(SettingsUiState())
    val uiState: StateFlow<SettingsUiState> = _uiState.asStateFlow()

    init {
        // Observe theme changes
        viewModelScope.launch {
            themeManager.themeMode.collect { mode ->
                _uiState.value = _uiState.value.copy(themeMode = mode)
            }
        }
        calculateStorageUsage()
    }

    fun setThemeMode(mode: AppThemeMode) {
        themeManager.setThemeMode(mode)
    }

    fun calculateStorageUsage() {
        viewModelScope.launch(dispatchers.io) {
            val cacheSize = getDirSize(fileStorageManager.tempDir) + getDirSize(fileStorageManager.thumbnailDir)
            val derivedSize = getDirSize(fileStorageManager.derivedDir)
            _uiState.value = _uiState.value.copy(
                cacheSizeBytes = cacheSize,
                derivedSizeBytes = derivedSize
            )
        }
    }

    fun clearCache() {
        viewModelScope.launch(dispatchers.io) {
            fileStorageManager.clearThumbnailCache()
            fileStorageManager.clearTempFiles()
            val newCacheSize = getDirSize(fileStorageManager.tempDir) + getDirSize(fileStorageManager.thumbnailDir)
            _uiState.value = _uiState.value.copy(
                cacheSizeBytes = newCacheSize,
                isCacheCleared = true
            )
        }
    }

    fun toggleAppLock() {
        _uiState.value = _uiState.value.copy(appLockEnabled = !_uiState.value.appLockEnabled)
    }

    fun toggleBiometric() {
        _uiState.value = _uiState.value.copy(biometricEnabled = !_uiState.value.biometricEnabled)
    }

    fun setAutoLockTimer(timer: String) {
        _uiState.value = _uiState.value.copy(autoLockTimer = timer)
    }

    fun toggleHideInAppSwitcher() {
        _uiState.value = _uiState.value.copy(hideInAppSwitcher = !_uiState.value.hideInAppSwitcher)
    }

    fun toggleAutoCategorize() {
        _uiState.value = _uiState.value.copy(autoCategorize = !_uiState.value.autoCategorize)
    }

    fun toggleAutoRename() {
        _uiState.value = _uiState.value.copy(autoRename = !_uiState.value.autoRename)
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
}
