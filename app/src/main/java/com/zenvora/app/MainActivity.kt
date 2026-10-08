package com.zenvora.app

import android.os.Bundle
import androidx.activity.ComponentActivity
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
import com.zenvora.app.presentation.navigation.Screen
import com.zenvora.app.presentation.navigation.ZenvoraBottomBar
import com.zenvora.app.presentation.navigation.ZenvoraNavHost
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import javax.inject.Inject

@AndroidEntryPoint
class MainActivity : ComponentActivity() {

    @Inject
    lateinit var themeManager: ThemeManager

    @Inject
    lateinit var documentImporter: DocumentImporter

    @Inject
    lateinit var authPreferenceManager: com.zenvora.app.core.util.AuthPreferenceManager

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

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
                        modifier = Modifier.padding(innerPadding)
                    )

                    if (showAddSheet) {
                        AddDocumentActionSheet(
                            onDismissRequest = { showAddSheet = false },
                            onImportUri = { uri ->
                                scope.launch(Dispatchers.IO) {
                                    documentImporter.importFromUri(context, uri)
                                }
                            },
                            onNavigateToCompressor = {
                                navController.navigate(Screen.Compressor.route)
                            },
                            onNavigateToImageToPdf = {
                                navController.navigate(Screen.ImageToPdf.route)
                            }
                        )
                    }
                }
            }
        }
    }
}
