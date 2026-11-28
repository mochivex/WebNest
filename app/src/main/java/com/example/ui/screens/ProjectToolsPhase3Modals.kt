package com.example.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.CloudDownload
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.DeleteForever
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.FolderZip
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.InsertDriveFile
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material.icons.filled.RestoreFromTrash
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.WebProjectEntity
import com.example.engine.DiffLineType
import com.example.engine.HealthSeverity
import com.example.engine.OfflineDownloadStatus
import com.example.engine.OfflineFixProgress
import com.example.engine.ProjectHealthReport
import com.example.engine.ProjectVersionEntry
import com.example.engine.TrashItem
import com.example.engine.TrashItemType
import com.example.engine.VersionDiffStatus
import com.example.engine.VersionFileDiff
import com.example.ui.components.ClayCapsuleButton
import com.example.ui.components.ClayCapsuleChip
import com.example.ui.components.ClayCard
import com.example.ui.components.ClayCircularIconButton
import com.example.ui.components.ClayIconBadge
import com.example.ui.components.ClaySunkenTextField
import com.example.ui.components.SectionEmptyPlaceholder
import com.example.ui.components.formatBytes
import com.example.ui.components.formatRelativeTime
import com.example.ui.components.rememberClayPalette
import com.example.ui.theme.JetBrainsMonoFamily

