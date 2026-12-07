package com.dbrowser.app.ui

import android.Manifest
import android.annotation.SuppressLint
import android.app.DownloadManager
import android.app.ActivityManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Environment
import android.os.Bundle
import android.os.Build
import android.provider.Settings
import android.graphics.Bitmap
import android.view.ViewGroup
import android.webkit.WebChromeClient
import android.webkit.WebResourceRequest
import android.webkit.WebView
import android.webkit.WebViewClient
import android.webkit.PermissionRequest
import android.webkit.GeolocationPermissions
import android.webkit.ValueCallback
import android.webkit.URLUtil
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.ArrowForward
import androidx.compose.material.icons.filled.BookmarkBorder
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.FileDownload
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Tab
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Divider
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import com.dbrowser.app.navigation.UrlResolver
import com.dbrowser.app.data.BrowserStorage
import com.dbrowser.app.data.HistoryEntry
import com.dbrowser.app.data.SavedPage
import com.dbrowser.app.privacy.PrivateBrowsing
import com.dbrowser.app.ui.glass.browserGlass
import com.rentalx.playa.ui.components.backdrop.backdrops.layerBackdrop
import com.rentalx.playa.ui.components.backdrop.backdrops.rememberLayerBackdrop
import java.util.concurrent.atomic.AtomicLong
import kotlinx.coroutines.delay
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch

private const val HOME_URL = "about:blank"
private val tabIds = AtomicLong(1)

private data class BrowserDownload(val id: Long, val title: String, val status: String, val progress: Int?)

private class BrowserTab(val isPrivate: Boolean = false) {
    val id = tabIds.getAndIncrement()
    var lastAccessedAt: Long = System.currentTimeMillis()
    var savedWebViewState: Bundle? = null
    var url by mutableStateOf(HOME_URL)
    var title by mutableStateOf("Новая вкладка")
    var progress by mutableIntStateOf(0)
    var loading by mutableStateOf(false)
    var canGoBack by mutableStateOf(false)
    var canGoForward by mutableStateOf(false)
}

