package com.example.viewmodel

import android.app.Application
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.webkit.WebStorage
import androidx.core.content.pm.ShortcutInfoCompat
import androidx.core.content.pm.ShortcutManagerCompat
import androidx.core.graphics.drawable.IconCompat
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.MainActivity
import com.example.R
import com.example.data.AnimationPreference
import com.example.data.AnimationSpeed
import com.example.data.AppIconShape
import com.example.data.AppIconSize
import com.example.data.AppLanguage
import com.example.data.AutoLockTimeout
import com.example.data.BackgroundMode
import com.example.data.BackupReminderFrequency
import com.example.data.ClayButtonShape
import com.example.data.ClayCardStyle
import com.example.data.ClayDensity
import com.example.data.ContrastLevel
import com.example.data.DateFormatStyle
import com.example.data.EditorDefaultView
import com.example.data.EditorFontPreset
import com.example.data.EditorRecentItem
import com.example.data.EditorRecentKind
import com.example.data.EditorThemePreset
import com.example.data.ExternalLinkPolicy
import com.example.data.FabPositionMode
import com.example.data.FabVisibilityMode
import com.example.data.FontWeightOption
import com.example.data.HomeSectionId
import com.example.data.IconStyleMode
import com.example.data.LauncherLayoutMode
import com.example.data.LockMethod
import com.example.data.NavBarStyle
import com.example.data.NavLabelMode
import com.example.data.PerformanceMode
import com.example.data.PreferencesRepository
import com.example.data.PreviewDeviceWidth
import com.example.data.ProjectCardSize
import com.example.data.ProjectDao
import com.example.data.ProjectOrientation
import com.example.data.ReadyThemeBundle
import com.example.data.RunnerBackBehavior
import com.example.data.RunnerLoadingStyle
import com.example.data.SettingsCategory
import com.example.data.SortOption
import com.example.data.StorageUnitMode
import com.example.data.SurfaceTonePreset
import com.example.data.TransitionStyle
import com.example.data.TunnelProvider
import com.example.data.WallpaperPreset
import com.example.data.WebNestDatabase
import com.example.data.WebNestPreferences
import com.example.data.WebProjectEntity
import com.example.engine.BackupPreviewInfo
import com.example.engine.BackupRestoreMode
import com.example.engine.BackupRestoreResult
import com.example.engine.GitHubRepoRef
import com.example.engine.ImageOptimizeResult
import com.example.engine.ImageOptimizerManager
import com.example.engine.LocalHttpServerService
import com.example.engine.LocalProjectWebViewClient
import com.example.engine.LocalServerStatus
import com.example.engine.OfflineFixProgress
import com.example.engine.OfflineFixerManager
import com.example.engine.OnlineTunnelStatus
import com.example.engine.PlaygroundHtmlHelper
import com.example.engine.ProjectFileInfo
import com.example.engine.ProjectFileManager
import com.example.engine.ProjectHealthAnalyzer
import com.example.engine.ProjectHealthReport
import com.example.engine.ProjectImageAsset
import com.example.engine.ProjectVersionEntry
import com.example.engine.RemoteImportManager
import com.example.engine.ReplaceSummary
import com.example.engine.ScreenshotCaptureHelper
import com.example.engine.SecurityCryptoManager
import com.example.engine.ServerRequestLog
import com.example.engine.ServerRuntimeConfig
import com.example.engine.StagedImportData
import com.example.engine.TrashItem
import com.example.engine.TrashItemType
import com.example.engine.VersionFileDiff
import com.example.engine.VersionHistoryManager
import com.example.engine.WebCodeFormatter
import com.example.engine.WebConsoleEntry
import com.example.engine.ZipProjectManager
import com.example.ui.components.ProjectImageCache
import com.example.ui.editor.EditorTemplatesCatalog
import com.example.ui.editor.TextMateManager
import com.example.ui.editor.WebStarterTemplate
import com.example.ui.screens.ProjectWorkspaceTab
import com.example.ui.theme.AccentPreset
import com.example.ui.theme.SurfaceThemeStyle
import com.example.ui.theme.ThemeMode
import com.example.ui.theme.TypographyPreset
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.File

enum class WebNestTab {
    HOME,
    PROJECTS,
    EDITOR,
    SERVER,
    SETTINGS
}

enum class EditorStudioMode {
    HOME,
    PLAYGROUND,
    PROJECT
}

enum class EditorViewPane(val label: String) {
    CODE("Code"),
    PREVIEW("Preview")
}

enum class PlaygroundLanguageTab(val label: String, val extension: String) {
    HTML("HTML", "html"),
    CSS("CSS", "css"),
    JS("JS", "js")
}

data class PlaygroundTabBuffer(
    val tab: PlaygroundLanguageTab,
    val content: String,
    val cursorLine: Int = 1,
    val cursorColumn: Int = 1,
    val selectionEndLine: Int = 1,
    val selectionEndColumn: Int = 1,
    val undoStack: List<String> = emptyList(),
    val redoStack: List<String> = emptyList(),
    val revision: Int = 0
)

data class PlaygroundSessionState(
    val html: PlaygroundTabBuffer = PlaygroundTabBuffer(PlaygroundLanguageTab.HTML, DEFAULT_PLAYGROUND_HTML),
    val css: PlaygroundTabBuffer = PlaygroundTabBuffer(PlaygroundLanguageTab.CSS, DEFAULT_PLAYGROUND_CSS),
    val js: PlaygroundTabBuffer = PlaygroundTabBuffer(PlaygroundLanguageTab.JS, DEFAULT_PLAYGROUND_JS),
    val activeTab: PlaygroundLanguageTab = PlaygroundLanguageTab.HTML,
    val activePane: EditorViewPane = EditorViewPane.CODE,
    val showPreview: Boolean = false,
    val isSplitCollapsed: Boolean = false,
    val isFullscreenPreview: Boolean = false,
    val splitRatio: Float = 0.52f,
    val deviceWidth: PreviewDeviceWidth = PreviewDeviceWidth.RESPONSIVE,
    val runNonce: Int = 0,
    val lastEditedAt: Long = 0L
) {
    fun bufferFor(tab: PlaygroundLanguageTab): PlaygroundTabBuffer = when (tab) {
        PlaygroundLanguageTab.HTML -> html
        PlaygroundLanguageTab.CSS -> css
        PlaygroundLanguageTab.JS -> js
    }

    fun hasContent(): Boolean {
        return html.content.isNotBlank() || css.content.isNotBlank() || js.content.isNotBlank()
    }
}

private val DEFAULT_PLAYGROUND_HTML = EditorTemplatesCatalog.templates.first().html
private val DEFAULT_PLAYGROUND_CSS = EditorTemplatesCatalog.templates.first().css
private val DEFAULT_PLAYGROUND_JS = EditorTemplatesCatalog.templates.first().js

data class ProjectEditorTabBuffer(
    val relativePath: String,
    val content: String,
    val isDirty: Boolean = false,
    val cursorLine: Int = 1,
    val cursorColumn: Int = 1,
    val selectionEndLine: Int = 1,
    val selectionEndColumn: Int = 1,
    val undoStack: List<String> = emptyList(),
    val redoStack: List<String> = emptyList(),
    val revision: Int = 0
)

data class ProjectEditorSessionState(
    val project: WebProjectEntity,
    val openTabs: List<ProjectEditorTabBuffer>,
    val activeTabPath: String,
    val activePane: EditorViewPane = EditorViewPane.CODE,
    val showSplitPreview: Boolean = false,
    val isSplitCollapsed: Boolean = false,
    val isFullscreenPreview: Boolean = false,
    val splitRatio: Float = 0.54f,
    val deviceWidth: PreviewDeviceWidth = PreviewDeviceWidth.RESPONSIVE,
    val pendingJumpLine: Int? = null,
    val previewReloadNonce: Int = 0
)

sealed class UnlockTarget {
    data object GlobalWorkspace : UnlockTarget()
    data class ProtectedProject(val project: WebProjectEntity) : UnlockTarget()
    data class ProtectedWorkspace(val project: WebProjectEntity, val initialTab: ProjectWorkspaceTab) : UnlockTarget()
    data object ProtectedSettings : UnlockTarget()
}

enum class DuplicateImportResolution {
    REPLACE,
    KEEP_BOTH,
    CANCEL
}

data class ImportProgressState(
    val title: String,
    val progress: Float,
    val statusText: String
)

data class PendingDuplicateImport(
    val staged: StagedImportData,
    val existing: WebProjectEntity,
    val customName: String?,
    val category: String,
    val accentColorHex: String,
    val iconKey: String
)

class WebNestViewModel(application: Application) : AndroidViewModel(application) {

    private val database = WebNestDatabase.getInstance(application)
    private val projectDao: ProjectDao = database.projectDao()
    val preferencesRepository = PreferencesRepository(application)
    val zipManager = ZipProjectManager(application)
    val fileManager = ProjectFileManager(application)
    val versionHistoryManager = VersionHistoryManager(application)
    val healthAnalyzer = ProjectHealthAnalyzer(application)
    val offlineFixerManager = OfflineFixerManager(application)
    val remoteImportManager = RemoteImportManager(application)

