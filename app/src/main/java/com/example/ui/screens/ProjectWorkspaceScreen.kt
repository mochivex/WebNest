package com.example.ui.screens

import android.annotation.SuppressLint
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.view.ViewGroup
import android.webkit.WebSettings
import android.webkit.WebView
import androidx.activity.compose.BackHandler
import androidx.activity.compose.PredictiveBackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import kotlin.coroutines.cancellation.CancellationException
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AddPhotoAlternate
import androidx.compose.material.icons.filled.AddToHomeScreen
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.CreateNewFolder
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Dns
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.FolderZip
import androidx.compose.material.icons.filled.Fullscreen
import androidx.compose.material.icons.filled.FullscreenExit
import androidx.compose.material.icons.filled.HealthAndSafety
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.InsertDriveFile
import androidx.compose.material.icons.filled.NoteAdd
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.RestoreFromTrash
import androidx.compose.material.icons.filled.ScreenRotation
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.StarBorder
import androidx.compose.material.icons.filled.Terminal
import androidx.compose.material.icons.filled.UploadFile
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.example.data.ExternalLinkPolicy
import com.example.data.PreviewDeviceWidth
import com.example.data.ProjectOrientation
import com.example.data.ProjectPermissionMode
import com.example.data.WebNestPreferences
import com.example.data.WebProjectEntity
import com.example.data.externalLinkPolicyMode
import com.example.data.permCameraMode
import com.example.data.permClipboardMode
import com.example.data.permLocationMode
import com.example.data.permMicrophoneMode
import com.example.data.permNotificationsMode
import com.example.engine.GlobalSearchMatch
import com.example.engine.LocalProjectChromeClient
import com.example.engine.LocalProjectWebViewClient
import com.example.engine.LocalServerStatus
import com.example.engine.ProjectFileInfo
import com.example.engine.ProjectFileManager
import com.example.engine.ProjectTreeNode
import com.example.engine.ReplaceSummary
import com.example.engine.ScreenshotCaptureHelper
import com.example.engine.WebConsoleEntry
import com.example.engine.WebNestConsoleBridge
import com.example.engine.ZipProjectManager
import com.example.ui.components.ClayCapsuleButton
import com.example.ui.components.ClayCapsuleChip
import com.example.ui.components.ClayCard
import com.example.ui.components.ClayCircularIconButton
import com.example.ui.components.ClayGroupContainer
import com.example.ui.components.ClaySegmentedControl
import com.example.ui.components.ClaySunkenTextField
import com.example.ui.components.ClayToggleRow
import com.example.ui.components.ProjectAppIcon
import com.example.ui.components.formatBytes
import com.example.ui.components.formatRelativeTime
import com.example.ui.components.rememberClayPalette
import com.example.ui.editor.ConsoleBottomSheet
import com.example.ui.editor.CopyAiContextSheet
import com.example.ui.editor.MediaPreviewSheet
import com.example.ui.theme.JetBrainsMonoFamily
import kotlinx.coroutines.launch
import java.io.File
import kotlin.math.roundToInt

enum class ProjectWorkspaceTab(val label: String) {
    OVERVIEW("Overview"),
    FILES("Files"),
    PREVIEW("Preview"),
    TOOLS("Tools")
}

