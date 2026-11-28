package com.example.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.Dns
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.WebProjectEntity
import com.example.engine.ServerRequestLog
import com.example.engine.ZipProjectManager
import com.example.ui.components.ClayCapsuleButton
import com.example.ui.components.ClayCapsuleChip
import com.example.ui.components.ClayCard
import com.example.ui.components.ClaySunkenTextField
import com.example.ui.components.QrCodeView
import com.example.ui.components.SectionEmptyPlaceholder
import com.example.ui.components.formatBytes
import com.example.ui.components.rememberClayPalette
import com.example.ui.theme.JetBrainsMonoFamily
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class QrProjectTarget(
    val title: String,
    val localUrl: String,
    val lanUrl: String?,
    val publicUrl: String?
)

private enum class RequestLogFilter(val label: String) {
    ALL("All"),
    ERRORS("Errors"),
    NOT_FOUND("404")
}

private enum class QrLinkMode(val label: String) {
    ONLINE("Online"),
    WIFI("Wi-Fi"),
    LOCAL("Local")
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProjectQrBottomSheet(
    target: QrProjectTarget,
    onDismiss: () -> Unit,
    onNotifyCopied: (String) -> Unit
) {
    val clay = rememberClayPalette()
    val context = LocalContext.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    val availableModes = remember(target) {
        buildList {
            if (!target.publicUrl.isNullOrBlank()) add(QrLinkMode.ONLINE)
            if (!target.lanUrl.isNullOrBlank()) add(QrLinkMode.WIFI)
            add(QrLinkMode.LOCAL)
        }
    }
    var selectedMode by remember(target) { mutableStateOf(availableModes.first()) }
    val activeUrl = when (selectedMode) {
        QrLinkMode.ONLINE -> target.publicUrl ?: target.lanUrl ?: target.localUrl
        QrLinkMode.WIFI -> target.lanUrl ?: target.localUrl
        QrLinkMode.LOCAL -> target.localUrl
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = clay.background,
        modifier = Modifier.testTag("project_qr_sheet")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Text(
                text = target.title,
                style = MaterialTheme.typography.headlineMedium,
                color = clay.textPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )

            if (availableModes.size > 1) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    availableModes.forEach { mode ->
                        ClayCapsuleChip(
                            selected = selectedMode == mode,
                            onClick = { selectedMode = mode },
                            label = mode.label
                        )
                    }
                }
            }

            QrCodeView(content = activeUrl, sizeDp = 210)