    val preferences: StateFlow<WebNestPreferences> = preferencesRepository.preferencesFlow
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = WebNestPreferences()
        )

    val serverStatus: StateFlow<LocalServerStatus> = LocalHttpServerService.serverStatus
    val onlineTunnelStatus: StateFlow<OnlineTunnelStatus> = LocalHttpServerService.onlineTunnelStatus
    val requestLogs: StateFlow<List<ServerRequestLog>> = LocalHttpServerService.requestLogs
    val offlineFixProgress: StateFlow<OfflineFixProgress> = offlineFixerManager.progress

    val allProjects: StateFlow<List<WebProjectEntity>> = projectDao.observeAllProjects()
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    private val _currentTab = MutableStateFlow(WebNestTab.HOME)
    val currentTab: StateFlow<WebNestTab> = _currentTab.asStateFlow()

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _selectedCategory = MutableStateFlow("All")
    val selectedCategory: StateFlow<String> = _selectedCategory.asStateFlow()

    private val _selectedCollection = MutableStateFlow("All")
    val selectedCollection: StateFlow<String> = _selectedCollection.asStateFlow()

    private val _onlyFavorites = MutableStateFlow(false)
    val onlyFavorites: StateFlow<Boolean> = _onlyFavorites.asStateFlow()

    private val _sortOption = MutableStateFlow(SortOption.RECENTLY_OPENED)
    val sortOption: StateFlow<SortOption> = _sortOption.asStateFlow()

    private val _activeRunningProject = MutableStateFlow<WebProjectEntity?>(null)
    val activeRunningProject: StateFlow<WebProjectEntity?> = _activeRunningProject.asStateFlow()

    private val _activeWorkspaceProject = MutableStateFlow<WebProjectEntity?>(null)
    val activeWorkspaceProject: StateFlow<WebProjectEntity?> = _activeWorkspaceProject.asStateFlow()

    private val _activeWorkspaceInitialTab = MutableStateFlow(ProjectWorkspaceTab.OVERVIEW)
    val activeWorkspaceInitialTab: StateFlow<ProjectWorkspaceTab> = _activeWorkspaceInitialTab.asStateFlow()

    private val _editorStudioMode = MutableStateFlow(EditorStudioMode.HOME)
    val editorStudioMode: StateFlow<EditorStudioMode> = _editorStudioMode.asStateFlow()

    private val _playgroundSession = MutableStateFlow(PlaygroundSessionState())
    val playgroundSession: StateFlow<PlaygroundSessionState> = _playgroundSession.asStateFlow()

    private val _projectEditorSession = MutableStateFlow<ProjectEditorSessionState?>(null)
    val projectEditorSession: StateFlow<ProjectEditorSessionState?> = _projectEditorSession.asStateFlow()

    private val _hasSavedPlaygroundOnDisk = MutableStateFlow(false)
    val hasSavedPlaygroundOnDisk: StateFlow<Boolean> = _hasSavedPlaygroundOnDisk.asStateFlow()

    private var playgroundPersistJob: Job? = null
    private var playgroundSnapshotJob: Job? = null
    private var projectSnapshotJobs = mutableMapOf<String, Job>()

    private val _inspectingProject = MutableStateFlow<WebProjectEntity?>(null)
    val inspectingProject: StateFlow<WebProjectEntity?> = _inspectingProject.asStateFlow()

    private val _pendingReplaceProject = MutableStateFlow<WebProjectEntity?>(null)
    val pendingReplaceProject: StateFlow<WebProjectEntity?> = _pendingReplaceProject.asStateFlow()

    private val _pendingExportProject = MutableStateFlow<WebProjectEntity?>(null)
    val pendingExportProject: StateFlow<WebProjectEntity?> = _pendingExportProject.asStateFlow()

    private val _showQuickBuildSheet = MutableStateFlow(false)
    val showQuickBuildSheet: StateFlow<Boolean> = _showQuickBuildSheet.asStateFlow()

    private val _unlockTarget = MutableStateFlow<UnlockTarget?>(null)
    val unlockTarget: StateFlow<UnlockTarget?> = _unlockTarget.asStateFlow()

    private val _isSettingsUnlockedThisSession = MutableStateFlow(false)

    private val _isBusy = MutableStateFlow(false)
    val isBusy: StateFlow<Boolean> = _isBusy.asStateFlow()

    private val _statusBanner = MutableStateFlow<String?>(null)
    val statusBanner: StateFlow<String?> = _statusBanner.asStateFlow()

    private val _totalStorageBytes = MutableStateFlow(0L)
    val totalStorageBytes: StateFlow<Long> = _totalStorageBytes.asStateFlow()

    // Phase 3 StateFlows: Version History, Recycle Bin, Health Check, Origin Storage
    private val _trashItems = MutableStateFlow<List<TrashItem>>(emptyList())
    val trashItems: StateFlow<List<TrashItem>> = _trashItems.asStateFlow()

    private val _showRecycleBinSheet = MutableStateFlow(false)
    val showRecycleBinSheet: StateFlow<Boolean> = _showRecycleBinSheet.asStateFlow()

    private val _activeVersionHistoryProject = MutableStateFlow<WebProjectEntity?>(null)
    val activeVersionHistoryProject: StateFlow<WebProjectEntity?> = _activeVersionHistoryProject.asStateFlow()

    private val _versionHistory = MutableStateFlow<List<ProjectVersionEntry>>(emptyList())
    val versionHistory: StateFlow<List<ProjectVersionEntry>> = _versionHistory.asStateFlow()

    private val _activeHealthCheckProject = MutableStateFlow<WebProjectEntity?>(null)
    val activeHealthCheckProject: StateFlow<WebProjectEntity?> = _activeHealthCheckProject.asStateFlow()

    private val _healthReport = MutableStateFlow<ProjectHealthReport?>(null)
    val healthReport: StateFlow<ProjectHealthReport?> = _healthReport.asStateFlow()

    private val _projectOriginStorageBytes = MutableStateFlow<Map<String, Long>>(emptyMap())
    val projectOriginStorageBytes: StateFlow<Map<String, Long>> = _projectOriginStorageBytes.asStateFlow()

    // Phase 4 StateFlows: Import progress, Duplicate import, Image optimizer, Backup preview/restore
    private val _importProgress = MutableStateFlow<ImportProgressState?>(null)
    val importProgress: StateFlow<ImportProgressState?> = _importProgress.asStateFlow()

    private val _pendingDuplicateImport = MutableStateFlow<PendingDuplicateImport?>(null)
    val pendingDuplicateImport: StateFlow<PendingDuplicateImport?> = _pendingDuplicateImport.asStateFlow()

    private val _activeImageOptimizerProject = MutableStateFlow<WebProjectEntity?>(null)
    val activeImageOptimizerProject: StateFlow<WebProjectEntity?> = _activeImageOptimizerProject.asStateFlow()

    private val _projectImages = MutableStateFlow<List<ProjectImageAsset>>(emptyList())
    val projectImages: StateFlow<List<ProjectImageAsset>> = _projectImages.asStateFlow()

    private val _isOptimizingImages = MutableStateFlow(false)
    val isOptimizingImages: StateFlow<Boolean> = _isOptimizingImages.asStateFlow()

    private val _lastOptimizeResults = MutableStateFlow<List<ImageOptimizeResult>>(emptyList())
    val lastOptimizeResults: StateFlow<List<ImageOptimizeResult>> = _lastOptimizeResults.asStateFlow()

    private val _pendingBackupPreview = MutableStateFlow<BackupPreviewInfo?>(null)
    val pendingBackupPreview: StateFlow<BackupPreviewInfo?> = _pendingBackupPreview.asStateFlow()

    private val _backupRestoreSummary = MutableStateFlow<BackupRestoreResult?>(null)
    val backupRestoreSummary: StateFlow<BackupRestoreResult?> = _backupRestoreSummary.asStateFlow()

    private var lastBackgroundTimestamp: Long = 0L
    private var clipboardClearJob: Job? = null

    private data class FilterCriteria(
        val query: String,
        val category: String,
        val collection: String,
        val favOnly: Boolean,
        val sort: SortOption
    )

    private val filterCriteriaFlow = combine(
        _searchQuery,
        _selectedCategory,
        _selectedCollection,
        _onlyFavorites,
        _sortOption
    ) { query, category, collection, favOnly, sort ->
        FilterCriteria(query, category, collection, favOnly, sort)
    }

    val filteredProjects: StateFlow<List<WebProjectEntity>> = combine(
        allProjects,
        filterCriteriaFlow
    ) { projects, criteria ->
        projects
            .filter { proj ->
                val matchesCategory = criteria.category == "All" ||
                    proj.category.equals(criteria.category, ignoreCase = true)
                val matchesCollection = criteria.collection == "All" ||
                    proj.collections.split(',').any { it.trim().equals(criteria.collection, ignoreCase = true) }
                val matchesFav = !criteria.favOnly || proj.isFavorite
                val matchesQuery = criteria.query.isBlank() ||
                    proj.name.contains(criteria.query, ignoreCase = true) ||
                    proj.description.contains(criteria.query, ignoreCase = true) ||
                    proj.category.contains(criteria.query, ignoreCase = true) ||
                    proj.tags.contains(criteria.query, ignoreCase = true) ||
                    proj.collections.contains(criteria.query, ignoreCase = true)
                matchesCategory && matchesCollection && matchesFav && matchesQuery
            }
            .let { list ->
                val comparator = when (criteria.sort) {
                    SortOption.RECENTLY_OPENED -> compareByDescending<WebProjectEntity> { it.isPinned }
                        .thenByDescending { it.lastOpenedAt ?: 0L }
                        .thenByDescending { it.updatedAt }
                    SortOption.NAME_ASC -> compareByDescending<WebProjectEntity> { it.isPinned }
                        .thenBy { it.name.lowercase() }
                    SortOption.DATE_ADDED -> compareByDescending<WebProjectEntity> { it.isPinned }
                        .thenByDescending { it.createdAt }
                    SortOption.MOST_LAUNCHED -> compareByDescending<WebProjectEntity> { it.isPinned }
                        .thenByDescending { it.launchCount }
                    SortOption.STORAGE_SIZE -> compareByDescending<WebProjectEntity> { it.isPinned }
                        .thenByDescending { it.storageBytes }
                    SortOption.CUSTOM -> compareByDescending<WebProjectEntity> { it.isPinned }
                        .thenBy { it.customOrder }
                        .thenByDescending { it.createdAt }
                }
                list.sortedWith(comparator)
            }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )

    init {
        viewModelScope.launch {
            val initialPrefs = preferencesRepository.preferencesFlow.first()
            // Purge expired Recycle Bin items (>trashRetentionDays)
            versionHistoryManager.purgeExpiredTrash(initialPrefs.trashRetentionDays)

            // Remove any stale temporary Quick Run projects from prior sessions
            projectDao.getTemporaryProjectIds().forEach { tempId ->
                zipManager.deleteProjectFiles(tempId)
            }
            projectDao.deleteTemporaryProjects()

            // Remove any legacy demo/starter projects if present from an earlier version
            val existing = projectDao.getAllProjectsOnce()
            existing.filter { it.id.startsWith("starter-") }.forEach { demo ->
                zipManager.deleteProjectFiles(demo.id)
                projectDao.deleteProjectById(demo.id)
            }

            syncRuntimeConfig(initialPrefs)
            if (initialPrefs.appLockEnabled &&
                hasLockCredential(initialPrefs) &&
                !initialPrefs.lockSelectedProjectsOnly
            ) {
                _unlockTarget.value = UnlockTarget.GlobalWorkspace
            }
            if (initialPrefs.serverAutoStart && !serverStatus.value.isRunning) {
                LocalHttpServerService.startServer(
                    getApplication(),
                    initialPrefs.serverPort,
                    initialPrefs.serverAllowLan
                )
            }
            loadPlaygroundSessionFromDisk()
            TextMateManager.prewarmAsync(getApplication())
            refreshTrashItems()
            refreshStorageSize()
        }

        viewModelScope.launch {
            preferencesRepository.preferencesFlow.collect { prefs ->
                syncRuntimeConfig(prefs)
            }
        }
    }

    private fun hasLockCredential(prefs: WebNestPreferences): Boolean {
        return SecurityCryptoManager.hasAnyCredential(
            prefs.encryptedCredentialVerifier,
            prefs.credentialHash
        )
    }

    private fun syncRuntimeConfig(prefs: WebNestPreferences) {
        LocalHttpServerService.updateRuntimeConfig(
            ServerRuntimeConfig(
                corsEnabled = prefs.serverCorsEnabled,
                custom404Html = prefs.serverCustom404Html,
                autoStopMinutes = prefs.serverAutoStopMinutes,
                wifiPinEnabled = prefs.serverWifiPinEnabled,
                wifiPin = prefs.serverWifiPin,
                liveReloadEnabled = prefs.liveReloadEnabled,
                remoteConsoleEnabled = prefs.serverRemoteConsole,
                shareOnlineProvider = prefs.shareOnlineProvider,
                shareOnlineAutoOffMinutes = prefs.shareOnlineAutoOffMinutes,
                shareOnlinePasswordEnabled = prefs.shareOnlinePasswordEnabled,
                shareOnlinePassword = prefs.shareOnlinePassword,
                maxLogCount = prefs.serverMaxLogs,
                showNotificationActions = prefs.serverShowNotificationActions
            )
        )
    }

    fun selectTab(tab: WebNestTab) {
        val prefs = preferences.value
        if (tab == WebNestTab.SETTINGS &&
            prefs.appLockEnabled &&
            prefs.protectSettingsScreen &&
            hasLockCredential(prefs) &&
            !_isSettingsUnlockedThisSession.value
        ) {
            _unlockTarget.value = UnlockTarget.ProtectedSettings
            return
        }
        _currentTab.value = tab
    }

    fun updateSearchQuery(query: String) {
        _searchQuery.value = query
    }

    fun selectCategory(category: String) {
        _selectedCategory.value = category
    }

    fun toggleOnlyFavorites() {
        _onlyFavorites.value = !_onlyFavorites.value
    }

    fun setSortOption(option: SortOption) {
        _sortOption.value = option
    }

    fun dismissStatusBanner() {
        _statusBanner.value = null
    }

    fun postMessage(msg: String) {
        _statusBanner.value = msg
    }

    fun launchProjectById(projectId: String) {
        viewModelScope.launch {
            val project = projectDao.getProjectById(projectId)
            if (project != null) {
                requestLaunchProject(project)
            }
        }
    }

    fun requestLaunchProject(project: WebProjectEntity) {
        val prefs = preferences.value
        if (project.isProtected && prefs.appLockEnabled && hasLockCredential(prefs)) {
            _unlockTarget.value = UnlockTarget.ProtectedProject(project)
        } else {
            launchProjectImmediate(project)
        }
    }

    private fun launchProjectImmediate(project: WebProjectEntity) {
        // Open overlay immediately without blocking on Room disk writes; metadata is persisted after first render.
        _activeRunningProject.value = project
    }

    fun markProjectOpenedAsync(projectId: String) {
        viewModelScope.launch(Dispatchers.IO) {
            val current = projectDao.getProjectById(projectId) ?: return@launch
            if (current.isTemporary) return@launch
            val updated = current.copy(
                lastOpenedAt = System.currentTimeMillis(),
                launchCount = current.launchCount + 1
            )
            projectDao.updateProject(updated)
            if (_activeRunningProject.value?.id == projectId) {
                _activeRunningProject.value = updated
            }
        }
    }

    fun closeRunningProject() {
        val current = _activeRunningProject.value
        _activeRunningProject.value = null
        if (current?.isTemporary == true) {
            viewModelScope.launch {
                zipManager.deleteProjectFiles(current.id)
                projectDao.deleteProjectById(current.id)
                refreshStorageSize()
            }
        }
    }

    fun openProjectWorkspace(
        project: WebProjectEntity,
        initialTab: ProjectWorkspaceTab = ProjectWorkspaceTab.OVERVIEW
    ) {
        val prefs = preferences.value
        if (project.isProtected && prefs.appLockEnabled && hasLockCredential(prefs)) {
            _unlockTarget.value = UnlockTarget.ProtectedWorkspace(project, initialTab)
        } else {
            _activeWorkspaceInitialTab.value = initialTab
            _activeWorkspaceProject.value = project
            refreshProjectOriginStorage(project.id)
        }
    }

    fun closeProjectWorkspace() {
        _activeWorkspaceProject.value = null
    }

    fun openCodeEditor(
        project: WebProjectEntity,
        relativePath: String? = null,
        lineNumber: Int? = null
    ) {
        val targetFile = relativePath?.takeIf { it.isNotBlank() } ?: project.entryHtmlPath.ifBlank { "index.html" }
        _activeRunningProject.value = null
        _activeWorkspaceProject.value = null
        _editorStudioMode.value = EditorStudioMode.PROJECT
        _currentTab.value = WebNestTab.EDITOR

        viewModelScope.launch {
            val currentSession = _projectEditorSession.value
            if (currentSession != null && currentSession.project.id == project.id) {
                openOrSwitchProjectEditorTabInternal(targetFile, lineNumber)
            } else {
                val res = fileManager.readTextFile(project.id, targetFile)
                val initialText = res.getOrElse { "" }
                val defaultPane = if (preferences.value.editorDefaultView == EditorDefaultView.PREVIEW) {
                    EditorViewPane.PREVIEW
                } else {
                    EditorViewPane.CODE
                }
                _projectEditorSession.value = ProjectEditorSessionState(
                    project = project,
                    openTabs = listOf(
                        ProjectEditorTabBuffer(
                            relativePath = targetFile,
                            content = initialText,
                            isDirty = false,
                            cursorLine = lineNumber ?: 1,
                            cursorColumn = 1
                        )
                    ),
                    activeTabPath = targetFile,
                    activePane = defaultPane,
                    isFullscreenPreview = defaultPane == EditorViewPane.PREVIEW,
                    pendingJumpLine = lineNumber
                )
            }
            recordEditorRecent(
                EditorRecentItem(
                    id = "file::${project.id}::$targetFile",
                    kind = EditorRecentKind.PROJECT_FILE,
                    title = targetFile.substringAfterLast('/'),
                    subtitle = "${project.name} • $targetFile",
                    projectId = project.id,
                    relativePath = targetFile,
                    lastEditedAt = System.currentTimeMillis()
                )
            )
        }
    }

    fun openEditorHome() {
        _editorStudioMode.value = EditorStudioMode.HOME
        _currentTab.value = WebNestTab.EDITOR
    }

    fun closeEditorProjectToHome() {
        val sessionProject = _projectEditorSession.value?.project
        _editorStudioMode.value = EditorStudioMode.HOME
        if (sessionProject != null) {
            viewModelScope.launch {
                saveAllProjectTabsToDisk()
                val prefs = preferences.value
                if (prefs.autoSnapshotOnSessionEnd && !sessionProject.isTemporary) {
                    versionHistoryManager.saveSnapshot(
                        projectId = sessionProject.id,
                        name = "Session end",
                        reason = "session_end",
                        maxVersions = prefs.versionHistoryLimit,
                        forceIfUnchanged = false
                    )
                }
                refreshProjectAfterFileChange(sessionProject.id)
            }
        }
    }

    private suspend fun recordEditorRecent(item: EditorRecentItem) {
        preferencesRepository.recordRecentEditorSession(item)
    }

    fun clearRecentEditorSessions() {
        viewModelScope.launch { preferencesRepository.clearRecentEditorSessions() }
    }

    fun openRecentEditorItem(item: EditorRecentItem) {
        when (item.kind) {
            EditorRecentKind.PLAYGROUND -> resumePlayground()
            EditorRecentKind.PROJECT, EditorRecentKind.PROJECT_FILE -> {
                val pid = item.projectId ?: return
                val proj = allProjects.value.firstOrNull { it.id == pid }
                if (proj != null) {
                    openCodeEditor(proj, item.relativePath ?: proj.entryHtmlPath, null)
                } else {
                    _statusBanner.value = "Project is no longer in your library"
                }
            }
        }
    }

    // ==================== PLAYGROUND OPERATIONS ====================

    private fun playgroundDir(): File =
        File(getApplication<Application>().filesDir, "playground").apply { if (!exists()) mkdirs() }

    private fun playgroundSessionFile(): File = File(playgroundDir(), "session.json")
    private fun playgroundPreviewFile(): File = File(playgroundDir(), "preview.html")

    private suspend fun loadPlaygroundSessionFromDisk() = withContext(Dispatchers.IO) {
        val file = playgroundSessionFile()
        if (!file.exists()) {
            _hasSavedPlaygroundOnDisk.value = false
            return@withContext
        }
        runCatching {
            val obj = JSONObject(file.readText(Charsets.UTF_8))
            val html = obj.optString("html", DEFAULT_PLAYGROUND_HTML)
            val css = obj.optString("css", DEFAULT_PLAYGROUND_CSS)
            val js = obj.optString("js", DEFAULT_PLAYGROUND_JS)
            val active = obj.optString("activeTab")
                .let { raw -> runCatching { PlaygroundLanguageTab.valueOf(raw) }.getOrNull() }
                ?: PlaygroundLanguageTab.HTML
            val editedAt = obj.optLong("lastEditedAt", file.lastModified())
            _playgroundSession.value = PlaygroundSessionState(
                html = PlaygroundTabBuffer(PlaygroundLanguageTab.HTML, html),
                css = PlaygroundTabBuffer(PlaygroundLanguageTab.CSS, css),
                js = PlaygroundTabBuffer(PlaygroundLanguageTab.JS, js),
                activeTab = active,
                lastEditedAt = editedAt
            )
            _hasSavedPlaygroundOnDisk.value = true
            writePlaygroundPreviewHtmlOnDisk(html, css, js)
        }
    }

    private fun writePlaygroundPreviewHtmlOnDisk(html: String, css: String, js: String) {
        runCatching {
            val combined = PlaygroundHtmlHelper.combine(html, css, js, includeErrorBridge = false).fullHtml
            playgroundPreviewFile().writeText(combined, Charsets.UTF_8)
            LocalHttpServerService.notifyProjectSaved("__playground__")
        }
    }

    private fun schedulePlaygroundPersist() {
        playgroundPersistJob?.cancel()
        playgroundPersistJob = viewModelScope.launch {
            delay(preferences.value.editorAutoSaveDelayMs.toLong().coerceIn(500L, 5000L))
            persistPlaygroundNowInternal()
        }
    }

    private suspend fun persistPlaygroundNowInternal() {
        val state = _playgroundSession.value
        withContext(Dispatchers.IO) {
            runCatching {
                val obj = JSONObject().apply {
                    put("html", state.html.content)
                    put("css", state.css.content)
                    put("js", state.js.content)
                    put("activeTab", state.activeTab.name)
                    put("lastEditedAt", System.currentTimeMillis())
                }
                playgroundSessionFile().writeText(obj.toString(), Charsets.UTF_8)
                writePlaygroundPreviewHtmlOnDisk(state.html.content, state.css.content, state.js.content)
            }
        }
        _hasSavedPlaygroundOnDisk.value = true
        recordEditorRecent(
            EditorRecentItem(
                id = "playground::session",
                kind = EditorRecentKind.PLAYGROUND,
                title = "HTML/CSS/JS Playground",
                subtitle = "Live sandbox session",
                lastEditedAt = System.currentTimeMillis()
            )
        )
    }

    fun openNewPlayground() {
        val blank = EditorTemplatesCatalog.templates.first()
        val defaultPane = if (preferences.value.editorDefaultView == EditorDefaultView.PREVIEW) {
            EditorViewPane.PREVIEW
        } else {
            EditorViewPane.CODE
        }
        _playgroundSession.value = PlaygroundSessionState(
            html = PlaygroundTabBuffer(PlaygroundLanguageTab.HTML, blank.html, revision = 1),
            css = PlaygroundTabBuffer(PlaygroundLanguageTab.CSS, blank.css, revision = 1),
            js = PlaygroundTabBuffer(PlaygroundLanguageTab.JS, blank.js, revision = 1),
            activeTab = PlaygroundLanguageTab.HTML,
            activePane = defaultPane,
            showPreview = false,
            isSplitCollapsed = false,
            isFullscreenPreview = defaultPane == EditorViewPane.PREVIEW,
            lastEditedAt = System.currentTimeMillis()
        )
        _editorStudioMode.value = EditorStudioMode.PLAYGROUND
        _currentTab.value = WebNestTab.EDITOR
        schedulePlaygroundPersist()
    }

    fun resumePlayground() {
        _editorStudioMode.value = EditorStudioMode.PLAYGROUND
        _currentTab.value = WebNestTab.EDITOR
        viewModelScope.launch {
            recordEditorRecent(
                EditorRecentItem(
                    id = "playground::session",
                    kind = EditorRecentKind.PLAYGROUND,
                    title = "HTML/CSS/JS Playground",
                    subtitle = "Live sandbox session",
                    lastEditedAt = System.currentTimeMillis()
                )
            )
        }
    }

    fun applyCodeToPlayground(html: String, css: String, js: String) {
        val defaultPane = if (preferences.value.editorDefaultView == EditorDefaultView.PREVIEW) {
            EditorViewPane.PREVIEW
        } else {
            EditorViewPane.CODE
        }
        _playgroundSession.value = PlaygroundSessionState(
            html = PlaygroundTabBuffer(PlaygroundLanguageTab.HTML, html, revision = 1),
            css = PlaygroundTabBuffer(PlaygroundLanguageTab.CSS, css, revision = 1),
            js = PlaygroundTabBuffer(PlaygroundLanguageTab.JS, js, revision = 1),
            activeTab = if (html.isNotBlank()) PlaygroundLanguageTab.HTML else if (css.isNotBlank()) PlaygroundLanguageTab.CSS else PlaygroundLanguageTab.JS,
            activePane = defaultPane,
            showPreview = false,
            isSplitCollapsed = false,
            isFullscreenPreview = defaultPane == EditorViewPane.PREVIEW,
            runNonce = _playgroundSession.value.runNonce + 1,
            lastEditedAt = System.currentTimeMillis()
        )
        _editorStudioMode.value = EditorStudioMode.PLAYGROUND
        _currentTab.value = WebNestTab.EDITOR
        schedulePlaygroundPersist()
    }

    fun applyTemplateToPlayground(template: WebStarterTemplate) {
        applyCodeToPlayground(template.html, template.css, template.js)
        _statusBanner.value = "Loaded \"${template.title}\" into Playground"
    }

    fun selectPlaygroundTab(tab: PlaygroundLanguageTab) {
        _playgroundSession.value = _playgroundSession.value.copy(activeTab = tab)
        schedulePlaygroundPersist()
    }

    fun updatePlaygroundBufferContent(tab: PlaygroundLanguageTab, newContent: String, bumpRevision: Boolean = false) {
        val current = _playgroundSession.value
        val existingBuf = current.bufferFor(tab)
        if (existingBuf.content == newContent && !bumpRevision) return

        val updatedBuf = existingBuf.copy(
            content = newContent,
            revision = if (bumpRevision) existingBuf.revision + 1 else existingBuf.revision
        )
        _playgroundSession.value = when (tab) {
            PlaygroundLanguageTab.HTML -> current.copy(html = updatedBuf, lastEditedAt = System.currentTimeMillis())
            PlaygroundLanguageTab.CSS -> current.copy(css = updatedBuf, lastEditedAt = System.currentTimeMillis())
            PlaygroundLanguageTab.JS -> current.copy(js = updatedBuf, lastEditedAt = System.currentTimeMillis())
        }

        // Capture undo snapshot after brief typing pause (kept lightweight for large buffers)
        playgroundSnapshotJob?.cancel()
        if (newContent.length <= 280_000) {
            playgroundSnapshotJob = viewModelScope.launch {
                delay(550)
                val latestState = _playgroundSession.value
                val cur = latestState.bufferFor(tab)
                val lastSnap = cur.undoStack.lastOrNull()
                if (lastSnap != existingBuf.content) {
                    val base = lastSnap ?: existingBuf.content
                    val pushed = (cur.undoStack + base).takeLast(40)
                    val withHistory = cur.copy(undoStack = pushed, redoStack = emptyList())
                    _playgroundSession.value = when (tab) {
                        PlaygroundLanguageTab.HTML -> latestState.copy(html = withHistory)
                        PlaygroundLanguageTab.CSS -> latestState.copy(css = withHistory)
                        PlaygroundLanguageTab.JS -> latestState.copy(js = withHistory)
                    }
                }
            }
        }

        schedulePlaygroundPersist()
    }

    fun pushPlaygroundSnapshotExplicit(tab: PlaygroundLanguageTab, previousContent: String, updatedContent: String) {
        val current = _playgroundSession.value
        val buf = current.bufferFor(tab)
        val pushed = (buf.undoStack + previousContent).takeLast(40)
        val next = buf.copy(
            content = updatedContent,
            undoStack = pushed,
            redoStack = emptyList(),
            revision = buf.revision + 1
        )
        _playgroundSession.value = when (tab) {
            PlaygroundLanguageTab.HTML -> current.copy(html = next, lastEditedAt = System.currentTimeMillis())
            PlaygroundLanguageTab.CSS -> current.copy(css = next, lastEditedAt = System.currentTimeMillis())
            PlaygroundLanguageTab.JS -> current.copy(js = next, lastEditedAt = System.currentTimeMillis())
        }
        schedulePlaygroundPersist()
    }

    fun undoPlaygroundActiveBuffer(): Boolean {
        val current = _playgroundSession.value
        val tab = current.activeTab
        val buf = current.bufferFor(tab)
        val prev = buf.undoStack.lastOrNull() ?: return false
        val nextBuf = buf.copy(
            content = prev,
            undoStack = buf.undoStack.dropLast(1),
            redoStack = (buf.redoStack + buf.content).takeLast(40),
            revision = buf.revision + 1
        )
        _playgroundSession.value = when (tab) {
            PlaygroundLanguageTab.HTML -> current.copy(html = nextBuf)
            PlaygroundLanguageTab.CSS -> current.copy(css = nextBuf)
            PlaygroundLanguageTab.JS -> current.copy(js = nextBuf)
        }
        schedulePlaygroundPersist()
        return true
    }

    fun redoPlaygroundActiveBuffer(): Boolean {
        val current = _playgroundSession.value
        val tab = current.activeTab
        val buf = current.bufferFor(tab)
        val nextText = buf.redoStack.lastOrNull() ?: return false
        val nextBuf = buf.copy(
            content = nextText,
            undoStack = (buf.undoStack + buf.content).takeLast(40),
            redoStack = buf.redoStack.dropLast(1),
            revision = buf.revision + 1
        )
        _playgroundSession.value = when (tab) {
            PlaygroundLanguageTab.HTML -> current.copy(html = nextBuf)
            PlaygroundLanguageTab.CSS -> current.copy(css = nextBuf)
            PlaygroundLanguageTab.JS -> current.copy(js = nextBuf)
        }
        schedulePlaygroundPersist()
        return true
    }

    fun updatePlaygroundCursor(
        tab: PlaygroundLanguageTab,
        line: Int,
        col: Int,
        selEndLine: Int = line,
        selEndCol: Int = col
    ) {
        val current = _playgroundSession.value
        val buf = current.bufferFor(tab)
        if (buf.cursorLine == line && buf.cursorColumn == col &&
            buf.selectionEndLine == selEndLine && buf.selectionEndColumn == selEndCol
        ) return
        val nextBuf = buf.copy(
            cursorLine = line,
            cursorColumn = col,
            selectionEndLine = selEndLine,
            selectionEndColumn = selEndCol
        )
        _playgroundSession.value = when (tab) {
            PlaygroundLanguageTab.HTML -> current.copy(html = nextBuf)
            PlaygroundLanguageTab.CSS -> current.copy(css = nextBuf)
            PlaygroundLanguageTab.JS -> current.copy(js = nextBuf)
        }
    }

    fun flushPlaygroundTabState(
        tab: PlaygroundLanguageTab,
        content: String,
        line: Int,
        col: Int,
        selEndLine: Int,
        selEndCol: Int
    ) {
        val current = _playgroundSession.value
        val buf = current.bufferFor(tab)
        val contentChanged = buf.content != content
        val nextUndo = if (contentChanged && content.length <= 280_000 && buf.undoStack.lastOrNull() != buf.content) {
            (buf.undoStack + buf.content).takeLast(40)
        } else {
            buf.undoStack
        }
        val nextBuf = buf.copy(
            content = content,
            cursorLine = line,
            cursorColumn = col,
            selectionEndLine = selEndLine,
            selectionEndColumn = selEndCol,
            undoStack = nextUndo
        )
        _playgroundSession.value = when (tab) {
            PlaygroundLanguageTab.HTML -> current.copy(html = nextBuf, lastEditedAt = if (contentChanged) System.currentTimeMillis() else current.lastEditedAt)
            PlaygroundLanguageTab.CSS -> current.copy(css = nextBuf, lastEditedAt = if (contentChanged) System.currentTimeMillis() else current.lastEditedAt)
            PlaygroundLanguageTab.JS -> current.copy(js = nextBuf, lastEditedAt = if (contentChanged) System.currentTimeMillis() else current.lastEditedAt)
        }
        if (contentChanged) schedulePlaygroundPersist()
    }

    fun setPlaygroundViewPane(pane: EditorViewPane) {
        val cur = _playgroundSession.value
        _playgroundSession.value = cur.copy(
            activePane = pane,
            showPreview = pane == EditorViewPane.PREVIEW,
            isFullscreenPreview = pane == EditorViewPane.PREVIEW
        )
    }

    fun setPlaygroundSplitCollapsed(collapsed: Boolean) {
        val cur = _playgroundSession.value
        _playgroundSession.value = cur.copy(isSplitCollapsed = collapsed)
    }

    fun togglePlaygroundPreview(show: Boolean) {
        val cur = _playgroundSession.value
        _playgroundSession.value = cur.copy(
            activePane = if (show) EditorViewPane.PREVIEW else EditorViewPane.CODE,
            showPreview = show,
            isFullscreenPreview = if (!show) false else cur.isFullscreenPreview
        )
    }

    fun setPlaygroundFullscreenPreview(fullscreen: Boolean) {
        val cur = _playgroundSession.value
        _playgroundSession.value = cur.copy(
            activePane = if (fullscreen) EditorViewPane.PREVIEW else EditorViewPane.CODE,
            showPreview = fullscreen,
            isFullscreenPreview = fullscreen
        )
    }

    fun setPlaygroundSplitRatio(ratio: Float) {
        _playgroundSession.value = _playgroundSession.value.copy(splitRatio = ratio.coerceIn(0.25f, 0.75f))
    }

    fun setPlaygroundDeviceWidth(width: PreviewDeviceWidth) {
        _playgroundSession.value = _playgroundSession.value.copy(deviceWidth = width)
    }

    fun triggerPlaygroundRun(splitEnabled: Boolean = false) {
        val cur = _playgroundSession.value
        val nextPane = if (splitEnabled && cur.activePane == EditorViewPane.CODE) {
            EditorViewPane.CODE
        } else {
            EditorViewPane.PREVIEW
        }
        _playgroundSession.value = cur.copy(
            activePane = nextPane,
            showPreview = nextPane == EditorViewPane.PREVIEW || splitEnabled,
            isSplitCollapsed = false,
            isFullscreenPreview = nextPane == EditorViewPane.PREVIEW,
            runNonce = cur.runNonce + 1
        )
        viewModelScope.launch(Dispatchers.IO) {
            writePlaygroundPreviewHtmlOnDisk(cur.html.content, cur.css.content, cur.js.content)
        }
    }

    fun clearPlaygroundBuffers() {
        val cur = _playgroundSession.value
        _playgroundSession.value = cur.copy(
            html = PlaygroundTabBuffer(PlaygroundLanguageTab.HTML, "", undoStack = listOf(cur.html.content), revision = cur.html.revision + 1),
            css = PlaygroundTabBuffer(PlaygroundLanguageTab.CSS, "", undoStack = listOf(cur.css.content), revision = cur.css.revision + 1),
            js = PlaygroundTabBuffer(PlaygroundLanguageTab.JS, "", undoStack = listOf(cur.js.content), revision = cur.js.revision + 1),
            runNonce = cur.runNonce + 1,
            lastEditedAt = System.currentTimeMillis()
        )
        schedulePlaygroundPersist()
    }

    fun savePlaygroundAsProject(name: String, category: String) {
        val cur = _playgroundSession.value
        viewModelScope.launch {
            _isBusy.value = true
            val files = linkedMapOf("index.html" to cur.html.content.ifBlank { DEFAULT_PLAYGROUND_HTML })
            if (cur.css.content.isNotBlank()) files["style.css"] = cur.css.content
            if (cur.js.content.isNotBlank()) files["app.js"] = cur.js.content
            val res = zipManager.createProjectFromFileMap(
                name = name.ifBlank { "Playground App" },
                category = category,
                files = files
            )
            _isBusy.value = false
            res.onSuccess { entity ->
                projectDao.insertProject(entity)
                versionHistoryManager.saveSnapshot(
                    projectId = entity.id,
                    name = "Saved from Playground",
                    reason = "playground_save",
                    maxVersions = preferences.value.versionHistoryLimit,
                    forceIfUnchanged = true
                )
                refreshStorageSize()
                openCodeEditor(entity, entity.entryHtmlPath, null)
                _statusBanner.value = "Saved \"${entity.name}\" as a project"
            }.onFailure { err ->
                _statusBanner.value = "Save failed: ${err.message}"
            }
        }
    }

    fun openPlaygroundInLocalServerBrowser(context: Context) {
        val cur = _playgroundSession.value
        viewModelScope.launch {
            withContext(Dispatchers.IO) {
                writePlaygroundPreviewHtmlOnDisk(cur.html.content, cur.css.content, cur.js.content)
            }
            val prefs = preferences.value
            syncRuntimeConfig(prefs)
            if (!serverStatus.value.isRunning) {
                LocalHttpServerService.startServer(getApplication(), prefs.serverPort, prefs.serverAllowLan)
                var attempts = 0
                while (!serverStatus.value.isRunning && attempts < 20) {
                    delay(50)
                    attempts++
                }
            }
            val activePort = if (serverStatus.value.isRunning) serverStatus.value.port else prefs.serverPort
            val url = "http://localhost:$activePort/__webnest/playground"
            runCatching {
                val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url)).apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                context.startActivity(intent)
            }.onFailure {
                _statusBanner.value = "Open $url in your browser"
            }
        }
    }

    fun exportPlaygroundSingleHtmlToUri(uri: Uri) {
        val cur = _playgroundSession.value
        val combined = PlaygroundHtmlHelper.combine(
            cur.html.content,
            cur.css.content,
            cur.js.content,
            includeErrorBridge = false
        ).fullHtml
        viewModelScope.launch(Dispatchers.IO) {
            runCatching {
                getApplication<Application>().contentResolver.openOutputStream(uri)?.use { out ->
                    out.write(combined.toByteArray(Charsets.UTF_8))
                } ?: error("Cannot open output stream")
            }.onSuccess {
                _statusBanner.value = "Exported index.html"
            }.onFailure { err ->
                _statusBanner.value = "Export failed: ${err.message}"
            }
        }
    }

    fun sharePlaygroundSingleHtml(context: Context) {
        val cur = _playgroundSession.value
        viewModelScope.launch(Dispatchers.IO) {
            runCatching {
                val outFile = File(playgroundDir(), "playground_export.html")
                val combined = PlaygroundHtmlHelper.combine(
                    cur.html.content,
                    cur.css.content,
                    cur.js.content,
                    includeErrorBridge = false
                ).fullHtml
                outFile.writeText(combined, Charsets.UTF_8)
                val authority = "${context.packageName}.fileprovider"
                val contentUri = androidx.core.content.FileProvider.getUriForFile(context, authority, outFile)
                val intent = Intent(Intent.ACTION_SEND).apply {
                    type = "text/html"
                    putExtra(Intent.EXTRA_STREAM, contentUri)
                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                context.startActivity(
                    Intent.createChooser(intent, "Share Playground HTML").apply {
                        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    }
                )
            }.onFailure { err ->
                _statusBanner.value = "Share failed: ${err.message}"
            }
        }
    }

    // ==================== PROJECT MODE EDITOR OPERATIONS ====================

    private suspend fun openOrSwitchProjectEditorTabInternal(path: String, lineToJump: Int? = null) {
        val session = _projectEditorSession.value ?: return
        val existingIdx = session.openTabs.indexOfFirst { it.relativePath == path }
        if (existingIdx >= 0) {
            val nextTabs = session.openTabs.toMutableList()
            val cur = nextTabs[existingIdx]
            nextTabs[existingIdx] = cur.copy(
                cursorLine = lineToJump ?: cur.cursorLine,
                revision = cur.revision + 1
            )
            _projectEditorSession.value = session.copy(
                openTabs = nextTabs,
                activeTabPath = path,
                pendingJumpLine = lineToJump
            )
        } else {
            val res = fileManager.readTextFile(session.project.id, path)
            res.onSuccess { text ->
                val newTab = ProjectEditorTabBuffer(
                    relativePath = path,
                    content = text,
                    isDirty = false,
                    cursorLine = lineToJump ?: 1,
                    cursorColumn = 1
                )
                _projectEditorSession.value = session.copy(
                    openTabs = session.openTabs + newTab,
                    activeTabPath = path,
                    pendingJumpLine = lineToJump
                )
            }.onFailure { err ->
                _statusBanner.value = err.message ?: "Could not open $path"
            }
        }
    }

    fun openProjectFileInCurrentEditor(relativePath: String, lineNumber: Int? = null) {
        val session = _projectEditorSession.value ?: return
        viewModelScope.launch {
            openOrSwitchProjectEditorTabInternal(relativePath, lineNumber)
            recordEditorRecent(
                EditorRecentItem(
                    id = "file::${session.project.id}::$relativePath",
                    kind = EditorRecentKind.PROJECT_FILE,
                    title = relativePath.substringAfterLast('/'),
                    subtitle = "${session.project.name} • $relativePath",
                    projectId = session.project.id,
                    relativePath = relativePath,
                    lastEditedAt = System.currentTimeMillis()
                )
            )
        }
    }

    fun closeProjectFileTabInEditor(relativePath: String) {
        val session = _projectEditorSession.value ?: return
        if (session.openTabs.size <= 1) return
        val idx = session.openTabs.indexOfFirst { it.relativePath == relativePath }
        if (idx < 0) return
        val closing = session.openTabs[idx]
        viewModelScope.launch {
            if (closing.isDirty) {
                saveEditorFileToDisk(session.project.id, closing.relativePath, closing.content)
            }
            val latest = _projectEditorSession.value ?: return@launch
            val remaining = latest.openTabs.filterNot { it.relativePath == relativePath }
            val nextActive = if (latest.activeTabPath == relativePath) {
                remaining.getOrNull((idx - 1).coerceAtLeast(0))?.relativePath ?: remaining.firstOrNull()?.relativePath ?: ""
            } else {
                latest.activeTabPath
            }
            _projectEditorSession.value = latest.copy(
                openTabs = remaining,
                activeTabPath = nextActive
            )
        }
    }

    fun consumePendingProjectJumpLine() {
        _projectEditorSession.value?.let {
            if (it.pendingJumpLine != null) {
                _projectEditorSession.value = it.copy(pendingJumpLine = null)
            }
        }
    }

    fun markActiveProjectTabDirty() {
        val session = _projectEditorSession.value ?: return
        val tabs = session.openTabs.toMutableList()
        val idx = tabs.indexOfFirst { it.relativePath == session.activeTabPath }
        if (idx >= 0 && !tabs[idx].isDirty) {
            tabs[idx] = tabs[idx].copy(isDirty = true)
            _projectEditorSession.value = session.copy(openTabs = tabs)
        }
    }

    fun updateProjectTabContent(relativePath: String, newContent: String, bumpRevision: Boolean = false) {
        val session = _projectEditorSession.value ?: return
        val tabs = session.openTabs.toMutableList()
        val idx = tabs.indexOfFirst { it.relativePath == relativePath }
        if (idx < 0) return
        val old = tabs[idx]
        if (old.content == newContent && !bumpRevision) return
        tabs[idx] = old.copy(
            content = newContent,
            isDirty = true,
            revision = if (bumpRevision) old.revision + 1 else old.revision
        )
        _projectEditorSession.value = session.copy(openTabs = tabs)

        projectSnapshotJobs[relativePath]?.cancel()
        if (newContent.length <= 280_000) {
            projectSnapshotJobs[relativePath] = viewModelScope.launch {
                delay(550)
                val latestSession = _projectEditorSession.value ?: return@launch
                val list = latestSession.openTabs.toMutableList()
                val curIdx = list.indexOfFirst { it.relativePath == relativePath }
                if (curIdx >= 0) {
                    val cur = list[curIdx]
                    if (cur.undoStack.lastOrNull() != old.content) {
                        list[curIdx] = cur.copy(
                            undoStack = (cur.undoStack + old.content).takeLast(40),
                            redoStack = emptyList()
                        )
                        _projectEditorSession.value = latestSession.copy(openTabs = list)
                    }
                }
            }
        }
    }

    fun pushProjectTabSnapshotExplicit(relativePath: String, previousContent: String, updatedContent: String) {
        val session = _projectEditorSession.value ?: return
        val tabs = session.openTabs.toMutableList()
        val idx = tabs.indexOfFirst { it.relativePath == relativePath }
        if (idx < 0) return
        val cur = tabs[idx]
        tabs[idx] = cur.copy(
            content = updatedContent,
            isDirty = true,
            undoStack = (cur.undoStack + previousContent).takeLast(40),
            redoStack = emptyList(),
            revision = cur.revision + 1
        )
        _projectEditorSession.value = session.copy(openTabs = tabs)
    }

    fun undoProjectActiveTab(): Boolean {
        val session = _projectEditorSession.value ?: return false
        val tabs = session.openTabs.toMutableList()
        val idx = tabs.indexOfFirst { it.relativePath == session.activeTabPath }
        if (idx < 0) return false
        val cur = tabs[idx]
        val prev = cur.undoStack.lastOrNull() ?: return false
        tabs[idx] = cur.copy(
            content = prev,
            isDirty = true,
            undoStack = cur.undoStack.dropLast(1),
            redoStack = (cur.redoStack + cur.content).takeLast(40),
            revision = cur.revision + 1
        )
        _projectEditorSession.value = session.copy(openTabs = tabs)
        return true
    }

    fun redoProjectActiveTab(): Boolean {
        val session = _projectEditorSession.value ?: return false
        val tabs = session.openTabs.toMutableList()
        val idx = tabs.indexOfFirst { it.relativePath == session.activeTabPath }
        if (idx < 0) return false
        val cur = tabs[idx]
        val next = cur.redoStack.lastOrNull() ?: return false
        tabs[idx] = cur.copy(
            content = next,
            isDirty = true,
            undoStack = (cur.undoStack + cur.content).takeLast(40),
            redoStack = cur.redoStack.dropLast(1),
            revision = cur.revision + 1
        )
        _projectEditorSession.value = session.copy(openTabs = tabs)
        return true
    }

    fun updateProjectTabCursor(
        relativePath: String,
        line: Int,
        col: Int,
        selEndLine: Int = line,
        selEndCol: Int = col
    ) {
        val session = _projectEditorSession.value ?: return
        val tabs = session.openTabs.toMutableList()
        val idx = tabs.indexOfFirst { it.relativePath == relativePath }
        if (idx < 0) return
        val cur = tabs[idx]
        if (cur.cursorLine == line && cur.cursorColumn == col &&
            cur.selectionEndLine == selEndLine && cur.selectionEndColumn == selEndCol
        ) return
        tabs[idx] = cur.copy(
            cursorLine = line,
            cursorColumn = col,
            selectionEndLine = selEndLine,
            selectionEndColumn = selEndCol
        )
        _projectEditorSession.value = session.copy(openTabs = tabs)
    }

    fun flushProjectTabState(
        relativePath: String,
        content: String,
        line: Int,
        col: Int,
        selEndLine: Int,
        selEndCol: Int
    ) {
        val session = _projectEditorSession.value ?: return
        val tabs = session.openTabs.toMutableList()
        val idx = tabs.indexOfFirst { it.relativePath == relativePath }
        if (idx < 0) return
        val cur = tabs[idx]
        val contentChanged = cur.content != content
        val nextUndo = if (contentChanged && content.length <= 280_000 && cur.undoStack.lastOrNull() != cur.content) {
            (cur.undoStack + cur.content).takeLast(40)
        } else {
            cur.undoStack
        }
        tabs[idx] = cur.copy(
            content = content,
            isDirty = cur.isDirty || contentChanged,
            cursorLine = line,
            cursorColumn = col,
            selectionEndLine = selEndLine,
            selectionEndColumn = selEndCol,
            undoStack = nextUndo
        )
        _projectEditorSession.value = session.copy(openTabs = tabs)
    }

    suspend fun saveProjectTabToDisk(relativePath: String, overrideContent: String? = null, notifyUser: Boolean = false) {
        val session = _projectEditorSession.value ?: return
        val tabs = session.openTabs.toMutableList()
        val idx = tabs.indexOfFirst { it.relativePath == relativePath }
        if (idx < 0) return
        val target = tabs[idx]
        val rawToSave = overrideContent ?: target.content
        val prefs = preferences.value
        val contentToSave = if (prefs.editorFormatOnSave) {
            val ext = relativePath.substringAfterLast('.', "")
            WebCodeFormatter.formatCode(ext, rawToSave, prefs.editorTabSize)
        } else {
            rawToSave
        }
        saveEditorFileToDisk(session.project.id, relativePath, contentToSave)
        val latest = _projectEditorSession.value ?: return
        val updatedTabs = latest.openTabs.toMutableList()
        val uIdx = updatedTabs.indexOfFirst { it.relativePath == relativePath }
        if (uIdx >= 0) {
            val curTab = updatedTabs[uIdx]
            val formattedChanged = contentToSave != rawToSave
            updatedTabs[uIdx] = curTab.copy(
                content = contentToSave,
                isDirty = false,
                revision = if (formattedChanged) curTab.revision + 1 else curTab.revision
            )
            _projectEditorSession.value = latest.copy(
                openTabs = updatedTabs,
                previewReloadNonce = latest.previewReloadNonce + 1
            )
        }
        if (notifyUser) {
            _statusBanner.value = "Saved $relativePath"
        }
    }

    suspend fun saveAllProjectTabsToDisk() {
        val session = _projectEditorSession.value ?: return
        session.openTabs.filter { it.isDirty }.forEach { tab ->
            saveProjectTabToDisk(tab.relativePath, overrideContent = tab.content, notifyUser = false)
        }
    }

    fun setProjectEditorViewPane(pane: EditorViewPane) {
        val cur = _projectEditorSession.value ?: return
        viewModelScope.launch {
            if (pane == EditorViewPane.PREVIEW) {
                saveAllProjectTabsToDisk()
            }
            _projectEditorSession.value = (_projectEditorSession.value ?: cur).copy(
                activePane = pane,
                isFullscreenPreview = pane == EditorViewPane.PREVIEW
            )
        }
    }

    fun setProjectEditorSplitCollapsed(collapsed: Boolean) {
        val cur = _projectEditorSession.value ?: return
        _projectEditorSession.value = cur.copy(isSplitCollapsed = collapsed)
    }

    fun setProjectEditorSplitPreview(show: Boolean) {
        val cur = _projectEditorSession.value ?: return
        viewModelScope.launch {
            if (show) saveAllProjectTabsToDisk()
            _projectEditorSession.value = (_projectEditorSession.value ?: cur).copy(
                showSplitPreview = show,
                isSplitCollapsed = false,
                isFullscreenPreview = if (!show) false else cur.isFullscreenPreview
            )
        }
    }

    fun setProjectEditorFullscreenPreview(fullscreen: Boolean) {
        val cur = _projectEditorSession.value ?: return
        viewModelScope.launch {
            if (fullscreen) saveAllProjectTabsToDisk()
            _projectEditorSession.value = (_projectEditorSession.value ?: cur).copy(
                activePane = if (fullscreen) EditorViewPane.PREVIEW else EditorViewPane.CODE,
                isFullscreenPreview = fullscreen
            )
        }
    }

    fun setProjectEditorSplitRatio(ratio: Float) {
        val cur = _projectEditorSession.value ?: return
        _projectEditorSession.value = cur.copy(splitRatio = ratio.coerceIn(0.25f, 0.75f))
    }

    fun setProjectEditorDeviceWidth(width: PreviewDeviceWidth) {
        val cur = _projectEditorSession.value ?: return
        _projectEditorSession.value = cur.copy(deviceWidth = width)
    }

    fun createNewProjectFileInEditor(
        relativePath: String,
        starterContent: String,
        linkIntoHtmlPath: String?
    ) {
        val session = _projectEditorSession.value ?: return
        viewModelScope.launch {
            val res = fileManager.createFile(session.project.id, relativePath, starterContent)
            res.onSuccess { createdRel ->
                if (!linkIntoHtmlPath.isNullOrBlank()) {
                    val htmlRes = fileManager.readTextFile(session.project.id, linkIntoHtmlPath)
                    htmlRes.onSuccess { htmlText ->
                        val linked = PlaygroundHtmlHelper.autoLinkAssetIntoHtml(htmlText, createdRel, linkIntoHtmlPath)
                        if (linked != htmlText) {
                            fileManager.writeTextFile(session.project.id, linkIntoHtmlPath, linked)
                            // Also update open tab buffer if the HTML file is currently open
                            val curSess = _projectEditorSession.value
                            if (curSess != null) {
                                val updatedTabs = curSess.openTabs.map { tab ->
                                    if (tab.relativePath == linkIntoHtmlPath) {
                                        tab.copy(content = linked, isDirty = false, revision = tab.revision + 1)
                                    } else tab
                                }
                                _projectEditorSession.value = curSess.copy(openTabs = updatedTabs)
                            }
                        }
                    }
                }
                refreshProjectAfterFileChange(session.project.id)
                if (ProjectFileManager.isTextEditableExtension(createdRel.substringAfterLast('.', ""))) {
                    openOrSwitchProjectEditorTabInternal(createdRel, null)
                }
                val linkedNote = if (!linkIntoHtmlPath.isNullOrBlank()) " & linked to $linkIntoHtmlPath" else ""
                _statusBanner.value = "Created $createdRel$linkedNote"
            }.onFailure { err ->
                _statusBanner.value = err.message ?: "Failed to create file"
            }
        }
    }

    fun createNewFolderInEditor(relativePath: String) {
        val session = _projectEditorSession.value ?: return
        viewModelScope.launch {
            fileManager.createFolder(session.project.id, relativePath)
                .onSuccess { rel ->
                    refreshProjectAfterFileChange(session.project.id)
                    _statusBanner.value = "Created folder /$rel"
                }
                .onFailure { _statusBanner.value = it.message ?: "Folder creation failed" }
        }
    }

    fun renameFileInEditor(relativePath: String, newName: String) {
        val session = _projectEditorSession.value ?: return
        viewModelScope.launch {
            fileManager.renameEntry(session.project.id, relativePath, newName)
                .onSuccess { newRel ->
                    val latest = _projectEditorSession.value ?: return@onSuccess
                    val updatedTabs = latest.openTabs.map { tab ->
                        when {
                            tab.relativePath == relativePath -> tab.copy(relativePath = newRel, revision = tab.revision + 1)
                            tab.relativePath.startsWith("$relativePath/") -> {
                                val suffix = tab.relativePath.removePrefix(relativePath)
                                tab.copy(relativePath = "$newRel$suffix", revision = tab.revision + 1)
                            }
                            else -> tab
                        }
                    }
                    val nextActive = when {
                        latest.activeTabPath == relativePath -> newRel
                        latest.activeTabPath.startsWith("$relativePath/") -> newRel + latest.activeTabPath.removePrefix(relativePath)
                        else -> latest.activeTabPath
                    }
                    _projectEditorSession.value = latest.copy(openTabs = updatedTabs, activeTabPath = nextActive)
                    refreshProjectAfterFileChange(session.project.id)
                    _statusBanner.value = "Renamed to $newRel"
                }
                .onFailure { _statusBanner.value = it.message ?: "Rename failed" }
        }
    }

    fun duplicateFileInEditor(relativePath: String) {
        val session = _projectEditorSession.value ?: return
        viewModelScope.launch {
            fileManager.duplicateEntry(session.project.id, relativePath)
                .onSuccess { copyRel ->
                    refreshProjectAfterFileChange(session.project.id)
                    if (ProjectFileManager.isTextEditableExtension(copyRel.substringAfterLast('.', ""))) {
                        openOrSwitchProjectEditorTabInternal(copyRel, null)
                    }
                    _statusBanner.value = "Duplicated as $copyRel"
                }
                .onFailure { _statusBanner.value = it.message ?: "Duplicate failed" }
        }
    }

    fun deleteFileToTrashInEditor(relativePath: String) {
        val session = _projectEditorSession.value ?: return
        viewModelScope.launch {
            moveProjectFileToTrash(session.project, relativePath).onSuccess {
                val latest = _projectEditorSession.value ?: return@onSuccess
                val remaining = latest.openTabs.filterNot {
                    it.relativePath == relativePath || it.relativePath.startsWith("$relativePath/")
                }
                if (remaining.isNotEmpty()) {
                    val nextActive = if (latest.activeTabPath == relativePath || latest.activeTabPath.startsWith("$relativePath/")) {
                        remaining.first().relativePath
                    } else latest.activeTabPath
                    _projectEditorSession.value = latest.copy(openTabs = remaining, activeTabPath = nextActive)
                } else {
                    val fallback = listFilesForProject(session.project.id)
                        .firstOrNull { ProjectFileManager.isTextEditableExtension(it.extension) }
                    if (fallback != null) {
                        val text = fileManager.readTextFile(session.project.id, fallback.relativePath).getOrDefault("")
                        _projectEditorSession.value = latest.copy(
                            openTabs = listOf(ProjectEditorTabBuffer(fallback.relativePath, text)),
                            activeTabPath = fallback.relativePath
                        )
                    } else {
                        _editorStudioMode.value = EditorStudioMode.HOME
                        _projectEditorSession.value = null
                    }
                }
            }
        }
    }

    fun importAssetIntoEditorProject(uri: Uri) {
        val session = _projectEditorSession.value ?: return
        viewModelScope.launch {
            fileManager.importUriIntoProject(session.project.id, "assets", uri, "asset")
                .onSuccess { rel ->
                    refreshProjectAfterFileChange(session.project.id)
                    _statusBanner.value = "Added $rel"
                }
                .onFailure { _statusBanner.value = it.message ?: "Import asset failed" }
        }
    }

    fun setEntryFileInEditor(relativePath: String) {
        val session = _projectEditorSession.value ?: return
        val updated = session.project.copy(entryHtmlPath = relativePath, updatedAt = System.currentTimeMillis())
        saveProjectCustomizations(updated)
    }

    suspend fun reloadOpenEditorTabsAfterBulkReplace(projectId: String) {
        val latest = _projectEditorSession.value ?: return
        if (latest.project.id != projectId) return
        val refreshed = latest.openTabs.map { tab ->
            val diskText = fileManager.readTextFile(projectId, tab.relativePath).getOrNull()
            if (diskText != null) {
                tab.copy(content = diskText, isDirty = false, revision = tab.revision + 1)
            } else tab
        }
        _projectEditorSession.value = latest.copy(
            openTabs = refreshed,
            previewReloadNonce = latest.previewReloadNonce + 1
        )
    }

    fun updateRunningProjectSettings(updated: WebProjectEntity) {
        viewModelScope.launch {
            if (!updated.isTemporary) {
                projectDao.updateProject(updated)
            }
            _activeRunningProject.value = updated
            if (_activeWorkspaceProject.value?.id == updated.id) {
                _activeWorkspaceProject.value = updated
            }
        }
    }

    fun openProjectInspector(project: WebProjectEntity) {
        _inspectingProject.value = project
    }

    fun closeProjectInspector() {
        _inspectingProject.value = null
    }

    fun setPendingReplaceProject(project: WebProjectEntity?) {
        _pendingReplaceProject.value = project
    }

    fun setPendingExportProject(project: WebProjectEntity?) {
        _pendingExportProject.value = project
    }

    fun setShowQuickBuildSheet(show: Boolean) {
        _showQuickBuildSheet.value = show
    }

    fun toggleFavorite(project: WebProjectEntity) {
        viewModelScope.launch {
            val updated = project.copy(isFavorite = !project.isFavorite)
            projectDao.updateProject(updated)
            if (_inspectingProject.value?.id == project.id) {
                _inspectingProject.value = updated
            }
            if (_activeWorkspaceProject.value?.id == project.id) {
                _activeWorkspaceProject.value = updated
            }
        }
    }

    fun saveProjectCustomizations(updated: WebProjectEntity) {
        viewModelScope.launch {
            val stamped = updated.copy(updatedAt = System.currentTimeMillis())
            projectDao.updateProject(stamped)
            if (_inspectingProject.value?.id == stamped.id) {
                _inspectingProject.value = stamped
            }
            if (_activeRunningProject.value?.id == stamped.id) {
                _activeRunningProject.value = stamped
            }
            if (_activeWorkspaceProject.value?.id == stamped.id) {
                _activeWorkspaceProject.value = stamped
            }
            if (_projectEditorSession.value?.project?.id == stamped.id) {
                _projectEditorSession.value = _projectEditorSession.value?.copy(project = stamped)
            }
            _statusBanner.value = "Saved \"${stamped.name}\""
        }
    }

    fun setProjectCustomIconFromUri(project: WebProjectEntity, uri: Uri) {
        viewModelScope.launch {
            val savedPath = zipManager.copyPickedMediaToInternalStorage(uri, "icon_${project.id.take(6)}")
            if (savedPath != null) {
                com.example.ui.components.ProjectImageCache.invalidateProject(project.id)
                val updated = project.copy(customIconPath = savedPath, updatedAt = System.currentTimeMillis())
                projectDao.updateProject(updated)
                if (_inspectingProject.value?.id == project.id) {
                    _inspectingProject.value = updated
                }
                refreshStorageSize()
                _statusBanner.value = "Icon updated"
            }
        }
    }

    fun setProjectCustomCoverFromUri(project: WebProjectEntity, uri: Uri) {
        viewModelScope.launch {
            val savedPath = zipManager.copyPickedMediaToInternalStorage(uri, "cover_${project.id.take(6)}")
            if (savedPath != null) {
                com.example.ui.components.ProjectImageCache.invalidateProject(project.id)
                val updated = project.copy(coverImagePath = savedPath, updatedAt = System.currentTimeMillis())
                projectDao.updateProject(updated)
                if (_inspectingProject.value?.id == project.id) {
                    _inspectingProject.value = updated
                }
                refreshStorageSize()
                _statusBanner.value = "Cover updated"
            }
        }
    }

    fun selectCollection(collection: String) {
        _selectedCollection.value = collection
    }

    fun importZipProject(
        uri: Uri,
        customName: String? = null,
        category: String = "Utilities",
        accentColorHex: String = "#5F6DF2",
        iconKey: String = "auto"
    ) {
        viewModelScope.launch {
            _importProgress.value = ImportProgressState("Importing ZIP", 0.08f, "Opening archive...")
            val stagedRes = zipManager.stageImportFromZipUri(
                uri = uri,
                preferredName = customName,
                sourceLabel = "ZIP Archive",
                onProgress = { pct, label ->
                    _importProgress.value = ImportProgressState("Importing ZIP", pct, label)
                }
            )
            _importProgress.value = null
            stagedRes.onSuccess { staged ->
                handleStagedImportReady(staged, customName, category, accentColorHex, iconKey)
            }.onFailure { err ->
                _statusBanner.value = "Import failed: ${err.message}"
            }
        }
    }

    fun handleSharedImportUri(context: Context, uri: Uri) {
        viewModelScope.launch {
            _importProgress.value = ImportProgressState("Importing Shared File", 0.08f, "Reading file...")
            val stagedRes = withContext(Dispatchers.IO) {
                runCatching {
                    val mime = context.contentResolver.getType(uri)?.lowercase().orEmpty()
                    val displayName = resolveContentDisplayName(context, uri)
                    val baseTitle = displayName
                        ?.substringBeforeLast('.')
                        ?.takeIf { it.isNotBlank() && it.length <= 48 }

                    val bytes = context.contentResolver.openInputStream(uri)?.use { it.readBytes() }
                        ?: error("Could not read shared file.")
                    val isZipMagic = bytes.size >= 2 && bytes[0] == 0x50.toByte() && bytes[1] == 0x4B.toByte()
                    val isZip = isZipMagic ||
                        "zip" in mime ||
                        displayName?.endsWith(".zip", ignoreCase = true) == true

                    if (isZip) {
                        zipManager.stageImportFromZipUri(
                            uri = uri,
                            preferredName = baseTitle,
                            sourceLabel = displayName ?: "Shared ZIP"
                        ) { pct, msg ->
                            _importProgress.value = ImportProgressState("Importing Shared ZIP", pct, msg)
                        }.getOrThrow()
                    } else {
                        val isHtml = "html" in mime ||
                            displayName?.endsWith(".html", true) == true ||
                            displayName?.endsWith(".htm", true) == true ||
                            String(bytes.take(512).toByteArray()).contains("<html", ignoreCase = true) ||
                            String(bytes.take(512).toByteArray()).contains("<!doctype", ignoreCase = true)
                        if (!isHtml) {
                            error("Only ZIP archives and HTML files can be imported into WebNest.")
                        }
                        zipManager.stageImportFromHtmlBytes(
                            bytes = bytes,
                            preferredName = baseTitle,
                            sourceLabel = displayName ?: "Shared HTML"
                        ).getOrThrow()
                    }
                }
            }
            _importProgress.value = null
            stagedRes.onSuccess { staged ->
                handleStagedImportReady(staged, null, "Utilities", "#5F6DF2", "auto")
            }.onFailure { err ->
                _statusBanner.value = "Share import failed: ${err.message}"
            }
        }
    }

    private fun resolveContentDisplayName(context: Context, uri: Uri): String? {
        runCatching {
            context.contentResolver.query(
                uri,
                arrayOf(android.provider.OpenableColumns.DISPLAY_NAME),
                null,
                null,
                null
            )?.use { cursor ->
                if (cursor.moveToFirst()) {
                    val idx = cursor.getColumnIndex(android.provider.OpenableColumns.DISPLAY_NAME)
                    if (idx >= 0) return cursor.getString(idx)
                }
            }
        }
        return uri.lastPathSegment?.substringAfterLast('/')
    }

    suspend fun fetchGitHubBranches(repoUrl: String): Result<Pair<GitHubRepoRef, List<String>>> {
        val ref = remoteImportManager.parseGitHubUrl(repoUrl)
            ?: return Result.failure(IllegalArgumentException("Enter a valid public GitHub repository URL."))
        return remoteImportManager.fetchGitHubBranches(ref).map { branches -> ref to branches }
    }

    fun importFromGitHubOrUrl(rawUrl: String, branchOverride: String?) {
        viewModelScope.launch {
            val ghRef = remoteImportManager.parseGitHubUrl(rawUrl)
            val title = if (ghRef != null) "Downloading ${ghRef.owner}/${ghRef.repo}" else "Downloading URL"
            _importProgress.value = ImportProgressState(title, 0.05f, "Starting download...")

            val downloadRes = if (ghRef != null) {
                val branch = branchOverride?.takeIf { it.isNotBlank() } ?: ghRef.branchHint ?: "main"
                remoteImportManager.downloadGitHubBranchZip(ghRef, branch) { pct, label ->
                    _importProgress.value = ImportProgressState(title, pct * 0.65f, label)
                }
            } else {
                remoteImportManager.downloadDirectUrl(rawUrl) { pct, label ->
                    _importProgress.value = ImportProgressState(title, pct * 0.65f, label)
                }
            }

            if (downloadRes.isFailure) {
                _importProgress.value = null
                _statusBanner.value = "Download failed: ${downloadRes.exceptionOrNull()?.message}"
                return@launch
            }

            val payload = downloadRes.getOrThrow()
            val stagedRes = try {
                if (payload.isZip) {
                    zipManager.stageImportFromZipFile(
                        zipFile = payload.tempFile,
                        preferredName = payload.suggestedName,
                        sourceLabel = payload.sourceLabel
                    ) { pct, label ->
                        _importProgress.value = ImportProgressState(title, 0.65f + pct * 0.35f, label)
                    }
                } else {
                    val bytes = withContext(Dispatchers.IO) { payload.tempFile.readBytes() }
                    zipManager.stageImportFromHtmlBytes(
                        bytes = bytes,
                        preferredName = payload.suggestedName,
                        sourceLabel = payload.sourceLabel
                    )
                }
            } finally {
                payload.tempFile.delete()
            }

            _importProgress.value = null
            stagedRes.onSuccess { staged ->
                _showQuickBuildSheet.value = false
                handleStagedImportReady(staged, null, "Utilities", "#5F6DF2", "auto")
            }.onFailure { err ->
                _statusBanner.value = "Import failed: ${err.message}"
            }
        }
    }

    private suspend fun handleStagedImportReady(
        staged: StagedImportData,
        customName: String?,
        category: String,
        accentColorHex: String,
        iconKey: String
    ) {
        val candidateName = (customName?.takeIf { it.isNotBlank() } ?: staged.inferredName).trim()
        val existingMatch = projectDao.getAllProjectsOnce().firstOrNull {
            it.name.trim().equals(candidateName, ignoreCase = true)
        }
        if (existingMatch != null) {
            _pendingDuplicateImport.value = PendingDuplicateImport(
                staged = staged,
                existing = existingMatch,
                customName = candidateName,
                category = category,
                accentColorHex = accentColorHex,
                iconKey = iconKey
            )
        } else {
            commitStagedAsNewProject(staged, candidateName, category, accentColorHex, iconKey)
        }
    }

    fun resolveDuplicateImport(resolution: DuplicateImportResolution) {
        val pending = _pendingDuplicateImport.value ?: return
        _pendingDuplicateImport.value = null
        viewModelScope.launch {
            when (resolution) {
                DuplicateImportResolution.CANCEL -> {
                    zipManager.discardStagedImport(pending.staged)
                    _statusBanner.value = "Import cancelled"
                }
                DuplicateImportResolution.REPLACE -> {
                    _isBusy.value = true
                    versionHistoryManager.saveSnapshot(
                        projectId = pending.existing.id,
                        name = "Before import replace (v${pending.existing.versionName})",
                        reason = "import_replace",
                        maxVersions = preferences.value.versionHistoryLimit,
                        forceIfUnchanged = false
                    )
                    val res = zipManager.commitStagedReplacing(pending.staged, pending.existing)
                    _isBusy.value = false
                    res.onSuccess { updated ->
                        projectDao.updateProject(updated)
                        refreshStorageSize()
                        _statusBanner.value = "Replaced \"${updated.name}\" (v${updated.versionName})"
                    }.onFailure { err ->
                        _statusBanner.value = "Replace failed: ${err.message}"
                    }
                }
                DuplicateImportResolution.KEEP_BOTH -> {
                    val existingNames = projectDao.getAllProjectsOnce().map { it.name.lowercase() }.toSet()
                    val baseName = pending.customName ?: pending.staged.inferredName
                    var uniqueName = "$baseName (2)"
                    var suffix = 3
                    while (uniqueName.lowercase() in existingNames) {
                        uniqueName = "$baseName ($suffix)"
                        suffix++
                    }
                    commitStagedAsNewProject(
                        staged = pending.staged,
                        customName = uniqueName,
                        category = pending.category,
                        accentColorHex = pending.accentColorHex,
                        iconKey = pending.iconKey
                    )
                }
            }
        }
    }

    private suspend fun commitStagedAsNewProject(
        staged: StagedImportData,
        customName: String?,
        category: String,
        accentColorHex: String,
        iconKey: String
    ) {
        _isBusy.value = true
        val prefs = preferences.value
        val result = zipManager.commitStagedAsNew(
            staged = staged,
            customName = customName,
            category = category,
            accentColorHex = accentColorHex,
            iconKey = iconKey
        )
        _isBusy.value = false
        result.onSuccess { entity ->
            val maxOrder = (projectDao.getAllProjectsOnce().maxOfOrNull { it.customOrder } ?: -1) + 1
            val withDefaults = entity.copy(
                enableJavaScript = prefs.defaultEnableJs,
                enableDomStorage = prefs.defaultEnableDomStorage,
                immersiveFullScreen = prefs.defaultFullScreen,
                orientationLock = prefs.defaultOrientation.name,
                keepScreenOn = prefs.defaultKeepScreenOn,
                externalLinkPolicy = prefs.defaultExternalLinkPolicy.name,
                customOrder = maxOrder
            )
            projectDao.insertProject(withDefaults)
            versionHistoryManager.saveSnapshot(
                projectId = withDefaults.id,
                name = "Initial import (v${withDefaults.versionName})",
                reason = "import",
                maxVersions = prefs.versionHistoryLimit,
                forceIfUnchanged = true
            )
            refreshStorageSize()
            _statusBanner.value = "Imported \"${withDefaults.name}\""
        }.onFailure { err ->
            _statusBanner.value = "Import failed: ${err.message}"
        }
    }

    fun replaceProjectFromZip(project: WebProjectEntity, uri: Uri) {
        viewModelScope.launch {
            _isBusy.value = true
            // Auto-snapshot before updating project from ZIP
            versionHistoryManager.saveSnapshot(
                projectId = project.id,
                name = "Before ZIP update (v${project.versionName})",
                reason = "project_update",
                maxVersions = preferences.value.versionHistoryLimit,
                forceIfUnchanged = false
            )
            val result = zipManager.updateProjectFromZipUri(project, uri)
            _isBusy.value = false
            _pendingReplaceProject.value = null
            result.onSuccess { updated ->
                projectDao.updateProject(updated)
                if (_inspectingProject.value?.id == updated.id) {
                    _inspectingProject.value = updated
                }
                if (_activeWorkspaceProject.value?.id == updated.id) {
                    _activeWorkspaceProject.value = updated
                }
                if (_activeVersionHistoryProject.value?.id == updated.id) {
                    refreshVersionHistory(updated.id)
                }
                refreshStorageSize()
                _statusBanner.value = "Updated \"${updated.name}\" to v${updated.versionName}"
            }.onFailure { err ->
                _statusBanner.value = "Update failed: ${err.message}"
            }
        }
    }

    fun exportProjectToZip(project: WebProjectEntity, uri: Uri) {
        viewModelScope.launch {
            _isBusy.value = true
            val result = zipManager.exportSingleProjectToZip(project, uri)
            _isBusy.value = false
            _pendingExportProject.value = null
            result.onSuccess {
                _statusBanner.value = "Exported \"${project.name}\" to ZIP"
            }.onFailure { err ->
                _statusBanner.value = "Export failed: ${err.message}"
            }
        }
    }

    fun refreshProjectOriginStorage(projectId: String) {
        val isolatedOrigin = LocalProjectWebViewClient.buildProjectOrigin(projectId)
        runCatching {
            WebStorage.getInstance().getUsageForOrigin(isolatedOrigin) { usage ->
                val map = _projectOriginStorageBytes.value.toMutableMap()
                map[projectId] = usage
                _projectOriginStorageBytes.value = map
            }
        }
    }

    fun clearProjectSiteData(project: WebProjectEntity) {
        val isolatedOrigin = LocalProjectWebViewClient.buildProjectOrigin(project.id)
        runCatching {
            val ws = WebStorage.getInstance()
            ws.deleteOrigin(isolatedOrigin)
            ws.deleteOrigin("https://webnest.local")
        }
        val map = _projectOriginStorageBytes.value.toMutableMap()
        map[project.id] = 0L
        _projectOriginStorageBytes.value = map
        _statusBanner.value = "Cleared isolated data for \"${project.name}\""
    }

    fun clearAllWebStorage() {
        runCatching {
            WebStorage.getInstance().deleteAllData()
        }
        _projectOriginStorageBytes.value = emptyMap()
        _statusBanner.value = "Cleared stored LocalStorage and WebView cache"
    }

    fun createHomeScreenShortcut(context: Context, project: WebProjectEntity) {
        if (!ShortcutManagerCompat.isRequestPinShortcutSupported(context)) {
            _statusBanner.value = "Launcher does not support pinned shortcuts"
            return
        }
        val launchIntent = Intent(context, MainActivity::class.java).apply {
            action = Intent.ACTION_VIEW
            putExtra(MainActivity.EXTRA_SHORTCUT_PROJECT_ID, project.id)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
        }
        val shortcut = ShortcutInfoCompat.Builder(context, "webnest_proj_${project.id}")
            .setShortLabel(project.name.take(14))
            .setLongLabel(project.name)
            .setIcon(IconCompat.createWithResource(context, R.mipmap.ic_launcher))
            .setIntent(launchIntent)
            .build()

        ShortcutManagerCompat.requestPinShortcut(context, shortcut, null)
        _statusBanner.value = "Requested home-screen shortcut for \"${project.name}\""
    }

    fun promoteTemporaryProject(project: WebProjectEntity, name: String, category: String) {
        viewModelScope.launch {
            val saved = project.copy(
                name = name.ifBlank { "Saved Quick Run" },
                category = category,
                isTemporary = false,
                updatedAt = System.currentTimeMillis()
            )
            projectDao.updateProject(saved)
            _activeRunningProject.value = saved
            refreshStorageSize()
            _statusBanner.value = "Saved \"${saved.name}\" to Projects"
        }
    }

    fun createFromAiParsedFiles(
        name: String,
        category: String,
        files: Map<String, String>,
        openDirectlyInEditor: Boolean = false
    ) {
        viewModelScope.launch {
            _isBusy.value = true
            val result = zipManager.createProjectFromFileMap(
                name = name,
                category = category,
                files = files
            )
            _isBusy.value = false
            result.onSuccess { entity ->
                val prefs = preferences.value
                val withDefaults = entity.copy(
                    enableJavaScript = prefs.defaultEnableJs,
                    enableDomStorage = prefs.defaultEnableDomStorage,
                    immersiveFullScreen = prefs.defaultFullScreen,
                    orientationLock = prefs.defaultOrientation.name,
                    keepScreenOn = prefs.defaultKeepScreenOn,
                    externalLinkPolicy = prefs.defaultExternalLinkPolicy.name
                )
                projectDao.insertProject(withDefaults)
                _showQuickBuildSheet.value = false
                refreshStorageSize()
                if (openDirectlyInEditor) {
                    openCodeEditor(withDefaults, withDefaults.entryHtmlPath, null)
                } else {
                    openProjectWorkspace(withDefaults)
                }
                _statusBanner.value = "Imported ${withDefaults.fileCount} files into \"${withDefaults.name}\""
            }.onFailure { err ->
                _statusBanner.value = "AI import failed: ${err.message}"
            }
        }
    }

    fun createEmptyProjectAndOpenEditor(name: String, category: String) {
        viewModelScope.launch {
            _isBusy.value = true
            val result = zipManager.createEmptyStarterProject(
                name = name,
                category = category
            )
            _isBusy.value = false
            result.onSuccess { entity ->
                val prefs = preferences.value
                val withDefaults = entity.copy(
                    enableJavaScript = prefs.defaultEnableJs,
                    enableDomStorage = prefs.defaultEnableDomStorage,
                    immersiveFullScreen = prefs.defaultFullScreen,
                    orientationLock = prefs.defaultOrientation.name,
                    keepScreenOn = prefs.defaultKeepScreenOn,
                    externalLinkPolicy = prefs.defaultExternalLinkPolicy.name
                )
                projectDao.insertProject(withDefaults)
                _showQuickBuildSheet.value = false
                refreshStorageSize()
                openCodeEditor(withDefaults, withDefaults.entryHtmlPath, null)
            }.onFailure { err ->
                _statusBanner.value = "Create failed: ${err.message}"
            }
        }
    }

    fun createProjectFromTemplateAndOpenEditor(
        template: WebStarterTemplate,
        name: String,
        category: String
    ) {
        viewModelScope.launch {
            _isBusy.value = true
            val files = linkedMapOf("index.html" to template.html)
            if (template.css.isNotBlank()) files["style.css"] = template.css
            if (template.js.isNotBlank()) files["app.js"] = template.js
            val res = zipManager.createProjectFromFileMap(
                name = name.ifBlank { template.title },
                category = category,
                files = files
            )
            _isBusy.value = false
            res.onSuccess { entity ->
                val prefs = preferences.value
                val withDefaults = entity.copy(
                    enableJavaScript = prefs.defaultEnableJs,
                    enableDomStorage = prefs.defaultEnableDomStorage,
                    immersiveFullScreen = prefs.defaultFullScreen,
                    orientationLock = prefs.defaultOrientation.name,
                    keepScreenOn = prefs.defaultKeepScreenOn,
                    externalLinkPolicy = prefs.defaultExternalLinkPolicy.name
                )
                projectDao.insertProject(withDefaults)
                refreshStorageSize()
                openCodeEditor(withDefaults, withDefaults.entryHtmlPath, null)
                _statusBanner.value = "Created \"${withDefaults.name}\""
            }.onFailure { err ->
                _statusBanner.value = "Create failed: ${err.message}"
            }
        }
    }

    suspend fun saveEditorFileToDisk(projectId: String, relativePath: String, content: String) {
        val res = fileManager.writeTextFile(projectId, relativePath, content)
        if (res.isSuccess) {
            LocalHttpServerService.notifyProjectSaved(projectId)
            refreshProjectAfterFileChange(projectId)
        } else {
            _statusBanner.value = "Save failed: ${res.exceptionOrNull()?.message}"
        }
    }

    suspend fun saveEditorSnapshot(
        projectId: String,
        relativePath: String,
        previousContent: String,
        reason: String
    ) {
        fileManager.saveSnapshot(projectId, relativePath, previousContent, reason)
        versionHistoryManager.saveSnapshot(
            projectId = projectId,
            name = "Before $reason ($relativePath)",
            reason = reason,
            maxVersions = preferences.value.versionHistoryLimit,
            forceIfUnchanged = false
        )
        if (_activeVersionHistoryProject.value?.id == projectId) {
            refreshVersionHistory(projectId)
        }
    }

    suspend fun replaceAllInProject(
        projectId: String,
        query: String,
        replacement: String,
        caseSensitive: Boolean = false
    ): Result<ReplaceSummary> {
        versionHistoryManager.saveSnapshot(
            projectId = projectId,
            name = "Before Replace All ('$query')",
            reason = "replace_all",
            maxVersions = preferences.value.versionHistoryLimit,
            forceIfUnchanged = false
        )
        val res = fileManager.replaceAcrossProject(projectId, query, replacement, caseSensitive)
        if (res.isSuccess) {
            reloadOpenEditorTabsAfterBulkReplace(projectId)
            refreshProjectAfterFileChange(projectId)
        }
        return res
    }

    fun refreshProjectAfterFileChange(projectId: String) {
        LocalHttpServerService.notifyProjectSaved(projectId)
        com.example.ui.components.ProjectImageCache.invalidateProject(projectId)
        viewModelScope.launch {
            val current = projectDao.getProjectById(projectId) ?: return@launch
            val rescanned = zipManager.rescanProjectEntity(current)
            if (!rescanned.isTemporary) {
                projectDao.updateProject(rescanned)
            }
            if (_activeWorkspaceProject.value?.id == projectId) {
                _activeWorkspaceProject.value = rescanned
            }
            if (_projectEditorSession.value?.project?.id == projectId) {
                _projectEditorSession.value = _projectEditorSession.value?.copy(project = rescanned)
            }
            if (_inspectingProject.value?.id == projectId) {
                _inspectingProject.value = rescanned
            }
            if (_activeVersionHistoryProject.value?.id == projectId) {
                _activeVersionHistoryProject.value = rescanned
                refreshVersionHistory(projectId)
            }
            if (_activeHealthCheckProject.value?.id == projectId) {
                _activeHealthCheckProject.value = rescanned
            }
            refreshStorageSize()
        }
    }

    // ==================== VERSION HISTORY & RECYCLE BIN ====================

    fun openVersionHistory(project: WebProjectEntity) {
        _activeVersionHistoryProject.value = project
        refreshVersionHistory(project.id)
    }

    fun closeVersionHistory() {
        _activeVersionHistoryProject.value = null
        _versionHistory.value = emptyList()
    }

    fun refreshVersionHistory(projectId: String) {
        viewModelScope.launch {
            _versionHistory.value = versionHistoryManager.listVersions(projectId)
        }
    }

    suspend fun diffVersionAgainstCurrent(projectId: String, versionId: String): List<VersionFileDiff> {
        return versionHistoryManager.diffVersionAgainstCurrent(projectId, versionId)
    }

    fun saveManualVersion(project: WebProjectEntity, name: String) {
        viewModelScope.launch {
            val res = versionHistoryManager.saveSnapshot(
                projectId = project.id,
                name = name.trim().ifBlank { "Manual snapshot" },
                reason = "manual",
                maxVersions = preferences.value.versionHistoryLimit,
                forceIfUnchanged = true
            )
            res.onSuccess { entry ->
                refreshVersionHistory(project.id)
                refreshStorageSize()
                _statusBanner.value = "Saved version \"${entry?.name ?: name}\""
            }.onFailure { err ->
                _statusBanner.value = "Snapshot failed: ${err.message}"
            }
        }
    }

    fun restoreWholeProjectVersion(project: WebProjectEntity, versionId: String) {
        viewModelScope.launch {
            _isBusy.value = true
            val res = versionHistoryManager.restoreWholeProject(
                projectId = project.id,
                versionId = versionId,
                maxVersions = preferences.value.versionHistoryLimit
            )
            _isBusy.value = false
            res.onSuccess { restored ->
                refreshProjectAfterFileChange(project.id)
                refreshVersionHistory(project.id)
                _statusBanner.value = "Restored project to \"${restored.name}\""
            }.onFailure { err ->
                _statusBanner.value = "Restore failed: ${err.message}"
            }
        }
    }

    fun restoreSingleFileVersion(project: WebProjectEntity, versionId: String, relativePath: String) {
        viewModelScope.launch {
            _isBusy.value = true
            val res = versionHistoryManager.restoreSingleFile(
                projectId = project.id,
                versionId = versionId,
                relativePath = relativePath,
                maxVersions = preferences.value.versionHistoryLimit
            )
            _isBusy.value = false
            res.onSuccess { rel ->
                refreshProjectAfterFileChange(project.id)
                refreshVersionHistory(project.id)
                _statusBanner.value = "Restored $rel"
            }.onFailure { err ->
                _statusBanner.value = "File restore failed: ${err.message}"
            }
        }
    }

    fun deleteVersion(projectId: String, versionId: String) {
        viewModelScope.launch {
            versionHistoryManager.deleteVersion(projectId, versionId)
            refreshVersionHistory(projectId)
            refreshStorageSize()
        }
    }

    fun setShowRecycleBinSheet(show: Boolean) {
        _showRecycleBinSheet.value = show
        if (show) refreshTrashItems()
    }

    fun refreshTrashItems() {
        viewModelScope.launch {
            _trashItems.value = versionHistoryManager.listTrashItems()
        }
    }

    fun deleteProject(project: WebProjectEntity) {
        viewModelScope.launch {
            if (project.isTemporary) {
                zipManager.deleteProjectFiles(project.id)
                projectDao.deleteProjectById(project.id)
            } else {
                versionHistoryManager.moveProjectToTrash(
                    project = project,
                    retentionDays = preferences.value.trashRetentionDays
                )
                projectDao.deleteProjectById(project.id)
            }
            if (_inspectingProject.value?.id == project.id) {
                _inspectingProject.value = null
            }
            if (_activeRunningProject.value?.id == project.id) {
                _activeRunningProject.value = null
            }
            if (_activeWorkspaceProject.value?.id == project.id) {
                _activeWorkspaceProject.value = null
            }
            if (_projectEditorSession.value?.project?.id == project.id) {
                _projectEditorSession.value = null
                if (_editorStudioMode.value == EditorStudioMode.PROJECT) {
                    _editorStudioMode.value = EditorStudioMode.HOME
                }
            }
            if (_activeVersionHistoryProject.value?.id == project.id) {
                _activeVersionHistoryProject.value = null
            }
            if (_activeHealthCheckProject.value?.id == project.id) {
                _activeHealthCheckProject.value = null
            }
            refreshTrashItems()
            refreshStorageSize()
            _statusBanner.value = if (project.isTemporary) {
                "Deleted \"${project.name}\""
            } else {
                "Moved \"${project.name}\" to Recycle Bin"
            }
        }
    }

    suspend fun moveProjectFileToTrash(project: WebProjectEntity, relativePath: String): Result<Unit> {
        val res = versionHistoryManager.moveFileToTrash(
            projectId = project.id,
            projectName = project.name,
            relativePath = relativePath,
            retentionDays = preferences.value.trashRetentionDays
        )
        return res.map {
            refreshTrashItems()
            refreshProjectAfterFileChange(project.id)
            _statusBanner.value = "Moved $relativePath to Recycle Bin"
        }
    }

    fun restoreTrashItem(item: TrashItem) {
        viewModelScope.launch {
            _isBusy.value = true
            when (item.type) {
                TrashItemType.PROJECT -> {
                    val res = versionHistoryManager.restoreProjectFromTrash(item.trashId)
                    res.onSuccess { restored ->
                        val rescanned = zipManager.rescanProjectEntity(restored)
                        projectDao.insertProject(rescanned)
                        _statusBanner.value = "Restored project \"${rescanned.name}\""
                    }.onFailure { err ->
                        _statusBanner.value = "Restore failed: ${err.message}"
                    }
                }
                TrashItemType.FILE -> {
                    val res = versionHistoryManager.restoreFileFromTrash(item.trashId)
                    res.onSuccess { (projectId, relPath) ->
                        refreshProjectAfterFileChange(projectId)
                        _statusBanner.value = "Restored $relPath"
                    }.onFailure { err ->
                        _statusBanner.value = "Restore failed: ${err.message}"
                    }
                }
            }
            _isBusy.value = false
            refreshTrashItems()
            refreshStorageSize()
        }
    }

    fun deleteTrashItemPermanently(item: TrashItem) {
        viewModelScope.launch {
            versionHistoryManager.deleteTrashItemPermanently(item.trashId)
            if (item.type == TrashItemType.PROJECT) {
                versionHistoryManager.deleteAllVersionsForProject(item.projectId)
            }
            refreshTrashItems()
            refreshStorageSize()
            _statusBanner.value = "Permanently deleted \"${item.displayName}\""
        }
    }

    fun emptyRecycleBin() {
        viewModelScope.launch {
            _isBusy.value = true
            val existingIds = projectDao.getAllProjectsOnce().map { it.id }.toSet()
            val trashedProjects = _trashItems.value.filter { it.type == TrashItemType.PROJECT }.map { it.projectId }
            versionHistoryManager.emptyTrash()
            trashedProjects.filter { it !in existingIds }.forEach { orphanId ->
                versionHistoryManager.deleteAllVersionsForProject(orphanId)
            }
            _isBusy.value = false
            refreshTrashItems()
            refreshStorageSize()
            _statusBanner.value = "Recycle Bin emptied"
        }
    }

    // ==================== PROJECT HEALTH CHECK & OFFLINE FIXER ====================

    fun openHealthCheck(project: WebProjectEntity) {
        offlineFixerManager.resetProgress()
        _activeHealthCheckProject.value = project
        runHealthCheck(project)
    }

    fun closeHealthCheck() {
        _activeHealthCheckProject.value = null
        _healthReport.value = null
        offlineFixerManager.resetProgress()
    }

    fun runHealthCheck(project: WebProjectEntity) {
        viewModelScope.launch {
            val report = healthAnalyzer.analyzeProject(
                project = project,
                projectDir = zipManager.getProjectDir(project.id)
            )
            _healthReport.value = report
        }
    }

    fun clearProjectHealthErrors(project: WebProjectEntity) {
        healthAnalyzer.clearRunErrors(project.id)
        runHealthCheck(project)
    }

    fun recordWebRunError(projectId: String, entry: WebConsoleEntry) {
        healthAnalyzer.recordRunError(projectId, entry)
    }

    fun runOfflineFixer(project: WebProjectEntity) {
        viewModelScope.launch {
            val report = _healthReport.value ?: healthAnalyzer.analyzeProject(
                project = project,
                projectDir = zipManager.getProjectDir(project.id)
            )
            val deps = report.cdnDependencies
            if (deps.isEmpty()) {
                _statusBanner.value = "No external CDN dependencies to download"
                return@launch
            }
            // Safety snapshot before downloading into /vendor & rewriting links
            versionHistoryManager.saveSnapshot(
                projectId = project.id,
                name = "Before Offline Fix (${deps.size} CDN assets)",
                reason = "offline_fix",
                maxVersions = preferences.value.versionHistoryLimit,
                forceIfUnchanged = false
            )
            val dir = zipManager.getProjectDir(project.id)
            val res = offlineFixerManager.downloadAndMakeOffline(dir, deps)
            refreshProjectAfterFileChange(project.id)
            val refreshedProject = projectDao.getProjectById(project.id) ?: project
            runHealthCheck(refreshedProject)
            res.onSuccess { summary ->
                _statusBanner.value = summary
            }.onFailure { err ->
                _statusBanner.value = err.message ?: "Offline Fixer failed"
            }
        }
    }

    // ==================== ORGANIZATION, DUPLICATE, FAVICON, SCREENSHOT COVER, BULK ====================

    fun duplicateProject(project: WebProjectEntity, customName: String? = null) {
        viewModelScope.launch {
            _isBusy.value = true
            val existingNames = projectDao.getAllProjectsOnce().map { it.name.lowercase() }.toSet()
            var candidate = customName?.trim()?.takeIf { it.isNotBlank() } ?: "${project.name} Copy"
            var counter = 2
            while (candidate.lowercase() in existingNames) {
                candidate = "${project.name} Copy $counter"
                counter++
            }
            val res = zipManager.duplicateProjectStorage(project, candidate)
            _isBusy.value = false
            res.onSuccess { copy ->
                projectDao.insertProject(copy)
                versionHistoryManager.saveSnapshot(
                    projectId = copy.id,
                    name = "Duplicated from ${project.name}",
                    reason = "duplicate",
                    maxVersions = preferences.value.versionHistoryLimit,
                    forceIfUnchanged = true
                )
                refreshStorageSize()
                _statusBanner.value = "Duplicated as \"${copy.name}\""
            }.onFailure { err ->
                _statusBanner.value = "Duplicate failed: ${err.message}"
            }
        }
    }

    fun renameProject(project: WebProjectEntity, newName: String) {
        val trimmed = newName.trim()
        if (trimmed.isBlank()) return
        saveProjectCustomizations(project.copy(name = trimmed))
    }

    fun togglePinProject(project: WebProjectEntity) {
        viewModelScope.launch {
            val updated = project.copy(isPinned = !project.isPinned, updatedAt = System.currentTimeMillis())
            projectDao.updateProject(updated)
            syncActiveProjectRefs(updated)
            _statusBanner.value = if (updated.isPinned) "Pinned \"${updated.name}\"" else "Unpinned \"${updated.name}\""
        }
    }

    fun moveProjectCustomOrder(project: WebProjectEntity, delta: Int) {
        viewModelScope.launch {
            val ordered = filteredProjects.value.toMutableList()
            val idx = ordered.indexOfFirst { it.id == project.id }
            if (idx < 0) return@launch
            val targetIdx = (idx + delta).coerceIn(0, ordered.lastIndex)
            if (idx == targetIdx) return@launch
            val moved = ordered.removeAt(idx)
            ordered.add(targetIdx, moved)

            val allMap = projectDao.getAllProjectsOnce().associateBy { it.id }.toMutableMap()
            ordered.forEachIndexed { pos, item ->
                val updated = item.copy(customOrder = pos)
                allMap[item.id] = updated
                projectDao.updateProject(updated)
            }
            val remainingStart = ordered.size
            allMap.values
                .filter { item -> ordered.none { it.id == item.id } }
                .sortedBy { it.customOrder }
                .forEachIndexed { offset, item ->
                    projectDao.updateProject(item.copy(customOrder = remainingStart + offset))
                }
        }
    }

    fun applyAutoFavicon(project: WebProjectEntity) {
        viewModelScope.launch {
            val detected = zipManager.detectProjectFavicon(project)
            if (detected != null) {
                com.example.ui.components.ProjectImageCache.invalidateProject(project.id)
                val updated = project.copy(
                    iconKey = "auto",
                    customIconPath = detected,
                    updatedAt = System.currentTimeMillis()
                )
                projectDao.updateProject(updated)
                syncActiveProjectRefs(updated)
                _statusBanner.value = "Detected favicon for \"${updated.name}\""
            } else {
                _statusBanner.value = "No favicon or icon file found inside project"
            }
        }
    }

    fun resetToLetterIcon(project: WebProjectEntity) {
        viewModelScope.launch {
            com.example.ui.components.ProjectImageCache.invalidateProject(project.id)
            val updated = project.copy(
                iconKey = "auto",
                customIconPath = null,
                updatedAt = System.currentTimeMillis()
            )
            projectDao.updateProject(updated)
            syncActiveProjectRefs(updated)
            _statusBanner.value = "Switched to letter icon"
        }
    }

    fun setProjectCoverFromBitmap(project: WebProjectEntity, bitmap: android.graphics.Bitmap) {
        viewModelScope.launch {
            val res = ScreenshotCaptureHelper.saveBitmapAsCoverFile(getApplication(), project.id, bitmap)
            res.onSuccess { path ->
                com.example.ui.components.ProjectImageCache.invalidateProject(project.id)
                val updated = project.copy(coverImagePath = path, updatedAt = System.currentTimeMillis())
                if (!updated.isTemporary) {
                    projectDao.updateProject(updated)
                }
                syncActiveProjectRefs(updated)
                refreshStorageSize()
                _statusBanner.value = "Updated project cover for \"${updated.name}\""
            }.onFailure { err ->
                _statusBanner.value = "Cover save failed: ${err.message}"
            }
        }
    }

    private fun syncActiveProjectRefs(updated: WebProjectEntity) {
        if (_inspectingProject.value?.id == updated.id) _inspectingProject.value = updated
        if (_activeRunningProject.value?.id == updated.id) _activeRunningProject.value = updated
        if (_activeWorkspaceProject.value?.id == updated.id) _activeWorkspaceProject.value = updated
        if (_projectEditorSession.value?.project?.id == updated.id) {
            _projectEditorSession.value = _projectEditorSession.value?.copy(project = updated)
        }
    }

    fun bulkMoveCategory(projectIds: Set<String>, category: String) {
        if (projectIds.isEmpty()) return
        viewModelScope.launch {
            val now = System.currentTimeMillis()
            allProjects.value.filter { it.id in projectIds }.forEach { proj ->
                val updated = proj.copy(category = category, updatedAt = now)
                projectDao.updateProject(updated)
                syncActiveProjectRefs(updated)
            }
            _statusBanner.value = "Moved ${projectIds.size} projects to $category"
        }
    }

    fun bulkAddCollection(projectIds: Set<String>, collectionName: String) {
        val clean = collectionName.trim()
        if (projectIds.isEmpty() || clean.isBlank()) return
        viewModelScope.launch {
            val now = System.currentTimeMillis()
            allProjects.value.filter { it.id in projectIds }.forEach { proj ->
                val existing = proj.collections.split(',').map { it.trim() }.filter { it.isNotBlank() }
                val merged = (existing + clean).distinctBy { it.lowercase() }.joinToString(", ")
                val updated = proj.copy(collections = merged, updatedAt = now)
                projectDao.updateProject(updated)
                syncActiveProjectRefs(updated)
            }
            _statusBanner.value = "Added collection \"$clean\" to ${projectIds.size} projects"
        }
    }

    fun bulkAddTag(projectIds: Set<String>, tag: String) {
        val clean = tag.trim().removePrefix("#")
        if (projectIds.isEmpty() || clean.isBlank()) return
        viewModelScope.launch {
            val now = System.currentTimeMillis()
            allProjects.value.filter { it.id in projectIds }.forEach { proj ->
                val existing = proj.tags.split(',').map { it.trim() }.filter { it.isNotBlank() }
                val merged = (existing + clean).distinctBy { it.lowercase() }.joinToString(", ")
                val updated = proj.copy(tags = merged, updatedAt = now)
                projectDao.updateProject(updated)
                syncActiveProjectRefs(updated)
            }
            _statusBanner.value = "Tagged ${projectIds.size} projects with #$clean"
        }
    }

    fun bulkExportProjectsZip(projectIds: Set<String>, outputUri: Uri) {
        viewModelScope.launch {
            _isBusy.value = true
            val selected = allProjects.value.filter { it.id in projectIds }
            val res = zipManager.exportSelectedProjectsToZip(selected, outputUri)
            _isBusy.value = false
            res.onSuccess { count ->
                _statusBanner.value = "Exported $count projects to ZIP"
            }.onFailure { err ->
                _statusBanner.value = "Bulk export failed: ${err.message}"
            }
        }
    }

    fun bulkDeleteProjects(projectIds: Set<String>) {
        if (projectIds.isEmpty()) return
        viewModelScope.launch {
            val selected = allProjects.value.filter { it.id in projectIds }
            selected.forEach { proj ->
                versionHistoryManager.moveProjectToTrash(
                    project = proj,
                    retentionDays = preferences.value.trashRetentionDays
                )
                projectDao.deleteProjectById(proj.id)
                if (_activeWorkspaceProject.value?.id == proj.id) _activeWorkspaceProject.value = null
                if (_inspectingProject.value?.id == proj.id) _inspectingProject.value = null
            }
            refreshTrashItems()
            refreshStorageSize()
            _statusBanner.value = "Moved ${selected.size} projects to Recycle Bin"
        }
    }

    // ==================== IMAGE OPTIMIZER ====================

    fun openImageOptimizer(project: WebProjectEntity) {
        _activeImageOptimizerProject.value = project
        _lastOptimizeResults.value = emptyList()
        refreshProjectImages(project.id)
    }

    fun closeImageOptimizer() {
        _activeImageOptimizerProject.value = null
        _projectImages.value = emptyList()
        _lastOptimizeResults.value = emptyList()
    }

    fun refreshProjectImages(projectId: String) {
        viewModelScope.launch(Dispatchers.IO) {
            val list = ImageOptimizerManager.scanProjectImages(zipManager.getProjectDir(projectId))
            _projectImages.value = list
        }
    }

    fun optimizeSingleImage(project: WebProjectEntity, relativePath: String, quality: Int = 82) {
        viewModelScope.launch {
            _isOptimizingImages.value = true
            versionHistoryManager.saveSnapshot(
                projectId = project.id,
                name = "Before WebP optimize ($relativePath)",
                reason = "image_optimize",
                maxVersions = preferences.value.versionHistoryLimit,
                forceIfUnchanged = false
            )
            val res = ImageOptimizerManager.optimizeImageToWebP(
                projectDir = zipManager.getProjectDir(project.id),
                relativePath = relativePath,
                quality = quality
            )
            _isOptimizingImages.value = false
            res.onSuccess { summary ->
                _lastOptimizeResults.value = listOf(summary)
                refreshProjectAfterFileChange(project.id)
                refreshProjectImages(project.id)
                _statusBanner.value = summary.skippedReason
                    ?: "Optimized ${summary.newRelativePath} (saved ${com.example.ui.components.formatBytes(summary.savedBytes.coerceAtLeast(0L))})"
            }.onFailure { err ->
                _statusBanner.value = "Optimize failed: ${err.message}"
            }
        }
    }

    fun optimizeAllLargeImages(project: WebProjectEntity, minBytes: Long = 80L * 1024L, quality: Int = 82) {
        viewModelScope.launch {
            val dir = zipManager.getProjectDir(project.id)
            val targets = _projectImages.value.filter { it.sizeBytes >= minBytes }
            if (targets.isEmpty()) {
                _statusBanner.value = "No large images above 80 KB found"
                return@launch
            }
            _isOptimizingImages.value = true
            versionHistoryManager.saveSnapshot(
                projectId = project.id,
                name = "Before batch WebP optimize (${targets.size} images)",
                reason = "image_optimize_all",
                maxVersions = preferences.value.versionHistoryLimit,
                forceIfUnchanged = false
            )
            val results = mutableListOf<ImageOptimizeResult>()
            targets.forEach { asset ->
                ImageOptimizerManager.optimizeImageToWebP(dir, asset.relativePath, quality)
                    .onSuccess { results.add(it) }
            }
            _isOptimizingImages.value = false
            _lastOptimizeResults.value = results
            refreshProjectAfterFileChange(project.id)
            refreshProjectImages(project.id)
            val totalSaved = results.sumOf { it.savedBytes.coerceAtLeast(0L) }
            _statusBanner.value = "Optimized ${results.size} images • saved ${com.example.ui.components.formatBytes(totalSaved)}"
        }
    }

    // ==================== BACKUP & RESTORE ====================

    fun exportFullBackup(uri: Uri) {
        exportBackupWithOptions(uri, selectedProjectIds = null, includeSettings = true)
    }

    fun exportBackupWithOptions(
        uri: Uri,
        selectedProjectIds: Set<String>?,
        includeSettings: Boolean
    ) {
        viewModelScope.launch {
            _isBusy.value = true
            val all = projectDao.getAllProjectsOnce()
            val chosen = if (selectedProjectIds == null) all else all.filter { it.id in selectedProjectIds }
            val settingsObj = if (includeSettings) {
                preferencesRepository.exportNonSecretSettingsJson(preferences.value)
            } else null

            val res = zipManager.exportBackupBundle(uri, chosen, settingsObj)
            _isBusy.value = false
            res.onSuccess { (count, sizeBytes) ->
                preferencesRepository.recordBackupCompleted(System.currentTimeMillis(), sizeBytes)
                _statusBanner.value = "Saved backup ($count projects, ${com.example.ui.components.formatBytes(sizeBytes)})"
            }.onFailure { err ->
                _statusBanner.value = "Backup failed: ${err.message}"
            }
        }
    }

    fun inspectBackupFile(uri: Uri) {
        viewModelScope.launch {
            _isBusy.value = true
            val existing = projectDao.getAllProjectsOnce()
            val res = zipManager.inspectBackupArchive(uri, existing)
            _isBusy.value = false
            res.onSuccess { preview ->
                _pendingBackupPreview.value = preview
            }.onFailure { err ->
                _statusBanner.value = "Backup read failed: ${err.message}"
            }
        }
    }

    fun dismissBackupPreview() {
        _pendingBackupPreview.value?.let { zipManager.discardBackupPreview(it) }
        _pendingBackupPreview.value = null
    }

    fun confirmBackupRestore(mode: BackupRestoreMode, restoreSettings: Boolean) {
        val preview = _pendingBackupPreview.value ?: return
        _pendingBackupPreview.value = null
        viewModelScope.launch {
            _isBusy.value = true
            val existing = projectDao.getAllProjectsOnce()
            val res = zipManager.applyBackupPreview(
                preview = preview,
                mode = mode,
                restoreSettings = restoreSettings,
                existingProjects = existing,
                onDeleteProjectFiles = { deletedId ->
                    versionHistoryManager.deleteAllVersionsForProject(deletedId)
                }
            )
            res.onSuccess { (restoredProjects, summary) ->
                if (mode == BackupRestoreMode.REPLACE) {
                    projectDao.deleteAllProjects()
                }
                projectDao.insertAll(restoredProjects)
                if (restoreSettings && preview.settingsJson != null) {
                    preferencesRepository.importSettingsFromJson(preview.settingsJson)
                }
                _backupRestoreSummary.value = summary
                refreshStorageSize()
                _statusBanner.value = "Restored ${restoredProjects.size} projects"
            }.onFailure { err ->
                _statusBanner.value = "Restore failed: ${err.message}"
            }
            _isBusy.value = false
        }
    }

    fun dismissBackupRestoreSummary() {
        _backupRestoreSummary.value = null
    }

    fun setBackupReminderFrequency(freq: BackupReminderFrequency) = viewModelScope.launch {
        preferencesRepository.setBackupReminderFrequency(freq)
    }

    fun dismissBackupReminder() = viewModelScope.launch {
        preferencesRepository.dismissBackupReminder()
    }

    fun importFullBackup(uri: Uri) {
        inspectBackupFile(uri)
    }

    fun listHtmlPagesForProject(projectId: String): List<String> {
        return zipManager.listProjectHtmlPages(projectId)
    }

    fun listFilesForProject(projectId: String): List<ProjectFileInfo> {
        return zipManager.listProjectFiles(projectId)
    }

    fun scanCdnLinksForProject(projectId: String): List<String> {
        return zipManager.scanExternalCdnLinks(projectId)
    }

    fun scanBrokenLinksForProject(projectId: String): List<String> {
        return zipManager.scanBrokenRelativeLinks(projectId)
    }

    fun ensureServerStartedAndOpenBrowser(context: Context, project: WebProjectEntity?) {
        viewModelScope.launch {
            val prefs = preferences.value
            syncRuntimeConfig(prefs)
            if (!serverStatus.value.isRunning) {
                LocalHttpServerService.startServer(
                    getApplication(),
                    prefs.serverPort,
                    prefs.serverAllowLan
                )
                var attempts = 0
                while (!serverStatus.value.isRunning && attempts < 20) {
                    delay(50)
                    attempts++
                }
            }
            val activePort = if (serverStatus.value.isRunning) serverStatus.value.port else prefs.serverPort
            val uniqueSlugs = ZipProjectManager.resolveUniqueSlugs(allProjects.value)
            val slug = project?.let { uniqueSlugs[it.id] ?: ZipProjectManager.resolveUrlSlug(it) }
            val url = if (slug != null) {
                "http://localhost:$activePort/$slug/"
            } else {
                "http://localhost:$activePort/"
            }
            runCatching {
                val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url)).apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                context.startActivity(intent)
            }.onFailure {
                _statusBanner.value = "No browser found to open $url"
            }
        }
    }

    fun refreshStorageSize() {
        viewModelScope.launch {
            _totalStorageBytes.value =
                zipManager.getTotalStorageUsedBytes() + versionHistoryManager.getHistoryAndTrashStorageBytes()
        }
    }

    // Local Server & Share Online Controls
    fun toggleLocalServer(enable: Boolean) {
        val prefs = preferences.value
        syncRuntimeConfig(prefs)
        if (enable) {
            LocalHttpServerService.startServer(
                getApplication(),
                prefs.serverPort,
                prefs.serverAllowLan
            )
        } else {
            LocalHttpServerService.stopServer(getApplication())
        }
    }

    fun toggleShareOnline(enable: Boolean) {
        val prefs = preferences.value
        syncRuntimeConfig(prefs)
        if (enable) {
            val port = if (serverStatus.value.isRunning) serverStatus.value.port else prefs.serverPort
            LocalHttpServerService.startShareOnline(
                getApplication(),
                port,
                prefs.serverAllowLan
            )
        } else {
            LocalHttpServerService.stopShareOnline(getApplication())
        }
    }

    fun retryShareOnline() {
        toggleShareOnline(true)
    }

    fun clearRequestLogs() {
        LocalHttpServerService.clearRequestLogs()
    }

    fun updateProjectSlug(project: WebProjectEntity, rawSlug: String) {
        viewModelScope.launch {
            val sanitized = ZipProjectManager.sanitizeSlug(rawSlug)
            val updated = project.copy(
                serverSlug = sanitized,
                updatedAt = System.currentTimeMillis()
            )
            projectDao.updateProject(updated)
            if (_inspectingProject.value?.id == updated.id) {
                _inspectingProject.value = updated
            }
            if (_activeWorkspaceProject.value?.id == updated.id) {
                _activeWorkspaceProject.value = updated
            }
            if (_activeRunningProject.value?.id == updated.id) {
                _activeRunningProject.value = updated
            }
            val effective = ZipProjectManager.resolveUniqueSlugs(allProjects.value.map {
                if (it.id == updated.id) updated else it
            })[updated.id] ?: ZipProjectManager.resolveUrlSlug(updated)
            _statusBanner.value = "Project slug set to /$effective/"
        }
    }

    fun updateServerPort(port: Int) {
        viewModelScope.launch {
            preferencesRepository.setServerPort(port)
            if (serverStatus.value.isRunning) {
                LocalHttpServerService.startServer(
                    getApplication(),
                    port,
                    preferences.value.serverAllowLan
                )
            }
        }
    }

    fun updateServerAllowLan(allow: Boolean) {
        viewModelScope.launch {
            preferencesRepository.setServerAllowLan(allow)
            if (serverStatus.value.isRunning) {
                LocalHttpServerService.startServer(
                    getApplication(),
                    preferences.value.serverPort,
                    allow
                )
            }
        }
    }

    fun updateServerAutoStart(auto: Boolean) {
        viewModelScope.launch {
            preferencesRepository.setServerAutoStart(auto)
        }
    }

    // Security & App Lock methods (Keystore + salted PBKDF2 + attempt lockout + Biometrics)
    fun verifyUnlockCredential(rawInput: String): Boolean {
        val prefs = preferences.value
        val now = System.currentTimeMillis()
        if (prefs.lockoutUntilMs > now) {
            return false
        }
        val valid = SecurityCryptoManager.verifyCredential(
            rawInput = rawInput,
            sealedVerifier = prefs.encryptedCredentialVerifier,
            legacyCredentialHash = prefs.credentialHash
        )
        if (valid) {
            viewModelScope.launch {
                if (prefs.encryptedCredentialVerifier.isBlank() && rawInput.isNotBlank()) {
                    // Migrate legacy SHA-256 hash silently to Keystore-sealed PBKDF2 verifier
                    preferencesRepository.configureAppLock(
                        enabled = prefs.appLockEnabled,
                        method = prefs.lockMethod,
                        sealedVerifier = SecurityCryptoManager.sealCredential(rawInput)
                    )
                } else {
                    preferencesRepository.clearLockAttempts()
                }
            }
            completePendingUnlock()
            return true
        } else {
            val nextAttempts = prefs.failedLockAttempts + 1
            val lockoutDuration = when {
                nextAttempts >= 8 -> 120_000L
                nextAttempts >= 5 -> 30_000L
                else -> 0L
            }
            val lockoutUntil = if (lockoutDuration > 0L) now + lockoutDuration else 0L
            viewModelScope.launch {
                preferencesRepository.recordFailedLockAttempt(nextAttempts, lockoutUntil)
            }
            return false
        }
    }

    fun verifyBiometricSuccess() {
        val prefs = preferences.value
        if (prefs.lockoutUntilMs > System.currentTimeMillis()) return
        viewModelScope.launch {
            preferencesRepository.clearLockAttempts()
        }
        completePendingUnlock()
    }

    private fun completePendingUnlock() {
        when (val target = _unlockTarget.value) {
            is UnlockTarget.GlobalWorkspace -> {
                _unlockTarget.value = null
            }
            is UnlockTarget.ProtectedProject -> {
                _unlockTarget.value = null
                launchProjectImmediate(target.project)
            }
            is UnlockTarget.ProtectedWorkspace -> {
                _unlockTarget.value = null
                _activeWorkspaceInitialTab.value = target.initialTab
                _activeWorkspaceProject.value = target.project
                refreshProjectOriginStorage(target.project.id)
            }
            is UnlockTarget.ProtectedSettings -> {
                _unlockTarget.value = null
                _isSettingsUnlockedThisSession.value = true
                _currentTab.value = WebNestTab.SETTINGS
            }
            null -> {}
        }
    }

    fun cancelUnlockPrompt() {
        if (_unlockTarget.value !is UnlockTarget.GlobalWorkspace) {
            _unlockTarget.value = null
        }
    }

    fun lockWorkspaceNow() {
        val prefs = preferences.value
        if (prefs.appLockEnabled && hasLockCredential(prefs)) {
            _isSettingsUnlockedThisSession.value = false
            _activeRunningProject.value = null
            _unlockTarget.value = UnlockTarget.GlobalWorkspace
        } else {
            _statusBanner.value = "Enable App Lock in Settings first"
        }
    }

    fun onAppBackgrounded() {
        lastBackgroundTimestamp = System.currentTimeMillis()
        viewModelScope.launch {
            persistPlaygroundNowInternal()
            if (preferences.value.editorAutoSave) {
                saveAllProjectTabsToDisk()
            }
        }
    }

    fun onAppResumed() {
        val prefs = preferences.value
        if (prefs.appLockEnabled &&
            hasLockCredential(prefs) &&
            prefs.lockOnAppSwitch &&
            lastBackgroundTimestamp > 0L
        ) {
            val elapsed = System.currentTimeMillis() - lastBackgroundTimestamp
            if (elapsed >= prefs.autoLockTimeout.millis) {
                _isSettingsUnlockedThisSession.value = false
                if (!prefs.lockSelectedProjectsOnly) {
                    _unlockTarget.value = UnlockTarget.GlobalWorkspace
                } else {
                    val running = _activeRunningProject.value
                    if (running != null && running.isProtected) {
                        _activeRunningProject.value = null
                        _unlockTarget.value = UnlockTarget.ProtectedProject(running)
                    }
                    val ws = _activeWorkspaceProject.value
                    if (ws != null && ws.isProtected) {
                        _activeWorkspaceProject.value = null
                        _unlockTarget.value = UnlockTarget.ProtectedWorkspace(ws, _activeWorkspaceInitialTab.value)
                    }
                }
            }
        }
    }

    // Preference Setters
    fun setThemeMode(mode: ThemeMode) = viewModelScope.launch { preferencesRepository.setThemeMode(mode) }
    fun setSurfaceStyle(style: SurfaceThemeStyle) = viewModelScope.launch { preferencesRepository.setSurfaceStyle(style) }
    fun setAccentPreset(preset: AccentPreset) = viewModelScope.launch { preferencesRepository.setAccentPreset(preset) }
    fun setTypographyPreset(preset: TypographyPreset) = viewModelScope.launch { preferencesRepository.setTypographyPreset(preset) }
    fun setFontScale(scale: Float) = viewModelScope.launch { preferencesRepository.setFontScale(scale) }
    fun setWallpaperPreset(preset: WallpaperPreset) = viewModelScope.launch { preferencesRepository.setWallpaperPreset(preset) }
    fun setLauncherLayout(mode: LauncherLayoutMode) = viewModelScope.launch { preferencesRepository.setLauncherLayout(mode) }
    fun setGridColumns(columns: Int) = viewModelScope.launch { preferencesRepository.setGridColumns(columns) }
    fun setIconShape(shape: AppIconShape) = viewModelScope.launch { preferencesRepository.setIconShape(shape) }
    fun setIconSize(size: AppIconSize) = viewModelScope.launch { preferencesRepository.setIconSize(size) }
    fun setAnimationPreference(pref: AnimationPreference) = viewModelScope.launch { preferencesRepository.setAnimationPreference(pref) }
    fun setPerformanceMode(mode: PerformanceMode) = viewModelScope.launch { preferencesRepository.setPerformanceMode(mode) }
    fun setAnimationSpeed(speed: AnimationSpeed) = viewModelScope.launch { preferencesRepository.setAnimationSpeed(speed) }
    fun setHapticFeedbackEnabled(enabled: Boolean) = viewModelScope.launch { preferencesRepository.setHapticFeedbackEnabled(enabled) }
    fun setShowQuickDock(show: Boolean) = viewModelScope.launch { preferencesRepository.setShowQuickDock(show) }
    fun setShowAppBadges(show: Boolean) = viewModelScope.launch { preferencesRepository.setShowAppBadges(show) }
    fun setStrictOfflineSandbox(strict: Boolean) = viewModelScope.launch { preferencesRepository.setStrictOfflineSandbox(strict) }
    fun setDefaultEnableJs(enabled: Boolean) = viewModelScope.launch { preferencesRepository.setDefaultEnableJs(enabled) }
    fun setDefaultEnableDomStorage(enabled: Boolean) = viewModelScope.launch { preferencesRepository.setDefaultEnableDomStorage(enabled) }
    fun setShowFloatingHud(show: Boolean) = viewModelScope.launch { preferencesRepository.setShowFloatingHud(show) }

    fun configureAppLock(enabled: Boolean, method: LockMethod, rawCredential: String?) = viewModelScope.launch {
        val sealed = rawCredential?.takeIf { it.isNotBlank() }?.let {
            SecurityCryptoManager.sealCredential(it)
        }
        preferencesRepository.configureAppLock(enabled, method, sealed)
        _isSettingsUnlockedThisSession.value = true
        _statusBanner.value = if (enabled) "App Lock enabled" else "App Lock disabled"
    }

    fun setAutoLockTimeout(timeout: AutoLockTimeout) = viewModelScope.launch { preferencesRepository.setAutoLockTimeout(timeout) }
    fun setProtectSettingsScreen(protect: Boolean) = viewModelScope.launch { preferencesRepository.setProtectSettingsScreen(protect) }

    fun disableAppLock() = viewModelScope.launch {
        preferencesRepository.disableAppLock()
        _unlockTarget.value = null
        _statusBanner.value = "App Lock disabled"
    }

    fun resetAppLockCredentials() = viewModelScope.launch {
        preferencesRepository.resetAppLockCredentials()
        _unlockTarget.value = null
        _isSettingsUnlockedThisSession.value = false
        _statusBanner.value = "App Lock credentials cleared"
    }

    fun setVersionHistoryLimit(limit: Int) = viewModelScope.launch {
        preferencesRepository.setVersionHistoryLimit(limit)
        versionHistoryManager.pruneAllProjects(limit)
        _activeVersionHistoryProject.value?.let { refreshVersionHistory(it.id) }
        refreshStorageSize()
    }

    fun setAutoSnapshotOnSessionEnd(enabled: Boolean) = viewModelScope.launch {
        preferencesRepository.setAutoSnapshotOnSessionEnd(enabled)
    }

    fun setBiometricUnlockEnabled(enabled: Boolean) = viewModelScope.launch {
        preferencesRepository.setBiometricUnlockEnabled(enabled)
    }

    fun setLockOnAppSwitch(enabled: Boolean) = viewModelScope.launch {
        preferencesRepository.setLockOnAppSwitch(enabled)
    }

    fun setLockSelectedProjectsOnly(enabled: Boolean) = viewModelScope.launch {
        preferencesRepository.setLockSelectedProjectsOnly(enabled)
    }

    fun setHideInRecents(enabled: Boolean) = viewModelScope.launch {
        preferencesRepository.setHideInRecents(enabled)
    }

    // Editor & Live Reload Preference Setters
    fun setEditorTheme(preset: EditorThemePreset) = viewModelScope.launch { preferencesRepository.setEditorTheme(preset) }
    fun setEditorFontSize(sizeSp: Float) = viewModelScope.launch { preferencesRepository.setEditorFontSize(sizeSp) }
    fun setEditorFontFamily(preset: EditorFontPreset) = viewModelScope.launch { preferencesRepository.setEditorFontFamily(preset) }
    fun setEditorTabSize(tabSize: Int) = viewModelScope.launch { preferencesRepository.setEditorTabSize(tabSize) }
    fun setEditorWordWrap(wrap: Boolean) = viewModelScope.launch { preferencesRepository.setEditorWordWrap(wrap) }
    fun setEditorAutoSave(enabled: Boolean) = viewModelScope.launch { preferencesRepository.setEditorAutoSave(enabled) }
    fun setEditorLineNumbers(enabled: Boolean) = viewModelScope.launch { preferencesRepository.setEditorLineNumbers(enabled) }
    fun setEditorLigatures(enabled: Boolean) = viewModelScope.launch { preferencesRepository.setEditorLigatures(enabled) }
    fun setEditorMinimapEnabled(enabled: Boolean) = viewModelScope.launch { preferencesRepository.setEditorMinimapEnabled(enabled) }
    fun setEditorSplitPreviewEnabled(enabled: Boolean) = viewModelScope.launch { preferencesRepository.setEditorSplitPreviewEnabled(enabled) }
    fun setLiveReloadEnabled(enabled: Boolean) = viewModelScope.launch { preferencesRepository.setLiveReloadEnabled(enabled) }

    // Phase 2 Server & Share Online Setters
    fun setServerCorsEnabled(enabled: Boolean) = viewModelScope.launch { preferencesRepository.setServerCorsEnabled(enabled) }
    fun setServerCustom404Html(html: String) = viewModelScope.launch { preferencesRepository.setServerCustom404Html(html) }
    fun setServerAutoStopMinutes(minutes: Int) = viewModelScope.launch { preferencesRepository.setServerAutoStopMinutes(minutes) }
    fun setServerWifiPinEnabled(enabled: Boolean) = viewModelScope.launch { preferencesRepository.setServerWifiPinEnabled(enabled) }
    fun setServerWifiPin(pin: String) = viewModelScope.launch { preferencesRepository.setServerWifiPin(pin) }
    fun setServerRemoteConsole(enabled: Boolean) = viewModelScope.launch { preferencesRepository.setServerRemoteConsole(enabled) }
    fun setShareOnlineProvider(provider: TunnelProvider) = viewModelScope.launch { preferencesRepository.setShareOnlineProvider(provider) }
    fun setShareOnlineAutoOffMinutes(minutes: Int) = viewModelScope.launch { preferencesRepository.setShareOnlineAutoOffMinutes(minutes) }
    fun setShareOnlinePasswordEnabled(enabled: Boolean) = viewModelScope.launch { preferencesRepository.setShareOnlinePasswordEnabled(enabled) }
    fun setShareOnlinePassword(password: String) = viewModelScope.launch { preferencesRepository.setShareOnlinePassword(password) }
    fun setShareOnlineWarningAccepted(accepted: Boolean) = viewModelScope.launch { preferencesRepository.setShareOnlineWarningAccepted(accepted) }

    // ==================== UX PASS 2: DEEP SETTINGS & APPEARANCE ====================

    fun setDynamicColorEnabled(enabled: Boolean) = viewModelScope.launch { preferencesRepository.setDynamicColorEnabled(enabled) }
    fun setCustomPrimaryHex(hex: String) = viewModelScope.launch { preferencesRepository.setCustomPrimaryHex(hex) }
    fun setCustomSecondaryHex(hex: String) = viewModelScope.launch { preferencesRepository.setCustomSecondaryHex(hex) }
    fun setSurfaceTonePreset(tone: SurfaceTonePreset) = viewModelScope.launch { preferencesRepository.setSurfaceTonePreset(tone) }
    fun setContrastLevel(level: ContrastLevel) = viewModelScope.launch { preferencesRepository.setContrastLevel(level) }
    fun setTintedSurfaces(enabled: Boolean) = viewModelScope.launch { preferencesRepository.setTintedSurfaces(enabled) }
    fun setPerSectionAccents(enabled: Boolean) = viewModelScope.launch { preferencesRepository.setPerSectionAccents(enabled) }
    fun setCardCornerRadiusDp(radiusDp: Float) = viewModelScope.launch { preferencesRepository.setCardCornerRadiusDp(radiusDp) }
    fun setCardStyle(style: ClayCardStyle) = viewModelScope.launch { preferencesRepository.setCardStyle(style) }
    fun setButtonShape(shape: ClayButtonShape) = viewModelScope.launch { preferencesRepository.setButtonShape(shape) }
    fun setShadowIntensity(value: Float) = viewModelScope.launch { preferencesRepository.setShadowIntensity(value) }
    fun setShadowSoftness(value: Float) = viewModelScope.launch { preferencesRepository.setShadowSoftness(value) }
    fun setHighlightStrength(value: Float) = viewModelScope.launch { preferencesRepository.setHighlightStrength(value) }
    fun setDensity(density: ClayDensity) = viewModelScope.launch { preferencesRepository.setDensity(density) }
    fun setFontWeightOption(weight: FontWeightOption) = viewModelScope.launch { preferencesRepository.setFontWeightOption(weight) }
    fun setLineSpacingMultiplier(multiplier: Float) = viewModelScope.launch { preferencesRepository.setLineSpacingMultiplier(multiplier) }
    fun setLetterSpacingSp(spacingSp: Float) = viewModelScope.launch { preferencesRepository.setLetterSpacingSp(spacingSp) }
    fun setBackgroundMode(mode: BackgroundMode) = viewModelScope.launch { preferencesRepository.setBackgroundMode(mode) }
    fun setGradientColors(startHex: String, endHex: String) = viewModelScope.launch { preferencesRepository.setGradientColors(startHex, endHex) }
    fun setGradientAngleDeg(angle: Float) = viewModelScope.launch { preferencesRepository.setGradientAngleDeg(angle) }
    fun setBgBlurRadius(blur: Float) = viewModelScope.launch { preferencesRepository.setBgBlurRadius(blur) }
    fun setBgDimAlpha(dim: Float) = viewModelScope.launch { preferencesRepository.setBgDimAlpha(dim) }
    fun setBgParallaxEnabled(enabled: Boolean) = viewModelScope.launch { preferencesRepository.setBgParallaxEnabled(enabled) }
    fun setIconStyleMode(mode: IconStyleMode) = viewModelScope.launch { preferencesRepository.setIconStyleMode(mode) }

    fun applyThemeBundle(bundle: ReadyThemeBundle) = viewModelScope.launch {
        preferencesRepository.applyThemeBundle(bundle)
        _statusBanner.value = "Applied \"${bundle.name}\" theme"
    }

    fun exportThemeConfigJsonString(): String {
        return preferencesRepository.exportThemeConfigJson(preferences.value).toString(2)
    }

    fun importThemeConfigJsonString(raw: String) {
        viewModelScope.launch {
            runCatching {
                val obj = JSONObject(raw.trim())
                preferencesRepository.importThemeConfigJson(obj)
            }.onSuccess {
                _statusBanner.value = "Theme applied from JSON"
            }.onFailure { err ->
                _statusBanner.value = "Invalid theme JSON: ${err.message}"
            }
        }
    }

    fun saveCustomThemePreset(name: String) = viewModelScope.launch {
        preferencesRepository.saveCustomThemePreset(name, preferences.value)
        _statusBanner.value = "Saved theme preset \"$name\""
    }

    fun deleteCustomThemePreset(id: String) = viewModelScope.launch {
        preferencesRepository.deleteCustomThemePreset(id)
    }

    fun exportAllSettingsJsonString(): String {
        return preferencesRepository.exportNonSecretSettingsJson(preferences.value).toString(2)
    }

    fun importAllSettingsJsonString(raw: String) {
        viewModelScope.launch {
            runCatching {
                val obj = JSONObject(raw.trim())
                preferencesRepository.importSettingsFromJson(obj)
            }.onSuccess {
                _statusBanner.value = "Restored settings from JSON"
            }.onFailure { err ->
                _statusBanner.value = "Invalid settings JSON: ${err.message}"
            }
        }
    }

    fun resetSettingsSection(category: SettingsCategory) = viewModelScope.launch {
        preferencesRepository.resetSettingsSection(category)
        _statusBanner.value = "Reset ${category.title} to default"
    }

    fun saveCustomBackgroundImage(context: Context, uri: Uri) {
        viewModelScope.launch {
            val savedPath = withContext(Dispatchers.IO) {
                runCatching {
                    val dir = File(context.filesDir, "wallpapers").apply { if (!exists()) mkdirs() }
                    val target = File(dir, "custom_wallpaper.jpg")
                    context.contentResolver.openInputStream(uri)?.use { input ->
                        target.outputStream().use { out -> input.copyTo(out) }
                    }
                    target.absolutePath
                }.getOrNull()
            }
            if (!savedPath.isNullOrBlank()) {
                preferencesRepository.setCustomBgImagePath(savedPath)
                _statusBanner.value = "Updated background image"
            } else {
                _statusBanner.value = "Failed to load selected image"
            }
        }
    }

    fun clearCustomBackgroundImage() {
        viewModelScope.launch {
            withContext(Dispatchers.IO) {
                val cur = preferences.value.customBgImagePath
                if (cur.isNotBlank()) runCatching { File(cur).delete() }
            }
            preferencesRepository.setCustomBgImagePath("")
            preferencesRepository.setBackgroundMode(BackgroundMode.SOLID)
            _statusBanner.value = "Removed custom wallpaper"
        }
    }

    fun clearAppTempAndWebCache(context: Context) {
        viewModelScope.launch {
            withContext(Dispatchers.IO) {
                runCatching {
                    context.cacheDir.listFiles()?.forEach { it.deleteRecursively() }
                }
            }
            ProjectImageCache.clear()
            runCatching { WebStorage.getInstance().deleteAllData() }
            _projectOriginStorageBytes.value = emptyMap()
            refreshStorageSize()
            _statusBanner.value = "Cleared temp files & image cache"
        }
    }

    fun copyWithAutoClear(context: Context, label: String, text: String) {
        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager ?: return
        clipboard.setPrimaryClip(ClipData.newPlainText(label, text))
        val mins = preferences.value.autoClearClipboardMinutes
        clipboardClearJob?.cancel()
        if (mins > 0) {
            clipboardClearJob = viewModelScope.launch {
                delay(mins * 60_000L)
                runCatching {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                        clipboard.clearPrimaryClip()
                    } else {
                        clipboard.setPrimaryClip(ClipData.newPlainText("", ""))
                    }
                }
            }
            _statusBanner.value = "Copied $label (auto-clears in ${mins}m)"
        } else {
            _statusBanner.value = "Copied $label"
        }
    }

    fun setProjectCardSize(size: ProjectCardSize) = viewModelScope.launch { preferencesRepository.setProjectCardSize(size) }
    fun setShowProjectSize(show: Boolean) = viewModelScope.launch { preferencesRepository.setShowProjectSize(show) }
    fun setShowProjectCategory(show: Boolean) = viewModelScope.launch { preferencesRepository.setShowProjectCategory(show) }
    fun setShowProjectLastOpened(show: Boolean) = viewModelScope.launch { preferencesRepository.setShowProjectLastOpened(show) }
    fun setGroupProjectsByCategory(enabled: Boolean) = viewModelScope.launch { preferencesRepository.setGroupProjectsByCategory(enabled) }
    fun setRememberProjectsScroll(enabled: Boolean) = viewModelScope.launch { preferencesRepository.setRememberProjectsScroll(enabled) }

    fun setDefaultFullScreen(enabled: Boolean) = viewModelScope.launch { preferencesRepository.setDefaultFullScreen(enabled) }
    fun setDefaultOrientation(orientation: ProjectOrientation) = viewModelScope.launch { preferencesRepository.setDefaultOrientation(orientation) }
    fun setDefaultKeepScreenOn(enabled: Boolean) = viewModelScope.launch { preferencesRepository.setDefaultKeepScreenOn(enabled) }
    fun setDefaultExternalLinkPolicy(policy: ExternalLinkPolicy) = viewModelScope.launch { preferencesRepository.setDefaultExternalLinkPolicy(policy) }
    fun setRunnerBackBehavior(behavior: RunnerBackBehavior) = viewModelScope.launch { preferencesRepository.setRunnerBackBehavior(behavior) }
    fun setRunnerConfirmBeforeExit(enabled: Boolean) = viewModelScope.launch { preferencesRepository.setRunnerConfirmBeforeExit(enabled) }
    fun setRunnerLoadingStyle(style: RunnerLoadingStyle) = viewModelScope.launch { preferencesRepository.setRunnerLoadingStyle(style) }

    fun setShowHomeGreeting(show: Boolean) = viewModelScope.launch { preferencesRepository.setShowHomeGreeting(show) }
    fun setHomeItemsLimit(limit: Int) = viewModelScope.launch { preferencesRepository.setHomeItemsLimit(limit) }
    fun setHomeSectionOrder(order: List<HomeSectionId>) = viewModelScope.launch { preferencesRepository.setHomeSectionOrder(order) }
    fun setHiddenHomeSections(hidden: Set<HomeSectionId>) = viewModelScope.launch { preferencesRepository.setHiddenHomeSections(hidden) }
    fun setNavBarStyle(style: NavBarStyle) = viewModelScope.launch { preferencesRepository.setNavBarStyle(style) }
    fun setNavLabelMode(mode: NavLabelMode) = viewModelScope.launch { preferencesRepository.setNavLabelMode(mode) }
    fun setFabVisibility(mode: FabVisibilityMode) = viewModelScope.launch { preferencesRepository.setFabVisibility(mode) }
    fun setFabPosition(pos: FabPositionMode) = viewModelScope.launch { preferencesRepository.setFabPosition(pos) }

    fun setEditorAutoSaveDelayMs(delayMs: Int) = viewModelScope.launch { preferencesRepository.setEditorAutoSaveDelayMs(delayMs) }
    fun setEditorFormatOnSave(enabled: Boolean) = viewModelScope.launch { preferencesRepository.setEditorFormatOnSave(enabled) }
    fun setEditorAutoCloseBrackets(enabled: Boolean) = viewModelScope.launch { preferencesRepository.setEditorAutoCloseBrackets(enabled) }
    fun setEditorShowSymbolBar(enabled: Boolean) = viewModelScope.launch { preferencesRepository.setEditorShowSymbolBar(enabled) }
    fun setEditorCustomSymbols(symbols: String) = viewModelScope.launch { preferencesRepository.setEditorCustomSymbols(symbols) }
    fun setEditorDefaultView(view: EditorDefaultView) = viewModelScope.launch { preferencesRepository.setEditorDefaultView(view) }

    fun setTransitionStyle(style: TransitionStyle) = viewModelScope.launch { preferencesRepository.setTransitionStyle(style) }
    fun setBounceStrength(strength: Float) = viewModelScope.launch { preferencesRepository.setBounceStrength(strength) }
    fun setHapticStrength(strength: Float) = viewModelScope.launch { preferencesRepository.setHapticStrength(strength) }
    fun setHapticOnTabChange(enabled: Boolean) = viewModelScope.launch { preferencesRepository.setHapticOnTabChange(enabled) }

    fun setServerMaxLogs(maxLogs: Int) = viewModelScope.launch { preferencesRepository.setServerMaxLogs(maxLogs) }
    fun setServerShowNotificationActions(show: Boolean) = viewModelScope.launch { preferencesRepository.setServerShowNotificationActions(show) }
    fun setAutoClearClipboardMinutes(minutes: Int) = viewModelScope.launch { preferencesRepository.setAutoClearClipboardMinutes(minutes) }
    fun setBlockScreenshotsInApps(block: Boolean) = viewModelScope.launch { preferencesRepository.setBlockScreenshotsInApps(block) }
    fun setTrashRetentionDays(days: Int) = viewModelScope.launch {
        preferencesRepository.setTrashRetentionDays(days)
        versionHistoryManager.purgeExpiredTrash(days)
        refreshTrashItems()
    }
    fun setAppLanguage(language: AppLanguage) = viewModelScope.launch { preferencesRepository.setAppLanguage(language) }
    fun setDateFormatStyle(style: DateFormatStyle) = viewModelScope.launch { preferencesRepository.setDateFormatStyle(style) }
    fun setStorageUnitMode(mode: StorageUnitMode) = viewModelScope.launch { preferencesRepository.setStorageUnitMode(mode) }
}