@Composable
fun ProjectWorkspaceScreen(
    project: WebProjectEntity,
    projectDir: File,
    projectFiles: List<ProjectFileInfo>,
    detectedCdnLinks: List<String>,
    brokenRelativeLinks: List<String>,
    preferences: WebNestPreferences,
    serverStatus: LocalServerStatus,
    fileManager: ProjectFileManager,
    initialTab: ProjectWorkspaceTab = ProjectWorkspaceTab.OVERVIEW,
    onBack: () -> Unit,
    onRunFullscreen: () -> Unit,
    onOpenEditor: (relativePath: String, lineNumber: Int?) -> Unit,
    onEnsureServerAndOpenBrowser: (project: WebProjectEntity) -> Unit,
    onToggleFavorite: () -> Unit,
    onSaveProjectEntity: (WebProjectEntity) -> Unit,
    onOpenCustomizeSheet: () -> Unit,
    onExportZip: () -> Unit,
    onReplaceZip: () -> Unit,
    onClearProjectData: () -> Unit,
    onAddHomeShortcut: () -> Unit,
    onDeleteProject: () -> Unit,
    onProjectFilesChanged: () -> Unit,
    onToggleLiveReload: (Boolean) -> Unit,
    onNotify: (String) -> Unit,
    originStorageBytes: Long = 0L,
    onOpenVersionHistory: () -> Unit = {},
    onOpenHealthCheck: () -> Unit = {},
    onOpenRecycleBin: () -> Unit = {},
    onMoveFileToTrash: suspend (relativePath: String) -> Result<Unit> = { rel -> fileManager.deleteEntry(project.id, rel) },
    onReplaceAllAcrossProject: suspend (query: String, replacement: String) -> Result<ReplaceSummary> = { q, r -> fileManager.replaceAcrossProject(project.id, q, r) },
    onRecordRunError: (WebConsoleEntry) -> Unit = {},
    onOpenImageOptimizer: () -> Unit = {},
    onDuplicateProject: () -> Unit = {},
    onTogglePin: () -> Unit = {},
    onSetCoverBitmap: (android.graphics.Bitmap) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val clay = rememberClayPalette()
    val context = LocalContext.current
    var activeTab by remember(project.id) { mutableStateOf(initialTab) }
    var showAiContextSheet by remember { mutableStateOf(false) }
    var openToolsConsole by remember { mutableStateOf(false) }
    var isPreviewFullscreen by remember { mutableStateOf(false) }
    var predictiveBackProgress by remember { mutableFloatStateOf(0f) }

    BackHandler(enabled = isPreviewFullscreen) {
        isPreviewFullscreen = false
    }

    PredictiveBackHandler(enabled = !isPreviewFullscreen) { progressFlow ->
        try {
            progressFlow.collect { backEvent ->
                predictiveBackProgress = backEvent.progress
            }
            predictiveBackProgress = 0f
            onBack()
        } catch (_: CancellationException) {
            predictiveBackProgress = 0f
        }
    }

    val slug = ZipProjectManager.resolveUrlSlug(project)
    val port = if (serverStatus.isRunning) serverStatus.port else preferences.serverPort
    val serverUrl = "http://localhost:$port/$slug/"

    Box(
        modifier = modifier
            .fillMaxSize()
            .graphicsLayer {
                if (predictiveBackProgress > 0f) {
                    val s = 1f - (predictiveBackProgress * 0.06f)
                    scaleX = s
                    scaleY = s
                    translationX = predictiveBackProgress * 64f
                    alpha = 1f - (predictiveBackProgress * 0.2f)
                }
            }
            .background(clay.background)
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .testTag("project_workspace_screen")
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Top bar + Project Header (hidden when Preview is fullscreen)
            AnimatedVisibility(visible = !isPreviewFullscreen) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        ClayCircularIconButton(
                            onClick = onBack,
                            icon = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back",
                            size = 42.dp
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        ProjectAppIcon(
                            project = project,
                            iconShape = preferences.iconShape,
                            sizeDp = 50,
                            showBadges = false
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = project.name,
                                style = MaterialTheme.typography.titleLarge,
                                color = clay.textPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "${project.category} • ${project.entryHtmlPath} • ${formatBytes(project.storageBytes)} • ${formatRelativeTime(project.lastOpenedAt)}",
                                style = MaterialTheme.typography.bodySmall,
                                color = clay.textSecondary,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        ClayCircularIconButton(
                            onClick = onToggleFavorite,
                            icon = if (project.isFavorite) Icons.Filled.Star else Icons.Filled.StarBorder,
                            contentDescription = "Favorite",
                            iconTint = if (project.isFavorite) Color(0xFFD97706) else clay.textSecondary,
                            size = 42.dp
                        )
                    }

                    // 4 Big Raised Capsule Actions: Run, Edit, Server link, Share
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        ClayCapsuleButton(
                            onClick = onRunFullscreen,
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("workspace_run_button")
                        ) {
                            Icon(Icons.Filled.PlayArrow, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Run", style = MaterialTheme.typography.labelMedium)
                        }

                        ClayCapsuleButton(
                            onClick = { onOpenEditor(project.entryHtmlPath, null) },
                            containerColor = clay.periwinkle,
                            contentColor = clay.textPrimary,
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("workspace_edit_button")
                        ) {
                            Icon(Icons.Filled.Code, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Edit", style = MaterialTheme.typography.labelMedium)
                        }

                        ClayCapsuleButton(
                            onClick = { onEnsureServerAndOpenBrowser(project) },
                            containerColor = clay.mint,
                            contentColor = clay.textPrimary,
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp),
                            modifier = Modifier
                                .weight(1.1f)
                                .testTag("workspace_server_link_button")
                        ) {
                            Icon(Icons.Filled.Dns, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Server", style = MaterialTheme.typography.labelMedium)
                        }

                        ClayCapsuleButton(
                            onClick = onExportZip,
                            containerColor = clay.lilac,
                            contentColor = clay.textPrimary,
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("workspace_share_button")
                        ) {
                            Icon(Icons.Filled.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Share", style = MaterialTheme.typography.labelMedium)
                        }
                    }

                    // 4 Tabs: Overview | Files | Preview | Tools
                    ClaySegmentedControl(
                        items = ProjectWorkspaceTab.entries,
                        selectedItem = activeTab,
                        onSelect = { activeTab = it },
                        labelProvider = { it.label },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }

            // Tab Content
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
            ) {
                when (activeTab) {
                    ProjectWorkspaceTab.OVERVIEW -> {
                        WorkspaceOverviewTab(
                            project = project,
                            serverUrl = serverUrl,
                            detectedCdnLinks = detectedCdnLinks,
                            brokenRelativeLinks = brokenRelativeLinks,
                            onSaveTags = { newTags ->
                                onSaveProjectEntity(project.copy(tags = newTags))
                            },
                            onOpenCustomizeSheet = onOpenCustomizeSheet,
                            onOpenAiContext = { showAiContextSheet = true },
                            onCopyServerLink = {
                                val cb = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                cb.setPrimaryClip(ClipData.newPlainText("WebNest Link", serverUrl))
                                onNotify("Copied $serverUrl")
                            }
                        )
                    }

                    ProjectWorkspaceTab.FILES -> {
                        WorkspaceFilesTab(
                            project = project,
                            projectFiles = projectFiles,
                            fileManager = fileManager,
                            onOpenEditor = onOpenEditor,
                            onSetEntryFile = { rel ->
                                onSaveProjectEntity(project.copy(entryHtmlPath = rel))
                                onNotify("Entry file set to $rel")
                            },
                            onMoveFileToTrash = onMoveFileToTrash,
                            onReplaceAllAcrossProject = onReplaceAllAcrossProject,
                            onFilesChanged = onProjectFilesChanged,
                            onNotify = onNotify
                        )
                    }

                    ProjectWorkspaceTab.PREVIEW -> {
                        WorkspacePreviewTab(
                            project = project,
                            projectDir = projectDir,
                            preferences = preferences,
                            isFullscreen = isPreviewFullscreen,
                            forceShowConsole = openToolsConsole,
                            onConsumedForceConsole = { openToolsConsole = false },
                            onToggleFullscreen = { isPreviewFullscreen = !isPreviewFullscreen },
                            onToggleLiveReload = onToggleLiveReload,
                            onJumpToEditorLine = { rel, line -> onOpenEditor(rel, line) },
                            onOpenInBrowser = { onEnsureServerAndOpenBrowser(project) },
                            onRecordRunError = onRecordRunError,
                            onSetCoverBitmap = onSetCoverBitmap,
                            onNotify = onNotify
                        )
                    }

                    ProjectWorkspaceTab.TOOLS -> {
                        WorkspaceToolsTab(
                            project = project,
                            serverUrl = serverUrl,
                            originStorageBytes = originStorageBytes,
                            onOpenConsole = {
                                activeTab = ProjectWorkspaceTab.PREVIEW
                                openToolsConsole = true
                            },
                            onCopyAiContext = { showAiContextSheet = true },
                            onOpenVersionHistory = onOpenVersionHistory,
                            onOpenHealthCheck = onOpenHealthCheck,
                            onOpenImageOptimizer = onOpenImageOptimizer,
                            onDuplicateProject = onDuplicateProject,
                            onTogglePin = onTogglePin,
                            onOpenRecycleBin = onOpenRecycleBin,
                            onExportZip = onExportZip,
                            onReplaceZip = onReplaceZip,
                            onClearProjectData = onClearProjectData,
                            onAddHomeShortcut = onAddHomeShortcut,
                            onSaveProjectEntity = onSaveProjectEntity,
                            onDeleteProject = onDeleteProject,
                            onNotify = onNotify
                        )
                    }
                }
            }
        }
    }

    if (showAiContextSheet) {
        CopyAiContextSheet(
            project = project,
            projectDir = projectDir,
            files = projectFiles,
            onDismiss = { showAiContextSheet = false },
            onCopied = onNotify
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun WorkspaceOverviewTab(
    project: WebProjectEntity,
    serverUrl: String,
    detectedCdnLinks: List<String>,
    brokenRelativeLinks: List<String>,
    onSaveTags: (String) -> Unit,
    onOpenCustomizeSheet: () -> Unit,
    onOpenAiContext: () -> Unit,
    onCopyServerLink: () -> Unit
) {
    val clay = rememberClayPalette()
    var tagsInput by remember(project.id, project.tags) { mutableStateOf(project.tags) }
    var editingTags by remember { mutableStateOf(false) }

    LazyColumn(
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
        modifier = Modifier.fillMaxSize()
    ) {
        item {
            ClayCard(cornerRadius = 28.dp, contentPadding = PaddingValues(18.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("About", style = MaterialTheme.typography.titleMedium, color = clay.textPrimary)
                    ClayCapsuleChip(
                        selected = false,
                        onClick = onOpenCustomizeSheet,
                        label = "Customize",
                        leadingIcon = Icons.Filled.Edit
                    )
                }
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = project.description.ifBlank { "No description added yet." },
                    style = MaterialTheme.typography.bodyMedium,
                    color = if (project.description.isBlank()) clay.textSecondary else clay.textPrimary
                )
                Spacer(modifier = Modifier.height(12.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Tags", style = MaterialTheme.typography.labelLarge, color = clay.textSecondary)
                    TextButton(onClick = { editingTags = !editingTags }) {
                        Text(if (editingTags) "Done" else "Edit tags")
                    }
                }
                if (editingTags) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        ClaySunkenTextField(
                            value = tagsInput,
                            onValueChange = { tagsInput = it },
                            placeholder = "game, canvas, mobile",
                            cornerRadius = 16.dp,
                            modifier = Modifier.weight(1f)
                        )
                        ClayCapsuleButton(
                            onClick = {
                                onSaveTags(tagsInput)
                                editingTags = false
                            },
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp)
                        ) {
                            Text("Save", style = MaterialTheme.typography.labelMedium)
                        }
                    }
                } else {
                    val tagList = project.tags.split(',').map { it.trim() }.filter { it.isNotBlank() }
                    if (tagList.isEmpty()) {
                        Text("No tags", style = MaterialTheme.typography.bodySmall, color = clay.textSecondary)
                    } else {
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            tagList.forEach { tag ->
                                Box(
                                    modifier = Modifier
                                        .clip(CircleShape)
                                        .background(clay.sunken)
                                        .padding(horizontal = 12.dp, vertical = 6.dp)
                                ) {
                                    Text(
                                        text = "#$tag",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = clay.textPrimary
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Storage & File Breakdown
        item {
            ClayCard(
                containerColor = clay.periwinkle,
                cornerRadius = 28.dp,
                contentPadding = PaddingValues(18.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Project Stats", style = MaterialTheme.typography.titleMedium, color = clay.textPrimary)
                Spacer(modifier = Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    StatMiniItem("Files", "${project.fileCount}")
                    StatMiniItem("HTML", "${project.htmlPageCount}")
                    StatMiniItem("CSS", "${project.cssFileCount}")
                    StatMiniItem("JS", "${project.jsFileCount}")
                    StatMiniItem("Assets", "${project.assetFileCount}")
                }
                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = "Local server URL: $serverUrl",
                    fontFamily = JetBrainsMonoFamily,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.clickable(onClick = onCopyServerLink)
                )
            }
        }

        // Quick AI Context card
        item {
            ClayCard(
                containerColor = clay.lilac,
                cornerRadius = 26.dp,
                onClick = onOpenAiContext,
                contentPadding = PaddingValues(16.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Filled.AutoAwesome, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Copy Project as AI Context", style = MaterialTheme.typography.titleSmall, color = clay.textPrimary)
                        Text("Select files and copy formatted tree + code for AI debugging", style = MaterialTheme.typography.bodySmall, color = clay.textSecondary)
                    }
                }
            }
        }

        // CDN Warnings
        if (detectedCdnLinks.isNotEmpty()) {
            item {
                ClayCard(
                    containerColor = clay.rose,
                    cornerRadius = 26.dp,
                    contentPadding = PaddingValues(16.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Filled.WarningAmber, contentDescription = null, tint = MaterialTheme.colorScheme.error)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "External CDN Links (${detectedCdnLinks.size})",
                            style = MaterialTheme.typography.titleSmall,
                            color = clay.textPrimary
                        )
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    detectedCdnLinks.take(5).forEach { link ->
                        Text(
                            text = link,
                            fontFamily = JetBrainsMonoFamily,
                            style = MaterialTheme.typography.labelSmall,
                            color = clay.textPrimary.copy(alpha = 0.85f)
                        )
                    }
                }
            }
        }

        // Broken Relative Links Scan
        if (brokenRelativeLinks.isNotEmpty()) {
            item {
                ClayCard(
                    containerColor = clay.sand,
                    cornerRadius = 26.dp,
                    contentPadding = PaddingValues(16.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Filled.WarningAmber, contentDescription = null, tint = Color(0xFFD97706))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Missing Relative Links (${brokenRelativeLinks.size})",
                            style = MaterialTheme.typography.titleSmall,
                            color = clay.textPrimary
                        )
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    brokenRelativeLinks.take(6).forEach { link ->
                        Text(
                            text = link,
                            fontFamily = JetBrainsMonoFamily,
                            style = MaterialTheme.typography.labelSmall,
                            color = clay.textPrimary.copy(alpha = 0.85f)
                        )
                    }
                }
            }
        }

        item { Spacer(modifier = Modifier.height(20.dp)) }
    }
}

@Composable
private fun StatMiniItem(label: String, value: String) {
    val clay = rememberClayPalette()
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(text = value, style = MaterialTheme.typography.titleMedium, color = clay.textPrimary)
        Text(text = label, style = MaterialTheme.typography.labelSmall, color = clay.textSecondary)
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun WorkspaceFilesTab(
    project: WebProjectEntity,
    projectFiles: List<ProjectFileInfo>,
    fileManager: ProjectFileManager,
    onOpenEditor: (relativePath: String, lineNumber: Int?) -> Unit,
    onSetEntryFile: (String) -> Unit,
    onMoveFileToTrash: suspend (relativePath: String) -> Result<Unit>,
    onReplaceAllAcrossProject: suspend (query: String, replacement: String) -> Result<ReplaceSummary>,
    onFilesChanged: () -> Unit,
    onNotify: (String) -> Unit
) {
    val clay = rememberClayPalette()
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var expandedDirs by remember(project.id) { mutableStateOf(setOf("css", "js", "assets", "images")) }
    var treeRefreshKey by remember { mutableIntStateOf(0) }

    val treeNodes = remember(project.id, projectFiles, expandedDirs, treeRefreshKey) {
        fileManager.buildFlattenedTree(project.id, expandedDirs)
    }

    // Global Search & Replace state
    var showSearchPanel by remember { mutableStateOf(false) }
    var globalQuery by remember { mutableStateOf("") }
    var globalReplace by remember { mutableStateOf("") }
    var searchResults by remember { mutableStateOf<List<GlobalSearchMatch>>(emptyList()) }
    var showConfirmGlobalReplace by remember { mutableStateOf(false) }

    // Menus & Dialogs
    var showAddMenu by remember { mutableStateOf(false) }
    var showNewFileDialog by remember { mutableStateOf(false) }
    var showNewFolderDialog by remember { mutableStateOf(false) }
    var targetFolderForNew by remember { mutableStateOf("") }
    var contextMenuNode by remember { mutableStateOf<ProjectTreeNode?>(null) }
    var renameTarget by remember { mutableStateOf<ProjectTreeNode?>(null) }
    var moveTarget by remember { mutableStateOf<ProjectTreeNode?>(null) }
    var deleteTarget by remember { mutableStateOf<ProjectTreeNode?>(null) }
    var previewMediaFile by remember { mutableStateOf<Pair<String, File>?>(null) }

    // Zero-Permission Photo Picker for adding images/assets
    val addPhotoLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val res = fileManager.importUriIntoProject(project.id, targetFolderForNew, uri, "image")
                res.onSuccess { rel ->
                    treeRefreshKey++
                    onFilesChanged()
                    onNotify("Added $rel")
                }.onFailure { err ->
                    onNotify(err.message ?: "Import failed")
                }
            }
        }
    }

    // SAF OpenDocument for importing any asset/code file
    val importFileLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val res = fileManager.importUriIntoProject(project.id, targetFolderForNew, uri, "file")
                res.onSuccess { rel ->
                    treeRefreshKey++
                    onFilesChanged()
                    onNotify("Imported $rel")
                }.onFailure { err ->
                    onNotify(err.message ?: "Import failed")
                }
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp)
            .testTag("workspace_files_tab")
    ) {
        // Action Bar: Global Search toggle + "+" Add menu
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "${projectFiles.size} files",
                style = MaterialTheme.typography.titleSmall,
                color = clay.textSecondary
            )

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ClayCapsuleChip(
                    selected = showSearchPanel,
                    onClick = { showSearchPanel = !showSearchPanel },
                    label = "Search in files",
                    leadingIcon = Icons.Filled.Search
                )

                Box {
                    ClayCapsuleButton(
                        onClick = {
                            targetFolderForNew = ""
                            showAddMenu = true
                        },
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                        modifier = Modifier.testTag("files_add_button")
                    ) {
                        Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Add", style = MaterialTheme.typography.labelMedium)
                    }

                    DropdownMenu(
                        expanded = showAddMenu,
                        onDismissRequest = { showAddMenu = false },
                        containerColor = clay.surface,
                        shape = RoundedCornerShape(20.dp)
                    ) {
                        DropdownMenuItem(
                            text = { Text("New file", color = clay.textPrimary) },
                            leadingIcon = { Icon(Icons.Filled.NoteAdd, contentDescription = null) },
                            onClick = {
                                showAddMenu = false
                                showNewFileDialog = true
                            }
                        )
                        DropdownMenuItem(
                            text = { Text("New folder", color = clay.textPrimary) },
                            leadingIcon = { Icon(Icons.Filled.CreateNewFolder, contentDescription = null) },
                            onClick = {
                                showAddMenu = false
                                showNewFolderDialog = true
                            }
                        )
                        DropdownMenuItem(
                            text = { Text("Add image from phone", color = clay.textPrimary) },
                            leadingIcon = { Icon(Icons.Filled.AddPhotoAlternate, contentDescription = null) },
                            onClick = {
                                showAddMenu = false
                                addPhotoLauncher.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                            }
                        )
                        DropdownMenuItem(
                            text = { Text("Import file", color = clay.textPrimary) },
                            leadingIcon = { Icon(Icons.Filled.UploadFile, contentDescription = null) },
                            onClick = {
                                showAddMenu = false
                                importFileLauncher.launch(arrayOf("*/*"))
                            }
                        )
                    }
                }
            }
        }

        // Global Search & Replace Panel
        AnimatedVisibility(visible = showSearchPanel) {
            ClayCard(
                cornerRadius = 24.dp,
                contentPadding = PaddingValues(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 10.dp)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        ClaySunkenTextField(
                            value = globalQuery,
                            onValueChange = { q ->
                                globalQuery = q
                                scope.launch {
                                    searchResults = fileManager.searchAcrossProject(project.id, q)
                                }
                            },
                            placeholder = "Search across all project files...",
                            cornerRadius = 14.dp,
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        ClaySunkenTextField(
                            value = globalReplace,
                            onValueChange = { globalReplace = it },
                            placeholder = "Replace across all files...",
                            cornerRadius = 14.dp,
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                            modifier = Modifier.weight(1f)
                        )
                        ClayCapsuleButton(
                            onClick = { showConfirmGlobalReplace = true },
                            enabled = globalQuery.isNotBlank() && searchResults.isNotEmpty(),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp)
                        ) {
                            Text("Replace All", style = MaterialTheme.typography.labelSmall)
                        }
                    }

                    if (globalQuery.isNotBlank()) {
                        Text(
                            text = "${searchResults.size} matches",
                            style = MaterialTheme.typography.labelSmall,
                            color = clay.textSecondary
                        )
                        if (searchResults.isNotEmpty()) {
                            LazyColumn(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(max = 180.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                items(
                                    items = searchResults,
                                    key = { "sr_${it.relativePath}_${it.lineNumber}_${it.linePreview.hashCode()}" },
                                    contentType = { "search_match" }
                                ) { match ->
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(clay.sunken)
                                            .combinedClickable(
                                                onClick = { onOpenEditor(match.relativePath, match.lineNumber) }
                                            )
                                            .padding(horizontal = 10.dp, vertical = 6.dp)
                                    ) {
                                        Text(
                                            text = "${match.relativePath}:${match.lineNumber}",
                                            fontFamily = JetBrainsMonoFamily,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                        Text(
                                            text = match.linePreview,
                                            fontFamily = JetBrainsMonoFamily,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = clay.textPrimary,
                                            maxLines = 1,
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

        // Collapsible Folder Tree
        LazyColumn(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            contentPadding = PaddingValues(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            items(
                items = treeNodes,
                key = { it.relativePath },
                contentType = { if (it.isDirectory) "folder" else "file" }
            ) { node ->
                val isExpanded = node.isDirectory && expandedDirs.contains(node.relativePath)
                val isEntry = !node.isDirectory && node.relativePath.equals(project.entryHtmlPath, ignoreCase = true)

                Box {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .combinedClickable(
                                onClick = {
                                    if (node.isDirectory) {
                                        expandedDirs = if (isExpanded) {
                                            expandedDirs - node.relativePath
                                        } else {
                                            expandedDirs + node.relativePath
                                        }
                                    } else if (ProjectFileManager.isTextEditableExtension(node.extension)) {
                                        onOpenEditor(node.relativePath, null)
                                    } else {
                                        fileManager.getFile(project.id, node.relativePath)?.let { f ->
                                            previewMediaFile = node.relativePath to f
                                        }
                                    }
                                },
                                onLongClick = { contextMenuNode = node }
                            )
                            .padding(
                                start = (10 + node.depth * 18).dp,
                                end = 10.dp,
                                top = 10.dp,
                                bottom = 10.dp
                            ),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        val icon = when {
                            node.isDirectory && isExpanded -> Icons.Filled.FolderOpen
                            node.isDirectory -> Icons.Filled.Folder
                            ProjectFileManager.isImageExtension(node.extension) -> Icons.Filled.Image
                            ProjectFileManager.isTextEditableExtension(node.extension) -> Icons.Filled.Code
                            else -> Icons.Filled.InsertDriveFile
                        }
                        val tint = when {
                            node.isDirectory -> Color(0xFFD97706)
                            node.extension in setOf("html", "htm") -> Color(0xFFE05353)
                            node.extension == "css" -> Color(0xFF3B82F6)
                            node.extension in setOf("js", "mjs") -> Color(0xFFEAB308)
                            else -> clay.textSecondary
                        }
                        Icon(
                            imageVector = icon,
                            contentDescription = null,
                            tint = tint,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = node.name,
                                    fontFamily = JetBrainsMonoFamily,
                                    fontWeight = if (isEntry) FontWeight.Bold else FontWeight.Normal,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = clay.textPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                if (isEntry) {
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = "ENTRY",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                            }
                        }
                        Text(
                            text = if (node.isDirectory) "${node.childrenCount}" else formatBytes(node.sizeBytes),
                            fontFamily = JetBrainsMonoFamily,
                            style = MaterialTheme.typography.labelSmall,
                            color = clay.textSecondary
                        )
                    }

                    DropdownMenu(
                        expanded = contextMenuNode?.relativePath == node.relativePath,
                        onDismissRequest = { contextMenuNode = null },
                        containerColor = clay.surface,
                        shape = RoundedCornerShape(20.dp)
                    ) {
                        if (!node.isDirectory) {
                            DropdownMenuItem(
                                text = { Text("Open", color = clay.textPrimary) },
                                onClick = {
                                    contextMenuNode = null
                                    if (ProjectFileManager.isTextEditableExtension(node.extension)) {
                                        onOpenEditor(node.relativePath, null)
                                    } else {
                                        fileManager.getFile(project.id, node.relativePath)?.let { f ->
                                            previewMediaFile = node.relativePath to f
                                        }
                                    }
                                }
                            )
                            if (node.extension in setOf("html", "htm")) {
                                DropdownMenuItem(
                                    text = { Text("Set as entry file", color = clay.textPrimary) },
                                    onClick = {
                                        contextMenuNode = null
                                        onSetEntryFile(node.relativePath)
                                    }
                                )
                            }
                        } else {
                            DropdownMenuItem(
                                text = { Text("New file here", color = clay.textPrimary) },
                                onClick = {
                                    contextMenuNode = null
                                    targetFolderForNew = node.relativePath
                                    showNewFileDialog = true
                                }
                            )
                        }
                        DropdownMenuItem(
                            text = { Text("Rename", color = clay.textPrimary) },
                            onClick = {
                                contextMenuNode = null
                                renameTarget = node
                            }
                        )
                        DropdownMenuItem(
                            text = { Text("Duplicate", color = clay.textPrimary) },
                            onClick = {
                                contextMenuNode = null
                                scope.launch {
                                    fileManager.duplicateEntry(project.id, node.relativePath).onSuccess {
                                        treeRefreshKey++
                                        onFilesChanged()
                                    }
                                }
                            }
                        )
                        DropdownMenuItem(
                            text = { Text("Move", color = clay.textPrimary) },
                            onClick = {
                                contextMenuNode = null
                                moveTarget = node
                            }
                        )
                        DropdownMenuItem(
                            text = { Text("Copy path", color = clay.textPrimary) },
                            onClick = {
                                contextMenuNode = null
                                val cb = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                cb.setPrimaryClip(ClipData.newPlainText("Path", node.relativePath))
                                onNotify("Copied ${node.relativePath}")
                            }
                        )
                        if (!node.isDirectory) {
                            DropdownMenuItem(
                                text = { Text("Share", color = clay.textPrimary) },
                                onClick = {
                                    contextMenuNode = null
                                    fileManager.shareProjectFile(project.id, node.relativePath)
                                }
                            )
                        }
                        HorizontalDivider(color = clay.divider)
                        DropdownMenuItem(
                            text = { Text("Delete", color = MaterialTheme.colorScheme.error) },
                            onClick = {
                                contextMenuNode = null
                                deleteTarget = node
                            }
                        )
                    }
                }
                HorizontalDivider(color = clay.divider.copy(alpha = 0.5f))
            }
        }
    }

    // Dialogs for File CRUD
    if (showNewFileDialog) {
        var newFileName by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showNewFileDialog = false },
            containerColor = clay.surface,
            title = { Text("New File", color = clay.textPrimary) },
            text = {
                ClaySunkenTextField(
                    value = newFileName,
                    onValueChange = { newFileName = it },
                    placeholder = "e.g. script.js or pages/about.html",
                    cornerRadius = 16.dp,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        val path = if (targetFolderForNew.isBlank()) newFileName.trim() else "$targetFolderForNew/${newFileName.trim()}"
                        if (path.isNotBlank()) {
                            scope.launch {
                                fileManager.createFile(project.id, path).onSuccess { created ->
                                    treeRefreshKey++
                                    onFilesChanged()
                                    showNewFileDialog = false
                                    if (ProjectFileManager.isTextEditableExtension(created.substringAfterLast('.', ""))) {
                                        onOpenEditor(created, null)
                                    }
                                }.onFailure { onNotify(it.message ?: "Failed") }
                            }
                        }
                    }
                ) { Text("Create") }
            },
            dismissButton = {
                TextButton(onClick = { showNewFileDialog = false }) { Text("Cancel") }
            }
        )
    }

    if (showNewFolderDialog) {
        var newFolderName by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showNewFolderDialog = false },
            containerColor = clay.surface,
            title = { Text("New Folder", color = clay.textPrimary) },
            text = {
                ClaySunkenTextField(
                    value = newFolderName,
                    onValueChange = { newFolderName = it },
                    placeholder = "e.g. components",
                    cornerRadius = 16.dp,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        val path = if (targetFolderForNew.isBlank()) newFolderName.trim() else "$targetFolderForNew/${newFolderName.trim()}"
                        if (path.isNotBlank()) {
                            scope.launch {
                                fileManager.createFolder(project.id, path).onSuccess {
                                    treeRefreshKey++
                                    onFilesChanged()
                                    showNewFolderDialog = false
                                }.onFailure { onNotify(it.message ?: "Failed") }
                            }
                        }
                    }
                ) { Text("Create") }
            },
            dismissButton = {
                TextButton(onClick = { showNewFolderDialog = false }) { Text("Cancel") }
            }
        )
    }

    val renaming = renameTarget
    if (renaming != null) {
        var nameInput by remember(renaming.relativePath) { mutableStateOf(renaming.name) }
        AlertDialog(
            onDismissRequest = { renameTarget = null },
            containerColor = clay.surface,
            title = { Text("Rename", color = clay.textPrimary) },
            text = {
                ClaySunkenTextField(
                    value = nameInput,
                    onValueChange = { nameInput = it },
                    placeholder = "New name",
                    cornerRadius = 16.dp,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        scope.launch {
                            fileManager.renameEntry(project.id, renaming.relativePath, nameInput).onSuccess {
                                treeRefreshKey++
                                onFilesChanged()
                                renameTarget = null
                            }.onFailure { onNotify(it.message ?: "Rename failed") }
                        }
                    }
                ) { Text("Rename") }
            },
            dismissButton = {
                TextButton(onClick = { renameTarget = null }) { Text("Cancel") }
            }
        )
    }

    val moving = moveTarget
    if (moving != null) {
        val dirs = remember(project.id, treeRefreshKey) { fileManager.listAllDirectories(project.id) }
        AlertDialog(
            onDismissRequest = { moveTarget = null },
            containerColor = clay.surface,
            title = { Text("Move '${moving.name}' to", color = clay.textPrimary) },
            text = {
                LazyColumn(modifier = Modifier.heightIn(max = 260.dp)) {
                    items(
                        items = dirs,
                        key = { "dir_$it" },
                        contentType = { "dir_pick" }
                    ) { dirRel ->
                        TextButton(
                            onClick = {
                                scope.launch {
                                    fileManager.moveEntry(project.id, moving.relativePath, dirRel).onSuccess {
                                        treeRefreshKey++
                                        onFilesChanged()
                                        moveTarget = null
                                    }.onFailure { onNotify(it.message ?: "Move failed") }
                                }
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = if (dirRel.isEmpty()) "/ (root)" else "/$dirRel",
                                fontFamily = JetBrainsMonoFamily,
                                color = clay.textPrimary
                            )
                        }
                    }
                }
            },
            confirmButton = {},
            dismissButton = { TextButton(onClick = { moveTarget = null }) { Text("Cancel") } }
        )
    }

    val deleting = deleteTarget
    if (deleting != null) {
        AlertDialog(
            onDismissRequest = { deleteTarget = null },
            containerColor = clay.surface,
            title = { Text("Move '${deleting.name}' to Recycle Bin?", color = clay.textPrimary) },
            text = { Text("Deleted files stay in the Recycle Bin for 30 days before permanent removal.", color = clay.textSecondary) },
            confirmButton = {
                TextButton(
                    onClick = {
                        scope.launch {
                            onMoveFileToTrash(deleting.relativePath).onSuccess {
                                treeRefreshKey++
                                onFilesChanged()
                                deleteTarget = null
                            }.onFailure {
                                onNotify(it.message ?: "Delete failed")
                            }
                        }
                    }
                ) { Text("Move to Trash", color = MaterialTheme.colorScheme.error) }
            },
            dismissButton = { TextButton(onClick = { deleteTarget = null }) { Text("Cancel") } }
        )
    }

    if (showConfirmGlobalReplace) {
        AlertDialog(
            onDismissRequest = { showConfirmGlobalReplace = false },
            containerColor = clay.surface,
            title = { Text("Replace across all files?", color = clay.textPrimary) },
            text = {
                Text(
                    text = "Replace '$globalQuery' with '$globalReplace' across matching files? A Version History snapshot will be saved automatically first.",
                    color = clay.textSecondary
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showConfirmGlobalReplace = false
                        scope.launch {
                            onReplaceAllAcrossProject(globalQuery, globalReplace)
                                .onSuccess { summary ->
                                    searchResults = fileManager.searchAcrossProject(project.id, globalQuery)
                                    onFilesChanged()
                                    onNotify("Replaced ${summary.occurrencesReplaced} occurrences in ${summary.filesModified} files")
                                }
                                .onFailure { onNotify(it.message ?: "Replace failed") }
                        }
                    }
                ) { Text("Replace All") }
            },
            dismissButton = { TextButton(onClick = { showConfirmGlobalReplace = false }) { Text("Cancel") } }
        )
    }

    val mediaPair = previewMediaFile
    if (mediaPair != null) {
        MediaPreviewSheet(
            relativePath = mediaPair.first,
            file = mediaPair.second,
            onDismiss = { previewMediaFile = null },
            onShare = { fileManager.shareProjectFile(project.id, mediaPair.first) }
        )
    }
}

