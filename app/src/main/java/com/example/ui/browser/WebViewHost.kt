package com.example.ui.browser

import android.annotation.SuppressLint
import android.app.DownloadManager
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.net.Uri
import android.os.Environment
import android.view.ViewGroup
import android.webkit.CookieManager
import android.webkit.URLUtil
import android.webkit.WebChromeClient
import android.webkit.WebResourceError
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.viewinterop.AndroidView
import com.example.data.DownloadStatus
import com.example.data.TabUiModel
import com.example.data.UrlUtils
import kotlinx.coroutines.flow.SharedFlow

/**
 * Pool holder keeping live WebView instances keyed by `tabId` so switching tabs
 * preserves scroll offset, DOM state, and back-forward history without reloading.
 * On tab close, private session end, or profile switch, instances are destroyed immediately.
 */
class WebViewPool {
    private val views = mutableMapOf<String, WebView>()

    fun get(tabId: String): WebView? = views[tabId]

    fun put(tabId: String, webView: WebView) {
        views[tabId] = webView
    }

    fun destroy(tabId: String) {
        views.remove(tabId)?.let { view ->
            runCatching {
                (view.parent as? ViewGroup)?.removeView(view)
                view.stopLoading()
                view.loadUrl("about:blank")
                view.clearHistory()
                view.removeAllViews()
                view.destroy()
            }
        }
    }

    fun destroyAll() {
        val keys = views.keys.toList()
        keys.forEach { destroy(it) }
    }
}

@SuppressLint("SetJavaScriptEnabled")
@Composable
fun WebViewHost(
    tab: TabUiModel,
    textZoomPercent: Int,
    commands: SharedFlow<WebViewCommand>,
    onPageStarted: (tabId: String, url: String) -> Unit,
    onProgressChanged: (tabId: String, progress: Int) -> Unit,
    onPageFinished: (tabId: String, url: String, title: String, canGoBack: Boolean, canGoForward: Boolean) -> Unit,
    onTitleReceived: (tabId: String, title: String) -> Unit,
    onError: (tabId: String, description: String) -> Unit,
    onFindResult: (activeMatchOrdinal: Int, numberOfMatches: Int) -> Unit,
    onDownloadStarted: (fileName: String, url: String, mimeType: String, sizeBytes: Long, systemId: Long, status: DownloadStatus) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val pool = remember { WebViewPool() }
    val desktopUserAgent = remember {
        "Mozilla/5.0 (X11; Linux x86_64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/128.0.0.0 Safari/537.36"
    }

    DisposableEffect(Unit) {
        onDispose { pool.destroyAll() }
    }

    LaunchedEffect(commands) {
        commands.collect { cmd ->
            when (cmd) {
                is WebViewCommand.LoadUrl -> pool.get(cmd.tabId)?.loadUrl(cmd.url)
                is WebViewCommand.Reload -> pool.get(cmd.tabId)?.reload()
                is WebViewCommand.Stop -> pool.get(cmd.tabId)?.stopLoading()
                is WebViewCommand.GoBack -> pool.get(cmd.tabId)?.let { if (it.canGoBack()) it.goBack() }
                is WebViewCommand.GoForward -> pool.get(cmd.tabId)?.let { if (it.canGoForward()) it.goForward() }
                is WebViewCommand.FindAll -> pool.get(cmd.tabId)?.findAllAsync(cmd.query)
                is WebViewCommand.FindNext -> pool.get(cmd.tabId)?.findNext(cmd.forward)
                is WebViewCommand.ClearFind -> pool.get(cmd.tabId)?.clearMatches()
                is WebViewCommand.DestroyTab -> pool.destroy(cmd.tabId)
                is WebViewCommand.DestroyAll -> pool.destroyAll()
            }
        }
    }

    AndroidView(
        modifier = modifier,
        factory = { ctx ->
            createOrReuseWebView(
                ctx = ctx,
                pool = pool,
                tab = tab,
                textZoomPercent = textZoomPercent,
                desktopUserAgent = desktopUserAgent,
                onPageStarted = onPageStarted,
                onProgressChanged = onProgressChanged,
                onPageFinished = onPageFinished,
                onTitleReceived = onTitleReceived,
                onError = onError,
                onFindResult = onFindResult,
                onDownloadStarted = onDownloadStarted
            )
        },
        update = { webView ->
            val currentTabId = webView.tag as? String
            val activeView = if (currentTabId == tab.id) {
                webView
            } else {
                // Swap child isn't done here directly; AndroidView uses factory once per key.
                // We rely on androidx.compose.runtime.key(tab.id) at the call site.
                webView
            }

            applyWebSettings(
                webView = activeView,
                isPrivate = tab.isPrivate,
                desktopSite = tab.desktopSite,
                textZoomPercent = textZoomPercent,
                desktopUserAgent = desktopUserAgent
            )

            if (!tab.isNewTab && activeView.url.isNullOrBlank()) {
                activeView.loadUrl(tab.url)
            }
        }
    )
}

