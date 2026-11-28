package com.example.engine

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.net.NetworkRequest
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.util.Base64
import android.widget.Toast
import androidx.core.app.NotificationCompat
import com.example.MainActivity
import com.example.R
import com.example.data.TunnelProvider
import com.example.data.WebNestDatabase
import com.example.data.WebProjectEntity
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.BufferedInputStream
import java.io.BufferedOutputStream
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileInputStream
import java.io.InputStream
import java.net.Inet4Address
import java.net.InetAddress
import java.net.NetworkInterface
import java.net.ServerSocket
import java.net.Socket
import java.net.URLDecoder
import java.net.URLEncoder
import java.security.MessageDigest
import java.util.Locale
import java.util.concurrent.atomic.AtomicLong

enum class ClientAccessSource(val label: String) {
    LOCAL("Local"),
    WIFI("Wi-Fi"),
    ONLINE("Online")
}

data class ServerRequestLog(
    val id: Long,
    val timestampMs: Long,
    val method: String,
    val path: String,
    val statusCode: Int,
    val responseBytes: Long,
    val durationMs: Long,
    val source: ClientAccessSource
)

data class ServerRuntimeConfig(
    val corsEnabled: Boolean = true,
    val custom404Html: String = "",
    val autoStopMinutes: Int = 0,
    val wifiPinEnabled: Boolean = false,
    val wifiPin: String = "",
    val liveReloadEnabled: Boolean = true,
    val remoteConsoleEnabled: Boolean = false,
    val shareOnlineProvider: TunnelProvider = TunnelProvider.AUTO,
    val shareOnlineAutoOffMinutes: Int = 60,
    val shareOnlinePasswordEnabled: Boolean = false,
    val shareOnlinePassword: String = "",
    val maxLogCount: Int = 500,
    val showNotificationActions: Boolean = true
)

@androidx.compose.runtime.Immutable
data class LocalServerStatus(
    val isRunning: Boolean = false,
    val port: Int = 8080,
    val allowLan: Boolean = false,
    val lanIp: String? = null,
    val errorMessage: String? = null,
    val autoStopRemainingSeconds: Int? = null
)

class LocalHttpServerService : Service() {

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var serverSocket: ServerSocket? = null
    private var acceptJob: Job? = null

    private var tunnelProxySocket: ServerSocket? = null
    private var tunnelProxyAcceptJob: Job? = null
    private var tunnelJob: Job? = null
    private val tunnelManager = SshReverseTunnelManager()

    private var serverAutoStopJob: Job? = null
    private var tunnelAutoOffJob: Job? = null
    private var configWatcherJob: Job? = null

    @Volatile
    private var tunnelDesiredActive: Boolean = false
    @Volatile
    private var lastAutoStopConfigMinutes: Int = -1
    @Volatile
    private var cachedRemoteConsoleJs: ByteArray? = null