@SuppressLint("SetJavaScriptEnabled")
@Composable
private fun WorkspacePreviewTab(
    project: WebProjectEntity,
    projectDir: File,
    preferences: WebNestPreferences,
    isFullscreen: Boolean,
    forceShowConsole: Boolean,
    onConsumedForceConsole: () -> Unit,
    onToggleFullscreen: () -> Unit,
    onToggleLiveReload: (Boolean) -> Unit,
    onOpenInBrowser: () -> Unit,
    onJumpToEditorLine: (relativePath: String, line: Int) -> Unit,
    onRecordRunError: (WebConsoleEntry) -> Unit,
    onSetCoverBitmap: (android.graphics.Bitmap) -> Unit,
    onNotify: (String) -> Unit
) {
    val clay = rememberClayPalette()
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var deviceWidth by remember { mutableStateOf(PreviewDeviceWidth.RESPONSIVE) }
    var customWidthPx by remember { mutableFloatStateOf(420f) }
    var rotatedLandscapeSim by remember { mutableStateOf(false) }
    var showConsoleSheet by remember(forceShowConsole) { mutableStateOf(forceShowConsole) }
    if (forceShowConsole) onConsumedForceConsole()
    var showScreenshotMenu by remember { mutableStateOf(false) }
    var capturedScreenshot by remember { mutableStateOf<android.graphics.Bitmap?>(null) }

    val consoleLogs = remember(project.id) { mutableStateListOf<WebConsoleEntry>() }
    val errorCount = consoleLogs.count { it.level.equals("ERROR", true) }

    val webView = remember(project.id) {
        WebView(context).apply {
            layoutParams = ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT
            )
            settings.apply {
                javaScriptEnabled = project.enableJavaScript
                domStorageEnabled = project.enableDomStorage
                databaseEnabled = project.enableDomStorage
                allowFileAccess = false
                allowContentAccess = false
                setSupportZoom(project.allowZoom)
                builtInZoomControls = project.allowZoom
                displayZoomControls = false
                cacheMode = WebSettings.LOAD_NO_CACHE
            }
            addJavascriptInterface(
                WebNestConsoleBridge(
                    projectId = project.id,
                    onEntry = { entry ->
                        post {
                            if (consoleLogs.size > 150) consoleLogs.removeAt(0)
                            consoleLogs.add(entry)
                            if (entry.level == "ERROR") onRecordRunError(entry)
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
                onPageChanged = { _, _ -> },
                onResourceOrPageError = { entry ->
                    post {
                        if (consoleLogs.size > 150) consoleLogs.removeAt(0)
                        consoleLogs.add(entry)
                        if (entry.level == "ERROR") onRecordRunError(entry)
                    }
                }
            )
            webChromeClient = LocalProjectChromeClient(
                projectId = project.id,
                onProgressChanged = {},
                onConsoleLogged = { entry ->
                    if (consoleLogs.size > 150) consoleLogs.removeAt(0)
                    consoleLogs.add(entry)
                    if (entry.level == "ERROR") onRecordRunError(entry)
                }
            )
            loadUrl(LocalProjectWebViewClient.buildProjectUrl(project.id, project.entryHtmlPath))
        }
    }

    DisposableEffect(webView) {
        onDispose {
            webView.stopLoading()
            webView.destroy()
        }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        // Preview Toolbar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(clay.surface)
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 10.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            ClayCircularIconButton(
                onClick = { if (webView.canGoBack()) webView.goBack() },
                icon = Icons.AutoMirrored.Filled.ArrowBack,
                contentDescription = "Back",
                size = 36.dp
            )
            ClayCircularIconButton(
                onClick = { if (webView.canGoForward()) webView.goForward() },
                icon = Icons.AutoMirrored.Filled.ArrowForward,
                contentDescription = "Forward",
                size = 36.dp
            )
            ClayCircularIconButton(
                onClick = { webView.reload() },
                icon = Icons.Filled.Refresh,
                contentDescription = "Reload",
                size = 36.dp
            )
            ClayCircularIconButton(
                onClick = { rotatedLandscapeSim = !rotatedLandscapeSim },
                icon = Icons.Filled.ScreenRotation,
                contentDescription = "Rotate viewport",
                size = 36.dp,
                containerColor = if (rotatedLandscapeSim) clay.periwinkle else clay.surface
            )
            ClayCircularIconButton(
                onClick = onToggleFullscreen,
                icon = if (isFullscreen) Icons.Filled.FullscreenExit else Icons.Filled.Fullscreen,
                contentDescription = "Fullscreen",
                size = 36.dp
            )
            ClayCircularIconButton(
                onClick = onOpenInBrowser,
                icon = Icons.AutoMirrored.Filled.OpenInNew,
                contentDescription = "Open in browser",
                size = 36.dp,
                containerColor = clay.mint
            )

            Box {
                ClayCircularIconButton(
                    onClick = { showScreenshotMenu = true },
                    icon = Icons.Filled.CameraAlt,
                    contentDescription = "Screenshot",
                    size = 36.dp,
                    containerColor = clay.lilac,
                    modifier = Modifier.testTag("workspace_screenshot_button")
                )
                DropdownMenu(
                    expanded = showScreenshotMenu,
                    onDismissRequest = { showScreenshotMenu = false },
                    containerColor = clay.surface,
                    shape = RoundedCornerShape(18.dp)
                ) {
                    DropdownMenuItem(
                        text = { Text("Capture Current View", color = clay.textPrimary) },
                        onClick = {
                            showScreenshotMenu = false
                            ScreenshotCaptureHelper.captureWebViewBitmap(webView, fullPage = false) { bmp ->
                                if (bmp != null) capturedScreenshot = bmp else onNotify("Unable to capture view")
                            }
                        }
                    )
                    DropdownMenuItem(
                        text = { Text("Capture Full Page", color = clay.textPrimary) },
                        onClick = {
                            showScreenshotMenu = false
                            ScreenshotCaptureHelper.captureWebViewBitmap(webView, fullPage = true) { bmp ->
                                if (bmp != null) capturedScreenshot = bmp else onNotify("Unable to capture page")
                            }
                        }
                    )
                }
            }

            Box {
                ClayCircularIconButton(
                    onClick = { showConsoleSheet = true },
                    icon = Icons.Filled.Terminal,
                    contentDescription = "Console",
                    size = 36.dp,
                    containerColor = clay.sand
                )
                if (errorCount > 0) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .size(10.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.error)
                    )
                }
            }

            PreviewDeviceWidth.entries.forEach { preset ->
                ClayCapsuleChip(
                    selected = deviceWidth == preset,
                    onClick = { deviceWidth = preset },
                    label = preset.label
                )
            }
        }

        if (deviceWidth == PreviewDeviceWidth.CUSTOM) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(clay.surface)
                    .padding(horizontal = 16.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "${customWidthPx.roundToInt()}dp",
                    fontFamily = JetBrainsMonoFamily,
                    style = MaterialTheme.typography.labelSmall,
                    color = clay.textPrimary,
                    modifier = Modifier.width(56.dp)
                )
                Slider(
                    value = customWidthPx,
                    onValueChange = { customWidthPx = it },
                    valueRange = 280f..1280f,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        // Responsive Viewport Container
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .background(clay.sunken),
            contentAlignment = Alignment.TopCenter
        ) {
            val targetWidthDp = when (deviceWidth) {
                PreviewDeviceWidth.RESPONSIVE -> null
                PreviewDeviceWidth.CUSTOM -> customWidthPx.roundToInt().dp
                else -> (deviceWidth.widthPx ?: 375).dp
            }
            val effectiveWidthModifier = if (targetWidthDp == null) {
                Modifier.fillMaxWidth()
            } else {
                val clamped = minOf(targetWidthDp, maxWidth)
                Modifier.width(clamped)
            }
            val effectiveHeightModifier = if (rotatedLandscapeSim && targetWidthDp == null) {
                Modifier.height(minOf(maxHeight, 360.dp))
            } else {
                Modifier.fillMaxSize()
            }

            Box(
                modifier = effectiveWidthModifier
                    .then(effectiveHeightModifier)
                    .background(Color.White)
            ) {
                AndroidView(
                    factory = { webView },
                    modifier = Modifier.fillMaxSize()
                )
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
                webView.evaluateJavascript(expr) { res ->
                    consoleLogs.add(
                        WebConsoleEntry(
                            level = "LOG",
                            message = "> $expr\n< ${res ?: "undefined"}",
                            sourceId = "eval",
                            sourceType = "EVAL"
                        )
                    )
                }
            },
            onJumpToFileLine = { rel, line ->
                showConsoleSheet = false
                onJumpToEditorLine(rel, line)
            },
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
            onUseAsCover = if (!project.isTemporary) {
                {
                    onSetCoverBitmap(shot)
                    capturedScreenshot = null
                }
            } else null
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun WorkspaceToolsTab(
    project: WebProjectEntity,
    serverUrl: String,
    originStorageBytes: Long,
    onOpenConsole: () -> Unit,
    onCopyAiContext: () -> Unit,
    onOpenVersionHistory: () -> Unit,
    onOpenHealthCheck: () -> Unit,
    onOpenImageOptimizer: () -> Unit,
    onDuplicateProject: () -> Unit,
    onTogglePin: () -> Unit,
    onOpenRecycleBin: () -> Unit,
    onExportZip: () -> Unit,
    onReplaceZip: () -> Unit,
    onClearProjectData: () -> Unit,
    onAddHomeShortcut: () -> Unit,
    onSaveProjectEntity: (WebProjectEntity) -> Unit,
    onDeleteProject: () -> Unit,
    onNotify: (String) -> Unit
) {
    val clay = rememberClayPalette()
    var slugInput by remember(project.id, project.serverSlug) {
        mutableStateOf(ZipProjectManager.resolveUrlSlug(project))
    }
    val isolatedOrigin = remember(project.id) {
        LocalProjectWebViewClient.buildProjectOrigin(project.id)
    }

    LazyColumn(
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
        modifier = Modifier.fillMaxSize()
    ) {
        // Phase 3: Version History + Health Check + Recycle Bin
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                ClayCapsuleButton(
                    onClick = onOpenVersionHistory,
                    containerColor = clay.periwinkle,
                    contentColor = clay.textPrimary,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("tools_version_history_button")
                ) {
                    Icon(Icons.Filled.History, contentDescription = null, modifier = Modifier.size(17.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("History", style = MaterialTheme.typography.labelLarge)
                }
                ClayCapsuleButton(
                    onClick = onOpenHealthCheck,
                    containerColor = clay.mint,
                    contentColor = clay.textPrimary,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("tools_health_check_button")
                ) {
                    Icon(Icons.Filled.HealthAndSafety, contentDescription = null, modifier = Modifier.size(17.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Health Check", style = MaterialTheme.typography.labelLarge)
                }
            }
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                ClayCapsuleButton(
                    onClick = onOpenConsole,
                    containerColor = clay.sand,
                    contentColor = clay.textPrimary,
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Filled.Terminal, contentDescription = null, modifier = Modifier.size(17.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Console", style = MaterialTheme.typography.labelLarge)
                }
                ClayCapsuleButton(
                    onClick = onCopyAiContext,
                    containerColor = clay.lilac,
                    contentColor = clay.textPrimary,
                    modifier = Modifier.weight(1.2f)
                ) {
                    Icon(Icons.Filled.AutoAwesome, contentDescription = null, modifier = Modifier.size(17.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Copy AI Context", style = MaterialTheme.typography.labelLarge)
                }
            }
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                ClayCapsuleButton(
                    onClick = onOpenImageOptimizer,
                    containerColor = clay.peach,
                    contentColor = clay.textPrimary,
                    modifier = Modifier
                        .weight(1.1f)
                        .testTag("tools_image_optimizer_button")
                ) {
                    Icon(Icons.Filled.Image, contentDescription = null, modifier = Modifier.size(17.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Images", style = MaterialTheme.typography.labelLarge)
                }
                ClayCapsuleButton(
                    onClick = onDuplicateProject,
                    containerColor = clay.mint,
                    contentColor = clay.textPrimary,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("tools_duplicate_button")
                ) {
                    Icon(Icons.Filled.ContentCopy, contentDescription = null, modifier = Modifier.size(17.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Duplicate", style = MaterialTheme.typography.labelLarge)
                }
                ClayCapsuleButton(
                    onClick = onTogglePin,
                    containerColor = if (project.isPinned) clay.periwinkle else clay.surface,
                    contentColor = clay.textPrimary,
                    modifier = Modifier
                        .weight(0.9f)
                        .testTag("tools_pin_button")
                ) {
                    Icon(Icons.Filled.PushPin, contentDescription = null, modifier = Modifier.size(17.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(if (project.isPinned) "Pinned" else "Pin", style = MaterialTheme.typography.labelLarge)
                }
            }
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                ClayCapsuleButton(
                    onClick = onExportZip,
                    containerColor = clay.sky,
                    contentColor = clay.textPrimary,
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Filled.FolderZip, contentDescription = null, modifier = Modifier.size(17.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Export ZIP", style = MaterialTheme.typography.labelLarge)
                }
                ClayCapsuleButton(
                    onClick = onAddHomeShortcut,
                    containerColor = clay.peach,
                    contentColor = clay.textPrimary,
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Filled.AddToHomeScreen, contentDescription = null, modifier = Modifier.size(17.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Shortcut", style = MaterialTheme.typography.labelLarge)
                }
            }
        }

        // Custom Server Slug
        item {
            ClayCard(cornerRadius = 26.dp, contentPadding = PaddingValues(16.dp)) {
                Text("Server URL Slug", style = MaterialTheme.typography.titleSmall, color = clay.textPrimary)
                Spacer(modifier = Modifier.height(6.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    ClaySunkenTextField(
                        value = slugInput,
                        onValueChange = { slugInput = it.lowercase().filter { c -> c.isLetterOrDigit() || c == '-' } },
                        placeholder = "my-app",
                        cornerRadius = 16.dp,
                        textStyle = MaterialTheme.typography.bodySmall.copy(fontFamily = JetBrainsMonoFamily),
                        modifier = Modifier.weight(1f)
                    )
                    ClayCapsuleButton(
                        onClick = {
                            onSaveProjectEntity(project.copy(serverSlug = ZipProjectManager.sanitizeSlug(slugInput)))
                            onNotify("Updated server slug")
                        },
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp)
                    ) {
                        Text("Save", style = MaterialTheme.typography.labelMedium)
                    }
                }
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = serverUrl,
                    fontFamily = JetBrainsMonoFamily,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary
                )
            }
        }

        // Phase 3: Project Isolation & Origin Storage
        item {
            ClayCard(
                containerColor = clay.sky,
                cornerRadius = 26.dp,
                contentPadding = PaddingValues(16.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Isolated App Storage", style = MaterialTheme.typography.titleSmall, color = clay.textPrimary)
                        Text(
                            text = isolatedOrigin,
                            fontFamily = JetBrainsMonoFamily,
                            style = MaterialTheme.typography.labelSmall,
                            color = clay.textSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Text(
                        text = formatBytes(originStorageBytes),
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
                Spacer(modifier = Modifier.height(10.dp))
                ClayCapsuleButton(
                    onClick = onClearProjectData,
                    containerColor = clay.surface,
                    contentColor = clay.textPrimary,
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Clear Isolated Data for This Project", style = MaterialTheme.typography.labelMedium)
                }
            }
        }

        // Phase 3: Per-Project Permissions & External Link Policy
        item {
            ClayGroupContainer {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Filled.Security, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Permissions & External Links", style = MaterialTheme.typography.titleMedium, color = clay.textPrimary)
                }
                Spacer(modifier = Modifier.height(10.dp))

                PermissionModeRow(
                    title = "Camera",
                    mode = project.permCameraMode,
                    onSelect = { onSaveProjectEntity(project.copy(permCamera = it.name)) }
                )
                HorizontalDivider(color = clay.divider)
                PermissionModeRow(
                    title = "Microphone",
                    mode = project.permMicrophoneMode,
                    onSelect = { onSaveProjectEntity(project.copy(permMicrophone = it.name)) }
                )
                HorizontalDivider(color = clay.divider)
                PermissionModeRow(
                    title = "Location",
                    mode = project.permLocationMode,
                    onSelect = { onSaveProjectEntity(project.copy(permLocation = it.name)) }
                )
                HorizontalDivider(color = clay.divider)
                PermissionModeRow(
                    title = "Notifications",
                    mode = project.permNotificationsMode,
                    onSelect = { onSaveProjectEntity(project.copy(permNotifications = it.name)) }
                )
                HorizontalDivider(color = clay.divider)
                PermissionModeRow(
                    title = "Clipboard",
                    mode = project.permClipboardMode,
                    onSelect = { onSaveProjectEntity(project.copy(permClipboard = it.name)) }
                )

                HorizontalDivider(color = clay.divider)
                Spacer(modifier = Modifier.height(10.dp))
                Text("External Links", style = MaterialTheme.typography.titleSmall, color = clay.textPrimary)
                Spacer(modifier = Modifier.height(6.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    ExternalLinkPolicy.entries.forEach { policy ->
                        ClayCapsuleChip(
                            selected = project.externalLinkPolicyMode == policy,
                            onClick = { onSaveProjectEntity(project.copy(externalLinkPolicy = policy.name)) },
                            label = policy.label
                        )
                    }
                }
            }
        }

        // Per-Project Runtime Settings
        item {
            ClayGroupContainer {
                Text("Runtime Settings", style = MaterialTheme.typography.titleMedium, color = clay.textPrimary)
                Spacer(modifier = Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    ProjectOrientation.entries.forEach { orient ->
                        ClayCapsuleChip(
                            selected = project.orientationLock == orient.name,
                            onClick = { onSaveProjectEntity(project.copy(orientationLock = orient.name)) },
                            label = orient.label
                        )
                    }
                }
                Spacer(modifier = Modifier.height(8.dp))
                HorizontalDivider(color = clay.divider)
                ClayToggleRow(
                    title = "Fullscreen",
                    checked = project.immersiveFullScreen,
                    onCheckedChange = { onSaveProjectEntity(project.copy(immersiveFullScreen = it)) }
                )
                HorizontalDivider(color = clay.divider)
                ClayToggleRow(
                    title = "Keep Screen On",
                    checked = project.keepScreenOn,
                    onCheckedChange = { onSaveProjectEntity(project.copy(keepScreenOn = it)) }
                )
                HorizontalDivider(color = clay.divider)
                ClayToggleRow(
                    title = "Desktop Viewport",
                    checked = project.viewportDesktopMode,
                    onCheckedChange = { onSaveProjectEntity(project.copy(viewportDesktopMode = it)) }
                )
                HorizontalDivider(color = clay.divider)
                ClayToggleRow(
                    title = "Allow Pinch Zoom",
                    checked = project.allowZoom,
                    onCheckedChange = { onSaveProjectEntity(project.copy(allowZoom = it)) }
                )
                HorizontalDivider(color = clay.divider)
                ClayToggleRow(
                    title = "JavaScript",
                    checked = project.enableJavaScript,
                    onCheckedChange = { onSaveProjectEntity(project.copy(enableJavaScript = it)) }
                )
                HorizontalDivider(color = clay.divider)
                ClayToggleRow(
                    title = "LocalStorage / IndexedDB",
                    checked = project.enableDomStorage,
                    onCheckedChange = { onSaveProjectEntity(project.copy(enableDomStorage = it)) }
                )
                HorizontalDivider(color = clay.divider)
                ClayToggleRow(
                    title = "App Lock",
                    checked = project.isProtected,
                    onCheckedChange = { onSaveProjectEntity(project.copy(isProtected = it)) }
                )
            }
        }

        // Replace / Recycle Bin / Delete
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                ClayCapsuleButton(
                    onClick = onReplaceZip,
                    containerColor = clay.sky,
                    contentColor = clay.textPrimary,
                    modifier = Modifier.weight(1f)
                ) {
                    Text("Update ZIP", style = MaterialTheme.typography.labelMedium)
                }
                ClayCapsuleButton(
                    onClick = onOpenRecycleBin,
                    containerColor = clay.surface,
                    contentColor = clay.textPrimary,
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Filled.RestoreFromTrash, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Trash", style = MaterialTheme.typography.labelMedium)
                }
                ClayCapsuleButton(
                    onClick = onDeleteProject,
                    containerColor = clay.rose,
                    contentColor = MaterialTheme.colorScheme.error,
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Filled.DeleteOutline, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Delete", style = MaterialTheme.typography.labelMedium)
                }
            }
        }

        item { Spacer(modifier = Modifier.height(20.dp)) }
    }
}

@Composable
private fun PermissionModeRow(
    title: String,
    mode: ProjectPermissionMode,
    onSelect: (ProjectPermissionMode) -> Unit
) {
    val clay = rememberClayPalette()
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleSmall,
            color = clay.textPrimary,
            modifier = Modifier.weight(1f)
        )
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            ProjectPermissionMode.entries.forEach { m ->
                ClayCapsuleChip(
                    selected = mode == m,
                    onClick = { onSelect(m) },
                    label = m.label
                )
            }
        }
    }
}
