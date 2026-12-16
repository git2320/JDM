package com.git2320.JDM.ui.components

import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Cancel
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Error
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.VideoFile
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.git2320.JDM.data.DownloadItem
import com.git2320.JDM.data.DownloadStatus
import com.git2320.JDM.download.DownloadEngine
import com.git2320.JDM.util.formatBytes
import com.git2320.JDM.util.formatSpeed
import com.git2320.JDM.util.openFileExternally
import com.git2320.JDM.util.shareFile
import java.io.File

@Composable
fun DownloadItemCard(
    item: DownloadItem,
    onPlay: (File) -> Unit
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

    JdmCard(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(16.dp)) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                val thumbModifier = Modifier
                    .width(96.dp)
                    .height(60.dp)
                    .clip(RoundedCornerShape(10.dp))
                if (!item.thumbnail.isNullOrBlank()) {
                    AsyncImage(
                        model = item.thumbnail,
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = thumbModifier.background(MaterialTheme.colorScheme.surfaceVariant)
                    )
                } else {
                    Box(
                        modifier = thumbModifier.background(MaterialTheme.colorScheme.primaryContainer),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            if (item.mediaType == "audio") Icons.Default.MusicNote else Icons.Default.VideoFile,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(28.dp)
                        )
                    }
                }
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Text(
                        text = item.title,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 14.sp,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (item.formatLabel.isNotBlank()) {
                        Text(
                            text = item.formatLabel,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.primary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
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

            if (item.status == DownloadStatus.DOWNLOADING ||
                item.status == DownloadStatus.QUEUED ||
                item.status == DownloadStatus.MERGING ||
                item.status == DownloadStatus.PAUSED
            ) {
                if (item.status == DownloadStatus.MERGING) {
                    LinearProgressIndicator(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(6.dp)
                            .clip(RoundedCornerShape(3.dp)),
                        color = MaterialTheme.colorScheme.primary,
                        trackColor = MaterialTheme.colorScheme.primaryContainer
                    )
                } else {
                    LinearProgressIndicator(
                        progress = { item.progress },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(6.dp)
                            .clip(RoundedCornerShape(3.dp)),
                        color = MaterialTheme.colorScheme.primary,
                        trackColor = MaterialTheme.colorScheme.primaryContainer
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End,
                verticalAlignment = Alignment.CenterVertically
            ) {
                val iconTint = MaterialTheme.colorScheme.primary
                when (item.status) {
                    DownloadStatus.QUEUED, DownloadStatus.DOWNLOADING -> {
                        if (item.status == DownloadStatus.DOWNLOADING) {
                            IconButton(onClick = { DownloadEngine.pause(context, item.id) }) {
                                Icon(Icons.Default.Pause, contentDescription = "Pause", tint = iconTint)
                            }
                        }
                        IconButton(onClick = {
                            DownloadEngine.cancel(context, item.id)
                            Toast.makeText(context, "Download removed", Toast.LENGTH_SHORT).show()
                        }) {
                            Icon(Icons.Default.Cancel, contentDescription = "Cancel", tint = iconTint)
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
                            Icon(Icons.Default.PlayArrow, contentDescription = "Resume", tint = iconTint)
                        }
                        IconButton(onClick = { DownloadEngine.deleteItem(context, item.id) }) {
                            Icon(Icons.Default.Delete, contentDescription = "Delete", tint = iconTint)
                        }
                    }
                    DownloadStatus.FAILED -> {
                        IconButton(onClick = { DownloadEngine.retry(context, item.id) }) {
                            Icon(Icons.Default.Refresh, contentDescription = "Retry", tint = iconTint)
                        }
                        IconButton(onClick = { DownloadEngine.deleteItem(context, item.id) }) {
                            Icon(Icons.Default.Delete, contentDescription = "Delete", tint = iconTint)
                        }
                    }
                    DownloadStatus.COMPLETED -> {
                        val file = item.filePath?.let { File(it) }
                        IconButton(onClick = {
                            val target = file
                            if (target != null && target.exists()) onPlay(target)
                            else Toast.makeText(context, "File not found", Toast.LENGTH_SHORT).show()
                        }) {
                            Icon(Icons.Default.PlayArrow, contentDescription = "Play", tint = iconTint)
                        }
                        IconButton(onClick = {
                            val target = file
                            if (target != null && target.exists()) shareFile(context, target)
                            else Toast.makeText(context, "File not found", Toast.LENGTH_SHORT).show()
                        }) {
                            Icon(Icons.Default.Share, contentDescription = "Share", tint = iconTint)
                        }
                        IconButton(onClick = { DownloadEngine.deleteItem(context, item.id) }) {
                            Icon(Icons.Default.Delete, contentDescription = "Delete", tint = iconTint)
                        }
                    }
                    DownloadStatus.CANCELED -> {
                        IconButton(onClick = { DownloadEngine.deleteItem(context, item.id) }) {
                            Icon(Icons.Default.Delete, contentDescription = "Delete", tint = iconTint)
                        }
                    }
                }
            }
        }
    }
}
