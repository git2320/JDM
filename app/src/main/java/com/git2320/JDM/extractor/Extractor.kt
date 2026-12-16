package com.git2320.JDM.extractor

import com.chaquo.python.Python
import com.chaquo.python.android.AndroidPlatform
import com.git2320.JDM.JdmApp
import com.git2320.JDM.data.VideoFormatOption
import com.git2320.JDM.data.VideoInfo
import com.git2320.JDM.util.extensionFromUrl
import com.git2320.JDM.util.isDirectMediaUrl
import com.git2320.JDM.util.mediaTypeForExtension
import com.git2320.JDM.util.normalizeInput
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONArray
import org.json.JSONObject
import java.util.concurrent.TimeUnit

object Extractor {

    private const val USER_AGENT =
        "Mozilla/5.0 (Linux; Android 14; Pixel 8) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/126.0.0.0 Mobile Safari/537.36"

    private val client: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(20, TimeUnit.SECONDS)
            .readTimeout(25, TimeUnit.SECONDS)
            .followRedirects(true)
            .build()
    }

    @Volatile
    private var pythonReady = false

    @Synchronized
    private fun ensurePython() {
        if (!pythonReady) {
            if (!Python.isStarted()) {
                Python.start(AndroidPlatform(JdmApp.instance))
            }
            pythonReady = true
        }
    }

    suspend fun analyze(rawInput: String): Result<VideoInfo> = withContext(Dispatchers.IO) {
        val url = try {
            normalizeInput(rawInput)
        } catch (t: Throwable) {
            return@withContext Result.failure(IllegalArgumentException(t.message ?: "Paste a valid link"))
        }
        try {
            ensurePython()
            val module = Python.getInstance().getModule("jdm_extractor")
            val json = module.callAttr("analyze_safe", url).toString()
            val root = JSONObject(json)
            if (root.optBoolean("ok", false)) {
                val options = ArrayList<VideoFormatOption>()
                val array = root.optJSONArray("options") ?: JSONArray()
                for (i in 0 until array.length()) {
                    val o = array.getJSONObject(i)
                    val option = VideoFormatOption(
                        id = o.optString("id"),
                        label = o.optString("label", "Video"),
                        detail = o.optString("detail", ""),
                        ext = o.optString("ext", "mp4").ifBlank { "mp4" },
                        height = o.optInt("height", 0),
                        filesize = o.optLong("filesize", 0L),
                        url = o.optString("url"),
                        headersJson = o.optString("headersJson", "{}"),
                        audioUrl = if (o.isNull("audioUrl")) null else o.optString("audioUrl").ifBlank { null },
                        audioHeadersJson = if (o.isNull("audioHeadersJson")) null else o.optString("audioHeadersJson"),
                        audioFilesize = o.optLong("audioFilesize", 0L),
                        mediaType = o.optString("mediaType", "video"),
                        needsMerge = o.optBoolean("needsMerge", false)
                    )
                    if (option.url.isNotBlank()) options.add(option)
                }
                if (options.isNotEmpty()) {
                    val info = VideoInfo(
                        title = root.optString("title", "Untitled video").ifBlank { "Untitled video" },
                        uploader = root.optString("uploader", ""),
                        duration = root.optLong("duration", 0L),
                        thumbnail = root.optString("thumbnail", ""),
                        webpageUrl = root.optString("webpageUrl", url).ifBlank { url },
                        source = root.optString("source", "Web").ifBlank { "Web" },
                        options = options
                    )
                    return@withContext Result.success(info)
                }
                return@withContext fallbackDirect(url, root.optString("error", ""))
            }
            return@withContext fallbackDirect(url, root.optString("error", ""))
        } catch (t: Throwable) {
            return@withContext fallbackDirect(url, t.message ?: "")
        }
    }

    private fun fallbackDirect(url: String, engineError: String): Result<VideoInfo> {
        val extFromUrl = extensionFromUrl(url)
        var contentType = ""
        var contentLength = -1L
        var finalUrl = url
        val head = runCatching {
            val request = Request.Builder()
                .url(url)
                .head()
                .header("User-Agent", USER_AGENT)
                .build()
            client.newCall(request).execute().use { response ->
                contentType = response.header("Content-Type") ?: ""
                contentLength = response.body?.contentLength() ?: -1L
                finalUrl = response.request.url.toString()
                response.code
            }
        }.getOrDefault(0)

        val looksMedia = contentType.startsWith("video/", true) ||
            contentType.startsWith("audio/", true) ||
            isDirectMediaUrl(finalUrl) ||
            isDirectMediaUrl(url)

        if (!looksMedia) {
            val cleaned = cleanEngineError(engineError)
            return Result.failure(IllegalStateException(cleaned))
        }

        val ext = extFromUrl.ifBlank {
            when {
                contentType.contains("webm") -> "webm"
                contentType.contains("audio/mpeg") -> "mp3"
                contentType.contains("audio/") -> "m4a"
                contentType.contains("quicktime") -> "mov"
                contentType.contains("matroska") -> "mkv"
                else -> "mp4"
            }
        }
        val type = mediaTypeForExtension(ext).let { if (it == "audio") "audio" else "video" }
        val title = finalUrl.substringBefore('?').substringAfterLast('/').ifBlank { "Direct download" }
        if (head == 0) {
            // HEAD failed; still allow the download to be attempted directly.
            contentLength = -1L
        }
        val option = VideoFormatOption(
            id = "direct",
            label = if (type == "audio") "Audio" else "Original",
            detail = ext.uppercase() + " • Direct link",
            ext = ext,
            height = 0,
            filesize = if (contentLength > 0) contentLength else 0L,
            url = finalUrl,
            headersJson = JSONObject().put("User-Agent", USER_AGENT).toString(),
            audioUrl = null,
            audioHeadersJson = null,
            audioFilesize = 0L,
            mediaType = type,
            needsMerge = false
        )
        return Result.success(
            VideoInfo(
                title = title,
                uploader = "",
                duration = 0L,
                thumbnail = "",
                webpageUrl = finalUrl,
                source = "Direct link",
                options = listOf(option)
            )
        )
    }

    private fun cleanEngineError(raw: String): String {
        val message = raw
            .replace("ERROR: ", "")
            .substringBefore("\n")
            .trim()
        if (message.isEmpty()) return "Could not analyse this link. Try another link or a direct media URL."
        if (message.contains("Unsupported URL", true)) {
            return "This link is not supported. Try a direct media link or share the page again."
        }
        if (message.contains("Sign in", true) || message.contains("login", true) || message.contains("cookie", true)) {
            return "This content needs a signed-in session and cannot be fetched."
        }
        return message.take(280)
    }
}
