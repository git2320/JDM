package com.git2320.JDM.data

enum class DownloadStatus {
    QUEUED,
    DOWNLOADING,
    PAUSED,
    MERGING,
    COMPLETED,
    FAILED,
    CANCELED
}

data class DownloadItem(
    val id: Long = 0L,
    val url: String,
    val title: String,
    val fileName: String,
    val filePath: String? = null,
    val thumbnail: String? = null,
    val source: String? = null,
    val formatLabel: String = "",
    val ext: String = "mp4",
    val mediaType: String = "video",
    val status: DownloadStatus = DownloadStatus.QUEUED,
    val bytesDownloaded: Long = 0L,
    val totalBytes: Long = 0L,
    val createdAt: Long = System.currentTimeMillis(),
    val completedAt: Long? = null,
    val error: String? = null,
    val audioUrl: String? = null,
    val headersJson: String? = null,
    val audioHeadersJson: String? = null,
    val audioBytes: Long = 0L,
    val audioTotal: Long = 0L,
    val audioDownloaded: Long = 0L,
    val needsMerge: Boolean = false,
    val webpageUrl: String? = null,
    val speedBps: Long = 0L
) {
    val isActive: Boolean
        get() = status == DownloadStatus.QUEUED || status == DownloadStatus.DOWNLOADING || status == DownloadStatus.MERGING

    val isFinished: Boolean
        get() = status == DownloadStatus.COMPLETED

    val progress: Float
        get() {
            val total = if (needsMerge) totalBytes + audioTotal else totalBytes
            val done = if (needsMerge) bytesDownloaded + audioDownloaded else bytesDownloaded
            return if (total > 0L) (done.toFloat() / total.toFloat()).coerceIn(0f, 1f) else 0f
        }
}

data class VideoFormatOption(
    val id: String,
    val label: String,
    val detail: String,
    val ext: String,
    val height: Int,
    val filesize: Long,
    val url: String,
    val headersJson: String,
    val audioUrl: String?,
    val audioHeadersJson: String?,
    val audioFilesize: Long,
    val mediaType: String,
    val needsMerge: Boolean
)

data class VideoInfo(
    val title: String,
    val uploader: String,
    val duration: Long,
    val thumbnail: String,
    val webpageUrl: String,
    val source: String,
    val options: List<VideoFormatOption>
)

data class Bookmark(
    val id: Long = 0L,
    val title: String,
    val url: String,
    val createdAt: Long = System.currentTimeMillis()
)

data class HistoryEntry(
    val id: Long = 0L,
    val title: String,
    val url: String,
    val visitedAt: Long = System.currentTimeMillis()
)