@SuppressLint("SetJavaScriptEnabled")
private fun createOrReuseWebView(
    ctx: Context,
    pool: WebViewPool,
    tab: TabUiModel,
    textZoomPercent: Int,
    desktopUserAgent: String,
    onPageStarted: (String, String) -> Unit,
    onProgressChanged: (String, Int) -> Unit,
    onPageFinished: (String, String, String, Boolean, Boolean) -> Unit,
    onTitleReceived: (String, String) -> Unit,
    onError: (String, String) -> Unit,
    onFindResult: (Int, Int) -> Unit,
    onDownloadStarted: (String, String, String, Long, Long, DownloadStatus) -> Unit
): WebView {
    pool.get(tab.id)?.let { existing ->
        (existing.parent as? ViewGroup)?.removeView(existing)
        return existing
    }

    return WebView(ctx).apply {
        tag = tab.id
        layoutParams = ViewGroup.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT,
            ViewGroup.LayoutParams.MATCH_PARENT
        )

        applyWebSettings(
            webView = this,
            isPrivate = tab.isPrivate,
            desktopSite = tab.desktopSite,
            textZoomPercent = textZoomPercent,
            desktopUserAgent = desktopUserAgent
        )

        CookieManager.getInstance().setAcceptCookie(!tab.isPrivate)
        CookieManager.getInstance().setAcceptThirdPartyCookies(this, !tab.isPrivate)

        setFindListener { activeMatchOrdinal, numberOfMatches, _ ->
            onFindResult(activeMatchOrdinal, numberOfMatches)
        }

        webChromeClient = object : WebChromeClient() {
            override fun onProgressChanged(view: WebView?, newProgress: Int) {
                onProgressChanged(tab.id, newProgress)
            }

            override fun onReceivedTitle(view: WebView?, title: String?) {
                if (!title.isNullOrBlank()) onTitleReceived(tab.id, title)
            }
        }

        webViewClient = object : WebViewClient() {
            override fun shouldOverrideUrlLoading(view: WebView?, request: WebResourceRequest?): Boolean {
                val uri = request?.url ?: return false
                val scheme = uri.scheme?.lowercase() ?: return false
                val host = uri.host?.lowercase().orEmpty()
                val path = uri.path?.lowercase().orEmpty()

                // Launch native Play Store when opening an app listing or market:// URI
                if (scheme == "market") {
                    val launched = runCatching {
                        ctx.startActivity(
                            Intent(Intent.ACTION_VIEW, uri).apply { setPackage("com.android.vending") }
                        )
                    }.isSuccess || runCatching {
                        ctx.startActivity(Intent(Intent.ACTION_VIEW, uri))
                    }.isSuccess
                    if (!launched) {
                        val idParam = uri.getQueryParameter("id")
                        val fallbackUrl = if (!idParam.isNullOrBlank()) {
                            "https://play.google.com/store/apps/details?id=$idParam"
                        } else {
                            "https://play.google.com/store/apps"
                        }
                        view?.loadUrl(fallbackUrl)
                    }
                    return true
                }

                // Handle intent:// deep links safely with browser_fallback_url fallback
                if (scheme == "intent") {
                    runCatching {
                        val parsed = Intent.parseUri(uri.toString(), Intent.URI_INTENT_SCHEME)
                        if (parsed.resolveActivity(ctx.packageManager) != null) {
                            ctx.startActivity(parsed)
                        } else {
                            val fallbackUrl = parsed.getStringExtra("browser_fallback_url")
                            if (!fallbackUrl.isNullOrBlank()) {
                                view?.loadUrl(fallbackUrl)
                            } else if (!parsed.`package`.isNullOrBlank()) {
                                val marketUri = Uri.parse("market://details?id=${parsed.`package`}")
                                ctx.startActivity(Intent(Intent.ACTION_VIEW, marketUri))
                            }
                        }
                    }
                    return true
                }

                // Hand off direct Play Store app detail links to native Play Store app when installed
                if ((scheme == "http" || scheme == "https") &&
                    host == "play.google.com" &&
                    path.startsWith("/store/apps/details")
                ) {
                    val appId = uri.getQueryParameter("id")
                    if (!appId.isNullOrBlank()) {
                        val marketIntent = Intent(
                            Intent.ACTION_VIEW,
                            Uri.parse("market://details?id=$appId")
                        ).setPackage("com.android.vending")
                        if (marketIntent.resolveActivity(ctx.packageManager) != null) {
                            ctx.startActivity(marketIntent)
                            return true
                        }
                    }
                }

                return if (scheme == "http" || scheme == "https" || scheme == "about") {
                    false
                } else {
                    runCatching {
                        ctx.startActivity(Intent(Intent.ACTION_VIEW, uri))
                    }
                    true
                }
            }

            override fun onPageStarted(view: WebView?, url: String?, favicon: Bitmap?) {
                if (!url.isNullOrBlank() && url != "about:blank") {
                    onPageStarted(tab.id, url)
                }
            }

            override fun onPageFinished(view: WebView?, url: String?) {
                if (url.isNullOrBlank() || url == "about:blank") return
                if (!tab.isPrivate) {
                    runCatching { CookieManager.getInstance().flush() }
                }
                onPageFinished(
                    tab.id,
                    url,
                    view?.title.orEmpty(),
                    view?.canGoBack() ?: false,
                    view?.canGoForward() ?: false
                )
            }

            override fun onReceivedError(
                view: WebView?,
                request: WebResourceRequest?,
                error: WebResourceError?
            ) {
                if (request?.isForMainFrame == true) {
                    val desc = error?.description?.toString()
                        ?: "This page couldn't be loaded."
                    onError(tab.id, desc)
                }
            }

            override fun onReceivedHttpError(
                view: WebView?,
                request: WebResourceRequest?,
                errorResponse: WebResourceResponse?
            ) {
                if (request?.isForMainFrame == true && errorResponse != null) {
                    val code = errorResponse.statusCode
                    if (code >= 400 && (code == 403 || code == 404 || code >= 500)) {
                        // Only interrupt on hard blocks/errors if page can't render
                        val reason = errorResponse.reasonPhrase?.takeIf { it.isNotBlank() } ?: "Error $code"
                        if (code == 403 || code == 406) {
                            onError(tab.id, "This site blocked embedded viewing ($code $reason).")
                        }
                    }
                }
            }
        }

        setDownloadListener { url, userAgent, contentDisposition, mimeType, contentLength ->
            val fileName = URLUtil.guessFileName(url, contentDisposition, mimeType)
            val safeMime = when {
                fileName.endsWith(".apk", ignoreCase = true) ->
                    "application/vnd.android.package-archive"
                mimeType.isNotBlank() -> mimeType
                else -> "application/octet-stream"
            }
            try {
                val request = DownloadManager.Request(Uri.parse(url)).apply {
                    setMimeType(safeMime)
                    addRequestHeader("User-Agent", userAgent)
                    setTitle(fileName)
                    setDescription("Downloading via Aura")
                    setNotificationVisibility(DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED)
                    setDestinationInExternalPublicDir(Environment.DIRECTORY_DOWNLOADS, fileName)
                }
                val dm = ctx.getSystemService(Context.DOWNLOAD_SERVICE) as DownloadManager
                val downloadId = dm.enqueue(request)
                onDownloadStarted(fileName, url, safeMime, contentLength.coerceAtLeast(0L), downloadId, DownloadStatus.COMPLETED)
            } catch (_: Exception) {
                onDownloadStarted(fileName, url, safeMime, contentLength.coerceAtLeast(0L), -1L, DownloadStatus.FAILED)
            }
        }

        pool.put(tab.id, this)
        if (!tab.isNewTab && tab.url != UrlUtils.NEW_TAB_URL) {
            loadUrl(tab.url)
        }
    }
}

@SuppressLint("SetJavaScriptEnabled")
private fun applyWebSettings(
    webView: WebView,
    isPrivate: Boolean,
    desktopSite: Boolean,
    textZoomPercent: Int,
    desktopUserAgent: String
) {
    webView.settings.apply {
        javaScriptEnabled = true
        domStorageEnabled = !isPrivate
        databaseEnabled = !isPrivate
        cacheMode = if (isPrivate) WebSettings.LOAD_NO_CACHE else WebSettings.LOAD_DEFAULT
        setSupportZoom(true)
        builtInZoomControls = true
        displayZoomControls = false
        useWideViewPort = true
        loadWithOverviewMode = true
        textZoom = textZoomPercent.coerceIn(75, 150)
        mixedContentMode = WebSettings.MIXED_CONTENT_COMPATIBILITY_MODE
        val defaultUa = WebSettings.getDefaultUserAgent(webView.context)
        userAgentString = if (desktopSite) desktopUserAgent else defaultUa
    }
}
