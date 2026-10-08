package com.zenvora.app.presentation.tools

import androidx.lifecycle.ViewModel
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import javax.inject.Inject

data class ToolsUiState(
    val availableTools: List<String> = listOf("Compress", "Merge PDF", "Split PDF", "Image to PDF")
)

@HiltViewModel
class ToolsViewModel @Inject constructor() : ViewModel() {
    private val _uiState = MutableStateFlow(ToolsUiState())
    val uiState: StateFlow<ToolsUiState> = _uiState.asStateFlow()
}
