package com.zenvora.app.presentation.navigation

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Controller to dynamically toggle bottom bar & ad banner visibility.
 * Used during multi-selection mode in Documents/Folders screen to prevent
 * overlapping with selection action bars.
 */
object AppBottomBarController {
    private val _isSelectionActive = MutableStateFlow(false)
    val isSelectionActive = _isSelectionActive.asStateFlow()

    fun setSelectionActive(active: Boolean) {
        _isSelectionActive.value = active
    }
}
