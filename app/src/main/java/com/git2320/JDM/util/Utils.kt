package com.git2320.JDM.util

import android.os.Environment
import com.git2320.JDM.JdmApp
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.TimeUnit

fun formatBytes(bytes: Long): String {
    if (bytes <= 0L) return "0 B"
    val units = arrayOf("B", "KB", "MB", "GB", "TB")
    var value = bytes.toDouble()
    var index = 0
    while (value >= 1024.0 && index < units.size - 1) {
        value /= 1024.0
        index++
    }
    return if (index == 0) "${value.toLong()} ${units[index]}" else String.format(Locale.US, "%.1f %s", value, units[index])
}

fun formatSpeed(bps: Long): String {
    if (bps <= 0L) return ""
    return formatBytes(bps) + "/s"
}

fun formatDuration(totalSeconds: Long): String {
    if (totalSeconds <= 0L) return ""
    val hours = totalSeconds / 3600
    val minutes = (totalSeconds % 3600) / 60
    val seconds = totalSeconds % 60
    return if (hours > 0) String.format(Locale.US, "%d:%02d:%02d", hours, minutes, seconds)
    else String.format(Locale.US, "%d:%02d", minutes, seconds)
}

fun formatEta(seconds: Long): String {
    if (seconds <= 0L) return ""
    if (seconds < 60) return "${seconds}s left"
    val minutes = seconds / 60
    if (minutes < 60) return "${minutes}m ${seconds % 60}s left"
    val hours = minutes / 60
    return "${hours}h ${minutes % 60}m left"
}

fun formatDate(millis: Long): String {
    if (millis <= 0L) return ""
    val now = System.currentTimeMillis()
    val diff = now - millis
    return when {
        diff in 0 until TimeUnit.MINUTES.toMillis(1) -> "Just now"
        diff in 0 until TimeUnit.HOURS.toMillis(1) -> "${TimeUnit.MILLISECONDS.toMinutes(diff)}m ago"
        diff in 0 until TimeUnit.DAYS.toMillis(1) -> "${TimeUnit.MILLISECONDS.toHours(diff)}h ago"
        diff in 0 until TimeUnit.DAYS.toMillis(7) -> "${TimeUnit.MILLISECONDS.toDays(diff)}d ago"
        else -> SimpleDateFormat("MMM d, yyyy", Locale.US).format(Date(millis))
    }
}

fun formatHistoryDate(millis: Long): String {
    if (millis <= 0L) return ""
    val cal = java.util.Calendar.getInstance()
    cal.timeInMillis = millis
    val day = cal.get(java.util.Calendar.DAY_OF_MONTH)
    val suffix = when {
        day in 11..13 -> "th"
        day % 10 == 1 -> "st"
        day % 10 == 2 -> "nd"
        day % 10 == 3 -> "rd"
        else -> "th"
    }
    val month = SimpleDateFormat("MMM", Locale.US).format(Date(millis))
    val time = SimpleDateFormat("HH:mm", Locale.US).format(Date(millis))
    return "$day$suffix $month ($time)"
}

fun sanitizeFileName(raw: String): String {
    val cleaned = raw
        .replace(Regex("[\\\\/:*?\"<>|\\u0000-\\u001F]"), "_")
        .replace(Regex("\\s+"), " ")
        .trim()
        .trim('.')
        .take(90)
    return cleaned.ifBlank { "JDM_media_${System.currentTimeMillis() / 1000}" }
}

fun extensionFromUrl(url: String): String {
    val path = url.substringBefore('?').substringBefore('#')
    val last = path.substringAfterLast('/')
    val ext = if (last.contains('.')) last.substringAfterLast('.').lowercase(Locale.US) else ""
    return if (ext.length in 2..5 && ext.all { it.isLetterOrDigit() }) ext else ""
}

fun mediaTypeForExtension(ext: String): String {
    val e = ext.lowercase(Locale.US)
    return when (e) {
        "mp4", "webm", "mkv", "mov", "m4v", "3gp", "avi", "flv", "ts" -> "video"
        "mp3", "m4a", "aac", "opus", "ogg", "wav", "flac", "amr" -> "audio"
        "jpg", "jpeg", "png", "webp", "gif", "bmp" -> "image"
        "pdf", "doc", "docx", "txt", "epub", "ppt", "pptx", "xls", "xlsx" -> "document"
        "zip", "rar", "7z", "tar", "gz", "apk", "iso" -> "archive"
        else -> "other"
    }
}

fun mimeForExtension(ext: String): String {
    val e = ext.lowercase(Locale.US)
    return when (e) {
        "mp4" -> "video/mp4"
        "m4v" -> "video/mp4"
        "webm" -> "video/webm"
        "mkv" -> "video/x-matroska"
        "mov" -> "video/quicktime"
        "3gp" -> "video/3gpp"
        "mp3" -> "audio/mpeg"
        "m4a" -> "audio/mp4"
        "aac" -> "audio/aac"
        "opus" -> "audio/ogg"
        "ogg" -> "audio/ogg"
        "wav" -> "audio/wav"
        "flac" -> "audio/flac"
        "jpg", "jpeg" -> "image/jpeg"
        "png" -> "image/png"
        "webp" -> "image/webp"
        "gif" -> "image/gif"
        "pdf" -> "application/pdf"
        "txt" -> "text/plain"
        "zip" -> "application/zip"
        "apk" -> "application/vnd.android.package-archive"
        else -> "*/*"
    }
}

fun isDirectMediaUrl(url: String): Boolean {
    val ext = extensionFromUrl(url)
    return mediaTypeForExtension(ext).let { it == "video" || it == "audio" } && ext != "ts"
}

fun downloadDir(): File {
    val ctx = JdmApp.instance
    val dir = ctx.getExternalFilesDir(Environment.DIRECTORY_DOWNLOADS) ?: File(ctx.filesDir, "downloads")
    if (!dir.exists()) dir.mkdirs()
    return dir
}

fun uniqueFileName(dir: File, rawBase: String, ext: String): String {
    val base = sanitizeFileName(rawBase)
    val suffix = ext.trim('.').lowercase(Locale.US).ifBlank { "bin" }
    var candidate = "$base.$suffix"
    var counter = 1
    while (File(dir, candidate).exists()) {
        candidate = "$base ($counter).$suffix"
        counter++
    }
    return candidate
}

fun normalizeInput(raw: String): String {
    val value = raw.trim()
    if (value.isEmpty()) throw IllegalArgumentException("Paste a link first")
    if (value.startsWith("http://") || value.startsWith("https://")) return value
    if (value.startsWith("www.")) return "https://$value"
    if (!value.contains(' ') && value.contains('.') && !value.startsWith(".")) return "https://$value"
    throw IllegalArgumentException("Paste a valid http(s) link")
}

fun browserUrlOrSearch(input: String): String {
    val value = input.trim()
    if (value.isEmpty()) return "about:blank"
    if (value.startsWith("http://") || value.startsWith("https://") || value.startsWith("file://") || value.startsWith("about:")) return value
    if (!value.contains(' ') && value.contains('.') && !value.startsWith(".")) return "https://$value"
    val query = java.net.URLEncoder.encode(value, "UTF-8")
    return "https://www.google.com/search?q=$query"
}
