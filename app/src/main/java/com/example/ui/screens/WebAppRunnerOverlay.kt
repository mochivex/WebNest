package com.example.ui.screens

import android.Manifest
import android.annotation.SuppressLint
import android.app.Activity
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.content.pm.ActivityInfo
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.util.Base64
import android.view.View
import android.view.ViewGroup
import android.webkit.GeolocationPermissions
import android.webkit.PermissionRequest
import android.webkit.URLUtil
import android.webkit.ValueCallback
import android.webkit.WebSettings
import android.webkit.WebView
import androidx.activity.compose.BackHandler
import androidx.activity.compose.PredictiveBackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ExitToApp
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.Computer
import androidx.compose.material.icons.filled.Fullscreen
import androidx.compose.material.icons.filled.FullscreenExit
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.PhoneAndroid
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Terminal
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.AlertDialog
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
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
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import kotlin.coroutines.cancellation.CancellationException
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import com.example.R
import androidx.compose.material3.CircularProgressIndicator
import com.example.data.AppIconShape
import com.example.data.DefaultProjectCategories
import com.example.data.ProjectOrientation
import com.example.data.ProjectPermissionMode
import com.example.data.RunnerBackBehavior
import com.example.data.RunnerLoadingStyle
import com.example.data.WebNestPreferences
import com.example.data.WebProjectEntity
import com.example.data.externalLinkPolicyMode
import com.example.data.permCameraMode
import com.example.data.permClipboardMode
import com.example.data.permLocationMode
import com.example.data.permMicrophoneMode
import com.example.data.permNotificationsMode
import com.example.engine.LocalProjectChromeClient
import com.example.engine.LocalProjectWebViewClient
import com.example.engine.ScreenshotCaptureHelper
import com.example.engine.WebConsoleEntry
import com.example.engine.WebNestConsoleBridge
import com.example.engine.WebRuntimeFeature
import com.example.engine.WebViewPoolManager
import com.example.ui.components.ClayCapsuleButton
import com.example.ui.components.ClayCapsuleChip
import com.example.ui.components.ClaySunkenTextField
import com.example.ui.components.ProjectAppIcon
import com.example.ui.components.clayPress
import com.example.ui.components.clayRaised
import com.example.ui.components.rememberClayPalette
import com.example.ui.editor.ConsoleBottomSheet
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.LocalWebNestMotion
import com.example.ui.theme.parseHexColor
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import java.util.concurrent.TimeUnit

private data class PendingPermissionPrompt(
    val title: String,
    val message: String,
    val onAllow: (rememberChoice: Boolean) -> Unit,
    val onDeny: () -> Unit
)

private data class PendingDownloadPayload(
    val filename: String,
    val mimeType: String,
    val dataBytes: ByteArray? = null,
    val sourceUrl: String? = null
)

