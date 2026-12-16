package com.git2320.JDM.ui

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import com.git2320.JDM.data.Prefs
import com.git2320.JDM.ui.screens.BrowserScreen
import com.git2320.JDM.ui.screens.DownloadsScreen
import com.git2320.JDM.ui.screens.FilesScreen
import com.git2320.JDM.ui.screens.HomeScreen
import com.git2320.JDM.ui.screens.PlayerScreen
import com.git2320.JDM.ui.screens.SettingsScreen
import com.git2320.JDM.ui.theme.JdmTheme
import java.io.File

private data class NavItem(val key: String, val label: String, val icon: ImageVector)

@Composable
fun JdmRoot(sharedLink: String?, onSharedLinkConsumed: () -> Unit) {
    val settings by Prefs.settings.collectAsState()
    val darkTheme = when (settings.theme) {
        "dark" -> true
        "light" -> false
        else -> isSystemInDarkTheme()
    }
    var tab by rememberSaveable { mutableStateOf("home") }
    var pendingUrl by remember { mutableStateOf<String?>(null) }
    var playingFile by remember { mutableStateOf<File?>(null) }

    LaunchedEffect(sharedLink) {
        if (!sharedLink.isNullOrBlank()) {
            pendingUrl = sharedLink
            tab = "home"
            onSharedLinkConsumed()
        }
    }

    val items = remember {
        listOf(
            NavItem("home", "Home", Icons.Default.Home),
            NavItem("browser", "Browser", Icons.Default.Language),
            NavItem("downloads", "Downloads", Icons.Default.Download),
            NavItem("files", "Files", Icons.Default.Folder),
            NavItem("settings", "Settings", Icons.Default.Settings)
        )
    }

    JdmTheme(darkTheme = darkTheme) {
        val playing = playingFile
        if (playing != null) {
            PlayerScreen(file = playing, onBack = { playingFile = null })
        } else {
            Scaffold(
                containerColor = MaterialTheme.colorScheme.background,
                bottomBar = {
                    NavigationBar(containerColor = MaterialTheme.colorScheme.surface) {
                        items.forEach { item ->
                            NavigationBarItem(
                                selected = tab == item.key,
                                onClick = { tab = item.key },
                                icon = { Icon(item.icon, contentDescription = item.label) },
                                label = { Text(item.label) }
                            )
                        }
                    }
                }
            ) { padding ->
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(padding)
                ) {
                    when (tab) {
                        "home" -> HomeScreen(
                            pendingUrl = pendingUrl,
                            onPendingConsumed = { pendingUrl = null },
                            onOpenDownloads = { tab = "downloads" }
                        )
                        "browser" -> BrowserScreen(
                            onSendToHome = { url ->
                                pendingUrl = url
                                tab = "home"
                            }
                        )
                        "downloads" -> DownloadsScreen(
                            onPlayFile = { file -> playingFile = file }
                        )
                        "files" -> FilesScreen(
                            onPlayFile = { file -> playingFile = file }
                        )
                        "settings" -> SettingsScreen()
                    }
                }
            }
        }
    }
}
