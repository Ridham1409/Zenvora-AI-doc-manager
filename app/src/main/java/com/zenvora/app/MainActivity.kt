package com.zenvora.app

import android.os.Bundle
import androidx.fragment.app.FragmentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.navigation.compose.rememberNavController
import com.zenvora.app.core.designsystem.theme.AppThemeMode
import com.zenvora.app.core.designsystem.theme.ThemeManager
import com.zenvora.app.core.designsystem.theme.ZenvoraTheme
import com.zenvora.app.data.local.storage.DocumentImporter
import com.zenvora.app.presentation.home.AddDocumentActionSheet
import androidx.lifecycle.lifecycleScope
import com.zenvora.app.data.local.storage.DocumentStorageManager
import com.zenvora.app.presentation.navigation.Screen
import com.zenvora.app.presentation.navigation.ZenvoraBottomBar
import com.zenvora.app.presentation.navigation.ZenvoraNavHost
import com.zenvora.app.core.monetization.AdMobInterstitialManager
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import javax.inject.Inject

@AndroidEntryPoint
class MainActivity : FragmentActivity() {

    @Inject
    lateinit var themeManager: ThemeManager

    @Inject
    lateinit var documentImporter: DocumentImporter

    @Inject
    lateinit var documentStorageManager: DocumentStorageManager

    @Inject
    lateinit var authPreferenceManager: com.zenvora.app.core.util.AuthPreferenceManager

    @Inject
    lateinit var scanPreferences: com.zenvora.app.data.scan.ScanPreferences

    @Inject
    lateinit var documentScanManager: com.zenvora.app.data.scan.DocumentScanManager

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        if (BuildConfig.DEBUG && intent?.getBooleanExtra("TRIGGER_TEST_CRASH", false) == true) {
            throw RuntimeException("Test Crash for Firebase Crashlytics")
        }

        // Background reconciliation for existing documents lacking a durable local copy
        lifecycleScope.launch(Dispatchers.IO) {
            documentStorageManager.reconcilePersistedStorage()
        }

        setContent {
            val themeMode by themeManager.themeMode.collectAsState()
            val isDark = when (themeMode) {
                AppThemeMode.SYSTEM -> isSystemInDarkTheme()
                AppThemeMode.LIGHT -> false
                AppThemeMode.DARK -> true
            }

            ZenvoraTheme(darkTheme = isDark) {
                val navController = rememberNavController()
                val scope = rememberCoroutineScope()
                val context = LocalContext.current
                var showAddSheet by remember { mutableStateOf(false) }

                Scaffold(
                    modifier = Modifier.fillMaxSize(),
                    bottomBar = {
                        ZenvoraBottomBar(
                            navController = navController,
                            onAddClick = { showAddSheet = true }
                        )
                    }
                ) { innerPadding ->
                    ZenvoraNavHost(
                        navController = navController,
                        authPreferenceManager = authPreferenceManager,
                        scanPreferences = scanPreferences,
                        documentScanManager = documentScanManager,
                        modifier = Modifier.padding(innerPadding)
                    )

                    if (showAddSheet) {
                        AddDocumentActionSheet(
                            onDismissRequest = { showAddSheet = false },
                            onOpenScanner = {
                                navController.navigate(Screen.SmartScanner.createRoute())
                            },
                            onImportUri = { uri ->
                                scope.launch(Dispatchers.IO) {
                                    val result = documentImporter.importFromUriResult(context, uri)
                                    val message = when (result) {
                                        is com.zenvora.app.data.local.storage.ImportResult.Success -> {
                                            val folder = result.document.categoryId.replaceFirstChar { it.uppercase() }
                                            AdMobInterstitialManager.showInterstitialAd(this@MainActivity, contextTag = "document_imported")
                                            "\"${result.document.displayName}\"\nSaved in: $folder"
                                        }
                                        is com.zenvora.app.data.local.storage.ImportResult.Duplicate -> "This document is already in your library"
                                        is com.zenvora.app.data.local.storage.ImportResult.Error -> "Import failed: ${result.message}"
                                    }
                                    kotlinx.coroutines.withContext(Dispatchers.Main) {
                                        android.widget.Toast.makeText(context, message, android.widget.Toast.LENGTH_SHORT).show()
                                    }
                                }
                            },
                            onImportMultipleUris = { uris ->
                                scope.launch(Dispatchers.IO) {
                                    val summary = documentImporter.importFromUrisSummary(context, uris)
                                    val imported = summary.imported.size
                                    val duplicates = summary.duplicates.size
                                    if (imported > 0) {
                                        AdMobInterstitialManager.showInterstitialAd(this@MainActivity, contextTag = "document_imported")
                                    }
                                    val message = when {
                                        duplicates > 0 && imported > 0 -> {
                                            val folders = summary.imported.map { it.categoryId.replaceFirstChar { c -> c.uppercase() } }.distinct().joinToString(", ")
                                            "Imported $imported ${if (imported == 1) "document" else "documents"} ($duplicates skipped as duplicate)\nSaved in: $folders"
                                        }
                                        duplicates > 0 && imported == 0 ->
                                            if (duplicates == 1) "This document is already in your library"
                                            else "All $duplicates selected documents are already in your library"
                                        else -> {
                                            val folders = summary.imported.map { it.categoryId.replaceFirstChar { c -> c.uppercase() } }.distinct().joinToString(", ")
                                            "$imported ${if (imported == 1) "document" else "documents"} imported successfully\nSaved in: $folders"
                                        }
                                    }
                                    kotlinx.coroutines.withContext(Dispatchers.Main) {
                                        android.widget.Toast.makeText(context, message, android.widget.Toast.LENGTH_SHORT).show()
                                    }
                                }
                            },
                            onImportFolder = { treeUri ->
                                scope.launch(Dispatchers.IO) {
                                    val summary = documentImporter.importDocumentTree(context, treeUri)
                                    if (summary.documentsImported > 0) {
                                        AdMobInterstitialManager.showInterstitialAd(this@MainActivity, contextTag = "document_imported")
                                    }
                                    val msg = "Folder import complete: ${summary.documentsImported} imported, ${summary.foldersCreated} subfolders created (${summary.duplicatesSkipped} duplicates skipped)"
                                    kotlinx.coroutines.withContext(Dispatchers.Main) {
                                        android.widget.Toast.makeText(context, msg, android.widget.Toast.LENGTH_LONG).show()
                                    }
                                }
                            }
                        )
                    }
                }
            }
        }
    }
}
