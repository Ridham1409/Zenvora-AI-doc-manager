package com.zenvora.app.presentation.pdfviewer

import android.net.Uri
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.lifecycleScope
import com.zenvora.app.core.designsystem.component.ZenvoraBackground
import com.zenvora.app.core.designsystem.theme.AppThemeMode
import com.zenvora.app.core.designsystem.theme.PrimaryAccent
import com.zenvora.app.core.designsystem.theme.ThemeManager
import com.zenvora.app.core.designsystem.theme.ZenvoraTheme
import com.zenvora.app.data.local.storage.DocumentImporter
import com.zenvora.app.data.local.storage.ImportResult
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import javax.inject.Inject

/**
 * Dedicated Standalone PDF Viewer Activity for Opening External Documents
 * (e.g., from WhatsApp, Files, Gmail, Browser, Downloads).
 *
 * Guarantees:
 * 1. 0ms lag direct launch.
 * 2. Zero App Lock (PIN / Fingerprint) barrier when viewing external documents.
 * 3. Immediate back navigation straight back to WhatsApp / the calling application.
 * 4. Automatic background import into the user's local Zenvora library.
 */
@AndroidEntryPoint
class PdfViewerActivity : FragmentActivity() {

    @Inject
    lateinit var themeManager: ThemeManager

    @Inject
    lateinit var documentImporter: DocumentImporter

    private var activeDocumentId by mutableStateOf<String?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        val incomingUri = intent?.data
            ?: if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.TIRAMISU) {
                intent?.getParcelableExtra(android.content.Intent.EXTRA_STREAM, Uri::class.java)
            } else {
                @Suppress("DEPRECATION")
                intent?.getParcelableExtra<Uri>(android.content.Intent.EXTRA_STREAM)
            }

        if (incomingUri == null) {
            Toast.makeText(this, "No PDF document provided", Toast.LENGTH_SHORT).show()
            finish()
            return
        }

        // Use incoming URI as immediate fallback so rendering can start immediately
        activeDocumentId = incomingUri.toString()
        intent?.putExtra("documentId", incomingUri.toString())

        // Fast import into local storage in background
        lifecycleScope.launch(Dispatchers.IO) {
            try {
                val result = documentImporter.importFromUriResult(this@PdfViewerActivity, incomingUri)
                val resolvedId = when (result) {
                    is ImportResult.Success -> result.document.id
                    is ImportResult.Duplicate -> result.existingDocument.id
                    is ImportResult.Error -> incomingUri.toString()
                }
                withContext(Dispatchers.Main) {
                    activeDocumentId = resolvedId
                    intent?.putExtra("documentId", resolvedId)
                }
            } catch (e: Exception) {
                // Keep using incomingUri
            }
        }

        setContent {
            val themeMode by themeManager.themeMode.collectAsState()
            val isDark = when (themeMode) {
                AppThemeMode.SYSTEM -> isSystemInDarkTheme()
                AppThemeMode.LIGHT -> false
                AppThemeMode.DARK -> true
            }

            ZenvoraTheme(darkTheme = isDark) {
                ZenvoraBackground(modifier = Modifier.fillMaxSize()) {
                    val docId = activeDocumentId
                    if (docId != null) {
                        PdfViewerScreen(
                            onNavigateBack = { finish() },
                            documentId = docId,
                            onOpenPdfEditor = { targetDocId ->
                                try {
                                    val editorIntent = android.content.Intent(this@PdfViewerActivity, com.zenvora.app.MainActivity::class.java).apply {
                                        putExtra("open_editor_doc_id", targetDocId)
                                        putExtra("navigate_to", "pdf_editor")
                                        flags = android.content.Intent.FLAG_ACTIVITY_NEW_TASK or android.content.Intent.FLAG_ACTIVITY_CLEAR_TOP
                                    }
                                    startActivity(editorIntent)
                                } catch (e: Exception) {
                                    android.util.Log.e("PdfViewerActivity", "Failed to launch PDF editor", e)
                                }
                            }
                        )
                    } else {
                        Box(
                            modifier = Modifier.fillMaxSize(),
                            contentAlignment = Alignment.Center
                        ) {
                            CircularProgressIndicator(color = PrimaryAccent)
                        }
                    }
                }
            }
        }
    }
}
