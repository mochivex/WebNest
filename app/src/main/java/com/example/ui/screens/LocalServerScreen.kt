package com.example.ui.screens

import android.Manifest
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Dns
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.QrCode2
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.data.ServerAutoStopOption
import com.example.data.TunnelProvider
import com.example.data.WebNestPreferences
import com.example.data.WebProjectEntity
import com.example.engine.LocalServerStatus
import com.example.engine.OnlineTunnelState
import com.example.engine.OnlineTunnelStatus
import com.example.engine.ServerRequestLog
import com.example.engine.ZipProjectManager
import com.example.ui.components.ClayCapsuleButton
import com.example.ui.components.ClayCapsuleChip
import com.example.ui.components.ClayCard
import com.example.ui.components.ClayCircularIconButton
import com.example.ui.components.ClayGroupContainer
import com.example.ui.components.ClayIconBadge
import com.example.ui.components.ClaySunkenTextField
import com.example.ui.components.ClaySwitch
import com.example.ui.components.ClayToggleRow
import com.example.ui.components.rememberClayPalette
import com.example.ui.theme.JetBrainsMonoFamily
import java.util.Locale

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun LocalServerScreen(
    projects: List<WebProjectEntity>,
    preferences: WebNestPreferences,
    serverStatus: LocalServerStatus,
    onlineTunnelStatus: OnlineTunnelStatus,
    requestLogs: List<ServerRequestLog>,
    onToggleServer: (Boolean) -> Unit,
    onUpdatePort: (Int) -> Unit,
    onToggleAllowLan: (Boolean) -> Unit,
    onToggleAutoStart: (Boolean) -> Unit,
    onSetServerAutoStopMinutes: (Int) -> Unit,
    onSetCorsEnabled: (Boolean) -> Unit,
    onSetCustom404Html: (String) -> Unit,
    onSetWifiPinEnabled: (Boolean) -> Unit,
    onSetWifiPin: (String) -> Unit,
    onSetLiveReloadEnabled: (Boolean) -> Unit,
    onSetRemoteConsoleEnabled: (Boolean) -> Unit,
    onToggleShareOnline: (Boolean) -> Unit,
    onRetryShareOnline: () -> Unit,
    onAcceptShareOnlineWarning: () -> Unit,
    onSetShareOnlineProvider: (TunnelProvider) -> Unit,
    onSetShareOnlineAutoOffMinutes: (Int) -> Unit,
    onSetShareOnlinePasswordEnabled: (Boolean) -> Unit,
    onSetShareOnlinePassword: (String) -> Unit,
    onUpdateProjectSlug: (WebProjectEntity, String) -> Unit,
    onClearRequestLogs: () -> Unit,
    onEnsureServerAndOpenBrowser: (WebProjectEntity?) -> Unit,
    onNotifyCopied: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val clay = rememberClayPalette()
    val context = LocalContext.current

    var portInput by remember(preferences.serverPort) {
        mutableStateOf(preferences.serverPort.toString())
    }
    var wifiPinInput by remember(preferences.serverWifiPin) {
        mutableStateOf(preferences.serverWifiPin)
    }
    var onlinePasswordInput by remember(preferences.shareOnlinePassword) {
        mutableStateOf(preferences.shareOnlinePassword)
    }

    var qrTarget by remember { mutableStateOf<QrProjectTarget?>(null) }
    var showLogsSheet by remember { mutableStateOf(false) }
    var showCustom404Dialog by remember { mutableStateOf(false) }
    var showWifiWarningDialog by remember { mutableStateOf(false) }
    var showShareOnlineConfirmDialog by remember { mutableStateOf(false) }
    var editingSlugProject by remember { mutableStateOf<WebProjectEntity?>(null) }
    var pendingPermissionCallback by remember { mutableStateOf<(() -> Unit)?>(null) }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) {
        pendingPermissionCallback?.invoke()
        pendingPermissionCallback = null
    }

    fun runWithNotificationPermission(action: () -> Unit) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) {
                pendingPermissionCallback = action
                notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                return
            }
        }
        action()
    }

    val activePort = if (serverStatus.isRunning) serverStatus.port else preferences.serverPort
    val lanHost = serverStatus.lanIp
    val publicRoot = if (onlineTunnelStatus.state == OnlineTunnelState.ONLINE) {
        onlineTunnelStatus.publicUrl?.trimEnd('/')
    } else null

    val uniqueSlugs = remember(projects) {
        ZipProjectManager.resolveUniqueSlugs(projects)
    }
    val errorCount = remember(requestLogs) {
        requestLogs.count { it.statusCode >= 400 }
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .testTag("local_server_screen"),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(20.dp)
    ) {
        // Header + Request Logs pill button
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(
                    modifier = Modifier.weight(1f).padding(end = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Text(
                        text = "Server",
                        style = MaterialTheme.typography.displayLarge,
                        color = clay.textPrimary
                    )
                    Text(
                        text = "Local HTTP, live reload & public link",
                        style = MaterialTheme.typography.bodySmall,
                        color = clay.textSecondary
                    )
                }

                ClayCapsuleButton(
                    onClick = { showLogsSheet = true },
                    containerColor = if (errorCount > 0) clay.peach else clay.sky,
                    contentColor = clay.textPrimary,
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                    modifier = Modifier.testTag("open_request_logs_button")
                ) {
                    Icon(
                        imageVector = Icons.Filled.ReceiptLong,
                        contentDescription = null,
                        modifier = Modifier.size(17.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = if (requestLogs.isEmpty()) "Logs" else "Logs (${requestLogs.size})",
                        style = MaterialTheme.typography.labelLarge
                    )
                }
            }
        }

        // 1. Local Server Card
        item {
            val statusCardColor = if (serverStatus.isRunning) clay.mint else clay.peach
            val indicatorColor = if (serverStatus.isRunning) Color(0xFF16A34A) else Color(0xFFD97706)
            val buttonColor = if (serverStatus.isRunning) Color(0xFFE05353) else MaterialTheme.colorScheme.primary

            ClayCard(
                containerColor = statusCardColor,
                cornerRadius = 30.dp,
                elevation = 7.dp,
                contentPadding = PaddingValues(20.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    ClayIconBadge(
                        icon = Icons.Filled.Dns,
                        containerColor = clay.surface,
                        size = 48.dp,
                        iconSize = 22.dp,
                        cornerRadius = 18.dp,
                        iconTint = indicatorColor
                    )
                    Spacer(modifier = Modifier.width(14.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(9.dp)
                                    .clip(CircleShape)
                                    .background(indicatorColor)
                            )
                            Text(
                                text = if (serverStatus.isRunning) "Server Running" else "Server Stopped",
                                style = MaterialTheme.typography.titleLarge,
                                color = clay.textPrimary
                            )
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = if (serverStatus.isRunning) {
                                "Listening on http://localhost:$activePort/"
                            } else {
                                "Ready on port $activePort"
                            },
                            fontFamily = JetBrainsMonoFamily,
                            style = MaterialTheme.typography.bodySmall,
                            color = clay.textPrimary.copy(alpha = 0.82f)
                        )
                        val remainingStop = serverStatus.autoStopRemainingSeconds
                        if (serverStatus.isRunning && remainingStop != null) {
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "Auto-stop in ${formatCountdown(remainingStop)}",
                                style = MaterialTheme.typography.labelSmall,
                                color = clay.textPrimary.copy(alpha = 0.78f)
                            )
                        }
                    }
                }

                if (!serverStatus.errorMessage.isNullOrBlank()) {
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = serverStatus.errorMessage,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error
                    )
                }

                Spacer(modifier = Modifier.height(18.dp))

                ClayCapsuleButton(
                    onClick = {
                        if (serverStatus.isRunning) {
                            onToggleServer(false)
                        } else {
                            runWithNotificationPermission { onToggleServer(true) }
                        }
                    },
                    containerColor = buttonColor,
                    contentColor = Color.White,
                    contentPadding = PaddingValues(horizontal = 24.dp, vertical = 14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("local_server_switch")
                ) {
                    Icon(
                        imageVector = if (serverStatus.isRunning) Icons.Filled.Stop else Icons.Filled.PlayArrow,
                        contentDescription = null,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = if (serverStatus.isRunning) "Stop Server" else "Start Server",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }

        // 2. Share Online Card (right below Local Server)
        item {
            val isTunnelOn = onlineTunnelStatus.state == OnlineTunnelState.CONNECTING ||
                onlineTunnelStatus.state == OnlineTunnelState.ONLINE
            val tunnelCardColor = when (onlineTunnelStatus.state) {
                OnlineTunnelState.ONLINE -> clay.sky
                OnlineTunnelState.CONNECTING -> clay.periwinkle
                OnlineTunnelState.ERROR -> clay.rose
                OnlineTunnelState.OFF -> clay.surface
            }

            ClayCard(
                containerColor = tunnelCardColor,
                cornerRadius = 30.dp,
                elevation = 6.dp,
                contentPadding = PaddingValues(20.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("share_online_card")
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    ClayIconBadge(
                        icon = Icons.Filled.Public,
                        containerColor = clay.surface,
                        size = 44.dp,
                        iconSize = 20.dp,
                        cornerRadius = 16.dp,
                        iconTint = when (onlineTunnelStatus.state) {
                            OnlineTunnelState.ONLINE -> Color(0xFF16A34A)
                            OnlineTunnelState.ERROR -> MaterialTheme.colorScheme.error
                            else -> MaterialTheme.colorScheme.primary
                        }
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                        Text(
                            text = "Share Online",
                            style = MaterialTheme.typography.titleLarge,
                            color = clay.textPrimary
                        )
                        Text(
                            text = when (onlineTunnelStatus.state) {
                                OnlineTunnelState.OFF -> "Temporary public link (changes each time)"
                                OnlineTunnelState.CONNECTING -> "Connecting via ${onlineTunnelStatus.activeProvider?.label ?: "tunnel"}..."
                                OnlineTunnelState.ONLINE -> "Live via ${onlineTunnelStatus.activeProvider?.label ?: "SSH"} • link changes each session"
                                OnlineTunnelState.ERROR -> "Connection failed"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = clay.textSecondary
                        )
                    }
                    ClaySwitch(
                        checked = isTunnelOn,
                        onCheckedChange = { enable ->
                            if (enable) {
                                if (!preferences.shareOnlineWarningAccepted) {
                                    showShareOnlineConfirmDialog = true
                                } else {
                                    runWithNotificationPermission { onToggleShareOnline(true) }
                                }
                            } else {
                                onToggleShareOnline(false)
                            }
                        },
                        modifier = Modifier.testTag("share_online_switch")
                    )
                }

                // Connecting Spinner
                AnimatedVisibility(visible = onlineTunnelStatus.state == OnlineTunnelState.CONNECTING) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(20.dp),
                            strokeWidth = 2.5.dp,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = "Opening reverse SSH tunnel...",
                            style = MaterialTheme.typography.bodySmall,
                            color = clay.textPrimary
                        )
                    }
                }

                // Online URL + Copy / Open / Share / QR + Countdown
                AnimatedVisibility(
                    visible = onlineTunnelStatus.state == OnlineTunnelState.ONLINE &&
                        !onlineTunnelStatus.publicUrl.isNullOrBlank()
                ) {
                    val activePublicUrl = onlineTunnelStatus.publicUrl ?: ""
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        ClayCard(
                            containerColor = clay.surface,
                            cornerRadius = 18.dp,
                            elevation = 3.dp,
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = activePublicUrl,
                                fontFamily = JetBrainsMonoFamily,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                            val tunnelRemaining = onlineTunnelStatus.remainingAutoOffSeconds
                            if (tunnelRemaining != null) {
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = "Auto-off in ${formatCountdown(tunnelRemaining)}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = clay.textSecondary
                                )
                            }
                        }

                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            ClayCircularIconButton(
                                onClick = {
                                    copyToClipboard(context, activePublicUrl)
                                    onNotifyCopied("Copied $activePublicUrl")
                                },
                                icon = Icons.Filled.ContentCopy,
                                contentDescription = "Copy public link",
                                size = 46.dp,
                                containerColor = clay.surface
                            )
                            ClayCircularIconButton(
                                onClick = { openInExternalBrowser(context, activePublicUrl) },
                                icon = Icons.AutoMirrored.Filled.OpenInNew,
                                contentDescription = "Open public link",
                                size = 46.dp,
                                containerColor = clay.surface
                            )
                            ClayCircularIconButton(
                                onClick = { shareUrl(context, activePublicUrl) },
                                icon = Icons.Filled.Share,
                                contentDescription = "Share public link",
                                size = 46.dp,
                                containerColor = clay.surface
                            )
                            ClayCircularIconButton(
                                onClick = {
                                    qrTarget = QrProjectTarget(
                                        title = "Public Server Link",
                                        localUrl = "http://localhost:$activePort/",
                                        lanUrl = if (preferences.serverAllowLan && !lanHost.isNullOrBlank()) {
                                            "http://$lanHost:$activePort/"
                                        } else null,
                                        publicUrl = activePublicUrl
                                    )
                                },
                                icon = Icons.Filled.QrCode2,
                                contentDescription = "Show QR code",
                                size = 46.dp,
                                containerColor = clay.surface
                            )
                        }
                    }
                }

                // Error State + Retry
                AnimatedVisibility(visible = onlineTunnelStatus.state == OnlineTunnelState.ERROR) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = onlineTunnelStatus.errorMessage ?: "Could not open public tunnel.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.error
                        )
                        ClayCapsuleButton(
                            onClick = { runWithNotificationPermission(onRetryShareOnline) },
                            contentPadding = PaddingValues(horizontal = 18.dp, vertical = 10.dp),
                            modifier = Modifier.testTag("share_online_retry_button")
                        ) {
                            Icon(Icons.Filled.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Retry", style = MaterialTheme.typography.labelLarge)
                        }
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))
                HorizontalDivider(color = clay.divider)
                Spacer(modifier = Modifier.height(12.dp))

                // Provider Selection
                Text(
                    text = "Tunnel Provider",
                    style = MaterialTheme.typography.labelLarge,
                    color = clay.textPrimary
                )
                Spacer(modifier = Modifier.height(8.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    TunnelProvider.entries.forEach { provider ->
                        ClayCapsuleChip(
                            selected = preferences.shareOnlineProvider == provider,
                            onClick = { onSetShareOnlineProvider(provider) },
                            label = provider.label
                        )
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))
                Text(
                    text = "Auto-off Timer",
                    style = MaterialTheme.typography.labelLarge,
                    color = clay.textPrimary
                )
                Spacer(modifier = Modifier.height(8.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    ServerAutoStopOption.entries.forEach { option ->
                        ClayCapsuleChip(
                            selected = preferences.shareOnlineAutoOffMinutes == option.minutes,
                            onClick = { onSetShareOnlineAutoOffMinutes(option.minutes) },
                            label = option.label
                        )
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))
                HorizontalDivider(color = clay.divider)
                Spacer(modifier = Modifier.height(6.dp))

                ClayToggleRow(
                    title = "Password protect public link",
                    subtitle = "Require a password page before visitors can view projects",
                    checked = preferences.shareOnlinePasswordEnabled,
                    onCheckedChange = onSetShareOnlinePasswordEnabled
                )

                AnimatedVisibility(visible = preferences.shareOnlinePasswordEnabled) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 6.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        ClaySunkenTextField(
                            value = onlinePasswordInput,
                            onValueChange = {
                                onlinePasswordInput = it
                                onSetShareOnlinePassword(it)
                            },
                            placeholder = "Set access password",
                            singleLine = true,
                            visualTransformation = PasswordVisualTransformation(),
                            cornerRadius = 18.dp,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }

        // 3. Server Options Card
        item {
            ClayGroupContainer {
                Text(
                    text = "Server Options",
                    style = MaterialTheme.typography.titleMedium,
                    color = clay.textPrimary
                )
                Spacer(modifier = Modifier.height(10.dp))

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
                        Text(
                            text = "Port",
                            style = MaterialTheme.typography.titleSmall,
                            color = clay.textPrimary
                        )
                        Text(
                            text = "Default 8080 (auto-picks free port if busy)",
                            style = MaterialTheme.typography.bodySmall,
                            color = clay.textSecondary
                        )
                    }

                    ClaySunkenTextField(
                        value = portInput,
                        onValueChange = { raw ->
                            val filtered = raw.filter { it.isDigit() }.take(5)
                            portInput = filtered
                            val parsed = filtered.toIntOrNull()
                            if (parsed != null && parsed in 1024..65535) {
                                onUpdatePort(parsed)
                            }
                        },
                        placeholder = "8080",
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        cornerRadius = 18.dp,
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                        modifier = Modifier.width(96.dp)
                    )
                }

                Spacer(modifier = Modifier.height(10.dp))
                HorizontalDivider(color = clay.divider)
                Spacer(modifier = Modifier.height(6.dp))

                ClayToggleRow(
                    title = "Auto-start on launch",
                    subtitle = "Start local HTTP server when WebNest opens",
                    checked = preferences.serverAutoStart,
                    onCheckedChange = onToggleAutoStart
                )

                HorizontalDivider(color = clay.divider)
                Spacer(modifier = Modifier.height(10.dp))

                Text(
                    text = "Auto-stop timer",
                    style = MaterialTheme.typography.titleSmall,
                    color = clay.textPrimary
                )
                Spacer(modifier = Modifier.height(8.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    ServerAutoStopOption.entries.forEach { option ->
                        ClayCapsuleChip(
                            selected = preferences.serverAutoStopMinutes == option.minutes,
                            onClick = { onSetServerAutoStopMinutes(option.minutes) },
                            label = option.label
                        )
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))
                HorizontalDivider(color = clay.divider)

                ClayToggleRow(
                    title = "Browser live reload",
                    subtitle = "Reload open browser pages when files are saved",
                    checked = preferences.liveReloadEnabled,
                    onCheckedChange = onSetLiveReloadEnabled,
                    modifier = Modifier.testTag("live_reload_switch")
                )

                HorizontalDivider(color = clay.divider)

                ClayToggleRow(
                    title = "Debug console for other devices",
                    subtitle = "Inject offline console, network & DOM overlay into served pages",
                    checked = preferences.serverRemoteConsole,
                    onCheckedChange = onSetRemoteConsoleEnabled,
                    modifier = Modifier.testTag("remote_console_switch")
                )

                HorizontalDivider(color = clay.divider)

                ClayToggleRow(
                    title = "CORS headers",
                    subtitle = "Allow cross-origin fetch and API requests",
                    checked = preferences.serverCorsEnabled,
                    onCheckedChange = onSetCorsEnabled,
                    modifier = Modifier.testTag("cors_switch")
                )

                HorizontalDivider(color = clay.divider)

                // Custom 404 Page Row
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(CircleShape)
                        .clickable { showCustom404Dialog = true }
                        .padding(vertical = 12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
                        Text(
                            text = "Custom 404 page",
                            style = MaterialTheme.typography.titleSmall,
                            color = clay.textPrimary
                        )
                        Text(
                            text = if (preferences.serverCustom404Html.isBlank()) {
                                "Using default WebNest 404 page"
                            } else {
                                "Custom HTML fallback active"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = clay.textSecondary
                        )
                    }
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                        contentDescription = "Edit custom 404 page",
                        tint = clay.textSecondary
                    )
                }

                HorizontalDivider(color = clay.divider)

                ClayToggleRow(
                    title = "Allow other devices on Wi-Fi",
                    subtitle = if (preferences.serverAllowLan) {
                        if (!lanHost.isNullOrBlank()) "LAN IP: $lanHost" else "Connect to Wi-Fi for LAN address"
                    } else {
                        "Share on local Wi-Fi network with QR code"
                    },
                    checked = preferences.serverAllowLan,
                    onCheckedChange = { allow ->
                        if (allow && !preferences.serverAllowLan) {
                            showWifiWarningDialog = true
                        } else {
                            onToggleAllowLan(allow)
                        }
                    },
                    modifier = Modifier.testTag("allow_lan_switch")
                )

                AnimatedVisibility(visible = preferences.serverAllowLan) {
                    Column {
                        HorizontalDivider(color = clay.divider)
                        ClayToggleRow(
                            title = "Require PIN on Wi-Fi",
                            subtitle = "Ask other devices for a PIN before opening projects",
                            checked = preferences.serverWifiPinEnabled,
                            onCheckedChange = onSetWifiPinEnabled
                        )
                        AnimatedVisibility(visible = preferences.serverWifiPinEnabled) {
                            ClaySunkenTextField(
                                value = wifiPinInput,
                                onValueChange = { raw ->
                                    val clean = raw.filter { it.isLetterOrDigit() }.take(12)
                                    wifiPinInput = clean
                                    onSetWifiPin(clean)
                                },
                                placeholder = "Enter Wi-Fi PIN (e.g. 1234)",
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                                visualTransformation = PasswordVisualTransformation(),
                                cornerRadius = 18.dp,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(top = 4.dp, bottom = 6.dp)
                            )
                        }
                    }
                }
            }
        }

        // 4. Project Links Header
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Project Links",
                    style = MaterialTheme.typography.headlineMedium,
                    color = clay.textPrimary
                )
                Text(
                    text = if (serverStatus.isRunning) "Live" else "Offline",
                    style = MaterialTheme.typography.labelMedium,
                    color = if (serverStatus.isRunning) Color(0xFF16A34A) else clay.textSecondary
                )
            }
        }

        // 5. Project Links List (with editable /slug/ & per-project QR sheet)
        item {
            ClayGroupContainer(contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp)) {
                if (projects.isEmpty()) {
                    val rootUrl = "http://localhost:$activePort/"
                    val lanUrl = if (preferences.serverAllowLan && !lanHost.isNullOrBlank()) {
                        "http://$lanHost:$activePort/"
                    } else null
                    val onlineUrl = publicRoot?.let { "$it/" }
                    ServerProjectLinkRow(
                        title = "Server Index",
                        slug = null,
                        localUrl = rootUrl,
                        lanUrl = lanUrl,
                        publicUrl = onlineUrl,
                        onEditSlug = null,
                        onCopy = { url ->
                            copyToClipboard(context, url)
                            onNotifyCopied("Copied $url")
                        },
                        onOpen = {
                            runWithNotificationPermission { onEnsureServerAndOpenBrowser(null) }
                        },
                        onShare = { url -> shareUrl(context, url) },
                        onShowQr = {
                            qrTarget = QrProjectTarget(
                                title = "Server Index",
                                localUrl = rootUrl,
                                lanUrl = lanUrl,
                                publicUrl = onlineUrl
                            )
                        }
                    )
                } else {
                    projects.forEachIndexed { index, project ->
                        val slug = uniqueSlugs[project.id] ?: ZipProjectManager.resolveUrlSlug(project)
                        val localUrl = "http://localhost:$activePort/$slug/"
                        val lanUrl = if (preferences.serverAllowLan && !lanHost.isNullOrBlank()) {
                            "http://$lanHost:$activePort/$slug/"
                        } else null
                        val onlineUrl = publicRoot?.let { "$it/$slug/" }

                        ServerProjectLinkRow(
                            title = project.name,
                            slug = slug,
                            localUrl = localUrl,
                            lanUrl = lanUrl,
                            publicUrl = onlineUrl,
                            onEditSlug = { editingSlugProject = project },
                            onCopy = { url ->
                                copyToClipboard(context, url)
                                onNotifyCopied("Copied $url")
                            },
                            onOpen = {
                                runWithNotificationPermission { onEnsureServerAndOpenBrowser(project) }
                            },
                            onShare = { url -> shareUrl(context, url) },
                            onShowQr = {
                                qrTarget = QrProjectTarget(
                                    title = project.name,
                                    localUrl = localUrl,
                                    lanUrl = lanUrl,
                                    publicUrl = onlineUrl
                                )
                            }
                        )
                        if (index < projects.lastIndex) {
                            HorizontalDivider(color = clay.divider)
                        }
                    }
                }
            }
        }

        item {
            Spacer(modifier = Modifier.height(16.dp))
        }
    }

    // Bottom Sheets & Dialogs
    qrTarget?.let { target ->
        ProjectQrBottomSheet(
            target = target,
            onDismiss = { qrTarget = null },
            onNotifyCopied = onNotifyCopied
        )
    }

    if (showLogsSheet) {
        RequestLogsBottomSheet(
            logs = requestLogs,
            onClearLogs = onClearRequestLogs,
            onDismiss = { showLogsSheet = false },
            onNotifyCopied = onNotifyCopied
        )
    }

    editingSlugProject?.let { proj ->
        val assigned = uniqueSlugs[proj.id] ?: ZipProjectManager.resolveUrlSlug(proj)
        EditProjectSlugDialog(
            project = proj,
            currentAssignedSlug = assigned,
            onDismiss = { editingSlugProject = null },
            onSave = { newSlug ->
                onUpdateProjectSlug(proj, newSlug)
                editingSlugProject = null
            }
        )
    }

    if (showCustom404Dialog) {
        Custom404EditorDialog(
            initialHtml = preferences.serverCustom404Html,
            onDismiss = { showCustom404Dialog = false },
            onSave = { html ->
                onSetCustom404Html(html)
                showCustom404Dialog = false
            }
        )
    }

    if (showWifiWarningDialog) {
        WifiSharingWarningDialog(
            onConfirm = {
                showWifiWarningDialog = false
                onToggleAllowLan(true)
            },
            onDismiss = { showWifiWarningDialog = false }
        )
    }

    if (showShareOnlineConfirmDialog) {
        ShareOnlineConfirmDialog(
            onConfirm = {
                showShareOnlineConfirmDialog = false
                onAcceptShareOnlineWarning()
                runWithNotificationPermission { onToggleShareOnline(true) }
            },
            onDismiss = { showShareOnlineConfirmDialog = false }
        )
    }
}

