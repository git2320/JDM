package com.git2320.JDM.ui.screens

import android.annotation.SuppressLint
import android.graphics.Bitmap
import android.net.Uri
import android.os.Handler
import android.os.Looper
import android.view.ViewGroup
import android.webkit.WebChromeClient
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.ArrowForward
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import com.git2320.JDM.data.BookmarksRepo
import com.git2320.JDM.data.HistoryRepo
import com.git2320.JDM.data.Prefs
import com.git2320.JDM.util.browserUrlOrSearch
import com.git2320.JDM.util.extensionFromUrl
import com.git2320.JDM.util.mediaTypeForExtension
import java.io.ByteArrayInputStream

private const val MOBILE_UA =
    "Mozilla/5.0 (Linux; Android 14; Pixel 8) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/126.0.0.0 Mobile Safari/537.36"

private const val DESKTOP_UA =
    "Mozilla/5.0 (X11; Linux x86_64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/126.0.0.0 Safari/537.36"

private val AD_HOSTS = listOf(
    "doubleclick.net",
    "googlesyndication.com",
    "googleadservices.com",
    "adservice.google.com",
    "ads.yahoo.com",
    "amazon-adsystem.com",
    "adnxs.com",
    "taboola.com",
    "outbrain.com",
    "popads.net",
    "propellerads.com",
    "onclickads.net",
    "facebook.com/tr",
    "scorecardresearch.com",
    "quantserve.com"
)

private fun isAdHost(host: String): Boolean {
    if (host.isBlank()) return false
    val lower = host.lowercase()
    return AD_HOSTS.any { lower == it || lower.endsWith(".$it") }
}

