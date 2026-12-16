package com.git2320.JDM.download

import android.content.Context
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import com.git2320.JDM.JdmApp
import com.git2320.JDM.data.DownloadItem
import com.git2320.JDM.data.DownloadStatus
import com.git2320.JDM.data.DownloadsRepo
import com.git2320.JDM.data.Prefs
import com.git2320.JDM.data.VideoFormatOption
import com.git2320.JDM.data.VideoInfo
import com.git2320.JDM.util.downloadDir
import com.git2320.JDM.util.uniqueFileName
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import okhttp3.Call
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.io.File
import java.io.IOException
import java.io.RandomAccessFile
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.TimeUnit

object DownloadEngine {

    const val WIFI_WAIT = "Waiting for Wi-Fi network"

    private const val DEFAULT_UA =
        "Mozilla/5.0 (Linux; Android 14; Pixel 8) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/126.0.0.0 Mobile Safari/537.36"

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val lock = Any()
    private val activeJobs = ConcurrentHashMap<Long, Job>()
    private val currentCalls = ConcurrentHashMap<Long, Call>()
    private val reasons = ConcurrentHashMap<Long, String>()

    private var appContext: Context? = null
    private var networkRegistered = false

    private val client: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(25, TimeUnit.SECONDS)
            .readTimeout(60, TimeUnit.SECONDS)
            .writeTimeout(60, TimeUnit.SECONDS)
            .retryOnConnectionFailure(true)
            .build()
    }

    private class PauseSignal : Exception()
    private class CancelSignal : Exception()
    private class FatalDownloadException(message: String) : Exception(message)

    fun init(context: Context) {
        if (appContext != null) return
        appContext = context.applicationContext
        registerNetwork()
    }

    private fun registerNetwork() {
        if (networkRegistered) return
        val ctx = appContext ?: return
        try {
            val cm = ctx.getSystemService(ConnectivityManager::class.java) ?: return
            cm.registerDefaultNetworkCallback(object : ConnectivityManager.NetworkCallback() {
                override fun onAvailable(network: Network) {
                    scope.launch {
                        val resumed = resumeWifiWaiting()
                        if (resumed) {
                            runCatching { DownloadService.start(ctx) }
                        }
                    }
                }
            })
            networkRegistered = true
        } catch (_: Throwable) {
        }
    }

    private fun isWifiConnected(): Boolean {
        val ctx = appContext ?: return true
        return try {
            val cm = ctx.getSystemService(ConnectivityManager::class.java) ?: return true
            val network = cm.activeNetwork ?: return false
            val caps = cm.getNetworkCapabilities(network) ?: return false
            caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) ||
                caps.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET)
        } catch (_: Throwable) {
            true
        }
    }

    // ---------------------------------------------------------------------
    // Public controls
    // ---------------------------------------------------------------------

    fun enqueue(context: Context, info: VideoInfo, option: VideoFormatOption): DownloadItem {
        val dir = downloadDir()
        val ext = if (option.mediaType == "audio") option.ext else (if (option.needsMerge) "mp4" else option.ext)
        val fileName = uniqueFileName(dir, info.title, ext)
        val item = DownloadItem(
            url = option.url,
            title = info.title.ifBlank { fileName },
            fileName = fileName,
            thumbnail = info.thumbnail.ifBlank { null },
            source = info.source.ifBlank { null },
            formatLabel = option.label + " • " + option.detail,
            ext = ext,
            mediaType = option.mediaType,
            status = DownloadStatus.QUEUED,
            totalBytes = option.filesize,
            audioUrl = option.audioUrl,
            headersJson = option.headersJson,
            audioHeadersJson = option.audioHeadersJson,
            audioTotal = option.audioFilesize,
            needsMerge = option.needsMerge,
            webpageUrl = info.webpageUrl
        )
        val inserted = DownloadsRepo.insert(item)
        DownloadService.start(context)
        pump()
        return inserted
    }

    fun pause(context: Context, id: Long) {
        val item = DownloadsRepo.get(id) ?: return
        if (item.status != DownloadStatus.QUEUED && item.status != DownloadStatus.DOWNLOADING) return
        reasons[id] = "pause"
        currentCalls[id]?.cancel()
        val job = activeJobs[id]
        if (job == null || !job.isActive) {
            reasons.remove(id)
            updateItem(item.copy(status = DownloadStatus.PAUSED, speedBps = 0, error = null))
        }
        DownloadService.updateNotification(context)
    }

    fun resume(context: Context, id: Long) {
        val item = DownloadsRepo.get(id) ?: return
        if (item.status != DownloadStatus.PAUSED && item.status != DownloadStatus.FAILED) return
        reasons.remove(id)
        updateItem(item.copy(status = DownloadStatus.QUEUED, error = null, speedBps = 0))
        DownloadService.start(context)
        pump()
    }

    fun cancel(context: Context, id: Long) {
        val item = DownloadsRepo.get(id) ?: return
        reasons[id] = "cancel"
        currentCalls[id]?.cancel()
        val job = activeJobs[id]
        if (job == null || !job.isActive) {
            reasons.remove(id)
            cleanup(id, item.fileName)
        } else if (item.status == DownloadStatus.QUEUED) {
            cleanup(id, item.fileName)
        }
        DownloadService.updateNotification(context)
    }

    fun retry(context: Context, id: Long) {
        val item = DownloadsRepo.get(id) ?: return
        if (item.status != DownloadStatus.FAILED) return
        reasons.remove(id)
        deletePartials(id)
        updateItem(
            item.copy(
                status = DownloadStatus.QUEUED,
                error = null,
                bytesDownloaded = 0L,
                audioDownloaded = 0L,
                speedBps = 0L,
                completedAt = null,
                filePath = null
            )
        )
        DownloadService.start(context)
        pump()
    }

    fun deleteItem(context: Context, id: Long) {
        val item = DownloadsRepo.get(id) ?: return
        if (item.isActive) {
            cancel(context, id)
            return
        }
        item.filePath?.let { runCatching { File(it).delete() } }
        deletePartials(id)
        DownloadsRepo.delete(id)
        DownloadService.updateNotification(context)
    }

    fun deleteFileOnly(id: Long) {
        val item = DownloadsRepo.get(id) ?: return
        item.filePath?.let { runCatching { File(it).delete() } }
        deletePartials(id)
        DownloadsRepo.delete(id)
    }

    fun resumeAllPaused(context: Context) {
        val paused = JdmApp.db.getDownloads().filter {
            it.status == DownloadStatus.PAUSED || it.status == DownloadStatus.FAILED
        }
        if (paused.isEmpty()) return
        for (item in paused) {
            reasons.remove(item.id)
            if (item.status == DownloadStatus.FAILED) deletePartials(item.id)
            JdmApp.db.updateDownload(
                item.copy(
                    status = DownloadStatus.QUEUED,
                    error = null,
                    speedBps = 0,
                    bytesDownloaded = if (item.status == DownloadStatus.FAILED) 0L else item.bytesDownloaded,
                    audioDownloaded = if (item.status == DownloadStatus.FAILED) 0L else item.audioDownloaded
                )
            )
        }
        DownloadsRepo.refresh()
        DownloadService.start(context)
        pump()
    }

    private fun resumeWifiWaiting(): Boolean {
        val settings = Prefs.settings.value
        if (!settings.wifiOnly || !isWifiConnected()) return false
        val waiting = JdmApp.db.getDownloads().filter {
            it.status == DownloadStatus.PAUSED && it.error == WIFI_WAIT
        }
        if (waiting.isEmpty()) return false
        for (item in waiting) {
            JdmApp.db.updateDownload(item.copy(status = DownloadStatus.QUEUED, error = null, speedBps = 0))
        }
        DownloadsRepo.refresh()
        return true
    }

    // ---------------------------------------------------------------------
    // Scheduling
    // ---------------------------------------------------------------------

    fun pump() {
        synchronized(lock) {
            val queued = JdmApp.db.getDownloads()
                .filter { it.status == DownloadStatus.QUEUED }
                .sortedBy { it.createdAt }
            val activeCount = activeJobs.values.count { it.isActive }
            val maxParallel = Prefs.settings.value.maxParallel.coerceIn(1, 5)
            var slots = maxParallel - activeCount
            for (item in queued) {
                if (slots <= 0) break
                val existing = activeJobs[item.id]
                if (existing != null && existing.isActive) continue
                reasons.remove(item.id)
                val job = scope.launch { runJob(item.id) }
                activeJobs[item.id] = job
                slots--
            }
            DownloadService.updateNotification(appContext)
        }
    }

    fun isIdle(): Boolean {
        val hasJobs = activeJobs.values.any { it.isActive }
        if (hasJobs) return false
        return JdmApp.db.getDownloads().none { it.status == DownloadStatus.QUEUED }
    }

    private fun maybeStopService(ctx: Context) {
        val hasJobs = activeJobs.values.any { it.isActive }
        if (hasJobs) return
        val hasQueued = JdmApp.db.getDownloads().any { it.status == DownloadStatus.QUEUED }
        if (hasQueued) return
        runCatching { ctx.stopService(android.content.Intent(ctx, DownloadService::class.java)) }
    }

    private suspend fun runJob(id: Long) {
        try {
            execute(id)
        } catch (t: Throwable) {
            val item = JdmApp.db.getDownload(id)
            if (item != null && item.status != DownloadStatus.COMPLETED && item.status != DownloadStatus.CANCELED) {
                updateItem(item.copy(status = DownloadStatus.FAILED, error = friendlyError(t), speedBps = 0))
            }
        } finally {
            activeJobs.remove(id)
            currentCalls.remove(id)
            reasons.remove(id)
            DownloadService.updateNotification(appContext)
            val ctx = appContext
            if (ctx != null) {
                pump()
                maybeStopService(ctx)
            }
        }
    }

    private suspend fun execute(id: Long) {
        val item = JdmApp.db.getDownload(id) ?: return
        if (item.status != DownloadStatus.QUEUED && item.status != DownloadStatus.DOWNLOADING) return
        val settings = Prefs.settings.value
        if (settings.wifiOnly && !isWifiConnected()) {
            updateItem(item.copy(status = DownloadStatus.PAUSED, error = WIFI_WAIT, speedBps = 0))
            return
        }
        if (item.needsMerge && !item.audioUrl.isNullOrBlank()) {
            executeMerge(item)
        } else {
            executeSingle(item)
        }
    }

    private suspend fun executeSingle(item: DownloadItem) {
        val dir = downloadDir()
        val partFile = File(dir, ".${item.id}.part")
        val finalFile = File(dir, item.fileName)
        val maxRetries = Prefs.settings.value.maxRetries.coerceIn(0, 10)
        var attempt = 0
        while (true) {
            try {
                checkReason(item.id)
                var current = JdmApp.db.getDownload(item.id) ?: return
                if (current.status == DownloadStatus.COMPLETED) return
                current = current.copy(status = DownloadStatus.DOWNLOADING, error = null, filePath = null)
                updateItem(current)
                val existing = if (partFile.exists()) partFile.length() else 0L
                val result = transfer(
                    id = item.id,
                    url = current.url,
                    headersJson = current.headersJson,
                    partFile = partFile,
                    existingBytes = existing,
                    totalHint = current.totalBytes
                ) { done, total, speed ->
                    val live = JdmApp.db.getDownload(item.id) ?: return@transfer
                    if (live.status != DownloadStatus.DOWNLOADING && live.status != DownloadStatus.QUEUED) return@transfer
                    updateItem(
                        live.copy(
                            bytesDownloaded = done,
                            totalBytes = if (total > 0) total else live.totalBytes,
                            speedBps = speed
                        )
                    )
                }
                checkReason(item.id)
                if (finalFile.exists()) finalFile.delete()
                if (!partFile.renameTo(finalFile)) {
                    partFile.copyTo(finalFile, overwrite = true)
                    partFile.delete()
                }
                val live = JdmApp.db.getDownload(item.id) ?: return
                updateItem(
                    live.copy(
                        status = DownloadStatus.COMPLETED,
                        filePath = finalFile.absolutePath,
                        completedAt = System.currentTimeMillis(),
                        bytesDownloaded = result.first,
                        totalBytes = if (result.second > 0) result.second else result.first,
                        speedBps = 0L,
                        error = null
                    )
                )
                return
            } catch (p: PauseSignal) {
                pauseCurrent(item.id)
                return
            } catch (c: CancelSignal) {
                cleanup(item.id, item.fileName)
                return
            } catch (t: Throwable) {
                if (reasons[item.id] == "pause") {
                    pauseCurrent(item.id)
                    return
                }
                if (reasons[item.id] == "cancel") {
                    cleanup(item.id, item.fileName)
                    return
                }
                attempt++
                if (attempt > maxRetries || t is FatalDownloadException) {
                    val live = JdmApp.db.getDownload(item.id) ?: return
                    if (live.status != DownloadStatus.PAUSED && live.status != DownloadStatus.CANCELED) {
                        updateItem(live.copy(status = DownloadStatus.FAILED, error = friendlyError(t), speedBps = 0))
                    }
                    return
                }
                delay(1200L * attempt)
            }
        }
    }

    private suspend fun executeMerge(item: DownloadItem) {
        val dir = downloadDir()
        val videoPart = File(dir, ".${item.id}.video.part")
        val audioPart = File(dir, ".${item.id}.audio.part")
        val tmpOut = File(dir, ".${item.id}.merged.mp4")
        val finalFile = File(dir, item.fileName)
        val audioUrl = item.audioUrl ?: run {
            updateItem(item.copy(status = DownloadStatus.FAILED, error = "Missing audio track link"))
            return
        }
        val maxRetries = Prefs.settings.value.maxRetries.coerceIn(0, 10)
        var attempt = 0
        while (true) {
            var merging = false
            try {
                checkReason(item.id)
                var current = JdmApp.db.getDownload(item.id) ?: return
                current = current.copy(status = DownloadStatus.DOWNLOADING, error = null, filePath = null)
                updateItem(current)

                val existingVideo = if (videoPart.exists()) videoPart.length() else 0L
                val videoResult = transfer(
                    id = item.id,
                    url = current.url,
                    headersJson = current.headersJson,
                    partFile = videoPart,
                    existingBytes = existingVideo,
                    totalHint = current.totalBytes
                ) { done, total, speed ->
                    val live = JdmApp.db.getDownload(item.id) ?: return@transfer
                    if (live.status != DownloadStatus.DOWNLOADING && live.status != DownloadStatus.QUEUED) return@transfer
                    updateItem(
                        live.copy(
                            bytesDownloaded = done,
                            totalBytes = if (total > 0) total else live.totalBytes,
                            speedBps = speed
                        )
                    )
                }
                checkReason(item.id)
                var mid = JdmApp.db.getDownload(item.id) ?: return
                mid = mid.copy(
                    bytesDownloaded = videoResult.first,
                    totalBytes = if (videoResult.second > 0) videoResult.second else mid.totalBytes
                )
                updateItem(mid)

                val existingAudio = if (audioPart.exists()) audioPart.length() else 0L
                val audioResult = transfer(
                    id = item.id,
                    url = audioUrl,
                    headersJson = current.audioHeadersJson,
                    partFile = audioPart,
                    existingBytes = existingAudio,
                    totalHint = current.audioTotal
                ) { done, total, speed ->
                    val live = JdmApp.db.getDownload(item.id) ?: return@transfer
                    if (live.status != DownloadStatus.DOWNLOADING && live.status != DownloadStatus.QUEUED) return@transfer
                    updateItem(
                        live.copy(
                            audioDownloaded = done,
                            audioTotal = if (total > 0) total else live.audioTotal,
                            speedBps = speed
                        )
                    )
                }
                checkReason(item.id)
                mid = JdmApp.db.getDownload(item.id) ?: return
                mid = mid.copy(
                    audioDownloaded = audioResult.first,
                    audioTotal = if (audioResult.second > 0) audioResult.second else mid.audioTotal,
                    status = DownloadStatus.MERGING,
                    speedBps = 0L
                )
                updateItem(mid)

                merging = true
                val merged = Mp4Merger.mux(videoPart, audioPart, tmpOut)
                if (!merged) throw FatalDownloadException("Could not merge video and audio tracks")
                if (finalFile.exists()) finalFile.delete()
                if (!tmpOut.renameTo(finalFile)) {
                    tmpOut.copyTo(finalFile, overwrite = true)
                    tmpOut.delete()
                }
                videoPart.delete()
                audioPart.delete()

                val live = JdmApp.db.getDownload(item.id) ?: return
                updateItem(
                    live.copy(
                        status = DownloadStatus.COMPLETED,
                        filePath = finalFile.absolutePath,
                        completedAt = System.currentTimeMillis(),
                        bytesDownloaded = mid.totalBytes,
                        audioDownloaded = mid.audioTotal,
                        speedBps = 0L,
                        error = null
                    )
                )
                return
            } catch (p: PauseSignal) {
                pauseCurrent(item.id)
                return
            } catch (c: CancelSignal) {
                cleanup(item.id, item.fileName)
                return
            } catch (t: Throwable) {
                if (reasons[item.id] == "pause") {
                    pauseCurrent(item.id)
                    return
                }
                if (reasons[item.id] == "cancel") {
                    cleanup(item.id, item.fileName)
                    return
                }
                attempt++
                if (merging || attempt > maxRetries || t is FatalDownloadException) {
                    val live = JdmApp.db.getDownload(item.id) ?: return
                    updateItem(
                        live.copy(
                            status = DownloadStatus.FAILED,
                            error = friendlyError(t),
                            speedBps = 0L
                        )
                    )
                    return
                }
                delay(1200L * attempt)
            }
        }
    }

    private fun pauseCurrent(id: Long) {
        val live = JdmApp.db.getDownload(id) ?: return
        if (live.status == DownloadStatus.COMPLETED) return
        updateItem(live.copy(status = DownloadStatus.PAUSED, speedBps = 0L, error = null))
    }

    // ---------------------------------------------------------------------
    // Transfer
    // ---------------------------------------------------------------------

    private fun transfer(
        id: Long,
        url: String,
        headersJson: String?,
        partFile: File,
        existingBytes: Long,
        totalHint: Long,
        onProgress: (Long, Long, Long) -> Unit
    ): Pair<Long, Long> {
        val builder = Request.Builder().url(url).header("User-Agent", DEFAULT_UA)
        applyHeaders(builder, headersJson)
        if (existingBytes > 0L) {
            builder.header("Range", "bytes=$existingBytes-")
        }
        val call = client.newCall(builder.build())
        currentCalls[id] = call
        try {
            val response = try {
                call.execute()
            } catch (e: IOException) {
                throw mapSignal(id, e)
            }
            response.use { r ->
                if (r.code == 416 && existingBytes > 0L) {
                    return Pair(existingBytes, maxOf(existingBytes, totalHint))
                }
                if (!r.isSuccessful) {
                    val code = r.code
                    val message = "Server returned HTTP $code"
                    if (code == 400 || code == 401 || code == 403 || code == 404 || code == 410 || code == 451) {
                        throw FatalDownloadException(message)
                    }
                    throw IOException(message)
                }
                val append = r.code == 206 && existingBytes > 0L
                val body = r.body ?: throw IOException("Empty response")
                val rangeTotal = parseTotalFromContentRange(r.header("Content-Range"))
                val contentLength = body.contentLength()
                val startBytes = if (append) existingBytes else 0L
                val total = when {
                    rangeTotal > 0L -> rangeTotal
                    contentLength > 0L -> startBytes + contentLength
                    totalHint > 0L -> totalHint
                    else -> 0L
                }

                var downloaded = startBytes
                var windowStart = System.nanoTime()
                var windowBytes = 0L
                var lastUpdate = 0L
                var speed = 0L

                RandomAccessFile(partFile, "rw").use { raf ->
                    if (append) raf.seek(existingBytes) else raf.setLength(0)
                    body.byteStream().use { input ->
                        val buffer = ByteArray(64 * 1024)
                        while (true) {
                            val reason = reasons[id]
                            if (reason != null) {
                                throw if (reason == "cancel") CancelSignal() else PauseSignal()
                            }
                            val read = try {
                                input.read(buffer)
                            } catch (e: IOException) {
                                throw mapSignal(id, e)
                            }
                            if (read < 0) break
                            raf.write(buffer, 0, read)
                            downloaded += read
                            windowBytes += read

                            val now = System.nanoTime()
                            val elapsed = (now - windowStart) / 1_000_000_000.0
                            if (now - lastUpdate >= 350_000_000L) {
                                if (elapsed > 0.25) {
                                    speed = (windowBytes / elapsed).toLong()
                                }
                                onProgress(downloaded, total, speed)
                                lastUpdate = now
                                val limitKbps = Prefs.settings.value.speedLimitKbps
                                if (limitKbps > 0 && elapsed > 0.2) {
                                    val allowedBytes = limitKbps * 1024.0 * elapsed
                                    if (windowBytes > allowedBytes) {
                                        val sleepMs = (((windowBytes - allowedBytes) / (limitKbps * 1024.0)) * 1000.0)
                                            .toLong().coerceIn(1L, 1500L)
                                        try {
                                            Thread.sleep(sleepMs)
                                        } catch (_: InterruptedException) {
                                        }
                                    }
                                    windowStart = System.nanoTime()
                                    windowBytes = 0L
                                }
                            }
                        }
                    }
                }
                onProgress(downloaded, total, speed)
                return Pair(downloaded, total)
            }
        } finally {
            currentCalls.remove(id)
        }
    }

    private fun applyHeaders(builder: Request.Builder, headersJson: String?) {
        if (headersJson.isNullOrBlank()) return
        try {
            val obj = JSONObject(headersJson)
            val keys = obj.keys()
            while (keys.hasNext()) {
                val key = keys.next()
                val lower = key.lowercase()
                if (lower == "range" || lower == "content-length" || lower == "host" || lower == "connection") continue
                val value = obj.optString(key, "")
                if (value.isNotBlank()) builder.header(key, value)
            }
        } catch (_: Throwable) {
        }
    }

    private fun parseTotalFromContentRange(header: String?): Long {
        if (header.isNullOrBlank()) return -1L
        val slash = header.lastIndexOf('/')
        if (slash < 0 || slash == header.length - 1) return -1L
        return header.substring(slash + 1).trim().toLongOrNull() ?: -1L
    }

    private fun mapSignal(id: Long, e: IOException): Throwable {
        return when (reasons[id]) {
            "pause" -> PauseSignal()
            "cancel" -> CancelSignal()
            else -> e
        }
    }

    private fun checkReason(id: Long) {
        val reason = reasons[id] ?: return
        if (reason == "cancel") throw CancelSignal()
        throw PauseSignal()
    }

    // ---------------------------------------------------------------------
    // Helpers
    // ---------------------------------------------------------------------

    private fun updateItem(item: DownloadItem) {
        JdmApp.db.updateDownload(item)
        DownloadsRepo.refresh()
        DownloadService.updateNotification(appContext)
    }

    private fun deletePartials(id: Long) {
        val dir = downloadDir()
        runCatching { File(dir, ".$id.part").delete() }
        runCatching { File(dir, ".$id.video.part").delete() }
        runCatching { File(dir, ".$id.audio.part").delete() }
        runCatching { File(dir, ".$id.merged.mp4").delete() }
    }

    private fun cleanup(id: Long, fileName: String?) {
        deletePartials(id)
        runCatching { JdmApp.db.deleteDownload(id) }
        DownloadsRepo.refresh()
    }

    private fun friendlyError(t: Throwable): String {
        val raw = t.message ?: "Download failed"
        return when {
            raw.contains("HTTP 403") -> "Link expired or access denied (HTTP 403). Analyse the link again."
            raw.contains("HTTP 404") -> "File not found on the server (HTTP 404)."
            raw.contains("HTTP 410") -> "Link is no longer available (HTTP 410)."
            raw.contains("HTTP 401") -> "Access denied (HTTP 401)."
            raw.contains("Unable to resolve host") || raw.contains("UnknownHost") -> "No internet connection."
            raw.contains("timeout", true) -> "Connection timed out. Check your network and retry."
            raw.contains("Could not merge") -> "Could not merge video and audio. Try another quality."
            else -> raw.take(200)
        }
    }
}