    private var networkCallback: ConnectivityManager.NetworkCallback? = null
    private var lastNetworkKey: String? = null
    private var networkReconnectJob: Job? = null

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        configWatcherJob = serviceScope.launch {
            var lastConfig = _runtimeConfig.value
            _runtimeConfig.collectLatest { cfg ->
                if (_serverStatus.value.isRunning && cfg.autoStopMinutes != lastAutoStopConfigMinutes) {
                    startOrResetServerAutoStopTimer(cfg.autoStopMinutes)
                }
                if (tunnelDesiredActive && cfg.shareOnlineAutoOffMinutes != lastConfig.shareOnlineAutoOffMinutes) {
                    startOrResetTunnelAutoOffTimer(cfg.shareOnlineAutoOffMinutes)
                }
                lastConfig = cfg
            }
        }
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_STOP -> {
                stopShareOnlineInternal()
                stopEmbeddedServer()
                stopForeground(STOP_FOREGROUND_REMOVE)
                stopSelf()
                return START_NOT_STICKY
            }
            ACTION_START -> {
                val requestedPort = intent.getIntExtra(EXTRA_PORT, _serverStatus.value.port.takeIf { it > 0 } ?: 8080)
                val allowLan = intent.getBooleanExtra(EXTRA_ALLOW_LAN, _serverStatus.value.allowLan)
                startEmbeddedServer(requestedPort, allowLan)
            }
            ACTION_START_TUNNEL -> {
                val requestedPort = intent.getIntExtra(EXTRA_PORT, _serverStatus.value.port.takeIf { it > 0 } ?: 8080)
                val allowLan = intent.getBooleanExtra(EXTRA_ALLOW_LAN, _serverStatus.value.allowLan)
                startShareOnlineFlow(requestedPort, allowLan)
            }
            ACTION_STOP_TUNNEL -> {
                stopShareOnlineInternal()
                refreshForegroundNotification()
            }
            ACTION_COPY_LINK -> {
                copyActiveLinkFromNotification()
            }
        }
        return START_STICKY
    }

    private fun startEmbeddedServer(
        requestedPort: Int,
        allowLan: Boolean,
        onReady: ((Int) -> Unit)? = null
    ) {
        stopEmbeddedServer(keepTunnel = true)

        serviceScope.launch {
            try {
                val bindAddress = if (allowLan) {
                    InetAddress.getByName("0.0.0.0")
                } else {
                    InetAddress.getByName("127.0.0.1")
                }

                val socket = bindWithFallback(requestedPort, bindAddress)
                serverSocket = socket
                val actualPort = socket.localPort
                val lanIp = if (allowLan) getDeviceLanIpAddress() else null

                _serverStatus.value = LocalServerStatus(
                    isRunning = true,
                    port = actualPort,
                    allowLan = allowLan,
                    lanIp = lanIp,
                    errorMessage = null
                )

                startOrResetServerAutoStopTimer(_runtimeConfig.value.autoStopMinutes)
                promoteToForeground()

                acceptJob = launch {
                    while (isActive && !socket.isClosed) {
                        val client = runCatching { socket.accept() }.getOrNull() ?: break
                        val source = if (!client.inetAddress.isLoopbackAddress) {
                            ClientAccessSource.WIFI
                        } else {
                            ClientAccessSource.LOCAL
                        }
                        launch { handleClientSocket(client, actualPort, source) }
                    }
                }
                onReady?.invoke(actualPort)
            } catch (e: Exception) {
                _serverStatus.value = LocalServerStatus(
                    isRunning = false,
                    port = requestedPort,
                    allowLan = allowLan,
                    lanIp = null,
                    errorMessage = e.message ?: "Failed to bind local port $requestedPort",
                    autoStopRemainingSeconds = null
                )
                if (!tunnelDesiredActive) {
                    stopSelf()
                }
            }
        }
    }

    private fun startShareOnlineFlow(requestedPort: Int, allowLan: Boolean) {
        tunnelDesiredActive = true
        registerNetworkCallbackIfNeeded()

        if (!_serverStatus.value.isRunning || serverSocket?.isClosed != false) {
            startEmbeddedServer(requestedPort, allowLan) {
                launchTunnelConnection()
            }
        } else {
            promoteToForeground()
            launchTunnelConnection()
        }
    }

    private fun launchTunnelConnection() {
        tunnelJob?.cancel()
        runCatching { tunnelProxyAcceptJob?.cancel() }
        runCatching { tunnelProxySocket?.close() }
        tunnelProxySocket = null
        tunnelManager.stopTunnel()

        tunnelJob = serviceScope.launch {
            try {
                val proxySocket = ServerSocket(0, 50, InetAddress.getByName("127.0.0.1")).apply {
                    reuseAddress = true
                }
                tunnelProxySocket = proxySocket
                val proxyPort = proxySocket.localPort
                val activeHttpPort = _serverStatus.value.port.takeIf { it > 0 } ?: 8080

                tunnelProxyAcceptJob = launch {
                    while (isActive && !proxySocket.isClosed) {
                        val client = runCatching { proxySocket.accept() }.getOrNull() ?: break
                        launch { handleClientSocket(client, activeHttpPort, ClientAccessSource.ONLINE) }
                    }
                }

                val cfg = _runtimeConfig.value
                _onlineTunnelStatus.value = OnlineTunnelStatus(
                    state = OnlineTunnelState.CONNECTING,
                    activeProvider = cfg.shareOnlineProvider
                )
                refreshForegroundNotification()

                tunnelManager.startTunnel(
                    scope = this,
                    localProxyPort = proxyPort,
                    preferredProvider = cfg.shareOnlineProvider,
                    onStatusUpdate = { status ->
                        _onlineTunnelStatus.value = status
                        if (status.state == OnlineTunnelState.ONLINE) {
                            startOrResetTunnelAutoOffTimer(_runtimeConfig.value.shareOnlineAutoOffMinutes)
                        } else if (status.state == OnlineTunnelState.ERROR) {
                            tunnelAutoOffJob?.cancel()
                            tunnelAutoOffJob = null
                        }
                        refreshForegroundNotification()
                    },
                    onUnexpectedDrop = { reason ->
                        if (tunnelDesiredActive) {
                            _onlineTunnelStatus.value = OnlineTunnelStatus(
                                state = OnlineTunnelState.ERROR,
                                activeProvider = _onlineTunnelStatus.value.activeProvider,
                                errorMessage = reason
                            )
                            refreshForegroundNotification()
                        }
                    }
                )
            } catch (e: Exception) {
                if (tunnelDesiredActive) {
                    _onlineTunnelStatus.value = OnlineTunnelStatus(
                        state = OnlineTunnelState.ERROR,
                        activeProvider = _runtimeConfig.value.shareOnlineProvider,
                        errorMessage = e.message ?: "Failed to start Share Online tunnel"
                    )
                    refreshForegroundNotification()
                }
            }
        }
    }

    private fun stopShareOnlineInternal() {
        tunnelDesiredActive = false
        unregisterNetworkCallback()
        networkReconnectJob?.cancel()
        networkReconnectJob = null
        tunnelAutoOffJob?.cancel()
        tunnelAutoOffJob = null
        tunnelJob?.cancel()
        tunnelJob = null
        tunnelProxyAcceptJob?.cancel()
        tunnelProxyAcceptJob = null
        runCatching { tunnelProxySocket?.close() }
        tunnelProxySocket = null
        tunnelManager.stopTunnel()
        _onlineTunnelStatus.value = OnlineTunnelStatus(state = OnlineTunnelState.OFF)
    }

    private fun startOrResetServerAutoStopTimer(minutes: Int) {
        lastAutoStopConfigMinutes = minutes
        serverAutoStopJob?.cancel()
        serverAutoStopJob = null
        if (minutes <= 0) {
            _serverStatus.value = _serverStatus.value.copy(autoStopRemainingSeconds = null)
            return
        }
        serverAutoStopJob = serviceScope.launch {
            var remaining = minutes * 60
            while (isActive && remaining > 0) {
                _serverStatus.value = _serverStatus.value.copy(autoStopRemainingSeconds = remaining)
                delay(1000L)
                remaining--
            }
            if (isActive) {
                stopShareOnlineInternal()
                stopEmbeddedServer()
                stopForeground(STOP_FOREGROUND_REMOVE)
                stopSelf()
            }
        }
    }

    private fun startOrResetTunnelAutoOffTimer(minutes: Int) {
        tunnelAutoOffJob?.cancel()
        tunnelAutoOffJob = null
        if (minutes <= 0) {
            _onlineTunnelStatus.value = _onlineTunnelStatus.value.copy(remainingAutoOffSeconds = null)
            return
        }
        tunnelAutoOffJob = serviceScope.launch {
            var remaining = minutes * 60
            while (isActive && remaining > 0 && tunnelDesiredActive) {
                _onlineTunnelStatus.value = _onlineTunnelStatus.value.copy(remainingAutoOffSeconds = remaining)
                delay(1000L)
                remaining--
            }
            if (isActive && tunnelDesiredActive) {
                stopShareOnlineInternal()
                refreshForegroundNotification()
            }
        }
    }

    private fun registerNetworkCallbackIfNeeded() {
        if (networkCallback != null) return
        val cm = getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager ?: return
        lastNetworkKey = currentNetworkFingerprint(cm)

        val cb = object : ConnectivityManager.NetworkCallback() {
            override fun onAvailable(network: Network) {
                scheduleReconnectIfNetworkChanged(cm)
            }

            override fun onCapabilitiesChanged(network: Network, capabilities: NetworkCapabilities) {
                scheduleReconnectIfNetworkChanged(cm)
            }

            override fun onLost(network: Network) {
                scheduleReconnectIfNetworkChanged(cm)
            }
        }
        networkCallback = cb
        val req = NetworkRequest.Builder()
            .addCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
            .build()
        runCatching { cm.registerNetworkCallback(req, cb) }
    }

    private fun scheduleReconnectIfNetworkChanged(cm: ConnectivityManager) {
        if (!tunnelDesiredActive) return
        val newKey = currentNetworkFingerprint(cm)
        if (newKey == lastNetworkKey) return
        lastNetworkKey = newKey
        if (newKey == "NONE") return

        networkReconnectJob?.cancel()
        networkReconnectJob = serviceScope.launch {
            delay(1500L)
            if (tunnelDesiredActive && _serverStatus.value.isRunning) {
                launchTunnelConnection()
            }
        }
    }

    private fun currentNetworkFingerprint(cm: ConnectivityManager): String {
        val active = cm.activeNetwork ?: return "NONE"
        val caps = cm.getNetworkCapabilities(active) ?: return "NONE"
        val transport = when {
            caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) -> "WIFI"
            caps.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR) -> "CELL"
            caps.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET) -> "ETH"
            else -> "OTHER"
        }
        return "$transport:${active}"
    }

    private fun unregisterNetworkCallback() {
        val cb = networkCallback ?: return
        networkCallback = null
        val cm = getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager ?: return
        runCatching { cm.unregisterNetworkCallback(cb) }
    }

    private fun bindWithFallback(requestedPort: Int, bindAddr: InetAddress): ServerSocket {
        val candidates = listOf(requestedPort) + ((requestedPort + 1)..(requestedPort + 15)).toList() + listOf(0)
        var lastError: Exception? = null
        for (port in candidates) {
            try {
                return ServerSocket(port, 50, bindAddr).apply {
                    reuseAddress = true
                }
            } catch (e: Exception) {
                lastError = e
            }
        }
        throw lastError ?: IllegalStateException("No available port found")
    }

    private suspend fun handleClientSocket(socket: Socket, activePort: Int, source: ClientAccessSource) {
        val startNs = System.nanoTime()
        var loggedMethod = "GET"
        var loggedPath = "/"
        var loggedStatus = 500
        var loggedBytes = 0L
        var shouldLog = true

        try {
            socket.use { client ->
                client.soTimeout = 12_000
                val input = BufferedInputStream(client.getInputStream())
                val out = BufferedOutputStream(client.getOutputStream())

                val rawHeaderBlock = readHttpHeaderBlock(input) ?: run {
                    shouldLog = false
                    return
                }
                val headerText = rawHeaderBlock.toString(Charsets.ISO_8859_1)
                val headerLines = headerText.split("\r\n", "\n").filter { it.isNotEmpty() }
                if (headerLines.isEmpty()) {
                    shouldLog = false
                    return
                }

                val requestParts = headerLines.first().split(" ")
                if (requestParts.size < 2) {
                    shouldLog = false
                    return
                }

                val method = requestParts[0].uppercase(Locale.US)
                val rawTarget = requestParts[1]
                loggedMethod = method

                val headers = LinkedHashMap<String, String>()
                for (i in 1 until headerLines.size) {
                    val line = headerLines[i]
                    val colon = line.indexOf(':')
                    if (colon > 0) {
                        val key = line.substring(0, colon).trim().lowercase(Locale.US)
                        val value = line.substring(colon + 1).trim()
                        headers[key] = value
                    }
                }

                val contentLength = headers["content-length"]?.toIntOrNull()?.coerceIn(0, 8192) ?: 0
                val bodyBytes = if (contentLength > 0 && method == "POST") {
                    readExactBytes(input, contentLength)
                } else {
                    ByteArray(0)
                }

                val decodedPath = runCatching {
                    URLDecoder.decode(rawTarget.substringBefore('?').substringBefore('#'), "UTF-8")
                }.getOrDefault(rawTarget.substringBefore('?').substringBefore('#'))
                val queryPart = rawTarget.substringAfter('?', "")
                loggedPath = decodedPath.ifBlank { "/" }

                val config = _runtimeConfig.value

                if (method == "OPTIONS") {
                    val corsBlock = buildCorsHeaders(config)
                    val resp = "HTTP/1.1 204 No Content\r\n" +
                        corsBlock +
                        "Content-Length: 0\r\n" +
                        "Connection: close\r\n\r\n"
                    out.write(resp.toByteArray(Charsets.UTF_8))
                    out.flush()
                    loggedStatus = 204
                    return
                }

                // Enforce Wi-Fi PIN or Share Online password gate when enabled
                val authScope = resolveAuthRequirement(source, config)
                if (authScope != null) {
                    if (decodedPath == "/__webnest/auth" && method == "POST") {
                        val formMap = parseFormUrlEncoded(bodyBytes.toString(Charsets.UTF_8))
                        val enteredPin = formMap["secret"] ?: ""
                        val redirectTarget = sanitizeRedirectPath(formMap["redirect"])
                        if (enteredPin == authScope.secret) {
                            val token = computeAuthToken(authScope.scopeName, authScope.secret)
                            val redirectResp = buildString {
                                append("HTTP/1.1 302 Found\r\n")
                                append("Location: $redirectTarget\r\n")
                                append("Set-Cookie: ${authScope.cookieName}=$token; Path=/; HttpOnly; SameSite=Lax\r\n")
                                append(buildCorsHeaders(config))
                                append("Content-Length: 0\r\n")
                                append("Connection: close\r\n\r\n")
                            }
                            out.write(redirectResp.toByteArray(Charsets.UTF_8))
                            out.flush()
                            loggedStatus = 302
                            return
                        } else {
                            val html = buildAuthPromptHtml(
                                scopeLabel = authScope.label,
                                redirectTarget = redirectTarget,
                                errorMessage = "Incorrect ${authScope.fieldLabel.lowercase(Locale.US)}. Try again."
                            ).toByteArray(Charsets.UTF_8)
                            writeBytesResponse(out, 401, "Unauthorized", "text/html; charset=utf-8", html, config)
                            loggedStatus = 401
                            loggedBytes = html.size.toLong()
                            return
                        }
                    }

                    val authorized = isRequestAuthorized(headers, authScope)
                    if (!authorized) {
                        val html = buildAuthPromptHtml(
                            scopeLabel = authScope.label,
                            redirectTarget = sanitizeRedirectPath(rawTarget),
                            errorMessage = null
                        ).toByteArray(Charsets.UTF_8)
                        writeBytesResponse(out, 401, "Unauthorized", "text/html; charset=utf-8", html, config)
                        loggedStatus = 401
                        loggedBytes = html.size.toLong()
                        return
                    }
                }

                // Internal WebNest endpoints
                if (decodedPath == "/__webnest/remote-console.js") {
                    val jsBytes = getRemoteConsoleAssetBytes()
                    writeBytesResponse(out, 200, "OK", "application/javascript; charset=utf-8", jsBytes, config)
                    loggedStatus = 200
                    loggedBytes = jsBytes.size.toLong()
                    return
                }

                if (decodedPath == "/__webnest/events") {
                    shouldLog = false
                    streamLiveReloadEvents(client, out, queryPart, config)
                    return
                }

                if (decodedPath == "/__webnest/playground" || decodedPath == "/__webnest/playground/") {
                    val playgroundFile = File(applicationContext.filesDir, "playground/preview.html")
                    val rawHtml = if (playgroundFile.exists()) {
                        playgroundFile.readText(Charsets.UTF_8)
                    } else {
                        "<!DOCTYPE html><html><head><meta charset=\"UTF-8\"><title>Playground</title></head><body><h2>WebNest Playground</h2><p>Edit code in the Editor tab to see updates here.</p></body></html>"
                    }
                    val injected = injectRuntimeScriptsIntoHtml(
                        html = rawHtml,
                        projectId = "__playground__",
                        liveReload = config.liveReloadEnabled,
                        remoteConsole = config.remoteConsoleEnabled
                    )
                    val bytes = injected.toByteArray(Charsets.UTF_8)
                    writeBytesResponse(out, 200, "OK", "text/html; charset=utf-8", bytes, config, headOnly = (method == "HEAD"))
                    loggedStatus = 200
                    loggedBytes = if (method == "HEAD") 0L else bytes.size.toLong()
                    return
                }

                if (method != "GET" && method != "HEAD") {
                    val bytes = buildErrorPageBytes(405, "Method Not Allowed", "Only GET, HEAD, and OPTIONS are supported.", config)
                    writeBytesResponse(out, 405, "Method Not Allowed", "text/html; charset=utf-8", bytes, config)
                    loggedStatus = 405
                    loggedBytes = bytes.size.toLong()
                    return
                }

                val projects = WebNestDatabase.getInstance(applicationContext).projectDao().getAllProjectsOnce()
                val uniqueSlugs = ZipProjectManager.resolveUniqueSlugs(projects)
                val projectsRoot = File(applicationContext.filesDir, "projects")

                val trimmed = decodedPath.trimStart('/')
                if (trimmed.isEmpty()) {
                    val indexBytes = buildRootDirectoryHtml(projects, uniqueSlugs, activePort, source)
                        .toByteArray(Charsets.UTF_8)
                    writeBytesResponse(out, 200, "OK", "text/html; charset=utf-8", indexBytes, config, headOnly = (method == "HEAD"))
                    loggedStatus = 200
                    loggedBytes = if (method == "HEAD") 0L else indexBytes.size.toLong()
                    return
                }

                val firstSegment = trimmed.substringBefore('/')
                val matchedProject = projects.firstOrNull { proj ->
                    uniqueSlugs[proj.id].equals(firstSegment, ignoreCase = true) ||
                        proj.id.equals(firstSegment, ignoreCase = true) ||
                        ZipProjectManager.resolveUrlSlug(proj).equals(firstSegment, ignoreCase = true)
                }

                if (matchedProject == null) {
                    val bytes = buildNotFoundPageBytes(decodedPath, null, config)
                    writeBytesResponse(out, 404, "Not Found", "text/html; charset=utf-8", bytes, config, headOnly = (method == "HEAD"))
                    loggedStatus = 404
                    loggedBytes = if (method == "HEAD") 0L else bytes.size.toLong()
                    return
                }

                if (!decodedPath.substringAfter(firstSegment, "").startsWith("/")) {
                    val canonicalSlug = uniqueSlugs[matchedProject.id] ?: firstSegment
                    val redirectLocation = "/$canonicalSlug/"
                    val headersBlock = buildString {
                        append("HTTP/1.1 302 Found\r\n")
                        append("Location: $redirectLocation\r\n")
                        append(buildCorsHeaders(config))
                        append("Content-Length: 0\r\n")
                        append("Connection: close\r\n\r\n")
                    }
                    out.write(headersBlock.toByteArray(Charsets.UTF_8))
                    out.flush()
                    loggedStatus = 302
                    return
                }

                val projectDir = File(projectsRoot, matchedProject.id)
                val relativeInsideProject = trimmed.substringAfter('/', "").ifBlank {
                    matchedProject.entryHtmlPath.ifBlank { "index.html" }
                }

                var targetFile = File(projectDir, relativeInsideProject)
                if (targetFile.exists() && targetFile.isDirectory) {
                    val fallbackEntry = File(targetFile, "index.html")
                    targetFile = if (fallbackEntry.exists()) fallbackEntry else File(projectDir, matchedProject.entryHtmlPath)
                }

                val canonicalRoot = projectDir.canonicalPath
                val canonicalTarget = targetFile.canonicalPath
                if (!canonicalTarget.startsWith(canonicalRoot)) {
                    val bytes = buildErrorPageBytes(403, "Forbidden", "Access denied.", config)
                    writeBytesResponse(out, 403, "Forbidden", "text/html; charset=utf-8", bytes, config, headOnly = (method == "HEAD"))
                    loggedStatus = 403
                    loggedBytes = if (method == "HEAD") 0L else bytes.size.toLong()
                    return
                }

                if (!targetFile.exists() || !targetFile.isFile) {
                    val bytes = buildNotFoundPageBytes(decodedPath, projectDir, config, matchedProject.id)
                    writeBytesResponse(out, 404, "Not Found", "text/html; charset=utf-8", bytes, config, headOnly = (method == "HEAD"))
                    loggedStatus = 404
                    loggedBytes = if (method == "HEAD") 0L else bytes.size.toLong()
                    return
                }

                val ext = targetFile.extension.lowercase(Locale.US)
                val mime = resolveHttpMimeType(ext)
                val isHtml = ext == "html" || ext == "htm"
                val needsInjection = isHtml &&
                    (config.liveReloadEnabled || config.remoteConsoleEnabled) &&
                    targetFile.length() <= 4L * 1024L * 1024L

                if (needsInjection) {
                    val rawHtml = targetFile.readText(Charsets.UTF_8)
                    val injectedHtml = injectRuntimeScriptsIntoHtml(
                        html = rawHtml,
                        projectId = matchedProject.id,
                        liveReload = config.liveReloadEnabled,
                        remoteConsole = config.remoteConsoleEnabled
                    )
                    val bytes = injectedHtml.toByteArray(Charsets.UTF_8)
                    writeBytesResponse(out, 200, "OK", mime, bytes, config, headOnly = (method == "HEAD"))
                    loggedStatus = 200
                    loggedBytes = if (method == "HEAD") 0L else bytes.size.toLong()
                } else {
                    val length = targetFile.length()
                    val header = buildString {
                        append("HTTP/1.1 200 OK\r\n")
                        append("Content-Type: $mime\r\n")
                        append("Content-Length: $length\r\n")
                        append(buildCorsHeaders(config))
                        append("Cache-Control: no-cache\r\n")
                        append("Connection: close\r\n\r\n")
                    }
                    out.write(header.toByteArray(Charsets.UTF_8))
                    if (method == "GET") {
                        FileInputStream(targetFile).use { fis -> fis.copyTo(out) }
                    }
                    out.flush()
                    loggedStatus = 200
                    loggedBytes = if (method == "HEAD") 0L else length
                }
            }
        } catch (_: Exception) {
            if (loggedStatus == 500) {
                shouldLog = false
            }
        } finally {
            if (shouldLog) {
                val durationMs = ((System.nanoTime() - startNs) / 1_000_000L).coerceAtLeast(1L)
                recordRequestLog(
                    ServerRequestLog(
                        id = requestIdSeq.incrementAndGet(),
                        timestampMs = System.currentTimeMillis(),
                        method = loggedMethod,
                        path = loggedPath,
                        statusCode = loggedStatus,
                        responseBytes = loggedBytes,
                        durationMs = durationMs,
                        source = source
                    )
                )
            }
        }
    }

    private suspend fun streamLiveReloadEvents(
        socket: Socket,
        out: BufferedOutputStream,
        queryPart: String,
        config: ServerRuntimeConfig
    ) {
        socket.soTimeout = 0
        val projectId = parseQueryParam(queryPart, "project")
        val header = buildString {
            append("HTTP/1.1 200 OK\r\n")
            append("Content-Type: text/event-stream; charset=utf-8\r\n")
            append("Cache-Control: no-cache\r\n")
            append("Connection: keep-alive\r\n")
            append("X-Accel-Buffering: no\r\n")
            append(buildCorsHeaders(config))
            append("\r\n")
        }
        out.write(header.toByteArray(Charsets.UTF_8))
        out.write(": connected\n\n".toByteArray(Charsets.UTF_8))
        out.flush()

        withContext(Dispatchers.IO) {
            val heartbeatJob = launch {
                while (isActive && !socket.isClosed) {
                    delay(15_000L)
                    runCatching {
                        synchronized(out) {
                            out.write(": ping\n\n".toByteArray(Charsets.UTF_8))
                            out.flush()
                        }
                    }.onFailure {
                        runCatching { socket.close() }
                    }
                }
            }
            try {
                liveReloadEvents.collect { savedProjectId ->
                    if (socket.isClosed) throw IllegalStateException("Closed")
                    if (projectId.isNullOrBlank() || savedProjectId == "*" || savedProjectId == projectId) {
                        val payload = "event: reload\ndata: ${System.currentTimeMillis()}\n\n".toByteArray(Charsets.UTF_8)
                        synchronized(out) {
                            out.write(payload)
                            out.flush()
                        }
                    }
                }
            } catch (_: Exception) {
                // Client disconnected
            } finally {
                heartbeatJob.cancel()
            }
        }
    }

    private fun injectRuntimeScriptsIntoHtml(
        html: String,
        projectId: String,
        liveReload: Boolean,
        remoteConsole: Boolean
    ): String {
        val snippet = buildString {
            if (remoteConsole) {
                append("""<script src="/__webnest/remote-console.js"></script>""")
            }
            if (liveReload) {
                append(
                    """<script>(function(){try{var es=new EventSource('/__webnest/events?project=$projectId');es.addEventListener('reload',function(){location.reload();});}catch(e){}})();</script>"""
                )
            }
        }
        if (snippet.isEmpty()) return html

        val bodyCloseIdx = html.lastIndexOf("</body>", ignoreCase = true)
        if (bodyCloseIdx >= 0) {
            return html.substring(0, bodyCloseIdx) + snippet + html.substring(bodyCloseIdx)
        }
        val htmlCloseIdx = html.lastIndexOf("</html>", ignoreCase = true)
        if (htmlCloseIdx >= 0) {
            return html.substring(0, htmlCloseIdx) + snippet + html.substring(htmlCloseIdx)
        }
        return html + snippet
    }

    private fun getRemoteConsoleAssetBytes(): ByteArray {
        cachedRemoteConsoleJs?.let { return it }
        val loaded = runCatching {
            applicationContext.assets.open("webnest_remote_console.js").use { it.readBytes() }
        }.getOrElse {
            "console.warn('WebNest remote console asset missing');".toByteArray(Charsets.UTF_8)
        }
        cachedRemoteConsoleJs = loaded
        return loaded
    }

    private data class AuthRequirement(
        val scopeName: String,
        val label: String,
        val fieldLabel: String,
        val cookieName: String,
        val secret: String
    )

    private fun resolveAuthRequirement(source: ClientAccessSource, config: ServerRuntimeConfig): AuthRequirement? {
        return when (source) {
            ClientAccessSource.LOCAL -> null
            ClientAccessSource.WIFI -> {
                if (config.wifiPinEnabled && config.wifiPin.isNotBlank()) {
                    AuthRequirement(
                        scopeName = "wifi",
                        label = "WebNest Wi-Fi Access",
                        fieldLabel = "PIN",
                        cookieName = "webnest_auth_wifi",
                        secret = config.wifiPin
                    )
                } else null
            }
            ClientAccessSource.ONLINE -> {
                if (config.shareOnlinePasswordEnabled && config.shareOnlinePassword.isNotBlank()) {
                    AuthRequirement(
                        scopeName = "online",
                        label = "WebNest Shared Link",
                        fieldLabel = "Password",
                        cookieName = "webnest_auth_online",
                        secret = config.shareOnlinePassword
                    )
                } else null
            }
        }
    }

    private fun isRequestAuthorized(headers: Map<String, String>, auth: AuthRequirement): Boolean {
        val expectedToken = computeAuthToken(auth.scopeName, auth.secret)
        val cookieHeader = headers["cookie"] ?: ""
        if (cookieHeader.isNotBlank()) {
            val cookies = cookieHeader.split(';').map { it.trim() }
            for (c in cookies) {
                val eq = c.indexOf('=')
                if (eq > 0) {
                    val name = c.substring(0, eq).trim()
                    val value = c.substring(eq + 1).trim()
                    if (name == auth.cookieName && value == expectedToken) {
                        return true
                    }
                }
            }
        }

        val authHeader = headers["authorization"] ?: ""
        if (authHeader.startsWith("Basic ", ignoreCase = true)) {
            val encoded = authHeader.substring(6).trim()
            val decoded = runCatching {
                String(Base64.decode(encoded, Base64.DEFAULT), Charsets.UTF_8)
            }.getOrNull() ?: return false
            val colon = decoded.indexOf(':')
            if (colon >= 0) {
                val user = decoded.substring(0, colon)
                val pass = decoded.substring(colon + 1)
                if (pass == auth.secret || (pass.isEmpty() && user == auth.secret)) {
                    return true
                }
            }
        }
        return false
    }

    private fun computeAuthToken(scope: String, secret: String): String {
        val raw = "webnest_http_gate_v2::$scope::$secret"
        return MessageDigest.getInstance("SHA-256")
            .digest(raw.toByteArray(Charsets.UTF_8))
            .joinToString("") { "%02x".format(it) }
            .take(32)
    }

    private fun buildAuthPromptHtml(
        scopeLabel: String,
        redirectTarget: String,
        errorMessage: String?
    ): String {
        val escapedRedirect = escapeHtml(redirectTarget)
        val errorHtml = if (!errorMessage.isNullOrBlank()) {
            """<div class="err">${escapeHtml(errorMessage)}</div>"""
        } else ""
        return """
            <!DOCTYPE html>
            <html lang="en">
            <head>
              <meta charset="UTF-8">
              <meta name="viewport" content="width=device-width, initial-scale=1.0">
              <title>$scopeLabel</title>
              <style>
                *{box-sizing:border-box}
                body{margin:0;min-height:100vh;display:grid;place-items:center;padding:20px;background:#F3F4F8;color:#1D2230;font-family:system-ui,-apple-system,sans-serif;}
                .card{width:100%;max-width:380px;background:#FFFFFF;border-radius:28px;padding:28px;box-shadow:10px 10px 24px rgba(163,171,194,0.35),-8px -8px 20px rgba(255,255,255,0.9);}
                h1{margin:0 0 8px;font-size:1.3rem;}
                p{margin:0 0 18px;font-size:0.9rem;color:#5D6475;}
                .err{background:#FEE2E2;color:#B91C1C;padding:10px 14px;border-radius:14px;font-size:0.85rem;margin-bottom:14px;}
                input[type=password]{width:100%;padding:14px 16px;border:none;border-radius:999px;background:#ECEFF6;color:#1D2230;font-size:1rem;outline:none;box-shadow:inset 3px 3px 6px rgba(163,171,194,0.35),inset -3px -3px 6px rgba(255,255,255,0.8);margin-bottom:16px;}
                button{width:100%;padding:14px;border:none;border-radius:999px;background:#5563EC;color:#fff;font-size:0.98rem;font-weight:600;cursor:pointer;box-shadow:4px 4px 12px rgba(85,99,236,0.35);}
              </style>
            </head>
            <body>
              <form class="card" method="POST" action="/__webnest/auth">
                <h1>${escapeHtml(scopeLabel)}</h1>
                <p>Enter the access code to continue.</p>
                $errorHtml
                <input type="hidden" name="redirect" value="$escapedRedirect">
                <input type="password" name="secret" placeholder="Enter PIN or password" autofocus required>
                <button type="submit">Unlock</button>
              </form>
            </body>
            </html>
        """.trimIndent()
    }

    private fun buildNotFoundPageBytes(
        requestPath: String,
        projectDir: File?,
        config: ServerRuntimeConfig,
        projectId: String? = null
    ): ByteArray {
        val project404 = projectDir?.let { File(it, "404.html") }
        val rawHtml = when {
            project404 != null && project404.exists() && project404.isFile -> {
                project404.readText(Charsets.UTF_8)
            }
            config.custom404Html.isNotBlank() -> {
                config.custom404Html.replace("{{path}}", escapeHtml(requestPath))
            }
            else -> {
                buildDefault404Html(requestPath)
            }
        }
        val finalHtml = if (projectId != null && (config.liveReloadEnabled || config.remoteConsoleEnabled)) {
            injectRuntimeScriptsIntoHtml(rawHtml, projectId, config.liveReloadEnabled, config.remoteConsoleEnabled)
        } else {
            rawHtml
        }
        return finalHtml.toByteArray(Charsets.UTF_8)
    }

    private fun buildDefault404Html(path: String): String {
        return """
            <!DOCTYPE html>
            <html lang="en">
            <head>
              <meta charset="UTF-8">
              <meta name="viewport" content="width=device-width, initial-scale=1.0">
              <title>404 Not Found</title>
              <style>
                body{margin:0;min-height:100vh;display:grid;place-items:center;padding:24px;background:#F3F4F8;color:#1D2230;font-family:system-ui,-apple-system,sans-serif;}
                .card{max-width:440px;width:100%;background:#FFFFFF;border-radius:28px;padding:28px;box-shadow:10px 10px 24px rgba(163,171,194,0.35);}
                .code{font-size:2.4rem;font-weight:700;color:#5563EC;margin:0 0 6px;}
                p{color:#5D6475;line-height:1.5;word-break:break-word;}
                a{display:inline-block;margin-top:12px;padding:10px 18px;border-radius:999px;background:#ECEFF6;color:#1D2230;text-decoration:none;font-weight:600;}
              </style>
            </head>
            <body>
              <div class="card">
                <div class="code">404</div>
                <p>No file or project matched <code>${escapeHtml(path)}</code>.</p>
                <a href="/">Back to Projects</a>
              </div>
            </body>
            </html>
        """.trimIndent()
    }

    private fun buildErrorPageBytes(
        code: Int,
        status: String,
        message: String,
        @Suppress("UNUSED_PARAMETER") config: ServerRuntimeConfig
    ): ByteArray {
        return """
            <!DOCTYPE html>
            <html><head><meta charset="UTF-8"><meta name="viewport" content="width=device-width, initial-scale=1.0"><title>$code $status</title></head>
            <body style="background:#F3F4F8;color:#1D2230;font-family:system-ui,sans-serif;padding:32px;">
            <h2>$code $status</h2><p>${escapeHtml(message)}</p></body></html>
        """.trimIndent().toByteArray(Charsets.UTF_8)
    }

    private fun buildRootDirectoryHtml(
        projects: List<WebProjectEntity>,
        uniqueSlugs: Map<String, String>,
        port: Int,
        source: ClientAccessSource
    ): String {
        val items = if (projects.isEmpty()) {
            "<p class='empty'>No projects imported yet.</p>"
        } else {
            projects.joinToString("") { proj ->
                val slug = uniqueSlugs[proj.id] ?: ZipProjectManager.resolveUrlSlug(proj)
                val subtitle = if (source == ClientAccessSource.LOCAL) {
                    "http://localhost:$port/$slug/"
                } else {
                    "/$slug/"
                }
                """
                <a class="item" href="/$slug/">
                    <div class="name">${escapeHtml(proj.name)}</div>
                    <div class="path">${escapeHtml(subtitle)}</div>
                </a>
                """.trimIndent()
            }
        }
        return """
            <!DOCTYPE html>
            <html lang="en">
            <head>
                <meta charset="UTF-8">
                <meta name="viewport" content="width=device-width, initial-scale=1.0">
                <title>WebNest Server</title>
                <style>
                    body { background:#F3F4F8; color:#1D2230; font-family:system-ui,-apple-system,sans-serif; max-width:600px; margin:0 auto; padding:32px 20px; }
                    h1 { font-size:1.45rem; font-weight:700; margin-bottom:20px; }
                    .empty { color:#5D6475; }
                    .item { display:block; padding:16px 20px; border-radius:24px; margin-bottom:14px; text-decoration:none; color:#1D2230; background:#FFFFFF; box-shadow:6px 6px 16px rgba(163,171,194,0.3),-6px -6px 14px rgba(255,255,255,0.85); }
                    .name { font-weight:600; margin-bottom:4px; }
                    .path { font-size:0.84rem; color:#5563EC; font-family:monospace; }
                </style>
            </head>
            <body>
                <h1>WebNest Projects</h1>
                $items
            </body>
            </html>
        """.trimIndent()
    }

    private fun buildCorsHeaders(config: ServerRuntimeConfig): String {
        return if (config.corsEnabled) {
            "Access-Control-Allow-Origin: *\r\n" +
                "Access-Control-Allow-Methods: GET, HEAD, POST, OPTIONS\r\n" +
                "Access-Control-Allow-Headers: *\r\n"
        } else {
            ""
        }
    }

    private fun writeBytesResponse(
        out: BufferedOutputStream,
        code: Int,
        status: String,
        contentType: String,
        bytes: ByteArray,
        config: ServerRuntimeConfig,
        headOnly: Boolean = false
    ) {
        val header = buildString {
            append("HTTP/1.1 $code $status\r\n")
            append("Content-Type: $contentType\r\n")
            append("Content-Length: ${bytes.size}\r\n")
            append(buildCorsHeaders(config))
            append("Cache-Control: no-cache\r\n")
            append("Connection: close\r\n\r\n")
        }
        out.write(header.toByteArray(Charsets.UTF_8))
        if (!headOnly && bytes.isNotEmpty()) {
            out.write(bytes)
        }
        out.flush()
    }

    private fun readHttpHeaderBlock(input: InputStream): ByteArray? {
        val buf = ByteArrayOutputStream(512)
        var state = 0 // detects \r\n\r\n or \n\n
        while (buf.size() < 32_768) {
            val b = input.read()
            if (b < 0) return if (buf.size() == 0) null else buf.toByteArray()
            buf.write(b)
            state = when {
                b == '\r'.code && state == 0 -> 1
                b == '\n'.code && state == 1 -> 2
                b == '\r'.code && state == 2 -> 3
                b == '\n'.code && state == 3 -> return buf.toByteArray()
                b == '\n'.code && state == 2 -> return buf.toByteArray()
                b == '\n'.code && state == 0 -> 2
                else -> 0
            }
        }
        return buf.toByteArray()
    }

    private fun readExactBytes(input: InputStream, count: Int): ByteArray {
        val result = ByteArray(count)
        var offset = 0
        while (offset < count) {
            val n = input.read(result, offset, count - offset)
            if (n <= 0) break
            offset += n
        }
        return if (offset == count) result else result.copyOf(offset)
    }

    private fun parseFormUrlEncoded(raw: String): Map<String, String> {
        val map = LinkedHashMap<String, String>()
        if (raw.isBlank()) return map
        raw.split('&').forEach { pair ->
            val eq = pair.indexOf('=')
            if (eq > 0) {
                val k = runCatching { URLDecoder.decode(pair.substring(0, eq), "UTF-8") }.getOrDefault("")
                val v = runCatching { URLDecoder.decode(pair.substring(eq + 1), "UTF-8") }.getOrDefault("")
                if (k.isNotEmpty()) map[k] = v
            }
        }
        return map
    }

    private fun parseQueryParam(query: String, key: String): String? {
        if (query.isBlank()) return null
        return query.split('&').firstNotNullOfOrNull { pair ->
            val eq = pair.indexOf('=')
            if (eq > 0 && pair.substring(0, eq) == key) {
                runCatching { URLDecoder.decode(pair.substring(eq + 1), "UTF-8") }.getOrNull()
            } else null
        }
    }

    private fun sanitizeRedirectPath(raw: String?): String {
        if (raw.isNullOrBlank()) return "/"
        val decoded = runCatching { URLDecoder.decode(raw, "UTF-8") }.getOrDefault(raw)
        return if (decoded.startsWith("/") && !decoded.startsWith("//") && !decoded.startsWith("/__webnest/auth")) {
            decoded
        } else {
            "/"
        }
    }

    private fun escapeHtml(text: String): String {
        return text
            .replace("&", "&amp;")
            .replace("<", "&lt;")
            .replace(">", "&gt;")
            .replace("\"", "&quot;")
    }

    private fun resolveHttpMimeType(ext: String): String {
        return when (ext) {
            "html", "htm" -> "text/html; charset=utf-8"
            "css" -> "text/css; charset=utf-8"
            "js", "mjs" -> "application/javascript; charset=utf-8"
            "json", "map" -> "application/json; charset=utf-8"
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
            "txt", "md" -> "text/plain; charset=utf-8"
            else -> "application/octet-stream"
        }
    }

    private fun copyActiveLinkFromNotification() {
        val status = _serverStatus.value
        val tunnel = _onlineTunnelStatus.value
        val activeUrl = when {
            tunnel.state == OnlineTunnelState.ONLINE && !tunnel.publicUrl.isNullOrBlank() -> tunnel.publicUrl
            status.allowLan && !status.lanIp.isNullOrBlank() -> "http://${status.lanIp}:${status.port}/"
            else -> "http://localhost:${status.port}/"
        }
        Handler(Looper.getMainLooper()).post {
            val clipboard = getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
            clipboard.setPrimaryClip(ClipData.newPlainText("WebNest Server URL", activeUrl))
            Toast.makeText(applicationContext, "Copied $activeUrl", Toast.LENGTH_SHORT).show()
        }
    }

    private fun promoteToForeground() {
        val notification = buildNotification()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            startForeground(
                NOTIFICATION_ID,
                notification,
                ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC
            )
        } else {
            startForeground(NOTIFICATION_ID, notification)
        }
    }

    private fun refreshForegroundNotification() {
        if (!_serverStatus.value.isRunning) return
        val manager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        manager.notify(NOTIFICATION_ID, buildNotification())
    }

    private fun buildNotification(): Notification {
        val manager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                "WebNest Local Server",
                NotificationManager.IMPORTANCE_LOW
            )
            manager.createNotificationChannel(channel)
        }

        val status = _serverStatus.value
        val tunnel = _onlineTunnelStatus.value

        val openIntent = PendingIntent.getActivity(
            this,
            0,
            Intent(this, MainActivity::class.java),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )

        val copyIntent = PendingIntent.getService(
            this,
            1,
            Intent(this, LocalHttpServerService::class.java).apply { action = ACTION_COPY_LINK },
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )

        val stopIntent = PendingIntent.getService(
            this,
            2,
            Intent(this, LocalHttpServerService::class.java).apply { action = ACTION_STOP },
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )

        val localUrl = if (status.allowLan && !status.lanIp.isNullOrBlank()) {
            "http://${status.lanIp}:${status.port}/"
        } else {
            "http://localhost:${status.port}/"
        }

        val title = when (tunnel.state) {
            OnlineTunnelState.ONLINE -> "WebNest Server + Public Link"
            OnlineTunnelState.CONNECTING -> "WebNest Server (Connecting Online...)"
            else -> "WebNest Local Server Running"
        }

        val bodyText = when {
            tunnel.state == OnlineTunnelState.ONLINE && !tunnel.publicUrl.isNullOrBlank() -> tunnel.publicUrl
            else -> localUrl
        }

        val builder = NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle(title)
            .setContentText(bodyText)
            .setStyle(NotificationCompat.BigTextStyle().bigText(
                if (tunnel.state == OnlineTunnelState.ONLINE && !tunnel.publicUrl.isNullOrBlank()) {
                    "Public: ${tunnel.publicUrl}\nLocal: $localUrl"
                } else {
                    bodyText
                }
            ))
            .setOngoing(true)
            .setContentIntent(openIntent)

        if (_runtimeConfig.value.showNotificationActions) {
            builder
                .addAction(0, "Copy link", copyIntent)
                .addAction(0, "Stop", stopIntent)
        }

        return builder.build()
    }

    private fun stopEmbeddedServer(keepTunnel: Boolean = false) {
        serverAutoStopJob?.cancel()
        serverAutoStopJob = null
        acceptJob?.cancel()
        acceptJob = null
        runCatching { serverSocket?.close() }
        serverSocket = null
        _serverStatus.value = _serverStatus.value.copy(
            isRunning = false,
            autoStopRemainingSeconds = null
        )
        if (!keepTunnel) {
            stopShareOnlineInternal()
        }
    }

    override fun onDestroy() {
        configWatcherJob?.cancel()
        stopShareOnlineInternal()
        stopEmbeddedServer()
        serviceScope.cancel()
        super.onDestroy()
    }

    companion object {
        private const val CHANNEL_ID = "webnest_local_server"
        private const val NOTIFICATION_ID = 4080
        private const val MAX_REQUEST_LOGS = 500

        const val ACTION_START = "com.example.engine.START_LOCAL_SERVER"
        const val ACTION_STOP = "com.example.engine.STOP_LOCAL_SERVER"
        const val ACTION_START_TUNNEL = "com.example.engine.START_SHARE_ONLINE"
        const val ACTION_STOP_TUNNEL = "com.example.engine.STOP_SHARE_ONLINE"
        const val ACTION_COPY_LINK = "com.example.engine.COPY_ACTIVE_SERVER_LINK"
        const val EXTRA_PORT = "extra_port"
        const val EXTRA_ALLOW_LAN = "extra_allow_lan"

        private val requestIdSeq = AtomicLong(0L)

        private val _runtimeConfig = MutableStateFlow(ServerRuntimeConfig())
        private val _serverStatus = MutableStateFlow(LocalServerStatus())
        val serverStatus: StateFlow<LocalServerStatus> = _serverStatus.asStateFlow()

        private val _onlineTunnelStatus = MutableStateFlow(OnlineTunnelStatus())
        val onlineTunnelStatus: StateFlow<OnlineTunnelStatus> = _onlineTunnelStatus.asStateFlow()

        private val _requestLogs = MutableStateFlow<List<ServerRequestLog>>(emptyList())
        val requestLogs: StateFlow<List<ServerRequestLog>> = _requestLogs.asStateFlow()

        private val liveReloadEvents = MutableSharedFlow<String>(extraBufferCapacity = 32)

        fun updateRuntimeConfig(config: ServerRuntimeConfig) {
            _runtimeConfig.value = config
        }

        fun notifyProjectSaved(projectId: String) {
            if (_runtimeConfig.value.liveReloadEnabled) {
                liveReloadEvents.tryEmit(projectId)
            }
        }

        private fun recordRequestLog(entry: ServerRequestLog) {
            val maxLogs = _runtimeConfig.value.maxLogCount.coerceIn(50, 2000)
            val current = _requestLogs.value
            val updated = ArrayList<ServerRequestLog>(minOf(current.size + 1, maxLogs))
            updated.add(entry)
            val limit = maxLogs - 1
            for (i in 0 until minOf(current.size, limit)) {
                updated.add(current[i])
            }
            _requestLogs.value = updated
        }

        fun clearRequestLogs() {
            _requestLogs.value = emptyList()
        }

        fun startServer(context: Context, port: Int, allowLan: Boolean) {
            val intent = Intent(context, LocalHttpServerService::class.java).apply {
                action = ACTION_START
                putExtra(EXTRA_PORT, port)
                putExtra(EXTRA_ALLOW_LAN, allowLan)
            }
            dispatchServiceIntent(context, intent)
        }

        fun stopServer(context: Context) {
            val intent = Intent(context, LocalHttpServerService::class.java).apply {
                action = ACTION_STOP
            }
            context.startService(intent)
        }

        fun startShareOnline(context: Context, port: Int, allowLan: Boolean) {
            val intent = Intent(context, LocalHttpServerService::class.java).apply {
                action = ACTION_START_TUNNEL
                putExtra(EXTRA_PORT, port)
                putExtra(EXTRA_ALLOW_LAN, allowLan)
            }
            dispatchServiceIntent(context, intent)
        }

        fun stopShareOnline(context: Context) {
            val intent = Intent(context, LocalHttpServerService::class.java).apply {
                action = ACTION_STOP_TUNNEL
            }
            context.startService(intent)
        }

        private fun dispatchServiceIntent(context: Context, intent: Intent) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                context.startForegroundService(intent)
            } else {
                context.startService(intent)
            }
        }

        fun getDeviceLanIpAddress(): String? {
            return runCatching {
                val interfaces = NetworkInterface.getNetworkInterfaces() ?: return null
                for (intf in interfaces) {
                    if (!intf.isUp || intf.isLoopback) continue
                    for (addr in intf.inetAddresses) {
                        if (!addr.isLoopbackAddress && addr is Inet4Address) {
                            val host = addr.hostAddress ?: continue
                            if (host.startsWith("192.168.") || host.startsWith("10.") || host.startsWith("172.")) {
                                return host
                            }
                        }
                    }
                }
                null
            }.getOrNull()
        }
    }
}
