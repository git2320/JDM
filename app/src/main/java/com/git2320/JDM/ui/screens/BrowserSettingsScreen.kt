package com.git2320.JDM.ui.screens

import android.widget.Toast
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.Campaign
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.Computer
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.Devices
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.PlayCircle
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material.icons.filled.Web
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.git2320.JDM.data.HistoryRepo
import com.git2320.JDM.data.Prefs
import com.git2320.JDM.ui.components.CircleIconButton
import com.git2320.JDM.ui.components.EditMark
import com.git2320.JDM.ui.components.JdmCard
import com.git2320.JDM.ui.components.SettingRow
import com.git2320.JDM.ui.components.ToggleMark

@Composable
fun BrowserSettingsScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    val settings by Prefs.settings.collectAsState()

    var editHomepage by remember { mutableStateOf(false) }
    var editUserAgent by remember { mutableStateOf(false) }
    var confirmClearHistory by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 12.dp)
            .padding(top = 10.dp, bottom = 20.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        JdmCard(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(18.dp)) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                CircleIconButton(
                    icon = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = "Back",
                    onClick = onBack
                )
                Spacer(Modifier.width(12.dp))
                Text(
                    text = "Browser Settings",
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Medium,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
        }

        JdmCard(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(18.dp)) {
            Column(modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp)) {
                SettingRow(
                    icon = Icons.Default.Web,
                    title = "Browser Homepage",
                    onClick = { editHomepage = true }
                )
                SettingRow(
                    icon = Icons.Default.Code,
                    title = "Enable JavaScript",
                    onClick = { Prefs.update { it.copy(browserJs = !it.browserJs) } },
                    trailing = { ToggleMark(checked = settings.browserJs) }
                )
                SettingRow(
                    icon = Icons.Default.Block,
                    title = "Enable Adblocker",
                    onClick = { Prefs.update { it.copy(adblock = !it.adblock) } },
                    trailing = { ToggleMark(checked = settings.adblock) }
                )
                GroupDivider()
                SettingRow(
                    icon = Icons.Default.Image,
                    title = "Show Web Images",
                    onClick = { Prefs.update { it.copy(browserImages = !it.browserImages) } },
                    trailing = { ToggleMark(checked = settings.browserImages) }
                )
                SettingRow(
                    icon = Icons.Default.PlayCircle,
                    title = "Show Video Grabber",
                    onClick = { Prefs.update { it.copy(showGrabber = !it.showGrabber) } },
                    trailing = { ToggleMark(checked = settings.showGrabber) }
                )
                SettingRow(
                    icon = Icons.Default.Campaign,
                    title = "Block Popup Ads",
                    onClick = { Prefs.update { it.copy(blockPopups = !it.blockPopups) } },
                    trailing = { ToggleMark(checked = settings.blockPopups) }
                )
                GroupDivider()
                SettingRow(
                    icon = Icons.Default.Computer,
                    title = "Enable Desktop Mode",
                    onClick = { Prefs.update { it.copy(desktopMode = !it.desktopMode) } },
                    trailing = { ToggleMark(checked = settings.desktopMode) }
                )
                SettingRow(
                    icon = Icons.Default.Lock,
                    title = "Enable Private Mode",
                    onClick = { Prefs.update { it.copy(privateMode = !it.privateMode) } },
                    trailing = { ToggleMark(checked = settings.privateMode) }
                )
                SettingRow(
                    icon = Icons.Default.Devices,
                    title = "Browser User-Agent",
                    onClick = { editUserAgent = true }
                )
                SettingRow(
                    icon = Icons.Default.DeleteSweep,
                    title = "Clear Browser History",
                    onClick = { confirmClearHistory = true }
                )
            }
        }

        JdmCard(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(18.dp)) {
            Column(modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = "Reset Settings",
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 13.dp),
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Medium,
                    color = MaterialTheme.colorScheme.onSurface,
                    textAlign = TextAlign.Center
                )
                HorizontalDivider(color = MaterialTheme.colorScheme.outline)
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = "Reset your browser settings to their defaults.\nAll custom configurations will be removed.",
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Medium,
                        color = MaterialTheme.colorScheme.onSurface,
                        textAlign = TextAlign.Center,
                        lineHeight = 20.sp
                    )
                    Spacer(Modifier.height(14.dp))
                    Button(
                        onClick = {
                            Prefs.resetBrowserDefaults()
                            Toast.makeText(context, "Browser settings reset", Toast.LENGTH_SHORT).show()
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp),
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = Color.White
                        )
                    ) {
                        Icon(Icons.Default.RestartAlt, contentDescription = null, modifier = Modifier.size(20.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Reset Settings", fontSize = 17.sp, fontWeight = FontWeight.Medium)
                    }
                }
            }
        }
    }

    if (editHomepage) {
        var value by remember { mutableStateOf(settings.homepage) }
        AlertDialog(
            onDismissRequest = { editHomepage = false },
            title = { Text("Browser Homepage") },
            text = {
                OutlinedTextField(
                    value = value,
                    onValueChange = { value = it },
                    label = { Text("Homepage URL") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    val next = value.trim().ifBlank { com.git2320.JDM.data.AppSettings.DEFAULT_HOMEPAGE }
                    Prefs.update { it.copy(homepage = next) }
                    editHomepage = false
                }) { Text("Save") }
            },
            dismissButton = {
                TextButton(onClick = { editHomepage = false }) { Text("Cancel") }
            }
        )
    }

    if (editUserAgent) {
        AlertDialog(
            onDismissRequest = { editUserAgent = false },
            title = { Text("Browser User-Agent") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    AgentOption(
                        label = "Mobile (Android)",
                        selected = !settings.desktopMode,
                        onClick = {
                            Prefs.update { it.copy(desktopMode = false) }
                            editUserAgent = false
                        }
                    )
                    AgentOption(
                        label = "Desktop (Chrome)",
                        selected = settings.desktopMode,
                        onClick = {
                            Prefs.update { it.copy(desktopMode = true) }
                            editUserAgent = false
                        }
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = { editUserAgent = false }) { Text("Close") }
            }
        )
    }

    if (confirmClearHistory) {
        AlertDialog(
            onDismissRequest = { confirmClearHistory = false },
            title = { Text("Clear Browser History") },
            text = { Text("Remove all browsing history entries?") },
            confirmButton = {
                TextButton(onClick = {
                    HistoryRepo.clear()
                    confirmClearHistory = false
                    Toast.makeText(context, "History cleared", Toast.LENGTH_SHORT).show()
                }) { Text("Clear") }
            },
            dismissButton = {
                TextButton(onClick = { confirmClearHistory = false }) { Text("Cancel") }
            }
        )
    }
}

@Composable
private fun GroupDivider() {
    HorizontalDivider(
        modifier = Modifier.padding(horizontal = 14.dp, vertical = 4.dp),
        color = MaterialTheme.colorScheme.outline
    )
}

@Composable
private fun AgentOption(label: String, selected: Boolean, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() }
            .padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            modifier = Modifier.weight(1f),
            fontSize = 15.sp,
            color = MaterialTheme.colorScheme.onSurface
        )
        ToggleMark(checked = selected)
    }
}
