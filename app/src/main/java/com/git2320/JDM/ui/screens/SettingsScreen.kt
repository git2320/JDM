package com.git2320.JDM.ui.screens

import android.widget.Toast
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.git2320.JDM.BuildConfig
import com.git2320.JDM.data.BookmarksRepo
import com.git2320.JDM.data.DownloadsRepo
import com.git2320.JDM.data.HistoryRepo
import com.git2320.JDM.data.Prefs
import com.git2320.JDM.util.downloadDir
import com.git2320.JDM.util.formatBytes
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen() {
    val context = LocalContext.current
    val settings by Prefs.settings.collectAsState()
    var confirmAction by remember { mutableStateOf<String?>(null) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Text(
            text = "Settings",
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold
        )

        SettingsSection(title = "Appearance") {
            Text("Theme", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("system" to "System", "dark" to "Dark", "light" to "Light").forEach { (key, label) ->
                    FilterChip(
                        selected = settings.theme == key,
                        onClick = { Prefs.update { it.copy(theme = key) } },
                        label = { Text(label) }
                    )
                }
            }
        }

        SettingsSection(title = "Downloads") {
            SwitchRow(
                title = "Wi-Fi only",
                subtitle = "Pause downloads until Wi-Fi or Ethernet is connected",
                checked = settings.wifiOnly,
                onChange = { value -> Prefs.update { it.copy(wifiOnly = value) } }
            )
            SliderSetting(
                title = "Parallel downloads",
                valueLabel = settings.maxParallel.toString(),
                value = settings.maxParallel.toFloat(),
                range = 1f..5f,
                steps = 3,
                onChange = { value -> Prefs.update { it.copy(maxParallel = value.roundToInt()) } }
            )
            SliderSetting(
                title = "Retries per download",
                valueLabel = settings.maxRetries.toString(),
                value = settings.maxRetries.toFloat(),
                range = 0f..10f,
                steps = 9,
                onChange = { value -> Prefs.update { it.copy(maxRetries = value.roundToInt()) } }
            )
            Text("Speed limit", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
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
                        label = { Text(label) }
                    )
                }
            }
        }

        SettingsSection(title = "Browser") {
            SwitchRow(
                title = "JavaScript",
                subtitle = "Allow sites to run scripts",
                checked = settings.browserJs,
                onChange = { value -> Prefs.update { it.copy(browserJs = value) } }
            )
            SwitchRow(
                title = "Desktop site",
                subtitle = "Request desktop versions of pages",
                checked = settings.desktopMode,
                onChange = { value -> Prefs.update { it.copy(desktopMode = value) } }
            )
            SwitchRow(
                title = "Ad-block",
                subtitle = "Block common ad and tracking hosts",
                checked = settings.adblock,
                onChange = { value -> Prefs.update { it.copy(adblock = value) } }
            )
            OutlinedTextField(
                value = settings.homepage,
                onValueChange = { value -> Prefs.update { it.copy(homepage = value) } },
                modifier = Modifier.fillMaxWidth(),
                label = { Text("Home page") },
                singleLine = true
            )
        }

        SettingsSection(title = "Storage") {
            Text(
                text = downloadDir().absolutePath,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            val files = downloadDir().listFiles()?.filter { it.isFile && !it.name.startsWith(".") } ?: emptyList()
            Text(
                "${files.size} files • ${formatBytes(files.sumOf { it.length() })}",
                style = MaterialTheme.typography.bodyMedium
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                TextButton(onClick = { confirmAction = "history" }) { Text("Clear history") }
                TextButton(onClick = { confirmAction = "bookmarks" }) { Text("Clear bookmarks") }
                TextButton(onClick = { confirmAction = "downloads" }) { Text("Clear download records") }
            }
        }

        SettingsSection(title = "About") {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("JDM", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Text(
                        "Version ${BuildConfig.VERSION_NAME}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Text(
                    "Universal media downloader",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Text(
                "Analyzes pages with an embedded Python extraction engine and saves files in app storage. Video with separate audio is merged on-device into MP4.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        Spacer(Modifier.padding(8.dp))
    }

    val action = confirmAction
    if (action != null) {
        val (title, message) = when (action) {
            "history" -> "Clear history" to "Remove all browsing history?"
            "bookmarks" -> "Clear bookmarks" to "Remove all saved bookmarks?"
            else -> "Clear download records" to "Remove finished and paused download records? Files on the device are kept."
        }
        AlertDialog(
            onDismissRequest = { confirmAction = null },
            title = { Text(title) },
            text = { Text(message) },
            confirmButton = {
                TextButton(onClick = {
                    when (action) {
                        "history" -> HistoryRepo.clear()
                        "bookmarks" -> BookmarksRepo.clear()
                        "downloads" -> {
                            DownloadsRepo.items.value
                                .filter { !it.isActive }
                                .forEach { DownloadsRepo.delete(it.id) }
                            DownloadsRepo.refresh()
                        }
                    }
                    confirmAction = null
                    Toast.makeText(context, "Done", Toast.LENGTH_SHORT).show()
                }) { Text("Confirm") }
            },
            dismissButton = {
                TextButton(onClick = { confirmAction = null }) { Text("Cancel") }
            }
        )
    }
}

@Composable
private fun SettingsSection(title: String, content: @Composable () -> Unit) {
    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary
            )
            content()
        }
    }
}

@Composable
private fun SwitchRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
            Text(
                subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Spacer(Modifier.width(8.dp))
        Switch(checked = checked, onCheckedChange = onChange)
    }
}

@Composable
private fun SliderSetting(
    title: String,
    valueLabel: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    steps: Int,
    onChange: (Float) -> Unit
) {
    Column {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                title,
                modifier = Modifier.weight(1f),
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.SemiBold
            )
            Text(
                valueLabel,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.primary,
                fontWeight = FontWeight.Bold
            )
        }
        Slider(
            value = value,
            onValueChange = onChange,
            valueRange = range,
            steps = steps
        )
    }
}
