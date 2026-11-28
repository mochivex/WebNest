package com.example.ui.editor

import android.annotation.SuppressLint
import android.view.ViewGroup
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AddCircleOutline
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.AutoFixHigh
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.CompareArrows
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.CreateNewFolder
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.FindInPage
import androidx.compose.material.icons.filled.FindReplace
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.Fullscreen
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.NoteAdd
import androidx.compose.material.icons.filled.OpenInBrowser
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.SaveAlt
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Splitscreen
import androidx.compose.material.icons.filled.Style
import androidx.compose.material.icons.filled.Terminal
import androidx.compose.material.icons.filled.UploadFile
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.EditorRecentItem
import com.example.data.EditorRecentKind
import com.example.data.WebNestPreferences
import com.example.data.WebProjectEntity
import com.example.engine.CombinedPlaygroundResult
import com.example.engine.LocalProjectChromeClient
import com.example.engine.LocalProjectWebViewClient
import com.example.engine.PlaygroundHtmlHelper
import com.example.engine.ProjectFileManager
import com.example.engine.WebCodeFormatter
import com.example.engine.WebConsoleEntry
import com.example.engine.WebNestConsoleBridge
import com.example.ui.components.ClayCapsuleButton
import com.example.ui.components.ClayCapsuleChip
import com.example.ui.components.ClayCard
import com.example.ui.components.ClayCircularIconButton
import com.example.ui.components.ClayIconBadge
import com.example.ui.components.ClaySegmentedControl
import com.example.ui.components.ClaySunkenTextField
import com.example.ui.components.SectionEmptyPlaceholder
import com.example.ui.components.clayRaised
import com.example.ui.components.formatBytes
import com.example.ui.components.formatRelativeTime
import com.example.ui.components.rememberClayPalette
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.ThemeMode
import com.example.viewmodel.EditorStudioMode
import com.example.viewmodel.EditorViewPane
import com.example.viewmodel.PlaygroundLanguageTab
import com.example.viewmodel.PlaygroundSessionState
import com.example.viewmodel.ProjectEditorSessionState
import com.example.viewmodel.WebNestViewModel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
fun EditorHubScreen(
    viewModel: WebNestViewModel,
    onPickAssetForProject: () -> Unit,
    onExportPlaygroundHtml: () -> Unit,
    onRunFullProjectPreview: (WebProjectEntity) -> Unit,
    modifier: Modifier = Modifier
) {
    val studioMode by viewModel.editorStudioMode.collectAsStateWithLifecycle()
    val playgroundSession by viewModel.playgroundSession.collectAsStateWithLifecycle()
    val projectSession by viewModel.projectEditorSession.collectAsStateWithLifecycle()
    val hasSavedPlayground by viewModel.hasSavedPlaygroundOnDisk.collectAsStateWithLifecycle()
    val preferences by viewModel.preferences.collectAsStateWithLifecycle()
    val allProjects by viewModel.allProjects.collectAsStateWithLifecycle()

    var showTemplatesSheet by remember { mutableStateOf(false) }
    var pendingTemplateForProject by remember { mutableStateOf<WebStarterTemplate?>(null) }
    var showOpenProjectSheet by remember { mutableStateOf(false) }
    var showNewEmptyProjectDialog by remember { mutableStateOf(false) }
    var showAiPasteSheet by remember { mutableStateOf(false) }
    var showEditorSettingsSheet by remember { mutableStateOf(false) }

    Box(modifier = modifier.fillMaxSize()) {
        when (studioMode) {
            EditorStudioMode.HOME -> {
                EditorHomeView(
                    preferences = preferences,
                    hasSavedPlayground = hasSavedPlayground,
                    activeProjectSession = projectSession,
                    onNewPlayground = { viewModel.openNewPlayground() },
                    onResumePlayground = { viewModel.resumePlayground() },
                    onResumeProject = { proj -> viewModel.openCodeEditor(proj, null, null) },
                    onNewEmptyProject = { showNewEmptyProjectDialog = true },
                    onPasteFromAi = { showAiPasteSheet = true },
                    onOpenProject = { showOpenProjectSheet = true },
                    onOpenTemplates = { showTemplatesSheet = true },
                    onOpenRecentItem = { item -> viewModel.openRecentEditorItem(item) },
                    onClearRecents = { viewModel.clearRecentEditorSessions() },
                    onOpenEditorSettings = { showEditorSettingsSheet = true }
                )
            }

            EditorStudioMode.PLAYGROUND -> {
                PlaygroundEditorView(
                    session = playgroundSession,
                    preferences = preferences,
                    viewModel = viewModel,
                    onExportPlaygroundHtml = onExportPlaygroundHtml,
                    onOpenEditorSettings = { showEditorSettingsSheet = true }
                )
            }

            EditorStudioMode.PROJECT -> {
                val active = projectSession
                if (active != null) {
                    ProjectIdeView(
                        session = active,
                        preferences = preferences,
                        viewModel = viewModel,
                        onPickAssetForProject = onPickAssetForProject,
                        onRunFullProjectPreview = onRunFullProjectPreview,
                        onOpenEditorSettings = { showEditorSettingsSheet = true }
                    )
                } else {
                    EditorHomeView(
                        preferences = preferences,
                        hasSavedPlayground = hasSavedPlayground,
                        activeProjectSession = null,
                        onNewPlayground = { viewModel.openNewPlayground() },
                        onResumePlayground = { viewModel.resumePlayground() },
                        onResumeProject = { proj -> viewModel.openCodeEditor(proj, null, null) },
                        onNewEmptyProject = { showNewEmptyProjectDialog = true },
                        onPasteFromAi = { showAiPasteSheet = true },
                        onOpenProject = { showOpenProjectSheet = true },
                        onOpenTemplates = { showTemplatesSheet = true },
                        onOpenRecentItem = { item -> viewModel.openRecentEditorItem(item) },
                        onClearRecents = { viewModel.clearRecentEditorSessions() },
                        onOpenEditorSettings = { showEditorSettingsSheet = true }
                    )
                }
            }
        }
    }

    if (showTemplatesSheet) {
        TemplatesPickerSheet(
            onDismiss = { showTemplatesSheet = false },
            onOpenInPlayground = { tmpl ->
                showTemplatesSheet = false
                viewModel.applyTemplateToPlayground(tmpl)
            },
            onCreateProject = { tmpl ->
                showTemplatesSheet = false
                pendingTemplateForProject = tmpl
            }
        )
    }

    val tmplTarget = pendingTemplateForProject
    if (tmplTarget != null) {
        NewProjectFromEditorDialog(
            title = "Create from Template",
            confirmLabel = "Create & Edit",
            initialName = tmplTarget.title,
            initialCategory = tmplTarget.category,
            onDismiss = { pendingTemplateForProject = null },
            onConfirm = { name, cat ->
                pendingTemplateForProject = null
                viewModel.createProjectFromTemplateAndOpenEditor(tmplTarget, name, cat)
            }
        )
    }

    if (showOpenProjectSheet) {
        OpenProjectPickerSheet(
            projects = allProjects,
            preferences = preferences,
            onDismiss = { showOpenProjectSheet = false },
            onSelectProject = { proj ->
                showOpenProjectSheet = false
                viewModel.openCodeEditor(proj, null, null)
            },
            onCreateNewProject = { showNewEmptyProjectDialog = true }
        )
    }

    if (showNewEmptyProjectDialog) {
        NewProjectFromEditorDialog(
            title = "New Project",
            confirmLabel = "Create & Edit",
            onDismiss = { showNewEmptyProjectDialog = false },
            onConfirm = { name, cat ->
                showNewEmptyProjectDialog = false
                viewModel.createEmptyProjectAndOpenEditor(name, cat)
            }
        )
    }

    if (showAiPasteSheet) {
        AiPasteToEditorSheet(
            onDismiss = { showAiPasteSheet = false },
            onOpenInPlayground = { html, css, js ->
                showAiPasteSheet = false
                viewModel.applyCodeToPlayground(html, css, js)
            },
            onCreateProjectAndEdit = { name, cat, files ->
                showAiPasteSheet = false
                viewModel.createFromAiParsedFiles(
                    name = name,
                    category = cat,
                    files = files,
                    openDirectlyInEditor = true
                )
            }
        )
    }

    if (showEditorSettingsSheet) {
        EditorSettingsSheet(
            preferences = preferences,
            onDismiss = { showEditorSettingsSheet = false },
            onUpdateEditorTheme = { viewModel.setEditorTheme(it) },
            onUpdateEditorFontSize = { viewModel.setEditorFontSize(it) },
            onUpdateEditorFontFamily = { viewModel.setEditorFontFamily(it) },
            onUpdateEditorTabSize = { viewModel.setEditorTabSize(it) },
            onUpdateEditorWordWrap = { viewModel.setEditorWordWrap(it) },
            onUpdateEditorAutoSave = { viewModel.setEditorAutoSave(it) },
            onUpdateEditorLineNumbers = { viewModel.setEditorLineNumbers(it) },
            onUpdateEditorLigatures = { viewModel.setEditorLigatures(it) },
            onUpdateEditorMinimap = { viewModel.setEditorMinimapEnabled(it) },
            onUpdateSplitPreview = { viewModel.setEditorSplitPreviewEnabled(it) },
            onUpdateLiveReload = { viewModel.setLiveReloadEnabled(it) }
        )
    }
}

// ==================== EDITOR HOME ====================