// ==================== 1. VERSION HISTORY & DIFF ====================

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun VersionHistorySheet(
    project: WebProjectEntity,
    versions: List<ProjectVersionEntry>,
    retentionLimit: Int,
    onDismiss: () -> Unit,
    onSaveVersion: (name: String) -> Unit,
    onLoadDiff: suspend (versionId: String) -> List<VersionFileDiff>,
    onRestoreWholeProject: (versionId: String) -> Unit,
    onRestoreSingleFile: (versionId: String, relativePath: String) -> Unit,
    onDeleteVersion: (versionId: String) -> Unit
) {
    val clay = rememberClayPalette()
    var showNewSnapshotDialog by remember { mutableStateOf(false) }
    var inspectingVersion by remember { mutableStateOf<ProjectVersionEntry?>(null) }
    var diffList by remember { mutableStateOf<List<VersionFileDiff>>(emptyList()) }
    var isLoadingDiff by remember { mutableStateOf(false) }
    var confirmRestoreProjectVersion by remember { mutableStateOf<ProjectVersionEntry?>(null) }

    LaunchedEffect(inspectingVersion?.id) {
        val target = inspectingVersion
        if (target != null) {
            isLoadingDiff = true
            diffList = onLoadDiff(target.id)
            isLoadingDiff = false
        } else {
            diffList = emptyList()
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(clay.background)
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(horizontal = 16.dp, vertical = 12.dp)
            .testTag("version_history_sheet")
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            ClayCircularIconButton(
                onClick = {
                    if (inspectingVersion != null) inspectingVersion = null else onDismiss()
                },
                icon = Icons.AutoMirrored.Filled.ArrowBack,
                contentDescription = "Back",
                size = 42.dp
            )
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = inspectingVersion?.name ?: "Version History",
                    style = MaterialTheme.typography.titleLarge,
                    color = clay.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = if (inspectingVersion != null) {
                        "Diff vs current files • ${project.name}"
                    } else {
                        val limitLabel = if (retentionLimit == 0) "Unlimited" else "Last $retentionLimit"
                        "${versions.size} saved • $limitLabel kept"
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = clay.textSecondary
                )
            }
            if (inspectingVersion == null) {
                ClayCapsuleButton(
                    onClick = { showNewSnapshotDialog = true },
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                    modifier = Modifier.testTag("save_version_button")
                ) {
                    Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Save version", style = MaterialTheme.typography.labelMedium)
                }
            } else {
                ClayCapsuleButton(
                    onClick = { confirmRestoreProjectVersion = inspectingVersion },
                    containerColor = clay.mint,
                    contentColor = clay.textPrimary,
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp)
                ) {
                    Icon(Icons.Filled.Restore, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Restore all", style = MaterialTheme.typography.labelMedium)
                }
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        val selected = inspectingVersion
        if (selected == null) {
            if (versions.isEmpty()) {
                SectionEmptyPlaceholder(
                    icon = Icons.Filled.History,
                    message = "No snapshots saved yet. Tap Save version or edit files to create one.",
                    badgeColor = clay.periwinkle
                )
            } else {
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    contentPadding = PaddingValues(bottom = 24.dp),
                    modifier = Modifier.fillMaxSize()
                ) {
                    items(versions, key = { it.id }) { ver ->
                        ClayCard(
                            cornerRadius = 24.dp,
                            onClick = { inspectingVersion = ver },
                            contentPadding = PaddingValues(16.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = ver.name,
                                        style = MaterialTheme.typography.titleMedium,
                                        color = clay.textPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "${formatRelativeTime(ver.createdAt)} • ${ver.fileCount} files • ${formatBytes(ver.totalBytes)} (${formatBytes(ver.deltaBytes)} delta)",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = clay.textSecondary
                                    )
                                }
                                ClayCapsuleChip(
                                    selected = false,
                                    onClick = { inspectingVersion = ver },
                                    label = ver.reason.replace('_', ' ')
                                )
                            }
                            if (ver.changedFiles.isNotEmpty()) {
                                Spacer(modifier = Modifier.height(8.dp))
                                Text(
                                    text = "Changed: ${ver.changedFiles.take(4).joinToString(", ")}${if (ver.changedFiles.size > 4) " +${ver.changedFiles.size - 4}" else ""}",
                                    fontFamily = JetBrainsMonoFamily,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = clay.textSecondary,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Spacer(modifier = Modifier.height(10.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                ClayCapsuleChip(
                                    selected = true,
                                    onClick = { inspectingVersion = ver },
                                    label = "View Diff",
                                    selectedColor = clay.periwinkle,
                                    selectedContentColor = clay.textPrimary
                                )
                                ClayCapsuleChip(
                                    selected = false,
                                    onClick = { confirmRestoreProjectVersion = ver },
                                    label = "Restore",
                                    leadingIcon = Icons.Filled.Restore
                                )
                                ClayCapsuleChip(
                                    selected = false,
                                    onClick = { onDeleteVersion(ver.id) },
                                    label = "Remove"
                                )
                            }
                        }
                    }
                }
            }
        } else {
            if (isLoadingDiff) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text("Comparing files...", color = clay.textSecondary)
                }
            } else if (diffList.isEmpty()) {
                SectionEmptyPlaceholder(
                    icon = Icons.Filled.CheckCircle,
                    message = "Current project files match this version identically.",
                    badgeColor = clay.mint
                )
            } else {
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    contentPadding = PaddingValues(bottom = 24.dp),
                    modifier = Modifier.fillMaxSize()
                ) {
                    items(diffList, key = { it.relativePath }) { fileDiff ->
                        var expanded by remember(fileDiff.relativePath) { mutableStateOf(fileDiff.diffLines.isNotEmpty() && diffList.size <= 3) }
                        val statusBadgeColor = when (fileDiff.status) {
                            VersionDiffStatus.MODIFIED -> clay.sand
                            VersionDiffStatus.ADDED_IN_CURRENT -> clay.mint
                            VersionDiffStatus.REMOVED_IN_CURRENT -> clay.rose
                        }
                        val statusLabel = when (fileDiff.status) {
                            VersionDiffStatus.MODIFIED -> "Modified"
                            VersionDiffStatus.ADDED_IN_CURRENT -> "Only in current"
                            VersionDiffStatus.REMOVED_IN_CURRENT -> "Missing in current"
                        }

                        ClayCard(
                            cornerRadius = 22.dp,
                            contentPadding = PaddingValues(14.dp)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { if (fileDiff.diffLines.isNotEmpty()) expanded = !expanded },
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = fileDiff.relativePath,
                                        fontFamily = JetBrainsMonoFamily,
                                        style = MaterialTheme.typography.labelLarge,
                                        color = clay.textPrimary
                                    )
                                    Text(
                                        text = "$statusLabel • Snapshot: ${formatBytes(fileDiff.snapshotBytes)} / Current: ${formatBytes(fileDiff.currentBytes)}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = clay.textSecondary
                                    )
                                }
                                if (fileDiff.status != VersionDiffStatus.ADDED_IN_CURRENT) {
                                    ClayCapsuleChip(
                                        selected = true,
                                        onClick = {
                                            onRestoreSingleFile(selected.id, fileDiff.relativePath)
                                        },
                                        label = "Restore file",
                                        selectedColor = statusBadgeColor,
                                        selectedContentColor = clay.textPrimary
                                    )
                                }
                            }

                            if (expanded && fileDiff.diffLines.isNotEmpty()) {
                                Spacer(modifier = Modifier.height(10.dp))
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(14.dp))
                                        .background(clay.sunken)
                                        .padding(10.dp),
                                    verticalArrangement = Arrangement.spacedBy(2.dp)
                                ) {
                                    val changedOnly = fileDiff.diffLines.filter { it.type != DiffLineType.CONTEXT }
                                    val toShow = (if (changedOnly.isNotEmpty()) changedOnly else fileDiff.diffLines).take(80)
                                    toShow.forEach { dl ->
                                        val prefix = when (dl.type) {
                                            DiffLineType.ADDED -> "+ "
                                            DiffLineType.REMOVED -> "- "
                                            DiffLineType.CONTEXT -> "  "
                                        }
                                        val lineColor = when (dl.type) {
                                            DiffLineType.ADDED -> Color(0xFF15803D)
                                            DiffLineType.REMOVED -> MaterialTheme.colorScheme.error
                                            DiffLineType.CONTEXT -> clay.textSecondary
                                        }
                                        Text(
                                            text = "$prefix${dl.content}",
                                            fontFamily = JetBrainsMonoFamily,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = lineColor,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showNewSnapshotDialog) {
        var nameInput by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showNewSnapshotDialog = false },
            containerColor = clay.surface,
            title = { Text("Save Version Snapshot", color = clay.textPrimary) },
            text = {
                ClaySunkenTextField(
                    value = nameInput,
                    onValueChange = { nameInput = it },
                    placeholder = "e.g. Working navigation layout",
                    cornerRadius = 16.dp,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                ClayCapsuleButton(
                    onClick = {
                        onSaveVersion(nameInput.ifBlank { "Manual snapshot" })
                        showNewSnapshotDialog = false
                    },
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp)
                ) { Text("Save") }
            },
            dismissButton = {
                TextButton(onClick = { showNewSnapshotDialog = false }) { Text("Cancel") }
            }
        )
    }

    val restoreTarget = confirmRestoreProjectVersion
    if (restoreTarget != null) {
        AlertDialog(
            onDismissRequest = { confirmRestoreProjectVersion = null },
            containerColor = clay.surface,
            title = { Text("Restore '${restoreTarget.name}'?", color = clay.textPrimary) },
            text = {
                Text(
                    "Your current files will be saved automatically in Version History before restoring all ${restoreTarget.fileCount} files.",
                    color = clay.textSecondary
                )
            },
            confirmButton = {
                ClayCapsuleButton(
                    onClick = {
                        confirmRestoreProjectVersion = null
                        inspectingVersion = null
                        onRestoreWholeProject(restoreTarget.id)
                    },
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp)
                ) { Text("Restore") }
            },
            dismissButton = {
                TextButton(onClick = { confirmRestoreProjectVersion = null }) { Text("Cancel") }
            }
        )
    }
}

