package com.example.engine

import android.graphics.Bitmap
import android.net.Uri
import android.webkit.ConsoleMessage
import android.webkit.GeolocationPermissions
import android.webkit.JavascriptInterface
import android.webkit.PermissionRequest
import android.webkit.ValueCallback
import android.webkit.WebChromeClient
import android.webkit.WebResourceError
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import android.webkit.WebView
import android.webkit.WebViewClient
import com.example.data.ExternalLinkPolicy
import com.example.data.ProjectPermissionMode
import java.io.ByteArrayInputStream
import java.io.File
import java.io.FileInputStream
import java.net.URLDecoder
import java.util.UUID

data class WebConsoleEntry(
    val id: String = UUID.randomUUID().toString(),
    val level: String,
    val message: String,
    val sourceId: String,
    val relativeFilePath: String? = null,
    val lineNumber: Int = 0,
    val sourceType: String = "CONSOLE",
    val timestamp: Long = System.currentTimeMillis()
)

enum class WebRuntimeFeature(val label: String) {
    CAMERA("Camera"),
    MICROPHONE("Microphone"),
    LOCATION("Location"),
    NOTIFICATIONS("Notifications"),
    CLIPBOARD("Clipboard")
}

class WebNestConsoleBridge(
    private val projectId: String,
    private val onEntry: (WebConsoleEntry) -> Unit,
    private val onCheckClipboardMode: (() -> ProjectPermissionMode)? = null,
    private val onCheckNotificationMode: (() -> ProjectPermissionMode)? = null,
    private val onRequestFeaturePrompt: ((WebRuntimeFeature, () -> Unit) -> Unit)? = null,
    private val onCopyClipboard: ((String) -> Boolean)? = null,
    private val onReadClipboard: (() -> String)? = null,
    private val onShowNotification: ((String, String) -> Unit)? = null,
    private val onBlobDownload: ((dataUrl: String, mime: String, filename: String) -> Unit)? = null
) {
    @JavascriptInterface
    fun reportError(level: String, message: String, sourceUrl: String?, line: Int, sourceType: String?) {
        val rel = LocalProjectWebViewClient.extractRelativePath(projectId, sourceUrl)
        onEntry(
            WebConsoleEntry(
                level = level.uppercase(),
                message = message,
                sourceId = rel ?: sourceUrl?.substringAfterLast('/')?.substringBefore('?') ?: "script",
                relativeFilePath = rel,
                lineNumber = line.coerceAtLeast(0),
                sourceType = sourceType ?: "JS"
            )
        )
    }

    @JavascriptInterface
    fun writeClipboard(text: String): Boolean {
        return when (onCheckClipboardMode?.invoke() ?: ProjectPermissionMode.OFF) {
            ProjectPermissionMode.ALLOW -> onCopyClipboard?.invoke(text) ?: false
            ProjectPermissionMode.ASK -> {
                onRequestFeaturePrompt?.invoke(WebRuntimeFeature.CLIPBOARD) {
                    onCopyClipboard?.invoke(text)
                }
                false
            }
            ProjectPermissionMode.OFF -> {
                onEntry(
                    WebConsoleEntry(
                        level = "WARNING",
                        message = "Clipboard write blocked by project permission settings",
                        sourceId = "permissions",
                        sourceType = "PERMISSION"
                    )
                )
                false
            }
        }
    }

    @JavascriptInterface
    fun readClipboard(): String {
        return when (onCheckClipboardMode?.invoke() ?: ProjectPermissionMode.OFF) {
            ProjectPermissionMode.ALLOW -> onReadClipboard?.invoke() ?: ""
            ProjectPermissionMode.ASK -> {
                onRequestFeaturePrompt?.invoke(WebRuntimeFeature.CLIPBOARD) {}
                ""
            }
            ProjectPermissionMode.OFF -> ""
        }
    }

    @JavascriptInterface
    fun getNotificationPermission(): String {
        return when (onCheckNotificationMode?.invoke() ?: ProjectPermissionMode.OFF) {
            ProjectPermissionMode.ALLOW -> "granted"
            ProjectPermissionMode.ASK -> "default"
            ProjectPermissionMode.OFF -> "denied"
        }
    }

    @JavascriptInterface
    fun requestNotificationPermission() {
        val mode = onCheckNotificationMode?.invoke() ?: ProjectPermissionMode.OFF
        if (mode == ProjectPermissionMode.ASK) {
            onRequestFeaturePrompt?.invoke(WebRuntimeFeature.NOTIFICATIONS) {}
        }
    }

    @JavascriptInterface
    fun showNotification(title: String, body: String) {
        when (onCheckNotificationMode?.invoke() ?: ProjectPermissionMode.OFF) {
            ProjectPermissionMode.ALLOW -> onShowNotification?.invoke(title, body)
            ProjectPermissionMode.ASK -> onRequestFeaturePrompt?.invoke(WebRuntimeFeature.NOTIFICATIONS) {
                onShowNotification?.invoke(title, body)
            }
            ProjectPermissionMode.OFF -> {
                onEntry(
                    WebConsoleEntry(
                        level = "WARNING",
                        message = "Notification blocked by project permission settings",
                        sourceId = "permissions",
                        sourceType = "PERMISSION"
                    )
                )
            }
        }
    }

    @JavascriptInterface
    fun deliverBlobDownload(dataUrl: String, mime: String, filename: String) {
        onBlobDownload?.invoke(dataUrl, mime, filename)
    }
}

