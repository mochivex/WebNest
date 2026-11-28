package com.example.ui.screens

import android.graphics.Bitmap
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Apps
import androidx.compose.material.icons.filled.AutoFixHigh
import androidx.compose.material.icons.filled.Backup
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.Compress
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Dns
import androidx.compose.material.icons.filled.FolderZip
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.InsertDriveFile
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.RestoreFromTrash
import androidx.compose.material.icons.filled.SaveAlt
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Wallpaper
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.WebNestPreferences
import com.example.data.WebProjectEntity
import com.example.engine.BackupPreviewInfo
import com.example.engine.BackupRestoreMode
import com.example.engine.BackupRestoreResult
import com.example.engine.ImageOptimizeResult
import com.example.engine.LocalServerStatus
import com.example.engine.ProjectFileManager
import com.example.engine.ProjectImageAsset
import com.example.ui.components.ClayCapsuleButton
import com.example.ui.components.ClayCapsuleChip
import com.example.ui.components.ClayCard
import com.example.ui.components.ClayCircularIconButton
import com.example.ui.components.ClayGroupContainer
import com.example.ui.components.ClayIconBadge
import com.example.ui.components.ClaySegmentedControl
import com.example.ui.components.ClaySunkenTextField
import com.example.ui.components.ClayToggleRow
import com.example.ui.components.ProjectAppIcon
import com.example.ui.components.clayRaised
import com.example.ui.components.formatBytes
import com.example.ui.components.formatShortDate
import com.example.ui.components.rememberClayPalette
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.viewmodel.DuplicateImportResolution
import com.example.viewmodel.ImportProgressState
import com.example.viewmodel.PendingDuplicateImport
import com.example.viewmodel.WebNestTab
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import java.io.File

// ==================== IMPORT PROGRESS OVERLAY & DUPLICATE DIALOG ====================

@Composable
fun ImportProgressOverlay(
    state: ImportProgressState,
    modifier: Modifier = Modifier
) {
    val clay = rememberClayPalette()
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.42f))
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = {}
            )
            .padding(24.dp)
            .testTag("import_progress_overlay"),
        contentAlignment = Alignment.Center
    ) {
        ClayCard(
            cornerRadius = 30.dp,
            elevation = 8.dp,
            contentPadding = PaddingValues(22.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                ClayIconBadge(
                    icon = Icons.Filled.FolderZip,
                    containerColor = clay.periwinkle,
                    size = 44.dp,
                    iconSize = 22.dp,
                    cornerRadius = 16.dp
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = state.title,
                        style = MaterialTheme.typography.titleMedium,
                        color = clay.textPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = state.statusText,
                        style = MaterialTheme.typography.bodySmall,
                        color = clay.textSecondary,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            Spacer(modifier = Modifier.height(16.dp))
            LinearProgressIndicator(
                progress = { state.progress.coerceIn(0f, 1f) },
                color = MaterialTheme.colorScheme.primary,
                trackColor = clay.sunken,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(8.dp)
                    .clip(RoundedCornerShape(100.dp))
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = "${(state.progress.coerceIn(0f, 1f) * 100).toInt()}%",
                style = MaterialTheme.typography.labelSmall,
                color = clay.textSecondary
            )
        }
    }
}

@Composable
fun DuplicateImportDialog(
    pending: PendingDuplicateImport,
    onResolve: (DuplicateImportResolution) -> Unit
) {
    val clay = rememberClayPalette()
    AlertDialog(
        onDismissRequest = { onResolve(DuplicateImportResolution.CANCEL) },
        containerColor = clay.surface,
        shape = RoundedCornerShape(28.dp),
        title = {
            Text(
                text = "Project Already Exists",
                style = MaterialTheme.typography.titleLarge,
                color = clay.textPrimary
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "A project named \"${pending.existing.name}\" (v${pending.existing.versionName}) is already in your library.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = clay.textPrimary
                )
                ClayCard(
                    containerColor = clay.periwinkle,
                    cornerRadius = 18.dp,
                    elevation = 2.dp,
                    contentPadding = PaddingValues(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "Incoming: ${pending.staged.sourceLabel}",
                        style = MaterialTheme.typography.labelMedium,
                        color = clay.textPrimary
                    )
                    Text(
                        text = "${pending.staged.stats.totalFiles} files • ${formatBytes(pending.staged.stats.totalBytes)}",
                        style = MaterialTheme.typography.labelSmall,
                        color = clay.textSecondary
                    )
                }
                Text(
                    text = "Replacing will automatically save a Version History snapshot first.",
                    style = MaterialTheme.typography.bodySmall,
                    color = clay.textSecondary
                )
            }
        },
        confirmButton = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    ClayCapsuleButton(
                        onClick = { onResolve(DuplicateImportResolution.KEEP_BOTH) },
                        containerColor = clay.mint,
                        contentColor = clay.textPrimary,
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("duplicate_keep_both_button")
                    ) {
                        Text("Keep Both", style = MaterialTheme.typography.labelLarge)
                    }
                    ClayCapsuleButton(
                        onClick = { onResolve(DuplicateImportResolution.REPLACE) },
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary,
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("duplicate_replace_button")
                    ) {
                        Text("Replace", style = MaterialTheme.typography.labelLarge)
                    }
                }
                TextButton(
                    onClick = { onResolve(DuplicateImportResolution.CANCEL) },
                    modifier = Modifier.align(Alignment.End)
                ) {
                    Text("Cancel")
                }
            }
        }
    )
}

