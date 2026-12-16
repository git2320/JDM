package com.git2320.JDM.ui.screens

import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bookmarks
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.NotificationImportant
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PhoneAndroid
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.SettingsSuggest
import androidx.compose.material.icons.filled.TouchApp
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material.icons.filled.Wifi
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.git2320.JDM.BuildConfig
import com.git2320.JDM.data.BookmarksRepo
import com.git2320.JDM.data.DownloadsRepo
import com.git2320.JDM.data.HistoryRepo
import com.git2320.JDM.data.Prefs
import com.git2320.JDM.ui.components.EditMark
import com.git2320.JDM.ui.components.JdmCard
import com.git2320.JDM.ui.components.SettingRow
import com.git2320.JDM.ui.components.ToggleMark
import com.git2320.JDM.util.downloadDir
import kotlin.math.roundToInt

@Composable
fun SettingsScreen(
    onOpenBrowserSettings: () -> Unit,
    onOpenFiles: () -> Unit
) {
    val context = LocalContext.current
    val settings by Prefs.settings.collectAsState()

    var editName by remember { mutableStateOf(false) }
    var editLanguage by remember { mutableStateOf(false) }
    var editRegion by remember { mutableStateOf(false) }
    var showFolder by remember { mutableStateOf(false) }
    var showAdvanced by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 12.dp)
            .padding(top = 10.dp, bottom = 22.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Profile card
        JdmCard(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(18.dp)) {
            Column(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { editName = true }
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(54.dp)
                            .clip(CircleShape)
                            .background(Color(0xFFEDE7FF)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            Icons.Default.Person,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(32.dp)
                        )
                    }
                    Spacer(Modifier.width(14.dp))
                    Column {
                        Text(
                            text = settings.profileName,
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Medium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "Local profile",
                            fontSize = 14.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                HorizontalDivider(color = MaterialTheme.colorScheme.outline)
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = "Manage your downloads, bookmarks, history and preferences in one place on this device.",
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Medium,
                        color = MaterialTheme.colorScheme.onSurface,
                        textAlign = TextAlign.Center,
                        lineHeight = 19.sp
                    )
                    Spacer(Modifier.height(12.dp))
                    Button(
                        onClick = onOpenFiles,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp),
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = Color.White
                        )
                    ) {
                        Icon(Icons.Default.FolderOpen, contentDescription = null, modifier = Modifier.size(20.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Open File Manager", fontSize = 17.sp, fontWeight = FontWeight.Medium)
                    }
                }
            }
        }

        // Application Settings
        SettingsSectionCard(title = "Application Settings") {
            SettingRow(
                icon = Icons.Default.Folder,
                title = "Download Location",
                onClick = onOpenFiles
            )
            SettingRow(
                icon = Icons.Default.Language,
                title = "Application Language",
                onClick = { editLanguage = true }
            )
            SettingRow(
                icon = Icons.Default.DarkMode,
                title = "Enable Dark UI Mode",
                onClick = {
                    val nextTheme = if (settings.theme == "dark") "light" else "dark"
                    Prefs.update { it.copy(theme = nextTheme) }
                },
                trailing = { ToggleMark(checked = settings.theme == "dark") }
            )
            SectionDivider()
            SettingRow(
                icon = Icons.Default.Tune,
                title = "Preferred Content Region",
                onClick = { editRegion = true }
            )
            SettingRow(
                icon = Icons.Default.SettingsSuggest,
                title = "Enable Daily Suggestions",
                onClick = { Prefs.update { it.copy(dailySuggestions = !it.dailySuggestions) } },
                trailing = { ToggleMark(checked = settings.dailySuggestions) }
            )
        }

        // Download Settings
        SettingsSectionCard(title = "Download Settings") {
            SettingRow(
                icon = Icons.Default.Folder,
                title = "Default Download Folder",
                onClick = { showFolder = true }
            )
            SettingRow(
                icon = Icons.Default.NotificationImportant,
                title = "Hide Task Notifications",
                onClick = { Prefs.update { it.copy(hideTaskNotifications = !it.hideTaskNotifications) } },
                trailing = { ToggleMark(checked = settings.hideTaskNotifications) }
            )
            SettingRow(
                icon = Icons.Default.Wifi,
                title = "Wi-Fi Only Downloads",
                onClick = { Prefs.update { it.copy(wifiOnly = !it.wifiOnly) } },
                trailing = { ToggleMark(checked = settings.wifiOnly) }
            )
            SettingRow(
                icon = Icons.Default.TouchApp,
                title = "Single Click To Open",
                onClick = { Prefs.update { it.copy(singleClickOpen = !it.singleClickOpen) } },
                trailing = { ToggleMark(checked = settings.singleClickOpen) }
            )
            SettingRow(
                icon = Icons.Default.VolumeUp,
                title = "Play Notification Sound",
                onClick = { Prefs.update { it.copy(playNotificationSound = !it.playNotificationSound) } },
                trailing = { ToggleMark(checked = settings.playNotificationSound) }
            )
            SectionDivider()
            SettingRow(
                icon = Icons.Default.SettingsSuggest,
                title = "Other Advanced Settings",
                onClick = { showAdvanced = true }
            )
        }

        // Browser settings shortcut card
        SettingsSectionCard(title = "Browser Settings") {
            SettingRow(
                icon = Icons.Default.Bookmarks,
                title = "Browser Settings",
                onClick = onOpenBrowserSettings
            )
        }
    }

    if (editName) {
        var value by remember { mutableStateOf(settings.profileName) }
        AlertDialog(
            onDismissRequest = { editName = false },
            title = { Text("Profile Name") },
            text = {
                OutlinedTextField(
                    value = value,
                    onValueChange = { value = it },
                    label = { Text("Your Name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    val next = value.trim().ifBlank { "Your Name" }
                    Prefs.update { it.copy(profileName = next) }
                    editName = false
                }) { Text("Save") }
            },
            dismissButton = {
                TextButton(onClick = { editName = false }) { Text("Cancel") }
            }
        )
    }

    if (editLanguage) {
        ChoiceDialog(
            title = "Application Language",
            options = listOf("English", "System default"),
            selected = settings.language,
            onSelect = { choice ->
                Prefs.update { it.copy(language = choice) }
                editLanguage = false
            },
            onDismiss = { editLanguage = false }
        )
    }

    if (editRegion) {
        ChoiceDialog(
            title = "Preferred Content Region",
            options = listOf("Global", "India", "United States", "United Kingdom", "Canada", "Australia"),
            selected = settings.contentRegion,
            onSelect = { choice ->
                Prefs.update { it.copy(contentRegion = choice) }
                editRegion = false
            },
            onDismiss = { editRegion = false }
        )
    }

    if (showFolder) {
        AlertDialog(
            onDismissRequest = { showFolder = false },
            title = { Text("Default Download Folder") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        "Downloaded files are saved in:",
                        fontSize = 14.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        downloadDir().absolutePath,
                        fontSize = 13.sp,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    showFolder = false
                    onOpenFiles()
                }) { Text("Open Files") }
            },
            dismissButton = {
                TextButton(onClick = { showFolder = false }) { Text("Close") }
            }
        )
    }

    if (showAdvanced) {
        var parallel by remember { mutableStateOf(settings.maxParallel.toFloat()) }
        var retries by remember { mutableStateOf(settings.maxRetries.toFloat()) }
        AlertDialog(
            onDismissRequest = { showAdvanced = false },
            title = { Text("Other Advanced Settings") },
            text = {
                Column(
                    modifier = Modifier
                        .verticalScroll(rememberScrollState())
                        .heightIn(max = 420.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            "Parallel downloads",
                            modifier = Modifier.weight(1f),
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Medium
                        )
                        Text(
                            parallel.roundToInt().toString(),
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.sp
                        )
                    }
                    Slider(
                        value = parallel,
                        onValueChange = {
                            parallel = it
                            Prefs.update { p -> p.copy(maxParallel = it.roundToInt().coerceIn(1, 5)) }
                        },
                        valueRange = 1f..5f,
                        steps = 3
                    )
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            "Retries per download",
                            modifier = Modifier.weight(1f),
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Medium
                        )
                        Text(
                            retries.roundToInt().toString(),
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.sp
                        )
                    }
                    Slider(
                        value = retries,
                        onValueChange = {
                            retries = it
                            Prefs.update { p -> p.copy(maxRetries = it.roundToInt().coerceIn(0, 10)) }
                        },
                        valueRange = 0f..10f,
                        steps = 9
                    )
                    Text("Speed limit", fontSize = 14.sp, fontWeight = FontWeight.Medium)
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        listOf(
                            0 to "Off",
                            512 to "512 KB/s",
                            1024 to "1 MB/s",
                            2048 to "2 MB/s",
                            5120 to "5 MB/s"
                        ).forEach { (limit, label) ->
                            FilterChip(
                                selected = settings.speedLimitKbps == limit,
                                onClick = { Prefs.update { it.copy(speedLimitKbps = limit) } },
                                label = { Text(label, fontSize = 12.sp) }
                            )
                        }
                    }
                    HorizontalDivider(color = MaterialTheme.colorScheme.outline)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        TextButton(
                            onClick = {
                                HistoryRepo.clear()
                                Toast.makeText(context, "History cleared", Toast.LENGTH_SHORT).show()
                            },
                            modifier = Modifier.weight(1f)
                        ) { Text("Clear History", fontSize = 12.sp) }
                        TextButton(
                            onClick = {
                                BookmarksRepo.clear()
                                Toast.makeText(context, "Bookmarks cleared", Toast.LENGTH_SHORT).show()
                            },
                            modifier = Modifier.weight(1f)
                        ) { Text("Clear Bookmarks", fontSize = 12.sp) }
                    }
                    TextButton(
                        onClick = {
                            DownloadsRepo.items.value
                                .filter { !it.isActive }
                                .forEach { DownloadsRepo.delete(it.id) }
                            DownloadsRepo.refresh()
                            Toast.makeText(context, "Records cleared", Toast.LENGTH_SHORT).show()
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) { Text("Clear Download Records", fontSize = 12.sp) }
                    Text(
                        "JDM ${BuildConfig.VERSION_NAME} • Universal media downloader",
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = { showAdvanced = false }) { Text("Close") }
            }
        )
    }
}

@Composable
private fun SettingsSectionCard(title: String, content: @Composable () -> Unit) {
    JdmCard(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(18.dp)) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Text(
                text = title,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 13.dp),
                fontSize = 18.sp,
                fontWeight = FontWeight.Medium,
                color = MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center
            )
            HorizontalDivider(color = MaterialTheme.colorScheme.outline)
            Column(modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
                content()
            }
        }
    }
}

@Composable
private fun SectionDivider() {
    HorizontalDivider(
        modifier = Modifier.padding(horizontal = 14.dp, vertical = 4.dp),
        color = MaterialTheme.colorScheme.outline
    )
}

@Composable
private fun ChoiceDialog(
    title: String,
    options: List<String>,
    selected: String,
    onSelect: (String) -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            Column {
                options.forEach { option ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onSelect(option) }
                            .padding(vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = option,
                            modifier = Modifier.weight(1f),
                            fontSize = 15.sp,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        ToggleMark(checked = option == selected)
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("Close") }
        }
    )
}
