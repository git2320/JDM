package com.git2320.JDM.ui.screens

import android.widget.Toast
import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Cancel
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Error
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.git2320.JDM.data.DownloadItem
import com.git2320.JDM.data.DownloadStatus
import com.git2320.JDM.data.DownloadsRepo
import com.git2320.JDM.download.DownloadEngine
import com.git2320.JDM.util.formatBytes
import com.git2320.JDM.util.formatSpeed
import com.git2320.JDM.util.openFileExternally
import com.git2320.JDM.util.shareFile
import java.io.File

@Composable
fun DownloadsScreen(onPlayFile: (File) -> Unit) {
    val context = LocalContext.current
    val downloads by DownloadsRepo.items.collectAsState()

    val active = downloads.filter { it.isActive }
    val finished = downloads.filter { !it.isActive }

    Column(modifier = Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Downloads",
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold
                )
                val summary = if (downloads.isEmpty()) {
                    "No downloads yet"
                } else {
                    "${active.size} active • ${finished.count { it.status == DownloadStatus.COMPLETED }} completed"
                }
                Text(
                    summary,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            if (downloads.any { it.status == DownloadStatus.PAUSED || it.status == DownloadStatus.FAILED }) {
                TextButton(onClick = {
                    DownloadEngine.resumeAllPaused(context)
                    Toast.makeText(context, "Resuming downloads", Toast.LENGTH_SHORT).show()
                }) { Text("Resume all") }
            }
        }

        if (downloads.isEmpty()) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.padding(32.dp)
                ) {
                    Icon(
                        Icons.Default.Download,
                        contentDescription = null,
                        modifier = Modifier.size(56.dp),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text("Nothing downloading", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                    Text(
                        "Analyze a link on the Home tab or use the Browser to start a download.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = androidx.compose.foundation.layout.PaddingValues(
                    start = 16.dp,
                    end = 16.dp,
                    top = 4.dp,
                    bottom = 24.dp
                ),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(active, key = { it.id }) { item ->
                    DownloadCard(
                        item = item,
                        onPlay = onPlayFile,
                        onOpenOther = { file ->
                            if (!openFileExternally(context, file)) {
                                Toast.makeText(context, "No app can open this file", Toast.LENGTH_SHORT).show()
                            }
                        },
                        onShare = { file -> shareFile(context, file) },
                        onDelete = { DownloadEngine.deleteItem(context, item.id) }
                    )
                }
                if (finished.isNotEmpty()) {
                    item {
                        Text(
                            "Finished",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(top = 8.dp, bottom = 2.dp)
                        )
                    }
                    items(finished, key = { it.id }) { item ->
                        DownloadCard(
                            item = item,
                            onPlay = onPlayFile,
                            onOpenOther = { file ->
                                if (!openFileExternally(context, file)) {
                                    Toast.makeText(context, "No app can open this file", Toast.LENGTH_SHORT).show()
                                }
                            },
                            onShare = { file -> shareFile(context, file) },
                            onDelete = { DownloadEngine.deleteItem(context, item.id) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun DownloadCard(
    item: DownloadItem,
    onPlay: (File) -> Unit,
    onOpenOther: (File) -> Unit,
    onShare: (File) -> Unit,
    onDelete: () -> Unit
) {
    val context = LocalContext.current
    val statusLine = when (item.status) {
        DownloadStatus.QUEUED -> "Queued"
        DownloadStatus.DOWNLOADING -> buildString {
            val total = if (item.needsMerge) item.totalBytes + item.audioTotal else item.totalBytes
            val done = if (item.needsMerge) item.bytesDownloaded + item.audioDownloaded else item.bytesDownloaded
            append(formatBytes(done))
            if (total > 0) append(" / ").append(formatBytes(total))
            val speed = formatSpeed(item.speedBps)
            if (speed.isNotBlank()) append(" • ").append(speed)
        }
        DownloadStatus.PAUSED -> if (item.error == DownloadEngine.WIFI_WAIT) {
            item.error ?: DownloadEngine.WIFI_WAIT
        } else {
            "Paused • ${formatBytes(item.bytesDownloaded)}"
        }
        DownloadStatus.MERGING -> "Merging video and audio…"
        DownloadStatus.COMPLETED -> "Completed • ${formatBytes(item.totalBytes)}"
        DownloadStatus.FAILED -> item.error ?: "Failed"
        DownloadStatus.CANCELED -> "Canceled"
    }

    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                if (!item.thumbnail.isNullOrBlank()) {
                    AsyncImage(
                        model = item.thumbnail,
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .width(96.dp)
                            .height(60.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(MaterialTheme.colorScheme.surfaceVariant)
                    )
                } else {
                    Box(
                        modifier = Modifier
                            .width(96.dp)
                            .height(60.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(MaterialTheme.colorScheme.surfaceVariant),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            if (item.mediaType == "audio") Icons.Default.PlayArrow else Icons.Default.Download,
                            contentDescription = null
                        )
                    }
                }
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = item.title,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (item.formatLabel.isNotBlank()) {
                        Text(
                            text = item.formatLabel,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        if (item.status == DownloadStatus.FAILED) {
                            Icon(
                                Icons.Default.Error,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.error,
                                modifier = Modifier.size(14.dp)
                            )
                        }
                        Text(
                            text = statusLine,
                            style = MaterialTheme.typography.bodySmall,
                            color = if (item.status == DownloadStatus.FAILED) MaterialTheme.colorScheme.error
                            else MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            if (item.status == DownloadStatus.DOWNLOADING || item.status == DownloadStatus.QUEUED || item.status == DownloadStatus.MERGING || item.status == DownloadStatus.PAUSED) {
                if (item.status == DownloadStatus.PAUSED) {
                    LinearProgressIndicator(
                        progress = { item.progress },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(6.dp)
                            .clip(RoundedCornerShape(3.dp))
                    )
                } else if (item.status == DownloadStatus.MERGING) {
                    LinearProgressIndicator(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(6.dp)
                            .clip(RoundedCornerShape(3.dp))
                    )
                } else {
                    LinearProgressIndicator(
                        progress = { item.progress },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(6.dp)
                            .clip(RoundedCornerShape(3.dp))
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End,
                verticalAlignment = Alignment.CenterVertically
            ) {
                when (item.status) {
                    DownloadStatus.QUEUED, DownloadStatus.DOWNLOADING -> {
                        if (item.status == DownloadStatus.DOWNLOADING) {
                            IconButton(onClick = { DownloadEngine.pause(context, item.id) }) {
                                Icon(Icons.Default.Pause, contentDescription = "Pause")
                            }
                        }
                        IconButton(onClick = {
                            DownloadEngine.cancel(context, item.id)
                            Toast.makeText(context, "Download removed", Toast.LENGTH_SHORT).show()
                        }) {
                            Icon(Icons.Default.Cancel, contentDescription = "Cancel")
                        }
                    }
                    DownloadStatus.MERGING -> {
                        Text(
                            "Finishing…",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    DownloadStatus.PAUSED -> {
                        IconButton(onClick = { DownloadEngine.resume(context, item.id) }) {
                            Icon(Icons.Default.PlayArrow, contentDescription = "Resume")
                        }
                        IconButton(onClick = onDelete) {
                            Icon(Icons.Default.Delete, contentDescription = "Delete")
                        }
                    }
                    DownloadStatus.FAILED -> {
                        IconButton(onClick = { DownloadEngine.retry(context, item.id) }) {
                            Icon(Icons.Default.Refresh, contentDescription = "Retry")
                        }
                        IconButton(onClick = onDelete) {
                            Icon(Icons.Default.Delete, contentDescription = "Delete")
                        }
                    }
                    DownloadStatus.COMPLETED -> {
                        val file = item.filePath?.let { File(it) }
                        if (item.mediaType == "audio") {
                            IconButton(onClick = {
                                val target = file
                                if (target != null && target.exists()) onPlay(target)
                                else Toast.makeText(context, "File not found", Toast.LENGTH_SHORT).show()
                            }) {
                                Icon(Icons.Default.PlayArrow, contentDescription = "Play")
                            }
                        } else {
                            IconButton(onClick = {
                                val target = file
                                if (target != null && target.exists()) onPlay(target)
                                else Toast.makeText(context, "File not found", Toast.LENGTH_SHORT).show()
                            }) {
                                Icon(Icons.Default.PlayArrow, contentDescription = "Play")
                            }
                        }
                        IconButton(onClick = {
                            val target = file
                            if (target != null && target.exists()) onShare(target)
                            else Toast.makeText(context, "File not found", Toast.LENGTH_SHORT).show()
                        }) {
                            Icon(Icons.Default.Share, contentDescription = "Share")
                        }
                        IconButton(onClick = onDelete) {
                            Icon(Icons.Default.Delete, contentDescription = "Delete")
                        }
                    }
                    DownloadStatus.CANCELED -> {
                        IconButton(onClick = onDelete) {
                            Icon(Icons.Default.Delete, contentDescription = "Delete")
                        }
                    }
                }
            }
        }
    }
}