@OptIn(ExperimentalLayoutApi::class)
@SuppressLint("SetJavaScriptEnabled")
@Composable
fun WebAppRunnerOverlay(
    project: WebProjectEntity,
    projectDir: File,
    allHtmlPages: List<String>,
    preferences: WebNestPreferences,
    onUpdateProjectSettings: (WebProjectEntity) -> Unit,
    onFirstRenderReady: (() -> Unit)? = null,
    onRecordRunError: ((WebConsoleEntry) -> Unit)? = null,
    onOpenInEditor: ((relativePath: String, lineNumber: Int?) -> Unit)? = null,
    onSaveTemporaryProject: ((name: String, category: String) -> Unit)? = null,
    onSetCoverBitmap: ((android.graphics.Bitmap) -> Unit)? = null,
    onNotify: (String) -> Unit = {},
    onExitToLauncher: () -> Unit,
    modifier: Modifier = Modifier
) {
    val clay = rememberClayPalette()
    val motion = LocalWebNestMotion.current
    val context = LocalContext.current
    val activity = context as? Activity
    val scope = rememberCoroutineScope()
    val accent = parseHexColor(project.accentColorHex, MaterialTheme.colorScheme.primary)
    val latestProject by rememberUpdatedState(project)
    val bgArgb = remember(clay.background) { clay.background.toArgb() }

    var currentRelativePage by remember(project.id) { mutableStateOf(project.entryHtmlPath) }
    var loadProgress by remember(project.id) { mutableIntStateOf(15) }
    var isPageVisualReady by remember(project.id) { mutableStateOf(false) }
    var reportedLaunchMetrics by remember(project.id) { mutableStateOf(false) }
    var webCanGoBack by remember(project.id) { mutableStateOf(false) }
    var predictiveBackProgress by remember { mutableFloatStateOf(0f) }
    var isFullScreen by remember(project.id) { mutableStateOf(project.immersiveFullScreen) }
    var isDesktopViewport by remember(project.id) { mutableStateOf(project.viewportDesktopMode) }
    var showHudDrawer by remember { mutableStateOf(false) }
    var showConsoleSheet by remember { mutableStateOf(false) }
    var capturedScreenshot by remember { mutableStateOf<android.graphics.Bitmap?>(null) }
    var showSaveTempDialog by remember { mutableStateOf(false) }
    var saveTempName by remember(project.id) { mutableStateOf("") }
    var saveTempCategory by remember(project.id) { mutableStateOf(project.category) }
    var showExitConfirmDialog by remember { mutableStateOf(false) }
    var lastBackPressTimeMs by remember { mutableStateOf(0L) }
    val consoleLogs = remember { mutableStateListOf<WebConsoleEntry>() }

    fun attemptRunnerExit(immediate: Boolean = false) {
        if (!immediate && preferences.runnerConfirmBeforeExit) {
            showExitConfirmDialog = true
        } else {
            onExitToLauncher()
        }
    }

    // Safety ceiling so skeleton always disappears even for blank/minimal local pages
    LaunchedEffect(project.id) {
        delay(650L)
        isPageVisualReady = true
    }

    LaunchedEffect(isPageVisualReady) {
        if (isPageVisualReady && !reportedLaunchMetrics) {
            reportedLaunchMetrics = true
            onFirstRenderReady?.invoke()
        }
    }

    // Phase 3 runtime state: Permission prompts, External Link prompts, Uploads & Downloads
    var pendingPermissionPrompt by remember { mutableStateOf<PendingPermissionPrompt?>(null) }
    var pendingExternalLinkUrl by remember { mutableStateOf<String?>(null) }
    var pendingFileUploadCallback by remember { mutableStateOf<ValueCallback<Array<Uri>>?>(null) }
    var pendingAndroidPermAction by remember { mutableStateOf<((Map<String, Boolean>) -> Unit)?>(null) }
    var pendingDownloadPayload by remember { mutableStateOf<PendingDownloadPayload?>(null) }

    val androidPermLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { results ->
        pendingAndroidPermAction?.invoke(results)
        pendingAndroidPermAction = null
    }

    val uploadFilesLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenMultipleDocuments()
    ) { uris ->
        val cb = pendingFileUploadCallback
        pendingFileUploadCallback = null
        cb?.onReceiveValue(if (uris.isNullOrEmpty()) null else uris.toTypedArray())
    }

    val createDownloadLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("*/*")
    ) { destUri ->
        val payload = pendingDownloadPayload
        pendingDownloadPayload = null
        if (destUri != null && payload != null) {
            scope.launch(Dispatchers.IO) {
                val res = runCatching {
                    val bytes = when {
                        payload.dataBytes != null -> payload.dataBytes
                        payload.sourceUrl != null -> {
                            val rel = LocalProjectWebViewClient.extractRelativePath(latestProject.id, payload.sourceUrl)
                            if (rel != null) {
                                val f = File(projectDir, rel)
                                if (!f.canonicalPath.startsWith(projectDir.canonicalPath) || !f.exists()) {
                                    error("File not found")
                                }
                                f.readBytes()
                            } else {
                                val client = OkHttpClient.Builder()
                                    .connectTimeout(15, TimeUnit.SECONDS)
                                    .readTimeout(25, TimeUnit.SECONDS)
                                    .build()
                                val req = Request.Builder().url(payload.sourceUrl).build()
                                client.newCall(req).execute().use { resp ->
                                    if (!resp.isSuccessful) error("HTTP ${resp.code}")
                                    resp.body?.bytes() ?: error("Empty download")
                                }
                            }
                        }
                        else -> error("Nothing to save")
                    }
                    context.contentResolver.openOutputStream(destUri)?.use { out ->
                        out.write(bytes)
                    } ?: error("Cannot write destination file")
                }
                withContext(Dispatchers.Main) {
                    res.onSuccess {
                        onNotify("Saved ${payload.filename}")
                    }.onFailure { err ->
                        onNotify("Download failed: ${err.message}")
                    }
                }
            }
        }
    }

    fun pushConsoleEntry(entry: WebConsoleEntry) {
        if (consoleLogs.size > 200) consoleLogs.removeAt(0)
        consoleLogs.add(entry)
        if (entry.level.equals("ERROR", true)) {
            onRecordRunError?.invoke(entry)
        }
    }

    fun openExternalUrl(url: String) {
        runCatching {
            val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url)).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
        }.onFailure {
            onNotify("No app available to open link")
        }
    }

    fun runWithAndroidPermissions(perms: List<String>, onResult: (Boolean) -> Unit) {
        val missing = perms.filter {
            ContextCompat.checkSelfPermission(context, it) != PackageManager.PERMISSION_GRANTED
        }
        if (missing.isEmpty()) {
            onResult(true)
        } else {
            pendingAndroidPermAction = { resultMap ->
                onResult(missing.all { resultMap[it] == true })
            }
            androidPermLauncher.launch(missing.toTypedArray())
        }
    }

    fun postProjectNotification(title: String, body: String) {
        val showFallback = {
            onNotify(if (body.isNotBlank()) "$title: $body" else title)
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) {
            runWithAndroidPermissions(listOf(Manifest.permission.POST_NOTIFICATIONS)) { granted ->
                if (granted) postProjectNotification(title, body) else showFallback()
            }
            return
        }
        runCatching {
            val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            val channelId = "webnest_webapp_alerts"
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                nm.createNotificationChannel(
                    NotificationChannel(channelId, "Web App Notifications", NotificationManager.IMPORTANCE_DEFAULT)
                )
            }
            val notif = NotificationCompat.Builder(context, channelId)
                .setSmallIcon(R.mipmap.ic_launcher)
                .setContentTitle(title.ifBlank { latestProject.name })
                .setContentText(body)
                .setAutoCancel(true)
                .build()
            nm.notify((System.currentTimeMillis() and 0xFFFFFF).toInt(), notif)
        }.onFailure {
            showFallback()
        }
    }

    // Apply per-project Orientation Lock
    DisposableEffect(project.orientationLock) {
        val prevOrientation = activity?.requestedOrientation ?: ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
        val desired = when (project.orientationLock) {
            ProjectOrientation.PORTRAIT.name -> ActivityInfo.SCREEN_ORIENTATION_PORTRAIT
            ProjectOrientation.LANDSCAPE.name -> ActivityInfo.SCREEN_ORIENTATION_LANDSCAPE
            else -> ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
        }
        activity?.requestedOrientation = desired
        onDispose {
            activity?.requestedOrientation = prevOrientation
        }
    }

    val webView = remember(project.id) {
        WebViewPoolManager.acquire(context).apply {
            setBackgroundColor(bgArgb)
            setLayerType(View.LAYER_TYPE_HARDWARE, null)
            layoutParams = ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT
            )
            keepScreenOn = project.keepScreenOn
            settings.apply {
                javaScriptEnabled = project.enableJavaScript
                domStorageEnabled = project.enableDomStorage
                databaseEnabled = project.enableDomStorage
                allowFileAccess = false
                allowContentAccess = false
                mediaPlaybackRequiresUserGesture = false
                setSupportZoom(project.allowZoom)
                builtInZoomControls = project.allowZoom
                displayZoomControls = false
                useWideViewPort = project.viewportDesktopMode
                loadWithOverviewMode = project.viewportDesktopMode
                cacheMode = WebSettings.LOAD_DEFAULT
            }
            addJavascriptInterface(
                WebNestConsoleBridge(
                    projectId = project.id,
                    onEntry = { entry -> post { pushConsoleEntry(entry) } },
                    onCheckClipboardMode = { latestProject.permClipboardMode },
                    onCheckNotificationMode = { latestProject.permNotificationsMode },
                    onRequestFeaturePrompt = { feature, onAllowCallback ->
                        post {
                            pendingPermissionPrompt = PendingPermissionPrompt(
                                title = "Allow ${feature.label}?",
                                message = "\"${latestProject.name}\" wants access to ${feature.label.lowercase()}.",
                                onAllow = { rememberChoice ->
                                    if (rememberChoice && !latestProject.isTemporary) {
                                        val updated = when (feature) {
                                            WebRuntimeFeature.CLIPBOARD -> latestProject.copy(permClipboard = ProjectPermissionMode.ALLOW.name)
                                            WebRuntimeFeature.NOTIFICATIONS -> latestProject.copy(permNotifications = ProjectPermissionMode.ALLOW.name)
                                            else -> latestProject
                                        }
                                        onUpdateProjectSettings(updated)
                                    }
                                    onAllowCallback()
                                },
                                onDeny = {}
                            )
                        }
                    },
                    onCopyClipboard = { text ->
                        runCatching {
                            val cb = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                            cb.setPrimaryClip(ClipData.newPlainText(latestProject.name, text))
                            post { onNotify("Copied to clipboard") }
                            true
                        }.getOrDefault(false)
                    },
                    onReadClipboard = {
                        runCatching {
                            val cb = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                            cb.primaryClip?.getItemAt(0)?.coerceToText(context)?.toString() ?: ""
                        }.getOrDefault("")
                    },
                    onShowNotification = { title, body ->
                        post { postProjectNotification(title, body) }
                    },
                    onBlobDownload = { dataUrl, mime, filename ->
                        post {
                            val bytes = decodeDataUrlBytes(dataUrl)
                            if (bytes != null) {
                                val safeName = filename.ifBlank { "download.bin" }
                                pendingDownloadPayload = PendingDownloadPayload(
                                    filename = safeName,
                                    mimeType = mime.ifBlank { "application/octet-stream" },
                                    dataBytes = bytes
                                )
                                createDownloadLauncher.launch(safeName)
                            } else {
                                onNotify("Could not decode downloaded data")
                            }
                        }
                    }
                ),
                LocalProjectWebViewClient.BRIDGE_NAME
            )
            webViewClient = LocalProjectWebViewClient(
                projectId = project.id,
                projectRootDir = projectDir,
                strictOfflineSandbox = preferences.strictOfflineSandbox,
                externalLinkPolicy = project.externalLinkPolicyMode,
                onPageChanged = { relPath, _ ->
                    currentRelativePage = relPath
                    webCanGoBack = canGoBack()
                },
                onResourceOrPageError = { entry ->
                    post { pushConsoleEntry(entry) }
                },
                onAskExternalLink = { url ->
                    post { pendingExternalLinkUrl = url }
                },
                onOpenExternalBrowser = { url ->
                    post { openExternalUrl(url) }
                },
                onFirstVisualCommit = {
                    post {
                        isPageVisualReady = true
                        webCanGoBack = canGoBack()
                    }
                }
            )
            webChromeClient = LocalProjectChromeClient(
                projectId = project.id,
                onProgressChanged = { progress ->
                    loadProgress = progress
                    if (progress >= 80) isPageVisualReady = true
                },
                onConsoleLogged = { entry -> pushConsoleEntry(entry) },
                onWebPermissionRequest = { request ->
                    val resources = request.resources ?: emptyArray()
                    val needsCamera = PermissionRequest.RESOURCE_VIDEO_CAPTURE in resources
                    val needsMic = PermissionRequest.RESOURCE_AUDIO_CAPTURE in resources
                    val modes = buildList {
                        if (needsCamera) add(latestProject.permCameraMode)
                        if (needsMic) add(latestProject.permMicrophoneMode)
                    }
                    if (modes.isEmpty() || modes.any { it == ProjectPermissionMode.OFF }) {
                        request.deny()
                        return@LocalProjectChromeClient
                    }
                    val androidPerms = buildList {
                        if (needsCamera) add(Manifest.permission.CAMERA)
                        if (needsMic) add(Manifest.permission.RECORD_AUDIO)
                    }
                    val featureLabel = listOfNotNull(
                        if (needsCamera) "Camera" else null,
                        if (needsMic) "Microphone" else null
                    ).joinToString(" & ")

                    val grantNow = {
                        runWithAndroidPermissions(androidPerms) { granted ->
                            if (granted) request.grant(resources) else request.deny()
                        }
                    }
                    if (modes.all { it == ProjectPermissionMode.ALLOW }) {
                        grantNow()
                    } else {
                        pendingPermissionPrompt = PendingPermissionPrompt(
                            title = "Allow $featureLabel?",
                            message = "\"${latestProject.name}\" is requesting access to your $featureLabel.",
                            onAllow = { rememberChoice ->
                                if (rememberChoice && !latestProject.isTemporary) {
                                    var updated = latestProject
                                    if (needsCamera) updated = updated.copy(permCamera = ProjectPermissionMode.ALLOW.name)
                                    if (needsMic) updated = updated.copy(permMicrophone = ProjectPermissionMode.ALLOW.name)
                                    onUpdateProjectSettings(updated)
                                }
                                grantNow()
                            },
                            onDeny = { request.deny() }
                        )
                    }
                },
                onGeolocationPermissionRequest = { origin, callback ->
                    when (latestProject.permLocationMode) {
                        ProjectPermissionMode.OFF -> callback.invoke(origin, false, false)
                        ProjectPermissionMode.ALLOW -> {
                            runWithAndroidPermissions(
                                listOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION)
                            ) { granted ->
                                callback.invoke(origin, granted, false)
                            }
                        }
                        ProjectPermissionMode.ASK -> {
                            pendingPermissionPrompt = PendingPermissionPrompt(
                                title = "Allow Location?",
                                message = "\"${latestProject.name}\" wants to access your device location.",
                                onAllow = { rememberChoice ->
                                    if (rememberChoice && !latestProject.isTemporary) {
                                        onUpdateProjectSettings(latestProject.copy(permLocation = ProjectPermissionMode.ALLOW.name))
                                    }
                                    runWithAndroidPermissions(
                                        listOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION)
                                    ) { granted ->
                                        callback.invoke(origin, granted, false)
                                    }
                                },
                                onDeny = { callback.invoke(origin, false, false) }
                            )
                        }
                    }
                },
                onOpenFileChooser = { callback, params ->
                    pendingFileUploadCallback?.onReceiveValue(null)
                    pendingFileUploadCallback = callback
                    val accept = params?.acceptTypes?.filter { !it.isNullOrBlank() }?.toTypedArray()
                    uploadFilesLauncher.launch(if (accept.isNullOrEmpty()) arrayOf("*/*") else accept)
                    true
                }
            )
            setDownloadListener { url, _, contentDisposition, mimeType, _ ->
                val guessedName = URLUtil.guessFileName(url, contentDisposition, mimeType)
                    .ifBlank { "download.bin" }
                val cleanMime = mimeType?.takeIf { it.isNotBlank() } ?: "application/octet-stream"
                when {
                    url.startsWith("data:", ignoreCase = true) -> {
                        val bytes = decodeDataUrlBytes(url)
                        if (bytes != null) {
                            pendingDownloadPayload = PendingDownloadPayload(guessedName, cleanMime, dataBytes = bytes)
                            createDownloadLauncher.launch(guessedName)
                        } else {
                            onNotify("Unsupported data download")
                        }
                    }
                    url.startsWith("blob:", ignoreCase = true) -> {
                        evaluateJavascript(
                            LocalProjectWebViewClient.buildBlobFetchScript(url, cleanMime, guessedName),
                            null
                        )
                    }
                    else -> {
                        pendingDownloadPayload = PendingDownloadPayload(guessedName, cleanMime, sourceUrl = url)
                        createDownloadLauncher.launch(guessedName)
                    }
                }
            }
            loadUrl(LocalProjectWebViewClient.buildProjectUrl(project.id, project.entryHtmlPath))
        }
    }

    DisposableEffect(webView) {
        onDispose {
            pendingFileUploadCallback?.onReceiveValue(null)
            pendingFileUploadCallback = null
            WebViewPoolManager.release(webView, bgArgb)
        }
    }

    val useBackHandlerForPolicy = showConsoleSheet ||
        showHudDrawer ||
        showExitConfirmDialog ||
        preferences.runnerConfirmBeforeExit ||
        preferences.runnerBackBehavior == RunnerBackBehavior.DOUBLE_BACK_TO_EXIT ||
        (preferences.runnerBackBehavior == RunnerBackBehavior.WEB_BACK_OR_EXIT && webCanGoBack)

    BackHandler(enabled = useBackHandlerForPolicy) {
        when {
            showExitConfirmDialog -> showExitConfirmDialog = false
            showConsoleSheet -> showConsoleSheet = false
            showHudDrawer -> showHudDrawer = false
            preferences.runnerBackBehavior == RunnerBackBehavior.EXIT_IMMEDIATELY -> attemptRunnerExit()
            preferences.runnerBackBehavior == RunnerBackBehavior.DOUBLE_BACK_TO_EXIT -> {
                val now = System.currentTimeMillis()
                if (now - lastBackPressTimeMs <= 2000L) {
                    attemptRunnerExit()
                } else {
                    lastBackPressTimeMs = now
                    onNotify("Press back again to exit")
                }
            }
            webView.canGoBack() -> {
                webView.goBack()
                webCanGoBack = webView.canGoBack()
            }
            else -> attemptRunnerExit()
        }
    }

    PredictiveBackHandler(enabled = !useBackHandlerForPolicy) { progressFlow ->
        try {
            progressFlow.collect { backEvent ->
                predictiveBackProgress = backEvent.progress
            }
            predictiveBackProgress = 0f
            attemptRunnerExit()
        } catch (_: CancellationException) {
            predictiveBackProgress = 0f
        }
    }

    val errorCount = consoleLogs.count { it.level.equals("ERROR", true) }

    Box(
        modifier = modifier
            .fillMaxSize()
            .graphicsLayer {
                if (predictiveBackProgress > 0f) {
                    val s = 1f - (predictiveBackProgress * 0.08f)
                    scaleX = s
                    scaleY = s
                    translationY = predictiveBackProgress * 48f
                    alpha = 1f - (predictiveBackProgress * 0.25f)
                }
            }
            .background(clay.background)
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .testTag("webapp_runner_overlay")
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            AnimatedVisibility(visible = !isFullScreen) {
                Surface(
                    color = clay.surface,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 8.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            IconButton(
                                onClick = {
                                    if (preferences.runnerBackBehavior == RunnerBackBehavior.WEB_BACK_OR_EXIT && webView.canGoBack()) {
                                        webView.goBack()
                                    } else {
                                        attemptRunnerExit()
                                    }
                                },
                                modifier = Modifier.size(40.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                    contentDescription = "Back",
                                    tint = clay.textPrimary
                                )
                            }

                            ProjectAppIcon(
                                project = project,
                                iconShape = AppIconShape.SQUIRCLE,
                                sizeDp = 32,
                                showBadges = false
                            )

                            Spacer(modifier = Modifier.width(10.dp))

                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = project.name,
                                    style = MaterialTheme.typography.titleSmall,
                                    color = clay.textPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = if (project.isTemporary) "Temporary Run • $currentRelativePage" else currentRelativePage,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = clay.textSecondary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }

                            if (project.isTemporary && onSaveTemporaryProject != null) {
                                ClayCapsuleButton(
                                    onClick = { showSaveTempDialog = true },
                                    containerColor = clay.mint,
                                    contentColor = clay.textPrimary,
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                                    modifier = Modifier
                                        .padding(end = 4.dp)
                                        .testTag("runner_save_temp_button")
                                ) {
                                    Icon(Icons.Filled.Save, contentDescription = null, modifier = Modifier.size(14.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("Save", style = MaterialTheme.typography.labelSmall)
                                }
                            }

                            IconButton(
                                onClick = { showConsoleSheet = true },
                                modifier = Modifier
                                    .size(38.dp)
                                    .testTag("runner_console_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Terminal,
                                    contentDescription = "Console",
                                    tint = if (errorCount > 0) MaterialTheme.colorScheme.error else clay.textSecondary,
                                    modifier = Modifier.size(19.dp)
                                )
                            }

                            IconButton(
                                onClick = { webView.reload() },
                                modifier = Modifier.size(38.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Refresh,
                                    contentDescription = "Reload",
                                    tint = clay.textSecondary,
                                    modifier = Modifier.size(19.dp)
                                )
                            }

                            IconButton(
                                onClick = { showHudDrawer = !showHudDrawer },
                                modifier = Modifier
                                    .size(38.dp)
                                    .testTag("toggle_hud_drawer_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Tune,
                                    contentDescription = "Menu",
                                    tint = clay.textSecondary,
                                    modifier = Modifier.size(19.dp)
                                )
                            }

                            IconButton(
                                onClick = { attemptRunnerExit() },
                                modifier = Modifier
                                    .size(38.dp)
                                    .testTag("exit_webapp_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Close,
                                    contentDescription = "Close",
                                    tint = clay.textSecondary,
                                    modifier = Modifier.size(19.dp)
                                )
                            }
                        }

                        HorizontalDivider(color = clay.divider)

                        if (loadProgress in 1..99) {
                            LinearProgressIndicator(
                                progress = { loadProgress / 100f },
                                color = accent,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(2.dp)
                            )
                        }
                    }
                }
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
            ) {
                AndroidView(
                    factory = { webView },
                    modifier = Modifier.fillMaxSize()
                )

                androidx.compose.animation.AnimatedVisibility(
                    visible = !isPageVisualReady,
                    enter = fadeIn(animationSpec = motion.tweenFast()),
                    exit = fadeOut(animationSpec = motion.tweenNormal())
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(clay.background),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                            modifier = Modifier.padding(32.dp)
                        ) {
                            ProjectAppIcon(
                                project = project,
                                iconShape = preferences.iconShape,
                                sizeDp = 64,
                                showBadges = false
                            )
                            Text(
                                text = project.name,
                                style = MaterialTheme.typography.titleMedium,
                                color = clay.textPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            when (preferences.runnerLoadingStyle) {
                                RunnerLoadingStyle.SPINNER -> {
                                    CircularProgressIndicator(
                                        color = accent,
                                        trackColor = clay.sunken,
                                        strokeWidth = 3.dp,
                                        modifier = Modifier.size(32.dp)
                                    )
                                }
                                RunnerLoadingStyle.PROGRESS_BAR -> {
                                    LinearProgressIndicator(
                                        color = accent,
                                        trackColor = clay.sunken,
                                        modifier = Modifier
                                            .width(140.dp)
                                            .height(4.dp)
                                            .clip(CircleShape)
                                    )
                                }
                                RunnerLoadingStyle.SKELETON -> {
                                    Column(
                                        verticalArrangement = Arrangement.spacedBy(8.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .width(180.dp)
                                                .height(12.dp)
                                                .clip(CircleShape)
                                                .background(clay.sunken)
                                        )
                                        Box(
                                            modifier = Modifier
                                                .width(130.dp)
                                                .height(10.dp)
                                                .clip(CircleShape)
                                                .background(clay.sunken.copy(alpha = 0.7f))
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // Floating HUD Pill when in Fullscreen or enabled in Settings
        if (isFullScreen || preferences.showFloatingHudInApps) {
            Row(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(16.dp)
                    .clayRaised(
                        surfaceColor = clay.surface,
                        highlightColor = clay.highlightShadow,
                        shadowColor = clay.dropShadow,
                        cornerRadius = 100.dp,
                        elevation = 6.dp,
                        isDark = clay.isDark,
                        flatTonalOnly = motion.shadowsDisabled
                    )
                    .clayPress(clipShape = CircleShape) { showHudDrawer = !showHudDrawer }
                    .padding(horizontal = 16.dp, vertical = 10.dp)
                    .testTag("floating_webnest_hud_pill"),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    imageVector = Icons.Filled.Layers,
                    contentDescription = "Menu",
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(16.dp)
                )
                Text(
                    text = if (errorCount > 0) "Menu ($errorCount!)" else "Menu",
                    style = MaterialTheme.typography.labelMedium,
                    color = if (errorCount > 0) MaterialTheme.colorScheme.error else clay.textPrimary
                )
            }
        }

        // Slide-Up Soft Clay Runtime Menu
        AnimatedVisibility(
            visible = showHudDrawer,
            modifier = Modifier.align(Alignment.BottomCenter)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(12.dp)
                    .clayRaised(
                        surfaceColor = clay.surface,
                        highlightColor = clay.highlightShadow,
                        shadowColor = clay.dropShadow,
                        cornerRadius = 28.dp,
                        elevation = 8.dp,
                        isDark = clay.isDark
                    )
                    .clip(RoundedCornerShape(28.dp))
                    .padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = project.name,
                        style = MaterialTheme.typography.titleMedium,
                        color = clay.textPrimary
                    )
                    IconButton(onClick = { showHudDrawer = false }) {
                        Icon(Icons.Filled.Close, contentDescription = "Close", tint = clay.textSecondary)
                    }
                }

                if (allHtmlPages.size > 1) {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        allHtmlPages.forEach { htmlPage ->
                            val active = currentRelativePage.equals(htmlPage, ignoreCase = true)
                            ClayCapsuleChip(
                                selected = active,
                                onClick = {
                                    webView.loadUrl(
                                        LocalProjectWebViewClient.buildProjectUrl(project.id, htmlPage)
                                    )
                                    showHudDrawer = false
                                },
                                label = htmlPage
                            )
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    ClayCapsuleButton(
                        onClick = {
                            webView.loadUrl(
                                LocalProjectWebViewClient.buildProjectUrl(project.id, project.entryHtmlPath)
                            )
                            showHudDrawer = false
                        },
                        containerColor = clay.periwinkle,
                        contentColor = clay.textPrimary,
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Filled.Home, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Home", style = MaterialTheme.typography.labelMedium)
                    }

                    ClayCapsuleButton(
                        onClick = {
                            isFullScreen = !isFullScreen
                            if (!project.isTemporary) {
                                onUpdateProjectSettings(project.copy(immersiveFullScreen = isFullScreen))
                            }
                        },
                        containerColor = clay.mint,
                        contentColor = clay.textPrimary,
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(
                            imageVector = if (isFullScreen) Icons.Filled.FullscreenExit else Icons.Filled.Fullscreen,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(if (isFullScreen) "Header" else "Fullscreen", style = MaterialTheme.typography.labelMedium)
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    ClayCapsuleButton(
                        onClick = {
                            isDesktopViewport = !isDesktopViewport
                            webView.settings.useWideViewPort = isDesktopViewport
                            webView.settings.loadWithOverviewMode = isDesktopViewport
                            webView.reload()
                            if (!project.isTemporary) {
                                onUpdateProjectSettings(project.copy(viewportDesktopMode = isDesktopViewport))
                            }
                        },
                        containerColor = clay.lilac,
                        contentColor = clay.textPrimary,
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(
                            imageVector = if (isDesktopViewport) Icons.Filled.PhoneAndroid else Icons.Filled.Computer,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(if (isDesktopViewport) "Mobile" else "Desktop", style = MaterialTheme.typography.labelMedium)
                    }

                    ClayCapsuleButton(
                        onClick = {
                            showHudDrawer = false
                            showConsoleSheet = true
                        },
                        containerColor = if (errorCount > 0) clay.rose else clay.sand,
                        contentColor = clay.textPrimary,
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Filled.Terminal, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Console (${consoleLogs.size})", style = MaterialTheme.typography.labelMedium)
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    ClayCapsuleButton(
                        onClick = {
                            showHudDrawer = false
                            ScreenshotCaptureHelper.captureWebViewBitmap(webView, fullPage = false) { bmp ->
                                if (bmp != null) capturedScreenshot = bmp else onNotify("Capture failed")
                            }
                        },
                        containerColor = clay.periwinkle,
                        contentColor = clay.textPrimary,
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Filled.CameraAlt, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Shot (View)", style = MaterialTheme.typography.labelMedium)
                    }
                    ClayCapsuleButton(
                        onClick = {
                            showHudDrawer = false
                            ScreenshotCaptureHelper.captureWebViewBitmap(webView, fullPage = true) { bmp ->
                                if (bmp != null) capturedScreenshot = bmp else onNotify("Full capture failed")
                            }
                        },
                        containerColor = clay.peach,
                        contentColor = clay.textPrimary,
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Filled.CameraAlt, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Shot (Full)", style = MaterialTheme.typography.labelMedium)
                    }
                }

                if (onOpenInEditor != null && !project.isTemporary) {
                    ClayCapsuleButton(
                        onClick = {
                            showHudDrawer = false
                            onOpenInEditor(currentRelativePage, null)
                        },
                        containerColor = clay.sky,
                        contentColor = clay.textPrimary,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Filled.Code, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Edit Code", style = MaterialTheme.typography.labelLarge)
                    }
                }

                ClayCapsuleButton(
                    onClick = { attemptRunnerExit() },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.AutoMirrored.Filled.ExitToApp, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Exit Project", style = MaterialTheme.typography.labelLarge)
                }
            }
        }
    }

    if (showConsoleSheet) {
        ConsoleBottomSheet(
            logs = consoleLogs,
            projectDir = projectDir,
            onDismiss = { showConsoleSheet = false },
            onClearLogs = { consoleLogs.clear() },
            onEvaluateJs = { expr ->
                webView.evaluateJavascript(expr) { result ->
                    pushConsoleEntry(
                        WebConsoleEntry(
                            level = "LOG",
                            message = "> $expr\n< ${result ?: "undefined"}",
                            sourceId = "console",
                            sourceType = "EVAL"
                        )
                    )
                }
            },
            onJumpToFileLine = if (onOpenInEditor != null && !project.isTemporary) {
                { relPath, line ->
                    showConsoleSheet = false
                    onOpenInEditor(relPath, line)
                }
            } else null,
            onCopiedForAi = onNotify
        )
    }

    val shot = capturedScreenshot
    if (shot != null) {
        ScreenshotPreviewSheet(
            bitmap = shot,
            project = project,
            onDismiss = {
                capturedScreenshot = null
                if (!shot.isRecycled) shot.recycle()
            },
            onSaveToGallery = {
                scope.launch {
                    ScreenshotCaptureHelper.saveBitmapToGallery(context, shot, project.name)
                        .onSuccess { onNotify("Saved screenshot to Gallery (Pictures/WebNest)") }
                        .onFailure { err -> onNotify("Save failed: ${err.message}") }
                }
            },
            onShare = {
                scope.launch {
                    ScreenshotCaptureHelper.createShareablePngUri(context, shot, project.name)
                        .onSuccess { shareUri ->
                            val intent = Intent(Intent.ACTION_SEND).apply {
                                type = "image/png"
                                putExtra(Intent.EXTRA_STREAM, shareUri)
                                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                            }
                            context.startActivity(Intent.createChooser(intent, "Share Screenshot"))
                        }
                        .onFailure { err -> onNotify("Share failed: ${err.message}") }
                }
            },
            onUseAsCover = if (!project.isTemporary && onSetCoverBitmap != null) {
                {
                    onSetCoverBitmap(shot)
                    capturedScreenshot = null
                }
            } else null
        )
    }

    // "Ask when first needed" Permission Prompt Dialog
    val prompt = pendingPermissionPrompt
    if (prompt != null) {
        AlertDialog(
            onDismissRequest = {
                prompt.onDeny()
                pendingPermissionPrompt = null
            },
            containerColor = clay.surface,
            shape = RoundedCornerShape(28.dp),
            title = { Text(prompt.title, color = clay.textPrimary) },
            text = { Text(prompt.message, color = clay.textSecondary) },
            confirmButton = {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    TextButton(
                        onClick = {
                            prompt.onAllow(false)
                            pendingPermissionPrompt = null
                        }
                    ) { Text("Allow Once") }
                    ClayCapsuleButton(
                        onClick = {
                            prompt.onAllow(true)
                            pendingPermissionPrompt = null
                        },
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp)
                    ) { Text("Always Allow", style = MaterialTheme.typography.labelMedium) }
                }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        prompt.onDeny()
                        pendingPermissionPrompt = null
                    }
                ) { Text("Deny") }
            }
        )
    }

    // External Link Policy Prompt ("Ask" mode)
    val externalUrl = pendingExternalLinkUrl
    if (externalUrl != null) {
        AlertDialog(
            onDismissRequest = { pendingExternalLinkUrl = null },
            containerColor = clay.surface,
            shape = RoundedCornerShape(28.dp),
            title = { Text("Open external link?", color = clay.textPrimary) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = "\"${project.name}\" tried to open a link outside WebNest:",
                        style = MaterialTheme.typography.bodySmall,
                        color = clay.textSecondary
                    )
                    Text(
                        text = externalUrl,
                        fontFamily = JetBrainsMonoFamily,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary,
                        maxLines = 4,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            },
            confirmButton = {
                ClayCapsuleButton(
                    onClick = {
                        pendingExternalLinkUrl = null
                        openExternalUrl(externalUrl)
                    },
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp)
                ) { Text("Open in Browser") }
            },
            dismissButton = {
                TextButton(onClick = { pendingExternalLinkUrl = null }) { Text("Cancel") }
            }
        )
    }

    if (showSaveTempDialog && onSaveTemporaryProject != null) {
        AlertDialog(
            onDismissRequest = { showSaveTempDialog = false },
            containerColor = clay.surface,
            title = { Text("Save Quick Run as Project") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    ClaySunkenTextField(
                        value = saveTempName,
                        onValueChange = { saveTempName = it },
                        placeholder = "Project Name",
                        cornerRadius = 16.dp,
                        modifier = Modifier.fillMaxWidth()
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        DefaultProjectCategories.filter { it != "All" }.forEach { cat ->
                            ClayCapsuleChip(
                                selected = saveTempCategory == cat,
                                onClick = { saveTempCategory = cat },
                                label = cat
                            )
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        onSaveTemporaryProject(saveTempName.ifBlank { "Saved Quick Run" }, saveTempCategory)
                        showSaveTempDialog = false
                    }
                ) { Text("Save") }
            },
            dismissButton = {
                TextButton(onClick = { showSaveTempDialog = false }) { Text("Cancel") }
            }
        )
    }

    if (showExitConfirmDialog) {
        AlertDialog(
            onDismissRequest = { showExitConfirmDialog = false },
            containerColor = clay.surface,
            shape = RoundedCornerShape(28.dp),
            title = { Text("Exit ${project.name}?", color = clay.textPrimary) },
            text = {
                Text(
                    "Any unsaved form state inside this web app will remain only if stored in localStorage.",
                    color = clay.textSecondary
                )
            },
            confirmButton = {
                ClayCapsuleButton(
                    onClick = {
                        showExitConfirmDialog = false
                        onExitToLauncher()
                    },
                    containerColor = clay.peach,
                    contentColor = clay.textPrimary,
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp)
                ) { Text("Exit") }
            },
            dismissButton = {
                TextButton(onClick = { showExitConfirmDialog = false }) { Text("Stay") }
            }
        )
    }
}

private fun decodeDataUrlBytes(dataUrl: String): ByteArray? {
    return runCatching {
        val commaIdx = dataUrl.indexOf(',')
        if (commaIdx < 0) return null
        val header = dataUrl.substring(0, commaIdx)
        val payload = dataUrl.substring(commaIdx + 1)
        if (header.contains(";base64", ignoreCase = true)) {
            Base64.decode(payload, Base64.DEFAULT)
        } else {
            Uri.decode(payload).toByteArray(Charsets.UTF_8)
        }
    }.getOrNull()
}