@SuppressLint("SetJavaScriptEnabled")
@Composable
fun BrowserScreen(onThemeModeChange: (String) -> Unit) {
    val context = LocalContext.current
    val keyboard = LocalSoftwareKeyboardController.current
    val storage = remember { BrowserStorage(context) }
    val tabs = remember {
        mutableStateListOf<BrowserTab>().apply {
            val restored = storage.loadOpenTabs()
            if (restored.isEmpty()) add(BrowserTab())
            else restored.forEach { page ->
                add(BrowserTab().apply {
                    url = page.url
                    title = page.title
                })
            }
        }
    }
    var activeId by remember {
        mutableLongStateOf(tabs.firstOrNull { it.url == storage.loadActiveTabUrl() }?.id ?: tabs.first().id)
    }
    var address by remember { mutableStateOf("") }
    var showTabs by remember { mutableStateOf(false) }
    var showMenu by remember { mutableStateOf(false) }
    var showFind by remember { mutableStateOf(false) }
    var findQuery by remember { mutableStateOf("") }
    var showSettings by remember { mutableStateOf(false) }
    var showBookmarks by remember { mutableStateOf(false) }
    var showHistory by remember { mutableStateOf(false) }
    var showDownloads by remember { mutableStateOf(false) }
    var privateReady by remember { mutableStateOf(false) }
    var showSitePermission by remember { mutableStateOf(false) }
    var pendingSitePermission by remember { mutableStateOf<PermissionRequest?>(null) }
    var pendingPermissionOrigin by remember { mutableStateOf("") }
    var pendingPermissionIsPrivate by remember { mutableStateOf(false) }
    var pendingPermissionResources by remember { mutableStateOf(emptyArray<String>()) }
    var fileChooserCallback by remember { mutableStateOf<ValueCallback<Array<Uri>>?>(null) }
    var showGeoPermission by remember { mutableStateOf(false) }
    var pendingGeoCallback by remember { mutableStateOf<GeolocationPermissions.Callback?>(null) }
    var pendingGeoOrigin by remember { mutableStateOf("") }
    var pendingGeoIsPrivate by remember { mutableStateOf(false) }
    val downloads = remember { mutableStateListOf<BrowserDownload>() }
    var searchEngine by remember { mutableStateOf(storage.loadSearchEngine()) }
    var themeMode by remember { mutableStateOf(storage.loadThemeMode()) }
    var uiStyle by remember { mutableStateOf(storage.loadUiStyle()) }
    val bookmarks = remember { mutableStateListOf<SavedPage>().apply { addAll(storage.loadBookmarks()) } }
    val history = remember { mutableStateListOf<HistoryEntry>().apply { addAll(storage.loadHistory()) } }
    val activeTab = tabs.firstOrNull { it.id == activeId } ?: tabs.first()
    val tabDropletScale = remember { Animatable(1f) }
    val systemAnimationScale = remember {
        runCatching {
            Settings.Global.getFloat(context.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f)
        }.getOrDefault(1f).coerceAtLeast(0f)
    }

    val webViews = remember { mutableMapOf<Long, WebView>() }
    val pageBackdrop = rememberLayerBackdrop()
    val isLowRamDevice = remember {
        (context.getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager).isLowRamDevice
    }
    val glassEnabled = uiStyle == "liquid_glass" && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S
    val glassEnabledState by rememberUpdatedState(glassEnabled)
    val glassScale = if (isLowRamDevice) 0.22f else 0.33f
    val glassScope = rememberCoroutineScope()
    var glassScrollJob by remember { mutableStateOf<Job?>(null) }

    val sitePermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { grants ->
        val request = pendingSitePermission
        if (request != null) {
            if (grants.isNotEmpty() && grants.values.all { it }) {
                runCatching { request.grant(pendingPermissionResources) }
            } else {
                runCatching { request.deny() }
            }
        }
        pendingSitePermission = null
        pendingPermissionOrigin = ""
        pendingPermissionIsPrivate = false
        pendingPermissionResources = emptyArray()
        showSitePermission = false
    }

    val filePickerLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenMultipleDocuments()
    ) { selected ->
        fileChooserCallback?.onReceiveValue(selected.toTypedArray())
        fileChooserCallback = null
    }

    fun requestSiteRuntimePermissions() {
        val resources = pendingPermissionResources
        val required = buildList {
            if (PermissionRequest.RESOURCE_VIDEO_CAPTURE in resources) add(Manifest.permission.CAMERA)
            if (PermissionRequest.RESOURCE_AUDIO_CAPTURE in resources) add(Manifest.permission.RECORD_AUDIO)
        }
        val missing = required.filter {
            ContextCompat.checkSelfPermission(context, it) != PackageManager.PERMISSION_GRANTED
        }
        if (missing.isEmpty()) {
            pendingSitePermission?.let { request ->
                runCatching { request.grant(resources) }
            }
            pendingSitePermission = null
            pendingPermissionOrigin = ""
            pendingPermissionIsPrivate = false
            pendingPermissionResources = emptyArray()
            showSitePermission = false
        } else {
            sitePermissionLauncher.launch(missing.toTypedArray())
        }
    }

    val locationPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { grants ->
        val granted = grants.values.any { it }
        pendingGeoCallback?.invoke(pendingGeoOrigin, granted, false)
        pendingGeoCallback = null
        pendingGeoOrigin = ""
        pendingGeoIsPrivate = false
        showGeoPermission = false
    }

    fun requestGeoRuntimePermission() {
        val hasLocationPermission =
            ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED ||
                ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED
        if (hasLocationPermission) {
            pendingGeoCallback?.invoke(pendingGeoOrigin, true, false)
            pendingGeoCallback = null
            pendingGeoOrigin = ""
            pendingGeoIsPrivate = false
            showGeoPermission = false
        } else {
            locationPermissionLauncher.launch(
                arrayOf(
                    Manifest.permission.ACCESS_COARSE_LOCATION,
                    Manifest.permission.ACCESS_FINE_LOCATION
                )
            )
        }
    }

    fun webViewFor(tab: BrowserTab): WebView {
        return webViews.getOrPut(tab.id) {
            WebView(context).apply {
                if (tab.isPrivate) check(PrivateBrowsing.attach(this))
                layoutParams = ViewGroup.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.MATCH_PARENT
                )
                settings.javaScriptEnabled = true
                settings.domStorageEnabled = true
                settings.loadsImagesAutomatically = true
                settings.javaScriptCanOpenWindowsAutomatically = false
                settings.allowFileAccess = false
                settings.allowContentAccess = false
                settings.setSupportMultipleWindows(false)
                settings.mediaPlaybackRequiresUserGesture = true
                settings.safeBrowsingEnabled = true
                settings.setGeolocationEnabled(true)
                setOnScrollChangeListener { _, _, _, _, _ ->
                    if (glassEnabledState) {
                        pageBackdrop.paused = true
                        glassScrollJob?.cancel()
                        glassScrollJob = glassScope.launch {
                            delay(160)
                            if (glassEnabledState) pageBackdrop.paused = false
                        }
                    }
                }
                settings.builtInZoomControls = true
                settings.displayZoomControls = false
                setDownloadListener { url, userAgent, contentDisposition, mimeType, _ ->
                    if (tab.isPrivate) {
                        Toast.makeText(context, "Загрузки отключены в приватном режиме", Toast.LENGTH_SHORT).show()
                        return@setDownloadListener
                    }
                    try {
                        val downloadUri = Uri.parse(url)
                        if (downloadUri.scheme?.lowercase() !in setOf("http", "https")) {
                            throw IllegalArgumentException("Unsupported download scheme")
                        }
                        val fileName = URLUtil.guessFileName(url, contentDisposition, mimeType)
                        val request = DownloadManager.Request(Uri.parse(url)).apply {
                            mimeType?.takeIf { it.isNotBlank() }?.let { setMimeType(it) }
                            if (!userAgent.isNullOrBlank()) addRequestHeader("User-Agent", userAgent)
                            setTitle(fileName)
                            setDescription("Загрузка через Dbrowser")
                            setNotificationVisibility(DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED)
                            setDestinationInExternalFilesDir(context, Environment.DIRECTORY_DOWNLOADS, fileName)
                        }
                        val manager = context.getSystemService(Context.DOWNLOAD_SERVICE) as DownloadManager
                        manager.enqueue(request)
                        Toast.makeText(context, "Загрузка добавлена", Toast.LENGTH_SHORT).show()
                    } catch (_: Exception) {
                        Toast.makeText(context, "Не удалось начать загрузку", Toast.LENGTH_SHORT).show()
                    }
                }
                webViewClient = object : WebViewClient() {
                    override fun shouldOverrideUrlLoading(view: WebView, request: WebResourceRequest): Boolean {
                        val scheme = request.url.scheme?.lowercase()
                        if (scheme == "https" || scheme == "http") return false
                        if (scheme == "about" && request.url.toString() == "about:blank") return false
                        if (request.hasGesture() && scheme in setOf("mailto", "tel", "sms", "geo")) {
                            runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, request.url)) }
                        }
                        return true
                    }

                    override fun onReceivedSslError(
                        view: WebView,
                        handler: android.webkit.SslErrorHandler,
                        error: android.net.http.SslError
                    ) {
                        handler.cancel()
                    }

                    override fun onRenderProcessGone(
                        view: WebView,
                        detail: android.webkit.RenderProcessGoneDetail
                    ): Boolean {
                        webViews.remove(tab.id)
                        tab.loading = false
                        tab.title = "Страница аварийно завершилась"
                        tab.url = HOME_URL
                        (view.parent as? ViewGroup)?.removeView(view)
                        view.destroy()
                        return true
                    }

                    override fun onPageStarted(view: WebView, url: String?, favicon: Bitmap?) {
                        tab.loading = true
                        tab.progress = 0
                        if (!url.isNullOrBlank()) tab.url = url
                        tab.canGoBack = view.canGoBack()
                        tab.canGoForward = view.canGoForward()
                    }

                    override fun onPageFinished(view: WebView, url: String?) {
                        tab.loading = false
                        tab.progress = 100
                        if (!url.isNullOrBlank()) tab.url = url
                        tab.title = view.title?.takeIf { it.isNotBlank() } ?: tab.url
                        if (!tab.isPrivate && (tab.url.startsWith("https://") || tab.url.startsWith("http://"))) {
                            storage.recordVisit(tab.title, tab.url)
                            history.removeAll { it.url == tab.url }
                            history.add(0, HistoryEntry(tab.title, tab.url, System.currentTimeMillis()))
                            if (history.size > 500) history.removeAt(history.lastIndex)
                        }
                        tab.canGoBack = view.canGoBack()
                        tab.canGoForward = view.canGoForward()
                    }
                }
                webChromeClient = object : WebChromeClient() {
                    override fun onShowFileChooser(
                        webView: WebView,
                        filePathCallback: ValueCallback<Array<Uri>>,
                        fileChooserParams: WebChromeClient.FileChooserParams
                    ): Boolean {
                        fileChooserCallback?.onReceiveValue(null)
                        fileChooserCallback = filePathCallback
                        val acceptedTypes = fileChooserParams.acceptTypes
                            .filter { it.isNotBlank() }
                            .toTypedArray()
                        filePickerLauncher.launch(if (acceptedTypes.isEmpty()) arrayOf("*/*") else acceptedTypes)
                        return true
                    }

                    override fun onGeolocationPermissionsShowPrompt(
                        origin: String,
                        callback: GeolocationPermissions.Callback
                    ) {
                        val decision = if (tab.isPrivate) null else storage.sitePermissionDecision(origin, "GEOLOCATION")
                        if (decision == false) {
                            callback.invoke(origin, false, false)
                            return
                        }
                        pendingGeoCallback = callback
                        pendingGeoOrigin = origin
                        pendingGeoIsPrivate = tab.isPrivate
                        if (decision == true) requestGeoRuntimePermission() else showGeoPermission = true
                    }

                    override fun onPermissionRequest(request: PermissionRequest) {
                        val requested = request.resources
                        val supported = requested.filter {
                            it == PermissionRequest.RESOURCE_VIDEO_CAPTURE ||
                                it == PermissionRequest.RESOURCE_AUDIO_CAPTURE
                        }.toTypedArray()
                        if (supported.isEmpty() || supported.size != requested.size) {
                            request.deny()
                            return
                        }
                        val origin = request.origin.toString()
                        val decisions = if (tab.isPrivate) emptyList() else supported.map {
                            storage.sitePermissionDecision(origin, it)
                        }
                        if (decisions.any { it == false }) {
                            request.deny()
                            return
                        }
                        pendingSitePermission = request
                        pendingPermissionOrigin = origin
                        pendingPermissionIsPrivate = tab.isPrivate
                        pendingPermissionResources = supported
                        if (decisions.isNotEmpty() && decisions.all { it == true }) {
                            requestSiteRuntimePermissions()
                        } else {
                            showSitePermission = true
                        }
                    }

                    override fun onPermissionRequestCanceled(request: PermissionRequest) {
                        if (pendingSitePermission === request) {
                            pendingSitePermission = null
                            pendingPermissionOrigin = ""
                            pendingPermissionIsPrivate = false
                            pendingPermissionResources = emptyArray()
                            showSitePermission = false
                        }
                    }

                    override fun onProgressChanged(view: WebView, newProgress: Int) {
                        tab.progress = newProgress
                    }
                    override fun onReceivedTitle(view: WebView, title: String?) {
                        if (!title.isNullOrBlank()) tab.title = title
                    }
                }
                tab.savedWebViewState?.let { state ->
                    restoreState(state)
                    tab.savedWebViewState = null
                }
            }
        }
    }

    fun trimWebViews() {
        while (webViews.size > 3) {
            val candidate = tabs
                .filter { it.id != activeId && webViews.containsKey(it.id) }
                .minByOrNull { it.lastAccessedAt } ?: return
            val view = webViews.remove(candidate.id) ?: continue
            val state = Bundle()
            candidate.savedWebViewState = if (view.saveState(state) != null) state else null
            view.stopLoading()
            (view.parent as? ViewGroup)?.removeView(view)
            view.destroy()
        }
    }


    fun navigate(raw: String) {
        val destination = UrlResolver.resolve(raw, searchEngine)
        address = destination
        activeTab.url = destination
        activeTab.title = destination
        webViewFor(activeTab).loadUrl(destination)
        trimWebViews()
        keyboard?.hide()
    }

    fun createTab(privateMode: Boolean = false) {
        if (privateMode && !privateReady) {
            Toast.makeText(context, "Подготавливается приватный профиль", Toast.LENGTH_SHORT).show()
            return
        }
        if (privateMode && !PrivateBrowsing.isSupported()) {
            Toast.makeText(
                context,
                "Приватный режим не поддерживается установленным Android System WebView",
                Toast.LENGTH_LONG
            ).show()
            return
        }
        if (tabs.size >= 20) {
            Toast.makeText(context, "Достигнут лимит в 20 вкладок", Toast.LENGTH_SHORT).show()
            return
        }
        val tab = BrowserTab(isPrivate = privateMode)
        tabs.add(tab)
        activeId = tab.id
        address = ""
    }

    fun refreshDownloads() {
        val manager = context.getSystemService(Context.DOWNLOAD_SERVICE) as DownloadManager
        val cursor = manager.query(DownloadManager.Query())
        val items = mutableListOf<BrowserDownload>()
        cursor?.use { result ->
            val idColumn = result.getColumnIndexOrThrow(DownloadManager.COLUMN_ID)
            val titleColumn = result.getColumnIndexOrThrow(DownloadManager.COLUMN_TITLE)
            val statusColumn = result.getColumnIndexOrThrow(DownloadManager.COLUMN_STATUS)
            val totalColumn = result.getColumnIndexOrThrow(DownloadManager.COLUMN_TOTAL_SIZE_BYTES)
            val downloadedColumn = result.getColumnIndexOrThrow(DownloadManager.COLUMN_BYTES_DOWNLOADED_SO_FAR)
            while (result.moveToNext()) {
                val statusCode = result.getInt(statusColumn)
                val statusLabel = when (statusCode) {
                    DownloadManager.STATUS_PENDING -> "В очереди"
                    DownloadManager.STATUS_RUNNING -> "Загружается"
                    DownloadManager.STATUS_PAUSED -> "Приостановлено"
                    DownloadManager.STATUS_SUCCESSFUL -> "Готово"
                    DownloadManager.STATUS_FAILED -> "Ошибка"
                    else -> "Неизвестно"
                }
                val total = result.getLong(totalColumn)
                val downloaded = result.getLong(downloadedColumn)
                val progress = if (total > 0L) ((downloaded * 100L) / total).toInt() else null
                items += BrowserDownload(
                    result.getLong(idColumn),
                    result.getString(titleColumn) ?: "Файл",
                    statusLabel,
                    progress
                )
            }
        }
        downloads.clear()
        downloads.addAll(items)
    }


    BackHandler(enabled = activeTab.canGoBack || activeTab.url != HOME_URL) {
        val view = webViews[activeTab.id]
        if (view?.canGoBack() == true) {
            view.goBack()
        } else {
            view?.stopLoading()
            activeTab.url = HOME_URL
            activeTab.title = "Новая вкладка"
            address = ""
        }
    }

    LaunchedEffect(glassEnabled) {
        pageBackdrop.paused = !glassEnabled
    }

    LaunchedEffect(Unit) {
        if (PrivateBrowsing.isSupported()) {
            PrivateBrowsing.clearSession { privateReady = true }
        } else {
            privateReady = true
        }
    }

    LaunchedEffect(activeTab.id, activeTab.url) {
        address = if (activeTab.url == HOME_URL) "" else activeTab.url
    }

    LaunchedEffect(activeTab.id, systemAnimationScale) {
        if (systemAnimationScale == 0f) {
            tabDropletScale.snapTo(1f)
        } else {
            tabDropletScale.snapTo(0.88f)
            tabDropletScale.animateTo(1.08f, spring(dampingRatio = 0.56f, stiffness = 520f))
            tabDropletScale.animateTo(1f, spring(dampingRatio = 0.76f, stiffness = 680f))
        }
    }

    LaunchedEffect(activeTab.id) {
        activeTab.lastAccessedAt = System.currentTimeMillis()
        webViews.forEach { (id, view) ->
            if (id == activeTab.id) view.onResume() else view.onPause()
        }
        trimWebViews()
    }

    LaunchedEffect(showDownloads) {
        if (showDownloads) {
            while (true) {
                refreshDownloads()
                delay(1200)
            }
        }
    }

    val regularTabSnapshot = tabs.filter { !it.isPrivate }.map { SavedPage(it.title, it.url) }
    LaunchedEffect(regularTabSnapshot) {
        storage.saveOpenTabs(regularTabSnapshot)
    }
    LaunchedEffect(activeTab.id, activeTab.url) {
        if (!activeTab.isPrivate) storage.saveActiveTabUrl(activeTab.url)
    }

    DisposableEffect(Unit) {
        onDispose {
            glassScrollJob?.cancel()
            pendingSitePermission?.let { request -> runCatching { request.deny() } }
            fileChooserCallback?.onReceiveValue(null)
            fileChooserCallback = null
            pendingGeoCallback?.invoke(pendingGeoOrigin, false, false)
            pendingGeoCallback = null
            val hadPrivateTabs = tabs.any { it.isPrivate }
            webViews.values.forEach { view ->
                view.stopLoading()
                (view.parent as? ViewGroup)?.removeView(view)
                view.destroy()
            }
            webViews.clear()
            if (hadPrivateTabs) PrivateBrowsing.clearSession { }
        }
    }

    Box(
        Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        Column(
            Modifier
                .fillMaxSize()
                .padding(top = WindowInsets.statusBars.asPaddingValues().calculateTopPadding())
                .padding(bottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding())
        ) {
            Row(
                Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 10.dp)
                    .browserGlass(
                        backdrop = pageBackdrop,
                        enabled = glassEnabled,
                        shape = RoundedCornerShape(24.dp),
                        tint = MaterialTheme.colorScheme.surface,
                        outline = MaterialTheme.colorScheme.outline.copy(alpha = 0.22f),
                        backdropScale = glassScale
                    )
                    .padding(horizontal = 12.dp, vertical = 3.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(Modifier.weight(1f)) {
                    Text("DBROWSER", fontSize = 11.sp, letterSpacing = 2.2.sp,
                        color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
                    Text(if (activeTab.isPrivate) "Приватный сеанс" else "Пространство для интернета", fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                IconButton(onClick = { showHistory = true }) {
                    Icon(Icons.Default.History, contentDescription = "История")
                }
                IconButton(onClick = { showBookmarks = true }) {
                    Icon(Icons.Default.BookmarkBorder, contentDescription = "Закладки")
                }
                IconButton(onClick = { showDownloads = true }) {
                    Icon(Icons.Default.FileDownload, contentDescription = "Загрузки")
                }
                IconButton(onClick = { showMenu = true }) {
                    Icon(Icons.Default.MoreVert, contentDescription = "Меню")
                }
            }

            Row(
                Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp)
                    .browserGlass(
                        backdrop = pageBackdrop,
                        enabled = glassEnabled,
                        shape = RoundedCornerShape(22.dp),
                        tint = MaterialTheme.colorScheme.surface,
                        outline = MaterialTheme.colorScheme.outline.copy(alpha = 0.22f),
                        backdropScale = glassScale
                    )
                    .padding(start = 14.dp, end = 6.dp, top = 5.dp, bottom = 5.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = when {
                        activeTab.url.startsWith("https://") -> Icons.Default.Lock
                        activeTab.url.startsWith("http://") -> Icons.Default.Public
                        else -> Icons.Default.Search
                    },
                    contentDescription = when {
                        activeTab.url.startsWith("https://") -> "Защищённое HTTPS-соединение"
                        activeTab.url.startsWith("http://") -> "Незащищённое HTTP-соединение"
                        else -> "Поиск или адрес"
                    },
                    tint = if (activeTab.url.startsWith("http://")) MaterialTheme.colorScheme.error
                        else MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(Modifier.width(9.dp))
                BasicTextField(
                    value = address,
                    onValueChange = { address = it },
                    modifier = Modifier.weight(1f).padding(vertical = 11.dp),
                    singleLine = true,
                    textStyle = TextStyle(color = MaterialTheme.colorScheme.onSurface, fontSize = 14.sp),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Go),
                    keyboardActions = KeyboardActions(onGo = { navigate(address) }),
                    decorationBox = { inner ->
                        if (address.isEmpty()) Text("Поиск или адрес сайта",
                            color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 14.sp)
                        inner()
                    }
                )
                IconButton(onClick = { if (activeTab.loading) webViews[activeTab.id]?.stopLoading() else webViews[activeTab.id]?.reload() }) {
                    Icon(if (activeTab.loading) Icons.Default.Close else Icons.Default.Refresh,
                        contentDescription = if (activeTab.loading) "Остановить" else "Обновить")
                }
            }

            AnimatedVisibility(activeTab.loading) {
                LinearProgressIndicator(
                    progress = { activeTab.progress / 100f },
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 4.dp),
                    color = MaterialTheme.colorScheme.primary,
                    trackColor = MaterialTheme.colorScheme.surfaceVariant
                )
            }

            Box(
                Modifier.weight(1f).fillMaxWidth().then(
                    if (glassEnabled) Modifier.layerBackdrop(pageBackdrop) else Modifier
                )
            ) {
                if (activeTab.url == HOME_URL) {
                    HomeContent(
                        onSearch = { navigate(it) },
                        onQuickOpen = { navigate(it) },
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    key(activeTab.id) {
                        AndroidView(
                            factory = {
                                webViewFor(activeTab).also { view ->
                                    activeTab.lastAccessedAt = System.currentTimeMillis()
                                    if (activeTab.savedWebViewState == null && activeTab.url != HOME_URL && view.url != activeTab.url) {
                                        view.loadUrl(activeTab.url)
                                    }
                                    trimWebViews()
                                }
                            },
                            modifier = Modifier.fillMaxSize(),
                            update = { }
                        )
                    }
                }
            }

            Row(
                Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 18.dp, vertical = 9.dp)
                    .browserGlass(
                        backdrop = pageBackdrop,
                        enabled = glassEnabled,
                        shape = RoundedCornerShape(28.dp),
                        tint = MaterialTheme.colorScheme.surface,
                        outline = MaterialTheme.colorScheme.outline.copy(alpha = 0.22f),
                        backdropScale = glassScale
                    )
                    .padding(horizontal = 7.dp, vertical = 5.dp),
                horizontalArrangement = Arrangement.SpaceAround,
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = {
                    val view = webViews[activeTab.id]
                    if (view?.canGoBack() == true) view.goBack()
                }, enabled = activeTab.canGoBack) {
                    Icon(Icons.Default.ArrowBack, contentDescription = "Назад")
                }
                IconButton(onClick = {
                    val view = webViews[activeTab.id]
                    if (view?.canGoForward() == true) view.goForward()
                }, enabled = activeTab.canGoForward) {
                    Icon(Icons.Default.ArrowForward, contentDescription = "Вперёд")
                }
                IconButton(onClick = {
                    activeTab.url = HOME_URL
                    activeTab.title = "Новая вкладка"
                    address = ""
                }) {
                    Icon(Icons.Default.Home, contentDescription = "Главная")
                }
                IconButton(onClick = {
                    createTab()
                }) {
                    Icon(Icons.Default.Add, contentDescription = "Новая вкладка")
                }
                Surface(
                    onClick = { showTabs = true },
                    modifier = Modifier
                        .graphicsLayer {
                            scaleX = tabDropletScale.value
                            scaleY = tabDropletScale.value
                        }
                        .browserGlass(
                            backdrop = pageBackdrop,
                            enabled = glassEnabled,
                            shape = CircleShape,
                            tint = MaterialTheme.colorScheme.surface,
                            outline = MaterialTheme.colorScheme.outline.copy(alpha = 0.24f),
                            backdropScale = glassScale
                        ),
                    shape = CircleShape,
                    color = Color.Transparent
                ) {
                    Text(
                        tabs.size.toString(),
                        Modifier.padding(horizontal = 13.dp, vertical = 8.dp),
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }
        }
    }

    if (showTabs) {
        AlertDialog(
            onDismissRequest = { showTabs = false },
            title = { Text("Вкладки · ${tabs.size}") },
            text = {
                LazyColumn {
                    items(tabs, key = { it.id }) { tab ->
                        Row(
                            Modifier.fillMaxWidth().clickable {
                                activeId = tab.id
                                showTabs = false
                            }.padding(vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(Modifier.weight(1f)) {
                                Text(if (tab.isPrivate) "Приватная · ${tab.title}" else tab.title, maxLines = 1, fontWeight = FontWeight.Medium)
                                Text(tab.url.takeIf { it != HOME_URL } ?: "Новая вкладка",
                                    maxLines = 1, fontSize = 12.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            IconButton(onClick = {
                                webViews.remove(tab.id)?.let { view ->
                                    view.stopLoading()
                                    (view.parent as? ViewGroup)?.removeView(view)
                                    view.destroy()
                                }
                                tabs.remove(tab)
                                if (tabs.isEmpty()) tabs.add(BrowserTab())
                                if (activeId == tab.id) activeId = tabs.first().id
                                if (tab.isPrivate && tabs.none { it.isPrivate }) PrivateBrowsing.clearSession { }
                            }) {
                                Icon(Icons.Default.Close, contentDescription = "Закрыть вкладку")
                            }
                        }
                        Divider(color = MaterialTheme.colorScheme.outline.copy(alpha = .25f))
                    }
                }
            },
            confirmButton = { TextButton(onClick = { showTabs = false }) { Text("Готово") } }
        )
    }

    if (showBookmarks) {
        AlertDialog(
            onDismissRequest = { showBookmarks = false },
            title = { Text("Закладки") },
            text = {
                if (bookmarks.isEmpty()) Text("Здесь пока нет сохранённых страниц.")
                else LazyColumn {
                    items(bookmarks, key = { it.url }) { item ->
                        Row(
                            Modifier.fillMaxWidth().padding(vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(
                                Modifier.weight(1f).clickable {
                                    navigate(item.url)
                                    showBookmarks = false
                                }.padding(vertical = 8.dp)
                            ) {
                                Text(item.title, maxLines = 1, fontWeight = FontWeight.Medium)
                                Text(item.url, maxLines = 1, fontSize = 11.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            IconButton(onClick = {
                                storage.removeBookmark(item.url)
                                bookmarks.remove(item)
                            }) {
                                Icon(Icons.Default.Delete, contentDescription = "Удалить закладку")
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    if (activeTab.url.startsWith("http")) {
                        val page = SavedPage(activeTab.title, activeTab.url)
                        if (activeTab.isPrivate) {
                            Toast.makeText(context, "В приватном режиме закладки не сохраняются", Toast.LENGTH_SHORT).show()
                        } else if (bookmarks.none { it.url == page.url }) {
                            storage.saveBookmark(page)
                            bookmarks.add(page)
                        }
                    }
                    showBookmarks = false
                }) { Text("Добавить текущую") }
            },
            dismissButton = { TextButton(onClick = { showBookmarks = false }) { Text("Закрыть") } }
        )
    }


    if (showHistory) {
        AlertDialog(
            onDismissRequest = { showHistory = false },
            title = { Text("История") },
            text = {
                if (history.isEmpty()) {
                    Text("История пока пуста.")
                } else {
                    LazyColumn {
                        items(history, key = { it.url }) { item ->
                            Column(
                                Modifier.fillMaxWidth().clickable {
                                    navigate(item.url)
                                    showHistory = false
                                }.padding(vertical = 9.dp)
                            ) {
                                Text(item.title, maxLines = 1, fontWeight = FontWeight.Medium)
                                Text(item.url, maxLines = 1, fontSize = 11.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            Divider(color = MaterialTheme.colorScheme.outline.copy(alpha = .2f))
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    storage.clearHistory()
                    history.clear()
                    webViews.values.forEach { it.clearHistory() }
                }) { Text("Очистить") }
            },
            dismissButton = { TextButton(onClick = { showHistory = false }) { Text("Закрыть") } }
        )
    }

    if (showMenu) {
        AlertDialog(
            onDismissRequest = { showMenu = false },
            title = { Text("Dbrowser") },
            text = {
                Column {
                    Text("Настройки браузера")
                    TextButton(
                        onClick = {
                            showMenu = false
                            createTab(privateMode = true)
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) { Text("Новая приватная вкладка") }
                    TextButton(
                        onClick = {
                            showMenu = false
                            findQuery = ""
                            showFind = true
                        },
                        modifier = Modifier.fillMaxWidth(),
                        enabled = activeTab.url != HOME_URL
                    ) { Text("Найти на странице") }
                    TextButton(
                        onClick = {
                            showMenu = false
                            if (activeTab.url != HOME_URL) {
                                val share = Intent(Intent.ACTION_SEND).apply {
                                    type = "text/plain"
                                    putExtra(Intent.EXTRA_TEXT, activeTab.url)
                                }
                                context.startActivity(Intent.createChooser(share, "Поделиться ссылкой"))
                            }
                        },
                        modifier = Modifier.fillMaxWidth(),
                        enabled = activeTab.url != HOME_URL
                    ) { Text("Поделиться ссылкой") }
                    TextButton(
                        onClick = {
                            showMenu = false
                            if (activeTab.url != HOME_URL) {
                                val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as android.content.ClipboardManager
                                clipboard.setPrimaryClip(android.content.ClipData.newPlainText("URL", activeTab.url))
                                Toast.makeText(context, "Ссылка скопирована", Toast.LENGTH_SHORT).show()
                            }
                        },
                        modifier = Modifier.fillMaxWidth(),
                        enabled = activeTab.url != HOME_URL
                    ) { Text("Копировать ссылку") }
                }
            },
            confirmButton = {
                TextButton(onClick = { showMenu = false; showSettings = true }) { Text("Настройки") }
            },
            dismissButton = {
                TextButton(onClick = { showMenu = false }) { Text("Закрыть") }
            }
        )
    }



    if (showGeoPermission) {
        AlertDialog(
            onDismissRequest = {
                if (!pendingGeoIsPrivate) storage.saveSitePermissionDecision(pendingGeoOrigin, "GEOLOCATION", false)
                pendingGeoCallback?.invoke(pendingGeoOrigin, false, false)
                pendingGeoCallback = null
                pendingGeoOrigin = ""
                pendingGeoIsPrivate = false
                showGeoPermission = false
            },
            title = { Text("Запрос геолокации") },
            text = { Text("$pendingGeoOrigin запрашивает доступ к местоположению. Android отдельно запросит системное разрешение.") },
            confirmButton = {
                TextButton(onClick = {
                    if (!pendingGeoIsPrivate) storage.saveSitePermissionDecision(pendingGeoOrigin, "GEOLOCATION", true)
                    requestGeoRuntimePermission()
                }) { Text("Разрешить") }
            },
            dismissButton = {
                TextButton(onClick = {
                    if (!pendingGeoIsPrivate) storage.saveSitePermissionDecision(pendingGeoOrigin, "GEOLOCATION", false)
                    pendingGeoCallback?.invoke(pendingGeoOrigin, false, false)
                    pendingGeoCallback = null
                    pendingGeoOrigin = ""
                    pendingGeoIsPrivate = false
                    showGeoPermission = false
                }) { Text("Запретить") }
            }
        )
    }

    if (showSitePermission) {
        val resourceLabels = buildList {
            if (PermissionRequest.RESOURCE_VIDEO_CAPTURE in pendingPermissionResources) add("камера")
            if (PermissionRequest.RESOURCE_AUDIO_CAPTURE in pendingPermissionResources) add("микрофон")
        }.joinToString(" и ")
        AlertDialog(
            onDismissRequest = {
                pendingSitePermission?.let { request -> runCatching { request.deny() } }
                pendingSitePermission = null
                pendingPermissionOrigin = ""
                pendingPermissionIsPrivate = false
                pendingPermissionResources = emptyArray()
                showSitePermission = false
            },
            title = { Text("Запрос разрешения сайта") },
            text = {
                Text("$pendingPermissionOrigin запрашивает доступ: $resourceLabels. Android отдельно запросит системное разрешение.")
            },
            confirmButton = {
                TextButton(onClick = {
                    if (pendingSitePermission == null) {
                        showSitePermission = false
                    } else {
                        if (!pendingPermissionIsPrivate) {
                            pendingPermissionResources.forEach {
                                storage.saveSitePermissionDecision(pendingPermissionOrigin, it, true)
                            }
                        }
                        requestSiteRuntimePermissions()
                    }
                }) { Text("Разрешить") }
            },
            dismissButton = {
                TextButton(onClick = {
                    if (!pendingPermissionIsPrivate) {
                        pendingPermissionResources.forEach {
                            storage.saveSitePermissionDecision(pendingPermissionOrigin, it, false)
                        }
                    }
                    pendingSitePermission?.let { request -> runCatching { request.deny() } }
                    pendingSitePermission = null
                    pendingPermissionOrigin = ""
                    pendingPermissionIsPrivate = false
                    pendingPermissionResources = emptyArray()
                    showSitePermission = false
                }) { Text("Запретить") }
            }
        )
    }

    if (showFind) {
        AlertDialog(
            onDismissRequest = {
                webViews[activeTab.id]?.clearMatches()
                showFind = false
            },
            title = { Text("Найти на странице") },
            text = {
                BasicTextField(
                    value = findQuery,
                    onValueChange = {
                        findQuery = it
                        if (it.isNotEmpty()) webViews[activeTab.id]?.findAllAsync(it)
                        else webViews[activeTab.id]?.clearMatches()
                    },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
                    textStyle = TextStyle(color = MaterialTheme.colorScheme.onSurface, fontSize = 16.sp),
                    decorationBox = { inner ->
                        if (findQuery.isEmpty()) Text("Введите текст", color = MaterialTheme.colorScheme.onSurfaceVariant)
                        inner()
                    }
                )
            },
            confirmButton = {
                TextButton(onClick = { webViews[activeTab.id]?.findNext(true) }, enabled = findQuery.isNotEmpty()) {
                    Text("Далее")
                }
            },
            dismissButton = {
                Row {
                    TextButton(onClick = { webViews[activeTab.id]?.findNext(false) }, enabled = findQuery.isNotEmpty()) {
                        Text("Назад")
                    }
                    TextButton(onClick = {
                        webViews[activeTab.id]?.clearMatches()
                        showFind = false
                    }) { Text("Готово") }
                }
            }
        )
    }


    if (showDownloads) {
        AlertDialog(
            onDismissRequest = { showDownloads = false },
            title = { Text("Загрузки") },
            text = {
                if (downloads.isEmpty()) {
                    Text("Загрузок пока нет.")
                } else {
                    LazyColumn {
                        items(downloads, key = { it.id }) { download ->
                            Column(Modifier.fillMaxWidth().padding(vertical = 8.dp)) {
                                Text(download.title, maxLines = 2, fontWeight = FontWeight.Medium)
                                Text(
                                    download.progress?.let { "${download.status} · $it%" } ?: download.status,
                                    fontSize = 12.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Row {
                                    TextButton(onClick = {
                                        val manager = context.getSystemService(Context.DOWNLOAD_SERVICE) as DownloadManager
                                        val uri = manager.getUriForDownloadedFile(download.id)
                                        if (uri != null) {
                                            val mime = manager.getMimeTypeForDownloadedFile(download.id) ?: "*/*"
                                            try {
                                                context.startActivity(
                                                    Intent(Intent.ACTION_VIEW).setDataAndType(uri, mime)
                                                        .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                                                )
                                            } catch (_: Exception) {
                                                Toast.makeText(context, "Нет приложения для открытия файла", Toast.LENGTH_SHORT).show()
                                            }
                                        } else {
                                            Toast.makeText(context, "Файл ещё не готов", Toast.LENGTH_SHORT).show()
                                        }
                                    }, enabled = download.status == "Готово") { Text("Открыть") }
                                    TextButton(onClick = {
                                        val manager = context.getSystemService(Context.DOWNLOAD_SERVICE) as DownloadManager
                                        manager.remove(download.id)
                                        refreshDownloads()
                                    }) { Text("Удалить") }
                                }
                            }
                            Divider(color = MaterialTheme.colorScheme.outline.copy(alpha = .2f))
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { refreshDownloads() }) { Text("Обновить") }
            },
            dismissButton = {
                TextButton(onClick = { showDownloads = false }) { Text("Закрыть") }
            }
        )
    }

    if (showSettings) {
        AlertDialog(
            onDismissRequest = { showSettings = false },
            title = { Text("Настройки") },
            text = {
                Column {
                    Text("Поисковая система", fontWeight = FontWeight.SemiBold)
                    listOf(
                        "Google" to UrlResolver.GOOGLE,
                        "Bing" to UrlResolver.BING,
                        "DuckDuckGo" to UrlResolver.DUCKDUCKGO
                    ).forEach { (name, template) ->
                        TextButton(
                            onClick = {
                                searchEngine = template
                                storage.saveSearchEngine(template)
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(if (searchEngine == template) "✓  $name" else name)
                        }
                    }
                    Spacer(Modifier.height(12.dp))
                    Text("Стиль поверхности", fontWeight = FontWeight.SemiBold)
                    listOf("material_you" to "Material You", "liquid_glass" to "Liquid Glass")
                        .forEach { (style, label) ->
                            TextButton(
                                onClick = {
                                    if (style == "liquid_glass" && Build.VERSION.SDK_INT < Build.VERSION_CODES.S) {
                                        Toast.makeText(context, "Liquid Glass требует Android 12 или новее", Toast.LENGTH_SHORT).show()
                                    } else {
                                        uiStyle = style
                                        storage.saveUiStyle(style)
                                    }
                                },
                                modifier = Modifier.fillMaxWidth()
                            ) { Text(if (uiStyle == style) "✓  $label" else label) }
                        }
                    Spacer(Modifier.height(12.dp))
                    Text("Тема оформления", fontWeight = FontWeight.SemiBold)
                    listOf("system" to "Как в системе", "light" to "Светлая", "dark" to "Тёмная")
                        .forEach { (mode, label) ->
                            TextButton(
                                onClick = {
                                    themeMode = mode
                                    storage.saveThemeMode(mode)
                                    onThemeModeChange(mode)
                                },
                                modifier = Modifier.fillMaxWidth()
                            ) { Text(if (themeMode == mode) "✓  $label" else label) }
                        }
                }
            },
            confirmButton = {
                TextButton(onClick = { showSettings = false }) { Text("Готово") }
            }
        )
    }
}

@Composable
private fun HomeContent(
    onSearch: (String) -> Unit,
    onQuickOpen: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier.fillMaxSize().padding(horizontal = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Box(
            Modifier.size(76.dp).clip(RoundedCornerShape(25.dp))
                .background(MaterialTheme.colorScheme.primaryContainer),
            contentAlignment = Alignment.Center
        ) {
            Icon(Icons.Default.Search, contentDescription = null,
                tint = MaterialTheme.colorScheme.onPrimaryContainer, modifier = Modifier.size(36.dp))
        }
        Spacer(Modifier.height(22.dp))
        Text("Открой свой интернет", fontSize = 25.sp, fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onBackground)
        Spacer(Modifier.height(8.dp))
        Text("Ищи информацию или переходи на сайты",
            color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 14.sp)
        Spacer(Modifier.height(28.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            QuickLink("Wikipedia", "https://wikipedia.org", onQuickOpen)
            QuickLink("YouTube", "https://m.youtube.com", onQuickOpen)
        }
        Spacer(Modifier.height(10.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            QuickLink("GitHub", "https://github.com", onQuickOpen)
            QuickLink("DuckDuckGo", "https://duckduckgo.com", onQuickOpen)
        }
    }
}

@Composable
private fun QuickLink(label: String, url: String, onClick: (String) -> Unit) {
    Surface(
        onClick = { onClick(url) },
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceVariant
    ) {
        Text(label, Modifier.padding(horizontal = 17.dp, vertical = 12.dp),
            fontWeight = FontWeight.Medium, fontSize = 13.sp)
    }
}
