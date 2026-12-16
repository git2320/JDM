package com.git2320.JDM.ui.screens

import android.annotation.SuppressLint
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Intent
import android.graphics.Bitmap
import android.net.Uri
import android.os.Handler
import android.os.Looper
import android.view.ViewGroup
import android.webkit.WebChromeClient
import android.webkit.WebResourceError
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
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
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.HelpOutline
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.OpenInBrowser
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.WifiOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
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
import com.git2320.JDM.ui.components.CircleIconButton
import com.git2320.JDM.ui.components.HowToDownloadSheet
import com.git2320.JDM.ui.components.JdmCard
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

private data class MenuAction(
    val label: String,
    val icon: androidx.compose.ui.graphics.vector.ImageVector,
    val sectionBreak: Boolean = false
)

@SuppressLint("SetJavaScriptEnabled")
@OptIn(androidx.compose.ui.ExperimentalComposeUiApi::class)
@Composable
fun BrowserScreen(
    pendingUrl: String?,
    onPendingConsumed: () -> Unit,
    onSendToHome: (String) -> Unit,
    onOpenHistory: () -> Unit,
    onOpenBookmarks: () -> Unit,
    onOpenBrowserSettings: () -> Unit
) {
    val context = LocalContext.current
    val prefs by Prefs.settings.collectAsState()

    var webView by remember { mutableStateOf<WebView?>(null) }
    var address by remember { mutableStateOf(prefs.homepage) }
    var currentUrl by remember { mutableStateOf(prefs.homepage) }
    var pageTitle by remember { mutableStateOf("") }
    var progress by remember { mutableIntStateOf(0) }
    var canGoBack by remember { mutableStateOf(false) }
    var detectedMedia by remember { mutableStateOf<String?>(null) }
    var pageError by remember { mutableStateOf<String?>(null) }
    var menuOpen by remember { mutableStateOf(false) }
    var showTabs by remember { mutableStateOf(false) }
    var showHowTo by remember { mutableStateOf(false) }
    var editing by remember { mutableStateOf(false) }
    val focusRequester = remember { FocusRequester() }
    val keyboardController = LocalSoftwareKeyboardController.current

    val mainHandler = remember { Handler(Looper.getMainLooper()) }

    fun displayTitle(): String {
        if (editing) return address
        if (pageTitle.isNotBlank()) return pageTitle
        val host = runCatching { Uri.parse(currentUrl).host.orEmpty() }.getOrDefault("")
        return host.removePrefix("www.").ifBlank { "Browser" }
    }

    fun loadUrl(raw: String) {
        val target = browserUrlOrSearch(raw)
        address = target
        editing = false
        webView?.loadUrl(target)
    }

    fun loadPage(target: String) {
        address = target
        editing = false
        webView?.loadUrl(target)
    }

    fun newTab() {
        showTabs = false
        loadUrl(prefs.homepage)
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

    LaunchedEffect(pendingUrl, webView) {
        val link = pendingUrl
        val view = webView
        if (!link.isNullOrBlank() && view != null) {
            loadPage(link)
            onPendingConsumed()
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 12.dp)
                .padding(top = 10.dp, bottom = 4.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            // Top bar
            JdmCard(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(18.dp)) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    CircleIconButton(
                        icon = Icons.Default.Menu,
                        contentDescription = "Tabs",
                        onClick = { showTabs = true }
                    )
                    Spacer(Modifier.width(8.dp))
                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .height(46.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(
                                Brush.horizontalGradient(
                                    listOf(Color(0xFFF26A0F), Color(0xFFFA8935))
                                )
                            )
                            .padding(horizontal = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(26.dp)
                                .clip(RoundedCornerShape(7.dp))
                                .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.0f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                Icons.Default.Language,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        Spacer(Modifier.width(8.dp))
                        if (editing) {
                            BasicTextField(
                                value = address,
                                onValueChange = { address = it },
                                modifier = Modifier
                                    .weight(1f)
                                    .focusRequester(focusRequester),
                                singleLine = true,
                                textStyle = TextStyle(color = Color.White, fontSize = 15.sp),
                                cursorBrush = SolidColor(Color.White),
                                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Go),
                                keyboardActions = KeyboardActions(onGo = { loadUrl(address) })
                            )
                            LaunchedEffect(Unit) {
                                runCatching { focusRequester.requestFocus() }
                                keyboardController?.show()
                            }
                        } else {
                            Text(
                                text = displayTitle(),
                                modifier = Modifier
                                    .weight(1f)
                                    .clickable {
                                        address = currentUrl
                                        editing = true
                                    },
                                color = Color.White,
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Medium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        IconButton(
                            onClick = { webView?.reload() },
                            modifier = Modifier.size(32.dp)
                        ) {
                            Icon(
                                Icons.Default.Refresh,
                                contentDescription = "Reload",
                                tint = Color.White,
                                modifier = Modifier.size(21.dp)
                            )
                        }
                    }
                    Spacer(Modifier.width(8.dp))
                    Box {
                        IconButton(
                            onClick = { menuOpen = true },
                            modifier = Modifier.size(44.dp)
                        ) {
                            Icon(
                                Icons.Default.Tune,
                                contentDescription = "Menu",
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(26.dp)
                            )
                        }
                        DropdownMenu(
                            expanded = menuOpen,
                            onDismissRequest = { menuOpen = false }
                        ) {
                            val items = listOf(
                                MenuAction("Share Page Link", Icons.Default.Share),
                                MenuAction("Copy Page Link", Icons.Default.ContentCopy),
                                MenuAction("Set As Homepage", Icons.Default.Home, sectionBreak = true),
                                MenuAction("Open In Browser", Icons.Default.OpenInBrowser),
                                MenuAction("New Download", Icons.Default.Download),
                                MenuAction("Open Bookmarks", Icons.Default.Bookmark, sectionBreak = true),
                                MenuAction("Open Web History", Icons.Default.History),
                                MenuAction("Browser Settings", Icons.Default.Settings),
                                MenuAction("How To Download", Icons.Default.HelpOutline, sectionBreak = true),
                                MenuAction("Send Feedback", Icons.Default.Email)
                            )
                            items.forEach { item ->
                                if (item.sectionBreak) {
                                    HorizontalDivider(
                                        modifier = Modifier.padding(vertical = 4.dp),
                                        color = MaterialTheme.colorScheme.outline
                                    )
                                }
                                DropdownMenuItem(
                                    text = { Text(item.label, fontSize = 15.sp) },
                                    leadingIcon = {
                                        Icon(
                                            item.icon,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(19.dp)
                                        )
                                    },
                                    onClick = {
                                        menuOpen = false
                                        when (item.label) {
                                            "Share Page Link" -> {
                                                runCatching {
                                                    val intent = Intent(Intent.ACTION_SEND).apply {
                                                        type = "text/plain"
                                                        putExtra(Intent.EXTRA_TEXT, currentUrl)
                                                    }
                                                    context.startActivity(Intent.createChooser(intent, "Share Page Link"))
                                                }
                                            }
                                            "Copy Page Link" -> {
                                                runCatching {
                                                    val clipboard = context.getSystemService(ClipboardManager::class.java)
                                                    clipboard?.setPrimaryClip(ClipData.newPlainText("url", currentUrl))
                                                    Toast.makeText(context, "Link copied", Toast.LENGTH_SHORT).show()
                                                }
                                            }
                                            "Set As Homepage" -> {
                                                if (currentUrl.startsWith("http")) {
                                                    Prefs.update { it.copy(homepage = currentUrl) }
                                                    Toast.makeText(context, "Homepage updated", Toast.LENGTH_SHORT).show()
                                                }
                                            }
                                            "Open In Browser" -> {
                                                runCatching {
                                                    context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(currentUrl)))
                                                }
                                            }
                                            "New Download" -> {
                                                if (currentUrl.startsWith("http")) onSendToHome(currentUrl)
                                            }
                                            "Open Bookmarks" -> onOpenBookmarks()
                                            "Open Web History" -> onOpenHistory()
                                            "Browser Settings" -> onOpenBrowserSettings()
                                            "How To Download" -> showHowTo = true
                                            "Send Feedback" -> {
                                                runCatching {
                                                    val intent = Intent(Intent.ACTION_SENDTO).apply {
                                                        data = Uri.parse("mailto:")
                                                        putExtra(Intent.EXTRA_SUBJECT, "JDM Feedback")
                                                    }
                                                    context.startActivity(intent)
                                                }.onFailure {
                                                    Toast.makeText(context, "No email app available", Toast.LENGTH_SHORT).show()
                                                }
                                            }
                                        }
                                    }
                                )
                            }
                        }
                    }
                }
            }

            if (progress in 1..99) {
                LinearProgressIndicator(
                    progress = { progress / 100f },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(4.dp)
                        .clip(RoundedCornerShape(2.dp)),
                    color = MaterialTheme.colorScheme.primary,
                    trackColor = MaterialTheme.colorScheme.primaryContainer
                )
            }

            val media = detectedMedia
            if (prefs.showGrabber && !media.isNullOrBlank()) {
                JdmCard(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(14.dp)) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            Icons.Default.Download,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(20.dp)
                        )
                        Text(
                            text = "Media link detected",
                            modifier = Modifier.weight(1f),
                            fontSize = 14.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        TextButton(onClick = {
                            val link = detectedMedia
                            detectedMedia = null
                            if (!link.isNullOrBlank()) onSendToHome(link)
                        }) { Text("Download") }
                        IconButton(
                            onClick = { detectedMedia = null },
                            modifier = Modifier.size(30.dp)
                        ) {
                            Icon(
                                Icons.Default.Close,
                                contentDescription = "Dismiss",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }

            // Web content card
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .background(MaterialTheme.colorScheme.surface)
            ) {
                AndroidView(
                    modifier = Modifier.fillMaxSize(),
                    factory = { ctx ->
                        val initialPrefs = Prefs.settings.value
                        WebView(ctx).apply {
                            layoutParams = ViewGroup.LayoutParams(
                                ViewGroup.LayoutParams.MATCH_PARENT,
                                ViewGroup.LayoutParams.MATCH_PARENT
                            )
                            setBackgroundColor(android.graphics.Color.WHITE)
                            settings.javaScriptEnabled = initialPrefs.browserJs
                            settings.domStorageEnabled = true
                            settings.databaseEnabled = true
                            settings.loadsImagesAutomatically = initialPrefs.browserImages
                            settings.useWideViewPort = true
                            settings.loadWithOverviewMode = true
                            settings.setSupportZoom(true)
                            settings.builtInZoomControls = true
                            settings.displayZoomControls = false
                            settings.mediaPlaybackRequiresUserGesture = false
                            settings.mixedContentMode = WebSettings.MIXED_CONTENT_COMPATIBILITY_MODE
                            settings.javaScriptCanOpenWindowsAutomatically = !initialPrefs.blockPopups
                            settings.setSupportMultipleWindows(false)
                            settings.userAgentString = if (initialPrefs.desktopMode) DESKTOP_UA else MOBILE_UA

                            webViewClient = object : WebViewClient() {
                                override fun shouldInterceptRequest(
                                    view: WebView?,
                                    request: WebResourceRequest?
                                ): WebResourceResponse? {
                                    val url = request?.url?.toString() ?: return null
                                    val currentPrefs = Prefs.settings.value
                                    if (currentPrefs.adblock) {
                                        val host = runCatching { Uri.parse(url).host.orEmpty() }.getOrDefault("")
                                        if (isAdHost(host)) {
                                            return WebResourceResponse(
                                                "text/plain",
                                                "utf-8",
                                                ByteArrayInputStream(ByteArray(0))
                                            )
                                        }
                                    }
                                    if (currentPrefs.showGrabber && !request.isForMainFrame && url.startsWith("http")) {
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
                                    pageError = null
                                    pageTitle = ""
                                    progress = 1
                                }

                                override fun onReceivedError(
                                    view: WebView?,
                                    request: WebResourceRequest?,
                                    error: WebResourceError?
                                ) {
                                    super.onReceivedError(view, request, error)
                                    if (request?.isForMainFrame == true) {
                                        progress = 0
                                        pageError = error?.description?.toString() ?: "Unable to load page"
                                        pageTitle = "Webpage not available"
                                    }
                                }

                                override fun onPageFinished(view: WebView?, url: String?) {
                                    super.onPageFinished(view, url)
                                    progress = 0
                                    if (url != null && url.startsWith("http")) {
                                        currentUrl = url
                                        address = url
                                        if (pageError == null) pageTitle = view?.title.orEmpty()
                                        if (!Prefs.settings.value.privateMode) {
                                            val latest = HistoryRepo.items.value.firstOrNull()?.url
                                            if (latest != url) {
                                                HistoryRepo.add(pageTitle.ifBlank { url }, url)
                                            }
                                        }
                                    }
                                    canGoBack = view?.canGoBack() == true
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

                            loadUrl(initialPrefs.homepage)
                            webView = this
                        }
                    }
                )

                val err = pageError
                if (err != null) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(MaterialTheme.colorScheme.surface)
                            .verticalScroll(rememberScrollState())
                            .padding(horizontal = 18.dp, vertical = 20.dp)
                    ) {
                        Icon(
                            Icons.Default.WifiOff,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(40.dp)
                        )
                        Spacer(Modifier.height(10.dp))
                        Text(
                            text = "Webpage not available",
                            fontSize = 22.sp,
                            fontWeight = FontWeight.Medium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Spacer(Modifier.height(12.dp))
                        Text(
                            text = "The webpage at $currentUrl could not be loaded because:",
                            fontSize = 15.sp,
                            color = MaterialTheme.colorScheme.onSurface,
                            lineHeight = 21.sp
                        )
                        Spacer(Modifier.height(12.dp))
                        Text(
                            text = err,
                            fontSize = 15.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(Modifier.height(18.dp))
                        Button(
                            onClick = {
                                pageError = null
                                pageTitle = ""
                                webView?.reload()
                            },
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.primary,
                                contentColor = Color.White
                            )
                        ) {
                            Text("Retry", fontSize = 15.sp, fontWeight = FontWeight.Medium)
                        }
                    }
                }
            }
        }

        // Tabs panel overlay
        if (showTabs) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.25f))
                    .clickable { showTabs = false }
            ) {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp)
                        .padding(top = 74.dp)
                        .clickable(enabled = false) { },
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surface,
                    shadowElevation = 8.dp
                ) {
                    Column(modifier = Modifier.padding(10.dp)) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .clickable { newTab() }
                                .padding(horizontal = 12.dp, vertical = 13.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                Icons.Default.Add,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(Modifier.width(10.dp))
                            Text(
                                "Open New Tab",
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Medium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                        JdmCard(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(12.dp)) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        showTabs = false
                                        loadPage(currentUrl)
                                    }
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = pageTitle.ifBlank { displayTitle() },
                                        fontSize = 15.sp,
                                        fontWeight = FontWeight.Medium,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = currentUrl,
                                        fontSize = 12.sp,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                IconButton(
                                    onClick = { showTabs = false },
                                    modifier = Modifier.size(34.dp)
                                ) {
                                    Icon(
                                        Icons.Default.Close,
                                        contentDescription = "Close tab",
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showHowTo) {
        HowToDownloadSheet(onDismiss = { showHowTo = false })
    }
}