@Composable
private fun EditorHomeView(
    preferences: WebNestPreferences,
    hasSavedPlayground: Boolean,
    activeProjectSession: ProjectEditorSessionState?,
    onNewPlayground: () -> Unit,
    onResumePlayground: () -> Unit,
    onResumeProject: (WebProjectEntity) -> Unit,
    onNewEmptyProject: () -> Unit,
    onPasteFromAi: () -> Unit,
    onOpenProject: () -> Unit,
    onOpenTemplates: () -> Unit,
    onOpenRecentItem: (EditorRecentItem) -> Unit,
    onClearRecents: () -> Unit,
    onOpenEditorSettings: () -> Unit
) {
    val clay = rememberClayPalette()

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("editor_home_screen"),
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Editor",
                        style = MaterialTheme.typography.displayMedium,
                        color = clay.textPrimary
                    )
                    Text(
                        text = "Playground & Multi-file Web IDE",
                        style = MaterialTheme.typography.bodySmall,
                        color = clay.textSecondary
                    )
                }
                ClayCircularIconButton(
                    onClick = onOpenEditorSettings,
                    icon = Icons.Filled.Settings,
                    contentDescription = "Editor settings",
                    containerColor = clay.surface,
                    size = 44.dp
                )
            }
        }

        // Hero Studio Card
        item {
            ClayCard(
                containerColor = clay.periwinkle,
                cornerRadius = 30.dp,
                elevation = 6.dp,
                contentPadding = PaddingValues(20.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    ClayIconBadge(
                        icon = Icons.Filled.Code,
                        containerColor = clay.surface,
                        iconTint = MaterialTheme.colorScheme.primary,
                        size = 48.dp,
                        iconSize = 24.dp,
                        cornerRadius = 16.dp
                    )
                    if (activeProjectSession != null) {
                        ClayCapsuleChip(
                            selected = true,
                            onClick = { onResumeProject(activeProjectSession.project) },
                            label = "Resume ${activeProjectSession.project.name}"
                        )
                    } else if (hasSavedPlayground) {
                        ClayCapsuleChip(
                            selected = true,
                            onClick = onResumePlayground,
                            label = "Resume Playground"
                        )
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))
                Text(
                    text = "Build with live feedback",
                    style = MaterialTheme.typography.titleLarge,
                    color = clay.textPrimary
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "Syntax highlighting, Emmet Tab expansion, HTML auto-close tags, split live preview, and console debugging.",
                    style = MaterialTheme.typography.bodySmall,
                    color = clay.textPrimary.copy(alpha = 0.8f)
                )
                Spacer(modifier = Modifier.height(16.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    ClayCapsuleButton(
                        onClick = onNewPlayground,
                        modifier = Modifier
                            .weight(1.1f)
                            .testTag("editor_new_playground_button")
                    ) {
                        Icon(Icons.Filled.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("New Playground", style = MaterialTheme.typography.labelLarge, maxLines = 1)
                    }
                    ClayCapsuleButton(
                        onClick = onNewEmptyProject,
                        containerColor = clay.surface,
                        contentColor = clay.textPrimary,
                        modifier = Modifier
                            .weight(0.9f)
                            .testTag("editor_new_project_button")
                    ) {
                        Icon(Icons.Filled.AddCircleOutline, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("New Project", style = MaterialTheme.typography.labelLarge, maxLines = 1)
                    }
                }
            }
        }

        // Quick Action Pastel Tiles Row
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                EditorQuickTile(
                    title = "Paste AI",
                    subtitle = "Extract code",
                    icon = Icons.Filled.AutoAwesome,
                    containerColor = clay.lilac,
                    onClick = onPasteFromAi,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("editor_tile_paste_ai")
                )
                EditorQuickTile(
                    title = "Open Project",
                    subtitle = "Browse files",
                    icon = Icons.Filled.FolderOpen,
                    containerColor = clay.mint,
                    onClick = onOpenProject,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("editor_tile_open_project")
                )
                EditorQuickTile(
                    title = "Templates",
                    subtitle = "Starter kits",
                    icon = Icons.Filled.Style,
                    containerColor = clay.peach,
                    onClick = onOpenTemplates,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("editor_tile_templates")
                )
            }
        }

        // Recent Header
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Recent",
                    style = MaterialTheme.typography.titleMedium,
                    color = clay.textPrimary
                )
                if (preferences.recentEditorSessions.isNotEmpty()) {
                    TextButton(onClick = onClearRecents) {
                        Text("Clear", style = MaterialTheme.typography.labelMedium)
                    }
                }
            }
        }

        if (preferences.recentEditorSessions.isEmpty()) {
            item {
                SectionEmptyPlaceholder(
                    icon = Icons.Filled.History,
                    message = "No recent editing sessions yet. Start a New Playground or open a project file to jump right back in later.",
                    badgeColor = clay.sky,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        } else {
            items(preferences.recentEditorSessions, key = { it.id }) { item ->
                val icon = when (item.kind) {
                    EditorRecentKind.PLAYGROUND -> Icons.Filled.Terminal
                    EditorRecentKind.PROJECT -> Icons.Filled.Folder
                    EditorRecentKind.PROJECT_FILE -> Icons.Filled.Description
                }
                val badgeBg = when (item.kind) {
                    EditorRecentKind.PLAYGROUND -> clay.sky
                    EditorRecentKind.PROJECT -> clay.periwinkle
                    EditorRecentKind.PROJECT_FILE -> clay.mint
                }
                ClayCard(
                    cornerRadius = 24.dp,
                    elevation = 4.dp,
                    onClick = { onOpenRecentItem(item) },
                    contentPadding = PaddingValues(14.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        ClayIconBadge(
                            icon = icon,
                            containerColor = badgeBg,
                            size = 42.dp,
                            iconSize = 20.dp,
                            cornerRadius = 14.dp
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = item.title,
                                style = MaterialTheme.typography.titleSmall,
                                color = clay.textPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "${item.subtitle} • ${formatRelativeTime(item.lastEditedAt)}",
                                style = MaterialTheme.typography.bodySmall,
                                color = clay.textSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Icon(
                            imageVector = Icons.Filled.Code,
                            contentDescription = "Resume",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }
        }

        item { Spacer(modifier = Modifier.height(16.dp)) }
    }
}

@Composable
private fun EditorQuickTile(
    title: String,
    subtitle: String,
    icon: ImageVector,
    containerColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val clay = rememberClayPalette()
    ClayCard(
        containerColor = containerColor,
        cornerRadius = 24.dp,
        elevation = 5.dp,
        onClick = onClick,
        contentPadding = PaddingValues(12.dp),
        modifier = modifier
    ) {
        ClayIconBadge(
            icon = icon,
            containerColor = clay.surface,
            size = 38.dp,
            iconSize = 19.dp,
            cornerRadius = 13.dp
        )
        Spacer(modifier = Modifier.height(10.dp))
        Text(
            text = title,
            style = MaterialTheme.typography.titleSmall,
            color = clay.textPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Text(
            text = subtitle,
            style = MaterialTheme.typography.labelSmall,
            color = clay.textPrimary.copy(alpha = 0.76f),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

// ==================== PLAYGROUND MODE ====================

@SuppressLint("SetJavaScriptEnabled")
@Composable
private fun PlaygroundEditorView(
    session: PlaygroundSessionState,
    preferences: WebNestPreferences,
    viewModel: WebNestViewModel,
    onExportPlaygroundHtml: () -> Unit,
    onOpenEditorSettings: () -> Unit
) {
    val clay = rememberClayPalette()
    val context = LocalContext.current
    val density = LocalDensity.current
    val isImeVisible = WindowInsets.ime.getBottom(density) > 0
    val isAppDark = when (preferences.themeMode) {
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
    }

    val controller = remember { SoraEditorController() }
    val consoleLogs = remember { mutableStateListOf<WebConsoleEntry>() }
    var playgroundWebView by remember { mutableStateOf<WebView?>(null) }
    var lastCombined by remember { mutableStateOf<CombinedPlaygroundResult?>(null) }
    var lastExecutedNonce by remember { mutableIntStateOf(-1) }
    var lastRenderedSignature by remember { mutableStateOf<String?>(null) }
    var wasPreviewVisible by remember { mutableStateOf(false) }

    var showMoreMenu by remember { mutableStateOf(false) }
    var showFindReplace by remember { mutableStateOf(false) }
    var findQuery by remember { mutableStateOf("") }
    var replaceQuery by remember { mutableStateOf("") }
    var caseSensitive by remember { mutableStateOf(false) }
    var wholeWord by remember { mutableStateOf(false) }
    var useRegex by remember { mutableStateOf(false) }

    var showGoToLine by remember { mutableStateOf(false) }
    var showDiffSheet by remember { mutableStateOf(false) }
    var showConsoleSheet by remember { mutableStateOf(false) }
    var showSaveProjectDialog by remember { mutableStateOf(false) }
    var showClearConfirm by remember { mutableStateOf(false) }

    val activeTab = session.activeTab
    val activeBuf = session.bufferFor(activeTab)
    val soraKey = "playground_${activeTab.name}_${activeBuf.revision}"

    fun flushCurrentTabToVm() {
        val ed = controller.editor ?: return
        val c = ed.cursor
        viewModel.flushPlaygroundTabState(
            tab = activeTab,
            content = ed.text.toString(),
            line = c.leftLine + 1,
            col = c.leftColumn + 1,
            selEndLine = c.rightLine + 1,
            selEndCol = c.rightColumn + 1
        )
    }

    fun getOrCreatePlaygroundWebView(): WebView {
        playgroundWebView?.let { return it }
        return WebView(context).apply {
            layoutParams = ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT
            )
            settings.apply {
                javaScriptEnabled = true
                domStorageEnabled = true
                allowFileAccess = false
                allowContentAccess = false
                cacheMode = WebSettings.LOAD_NO_CACHE
            }
            addJavascriptInterface(
                WebNestConsoleBridge(
                    projectId = "playground",
                    onEntry = { entry ->
                        post {
                            if (consoleLogs.size > 150) consoleLogs.removeAt(0)
                            consoleLogs.add(entry)
                        }
                    }
                ),
                LocalProjectWebViewClient.BRIDGE_NAME
            )
            webViewClient = object : WebViewClient() {}
            webChromeClient = LocalProjectChromeClient(
                projectId = "playground",
                onProgressChanged = {},
                onConsoleLogged = { entry ->
                    if (consoleLogs.size > 150) consoleLogs.removeAt(0)
                    consoleLogs.add(entry)
                }
            )
            playgroundWebView = this
        }
    }

    // Destroy the single reused WebView only when leaving PlaygroundEditorView
    DisposableEffect(Unit) {
        onDispose {
            playgroundWebView?.let { wv ->
                runCatching {
                    (wv.parent as? ViewGroup)?.removeView(wv)
                    wv.stopLoading()
                    wv.destroy()
                }
            }
            playgroundWebView = null
        }
    }

    LaunchedEffect(findQuery, caseSensitive, wholeWord, useRegex, showFindReplace) {
        if (showFindReplace && findQuery.isNotEmpty()) {
            controller.search(findQuery, caseSensitive, wholeWord, useRegex)
        } else {
            controller.stopSearch()
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .windowInsetsPadding(WindowInsets.ime.union(WindowInsets.navigationBars))
            .testTag("playground_editor_view")
    ) {
        // Top Toolbar (compacts smoothly while IME is open)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clayRaised(
                    surfaceColor = clay.surface,
                    highlightColor = clay.highlightShadow,
                    shadowColor = clay.dropShadow,
                    cornerRadius = 0.dp,
                    elevation = 3.dp,
                    isDark = clay.isDark
                )
                .padding(
                    horizontal = if (isImeVisible) 4.dp else 6.dp,
                    vertical = if (isImeVisible) 2.dp else 6.dp
                ),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            IconButton(
                onClick = {
                    if (session.activePane == EditorViewPane.PREVIEW) {
                        viewModel.setPlaygroundViewPane(EditorViewPane.CODE)
                    } else {
                        flushCurrentTabToVm()
                        viewModel.openEditorHome()
                    }
                },
                modifier = Modifier.size(if (isImeVisible) 32.dp else 38.dp)
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = if (session.activePane == EditorViewPane.PREVIEW) "Back to Code" else "Back to Editor Home",
                    tint = clay.textPrimary,
                    modifier = Modifier.size(if (isImeVisible) 18.dp else 22.dp)
                )
            }

            Column(modifier = Modifier.weight(1f)) {
                if (isImeVisible) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = "Playground",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold,
                            color = clay.textPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "${activeTab.label} ${controller.cursorLine}:${controller.cursorColumn}",
                            fontFamily = JetBrainsMonoFamily,
                            style = MaterialTheme.typography.labelSmall,
                            color = clay.textSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                } else {
                    Text(
                        text = "Playground",
                        style = MaterialTheme.typography.titleSmall,
                        color = clay.textPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    CursorPositionLabel(
                        prefix = activeTab.label,
                        controller = controller,
                        color = clay.textSecondary
                    )
                }
            }

            if (session.activePane == EditorViewPane.CODE && !preferences.editorShowSymbolBar) {
                EditorUndoRedoButtons(
                    controller = controller,
                    hasFallbackUndo = activeBuf.undoStack.isNotEmpty(),
                    hasFallbackRedo = activeBuf.redoStack.isNotEmpty(),
                    onUndo = {
                        if (controller.canUndo) {
                            controller.undo()
                            viewModel.updatePlaygroundBufferContent(activeTab, controller.getText())
                        } else {
                            viewModel.undoPlaygroundActiveBuffer()
                        }
                    },
                    onRedo = {
                        if (controller.canRedo) {
                            controller.redo()
                            viewModel.updatePlaygroundBufferContent(activeTab, controller.getText())
                        } else {
                            viewModel.redoPlaygroundActiveBuffer()
                        }
                    },
                    iconTint = clay.textPrimary
                )
            }

            EditorModeSwitch(
                selectedPane = session.activePane,
                onSelect = { targetPane ->
                    if (targetPane == EditorViewPane.PREVIEW && session.activePane != EditorViewPane.PREVIEW) {
                        flushCurrentTabToVm()
                    }
                    viewModel.setPlaygroundViewPane(targetPane)
                },
                compact = isImeVisible
            )

            Box {
                IconButton(
                    onClick = { showMoreMenu = true },
                    modifier = Modifier
                        .size(if (isImeVisible) 32.dp else 36.dp)
                        .testTag("playground_more_button")
                ) {
                    Icon(
                        Icons.Filled.MoreVert,
                        contentDescription = "More tools",
                        tint = clay.textPrimary,
                        modifier = Modifier.size(if (isImeVisible) 18.dp else 20.dp)
                    )
                }

                DropdownMenu(
                    expanded = showMoreMenu,
                    onDismissRequest = { showMoreMenu = false },
                    containerColor = clay.surface,
                    shape = RoundedCornerShape(20.dp)
                ) {
                    DropdownMenuItem(
                        text = {
                            Text(
                                if (preferences.editorSplitPreviewEnabled) "Split Preview: ON" else "Split Preview: OFF",
                                color = clay.textPrimary
                            )
                        },
                        leadingIcon = { Icon(Icons.Filled.Splitscreen, contentDescription = null) },
                        onClick = {
                            showMoreMenu = false
                            flushCurrentTabToVm()
                            viewModel.setEditorSplitPreviewEnabled(!preferences.editorSplitPreviewEnabled)
                        }
                    )
                    DropdownMenuItem(
                        text = { Text("Run Preview", color = clay.textPrimary) },
                        leadingIcon = { Icon(Icons.Filled.PlayArrow, contentDescription = null) },
                        onClick = {
                            showMoreMenu = false
                            flushCurrentTabToVm()
                            viewModel.triggerPlaygroundRun(splitEnabled = preferences.editorSplitPreviewEnabled)
                        }
                    )
                    DropdownMenuItem(
                        text = { Text("Open in Browser (Local Server)", color = clay.textPrimary) },
                        leadingIcon = { Icon(Icons.Filled.OpenInBrowser, contentDescription = null) },
                        onClick = {
                            showMoreMenu = false
                            flushCurrentTabToVm()
                            viewModel.openPlaygroundInLocalServerBrowser(context)
                        }
                    )
                    HorizontalDivider(color = clay.divider)
                    DropdownMenuItem(
                        text = { Text("Save as Project", color = clay.textPrimary) },
                        leadingIcon = { Icon(Icons.Filled.Save, contentDescription = null) },
                        onClick = {
                            showMoreMenu = false
                            flushCurrentTabToVm()
                            showSaveProjectDialog = true
                        }
                    )
                    DropdownMenuItem(
                        text = { Text("Share Single HTML", color = clay.textPrimary) },
                        leadingIcon = { Icon(Icons.Filled.Share, contentDescription = null) },
                        onClick = {
                            showMoreMenu = false
                            flushCurrentTabToVm()
                            viewModel.sharePlaygroundSingleHtml(context)
                        }
                    )
                    DropdownMenuItem(
                        text = { Text("Export HTML File", color = clay.textPrimary) },
                        leadingIcon = { Icon(Icons.Filled.SaveAlt, contentDescription = null) },
                        onClick = {
                            showMoreMenu = false
                            flushCurrentTabToVm()
                            onExportPlaygroundHtml()
                        }
                    )
                    if (session.activePane == EditorViewPane.CODE) {
                        HorizontalDivider(color = clay.divider)
                        DropdownMenuItem(
                            text = { Text("Find & Replace", color = clay.textPrimary) },
                            leadingIcon = { Icon(Icons.Filled.FindReplace, contentDescription = null) },
                            onClick = {
                                showMoreMenu = false
                                showFindReplace = !showFindReplace
                            }
                        )
                        DropdownMenuItem(
                            text = { Text("Go to Line", color = clay.textPrimary) },
                            leadingIcon = { Icon(Icons.Filled.KeyboardArrowDown, contentDescription = null) },
                            onClick = {
                                showMoreMenu = false
                                showGoToLine = true
                            }
                        )
                        DropdownMenuItem(
                            text = { Text("Format Code", color = clay.textPrimary) },
                            leadingIcon = { Icon(Icons.Filled.AutoFixHigh, contentDescription = null) },
                            onClick = {
                                showMoreMenu = false
                                val cur = controller.getText()
                                val fmt = WebCodeFormatter.formatCode(activeTab.extension, cur, preferences.editorTabSize)
                                if (fmt != cur) {
                                    viewModel.pushPlaygroundSnapshotExplicit(activeTab, cur, fmt)
                                    viewModel.postMessage("Formatted ${activeTab.label}")
                                }
                            }
                        )
                        DropdownMenuItem(
                            text = { Text("Toggle Comment", color = clay.textPrimary) },
                            onClick = {
                                showMoreMenu = false
                                controller.toggleLineComment(activeTab.extension)
                            }
                        )
                        DropdownMenuItem(
                            text = { Text("Duplicate Line", color = clay.textPrimary) },
                            leadingIcon = { Icon(Icons.Filled.ContentCopy, contentDescription = null) },
                            onClick = {
                                showMoreMenu = false
                                controller.duplicateCurrentLine()
                            }
                        )
                        DropdownMenuItem(
                            text = { Text("Move Line Up", color = clay.textPrimary) },
                            leadingIcon = { Icon(Icons.Filled.KeyboardArrowUp, contentDescription = null) },
                            onClick = {
                                showMoreMenu = false
                                controller.moveLineUp()
                            }
                        )
                        DropdownMenuItem(
                            text = { Text("Move Line Down", color = clay.textPrimary) },
                            leadingIcon = { Icon(Icons.Filled.KeyboardArrowDown, contentDescription = null) },
                            onClick = {
                                showMoreMenu = false
                                controller.moveLineDown()
                            }
                        )
                        DropdownMenuItem(
                            text = { Text("Paste Replace (Diff)", color = clay.textPrimary) },
                            leadingIcon = { Icon(Icons.Filled.CompareArrows, contentDescription = null) },
                            onClick = {
                                showMoreMenu = false
                                showDiffSheet = true
                            }
                        )
                    }
                    HorizontalDivider(color = clay.divider)
                    DropdownMenuItem(
                        text = {
                            Text(
                                if (preferences.editorMinimapEnabled) "Hide Minimap" else "Show Minimap",
                                color = clay.textPrimary
                            )
                        },
                        onClick = {
                            showMoreMenu = false
                            viewModel.setEditorMinimapEnabled(!preferences.editorMinimapEnabled)
                        }
                    )
                    DropdownMenuItem(
                        text = { Text("Editor Settings", color = clay.textPrimary) },
                        leadingIcon = { Icon(Icons.Filled.Settings, contentDescription = null) },
                        onClick = {
                            showMoreMenu = false
                            onOpenEditorSettings()
                        }
                    )
                    DropdownMenuItem(
                        text = { Text("Clear Playground", color = MaterialTheme.colorScheme.error) },
                        leadingIcon = { Icon(Icons.Filled.DeleteOutline, contentDescription = null, tint = MaterialTheme.colorScheme.error) },
                        onClick = {
                            showMoreMenu = false
                            showClearConfirm = true
                        }
                    )
                }
            }
        }

        // Language tabs strip (single-line compact strip when keyboard is open)
        if (session.activePane == EditorViewPane.CODE) {
            if (isImeVisible) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(clay.background)
                        .padding(horizontal = 10.dp, vertical = 3.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    PlaygroundLanguageTab.entries.forEach { tab ->
                        val selected = tab == activeTab
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(28.dp)
                                .clip(CircleShape)
                                .background(if (selected) clay.periwinkle else clay.surface)
                                .clickable {
                                    if (tab != activeTab) {
                                        flushCurrentTabToVm()
                                        viewModel.selectPlaygroundTab(tab)
                                    }
                                }
                                .testTag("playground_tab_${tab.name.lowercase()}"),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = tab.label,
                                fontFamily = JetBrainsMonoFamily,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                                color = if (selected) MaterialTheme.colorScheme.primary else clay.textSecondary,
                                maxLines = 1
                            )
                        }
                    }
                }
            } else {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(clay.background)
                        .padding(horizontal = 12.dp, vertical = 5.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    ClaySegmentedControl(
                        items = PlaygroundLanguageTab.entries,
                        selectedItem = activeTab,
                        onSelect = { targetTab ->
                            if (targetTab != activeTab) {
                                flushCurrentTabToVm()
                                viewModel.selectPlaygroundTab(targetTab)
                            }
                        },
                        labelProvider = { it.label },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }

            EditorFindReplaceBar(
                visible = showFindReplace,
                findQuery = findQuery,
                onFindQueryChange = { findQuery = it },
                replaceQuery = replaceQuery,
                onReplaceQueryChange = { replaceQuery = it },
                caseSensitive = caseSensitive,
                onToggleCaseSensitive = { caseSensitive = !caseSensitive },
                wholeWord = wholeWord,
                onToggleWholeWord = { wholeWord = !wholeWord },
                useRegex = useRegex,
                onToggleRegex = { useRegex = !useRegex },
                onFindPrevious = { controller.findPrevious() },
                onFindNext = { controller.findNext() },
                onReplaceCurrent = { controller.replaceCurrent(replaceQuery) },
                onReplaceAll = { controller.replaceAll(replaceQuery) },
                onClose = {
                    showFindReplace = false
                    controller.stopSearch()
                }
            )
        }

        // Main Workspace Area
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
        ) {
            val isLandscape = maxWidth >= 640.dp
            val totalWidthPx = with(density) { maxWidth.toPx().coerceAtLeast(1f) }
            val totalHeightPx = with(density) { maxHeight.toPx().coerceAtLeast(1f) }

            val isSplitModeActive = preferences.editorSplitPreviewEnabled && session.activePane == EditorViewPane.CODE
            val isSplitExpanded = isSplitModeActive && !session.isSplitCollapsed && (isLandscape || !isImeVisible)
            val isPreviewVisible = session.activePane == EditorViewPane.PREVIEW || isSplitExpanded

            // Lazy single-instance WebView updates ONLY while preview is visible
            LaunchedEffect(
                isPreviewVisible,
                session.html.content,
                session.css.content,
                session.js.content,
                session.runNonce
            ) {
                if (!isPreviewVisible) {
                    wasPreviewVisible = false
                    return@LaunchedEffect
                }
                val wv = getOrCreatePlaygroundWebView()
                val contentSig = "${session.html.content.hashCode()}_${session.css.content.hashCode()}_${session.js.content.hashCode()}_${session.html.content.length}_${session.css.content.length}_${session.js.content.length}"
                val isManualRun = session.runNonce != lastExecutedNonce
                val justShown = !wasPreviewVisible
                wasPreviewVisible = true
                if (!isManualRun && !justShown) {
                    delay(420)
                }
                if (isManualRun || contentSig != lastRenderedSignature) {
                    lastExecutedNonce = session.runNonce
                    lastRenderedSignature = contentSig
                    consoleLogs.clear()
                    val combined = PlaygroundHtmlHelper.combine(
                        html = session.html.content,
                        css = session.css.content,
                        js = session.js.content,
                        includeErrorBridge = true
                    )
                    lastCombined = combined
                    wv.loadDataWithBaseURL(
                        "https://playground.webnest.local/",
                        combined.fullHtml,
                        "text/html",
                        "UTF-8",
                        null
                    )
                }
            }

            if (session.activePane == EditorViewPane.PREVIEW) {
                val wv = remember { getOrCreatePlaygroundWebView() }
                PlaygroundPreviewPane(
                    webView = wv,
                    deviceWidth = session.deviceWidth,
                    consoleLogs = consoleLogs,
                    onReload = { viewModel.triggerPlaygroundRun(splitEnabled = false) },
                    onOpenInBrowser = { viewModel.openPlaygroundInLocalServerBrowser(context) },
                    onSelectDeviceWidth = { viewModel.setPlaygroundDeviceWidth(it) },
                    onOpenConsole = { showConsoleSheet = true },
                    modifier = Modifier.fillMaxSize()
                )
            } else {
                @Composable
                fun EditorArea(editorMod: Modifier) {
                    Row(
                        modifier = editorMod.background(clay.background)
                    ) {
                        SoraCodeEditorView(
                            fileKey = soraKey,
                            initialContent = activeBuf.content,
                            fileExtension = activeTab.extension,
                            preferences = preferences,
                            isAppDark = isAppDark,
                            controller = controller,
                            initialCursorLine = activeBuf.cursorLine,
                            initialCursorColumn = activeBuf.cursorColumn,
                            initialSelectionEndLine = activeBuf.selectionEndLine,
                            initialSelectionEndColumn = activeBuf.selectionEndColumn,
                            onContentChanged = { updated ->
                                viewModel.updatePlaygroundBufferContent(activeTab, updated)
                            },
                            onCursorChanged = { ln, col, endLn, endCol ->
                                viewModel.updatePlaygroundCursor(activeTab, ln, col, endLn, endCol)
                            },
                            onFlushStateOnDispose = { text, ln, col, endLn, endCol ->
                                viewModel.flushPlaygroundTabState(activeTab, text, ln, col, endLn, endCol)
                            },
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                        )
                        if (preferences.editorMinimapEnabled) {
                            IsolatedCodeMinimapRail(
                                content = activeBuf.content,
                                controller = controller
                            )
                        }
                    }
                }

                when {
                    !isSplitModeActive -> {
                        EditorArea(Modifier.fillMaxSize())
                    }
                    isSplitModeActive && session.isSplitCollapsed -> {
                        Column(modifier = Modifier.fillMaxSize()) {
                            EditorArea(
                                Modifier
                                    .fillMaxWidth()
                                    .weight(1f)
                            )
                            SplitPreviewCollapsedBar(
                                onExpand = { viewModel.setPlaygroundSplitCollapsed(false) },
                                onOpenFullscreenPreview = {
                                    flushCurrentTabToVm()
                                    viewModel.setPlaygroundViewPane(EditorViewPane.PREVIEW)
                                }
                            )
                        }
                    }
                    !isSplitExpanded -> {
                        // Compact portrait with IME open: keep code full-height while typing
                        EditorArea(Modifier.fillMaxSize())
                    }
                    isLandscape -> {
                        val wv = remember { getOrCreatePlaygroundWebView() }
                        Row(modifier = Modifier.fillMaxSize()) {
                            EditorArea(
                                Modifier
                                    .weight(session.splitRatio)
                                    .fillMaxHeight()
                            )
                            Box(
                                modifier = Modifier
                                    .width(10.dp)
                                    .fillMaxHeight()
                                    .background(clay.sunken)
                                    .pointerInput(Unit) {
                                        detectDragGestures { change, dragAmount ->
                                            change.consume()
                                            viewModel.setPlaygroundSplitRatio(session.splitRatio + dragAmount.x / totalWidthPx)
                                        }
                                    },
                                contentAlignment = Alignment.Center
                            ) {
                                Box(
                                    modifier = Modifier
                                        .width(4.dp)
                                        .height(36.dp)
                                        .clip(CircleShape)
                                        .background(clay.textSecondary.copy(alpha = 0.4f))
                                )
                            }
                            PlaygroundPreviewPane(
                                webView = wv,
                                deviceWidth = session.deviceWidth,
                                consoleLogs = consoleLogs,
                                onReload = { viewModel.triggerPlaygroundRun(splitEnabled = true) },
                                onOpenInBrowser = { viewModel.openPlaygroundInLocalServerBrowser(context) },
                                onSelectDeviceWidth = { viewModel.setPlaygroundDeviceWidth(it) },
                                onOpenConsole = { showConsoleSheet = true },
                                onCollapseSplit = { viewModel.setPlaygroundSplitCollapsed(true) },
                                modifier = Modifier
                                    .weight(1f - session.splitRatio)
                                    .fillMaxHeight()
                            )
                        }
                    }
                    else -> {
                        val wv = remember { getOrCreatePlaygroundWebView() }
                        Column(modifier = Modifier.fillMaxSize()) {
                            EditorArea(
                                Modifier
                                    .fillMaxWidth()
                                    .weight(session.splitRatio)
                            )
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(10.dp)
                                    .background(clay.sunken)
                                    .pointerInput(Unit) {
                                        detectDragGestures { change, dragAmount ->
                                            change.consume()
                                            viewModel.setPlaygroundSplitRatio(session.splitRatio + dragAmount.y / totalHeightPx)
                                        }
                                    },
                                contentAlignment = Alignment.Center
                            ) {
                                Box(
                                    modifier = Modifier
                                        .width(40.dp)
                                        .height(4.dp)
                                        .clip(CircleShape)
                                        .background(clay.textSecondary.copy(alpha = 0.4f))
                                )
                            }
                            PlaygroundPreviewPane(
                                webView = wv,
                                deviceWidth = session.deviceWidth,
                                consoleLogs = consoleLogs,
                                onReload = { viewModel.triggerPlaygroundRun(splitEnabled = true) },
                                onOpenInBrowser = { viewModel.openPlaygroundInLocalServerBrowser(context) },
                                onSelectDeviceWidth = { viewModel.setPlaygroundDeviceWidth(it) },
                                onOpenConsole = { showConsoleSheet = true },
                                onCollapseSplit = { viewModel.setPlaygroundSplitCollapsed(true) },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .weight(1f - session.splitRatio)
                            )
                        }
                    }
                }
            }
        }

        // Symbol row pinned directly above the keyboard as the LAST child of the root column
        if (session.activePane == EditorViewPane.CODE && preferences.editorShowSymbolBar) {
            SymbolKeyboardBar(
                customSymbolsRaw = preferences.editorCustomSymbols,
                canUndo = controller.canUndo || activeBuf.undoStack.isNotEmpty(),
                canRedo = controller.canRedo || activeBuf.redoStack.isNotEmpty(),
                onAction = { action ->
                    when (action) {
                        SymbolKeyAction.Undo -> {
                            if (controller.canUndo) {
                                controller.undo()
                                viewModel.updatePlaygroundBufferContent(activeTab, controller.getText())
                            } else {
                                viewModel.undoPlaygroundActiveBuffer()
                            }
                        }
                        SymbolKeyAction.Redo -> {
                            if (controller.canRedo) {
                                controller.redo()
                                viewModel.updatePlaygroundBufferContent(activeTab, controller.getText())
                            } else {
                                viewModel.redoPlaygroundActiveBuffer()
                            }
                        }
                        SymbolKeyAction.SmartTab -> controller.handleSmartTab(preferences.editorTabSize)
                        is SymbolKeyAction.Insert -> controller.insertText(action.text)
                        is SymbolKeyAction.MoveCursor -> controller.moveCursor(action.dx, action.dy)
                    }
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .background(clay.surface)
            )
        }
    }

    if (showGoToLine) {
        EditorGoToLineDialog(
            onDismiss = { showGoToLine = false },
            onJumpToLine = { controller.jumpToLine(it) }
        )
    }

    if (showDiffSheet) {
        DiffReviewSheet(
            filename = "playground.${activeTab.extension}",
            currentContent = controller.getText(),
            onDismiss = { showDiffSheet = false },
            onApplyReplacement = { newContent ->
                showDiffSheet = false
                viewModel.pushPlaygroundSnapshotExplicit(activeTab, controller.getText(), newContent)
                viewModel.postMessage("Replaced ${activeTab.label}")
            }
        )
    }

    if (showSaveProjectDialog) {
        NewProjectFromEditorDialog(
            title = "Save Playground as Project",
            confirmLabel = "Save Project",
            initialName = "Playground App",
            onDismiss = { showSaveProjectDialog = false },
            onConfirm = { name, cat ->
                showSaveProjectDialog = false
                viewModel.savePlaygroundAsProject(name, cat)
            }
        )
    }

    if (showClearConfirm) {
        AlertDialog(
            onDismissRequest = { showClearConfirm = false },
            containerColor = clay.surface,
            shape = RoundedCornerShape(26.dp),
            title = { Text("Clear Playground?", color = clay.textPrimary) },
            text = { Text("Clear HTML, CSS, and JS buffers in this playground?", color = clay.textSecondary) },
            confirmButton = {
                ClayCapsuleButton(
                    onClick = {
                        showClearConfirm = false
                        viewModel.clearPlaygroundBuffers()
                        consoleLogs.clear()
                    },
                    containerColor = MaterialTheme.colorScheme.error,
                    contentColor = Color.White,
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp)
                ) {
                    Text("Clear", style = MaterialTheme.typography.labelLarge)
                }
            },
            dismissButton = {
                TextButton(onClick = { showClearConfirm = false }) { Text("Cancel") }
            }
        )
    }

    if (showConsoleSheet) {
        val virtualMap = remember(session.html.content, session.css.content, session.js.content) {
            mapOf(
                "playground.html" to session.html.content,
                "playground.css" to session.css.content,
                "playground.js" to session.js.content
            )
        }
        ConsoleBottomSheet(
            logs = consoleLogs.toList(),
            projectDir = context.filesDir,
            virtualSources = virtualMap,
            onDismiss = { showConsoleSheet = false },
            onClearLogs = { consoleLogs.clear() },
            onEvaluateJs = { script ->
                playgroundWebView?.evaluateJavascript(script) { result ->
                    if (!result.isNullOrBlank() && result != "null") {
                        consoleLogs.add(
                            WebConsoleEntry(
                                level = "LOG",
                                message = "=> $result",
                                sourceId = "playground.js",
                                relativeFilePath = "playground.js",
                                lineNumber = 0,
                                sourceType = "CONSOLE"
                            )
                        )
                    }
                }
            },
            onJumpToFileLine = { rel, ln ->
                showConsoleSheet = false
                val targetTab = when {
                    rel.endsWith(".css", true) -> PlaygroundLanguageTab.CSS
                    rel.endsWith(".js", true) -> PlaygroundLanguageTab.JS
                    else -> PlaygroundLanguageTab.HTML
                }
                val adjustedLine = if (targetTab == PlaygroundLanguageTab.JS && lastCombined != null) {
                    val start = lastCombined!!.jsStartLine
                    val end = lastCombined!!.jsEndLine
                    if (start > 0 && ln in start..end) ln - start + 1 else ln
                } else ln
                viewModel.selectPlaygroundTab(targetTab)
                viewModel.updatePlaygroundCursor(targetTab, adjustedLine.coerceAtLeast(1), 1)
                viewModel.setPlaygroundViewPane(EditorViewPane.CODE)
                controller.jumpToLine(adjustedLine.coerceAtLeast(1))
            },
            onCopiedForAi = { viewModel.postMessage(it) }
        )
    }
}

// ==================== PROJECT IDE MODE ====================

@SuppressLint("SetJavaScriptEnabled")
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ProjectIdeView(
    session: ProjectEditorSessionState,
    preferences: WebNestPreferences,
    viewModel: WebNestViewModel,
    onPickAssetForProject: () -> Unit,
    onRunFullProjectPreview: (WebProjectEntity) -> Unit,
    onOpenEditorSettings: () -> Unit
) {
    val clay = rememberClayPalette()
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val density = LocalDensity.current
    val isImeVisible = WindowInsets.ime.getBottom(density) > 0
    val isAppDark = when (preferences.themeMode) {
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
    }

    val project = session.project
    val projectDir = remember(project.id) { viewModel.zipManager.getProjectDir(project.id) }
    val drawerState = rememberDrawerState(initialValue = DrawerValue.Closed)
    val controller = remember { SoraEditorController() }
    val consoleLogs = remember { mutableStateListOf<WebConsoleEntry>() }
    var projectWebView by remember(project.id) { mutableStateOf<WebView?>(null) }
    var projectWebViewLoadedOnce by remember(project.id) { mutableStateOf(false) }
    var pendingReloadWhileHidden by remember(project.id) { mutableStateOf(false) }
    var pendingRestoreScrollY by remember { mutableStateOf<Int?>(null) }

    var expandedDirs by remember(project.id) { mutableStateOf(setOf("")) }
    var fileTreeVersion by remember { mutableIntStateOf(0) }
    val flattenedTree = remember(project.id, project.updatedAt, expandedDirs, fileTreeVersion) {
        viewModel.fileManager.buildFlattenedTree(project.id, expandedDirs)
    }

    val activeTab = session.openTabs.firstOrNull { it.relativePath == session.activeTabPath }
        ?: session.openTabs.firstOrNull()
    val activeExt = activeTab?.relativePath?.substringAfterLast('.', "")?.lowercase() ?: "html"
    val anyDirty = session.openTabs.any { it.isDirty }

    var showMoreMenu by remember { mutableStateOf(false) }
    var showFindReplace by remember { mutableStateOf(false) }
    var findQuery by remember { mutableStateOf("") }
    var replaceQuery by remember { mutableStateOf("") }
    var caseSensitive by remember { mutableStateOf(false) }
    var wholeWord by remember { mutableStateOf(false) }
    var useRegex by remember { mutableStateOf(false) }

    var showGoToLine by remember { mutableStateOf(false) }
    var showDiffSheet by remember { mutableStateOf(false) }
    var showConsoleSheet by remember { mutableStateOf(false) }
    var showNewFileSheet by remember { mutableStateOf(false) }
    var showNewFolderDialog by remember { mutableStateOf(false) }
    var newFolderName by remember { mutableStateOf("") }
    var renamingNodePath by remember { mutableStateOf<String?>(null) }
    var renameInput by remember { mutableStateOf("") }
    var showGlobalSearchSheet by remember { mutableStateOf(false) }

    fun flushCurrentTabToVm() {
        val tab = activeTab ?: return
        val ed = controller.editor ?: return
        val c = ed.cursor
        viewModel.flushProjectTabState(
            relativePath = tab.relativePath,
            content = ed.text.toString(),
            line = c.leftLine + 1,
            col = c.leftColumn + 1,
            selEndLine = c.rightLine + 1,
            selEndCol = c.rightColumn + 1
        )
    }

    fun getOrCreateProjectWebView(): WebView {
        projectWebView?.let { return it }
        return WebView(context).apply {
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
                cacheMode = WebSettings.LOAD_NO_CACHE
            }
            addJavascriptInterface(
                WebNestConsoleBridge(
                    projectId = project.id,
                    onEntry = { entry ->
                        post {
                            if (consoleLogs.size > 150) consoleLogs.removeAt(0)
                            consoleLogs.add(entry)
                        }
                    }
                ),
                LocalProjectWebViewClient.BRIDGE_NAME
            )
            webViewClient = LocalProjectWebViewClient(
                projectId = project.id,
                projectRootDir = projectDir,
                strictOfflineSandbox = preferences.strictOfflineSandbox,
                onPageChanged = { _, _ -> },
                onResourceOrPageError = { entry ->
                    post {
                        if (consoleLogs.size > 150) consoleLogs.removeAt(0)
                        consoleLogs.add(entry)
                    }
                },
                getPendingRestoreScrollY = { pendingRestoreScrollY },
                onScrollRestored = { pendingRestoreScrollY = null }
            )
            webChromeClient = LocalProjectChromeClient(
                projectId = project.id,
                onProgressChanged = {},
                onConsoleLogged = { entry ->
                    if (consoleLogs.size > 150) consoleLogs.removeAt(0)
                    consoleLogs.add(entry)
                }
            )
            projectWebView = this
        }
    }

    // Destroy single reused project WebView ONLY when project changes or leaving IDE
    DisposableEffect(project.id) {
        onDispose {
            projectWebView?.let { wv ->
                runCatching {
                    (wv.parent as? ViewGroup)?.removeView(wv)
                    wv.stopLoading()
                    wv.destroy()
                }
            }
            projectWebView = null
            projectWebViewLoadedOnce = false
        }
    }

    // Apply pending jump line after opening from Health / Search / Console
    LaunchedEffect(session.pendingJumpLine, session.activeTabPath) {
        val jump = session.pendingJumpLine
        if (jump != null && jump > 0) {
            delay(90)
            controller.jumpToLine(jump)
            viewModel.consumePendingProjectJumpLine()
        }
    }

    // Auto-save active buffer after configured inactivity delay
    val activeContent = activeTab?.content ?: ""
    val activeIsDirty = activeTab?.isDirty ?: false
    LaunchedEffect(
        activeTab?.relativePath,
        activeContent,
        activeIsDirty,
        preferences.editorAutoSave,
        preferences.editorAutoSaveDelayMs
    ) {
        if (!preferences.editorAutoSave || !activeIsDirty || activeTab == null) return@LaunchedEffect
        delay(preferences.editorAutoSaveDelayMs.coerceIn(400, 10_000).toLong())
        viewModel.saveProjectTabToDisk(activeTab.relativePath, notifyUser = false)
    }

    LaunchedEffect(findQuery, caseSensitive, wholeWord, useRegex, showFindReplace) {
        if (showFindReplace && findQuery.isNotEmpty()) {
            controller.search(findQuery, caseSensitive, wholeWord, useRegex)
        } else {
            controller.stopSearch()
        }
    }

    ModalNavigationDrawer(
        drawerState = drawerState,
        gesturesEnabled = false,
        drawerContent = {
            ModalDrawerSheet(
                drawerContainerColor = clay.background,
                modifier = Modifier.widthIn(min = 270.dp, max = 330.dp)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = project.name,
                                style = MaterialTheme.typography.titleMedium,
                                color = clay.textPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "Entry: ${project.entryHtmlPath}",
                                fontFamily = JetBrainsMonoFamily,
                                style = MaterialTheme.typography.labelSmall,
                                color = clay.textSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        IconButton(onClick = { scope.launch { drawerState.close() } }) {
                            Icon(Icons.Filled.Close, contentDescription = "Close drawer", tint = clay.textSecondary)
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        ClayCapsuleButton(
                            onClick = {
                                scope.launch { drawerState.close() }
                                showNewFileSheet = true
                            },
                            containerColor = clay.mint,
                            contentColor = clay.textPrimary,
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 7.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Filled.NoteAdd, contentDescription = null, modifier = Modifier.size(15.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("File", style = MaterialTheme.typography.labelMedium)
                        }
                        ClayCapsuleButton(
                            onClick = {
                                scope.launch { drawerState.close() }
                                newFolderName = ""
                                showNewFolderDialog = true
                            },
                            containerColor = clay.periwinkle,
                            contentColor = clay.textPrimary,
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 7.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Filled.CreateNewFolder, contentDescription = null, modifier = Modifier.size(15.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Folder", style = MaterialTheme.typography.labelMedium)
                        }
                        ClayCapsuleButton(
                            onClick = {
                                scope.launch { drawerState.close() }
                                onPickAssetForProject()
                            },
                            containerColor = clay.peach,
                            contentColor = clay.textPrimary,
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 7.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Filled.UploadFile, contentDescription = null, modifier = Modifier.size(15.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Asset", style = MaterialTheme.typography.labelMedium)
                        }
                    }

                    HorizontalDivider(color = clay.divider)

                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        items(flattenedTree, key = { it.relativePath }) { node ->
                            val isSelected = node.relativePath == session.activeTabPath
                            val isEntry = node.relativePath == project.entryHtmlPath
                            val isEditable = !node.isDirectory && ProjectFileManager.isTextEditableExtension(node.extension)
                            var nodeMenuExpanded by remember { mutableStateOf(false) }

                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(if (isSelected) clay.periwinkle else Color.Transparent)
                                    .clickable {
                                        if (node.isDirectory) {
                                            expandedDirs = if (node.relativePath in expandedDirs) {
                                                expandedDirs - node.relativePath
                                            } else {
                                                expandedDirs + node.relativePath
                                            }
                                        } else if (isEditable) {
                                            flushCurrentTabToVm()
                                            viewModel.openProjectFileInCurrentEditor(node.relativePath)
                                            scope.launch { drawerState.close() }
                                        } else {
                                            viewModel.postMessage("${node.name} (${formatBytes(node.sizeBytes)}) is a binary asset")
                                        }
                                    }
                                    .padding(start = (8 + node.depth * 14).dp, end = 4.dp, top = 6.dp, bottom = 6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                if (node.isDirectory) {
                                    Icon(
                                        imageVector = if (node.relativePath in expandedDirs) Icons.Filled.ExpandMore else Icons.Filled.ExpandLess,
                                        contentDescription = null,
                                        tint = clay.textSecondary,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Icon(
                                        imageVector = Icons.Filled.Folder,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(18.dp)
                                    )
                                } else {
                                    val icon = if (node.extension in setOf("png", "jpg", "jpeg", "webp", "gif", "svg")) {
                                        Icons.Filled.Image
                                    } else {
                                        Icons.Filled.Description
                                    }
                                    Icon(
                                        imageVector = icon,
                                        contentDescription = null,
                                        tint = if (isEntry) MaterialTheme.colorScheme.primary else clay.textSecondary,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                                Spacer(modifier = Modifier.width(8.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = if (isEntry) "${node.name} ★" else node.name,
                                        fontFamily = JetBrainsMonoFamily,
                                        style = MaterialTheme.typography.bodySmall,
                                        fontWeight = if (isSelected || isEntry) FontWeight.SemiBold else FontWeight.Normal,
                                        color = clay.textPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    if (!node.isDirectory) {
                                        Text(
                                            text = formatBytes(node.sizeBytes),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = clay.textSecondary
                                        )
                                    }
                                }
                                Box {
                                    IconButton(
                                        onClick = { nodeMenuExpanded = true },
                                        modifier = Modifier.size(32.dp)
                                    ) {
                                        Icon(Icons.Filled.MoreVert, contentDescription = "File options", tint = clay.textSecondary, modifier = Modifier.size(16.dp))
                                    }
                                    DropdownMenu(
                                        expanded = nodeMenuExpanded,
                                        onDismissRequest = { nodeMenuExpanded = false },
                                        containerColor = clay.surface,
                                        shape = RoundedCornerShape(18.dp)
                                    ) {
                                        if (isEditable) {
                                            DropdownMenuItem(
                                                text = { Text("Open in Editor", color = clay.textPrimary) },
                                                onClick = {
                                                    nodeMenuExpanded = false
                                                    flushCurrentTabToVm()
                                                    viewModel.openProjectFileInCurrentEditor(node.relativePath)
                                                    scope.launch { drawerState.close() }
                                                }
                                            )
                                        }
                                        if (!node.isDirectory && node.extension in setOf("html", "htm")) {
                                            DropdownMenuItem(
                                                text = { Text("Set as Entry File", color = clay.textPrimary) },
                                                onClick = {
                                                    nodeMenuExpanded = false
                                                    viewModel.setEntryFileInEditor(node.relativePath)
                                                }
                                            )
                                        }
                                        DropdownMenuItem(
                                            text = { Text("Rename", color = clay.textPrimary) },
                                            onClick = {
                                                nodeMenuExpanded = false
                                                renamingNodePath = node.relativePath
                                                renameInput = node.name
                                            }
                                        )
                                        DropdownMenuItem(
                                            text = { Text("Duplicate", color = clay.textPrimary) },
                                            onClick = {
                                                nodeMenuExpanded = false
                                                viewModel.duplicateFileInEditor(node.relativePath)
                                                fileTreeVersion++
                                            }
                                        )
                                        DropdownMenuItem(
                                            text = { Text("Move to Trash", color = MaterialTheme.colorScheme.error) },
                                            onClick = {
                                                nodeMenuExpanded = false
                                                viewModel.deleteFileToTrashInEditor(node.relativePath)
                                                fileTreeVersion++
                                            }
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.ime.union(WindowInsets.navigationBars))
                .testTag("project_ide_view")
        ) {
            // IDE Top Bar (compacts smoothly while IME is open)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clayRaised(
                        surfaceColor = clay.surface,
                        highlightColor = clay.highlightShadow,
                        shadowColor = clay.dropShadow,
                        cornerRadius = 0.dp,
                        elevation = 3.dp,
                        isDark = clay.isDark
                    )
                    .padding(
                        horizontal = if (isImeVisible) 4.dp else 6.dp,
                        vertical = if (isImeVisible) 2.dp else 6.dp
                    ),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                IconButton(
                    onClick = { scope.launch { drawerState.open() } },
                    modifier = Modifier
                        .size(if (isImeVisible) 30.dp else 36.dp)
                        .testTag("editor_open_drawer_button")
                ) {
                    Icon(
                        Icons.Filled.FolderOpen,
                        contentDescription = "File explorer",
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(if (isImeVisible) 18.dp else 21.dp)
                    )
                }

                IconButton(
                    onClick = {
                        if (session.activePane == EditorViewPane.PREVIEW) {
                            viewModel.setProjectEditorViewPane(EditorViewPane.CODE)
                        } else {
                            flushCurrentTabToVm()
                            viewModel.closeEditorProjectToHome()
                        }
                    },
                    modifier = Modifier.size(if (isImeVisible) 30.dp else 34.dp)
                ) {
                    Icon(
                        Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = if (session.activePane == EditorViewPane.PREVIEW) "Back to Code" else "Back to Editor Home",
                        tint = clay.textPrimary,
                        modifier = Modifier.size(if (isImeVisible) 18.dp else 21.dp)
                    )
                }

                Column(modifier = Modifier.weight(1f)) {
                    val fileName = activeTab?.relativePath?.substringAfterLast('/') ?: project.entryHtmlPath
                    val displayName = if (activeTab?.isDirty == true) "$fileName ●" else fileName
                    if (isImeVisible) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = displayName,
                                fontFamily = JetBrainsMonoFamily,
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.SemiBold,
                                color = clay.textPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f, fill = false)
                            )
                            Text(
                                text = "${controller.cursorLine}:${controller.cursorColumn}",
                                fontFamily = JetBrainsMonoFamily,
                                style = MaterialTheme.typography.labelSmall,
                                color = clay.textSecondary,
                                maxLines = 1
                            )
                        }
                    } else {
                        Text(
                            text = displayName,
                            fontFamily = JetBrainsMonoFamily,
                            style = MaterialTheme.typography.titleSmall,
                            color = clay.textPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        CursorPositionLabel(
                            prefix = project.name,
                            controller = controller,
                            color = clay.textSecondary
                        )
                    }
                }

                if (session.activePane == EditorViewPane.CODE && !preferences.editorShowSymbolBar) {
                    EditorUndoRedoButtons(
                        controller = controller,
                        hasFallbackUndo = activeTab?.undoStack?.isNotEmpty() == true,
                        hasFallbackRedo = activeTab?.redoStack?.isNotEmpty() == true,
                        onUndo = {
                            if (activeTab != null) {
                                if (controller.canUndo) {
                                    controller.undo()
                                    viewModel.updateProjectTabContent(activeTab.relativePath, controller.getText())
                                } else {
                                    viewModel.undoProjectActiveTab()
                                }
                            }
                        },
                        onRedo = {
                            if (activeTab != null) {
                                if (controller.canRedo) {
                                    controller.redo()
                                    viewModel.updateProjectTabContent(activeTab.relativePath, controller.getText())
                                } else {
                                    viewModel.redoProjectActiveTab()
                                }
                            }
                        },
                        iconTint = clay.textPrimary
                    )
                }

                EditorModeSwitch(
                    selectedPane = session.activePane,
                    onSelect = { targetPane ->
                        if (targetPane == EditorViewPane.PREVIEW && session.activePane != EditorViewPane.PREVIEW) {
                            flushCurrentTabToVm()
                        }
                        viewModel.setProjectEditorViewPane(targetPane)
                    },
                    compact = isImeVisible
                )

                Box {
                    IconButton(
                        onClick = { showMoreMenu = true },
                        modifier = Modifier.size(if (isImeVisible) 30.dp else 34.dp)
                    ) {
                        Icon(
                            Icons.Filled.MoreVert,
                            contentDescription = "More tools",
                            tint = clay.textPrimary,
                            modifier = Modifier.size(if (isImeVisible) 18.dp else 19.dp)
                        )
                    }

                    DropdownMenu(
                        expanded = showMoreMenu,
                        onDismissRequest = { showMoreMenu = false },
                        containerColor = clay.surface,
                        shape = RoundedCornerShape(20.dp)
                    ) {
                        DropdownMenuItem(
                            text = {
                                Text(
                                    if (preferences.editorSplitPreviewEnabled) "Split Preview: ON" else "Split Preview: OFF",
                                    color = clay.textPrimary
                                )
                            },
                            leadingIcon = { Icon(Icons.Filled.Splitscreen, contentDescription = null) },
                            onClick = {
                                showMoreMenu = false
                                flushCurrentTabToVm()
                                scope.launch {
                                    viewModel.saveAllProjectTabsToDisk()
                                    viewModel.setEditorSplitPreviewEnabled(!preferences.editorSplitPreviewEnabled)
                                }
                            }
                        )
                        DropdownMenuItem(
                            text = { Text("Run in Full Runner", color = clay.textPrimary) },
                            leadingIcon = { Icon(Icons.Filled.Fullscreen, contentDescription = null) },
                            onClick = {
                                showMoreMenu = false
                                flushCurrentTabToVm()
                                scope.launch {
                                    viewModel.saveAllProjectTabsToDisk()
                                    onRunFullProjectPreview(project)
                                }
                            }
                        )
                        DropdownMenuItem(
                            text = { Text("Open in Browser", color = clay.textPrimary) },
                            leadingIcon = { Icon(Icons.Filled.OpenInBrowser, contentDescription = null) },
                            onClick = {
                                showMoreMenu = false
                                flushCurrentTabToVm()
                                scope.launch {
                                    viewModel.saveAllProjectTabsToDisk()
                                    viewModel.ensureServerStartedAndOpenBrowser(context, project)
                                }
                            }
                        )
                        HorizontalDivider(color = clay.divider)
                        DropdownMenuItem(
                            text = { Text("Search in All Files", color = clay.textPrimary) },
                            leadingIcon = { Icon(Icons.Filled.FindInPage, contentDescription = null) },
                            onClick = {
                                showMoreMenu = false
                                flushCurrentTabToVm()
                                scope.launch {
                                    viewModel.saveAllProjectTabsToDisk()
                                    showGlobalSearchSheet = true
                                }
                            }
                        )
                        DropdownMenuItem(
                            text = { Text("New File", color = clay.textPrimary) },
                            leadingIcon = { Icon(Icons.Filled.NoteAdd, contentDescription = null) },
                            onClick = {
                                showMoreMenu = false
                                showNewFileSheet = true
                            }
                        )
                        if (session.activePane == EditorViewPane.CODE) {
                            DropdownMenuItem(
                                text = { Text("Find & Replace", color = clay.textPrimary) },
                                leadingIcon = { Icon(Icons.Filled.FindReplace, contentDescription = null) },
                                onClick = {
                                    showMoreMenu = false
                                    showFindReplace = !showFindReplace
                                }
                            )
                            DropdownMenuItem(
                                text = { Text("Go to Line", color = clay.textPrimary) },
                                leadingIcon = { Icon(Icons.Filled.KeyboardArrowDown, contentDescription = null) },
                                onClick = {
                                    showMoreMenu = false
                                    showGoToLine = true
                                }
                            )
                            DropdownMenuItem(
                                text = { Text("Format Code", color = clay.textPrimary) },
                                leadingIcon = { Icon(Icons.Filled.AutoFixHigh, contentDescription = null) },
                                onClick = {
                                    showMoreMenu = false
                                    if (activeTab != null) {
                                        val cur = controller.getText()
                                        val fmt = WebCodeFormatter.formatCode(activeExt, cur, preferences.editorTabSize)
                                        if (fmt != cur) {
                                            viewModel.pushProjectTabSnapshotExplicit(activeTab.relativePath, cur, fmt)
                                            viewModel.postMessage("Formatted ${activeTab.relativePath.substringAfterLast('/')}")
                                        }
                                    }
                                }
                            )
                            DropdownMenuItem(
                                text = { Text("Toggle Comment", color = clay.textPrimary) },
                                onClick = {
                                    showMoreMenu = false
                                    controller.toggleLineComment(activeExt)
                                }
                            )
                            DropdownMenuItem(
                                text = { Text("Duplicate Line", color = clay.textPrimary) },
                                leadingIcon = { Icon(Icons.Filled.ContentCopy, contentDescription = null) },
                                onClick = {
                                    showMoreMenu = false
                                    controller.duplicateCurrentLine()
                                }
                            )
                            DropdownMenuItem(
                                text = { Text("Move Line Up", color = clay.textPrimary) },
                                leadingIcon = { Icon(Icons.Filled.KeyboardArrowUp, contentDescription = null) },
                                onClick = {
                                    showMoreMenu = false
                                    controller.moveLineUp()
                                }
                            )
                            DropdownMenuItem(
                                text = { Text("Move Line Down", color = clay.textPrimary) },
                                leadingIcon = { Icon(Icons.Filled.KeyboardArrowDown, contentDescription = null) },
                                onClick = {
                                    showMoreMenu = false
                                    controller.moveLineDown()
                                }
                            )
                            DropdownMenuItem(
                                text = { Text("Paste Replace (Diff)", color = clay.textPrimary) },
                                leadingIcon = { Icon(Icons.Filled.CompareArrows, contentDescription = null) },
                                onClick = {
                                    showMoreMenu = false
                                    showDiffSheet = true
                                }
                            )
                        }
                        HorizontalDivider(color = clay.divider)
                        DropdownMenuItem(
                            text = {
                                Text(
                                    if (preferences.editorMinimapEnabled) "Hide Minimap" else "Show Minimap",
                                    color = clay.textPrimary
                                )
                            },
                            onClick = {
                                showMoreMenu = false
                                viewModel.setEditorMinimapEnabled(!preferences.editorMinimapEnabled)
                            }
                        )
                        DropdownMenuItem(
                            text = { Text("Editor Settings", color = clay.textPrimary) },
                            leadingIcon = { Icon(Icons.Filled.Settings, contentDescription = null) },
                            onClick = {
                                showMoreMenu = false
                                onOpenEditorSettings()
                            }
                        )
                    }
                }
            }

            // Open File Tabs + optional Save icon (single-line compact strip when keyboard is open)
            if (session.activePane == EditorViewPane.CODE) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(clay.background)
                        .padding(horizontal = 8.dp, vertical = if (isImeVisible) 2.dp else 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    LazyRow(
                        modifier = Modifier.weight(1f),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        items(session.openTabs, key = { it.relativePath }) { tab ->
                            val selected = tab.relativePath == session.activeTabPath
                            val label = tab.relativePath.substringAfterLast('/')
                            Row(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(100.dp))
                                    .background(if (selected) clay.periwinkle else clay.surface)
                                    .clickable {
                                        if (activeTab != null && activeTab.relativePath != tab.relativePath) {
                                            flushCurrentTabToVm()
                                        }
                                        viewModel.openProjectFileInCurrentEditor(tab.relativePath)
                                    }
                                    .padding(
                                        start = 10.dp,
                                        end = if (session.openTabs.size > 1) 5.dp else 10.dp,
                                        top = if (isImeVisible) 3.dp else 6.dp,
                                        bottom = if (isImeVisible) 3.dp else 6.dp
                                    ),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                Text(
                                    text = if (tab.isDirty) "$label ●" else label,
                                    fontFamily = JetBrainsMonoFamily,
                                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = clay.textPrimary
                                )
                                if (session.openTabs.size > 1) {
                                    Icon(
                                        imageVector = Icons.Filled.Close,
                                        contentDescription = "Close $label",
                                        tint = clay.textSecondary,
                                        modifier = Modifier
                                            .size(15.dp)
                                            .clip(CircleShape)
                                            .clickable {
                                                viewModel.closeProjectFileTabInEditor(tab.relativePath)
                                            }
                                    )
                                }
                            }
                        }
                        item {
                            IconButton(
                                onClick = { showNewFileSheet = true },
                                modifier = Modifier
                                    .size(if (isImeVisible) 24.dp else 28.dp)
                                    .clip(CircleShape)
                                    .background(clay.mint)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Add,
                                    contentDescription = "New File",
                                    tint = clay.textPrimary,
                                    modifier = Modifier.size(15.dp)
                                )
                            }
                        }
                    }

                    if (anyDirty && activeTab != null) {
                        IconButton(
                            onClick = {
                                scope.launch {
                                    viewModel.saveProjectTabToDisk(
                                        relativePath = activeTab.relativePath,
                                        overrideContent = controller.getText(),
                                        notifyUser = true
                                    )
                                }
                            },
                            modifier = Modifier.size(if (isImeVisible) 28.dp else 34.dp)
                        ) {
                            Icon(
                                Icons.Filled.Save,
                                contentDescription = "Save",
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }

                EditorFindReplaceBar(
                    visible = showFindReplace,
                    findQuery = findQuery,
                    onFindQueryChange = { findQuery = it },
                    replaceQuery = replaceQuery,
                    onReplaceQueryChange = { replaceQuery = it },
                    caseSensitive = caseSensitive,
                    onToggleCaseSensitive = { caseSensitive = !caseSensitive },
                    wholeWord = wholeWord,
                    onToggleWholeWord = { wholeWord = !wholeWord },
                    useRegex = useRegex,
                    onToggleRegex = { useRegex = !useRegex },
                    onFindPrevious = { controller.findPrevious() },
                    onFindNext = { controller.findNext() },
                    onReplaceCurrent = { controller.replaceCurrent(replaceQuery) },
                    onReplaceAll = { controller.replaceAll(replaceQuery) },
                    onClose = {
                        showFindReplace = false
                        controller.stopSearch()
                    }
                )
            }

            // Editor + Optional Split Preview / Fullscreen Preview
            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
            ) {
                val isLandscape = maxWidth >= 640.dp
                val totalWidthPx = with(density) { maxWidth.toPx().coerceAtLeast(1f) }
                val totalHeightPx = with(density) { maxHeight.toPx().coerceAtLeast(1f) }

                val isSplitModeActive = preferences.editorSplitPreviewEnabled && session.activePane == EditorViewPane.CODE
                val isSplitExpanded = isSplitModeActive && !session.isSplitCollapsed && (isLandscape || !isImeVisible)
                val isPreviewVisible = session.activePane == EditorViewPane.PREVIEW || isSplitExpanded

                // Mark pending reload when saved while hidden
                LaunchedEffect(session.previewReloadNonce) {
                    if (session.previewReloadNonce > 0) {
                        if (isPreviewVisible && projectWebViewLoadedOnce) {
                            if (preferences.liveReloadEnabled || session.activePane == EditorViewPane.PREVIEW) {
                                projectWebView?.let { wv ->
                                    pendingRestoreScrollY = wv.scrollY
                                    wv.reload()
                                }
                            } else {
                                pendingReloadWhileHidden = true
                            }
                        } else if (projectWebViewLoadedOnce) {
                            pendingReloadWhileHidden = true
                        }
                    }
                }

                // Lazy load or catch up pending reload once preview becomes visible
                LaunchedEffect(isPreviewVisible, project.entryHtmlPath) {
                    if (!isPreviewVisible) return@LaunchedEffect
                    val wv = getOrCreateProjectWebView()
                    if (!projectWebViewLoadedOnce) {
                        projectWebViewLoadedOnce = true
                        pendingReloadWhileHidden = false
                        consoleLogs.clear()
                        wv.loadUrl(LocalProjectWebViewClient.buildProjectUrl(project.id, project.entryHtmlPath))
                    } else if (pendingReloadWhileHidden) {
                        pendingReloadWhileHidden = false
                        pendingRestoreScrollY = wv.scrollY
                        wv.reload()
                    }
                }

                if (session.activePane == EditorViewPane.PREVIEW) {
                    val wv = remember(project.id) { getOrCreateProjectWebView() }
                    ProjectPreviewPane(
                        webView = wv,
                        liveReloadEnabled = preferences.liveReloadEnabled,
                        deviceWidth = session.deviceWidth,
                        consoleLogs = consoleLogs,
                        onReload = {
                            scope.launch {
                                viewModel.saveAllProjectTabsToDisk()
                                pendingRestoreScrollY = wv.scrollY
                                wv.reload()
                            }
                        },
                        onOpenInBrowser = {
                            scope.launch {
                                viewModel.saveAllProjectTabsToDisk()
                                viewModel.ensureServerStartedAndOpenBrowser(context, project)
                            }
                        },
                        onToggleLiveReload = { viewModel.setLiveReloadEnabled(!preferences.liveReloadEnabled) },
                        onSelectDeviceWidth = { viewModel.setProjectEditorDeviceWidth(it) },
                        onOpenConsole = { showConsoleSheet = true },
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    @Composable
                    fun IdeCodeArea(areaMod: Modifier) {
                        Row(modifier = areaMod.background(clay.background)) {
                            if (activeTab != null) {
                                val fileKey = "${project.id}::${activeTab.relativePath}::${activeTab.revision}"
                                SoraCodeEditorView(
                                    fileKey = fileKey,
                                    initialContent = activeTab.content,
                                    fileExtension = activeExt,
                                    preferences = preferences,
                                    isAppDark = isAppDark,
                                    controller = controller,
                                    initialCursorLine = activeTab.cursorLine,
                                    initialCursorColumn = activeTab.cursorColumn,
                                    initialSelectionEndLine = activeTab.selectionEndLine,
                                    initialSelectionEndColumn = activeTab.selectionEndColumn,
                                    onDirtySignal = { viewModel.markActiveProjectTabDirty() },
                                    onContentChanged = { updated ->
                                        viewModel.updateProjectTabContent(activeTab.relativePath, updated)
                                    },
                                    onCursorChanged = { ln, col, endLn, endCol ->
                                        viewModel.updateProjectTabCursor(activeTab.relativePath, ln, col, endLn, endCol)
                                    },
                                    onFlushStateOnDispose = { text, ln, col, endLn, endCol ->
                                        viewModel.flushProjectTabState(activeTab.relativePath, text, ln, col, endLn, endCol)
                                    },
                                    modifier = Modifier
                                        .weight(1f)
                                        .fillMaxHeight()
                                )
                                if (preferences.editorMinimapEnabled) {
                                    IsolatedCodeMinimapRail(
                                        content = activeTab.content,
                                        controller = controller
                                    )
                                }
                            } else {
                                Box(
                                    modifier = Modifier.fillMaxSize(),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text("Select a file from Explorer", color = clay.textSecondary)
                                }
                            }
                        }
                    }

                    when {
                        !isSplitModeActive -> {
                            IdeCodeArea(Modifier.fillMaxSize())
                        }
                        isSplitModeActive && session.isSplitCollapsed -> {
                            Column(modifier = Modifier.fillMaxSize()) {
                                IdeCodeArea(
                                    Modifier
                                        .fillMaxWidth()
                                        .weight(1f)
                                )
                                SplitPreviewCollapsedBar(
                                    onExpand = { viewModel.setProjectEditorSplitCollapsed(false) },
                                    onOpenFullscreenPreview = {
                                        flushCurrentTabToVm()
                                        viewModel.setProjectEditorViewPane(EditorViewPane.PREVIEW)
                                    }
                                )
                            }
                        }
                        !isSplitExpanded -> {
                            IdeCodeArea(Modifier.fillMaxSize())
                        }
                        isLandscape -> {
                            val wv = remember(project.id) { getOrCreateProjectWebView() }
                            Row(modifier = Modifier.fillMaxSize()) {
                                IdeCodeArea(
                                    Modifier
                                        .weight(session.splitRatio)
                                        .fillMaxHeight()
                                )
                                Box(
                                    modifier = Modifier
                                        .width(10.dp)
                                        .fillMaxHeight()
                                        .background(clay.sunken)
                                        .pointerInput(Unit) {
                                            detectDragGestures { change, dragAmount ->
                                                change.consume()
                                                viewModel.setProjectEditorSplitRatio(session.splitRatio + dragAmount.x / totalWidthPx)
                                            }
                                        },
                                    contentAlignment = Alignment.Center
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .width(4.dp)
                                            .height(36.dp)
                                            .clip(CircleShape)
                                            .background(clay.textSecondary.copy(alpha = 0.4f))
                                    )
                                }
                                ProjectPreviewPane(
                                    webView = wv,
                                    liveReloadEnabled = preferences.liveReloadEnabled,
                                    deviceWidth = session.deviceWidth,
                                    consoleLogs = consoleLogs,
                                    onReload = {
                                        scope.launch {
                                            viewModel.saveAllProjectTabsToDisk()
                                            pendingRestoreScrollY = wv.scrollY
                                            wv.reload()
                                        }
                                    },
                                    onOpenInBrowser = {
                                        scope.launch {
                                            viewModel.saveAllProjectTabsToDisk()
                                            viewModel.ensureServerStartedAndOpenBrowser(context, project)
                                        }
                                    },
                                    onToggleLiveReload = { viewModel.setLiveReloadEnabled(!preferences.liveReloadEnabled) },
                                    onSelectDeviceWidth = { viewModel.setProjectEditorDeviceWidth(it) },
                                    onOpenConsole = { showConsoleSheet = true },
                                    onCollapseSplit = { viewModel.setProjectEditorSplitCollapsed(true) },
                                    modifier = Modifier
                                        .weight(1f - session.splitRatio)
                                        .fillMaxHeight()
                                )
                            }
                        }
                        else -> {
                            val wv = remember(project.id) { getOrCreateProjectWebView() }
                            Column(modifier = Modifier.fillMaxSize()) {
                                IdeCodeArea(
                                    Modifier
                                        .fillMaxWidth()
                                        .weight(session.splitRatio)
                                )
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(10.dp)
                                        .background(clay.sunken)
                                        .pointerInput(Unit) {
                                            detectDragGestures { change, dragAmount ->
                                                change.consume()
                                                viewModel.setProjectEditorSplitRatio(session.splitRatio + dragAmount.y / totalHeightPx)
                                            }
                                        },
                                    contentAlignment = Alignment.Center
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .width(40.dp)
                                            .height(4.dp)
                                            .clip(CircleShape)
                                            .background(clay.textSecondary.copy(alpha = 0.4f))
                                    )
                                }
                                ProjectPreviewPane(
                                    webView = wv,
                                    liveReloadEnabled = preferences.liveReloadEnabled,
                                    deviceWidth = session.deviceWidth,
                                    consoleLogs = consoleLogs,
                                    onReload = {
                                        scope.launch {
                                            viewModel.saveAllProjectTabsToDisk()
                                            pendingRestoreScrollY = wv.scrollY
                                            wv.reload()
                                        }
                                    },
                                    onOpenInBrowser = {
                                        scope.launch {
                                            viewModel.saveAllProjectTabsToDisk()
                                            viewModel.ensureServerStartedAndOpenBrowser(context, project)
                                        }
                                    },
                                    onToggleLiveReload = { viewModel.setLiveReloadEnabled(!preferences.liveReloadEnabled) },
                                    onSelectDeviceWidth = { viewModel.setProjectEditorDeviceWidth(it) },
                                    onOpenConsole = { showConsoleSheet = true },
                                    onCollapseSplit = { viewModel.setProjectEditorSplitCollapsed(true) },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .weight(1f - session.splitRatio)
                                )
                            }
                        }
                    }
                }
            }

            // Symbol row pinned directly above the keyboard as the LAST child of the root column
            if (session.activePane == EditorViewPane.CODE && preferences.editorShowSymbolBar) {
                SymbolKeyboardBar(
                    customSymbolsRaw = preferences.editorCustomSymbols,
                    canUndo = controller.canUndo || (activeTab?.undoStack?.isNotEmpty() == true),
                    canRedo = controller.canRedo || (activeTab?.redoStack?.isNotEmpty() == true),
                    onAction = { action ->
                        when (action) {
                            SymbolKeyAction.Undo -> {
                                if (activeTab != null) {
                                    if (controller.canUndo) {
                                        controller.undo()
                                        viewModel.updateProjectTabContent(activeTab.relativePath, controller.getText())
                                    } else {
                                        viewModel.undoProjectActiveTab()
                                    }
                                }
                            }
                            SymbolKeyAction.Redo -> {
                                if (activeTab != null) {
                                    if (controller.canRedo) {
                                        controller.redo()
                                        viewModel.updateProjectTabContent(activeTab.relativePath, controller.getText())
                                    } else {
                                        viewModel.redoProjectActiveTab()
                                    }
                                }
                            }
                            SymbolKeyAction.SmartTab -> controller.handleSmartTab(preferences.editorTabSize)
                            is SymbolKeyAction.Insert -> controller.insertText(action.text)
                            is SymbolKeyAction.MoveCursor -> controller.moveCursor(action.dx, action.dy)
                        }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(clay.surface)
                )
            }
        }
    }

    if (showGoToLine) {
        EditorGoToLineDialog(
            onDismiss = { showGoToLine = false },
            onJumpToLine = { controller.jumpToLine(it) }
        )
    }

    if (showDiffSheet && activeTab != null) {
        DiffReviewSheet(
            filename = activeTab.relativePath,
            currentContent = controller.getText(),
            onDismiss = { showDiffSheet = false },
            onApplyReplacement = { replacement ->
                showDiffSheet = false
                val prev = controller.getText()
                scope.launch {
                    viewModel.saveEditorSnapshot(project.id, activeTab.relativePath, prev, "paste_replace")
                    viewModel.pushProjectTabSnapshotExplicit(activeTab.relativePath, prev, replacement)
                    viewModel.saveProjectTabToDisk(activeTab.relativePath, overrideContent = replacement, notifyUser = false)
                    viewModel.postMessage("Replaced ${activeTab.relativePath.substringAfterLast('/')} (snapshot saved)")
                }
            }
        )
    }

    if (showNewFileSheet) {
        val availableFolders = remember(project.id, fileTreeVersion) {
            viewModel.fileManager.listAllDirectories(project.id)
        }
        val htmlPages = remember(project.id, project.updatedAt, fileTreeVersion) {
            viewModel.listHtmlPagesForProject(project.id)
        }
        NewFileWithBoilerplateSheet(
            availableFolders = availableFolders,
            htmlPages = htmlPages,
            defaultEntryHtml = project.entryHtmlPath,
            onDismiss = { showNewFileSheet = false },
            onCreateFile = { relPath, starter, linkTarget ->
                showNewFileSheet = false
                viewModel.createNewProjectFileInEditor(relPath, starter, linkTarget)
                fileTreeVersion++
            }
        )
    }

    if (showNewFolderDialog) {
        AlertDialog(
            onDismissRequest = { showNewFolderDialog = false },
            containerColor = clay.surface,
            shape = RoundedCornerShape(26.dp),
            title = { Text("New Folder", color = clay.textPrimary) },
            text = {
                ClaySunkenTextField(
                    value = newFolderName,
                    onValueChange = { newFolderName = it },
                    placeholder = "Folder path (e.g. components or assets/img)",
                    cornerRadius = 16.dp,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                ClayCapsuleButton(
                    onClick = {
                        val trimmed = newFolderName.trim().trim('/')
                        if (trimmed.isNotBlank()) {
                            viewModel.createNewFolderInEditor(trimmed)
                            fileTreeVersion++
                        }
                        showNewFolderDialog = false
                    },
                    enabled = newFolderName.isNotBlank(),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp)
                ) {
                    Text("Create", style = MaterialTheme.typography.labelLarge)
                }
            },
            dismissButton = {
                TextButton(onClick = { showNewFolderDialog = false }) { Text("Cancel") }
            }
        )
    }

    val targetRename = renamingNodePath
    if (targetRename != null) {
        AlertDialog(
            onDismissRequest = { renamingNodePath = null },
            containerColor = clay.surface,
            shape = RoundedCornerShape(26.dp),
            title = { Text("Rename File / Folder", color = clay.textPrimary) },
            text = {
                ClaySunkenTextField(
                    value = renameInput,
                    onValueChange = { renameInput = it },
                    placeholder = "New name",
                    cornerRadius = 16.dp,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                ClayCapsuleButton(
                    onClick = {
                        val trimmed = renameInput.trim()
                        if (trimmed.isNotBlank()) {
                            viewModel.renameFileInEditor(targetRename, trimmed)
                            fileTreeVersion++
                        }
                        renamingNodePath = null
                    },
                    enabled = renameInput.isNotBlank(),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp)
                ) {
                    Text("Rename", style = MaterialTheme.typography.labelLarge)
                }
            },
            dismissButton = {
                TextButton(onClick = { renamingNodePath = null }) { Text("Cancel") }
            }
        )
    }

    if (showGlobalSearchSheet) {
        ProjectGlobalSearchSheet(
            projectId = project.id,
            fileManager = viewModel.fileManager,
            onDismiss = { showGlobalSearchSheet = false },
            onJumpToMatch = { rel, line ->
                showGlobalSearchSheet = false
                viewModel.openProjectFileInCurrentEditor(rel, line)
            },
            onReplaceAll = { q, r, caseSens ->
                viewModel.replaceAllInProject(project.id, q, r, caseSens)
            },
            onNotify = { viewModel.postMessage(it) }
        )
    }

    if (showConsoleSheet) {
        ConsoleBottomSheet(
            logs = consoleLogs.toList(),
            projectDir = projectDir,
            onDismiss = { showConsoleSheet = false },
            onClearLogs = { consoleLogs.clear() },
            onEvaluateJs = { script ->
                projectWebView?.evaluateJavascript(script) { result ->
                    if (!result.isNullOrBlank() && result != "null") {
                        consoleLogs.add(
                            WebConsoleEntry(
                                level = "LOG",
                                message = "=> $result",
                                sourceId = activeTab?.relativePath ?: project.entryHtmlPath,
                                relativeFilePath = activeTab?.relativePath,
                                lineNumber = 0,
                                sourceType = "CONSOLE"
                            )
                        )
                    }
                }
            },
            onJumpToFileLine = { rel, ln ->
                showConsoleSheet = false
                viewModel.openProjectFileInCurrentEditor(rel, ln)
                viewModel.setProjectEditorViewPane(EditorViewPane.CODE)
            },
            onCopiedForAi = { viewModel.postMessage(it) }
        )
    }
}