@OptIn(ExperimentalMaterial3Api::class)
@SuppressLint("SetJavaScriptEnabled")
@Composable
fun BrowserScreen(onSendToHome: (String) -> Unit) {
    val context = LocalContext.current
    val settings by Prefs.settings.collectAsState()

    var webView by remember { mutableStateOf<WebView?>(null) }
    var address by remember { mutableStateOf(settings.homepage) }
    var currentUrl by remember { mutableStateOf(settings.homepage) }
    var pageTitle by remember { mutableStateOf("") }
    var progress by remember { mutableIntStateOf(0) }
    var canGoBack by remember { mutableStateOf(false) }
    var canGoForward by remember { mutableStateOf(false) }
    var detectedMedia by remember { mutableStateOf<String?>(null) }
    var menuOpen by remember { mutableStateOf(false) }
    var showBookmarks by remember { mutableStateOf(false) }
    var showHistory by remember { mutableStateOf(false) }

    val mainHandler = remember { Handler(Looper.getMainLooper()) }

    fun loadUrl(raw: String) {
        val target = browserUrlOrSearch(raw)
        address = target
        webView?.loadUrl(target)
    }

    fun loadPage(target: String) {
        address = target
        webView?.loadUrl(target)
        showBookmarks = false
        showHistory = false
    }

    DisposableEffect(Unit) {
        onDispose {
            val view = webView
            runCatching {
                view?.stopLoading()
                view?.destroy()
            }
        }
    }

    BackHandler(enabled = canGoBack) {
        webView?.goBack()
    }

    Column(modifier = Modifier.fillMaxSize()) {
        Surface(color = MaterialTheme.colorScheme.surface) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 6.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = { webView?.goBack() },
                    enabled = canGoBack
                ) {
                    Icon(Icons.Default.ArrowBack, contentDescription = "Back")
                }
                Surface(
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(22.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant
                ) {
                    BasicTextField(
                        value = address,
                        onValueChange = { address = it },
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        singleLine = true,
                        textStyle = TextStyle(
                            color = MaterialTheme.colorScheme.onSurface,
                            fontSize = 14.sp
                        ),
                        cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Go),
                        keyboardActions = KeyboardActions(onGo = { loadUrl(address) })
                    )
                }
                IconButton(onClick = { webView?.reload() }) {
                    Icon(Icons.Default.Refresh, contentDescription = "Reload")
                }
                Box {
                    IconButton(onClick = { menuOpen = true }) {
                        Icon(Icons.Default.MoreVert, contentDescription = "Menu")
                    }
                    DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
                        DropdownMenuItem(
                            text = { Text("Home page") },
                            onClick = {
                                menuOpen = false
                                loadUrl(settings.homepage)
                            }
                        )
                        DropdownMenuItem(
                            text = { Text(if (settings.browserJs) "Disable JavaScript" else "Enable JavaScript") },
                            onClick = {
                                val next = !settings.browserJs
                                Prefs.update { it.copy(browserJs = next) }
                                webView?.settings?.javaScriptEnabled = next
                                menuOpen = false
                            }
                        )
                        DropdownMenuItem(
                            text = { Text(if (settings.desktopMode) "Mobile site" else "Desktop site") },
                            onClick = {
                                val next = !settings.desktopMode
                                Prefs.update { it.copy(desktopMode = next) }
                                webView?.settings?.userAgentString = if (next) DESKTOP_UA else MOBILE_UA
                                webView?.reload()
                                menuOpen = false
                            }
                        )
                        DropdownMenuItem(
                            text = { Text(if (settings.adblock) "Disable ad-block" else "Enable ad-block") },
                            onClick = {
                                Prefs.update { it.copy(adblock = !settings.adblock) }
                                menuOpen = false
                            }
                        )
                        DropdownMenuItem(
                            text = { Text("Add bookmark") },
                            onClick = {
                                menuOpen = false
                                if (currentUrl.startsWith("http")) {
                                    val title = pageTitle.ifBlank { currentUrl }
                                    BookmarksRepo.add(title, currentUrl)
                                    Toast.makeText(context, "Bookmark saved", Toast.LENGTH_SHORT).show()
                                }
                            }
                        )
                        DropdownMenuItem(
                            text = { Text("Bookmarks") },
                            onClick = {
                                menuOpen = false
                                showBookmarks = true
                            }
                        )
                        DropdownMenuItem(
                            text = { Text("History") },
                            onClick = {
                                menuOpen = false
                                showHistory = true
                            }
                        )
                        DropdownMenuItem(
                            text = { Text("Download this page") },
                            enabled = currentUrl.startsWith("http"),
                            onClick = {
                                menuOpen = false
                                onSendToHome(currentUrl)
                            }
                        )
                    }
                }
            }
        }

        if (progress in 1..99) {
            LinearProgressIndicator(
                progress = { progress / 100f },
                modifier = Modifier.fillMaxWidth()
            )
        } else {
            Box(Modifier.fillMaxWidth().padding(top = 1.dp))
        }

        val media = detectedMedia
        if (!media.isNullOrBlank()) {
            Surface(
                color = MaterialTheme.colorScheme.secondaryContainer,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        Icons.Default.Download,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSecondaryContainer
                    )
                    Text(
                        text = "Media link detected",
                        modifier = Modifier.weight(1f),
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSecondaryContainer
                    )
                    TextButton(onClick = {
                        val link = detectedMedia
                        detectedMedia = null
                        if (!link.isNullOrBlank()) onSendToHome(link)
                    }) { Text("Download") }
                    IconButton(onClick = { detectedMedia = null }, modifier = Modifier.size(32.dp)) {
                        Icon(
                            Icons.Default.Close,
                            contentDescription = "Dismiss",
                            tint = MaterialTheme.colorScheme.onSecondaryContainer
                        )
                    }
                }
            }
        }

        AndroidView(
            modifier = Modifier.fillMaxSize(),
            factory = { ctx ->
                WebView(ctx).apply {
                    layoutParams = ViewGroup.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        ViewGroup.LayoutParams.MATCH_PARENT
                    )
                    settings.javaScriptEnabled = Prefs.settings.value.browserJs
                    settings.domStorageEnabled = true
                    settings.databaseEnabled = true
                    settings.loadsImagesAutomatically = true
                    settings.useWideViewPort = true
                    settings.loadWithOverviewMode = true
                    settings.setSupportZoom(true)
                    settings.builtInZoomControls = true
                    settings.displayZoomControls = false
                    settings.mediaPlaybackRequiresUserGesture = false
                    settings.mixedContentMode = WebSettings.MIXED_CONTENT_COMPATIBILITY_MODE
                    settings.userAgentString = if (Prefs.settings.value.desktopMode) DESKTOP_UA else MOBILE_UA

                    webViewClient = object : WebViewClient() {
                        override fun shouldInterceptRequest(
                            view: WebView?,
                            request: WebResourceRequest?
                        ): WebResourceResponse? {
                            val url = request?.url?.toString() ?: return null
                            if (Prefs.settings.value.adblock) {
                                val host = runCatching { Uri.parse(url).host.orEmpty() }.getOrDefault("")
                                if (isAdHost(host)) {
                                    return WebResourceResponse(
                                        "text/plain",
                                        "utf-8",
                                        ByteArrayInputStream(ByteArray(0))
                                    )
                                }
                            }
                            if (!request.isForMainFrame && url.startsWith("http")) {
                                val ext = extensionFromUrl(url)
                                val type = mediaTypeForExtension(ext)
                                if ((type == "video" || type == "audio") && ext != "ts") {
                                    mainHandler.post {
                                        if (detectedMedia == null) detectedMedia = url
                                    }
                                }
                            }
                            return null
                        }

                        override fun onPageStarted(view: WebView?, url: String?, favicon: Bitmap?) {
                            super.onPageStarted(view, url, favicon)
                            if (url != null) currentUrl = url
                            progress = 1
                        }

                        override fun onPageFinished(view: WebView?, url: String?) {
                            super.onPageFinished(view, url)
                            progress = 0
                            if (url != null && url.startsWith("http")) {
                                currentUrl = url
                                address = url
                                pageTitle = view?.title.orEmpty()
                                val latest = HistoryRepo.items.value.firstOrNull()?.url
                                if (latest != url) {
                                    HistoryRepo.add(pageTitle.ifBlank { url }, url)
                                }
                            }
                            canGoBack = view?.canGoBack() == true
                            canGoForward = view?.canGoForward() == true
                        }
                    }

                    webChromeClient = object : WebChromeClient() {
                        override fun onProgressChanged(view: WebView?, newProgress: Int) {
                            progress = newProgress
                            if (newProgress == 100) progress = 0
                        }

                        override fun onReceivedTitle(view: WebView?, title: String?) {
                            if (!title.isNullOrBlank()) pageTitle = title
                        }
                    }

                    loadUrl(Prefs.settings.value.homepage)
                    webView = this
                }
            }
        )
    }

    if (showBookmarks) {
        val bookmarks by BookmarksRepo.items.collectAsState()
        AlertDialog(
            onDismissRequest = { showBookmarks = false },
            title = { Text("Bookmarks") },
            text = {
                if (bookmarks.isEmpty()) {
                    Text("No bookmarks yet. Open a page and use Add bookmark.")
                } else {
                    LazyColumn(modifier = Modifier.heightIn(max = 360.dp)) {
                        items(bookmarks, key = { it.id }) { bookmark ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(
                                    modifier = Modifier
                                        .weight(1f)
                                        .clickable { loadPage(bookmark.url) }
                                        .padding(vertical = 8.dp)
                                ) {
                                    Text(
                                        bookmark.title,
                                        fontWeight = FontWeight.SemiBold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        bookmark.url,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                IconButton(onClick = { BookmarksRepo.remove(bookmark.id) }) {
                                    Icon(Icons.Default.Delete, contentDescription = "Delete bookmark")
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showBookmarks = false }) { Text("Close") }
            }
        )
    }

    if (showHistory) {
        val history by HistoryRepo.items.collectAsState()
        AlertDialog(
            onDismissRequest = { showHistory = false },
            title = { Text("History") },
            text = {
                if (history.isEmpty()) {
                    Text("No browsing history yet.")
                } else {
                    LazyColumn(modifier = Modifier.heightIn(max = 360.dp)) {
                        items(history, key = { it.id }) { entry ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(
                                    modifier = Modifier
                                        .weight(1f)
                                        .clickable { loadPage(entry.url) }
                                        .padding(vertical = 8.dp)
                                ) {
                                    Text(
                                        entry.title,
                                        fontWeight = FontWeight.SemiBold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        entry.url,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                IconButton(onClick = { HistoryRepo.remove(entry.id) }) {
                                    Icon(Icons.Default.Delete, contentDescription = "Delete history entry")
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                Row {
                    if (history.isNotEmpty()) {
                        TextButton(onClick = { HistoryRepo.clear() }) { Text("Clear all") }
                    }
                    TextButton(onClick = { showHistory = false }) { Text("Close") }
                }
            }
        )
    }
}