// ==================== 2. PROJECT HEALTH CHECK & OFFLINE FIXER ====================

@Composable
fun ProjectHealthSheet(
    project: WebProjectEntity,
    report: ProjectHealthReport?,
    offlineFixProgress: OfflineFixProgress,
    onDismiss: () -> Unit,
    onRescan: () -> Unit,
    onClearRunErrors: () -> Unit,
    onRunOfflineFixer: () -> Unit,
    onJumpToFileLine: (relativePath: String, line: Int?) -> Unit,
    onNotify: (String) -> Unit
) {
    val clay = rememberClayPalette()
    val context = LocalContext.current

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(clay.background)
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(horizontal = 16.dp, vertical = 12.dp)
            .testTag("project_health_sheet")
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            ClayCircularIconButton(
                onClick = onDismiss,
                icon = Icons.AutoMirrored.Filled.ArrowBack,
                contentDescription = "Back",
                size = 42.dp
            )
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Health Check",
                    style = MaterialTheme.typography.titleLarge,
                    color = clay.textPrimary
                )
                Text(
                    text = project.name,
                    style = MaterialTheme.typography.bodySmall,
                    color = clay.textSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            ClayCircularIconButton(
                onClick = onRescan,
                icon = Icons.Filled.Refresh,
                contentDescription = "Re-scan project",
                size = 42.dp,
                containerColor = clay.periwinkle
            )
        }

        Spacer(modifier = Modifier.height(14.dp))

        if (report == null) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text("Scanning ${project.name}...", color = clay.textSecondary)
            }
        } else {
            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(14.dp),
                contentPadding = PaddingValues(bottom = 28.dp),
                modifier = Modifier.fillMaxSize()
            ) {
                // Score Ring Card
                item {
                    val ringColor = when {
                        report.score >= 85 -> Color(0xFF16A34A)
                        report.score >= 60 -> Color(0xFFD97706)
                        else -> MaterialTheme.colorScheme.error
                    }
                    val animatedSweep by animateFloatAsState(
                        targetValue = (report.score / 100f) * 360f,
                        animationSpec = tween(durationMillis = 650),
                        label = "health_ring_sweep"
                    )

                    ClayCard(cornerRadius = 28.dp, contentPadding = PaddingValues(18.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier.size(96.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Canvas(modifier = Modifier.fillMaxSize().padding(6.dp)) {
                                    drawArc(
                                        color = clay.sunken,
                                        startAngle = 0f,
                                        sweepAngle = 360f,
                                        useCenter = false,
                                        style = Stroke(width = 12.dp.toPx(), cap = StrokeCap.Round)
                                    )
                                    drawArc(
                                        color = ringColor,
                                        startAngle = -90f,
                                        sweepAngle = animatedSweep,
                                        useCenter = false,
                                        style = Stroke(width = 12.dp.toPx(), cap = StrokeCap.Round)
                                    )
                                }
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Text(
                                        text = "${report.score}",
                                        style = MaterialTheme.typography.headlineMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = clay.textPrimary
                                    )
                                    Text(
                                        text = "/ 100",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = clay.textSecondary
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.width(16.dp))

                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text(
                                    text = "${report.totalFiles} files scanned",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = clay.textPrimary
                                )
                                Text(
                                    text = "${report.criticalCount} critical • ${report.warningCount} warnings • ${report.infoCount} info",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = clay.textSecondary
                                )
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    ClayCapsuleChip(
                                        selected = true,
                                        onClick = {
                                            val formatted = report.formatReportForAi(project.name)
                                            val cb = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                            cb.setPrimaryClip(ClipData.newPlainText("Health Report", formatted))
                                            onNotify("Copied health report for AI")
                                        },
                                        label = "Copy report for AI",
                                        leadingIcon = Icons.Filled.ContentCopy,
                                        selectedColor = clay.lilac,
                                        selectedContentColor = clay.textPrimary,
                                        modifier = Modifier.testTag("copy_health_report_button")
                                    )
                                }
                            }
                        }
                    }
                }

                // Offline Fixer Card (CDN Dependencies & Progress)
                if (report.cdnDependencies.isNotEmpty() || offlineFixProgress.isRunning || offlineFixProgress.items.isNotEmpty()) {
                    item {
                        ClayCard(
                            containerColor = clay.periwinkle,
                            cornerRadius = 26.dp,
                            contentPadding = PaddingValues(16.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "Offline Fixer (${report.cdnDependencies.size} CDN links)",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = clay.textPrimary
                                    )
                                    Text(
                                        text = "Download scripts, stylesheets & Google Fonts into /vendor",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = clay.textSecondary
                                    )
                                }
                            }

                            if (offlineFixProgress.isRunning) {
                                Spacer(modifier = Modifier.height(10.dp))
                                LinearProgressIndicator(
                                    progress = {
                                        if (offlineFixProgress.total > 0) {
                                            offlineFixProgress.completed.toFloat() / offlineFixProgress.total.toFloat()
                                        } else 0f
                                    },
                                    modifier = Modifier.fillMaxWidth()
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = "${offlineFixProgress.completed}/${offlineFixProgress.total} • ${offlineFixProgress.currentLabel}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = clay.textPrimary
                                )
                            }

                            offlineFixProgress.errorMessage?.let { errMsg ->
                                Spacer(modifier = Modifier.height(8.dp))
                                Text(
                                    text = errMsg,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.error
                                )
                            }

                            offlineFixProgress.successSummary?.let { summary ->
                                Spacer(modifier = Modifier.height(8.dp))
                                Text(
                                    text = summary,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = Color(0xFF15803D)
                                )
                            }

                            if (offlineFixProgress.items.isNotEmpty()) {
                                Spacer(modifier = Modifier.height(8.dp))
                                offlineFixProgress.items.forEach { item ->
                                    val badge = when (item.status) {
                                        OfflineDownloadStatus.PENDING -> "Pending"
                                        OfflineDownloadStatus.DOWNLOADING -> "Downloading..."
                                        OfflineDownloadStatus.DONE -> "Saved -> ${item.localPath ?: "vendor"}"
                                        OfflineDownloadStatus.FAILED -> "Failed: ${item.error ?: "error"}"
                                    }
                                    Text(
                                        text = "• ${item.label}: $badge",
                                        fontFamily = JetBrainsMonoFamily,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (item.status == OfflineDownloadStatus.FAILED) {
                                            MaterialTheme.colorScheme.error
                                        } else clay.textPrimary,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }

                            if (report.cdnDependencies.isNotEmpty()) {
                                Spacer(modifier = Modifier.height(12.dp))
                                ClayCapsuleButton(
                                    onClick = onRunOfflineFixer,
                                    enabled = !offlineFixProgress.isRunning,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("download_make_offline_button")
                                ) {
                                    Icon(Icons.Filled.CloudDownload, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = if (offlineFixProgress.isRunning) "Downloading..." else "Download and make offline",
                                        style = MaterialTheme.typography.labelLarge
                                    )
                                }
                            }
                        }
                    }
                }

                // Clear recent runtime errors quick button
                if (report.issues.any { it.category.name == "JS_ERROR" }) {
                    item {
                        ClayCapsuleChip(
                            selected = false,
                            onClick = onClearRunErrors,
                            label = "Clear logged runtime errors"
                        )
                    }
                }

                if (report.issues.isEmpty()) {
                    item {
                        SectionEmptyPlaceholder(
                            icon = Icons.Filled.CheckCircle,
                            message = "Everything looks clean and ready to run offline.",
                            badgeColor = clay.mint
                        )
                    }
                } else {
                    items(report.issues, key = { it.id }) { issue ->
                        val badgeColor = when (issue.severity) {
                            HealthSeverity.CRITICAL -> clay.rose
                            HealthSeverity.WARNING -> clay.sand
                            HealthSeverity.INFO -> clay.sky
                        }
                        val icon = when (issue.severity) {
                            HealthSeverity.CRITICAL -> Icons.Filled.ErrorOutline
                            HealthSeverity.WARNING -> Icons.Filled.WarningAmber
                            HealthSeverity.INFO -> Icons.Filled.Info
                        }
                        val iconTint = when (issue.severity) {
                            HealthSeverity.CRITICAL -> MaterialTheme.colorScheme.error
                            HealthSeverity.WARNING -> Color(0xFFD97706)
                            HealthSeverity.INFO -> MaterialTheme.colorScheme.primary
                        }

                        ClayCard(
                            cornerRadius = 22.dp,
                            onClick = if (!issue.relativePath.isNullOrBlank()) {
                                { onJumpToFileLine(issue.relativePath, issue.lineNumber) }
                            } else null,
                            contentPadding = PaddingValues(14.dp)
                        ) {
                            Row(verticalAlignment = Alignment.Top) {
                                ClayIconBadge(
                                    icon = icon,
                                    containerColor = badgeColor,
                                    iconTint = iconTint,
                                    size = 38.dp,
                                    iconSize = 20.dp,
                                    cornerRadius = 12.dp
                                )
                                Spacer(modifier = Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = issue.title,
                                        style = MaterialTheme.typography.titleSmall,
                                        color = clay.textPrimary
                                    )
                                    Spacer(modifier = Modifier.height(2.dp))
                                    Text(
                                        text = issue.detail,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = clay.textSecondary
                                    )
                                    if (!issue.relativePath.isNullOrBlank()) {
                                        Spacer(modifier = Modifier.height(4.dp))
                                        val loc = if (issue.lineNumber != null) "${issue.relativePath}:${issue.lineNumber}" else issue.relativePath
                                        Text(
                                            text = "Tap to open $loc",
                                            fontFamily = JetBrainsMonoFamily,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

// ==================== 3. 30-DAY RECYCLE BIN ====================

@Composable
fun RecycleBinSheet(
    items: List<TrashItem>,
    onDismiss: () -> Unit,
    onRestoreItem: (TrashItem) -> Unit,
    onDeletePermanently: (TrashItem) -> Unit,
    onEmptyTrash: () -> Unit
) {
    val clay = rememberClayPalette()
    var confirmEmpty by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(clay.background)
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(horizontal = 16.dp, vertical = 12.dp)
            .testTag("recycle_bin_sheet")
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            ClayCircularIconButton(
                onClick = onDismiss,
                icon = Icons.AutoMirrored.Filled.ArrowBack,
                contentDescription = "Back",
                size = 42.dp
            )
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Recycle Bin",
                    style = MaterialTheme.typography.titleLarge,
                    color = clay.textPrimary
                )
                Text(
                    text = "${items.size} items • Auto-removed after 30 days",
                    style = MaterialTheme.typography.bodySmall,
                    color = clay.textSecondary
                )
            }
            if (items.isNotEmpty()) {
                ClayCapsuleButton(
                    onClick = { confirmEmpty = true },
                    containerColor = clay.rose,
                    contentColor = MaterialTheme.colorScheme.error,
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                    modifier = Modifier.testTag("empty_trash_button")
                ) {
                    Icon(Icons.Filled.DeleteSweep, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Empty Trash", style = MaterialTheme.typography.labelMedium)
                }
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        if (items.isEmpty()) {
            SectionEmptyPlaceholder(
                icon = Icons.Filled.RestoreFromTrash,
                message = "Recycle Bin is empty. Deleted projects and files stay here for 30 days.",
                badgeColor = clay.lilac
            )
        } else {
            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(12.dp),
                contentPadding = PaddingValues(bottom = 24.dp),
                modifier = Modifier.fillMaxSize()
            ) {
                items(items, key = { it.trashId }) { item ->
                    val isProject = item.type == TrashItemType.PROJECT
                    ClayCard(cornerRadius = 24.dp, contentPadding = PaddingValues(16.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            ClayIconBadge(
                                icon = if (isProject) Icons.Filled.FolderZip else Icons.Filled.InsertDriveFile,
                                containerColor = if (isProject) clay.periwinkle else clay.sand,
                                size = 44.dp,
                                cornerRadius = 16.dp
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = item.displayName,
                                    style = MaterialTheme.typography.titleSmall,
                                    color = clay.textPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = if (isProject) {
                                        "Project • ${formatBytes(item.sizeBytes)} • ${item.daysRemaining}d left"
                                    } else {
                                        "${item.projectName}: ${item.originalRelativePath} • ${formatBytes(item.sizeBytes)} • ${item.daysRemaining}d left"
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = clay.textSecondary,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(10.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            ClayCapsuleButton(
                                onClick = { onRestoreItem(item) },
                                containerColor = clay.mint,
                                contentColor = clay.textPrimary,
                                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Filled.Restore, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Restore", style = MaterialTheme.typography.labelMedium)
                            }
                            ClayCapsuleButton(
                                onClick = { onDeletePermanently(item) },
                                containerColor = clay.rose,
                                contentColor = MaterialTheme.colorScheme.error,
                                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp)
                            ) {
                                Icon(Icons.Filled.DeleteForever, contentDescription = "Delete forever", modifier = Modifier.size(16.dp))
                            }
                        }
                    }
                }
            }
        }
    }

    if (confirmEmpty) {
        AlertDialog(
            onDismissRequest = { confirmEmpty = false },
            containerColor = clay.surface,
            title = { Text("Empty Recycle Bin?", color = clay.textPrimary) },
            text = {
                Text(
                    "All ${items.size} items in Trash will be permanently erased.",
                    color = clay.textSecondary
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        confirmEmpty = false
                        onEmptyTrash()
                    }
                ) { Text("Empty Trash", color = MaterialTheme.colorScheme.error) }
            },
            dismissButton = {
                TextButton(onClick = { confirmEmpty = false }) { Text("Cancel") }
            }
        )
    }
}