@Composable
fun RenameProjectDialog(
    project: WebProjectEntity,
    onDismiss: () -> Unit,
    onConfirm: (String) -> Unit
) {
    val clay = rememberClayPalette()
    var nameInput by remember(project.id) { mutableStateOf(project.name) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = clay.surface,
        shape = RoundedCornerShape(28.dp),
        title = { Text("Rename Project", color = clay.textPrimary) },
        text = {
            ClaySunkenTextField(
                value = nameInput,
                onValueChange = { nameInput = it },
                placeholder = "Project Name",
                cornerRadius = 18.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("rename_project_input")
            )
        },
        confirmButton = {
            ClayCapsuleButton(
                onClick = {
                    val trimmed = nameInput.trim()
                    if (trimmed.isNotBlank()) onConfirm(trimmed)
                },
                enabled = nameInput.isNotBlank(),
                contentPadding = PaddingValues(horizontal = 18.dp, vertical = 10.dp),
                modifier = Modifier.testTag("rename_project_confirm")
            ) {
                Text("Save", style = MaterialTheme.typography.labelLarge)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

// ==================== GLOBAL COMMAND PALETTE ====================

private enum class PaletteFilter(val label: String) {
    ALL("All"),
    PROJECTS("Projects"),
    FILES("Files"),
    SETTINGS("Settings"),
    ACTIONS("Actions")
}

private data class PaletteFileHit(
    val project: WebProjectEntity,
    val relativePath: String,
    val sizeBytes: Long
)

private data class PaletteSettingEntry(
    val title: String,
    val subtitle: String,
    val keywords: String
)

private data class PaletteActionEntry(
    val id: String,
    val title: String,
    val subtitle: String,
    val icon: ImageVector,
    val badgeColor: Color
)

@Composable
fun CommandPaletteModal(
    projects: List<WebProjectEntity>,
    preferences: WebNestPreferences,
    serverStatus: LocalServerStatus,
    fileManager: ProjectFileManager,
    onDismiss: () -> Unit,
    onOpenWorkspace: (WebProjectEntity) -> Unit,
    onLaunchProject: (WebProjectEntity) -> Unit,
    onOpenFileInEditor: (WebProjectEntity, String) -> Unit,
    onNavigateTab: (WebNestTab) -> Unit,
    onTriggerImportZip: () -> Unit,
    onTriggerNewProject: () -> Unit,
    onOpenEditorTab: () -> Unit = {},
    onToggleServer: (Boolean) -> Unit,
    onOpenRecycleBin: () -> Unit,
    onOpenBackupExport: () -> Unit
) {
    val clay = rememberClayPalette()
    var query by remember { mutableStateOf("") }
    var filter by remember { mutableStateOf(PaletteFilter.ALL) }
    var fileHits by remember { mutableStateOf<List<PaletteFileHit>>(emptyList()) }
    var isScanningFiles by remember { mutableStateOf(false) }

    BackHandler(onBack = onDismiss)

    val settingsCatalog = remember {
        listOf(
            PaletteSettingEntry("Appearance & Theme", "Dark/light mode, accent color, fonts", "theme color dark light font scale"),
            PaletteSettingEntry("Projects & Sandbox", "Grid columns, icon style, offline sandbox", "grid icon badge js storage offline"),
            PaletteSettingEntry("Privacy & App Lock", "PIN, password, biometric, auto lock", "lock pin password biometric recents"),
            PaletteSettingEntry("Storage & History", "Version snapshots & Recycle Bin", "storage history snapshots trash bin"),
            PaletteSettingEntry("Backup & Restore", "Full ZIP archive & backup reminders", "backup restore export archive reminder"),
            PaletteSettingEntry("Local Server Config", "Port, LAN Wi-Fi sharing, auto-start", "server port lan wifi live reload")
        )
    }

    val actionsCatalog = remember(serverStatus.isRunning, clay) {
        listOf(
            PaletteActionEntry("open_editor", "Open Code Editor", "Jump to Playground & multi-file Project IDE", Icons.Filled.Code, clay.mint),
            PaletteActionEntry("new_project", "New Project / GitHub / AI Paste", "Import ZIP, GitHub repo, or AI Paste", Icons.Filled.Add, clay.periwinkle),
            PaletteActionEntry("import_zip", "Import ZIP Archive", "Pick a local .zip web archive", Icons.Filled.FolderZip, clay.mint),
            PaletteActionEntry(
                "toggle_server",
                if (serverStatus.isRunning) "Stop Local HTTP Server" else "Start Local HTTP Server",
                if (serverStatus.isRunning) "Running on port ${serverStatus.port}" else "Serve projects on localhost:${preferences.serverPort}",
                Icons.Filled.Dns,
                clay.sky
            ),
            PaletteActionEntry("open_backup", "Create Backup ZIP", "Back up projects and settings", Icons.Filled.Backup, clay.sand),
            PaletteActionEntry("open_trash", "Open Recycle Bin", "Restore or purge deleted projects & files", Icons.Filled.RestoreFromTrash, clay.rose)
        )
    }

    // Debounced file scan across all projects on IO dispatcher
    LaunchedEffect(query, projects, filter) {
        val q = query.trim()
        if (q.isBlank() && filter != PaletteFilter.FILES) {
            fileHits = emptyList()
            isScanningFiles = false
            return@LaunchedEffect
        }
        if (filter == PaletteFilter.PROJECTS || filter == PaletteFilter.SETTINGS || filter == PaletteFilter.ACTIONS) {
            fileHits = emptyList()
            return@LaunchedEffect
        }
        isScanningFiles = true
        if (q.isNotBlank()) delay(140)
        val scanned = withContext(Dispatchers.IO) {
            val results = mutableListOf<PaletteFileHit>()
            for (proj in projects) {
                val root = fileManager.getProjectDir(proj.id)
                if (!root.exists()) continue
                val walk = root.walkTopDown()
                    .filter { it.isFile }
                    .iterator()
                while (walk.hasNext() && results.size < 36) {
                    val f = walk.next()
                    val rel = f.relativeTo(root).invariantSeparatorsPath
                    if (rel.startsWith(".webnest")) continue
                    if (q.isBlank() || rel.contains(q, ignoreCase = true)) {
                        results.add(PaletteFileHit(proj, rel, f.length()))
                    }
                }
                if (results.size >= 36) break
            }
            results
        }
        fileHits = scanned
        isScanningFiles = false
    }

    val q = query.trim()
    val matchedProjects = remember(projects, q, filter) {
        if (filter != PaletteFilter.ALL && filter != PaletteFilter.PROJECTS) emptyList()
        else projects.filter {
            q.isBlank() ||
                it.name.contains(q, true) ||
                it.category.contains(q, true) ||
                it.tags.contains(q, true) ||
                it.collections.contains(q, true)
        }.take(20)
    }

    val matchedSettings = remember(settingsCatalog, q, filter) {
        if (filter != PaletteFilter.ALL && filter != PaletteFilter.SETTINGS) emptyList()
        else settingsCatalog.filter {
            q.isBlank() ||
                it.title.contains(q, true) ||
                it.subtitle.contains(q, true) ||
                it.keywords.contains(q, true)
        }
    }

    val matchedActions = remember(actionsCatalog, q, filter) {
        if (filter != PaletteFilter.ALL && filter != PaletteFilter.ACTIONS) emptyList()
        else actionsCatalog.filter {
            q.isBlank() ||
                it.title.contains(q, true) ||
                it.subtitle.contains(q, true)
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(clay.background)
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .testTag("command_palette_modal")
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Command Palette",
                    style = MaterialTheme.typography.headlineMedium,
                    color = clay.textPrimary
                )
                ClayCircularIconButton(
                    onClick = onDismiss,
                    icon = Icons.Filled.Close,
                    contentDescription = "Close palette",
                    size = 40.dp
                )
            }

            ClaySunkenTextField(
                value = query,
                onValueChange = { query = it },
                placeholder = "Search projects, files, settings, actions...",
                leadingIcon = {
                    Icon(Icons.Filled.Search, contentDescription = null, tint = clay.textSecondary, modifier = Modifier.size(20.dp))
                },
                trailingIcon = if (query.isNotEmpty()) {
                    {
                        IconButton(onClick = { query = "" }, modifier = Modifier.size(28.dp)) {
                            Icon(Icons.Filled.Clear, contentDescription = "Clear", tint = clay.textSecondary, modifier = Modifier.size(18.dp))
                        }
                    }
                } else null,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("command_palette_input")
            )

            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(
                    items = PaletteFilter.entries,
                    key = { it.name },
                    contentType = { "palette_filter" }
                ) { item ->
                    ClayCapsuleChip(
                        selected = filter == item,
                        onClick = { filter = item },
                        label = item.label
                    )
                }
            }

            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                contentPadding = PaddingValues(bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (matchedActions.isNotEmpty()) {
                    item {
                        Text(
                            text = "Actions",
                            style = MaterialTheme.typography.labelLarge,
                            color = clay.textSecondary
                        )
                    }
                    items(matchedActions, key = { "act_${it.id}" }) { action ->
                        ClayCard(
                            cornerRadius = 22.dp,
                            elevation = 4.dp,
                            onClick = {
                                onDismiss()
                                when (action.id) {
                                    "open_editor" -> onOpenEditorTab()
                                    "new_project" -> onTriggerNewProject()
                                    "import_zip" -> onTriggerImportZip()
                                    "toggle_server" -> onToggleServer(!serverStatus.isRunning)
                                    "open_backup" -> onOpenBackupExport()
                                    "open_trash" -> onOpenRecycleBin()
                                }
                            },
                            contentPadding = PaddingValues(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                ClayIconBadge(
                                    icon = action.icon,
                                    containerColor = action.badgeColor,
                                    size = 38.dp,
                                    iconSize = 18.dp,
                                    cornerRadius = 14.dp
                                )
                                Spacer(modifier = Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(action.title, style = MaterialTheme.typography.titleSmall, color = clay.textPrimary)
                                    Text(action.subtitle, style = MaterialTheme.typography.bodySmall, color = clay.textSecondary)
                                }
                            }
                        }
                    }
                }

                if (matchedProjects.isNotEmpty()) {
                    item {
                        Text(
                            text = "Projects (${matchedProjects.size})",
                            style = MaterialTheme.typography.labelLarge,
                            color = clay.textSecondary
                        )
                    }
                    items(matchedProjects, key = { "proj_${it.id}" }) { project ->
                        ClayCard(
                            cornerRadius = 22.dp,
                            elevation = 4.dp,
                            onClick = {
                                onDismiss()
                                onOpenWorkspace(project)
                            },
                            contentPadding = PaddingValues(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                ProjectAppIcon(
                                    project = project,
                                    iconShape = preferences.iconShape,
                                    sizeDp = 40,
                                    showBadges = false
                                )
                                Spacer(modifier = Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = project.name,
                                        style = MaterialTheme.typography.titleSmall,
                                        color = clay.textPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "${project.category} • ${formatBytes(project.storageBytes)}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = clay.textSecondary
                                    )
                                }
                                ClayCircularIconButton(
                                    onClick = {
                                        onDismiss()
                                        onLaunchProject(project)
                                    },
                                    icon = Icons.Filled.PlayArrow,
                                    contentDescription = "Run ${project.name}",
                                    containerColor = clay.mint,
                                    size = 36.dp
                                )
                            }
                        }
                    }
                }

                if (filter == PaletteFilter.ALL || filter == PaletteFilter.FILES) {
                    if (isScanningFiles) {
                        item {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                modifier = Modifier.padding(vertical = 8.dp)
                            ) {
                                CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                                Text("Scanning project files...", style = MaterialTheme.typography.bodySmall, color = clay.textSecondary)
                            }
                        }
                    } else if (fileHits.isNotEmpty()) {
                        item {
                            Text(
                                text = "Files (${fileHits.size})",
                                style = MaterialTheme.typography.labelLarge,
                                color = clay.textSecondary
                            )
                        }
                        items(fileHits, key = { "file_${it.project.id}_${it.relativePath}" }) { hit ->
                            ClayCard(
                                cornerRadius = 20.dp,
                                elevation = 3.dp,
                                onClick = {
                                    onDismiss()
                                    onOpenFileInEditor(hit.project, hit.relativePath)
                                },
                                contentPadding = PaddingValues(12.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    ClayIconBadge(
                                        icon = Icons.Filled.InsertDriveFile,
                                        containerColor = clay.lilac,
                                        size = 36.dp,
                                        iconSize = 18.dp,
                                        cornerRadius = 12.dp
                                    )
                                    Spacer(modifier = Modifier.width(12.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = hit.relativePath,
                                            fontFamily = JetBrainsMonoFamily,
                                            style = MaterialTheme.typography.labelLarge,
                                            color = clay.textPrimary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = "${hit.project.name} • ${formatBytes(hit.sizeBytes)}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = clay.textSecondary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    Icon(Icons.Filled.Code, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                                }
                            }
                        }
                    }
                }

                if (matchedSettings.isNotEmpty()) {
                    item {
                        Text(
                            text = "Settings",
                            style = MaterialTheme.typography.labelLarge,
                            color = clay.textSecondary
                        )
                    }
                    items(matchedSettings, key = { "set_${it.title}" }) { entry ->
                        ClayCard(
                            cornerRadius = 20.dp,
                            elevation = 3.dp,
                            onClick = {
                                onDismiss()
                                onNavigateTab(WebNestTab.SETTINGS)
                            },
                            contentPadding = PaddingValues(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                ClayIconBadge(
                                    icon = Icons.Filled.Settings,
                                    containerColor = clay.peach,
                                    size = 36.dp,
                                    iconSize = 18.dp,
                                    cornerRadius = 12.dp
                                )
                                Spacer(modifier = Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(entry.title, style = MaterialTheme.typography.titleSmall, color = clay.textPrimary)
                                    Text(entry.subtitle, style = MaterialTheme.typography.bodySmall, color = clay.textSecondary)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

// ==================== IMAGE OPTIMIZER SHEET ====================

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ImageOptimizerSheet(
    project: WebProjectEntity,
    images: List<ProjectImageAsset>,
    isOptimizing: Boolean,
    lastResults: List<ImageOptimizeResult>,
    onDismiss: () -> Unit,
    onOptimizeOne: (relativePath: String, quality: Int) -> Unit,
    onOptimizeAllLarge: (quality: Int) -> Unit
) {
    val clay = rememberClayPalette()
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var quality by remember { mutableIntStateOf(82) }
    val resultsMap = remember(lastResults) { lastResults.associateBy { it.newRelativePath } }
    val largeCount = remember(images) { images.count { it.sizeBytes >= 80L * 1024L } }
    val totalImageBytes = remember(images) { images.sumOf { it.sizeBytes } }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = clay.background,
        shape = RoundedCornerShape(topStart = 32.dp, topEnd = 32.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 8.dp)
                .testTag("image_optimizer_sheet"),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Image Optimizer",
                        style = MaterialTheme.typography.headlineMedium,
                        color = clay.textPrimary
                    )
                    Text(
                        text = "${images.size} images • ${formatBytes(totalImageBytes)} total • Auto-snapshot before compress",
                        style = MaterialTheme.typography.bodySmall,
                        color = clay.textSecondary
                    )
                }
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Filled.Close, contentDescription = "Close", tint = clay.textSecondary)
                }
            }

            // Quality Presets
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(65 to "Compact 65%", 82 to "Balanced 82%", 90 to "High 90%").forEach { (qVal, label) ->
                    ClayCapsuleChip(
                        selected = quality == qVal,
                        onClick = { quality = qVal },
                        label = label
                    )
                }
            }

            ClayCapsuleButton(
                onClick = { onOptimizeAllLarge(quality) },
                enabled = !isOptimizing && largeCount > 0,
                containerColor = clay.peach,
                contentColor = clay.textPrimary,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("optimize_all_large_images_button")
            ) {
                if (isOptimizing) {
                    CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Converting to WebP...", style = MaterialTheme.typography.labelLarge)
                } else {
                    Icon(Icons.Filled.Compress, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = if (largeCount > 0) "Optimize $largeCount Large Images (>80 KB) to WebP" else "No Images > 80 KB",
                        style = MaterialTheme.typography.labelLarge
                    )
                }
            }

            if (lastResults.isNotEmpty()) {
                val savedTotal = lastResults.sumOf { it.savedBytes.coerceAtLeast(0L) }
                ClayCard(
                    containerColor = clay.mint,
                    cornerRadius = 20.dp,
                    elevation = 2.dp,
                    contentPadding = PaddingValues(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "Last run processed ${lastResults.size} image(s) • Saved ${formatBytes(savedTotal)}",
                        style = MaterialTheme.typography.labelLarge,
                        color = clay.textPrimary
                    )
                }
            }

            if (images.isEmpty()) {
                ClayCard(
                    cornerRadius = 24.dp,
                    contentPadding = PaddingValues(18.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "No PNG, JPEG, BMP, or WebP images found in \"${project.name}\".",
                        style = MaterialTheme.typography.bodyMedium,
                        color = clay.textSecondary
                    )
                }
            } else {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 360.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    contentPadding = PaddingValues(bottom = 20.dp)
                ) {
                    items(images, key = { it.relativePath }) { asset ->
                        val res = resultsMap[asset.relativePath]
                        val isLarge = asset.sizeBytes >= 80L * 1024L
                        ClayCard(
                            containerColor = if (isLarge) clay.sand else clay.surface,
                            cornerRadius = 22.dp,
                            elevation = 3.dp,
                            contentPadding = PaddingValues(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                ClayIconBadge(
                                    icon = Icons.Filled.Image,
                                    containerColor = clay.surface,
                                    size = 38.dp,
                                    iconSize = 18.dp,
                                    cornerRadius = 12.dp
                                )
                                Spacer(modifier = Modifier.width(10.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = asset.relativePath,
                                        fontFamily = JetBrainsMonoFamily,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = clay.textPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    val dimLabel = if (asset.width > 0 && asset.height > 0) "${asset.width}×${asset.height} • " else ""
                                    val sizeLine = if (res != null && res.savedBytes > 0L) {
                                        "${formatBytes(res.beforeBytes)} -> ${formatBytes(res.afterBytes)} (-${formatBytes(res.savedBytes)})"
                                    } else {
                                        "$dimLabel${formatBytes(asset.sizeBytes)} (${asset.extension.uppercase()})"
                                    }
                                    Text(
                                        text = sizeLine,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = if (res != null && res.savedBytes > 0L) Color(0xFF15803D) else clay.textSecondary
                                    )
                                }
                                Spacer(modifier = Modifier.width(8.dp))
                                ClayCapsuleButton(
                                    onClick = { onOptimizeOne(asset.relativePath, quality) },
                                    enabled = !isOptimizing,
                                    containerColor = clay.periwinkle,
                                    contentColor = clay.textPrimary,
                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp)
                                ) {
                                    Text("WebP", style = MaterialTheme.typography.labelMedium)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

// ==================== SCREENSHOT PREVIEW SHEET ====================

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ScreenshotPreviewSheet(
    bitmap: Bitmap,
    project: WebProjectEntity,
    onDismiss: () -> Unit,
    onSaveToGallery: () -> Unit,
    onShare: () -> Unit,
    onUseAsCover: (() -> Unit)?
) {
    val clay = rememberClayPalette()
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val imageBitmap = remember(bitmap) { bitmap.asImageBitmap() }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = clay.background,
        shape = RoundedCornerShape(topStart = 32.dp, topEnd = 32.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 8.dp)
                .testTag("screenshot_preview_sheet"),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Screenshot Ready", style = MaterialTheme.typography.headlineMedium, color = clay.textPrimary)
                    Text(
                        text = "${bitmap.width}×${bitmap.height}px • ${project.name}",
                        style = MaterialTheme.typography.bodySmall,
                        color = clay.textSecondary
                    )
                }
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Filled.Close, contentDescription = "Close", tint = clay.textSecondary)
                }
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 160.dp, max = 360.dp)
                    .clayRaised(
                        surfaceColor = clay.surface,
                        highlightColor = clay.highlightShadow,
                        shadowColor = clay.dropShadow,
                        cornerRadius = 24.dp,
                        elevation = 5.dp,
                        isDark = clay.isDark
                    )
                    .clip(RoundedCornerShape(24.dp)),
                contentAlignment = Alignment.Center
            ) {
                Image(
                    bitmap = imageBitmap,
                    contentDescription = "Captured screenshot",
                    contentScale = ContentScale.Fit,
                    modifier = Modifier.fillMaxWidth()
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                ClayCapsuleButton(
                    onClick = onSaveToGallery,
                    containerColor = clay.mint,
                    contentColor = clay.textPrimary,
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Filled.SaveAlt, contentDescription = null, modifier = Modifier.size(17.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Save Gallery", style = MaterialTheme.typography.labelLarge)
                }
                ClayCapsuleButton(
                    onClick = onShare,
                    containerColor = clay.periwinkle,
                    contentColor = clay.textPrimary,
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Filled.Share, contentDescription = null, modifier = Modifier.size(17.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Share", style = MaterialTheme.typography.labelLarge)
                }
            }

            if (onUseAsCover != null) {
                ClayCapsuleButton(
                    onClick = onUseAsCover,
                    containerColor = clay.lilac,
                    contentColor = clay.textPrimary,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Filled.Wallpaper, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Use as Project Cover", style = MaterialTheme.typography.labelLarge)
                }
            }

            Spacer(modifier = Modifier.height(18.dp))
        }
    }
}

// ==================== BACKUP EXPORT / RESTORE PREVIEW / SUMMARY ====================

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BackupExportSheet(
    projects: List<WebProjectEntity>,
    preferences: WebNestPreferences,
    onDismiss: () -> Unit,
    onProceedCreateDocument: (selectedIds: Set<String>?, includeSettings: Boolean) -> Unit
) {
    val clay = rememberClayPalette()
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var includeAllProjects by remember { mutableStateOf(true) }
    var includeSettings by remember { mutableStateOf(true) }
    val selectedMap = remember(projects) {
        mutableStateMapOf<String, Boolean>().apply {
            projects.forEach { put(it.id, true) }
        }
    }

    val chosenCount = if (includeAllProjects) projects.size else projects.count { selectedMap[it.id] == true }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = clay.background,
        shape = RoundedCornerShape(topStart = 32.dp, topEnd = 32.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 8.dp)
                .testTag("backup_export_sheet"),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Create Backup", style = MaterialTheme.typography.headlineMedium, color = clay.textPrimary)
                    val lastText = if (preferences.lastBackupAt > 0L) {
                        "Last backup: ${formatShortDate(preferences.lastBackupAt)} • ${formatBytes(preferences.lastBackupSizeBytes)}"
                    } else {
                        "No previous backup recorded"
                    }
                    Text(lastText, style = MaterialTheme.typography.bodySmall, color = clay.textSecondary)
                }
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Filled.Close, contentDescription = "Close", tint = clay.textSecondary)
                }
            }

            ClayGroupContainer(contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp)) {
                ClayToggleRow(
                    title = "Include All Projects (${projects.size})",
                    subtitle = "Disable to select specific projects",
                    checked = includeAllProjects,
                    onCheckedChange = { includeAllProjects = it }
                )
                HorizontalDivider(color = clay.divider)
                ClayToggleRow(
                    title = "Include App & Editor Settings",
                    subtitle = "Save theme, layout, tags and non-secret server preferences",
                    checked = includeSettings,
                    onCheckedChange = { includeSettings = it }
                )
            }

            if (!includeAllProjects) {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 220.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(projects, key = { it.id }) { proj ->
                        val checked = selectedMap[proj.id] == true
                        ClayCard(
                            cornerRadius = 18.dp,
                            elevation = 2.dp,
                            onClick = { selectedMap[proj.id] = !checked },
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Checkbox(checked = checked, onCheckedChange = { selectedMap[proj.id] = it })
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(proj.name, style = MaterialTheme.typography.titleSmall, color = clay.textPrimary)
                                    Text(
                                        text = "${proj.category} • ${formatBytes(proj.storageBytes)}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = clay.textSecondary
                                    )
                                }
                            }
                        }
                    }
                }
            }

            ClayCapsuleButton(
                onClick = {
                    val chosenIds = if (includeAllProjects) null else projects.filter { selectedMap[it.id] == true }.map { it.id }.toSet()
                    onProceedCreateDocument(chosenIds, includeSettings)
                },
                enabled = chosenCount > 0 || includeSettings,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("confirm_export_backup_sheet_button")
            ) {
                Icon(Icons.Filled.Backup, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text("Choose Destination ($chosenCount projects)", style = MaterialTheme.typography.labelLarge)
            }

            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BackupRestorePreviewSheet(
    preview: BackupPreviewInfo,
    onDismiss: () -> Unit,
    onConfirmRestore: (mode: BackupRestoreMode, restoreSettings: Boolean) -> Unit
) {
    val clay = rememberClayPalette()
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var restoreMode by remember { mutableStateOf(BackupRestoreMode.MERGE) }
    var restoreSettings by remember { mutableStateOf(preview.hasSettings) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = clay.background,
        shape = RoundedCornerShape(topStart = 32.dp, topEnd = 32.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 8.dp)
                .testTag("backup_restore_preview_sheet"),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Backup Preview", style = MaterialTheme.typography.headlineMedium, color = clay.textPrimary)
                    val dateLabel = if (preview.exportedAt > 0L) formatShortDate(preview.exportedAt) else "Unknown date"
                    Text(
                        text = "$dateLabel • ${formatBytes(preview.archiveSizeBytes)} • ${preview.projects.size} projects",
                        style = MaterialTheme.typography.bodySmall,
                        color = clay.textSecondary
                    )
                }
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Filled.Close, contentDescription = "Close", tint = clay.textSecondary)
                }
            }

            ClaySegmentedControl(
                items = BackupRestoreMode.entries,
                selectedItem = restoreMode,
                onSelect = { restoreMode = it },
                labelProvider = { if (it == BackupRestoreMode.MERGE) "Merge" else "Replace All" },
                modifier = Modifier.fillMaxWidth()
            )

            ClayCard(
                containerColor = if (restoreMode == BackupRestoreMode.REPLACE) clay.rose else clay.periwinkle,
                cornerRadius = 20.dp,
                elevation = 2.dp,
                contentPadding = PaddingValues(12.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = if (restoreMode == BackupRestoreMode.REPLACE) Icons.Filled.WarningAmber else Icons.Filled.CheckCircle,
                        contentDescription = null,
                        tint = if (restoreMode == BackupRestoreMode.REPLACE) MaterialTheme.colorScheme.error else clay.textPrimary,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = if (restoreMode == BackupRestoreMode.REPLACE) {
                            "Replace deletes current projects before restoring this backup."
                        } else {
                            "Merge adds new projects and updates ${preview.conflictingIds.size} matching project(s)."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = clay.textPrimary
                    )
                }
            }

            if (preview.hasSettings) {
                ClayGroupContainer(contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp)) {
                    ClayToggleRow(
                        title = "Restore App & Editor Settings",
                        subtitle = "Apply theme, accent, server preferences from backup",
                        checked = restoreSettings,
                        onCheckedChange = { restoreSettings = it }
                    )
                }
            }

            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 220.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(preview.projects, key = { it.id }) { proj ->
                    val isUpdate = proj.id in preview.conflictingIds
                    ClayCard(
                        cornerRadius = 18.dp,
                        elevation = 2.dp,
                        contentPadding = PaddingValues(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(proj.name, style = MaterialTheme.typography.titleSmall, color = clay.textPrimary)
                                Text(
                                    text = "${proj.category} • ${formatBytes(proj.storageBytes)}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = clay.textSecondary
                                )
                            }
                            Text(
                                text = if (isUpdate) "Update" else "Add",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }
            }

            ClayCapsuleButton(
                onClick = { onConfirmRestore(restoreMode, restoreSettings) },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("confirm_restore_backup_button")
            ) {
                Text("Restore Backup", style = MaterialTheme.typography.labelLarge)
            }

            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}

@Composable
fun BackupRestoreSummaryDialog(
    summary: BackupRestoreResult,
    onDismiss: () -> Unit
) {
    val clay = rememberClayPalette()
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = clay.surface,
        shape = RoundedCornerShape(28.dp),
        title = { Text("Restore Complete", color = clay.textPrimary) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Added projects: ${summary.addedCount}", color = clay.textPrimary)
                Text("Updated projects: ${summary.updatedCount}", color = clay.textPrimary)
                if (summary.removedCount > 0) {
                    Text("Replaced/removed projects: ${summary.removedCount}", color = clay.textSecondary)
                }
                Text(
                    text = if (summary.settingsRestored) "Settings restored: Yes" else "Settings restored: No",
                    color = clay.textSecondary
                )
            }
        },
        confirmButton = {
            ClayCapsuleButton(
                onClick = onDismiss,
                contentPadding = PaddingValues(horizontal = 18.dp, vertical = 10.dp)
            ) {
                Text("Done", style = MaterialTheme.typography.labelLarge)
            }
        }
    )
}
