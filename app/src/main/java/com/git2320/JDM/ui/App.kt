package com.git2320.JDM.ui

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat
import com.git2320.JDM.data.Prefs
import com.git2320.JDM.ui.screens.BookmarksScreen
import com.git2320.JDM.ui.screens.BrowserScreen
import com.git2320.JDM.ui.screens.BrowserSettingsScreen
import com.git2320.JDM.ui.screens.FilesScreen
import com.git2320.JDM.ui.screens.HistoryScreen
import com.git2320.JDM.ui.screens.HomeScreen
import com.git2320.JDM.ui.screens.PlayerScreen
import com.git2320.JDM.ui.screens.SettingsScreen
import com.git2320.JDM.ui.screens.TasksScreen
import com.git2320.JDM.ui.theme.JdmTheme
import java.io.File

private data class NavItem(val key: String, val label: String, val icon: ImageVector)

private fun Context.findActivity(): Activity? {
    var ctx: Context? = this
    while (ctx is ContextWrapper) {
        if (ctx is Activity) return ctx
        ctx = ctx.baseContext
    }
    return null
}

@Composable
fun JdmRoot(sharedLink: String?, onSharedLinkConsumed: () -> Unit) {
    val settings by Prefs.settings.collectAsState()
    val darkTheme = when (settings.theme) {
        "dark" -> true
        "light" -> false
        else -> isSystemInDarkTheme()
    }
    var tab by rememberSaveable { mutableStateOf("home") }
    var overlay by rememberSaveable { mutableStateOf<String?>(null) }
    var pendingHomeUrl by remember { mutableStateOf<String?>(null) }
    var pendingBrowserUrl by remember { mutableStateOf<String?>(null) }
    var playingFile by remember { mutableStateOf<File?>(null) }

    val view = LocalView.current
    SideEffect {
        val activity = view.context.findActivity()
        if (activity != null) {
            val controller = WindowCompat.getInsetsController(activity.window, view)
            controller.isAppearanceLightStatusBars = !darkTheme
            controller.isAppearanceLightNavigationBars = !darkTheme
        }
    }

    LaunchedEffect(sharedLink) {
        if (!sharedLink.isNullOrBlank()) {
            pendingHomeUrl = sharedLink
            tab = "home"
            overlay = null
            onSharedLinkConsumed()
        }
    }

    fun openBrowser(url: String) {
        pendingBrowserUrl = url
        overlay = null
        tab = "browser"
    }

    JdmTheme(darkTheme = darkTheme) {
        val playing = playingFile
        val currentOverlay = overlay
        when {
            playing != null -> {
                PlayerScreen(file = playing, onBack = { playingFile = null })
            }
            currentOverlay != null -> {
                Scaffold(
                    containerColor = MaterialTheme.colorScheme.background
                ) { padding ->
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(padding)
                    ) {
                        when (currentOverlay) {
                            "history" -> HistoryScreen(
                                onBack = { overlay = null },
                                onOpenUrl = { url -> openBrowser(url) }
                            )
                            "bookmarks" -> BookmarksScreen(
                                onBack = { overlay = null },
                                onOpenUrl = { url -> openBrowser(url) }
                            )
                            "browserSettings" -> BrowserSettingsScreen(
                                onBack = { overlay = null }
                            )
                            "files" -> FilesScreen(
                                onBack = { overlay = null },
                                onPlayFile = { file -> playingFile = file }
                            )
                        }
                    }
                }
            }
            else -> {
                Scaffold(
                    containerColor = MaterialTheme.colorScheme.background,
                    bottomBar = {
                        JdmBottomBar(
                            current = tab,
                            onSelect = { key ->
                                tab = key
                                overlay = null
                            }
                        )
                    }
                ) { padding ->
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(padding)
                    ) {
                        when (tab) {
                            "home" -> HomeScreen(
                                pendingUrl = pendingHomeUrl,
                                onPendingConsumed = { pendingHomeUrl = null },
                                onOpenDownloads = { tab = "tasks" },
                                onOpenHistory = { overlay = "history" },
                                onOpenBookmarks = { overlay = "bookmarks" },
                                onOpenBrowser = { url -> openBrowser(url) },
                                onPlayFile = { file -> playingFile = file }
                            )
                            "browser" -> BrowserScreen(
                                pendingUrl = pendingBrowserUrl,
                                onPendingConsumed = { pendingBrowserUrl = null },
                                onSendToHome = { url ->
                                    pendingHomeUrl = url
                                    tab = "home"
                                },
                                onOpenHistory = { overlay = "history" },
                                onOpenBookmarks = { overlay = "bookmarks" },
                                onOpenBrowserSettings = { overlay = "browserSettings" }
                            )
                            "tasks" -> TasksScreen(
                                onBack = { tab = "home" },
                                onNewDownload = { tab = "home" },
                                onOpenFiles = { overlay = "files" },
                                onPlayFile = { file -> playingFile = file }
                            )
                            "settings" -> SettingsScreen(
                                onOpenBrowserSettings = { overlay = "browserSettings" },
                                onOpenFiles = { overlay = "files" }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun JdmBottomBar(current: String, onSelect: (String) -> Unit) {
    val items = remember {
        listOf(
            NavItem("home", "Home", Icons.Default.Home),
            NavItem("browser", "Browser", Icons.Default.Language),
            NavItem("tasks", "Tasks", Icons.Default.Download),
            NavItem("settings", "Settings", Icons.Default.Settings)
        )
    }
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 10.dp, vertical = 6.dp)
            .navigationBarsPadding(),
        shape = RoundedCornerShape(22.dp),
        color = MaterialTheme.colorScheme.surface,
        shadowElevation = 10.dp
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(8.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            items.forEach { item ->
                val selected = current == item.key
                val contentColor = if (selected) Color.White else MaterialTheme.colorScheme.onSurface
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(16.dp))
                        .background(if (selected) MaterialTheme.colorScheme.primary else Color.Transparent)
                        .clickable { onSelect(item.key) }
                        .padding(vertical = 8.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Icon(
                        imageVector = item.icon,
                        contentDescription = item.label,
                        tint = if (selected) Color.White else MaterialTheme.colorScheme.primary.copy(alpha = 0.65f),
                        modifier = Modifier.size(23.dp)
                    )
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = item.label,
                        color = contentColor,
                        fontSize = 12.sp,
                        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal
                    )
                }
            }
        }
    }
}
