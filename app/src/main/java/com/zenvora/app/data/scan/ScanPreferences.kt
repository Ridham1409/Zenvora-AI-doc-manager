package com.zenvora.app.data.scan

import android.content.Context
import android.content.SharedPreferences
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Manages document auto-scan preferences and lifecycle state.
 */
@Singleton
class ScanPreferences @Inject constructor(
    @ApplicationContext private val context: Context
) {
    private val prefs: SharedPreferences =
        context.getSharedPreferences("zenvora_scan_prefs", Context.MODE_PRIVATE)

    private val _scanCompleted = MutableStateFlow(prefs.getBoolean(KEY_SCAN_COMPLETED, false))
    val scanCompleted: StateFlow<Boolean> = _scanCompleted.asStateFlow()

    private val _lastScanTime = MutableStateFlow(prefs.getLong(KEY_LAST_SCAN_TIME, 0L))
    val lastScanTime: StateFlow<Long> = _lastScanTime.asStateFlow()

    private val _skipScan = MutableStateFlow(prefs.getBoolean(KEY_SKIP_SCAN, false))
    val skipScan: StateFlow<Boolean> = _skipScan.asStateFlow()

    fun setScanCompleted(completed: Boolean) {
        prefs.edit().putBoolean(KEY_SCAN_COMPLETED, completed).apply()
        _scanCompleted.value = completed
    }

    fun setLastScanTime(time: Long) {
        prefs.edit().putLong(KEY_LAST_SCAN_TIME, time).apply()
        _lastScanTime.value = time
    }

    fun setSkipScan(skip: Boolean) {
        prefs.edit().putBoolean(KEY_SKIP_SCAN, skip).apply()
        _skipScan.value = skip
    }

    fun reset() {
        prefs.edit().clear().apply()
        _scanCompleted.value = false
        _lastScanTime.value = 0L
        _skipScan.value = false
    }

    companion object {
        private const val KEY_SCAN_COMPLETED = "scan_completed"
        private const val KEY_LAST_SCAN_TIME = "last_scan_time"
        private const val KEY_SKIP_SCAN = "skip_scan"
    }
}