class LocalProjectWebViewClient(
    private val projectId: String,
    private val projectRootDir: File,
    private val strictOfflineSandbox: Boolean,
    private val externalLinkPolicy: ExternalLinkPolicy = ExternalLinkPolicy.ASK,
    private val onPageChanged: (currentRelativePath: String, title: String?) -> Unit,
    private val onResourceOrPageError: ((WebConsoleEntry) -> Unit)? = null,
    private val getPendingRestoreScrollY: (() -> Int?)? = null,
    private val onScrollRestored: (() -> Unit)? = null,
    private val onAskExternalLink: ((String) -> Unit)? = null,
    private val onOpenExternalBrowser: ((String) -> Unit)? = null,
    private val onFirstVisualCommit: (() -> Unit)? = null
) : WebViewClient() {

    private val isolatedHost: String = buildProjectHost(projectId)

    companion object {
        const val VIRTUAL_HOST = "webnest.local"
        const val BRIDGE_NAME = "__WebNestBridge"

        fun buildProjectHost(projectId: String): String {
            val safeId = projectId.lowercase()
                .replace(Regex("[^a-z0-9-]+"), "-")
                .trim('-')
                .ifBlank { "default" }
                .take(48)
            return "proj-$safeId.$VIRTUAL_HOST"
        }

        fun buildProjectOrigin(projectId: String): String {
            return "https://${buildProjectHost(projectId)}"
        }

        fun buildProjectUrl(projectId: String, relativePath: String): String {
            val clean = relativePath.trimStart('/')
            return "${buildProjectOrigin(projectId)}/$clean"
        }

        fun extractRelativePath(projectId: String, rawUrl: String?): String? {
            if (rawUrl.isNullOrBlank()) return null
            val isolatedPrefix = "${buildProjectOrigin(projectId)}/"
            val legacyPrefix = "https://$VIRTUAL_HOST/$projectId/"
            val trimmed = when {
                rawUrl.startsWith(isolatedPrefix) -> rawUrl.removePrefix(isolatedPrefix)
                rawUrl.startsWith(legacyPrefix) -> rawUrl.removePrefix(legacyPrefix)
                else -> return null
            }
            return trimmed
                .substringBefore('?')
                .substringBefore('#')
                .trimStart('/')
                .ifBlank { null }
        }

        fun buildBlobFetchScript(blobUrl: String, mime: String, filename: String): String {
            val safeUrl = JSONObjectQuote(blobUrl)
            val safeMime = JSONObjectQuote(mime)
            val safeName = JSONObjectQuote(filename)
            return """
                (function() {
                  fetch($safeUrl).then(function(r) { return r.blob(); }).then(function(blob) {
                    var reader = new FileReader();
                    reader.onloadend = function() {
                      if (window.$BRIDGE_NAME && reader.result) {
                        window.$BRIDGE_NAME.deliverBlobDownload(String(reader.result), $safeMime, $safeName);
                      }
                    };
                    reader.readAsDataURL(blob);
                  }).catch(function(err) {
                    if (window.$BRIDGE_NAME) {
                      window.$BRIDGE_NAME.reportError('ERROR', 'Blob download failed: ' + err, location.href, 0, 'DOWNLOAD');
                    }
                  });
                })();
            """.trimIndent()
        }

        private fun JSONObjectQuote(value: String): String {
            return org.json.JSONObject.quote(value)
        }

        val ERROR_HOOK_JS = """
            (function() {
              if (window.__webnestHooked) return;
              window.__webnestHooked = true;
              window.addEventListener('error', function(e) {
                try {
                  if (window.$BRIDGE_NAME && e) {
                    var msg = (e.message || 'Uncaught Error');
                    var src = e.filename || (e.target && (e.target.src || e.target.href)) || location.href;
                    var ln = e.lineno || 0;
                    if (!e.message && e.target && (e.target.src || e.target.href)) {
                      msg = 'Failed to load resource: ' + (e.target.src || e.target.href);
                    }
                    window.$BRIDGE_NAME.reportError('ERROR', String(msg), String(src), Number(ln) || 0, 'JS');
                  }
                } catch (_) {}
              }, true);
              window.addEventListener('unhandledrejection', function(e) {
                try {
                  if (window.$BRIDGE_NAME) {
                    var reason = (e && e.reason) ? (e.reason.stack || e.reason.message || String(e.reason)) : 'Unhandled Promise Rejection';
                    window.$BRIDGE_NAME.reportError('ERROR', 'Unhandled Promise: ' + reason, location.href, 0, 'PROMISE');
                  }
                } catch (_) {}
              });
              try {
                if (navigator.clipboard && window.$BRIDGE_NAME) {
                  var origWrite = navigator.clipboard.writeText ? navigator.clipboard.writeText.bind(navigator.clipboard) : null;
                  navigator.clipboard.writeText = function(txt) {
                    var ok = window.$BRIDGE_NAME.writeClipboard(String(txt || ''));
                    if (ok) return Promise.resolve();
                    if (origWrite) return origWrite(txt).catch(function() { return Promise.reject(new Error('Clipboard blocked')); });
                    return Promise.reject(new Error('Clipboard permission required'));
                  };
                  navigator.clipboard.readText = function() {
                    return Promise.resolve(String(window.$BRIDGE_NAME.readClipboard() || ''));
                  };
                }
              } catch (_) {}
              try {
                if (window.$BRIDGE_NAME) {
                  var WebNestNotification = function(title, opts) {
                    window.$BRIDGE_NAME.showNotification(String(title || ''), String((opts && opts.body) || ''));
                  };
                  Object.defineProperty(WebNestNotification, 'permission', {
                    get: function() { return String(window.$BRIDGE_NAME.getNotificationPermission() || 'denied'); }
                  });
                  WebNestNotification.requestPermission = function(cb) {
                    window.$BRIDGE_NAME.requestNotificationPermission();
                    var p = String(window.$BRIDGE_NAME.getNotificationPermission() || 'denied');
                    if (typeof cb === 'function') cb(p);
                    return Promise.resolve(p);
                  };
                  window.Notification = WebNestNotification;
                }
              } catch (_) {}
            })();
        """.trimIndent()
    }

    override fun shouldInterceptRequest(
        view: WebView?,
        request: WebResourceRequest?
    ): WebResourceResponse? {
        val url = request?.url ?: return null
        val host = url.host?.lowercase() ?: ""

        if (host == isolatedHost) {
            return serveLocalProjectFile(url)
        }

        // Strict origin isolation: block cross-project WebNest virtual origins
        if (host == VIRTUAL_HOST || host.endsWith(".$VIRTUAL_HOST")) {
            return createErrorResponse(403, "Cross-project origin access blocked.")
        }

        if (strictOfflineSandbox && (url.scheme == "http" || url.scheme == "https")) {
            onResourceOrPageError?.invoke(
                WebConsoleEntry(
                    level = "WARNING",
                    message = "Blocked external request in Offline Sandbox: $url",
                    sourceId = url.host ?: "external",
                    relativeFilePath = null,
                    lineNumber = 0,
                    sourceType = "HTTP"
                )
            )
            return WebResourceResponse(
                "text/plain",
                "UTF-8",
                403,
                "Offline Sandbox Blocked",
                mapOf("Access-Control-Allow-Origin" to "*"),
                ByteArrayInputStream("Blocked by WebNest Offline Sandbox Mode.".toByteArray())
            )
        }

        return super.shouldInterceptRequest(view, request)
    }

    override fun shouldOverrideUrlLoading(view: WebView?, request: WebResourceRequest?): Boolean {
        val url = request?.url ?: return false
        val host = url.host?.lowercase() ?: ""
        if (host == isolatedHost) {
            return false
        }
        if (host == VIRTUAL_HOST || host.endsWith(".$VIRTUAL_HOST")) {
            return true
        }
        val scheme = url.scheme?.lowercase() ?: ""
        if (scheme in setOf("http", "https", "mailto", "tel")) {
            when (externalLinkPolicy) {
                ExternalLinkPolicy.BLOCK -> {
                    onResourceOrPageError?.invoke(
                        WebConsoleEntry(
                            level = "WARNING",
                            message = "Blocked external link: $url",
                            sourceId = host.ifBlank { scheme },
                            sourceType = "LINK"
                        )
                    )
                }
                ExternalLinkPolicy.OPEN_BROWSER -> {
                    onOpenExternalBrowser?.invoke(url.toString())
                }
                ExternalLinkPolicy.ASK -> {
                    onAskExternalLink?.invoke(url.toString())
                }
            }
        }
        return true
    }

    override fun onPageStarted(view: WebView?, url: String?, favicon: Bitmap?) {
        super.onPageStarted(view, url, favicon)
        view?.evaluateJavascript(ERROR_HOOK_JS, null)
    }

    override fun onPageCommitVisible(view: WebView?, url: String?) {
        super.onPageCommitVisible(view, url)
        onFirstVisualCommit?.invoke()
    }

    override fun onPageFinished(view: WebView?, url: String?) {
        super.onPageFinished(view, url)
        view?.evaluateJavascript(ERROR_HOOK_JS, null)
        onFirstVisualCommit?.invoke()
        val scrollY = getPendingRestoreScrollY?.invoke()
        if (scrollY != null && scrollY > 0) {
            view?.evaluateJavascript("window.scrollTo(0, $scrollY);", null)
            onScrollRestored?.invoke()
        }
        if (url != null) {
            val relative = extractRelativePath(projectId, url) ?: url
            onPageChanged(relative, view?.title)
        }
    }

    override fun onReceivedHttpError(
        view: WebView?,
        request: WebResourceRequest?,
        errorResponse: WebResourceResponse?
    ) {
        super.onReceivedHttpError(view, request, errorResponse)
        val status = errorResponse?.statusCode ?: return
        if (status >= 400) {
            val reqUrl = request?.url?.toString() ?: ""
            val rel = extractRelativePath(projectId, reqUrl)
            onResourceOrPageError?.invoke(
                WebConsoleEntry(
                    level = "ERROR",
                    message = "HTTP $status loading ${rel ?: reqUrl}",
                    sourceId = rel ?: reqUrl.substringAfterLast('/'),
                    relativeFilePath = rel,
                    lineNumber = 0,
                    sourceType = "HTTP"
                )
            )
        }
    }

    override fun onReceivedError(
        view: WebView?,
        request: WebResourceRequest?,
        error: WebResourceError?
    ) {
        super.onReceivedError(view, request, error)
        val reqUrl = request?.url?.toString() ?: ""
        val desc = error?.description?.toString() ?: "Resource load error"
        val rel = extractRelativePath(projectId, reqUrl)
        onResourceOrPageError?.invoke(
            WebConsoleEntry(
                level = "ERROR",
                message = "$desc ($reqUrl)",
                sourceId = rel ?: reqUrl.substringAfterLast('/'),
                relativeFilePath = rel,
                lineNumber = 0,
                sourceType = "HTTP"
            )
        )
    }

    private fun serveLocalProjectFile(uri: Uri): WebResourceResponse {
        try {
            val rawPath = URLDecoder.decode(uri.path ?: "", "UTF-8").trimStart('/')
            val expectedPrefix = "$projectId/"
            val relativeWithinProject = when {
                rawPath == projectId -> "index.html"
                rawPath.startsWith(expectedPrefix) -> rawPath.removePrefix(expectedPrefix).ifBlank { "index.html" }
                else -> rawPath.ifBlank { "index.html" }
            }

            var targetFile = File(projectRootDir, relativeWithinProject)
            if (targetFile.exists() && targetFile.isDirectory) {
                targetFile = File(targetFile, "index.html")
            }

            val canonicalRoot = projectRootDir.canonicalPath
            val canonicalTarget = targetFile.canonicalPath
            if (!canonicalTarget.startsWith(canonicalRoot)) {
                return createErrorResponse(403, "Forbidden path access")
            }

            if (!targetFile.exists() || !targetFile.isFile) {
                onResourceOrPageError?.invoke(
                    WebConsoleEntry(
                        level = "ERROR",
                        message = "404 Not Found: $relativeWithinProject",
                        sourceId = relativeWithinProject,
                        relativeFilePath = relativeWithinProject,
                        lineNumber = 0,
                        sourceType = "HTTP"
                    )
                )
                return createErrorResponse(404, "Resource not found: $relativeWithinProject")
            }

            val mimeType = resolveMimeType(targetFile.extension.lowercase())
            val headers = mapOf(
                "Access-Control-Allow-Origin" to "*",
                "Access-Control-Allow-Methods" to "GET, HEAD, OPTIONS",
                "Cache-Control" to "no-store, no-cache, must-revalidate"
            )

            return WebResourceResponse(
                mimeType,
                if (mimeType.startsWith("text/") || mimeType == "application/javascript" || mimeType == "application/json") "UTF-8" else null,
                200,
                "OK",
                headers,
                FileInputStream(targetFile)
            )
        } catch (e: Exception) {
            return createErrorResponse(500, "Local server error: ${e.message}")
        }
    }

    private fun createErrorResponse(statusCode: Int, message: String): WebResourceResponse {
        val html = """
            <!DOCTYPE html>
            <html>
            <head>
                <meta name="viewport" content="width=device-width, initial-scale=1.0">
                <style>
                    body { background:#080D1A; color:#E2E8F0; font-family:system-ui,sans-serif; padding:32px; text-align:center; }
                    .card { background:#111A2E; border:1px solid #1E293B; border-radius:16px; padding:24px; max-width:420px; margin:40px auto; }
                    h2 { color:#FB7185; margin-top:0; }
                    code { color:#38BDF8; background:#0B1021; padding:4px 8px; border-radius:6px; }
                </style>
            </head>
            <body>
                <div class="card">
                    <h2>HTTP $statusCode</h2>
                    <p>$message</p>
                </div>
            </body>
            </html>
        """.trimIndent()
        return WebResourceResponse(
            "text/html",
            "UTF-8",
            statusCode,
            "Error",
            mapOf("Access-Control-Allow-Origin" to "*"),
            ByteArrayInputStream(html.toByteArray(Charsets.UTF_8))
        )
    }

    private fun resolveMimeType(ext: String): String {
        return when (ext) {
            "html", "htm" -> "text/html"
            "css" -> "text/css"
            "js", "mjs" -> "application/javascript"
            "json", "map" -> "application/json"
            "svg" -> "image/svg+xml"
            "png" -> "image/png"
            "jpg", "jpeg" -> "image/jpeg"
            "webp" -> "image/webp"
            "gif" -> "image/gif"
            "ico" -> "image/x-icon"
            "woff2" -> "font/woff2"
            "woff" -> "font/woff"
            "ttf" -> "font/ttf"
            "otf" -> "font/otf"
            "mp3" -> "audio/mpeg"
            "wav" -> "audio/wav"
            "ogg" -> "audio/ogg"
            "mp4" -> "video/mp4"
            "webm" -> "video/webm"
            "wasm" -> "application/wasm"
            "xml" -> "application/xml"
            "txt", "md" -> "text/plain"
            else -> "application/octet-stream"
        }
    }
}