@Composable
private fun ServerProjectLinkRow(
    title: String,
    slug: String?,
    localUrl: String,
    lanUrl: String?,
    publicUrl: String?,
    onEditSlug: (() -> Unit)?,
    onCopy: (String) -> Unit,
    onOpen: () -> Unit,
    onShare: (String) -> Unit,
    onShowQr: () -> Unit
) {
    val clay = rememberClayPalette()
    val preferredShareUrl = publicUrl ?: lanUrl ?: localUrl

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = clay.textPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f).padding(end = 8.dp)
            )
            if (slug != null && onEditSlug != null) {
                ClayCapsuleChip(
                    selected = false,
                    onClick = onEditSlug,
                    label = "/$slug/",
                    leadingIcon = Icons.Filled.Edit
                )
            }
        }

        Text(
            text = localUrl,
            fontFamily = JetBrainsMonoFamily,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.primary,
            softWrap = true
        )

        if (lanUrl != null) {
            Text(
                text = "Wi-Fi: $lanUrl",
                fontFamily = JetBrainsMonoFamily,
                style = MaterialTheme.typography.bodySmall,
                color = clay.textSecondary,
                softWrap = true
            )
        }

        if (publicUrl != null) {
            Text(
                text = "Online: $publicUrl",
                fontFamily = JetBrainsMonoFamily,
                style = MaterialTheme.typography.bodySmall,
                color = Color(0xFF16A34A),
                softWrap = true
            )
        }

        Row(
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            ClayCircularIconButton(
                onClick = { onCopy(preferredShareUrl) },
                icon = Icons.Filled.ContentCopy,
                contentDescription = "Copy URL",
                size = 46.dp,
                containerColor = clay.periwinkle
            )
            ClayCircularIconButton(
                onClick = onOpen,
                icon = Icons.AutoMirrored.Filled.OpenInNew,
                contentDescription = "Open in browser",
                size = 46.dp,
                containerColor = clay.mint
            )
            ClayCircularIconButton(
                onClick = { onShare(preferredShareUrl) },
                icon = Icons.Filled.Share,
                contentDescription = "Share URL",
                size = 46.dp,
                containerColor = clay.lilac
            )
            ClayCircularIconButton(
                onClick = onShowQr,
                icon = Icons.Filled.QrCode2,
                contentDescription = "Show QR code",
                size = 46.dp,
                containerColor = clay.sand
            )
        }
    }
}

private fun formatCountdown(totalSeconds: Int): String {
    val hrs = totalSeconds / 3600
    val mins = (totalSeconds % 3600) / 60
    val secs = totalSeconds % 60
    return if (hrs > 0) {
        String.format(Locale.US, "%d:%02d:%02d", hrs, mins, secs)
    } else {
        String.format(Locale.US, "%02d:%02d", mins, secs)
    }
}

private fun copyToClipboard(context: Context, text: String) {
    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
    clipboard.setPrimaryClip(ClipData.newPlainText("WebNest Server URL", text))
}

private fun openInExternalBrowser(context: Context, url: String) {
    runCatching {
        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url)).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(intent)
    }
}

private fun shareUrl(context: Context, url: String) {
    runCatching {
        val sendIntent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, url)
        }
        context.startActivity(Intent.createChooser(sendIntent, "Share Link"))
    }
}