            ClayCard(
                containerColor = clay.sunken,
                cornerRadius = 18.dp,
                elevation = 2.dp,
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = activeUrl,
                    fontFamily = JetBrainsMonoFamily,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.primary
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                ClayCapsuleButton(
                    onClick = {
                        val cb = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                        cb.setPrimaryClip(ClipData.newPlainText("WebNest URL", activeUrl))
                        onNotifyCopied("Copied $activeUrl")
                    },
                    containerColor = clay.periwinkle,
                    contentColor = clay.textPrimary,
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Filled.ContentCopy, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Copy", style = MaterialTheme.typography.labelLarge)
                }

                ClayCapsuleButton(
                    onClick = {
                        runCatching {
                            val sendIntent = Intent(Intent.ACTION_SEND).apply {
                                type = "text/plain"
                                putExtra(Intent.EXTRA_TEXT, activeUrl)
                            }
                            context.startActivity(Intent.createChooser(sendIntent, "Share Link"))
                        }
                    },
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Filled.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Share", style = MaterialTheme.typography.labelLarge)
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RequestLogsBottomSheet(
    logs: List<ServerRequestLog>,
    onClearLogs: () -> Unit,
    onDismiss: () -> Unit,
    onNotifyCopied: (String) -> Unit
) {
    val clay = rememberClayPalette()
    val context = LocalContext.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var filter by remember { mutableStateOf(RequestLogFilter.ALL) }
    val timeFormat = remember { SimpleDateFormat("HH:mm:ss", Locale.US) }

    val filtered = remember(logs, filter) {
        when (filter) {
            RequestLogFilter.ALL -> logs
            RequestLogFilter.ERRORS -> logs.filter { it.statusCode >= 400 }
            RequestLogFilter.NOT_FOUND -> logs.filter { it.statusCode == 404 }
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = clay.background,
        modifier = Modifier.testTag("request_logs_sheet")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "Request Logs",
                        style = MaterialTheme.typography.headlineMedium,
                        color = clay.textPrimary
                    )
                    Text(
                        text = "${logs.size} of 500 recent requests",
                        style = MaterialTheme.typography.bodySmall,
                        color = clay.textSecondary
                    )
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    ClayCapsuleChip(
                        selected = false,
                        onClick = {
                            val formatted = filtered.joinToString("\n") { entry ->
                                val ts = timeFormat.format(Date(entry.timestampMs))
                                "[$ts] ${entry.statusCode} ${entry.method} ${entry.path} (${entry.source.label}, ${formatBytes(entry.responseBytes)}, ${entry.durationMs}ms)"
                            }
                            if (formatted.isNotEmpty()) {
                                val cb = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                cb.setPrimaryClip(ClipData.newPlainText("WebNest Server Logs", formatted))
                                onNotifyCopied("Copied ${filtered.size} log entries")
                            }
                        },
                        label = "Copy",
                        leadingIcon = Icons.Filled.ContentCopy
                    )
                    ClayCapsuleChip(
                        selected = false,
                        onClick = onClearLogs,
                        label = "Clear",
                        leadingIcon = Icons.Filled.DeleteSweep
                    )
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                RequestLogFilter.entries.forEach { option ->
                    val count = when (option) {
                        RequestLogFilter.ALL -> logs.size
                        RequestLogFilter.ERRORS -> logs.count { it.statusCode >= 400 }
                        RequestLogFilter.NOT_FOUND -> logs.count { it.statusCode == 404 }
                    }
                    ClayCapsuleChip(
                        selected = filter == option,
                        onClick = { filter = option },
                        label = "${option.label} ($count)"
                    )
                }
            }

            if (filtered.isEmpty()) {
                SectionEmptyPlaceholder(
                    icon = Icons.Filled.Dns,
                    message = if (logs.isEmpty()) "No requests recorded yet" else "No matching requests",
                    badgeColor = clay.sky
                )
            } else {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 180.dp, max = 420.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(filtered, key = { it.id }) { entry ->
                        val statusColor = when {
                            entry.statusCode >= 500 -> Color(0xFFDC2626)
                            entry.statusCode >= 400 -> Color(0xFFD97706)
                            entry.statusCode >= 300 -> Color(0xFF2563EB)
                            else -> Color(0xFF16A34A)
                        }
                        ClayCard(
                            cornerRadius = 20.dp,
                            elevation = 3.dp,
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(statusColor.copy(alpha = 0.16f))
                                            .padding(horizontal = 8.dp, vertical = 3.dp)
                                    ) {
                                        Text(
                                            text = entry.statusCode.toString(),
                                            fontFamily = JetBrainsMonoFamily,
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = statusColor
                                        )
                                    }
                                    Text(
                                        text = entry.method,
                                        fontFamily = JetBrainsMonoFamily,
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.SemiBold,
                                        color = clay.textPrimary
                                    )
                                    Text(
                                        text = entry.source.label,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                                Text(
                                    text = timeFormat.format(Date(entry.timestampMs)),
                                    fontFamily = JetBrainsMonoFamily,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = clay.textSecondary
                                )
                            }
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = entry.path,
                                fontFamily = JetBrainsMonoFamily,
                                style = MaterialTheme.typography.bodySmall,
                                color = clay.textPrimary,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "${formatBytes(entry.responseBytes)} • ${entry.durationMs} ms",
                                style = MaterialTheme.typography.labelSmall,
                                color = clay.textSecondary
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun EditProjectSlugDialog(
    project: WebProjectEntity,
    currentAssignedSlug: String,
    onDismiss: () -> Unit,
    onSave: (String) -> Unit
) {
    val clay = rememberClayPalette()
    var slugInput by remember(project.id) {
        mutableStateOf(project.serverSlug.ifBlank { currentAssignedSlug })
    }
    val preview = ZipProjectManager.sanitizeSlug(slugInput)
        .ifBlank { ZipProjectManager.toUrlSlug(project.name, project.id) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = clay.surface,
        title = { Text("Edit Project Slug", color = clay.textPrimary) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "Choose a short URL path for \"${project.name}\". Duplicate slugs automatically get -2, -3, etc.",
                    style = MaterialTheme.typography.bodySmall,
                    color = clay.textSecondary
                )
                ClaySunkenTextField(
                    value = slugInput,
                    onValueChange = { slugInput = it.lowercase().filter { ch -> ch.isLetterOrDigit() || ch == '-' } },
                    placeholder = "myapp",
                    singleLine = true,
                    cornerRadius = 18.dp
                )
                Text(
                    text = "URL path: /$preview/",
                    fontFamily = JetBrainsMonoFamily,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary
                )
            }
        },
        confirmButton = {
            TextButton(onClick = { onSave(slugInput) }) {
                Text("Save")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}

@Composable
fun Custom404EditorDialog(
    initialHtml: String,
    onDismiss: () -> Unit,
    onSave: (String) -> Unit
) {
    val clay = rememberClayPalette()
    var htmlInput by remember(initialHtml) { mutableStateOf(initialHtml) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = clay.surface,
        title = { Text("Custom 404 Page", color = clay.textPrimary) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "Used when a URL is missing (unless a project has its own 404.html). Leave blank for default. Use {{path}} to show the requested path.",
                    style = MaterialTheme.typography.bodySmall,
                    color = clay.textSecondary
                )
                ClaySunkenTextField(
                    value = htmlInput,
                    onValueChange = { htmlInput = it },
                    placeholder = "<h1>404</h1><p>{{path}} not found</p>",
                    singleLine = false,
                    minLines = 5,
                    maxLines = 9,
                    cornerRadius = 18.dp,
                    textStyle = MaterialTheme.typography.bodySmall.copy(fontFamily = JetBrainsMonoFamily)
                )
                if (htmlInput.isNotBlank()) {
                    TextButton(onClick = { htmlInput = "" }) {
                        Text("Reset to Default")
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = { onSave(htmlInput) }) {
                Text("Save")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}

@Composable
fun WifiSharingWarningDialog(
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    val clay = rememberClayPalette()
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = clay.surface,
        icon = {
            Icon(
                imageVector = Icons.Filled.WarningAmber,
                contentDescription = null,
                tint = Color(0xFFD97706)
            )
        },
        title = { Text("Share over local Wi-Fi?", color = clay.textPrimary) },
        text = {
            Text(
                text = "Other devices connected to your Wi-Fi network will be able to access your served projects while this is on. You can set a Wi-Fi PIN for extra protection.",
                style = MaterialTheme.typography.bodyMedium,
                color = clay.textSecondary
            )
        },
        confirmButton = {
            TextButton(onClick = onConfirm) {
                Text("Enable Wi-Fi Sharing")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}

@Composable
fun ShareOnlineConfirmDialog(
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    val clay = rememberClayPalette()
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = clay.surface,
        icon = {
            Icon(
                imageVector = Icons.Filled.Public,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary
            )
        },
        title = { Text("Share Online?", color = clay.textPrimary) },
        text = {
            Text(
                text = "This makes the project public on the internet while ON. The public link changes each time and turns off automatically after the timer.",
                style = MaterialTheme.typography.bodyMedium,
                color = clay.textSecondary
            )
        },
        confirmButton = {
            TextButton(onClick = onConfirm) {
                Text("Go Online")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}