class LocalProjectChromeClient(
    private val projectId: String,
    private val onProgressChanged: (Int) -> Unit,
    private val onConsoleLogged: (WebConsoleEntry) -> Unit,
    private val onWebPermissionRequest: ((PermissionRequest) -> Unit)? = null,
    private val onGeolocationPermissionRequest: ((origin: String, callback: GeolocationPermissions.Callback) -> Unit)? = null,
    private val onOpenFileChooser: ((ValueCallback<Array<Uri>>, FileChooserParams?) -> Boolean)? = null
) : WebChromeClient() {

    override fun onProgressChanged(view: WebView?, newProgress: Int) {
        super.onProgressChanged(view, newProgress)
        onProgressChanged(newProgress)
    }

    override fun onConsoleMessage(consoleMessage: ConsoleMessage?): Boolean {
        if (consoleMessage != null) {
            val rawSource = consoleMessage.sourceId()
            val rel = LocalProjectWebViewClient.extractRelativePath(projectId, rawSource)
            onConsoleLogged(
                WebConsoleEntry(
                    level = consoleMessage.messageLevel()?.name ?: "LOG",
                    message = consoleMessage.message() ?: "",
                    sourceId = rel ?: rawSource?.substringAfterLast('/')?.substringBefore('?') ?: "script",
                    relativeFilePath = rel,
                    lineNumber = consoleMessage.lineNumber(),
                    sourceType = "CONSOLE"
                )
            )
        }
        return true
    }

    override fun onPermissionRequest(request: PermissionRequest?) {
        if (request == null) return
        if (onWebPermissionRequest != null) {
            onWebPermissionRequest.invoke(request)
        } else {
            request.deny()
        }
    }

    override fun onGeolocationPermissionsShowPrompt(
        origin: String?,
        callback: GeolocationPermissions.Callback?
    ) {
        if (origin != null && callback != null) {
            if (onGeolocationPermissionRequest != null) {
                onGeolocationPermissionRequest.invoke(origin, callback)
            } else {
                callback.invoke(origin, false, false)
            }
        }
    }

    override fun onShowFileChooser(
        webView: WebView?,
        filePathCallback: ValueCallback<Array<Uri>>?,
        fileChooserParams: FileChooserParams?
    ): Boolean {
        if (filePathCallback == null) return false
        return onOpenFileChooser?.invoke(filePathCallback, fileChooserParams) ?: false
    }
}
