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

        if (!com.zenvora.app.core.security.UriSecurityValidator.isExternalDocumentUriSafe(this, incomingUri)) {
            Toast.makeText(this, "Blocked unsafe document URI", Toast.LENGTH_SHORT).show()
            finish()
            return
        }

        // High-Speed Local Caching Pipeline:
        // WhatsApp content:// URIs suffer from concurrent stream contention if multiple components
        // read simultaneously. We stream it ONCE into a fast local cache file on Dispatchers.IO,
        // then immediately open the local copy in PdfViewerScreen.
        lifecycleScope.launch(Dispatchers.IO) {
            try {
                val tempCacheFile = java.io.File(cacheDir, "ext_view_${System.currentTimeMillis()}.pdf")
                var copiedSuccessfully = false

                if (incomingUri.scheme == "content" || incomingUri.scheme == "file") {
                    contentResolver.openInputStream(incomingUri)?.use { input ->
                        tempCacheFile.outputStream().use { output ->
                            input.copyTo(output, bufferSize = 64 * 1024)
                            copiedSuccessfully = true
                        }
                    }
                } else {
                    val srcFile = java.io.File(incomingUri.path ?: "")
                    if (srcFile.exists()) {
                        srcFile.copyTo(tempCacheFile, overwrite = true)
                        copiedSuccessfully = true
                    }
                }

                val targetPath = if (copiedSuccessfully && tempCacheFile.exists() && tempCacheFile.length() > 0) {
                    tempCacheFile.absolutePath
                } else {
                    incomingUri.toString()
                }

                withContext(Dispatchers.Main) {
                    activeDocumentId = targetPath
                    intent?.putExtra("documentId", targetPath)
                }

                // Asynchronously record into persistent library database from the local cached file
                if (copiedSuccessfully && tempCacheFile.exists()) {
                    documentImporter.importFromUriResult(this@PdfViewerActivity, Uri.fromFile(tempCacheFile))
                } else {
                    documentImporter.importFromUriResult(this@PdfViewerActivity, incomingUri)
                }
            } catch (e: Exception) {
                android.util.Log.e("PdfViewerActivity", "Background cache/import error", e)
                withContext(Dispatchers.Main) {
                    if (activeDocumentId == null) {
                        activeDocumentId = incomingUri.toString()
                        intent?.putExtra("documentId", incomingUri.toString())
                    }
                }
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
