package com.example

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.biometric.BiometricPrompt
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.exclude
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Apps
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.Dns
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.outlined.Apps
import androidx.compose.material.icons.outlined.Code
import androidx.compose.material.icons.outlined.Dns
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FabPosition
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.core.content.IntentCompat
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.data.FabPositionMode
import com.example.data.FabVisibilityMode
import com.example.data.NavBarStyle
import com.example.data.NavLabelMode
import com.example.data.TransitionStyle
import com.example.data.WebProjectEntity
import com.example.engine.SecurityCryptoManager
import com.example.engine.WebViewPoolManager
import com.example.engine.ZipProjectManager
import com.example.ui.components.AtmosphericWallpaperBackground
import com.example.ui.components.ClayCapsuleButton
import com.example.ui.components.clayPress
import com.example.ui.components.clayRaised
import com.example.ui.components.rememberClayPalette
import com.example.ui.theme.LocalWebNestMotion
import com.example.ui.theme.LocalWebNestStrings
import com.example.ui.theme.WebNestStrings
import com.example.ui.editor.EditorHubScreen
import com.example.ui.screens.BackupExportSheet
import com.example.ui.screens.BackupRestorePreviewSheet
import com.example.ui.screens.BackupRestoreSummaryDialog
import com.example.ui.screens.CommandPaletteModal
import com.example.ui.screens.DashboardScreen
import com.example.ui.screens.DuplicateImportDialog
import com.example.ui.screens.ImageOptimizerSheet
import com.example.ui.screens.ImportProgressOverlay
import com.example.ui.screens.LocalServerScreen
import com.example.ui.screens.NewProjectSheet
import com.example.ui.screens.ProjectHealthSheet
import com.example.ui.screens.ProjectInspectorSheet
import com.example.ui.screens.ProjectWorkspaceScreen
import com.example.ui.screens.ProjectWorkspaceTab
import com.example.ui.screens.ProjectsScreen
import com.example.ui.screens.RecycleBinSheet
import com.example.ui.screens.RenameProjectDialog
import com.example.ui.screens.SecurityLockOverlay
import com.example.ui.screens.SettingsAndSecurityScreen
import com.example.ui.screens.VersionHistorySheet
import com.example.ui.screens.WebAppRunnerOverlay
import com.example.ui.theme.WebNestTheme
import com.example.viewmodel.EditorStudioMode
import com.example.viewmodel.WebNestTab
import com.example.viewmodel.WebNestViewModel

class MainActivity : FragmentActivity() {

    private var shortcutProjectIdState by mutableStateOf<String?>(null)
    private var pendingSharedUriState by mutableStateOf<Uri?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        WebNestCrashHandler.install(applicationContext)
        enableEdgeToEdge()
        shortcutProjectIdState = intent?.getStringExtra(EXTRA_SHORTCUT_PROJECT_ID)
        pendingSharedUriState = extractSharedFileUri(intent)

        setContent {
            val viewModel: WebNestViewModel = viewModel()
            val preferences by viewModel.preferences.collectAsStateWithLifecycle()
            val activeRunningProject by viewModel.activeRunningProject.collectAsStateWithLifecycle()

            LaunchedEffect(preferences.hideInRecents, preferences.blockScreenshotsInApps, activeRunningProject) {
                val shouldSecure = preferences.hideInRecents ||
                    (preferences.blockScreenshotsInApps && activeRunningProject != null)
                if (shouldSecure) {
                    window.addFlags(WindowManager.LayoutParams.FLAG_SECURE)
                } else {
                    window.clearFlags(WindowManager.LayoutParams.FLAG_SECURE)
                }
            }

            LaunchedEffect(shortcutProjectIdState) {
                val targetId = shortcutProjectIdState
                if (!targetId.isNullOrBlank()) {
                    viewModel.launchProjectById(targetId)
                    shortcutProjectIdState = null
                }
            }

            LaunchedEffect(pendingSharedUriState) {
                val sharedUri = pendingSharedUriState
                if (sharedUri != null) {
                    viewModel.handleSharedImportUri(this@MainActivity, sharedUri)
                    pendingSharedUriState = null
                }
            }

            WebNestTheme(
                themeMode = preferences.themeMode,
                accentPreset = preferences.accentPreset,
                surfaceStyle = preferences.surfaceStyle,
                typographyPreset = preferences.typographyPreset,
                pureAmoled = preferences.pureAmoled,
                fontScale = preferences.fontScale,
                performanceMode = preferences.performanceMode,
                animationSpeed = preferences.animationSpeed,
                hapticFeedbackEnabled = preferences.hapticFeedbackEnabled,
                dynamicColorEnabled = preferences.dynamicColorEnabled,
                customPrimaryHex = preferences.customPrimaryHex,
                customSecondaryHex = preferences.customSecondaryHex,
                surfaceTonePreset = preferences.surfaceTonePreset,
                contrastLevel = preferences.contrastLevel,
                tintedSurfaces = preferences.tintedSurfaces,
                perSectionAccents = preferences.perSectionAccents,
                cardCornerRadiusDp = preferences.cardCornerRadiusDp,
                cardStyle = preferences.cardStyle,
                buttonShape = preferences.buttonShape,
                shadowIntensity = preferences.shadowIntensity,
                shadowSoftness = preferences.shadowSoftness,
                highlightStrength = preferences.highlightStrength,
                density = preferences.density,
                fontWeightOption = preferences.fontWeightOption,
                lineSpacingMultiplier = preferences.lineSpacingMultiplier,
                letterSpacingSp = preferences.letterSpacingSp,
                iconStyleMode = preferences.iconStyleMode,
                transitionStyle = preferences.transitionStyle,
                bounceStrength = preferences.bounceStrength,
                hapticStrength = preferences.hapticStrength,
                hapticOnTabChange = preferences.hapticOnTabChange,
                appLanguage = preferences.appLanguage,
                dateFormatStyle = preferences.dateFormatStyle,
                storageUnitMode = preferences.storageUnitMode
            ) {
                WebNestRootApp(viewModel = viewModel)
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        shortcutProjectIdState = intent.getStringExtra(EXTRA_SHORTCUT_PROJECT_ID)
        extractSharedFileUri(intent)?.let { pendingSharedUriState = it }
    }

    private fun extractSharedFileUri(intent: Intent?): Uri? {
        if (intent == null) return null
        return when (intent.action) {
            Intent.ACTION_VIEW -> intent.data
            Intent.ACTION_SEND -> {
                IntentCompat.getParcelableExtra(intent, Intent.EXTRA_STREAM, Uri::class.java)
                    ?: intent.clipData?.takeIf { it.itemCount > 0 }?.getItemAt(0)?.uri
            }
            else -> null
        }
    }

    companion object {
        const val EXTRA_SHORTCUT_PROJECT_ID = "extra_shortcut_project_id"
    }
}

private data class NavDestination(
    val tab: WebNestTab,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String
)

private val WebNestDestinations = listOf(
    NavDestination(
        tab = WebNestTab.HOME,
        label = "Home",
        selectedIcon = Icons.Filled.Home,
        unselectedIcon = Icons.Outlined.Home,
        testTag = "nav_tab_home"
    ),
    NavDestination(
        tab = WebNestTab.PROJECTS,
        label = "Projects",
        selectedIcon = Icons.Filled.Apps,
        unselectedIcon = Icons.Outlined.Apps,
        testTag = "nav_tab_projects"
    ),
    NavDestination(
        tab = WebNestTab.EDITOR,
        label = "Editor",
        selectedIcon = Icons.Filled.Code,
        unselectedIcon = Icons.Outlined.Code,
        testTag = "nav_tab_editor"
    ),
    NavDestination(
        tab = WebNestTab.SERVER,
        label = "Server",
        selectedIcon = Icons.Filled.Dns,
        unselectedIcon = Icons.Outlined.Dns,
        testTag = "nav_tab_server"
    ),
    NavDestination(
        tab = WebNestTab.SETTINGS,
        label = "Settings",
        selectedIcon = Icons.Filled.Settings,
        unselectedIcon = Icons.Outlined.Settings,
        testTag = "nav_tab_settings"
    )
)

private fun NavDestination.localizedLabel(strings: WebNestStrings): String = when (tab) {
    WebNestTab.HOME -> strings.navHome
    WebNestTab.PROJECTS -> strings.navProjects
    WebNestTab.EDITOR -> strings.navEditor
    WebNestTab.SERVER -> strings.navServer
    WebNestTab.SETTINGS -> strings.navSettings
}

@Composable
fun WebNestClayBottomBar(
    currentTab: WebNestTab,
    onSelectTab: (WebNestTab) -> Unit,
    navBarStyle: NavBarStyle = NavBarStyle.FLOATING_CLAY,
    navLabelMode: NavLabelMode = NavLabelMode.ALWAYS,
    strings: WebNestStrings = LocalWebNestStrings.current,
    modifier: Modifier = Modifier
) {
    val clay = rememberClayPalette()
    val motion = LocalWebNestMotion.current
    val selectedIndex = remember(currentTab) {
        WebNestDestinations.indexOfFirst { it.tab == currentTab }.coerceAtLeast(0)
    }
    val targetCapsuleColor = when (currentTab) {
        WebNestTab.EDITOR -> MaterialTheme.colorScheme.primary
        WebNestTab.HOME -> clay.periwinkle
        WebNestTab.PROJECTS -> clay.mint
        WebNestTab.SERVER -> clay.sky
        WebNestTab.SETTINGS -> clay.lilac
    }
    val activeCapsuleColor by animateColorAsState(
        targetValue = targetCapsuleColor,
        animationSpec = motion.tweenFast(),
        label = "clay_nav_capsule_color"
    )

    val isFloating = navBarStyle == NavBarStyle.FLOATING_CLAY
    val isCompact = navBarStyle == NavBarStyle.MINIMAL_COMPACT
    val itemHeight = if (isCompact) 42.dp else 50.dp

    val outerModifier = if (isFloating) {
        modifier
            .fillMaxWidth()
            .windowInsetsPadding(WindowInsets.navigationBars)
            .padding(horizontal = 12.dp, vertical = 8.dp)
            .clayRaised(
                surfaceColor = clay.surface,
                highlightColor = clay.highlightShadow,
                shadowColor = clay.dropShadow,
                cornerRadius = 28.dp,
                elevation = 8.dp,
                isDark = clay.isDark,
                flatTonalOnly = motion.shadowsDisabled
            )
    } else {
        modifier
            .fillMaxWidth()
            .clayRaised(
                surfaceColor = clay.surface,
                highlightColor = clay.highlightShadow,
                shadowColor = clay.dropShadow,
                cornerRadius = 0.dp,
                elevation = if (isCompact) 3.dp else 6.dp,
                isDark = clay.isDark,
                flatTonalOnly = motion.shadowsDisabled
            )
    }

    val innerModifier = if (isFloating) {
        Modifier
            .fillMaxWidth()
            .padding(horizontal = 6.dp, vertical = 6.dp)
    } else {
        Modifier
            .fillMaxWidth()
            .windowInsetsPadding(WindowInsets.navigationBars)
            .padding(horizontal = 8.dp, vertical = if (isCompact) 5.dp else 8.dp)
    }

    Box(modifier = outerModifier) {
        BoxWithConstraints(modifier = innerModifier) {
            val count = WebNestDestinations.size
            val gap = 4.dp
            val slotWidth = ((maxWidth - gap * (count - 1)) / count).coerceAtLeast(48.dp)
            val indicatorOffset by animateDpAsState(
                targetValue = (slotWidth + gap) * selectedIndex,
                animationSpec = motion.navDpSpring(),
                label = "clay_nav_indicator_x"
            )

            // Emphasized center Editor resting pill when another tab is active
            if (currentTab != WebNestTab.EDITOR) {
                Box(
                    modifier = Modifier
                        .offset(x = (slotWidth + gap) * 2)
                        .width(slotWidth)
                        .height(itemHeight)
                        .clayRaised(
                            surfaceColor = clay.mint,
                            highlightColor = lerp(clay.mint, Color.White, if (clay.isDark) 0.2f else 0.45f),
                            shadowColor = if (clay.isDark) clay.dropShadow else lerp(clay.mint, clay.dropShadow, 0.5f),
                            cornerRadius = 100.dp,
                            elevation = 3.dp,
                            isDark = clay.isDark,
                            flatTonalOnly = motion.shadowsDisabled
                        )
                )
            }

            // Sliding & color-morphing active raised capsule indicator
            Box(
                modifier = Modifier
                    .offset(x = indicatorOffset)
                    .width(slotWidth)
                    .height(itemHeight)
                    .clayRaised(
                        surfaceColor = activeCapsuleColor,
                        highlightColor = lerp(activeCapsuleColor, Color.White, if (clay.isDark) 0.2f else 0.45f),
                        shadowColor = if (clay.isDark) clay.dropShadow else lerp(activeCapsuleColor, clay.dropShadow, 0.55f),
                        cornerRadius = 100.dp,
                        elevation = if (currentTab == WebNestTab.EDITOR) 6.dp else 4.dp,
                        isDark = clay.isDark,
                        flatTonalOnly = motion.shadowsDisabled
                    )
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(gap),
                verticalAlignment = Alignment.CenterVertically
            ) {
                WebNestDestinations.forEach { dest ->
                    val isCenterEditor = dest.tab == WebNestTab.EDITOR
                    val selected = currentTab == dest.tab
                    val itemLabel = dest.localizedLabel(strings)
                    val showLabel = when (navLabelMode) {
                        NavLabelMode.ALWAYS -> true
                        NavLabelMode.SELECTED_ONLY -> selected
                        NavLabelMode.HIDDEN -> false
                    }
                    val iconScale by animateFloatAsState(
                        targetValue = if (selected) 1.08f else 0.96f,
                        animationSpec = motion.navFloatSpring(),
                        label = "clay_nav_icon_scale"
                    )
                    val iconTint by animateColorAsState(
                        targetValue = when {
                            isCenterEditor && selected -> MaterialTheme.colorScheme.onPrimary
                            isCenterEditor -> clay.textPrimary
                            selected -> MaterialTheme.colorScheme.primary
                            else -> clay.textSecondary
                        },
                        animationSpec = motion.tweenFast(),
                        label = "clay_nav_icon_tint"
                    )
                    val labelColor by animateColorAsState(
                        targetValue = when {
                            isCenterEditor && selected -> MaterialTheme.colorScheme.onPrimary
                            isCenterEditor -> clay.textPrimary
                            selected -> clay.textPrimary
                            else -> clay.textSecondary
                        },
                        animationSpec = motion.tweenFast(),
                        label = "clay_nav_label_color"
                    )

                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .height(itemHeight)
                            .clayPress(
                                clipShape = RoundedCornerShape(100.dp),
                                debounceMs = 150L,
                                withHaptic = motion.hapticOnTabChange,
                                onClick = { onSelectTab(dest.tab) }
                            )
                            .padding(horizontal = 4.dp)
                            .testTag(dest.testTag),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Icon(
                            imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                            contentDescription = itemLabel,
                            tint = iconTint,
                            modifier = Modifier
                                .size(if (isCenterEditor) 21.dp else if (!showLabel) 22.dp else 19.dp)
                                .graphicsLayer {
                                    scaleX = iconScale
                                    scaleY = iconScale
                                }
                        )
                        if (showLabel) {
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = itemLabel,
                                fontSize = 10.sp,
                                fontWeight = if (selected || isCenterEditor) FontWeight.SemiBold else FontWeight.Medium,
                                color = labelColor,
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun WebNestRootApp(viewModel: WebNestViewModel) {
    val context = LocalContext.current
    val preferences by viewModel.preferences.collectAsStateWithLifecycle()
    val serverStatus by viewModel.serverStatus.collectAsStateWithLifecycle()
    val onlineTunnelStatus by viewModel.onlineTunnelStatus.collectAsStateWithLifecycle()
    val requestLogs by viewModel.requestLogs.collectAsStateWithLifecycle()
    val allProjects by viewModel.allProjects.collectAsStateWithLifecycle()
    val filteredProjects by viewModel.filteredProjects.collectAsStateWithLifecycle()
    val currentTab by viewModel.currentTab.collectAsStateWithLifecycle()
    val searchQuery by viewModel.searchQuery.collectAsStateWithLifecycle()
    val selectedCategory by viewModel.selectedCategory.collectAsStateWithLifecycle()
    val onlyFavorites by viewModel.onlyFavorites.collectAsStateWithLifecycle()
    val sortOption by viewModel.sortOption.collectAsStateWithLifecycle()
    val activeRunningProject by viewModel.activeRunningProject.collectAsStateWithLifecycle()
    val activeWorkspaceProject by viewModel.activeWorkspaceProject.collectAsStateWithLifecycle()
    val activeWorkspaceInitialTab by viewModel.activeWorkspaceInitialTab.collectAsStateWithLifecycle()
    val editorStudioMode by viewModel.editorStudioMode.collectAsStateWithLifecycle()
    val playgroundSession by viewModel.playgroundSession.collectAsStateWithLifecycle()
    val projectEditorSession by viewModel.projectEditorSession.collectAsStateWithLifecycle()
    val inspectingProject by viewModel.inspectingProject.collectAsStateWithLifecycle()
    val pendingReplaceProject by viewModel.pendingReplaceProject.collectAsStateWithLifecycle()
    val pendingExportProject by viewModel.pendingExportProject.collectAsStateWithLifecycle()
    val showQuickBuildSheet by viewModel.showQuickBuildSheet.collectAsStateWithLifecycle()
    val unlockTarget by viewModel.unlockTarget.collectAsStateWithLifecycle()
    val isBusy by viewModel.isBusy.collectAsStateWithLifecycle()
    val statusBanner by viewModel.statusBanner.collectAsStateWithLifecycle()
    val totalStorageBytes by viewModel.totalStorageBytes.collectAsStateWithLifecycle()
    val trashItems by viewModel.trashItems.collectAsStateWithLifecycle()
    val showRecycleBinSheet by viewModel.showRecycleBinSheet.collectAsStateWithLifecycle()
    val activeVersionHistoryProject by viewModel.activeVersionHistoryProject.collectAsStateWithLifecycle()
    val versionHistory by viewModel.versionHistory.collectAsStateWithLifecycle()
    val activeHealthCheckProject by viewModel.activeHealthCheckProject.collectAsStateWithLifecycle()
    val healthReport by viewModel.healthReport.collectAsStateWithLifecycle()
    val offlineFixProgress by viewModel.offlineFixProgress.collectAsStateWithLifecycle()
    val projectOriginStorageBytes by viewModel.projectOriginStorageBytes.collectAsStateWithLifecycle()

    // Phase 4 StateFlows & Local Modal States
    val selectedCollection by viewModel.selectedCollection.collectAsStateWithLifecycle()
    val importProgress by viewModel.importProgress.collectAsStateWithLifecycle()
    val pendingDuplicateImport by viewModel.pendingDuplicateImport.collectAsStateWithLifecycle()
    val activeImageOptimizerProject by viewModel.activeImageOptimizerProject.collectAsStateWithLifecycle()
    val projectImages by viewModel.projectImages.collectAsStateWithLifecycle()
    val isOptimizingImages by viewModel.isOptimizingImages.collectAsStateWithLifecycle()
    val lastOptimizeResults by viewModel.lastOptimizeResults.collectAsStateWithLifecycle()
    val pendingBackupPreview by viewModel.pendingBackupPreview.collectAsStateWithLifecycle()
    val backupRestoreSummary by viewModel.backupRestoreSummary.collectAsStateWithLifecycle()

    val motion = LocalWebNestMotion.current
    val strings = LocalWebNestStrings.current
    val tabSlidePx = with(LocalDensity.current) { 24.dp.roundToPx() }
    val tabStateHolder = rememberSaveableStateHolder()
    val totalFilesCount = remember(allProjects) { allProjects.sumOf { it.fileCount } }

    var showCommandPalette by remember { mutableStateOf(false) }
    var renamingProject by remember { mutableStateOf<WebProjectEntity?>(null) }
    var showBackupExportSheet by remember { mutableStateOf(false) }
    var pendingBackupSelection by remember { mutableStateOf<Pair<Set<String>?, Boolean>?>(null) }
    var pendingBulkExportIds by remember { mutableStateOf<Set<String>?>(null) }

    LaunchedEffect(context) {
        withFrameNanos { }
        WebViewPoolManager.warmUpWhenIdle(context)
    }

    val snackbarHostState = remember { SnackbarHostState() }
    val biometricAvailable = remember(context) { SecurityCryptoManager.isBiometricAvailable(context) }

    val launchBiometricPrompt: () -> Unit = remember(context, viewModel) {
        {
            val activity = context as? FragmentActivity
            if (activity != null && SecurityCryptoManager.isBiometricAvailable(context)) {
                val executor = ContextCompat.getMainExecutor(context)
                val prompt = BiometricPrompt(
                    activity,
                    executor,
                    object : BiometricPrompt.AuthenticationCallback() {
                        override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) {
                            super.onAuthenticationSucceeded(result)
                            viewModel.verifyBiometricSuccess()
                        }
                    }
                )
                val info = BiometricPrompt.PromptInfo.Builder()
                    .setTitle("Unlock WebNest")
                    .setSubtitle("Verify your fingerprint or biometric credential")
                    .setNegativeButtonText("Use PIN / Password")
                    .build()
                prompt.authenticate(info)
            }
        }
    }

    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_STOP -> viewModel.onAppBackgrounded()
                Lifecycle.Event.ON_START -> viewModel.onAppResumed()
                else -> {}
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    LaunchedEffect(statusBanner) {
        val msg = statusBanner
        if (!msg.isNullOrBlank()) {
            snackbarHostState.showSnackbar(msg)
            viewModel.dismissStatusBanner()
        }
    }

    // SAF Launcher: Import New ZIP Project
    val importZipLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            viewModel.importZipProject(uri = uri)
        }
    }

    // SAF Launcher: Update/Replace Existing Project from ZIP
    val replaceZipLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        val target = pendingReplaceProject
        if (uri != null && target != null) {
            viewModel.replaceProjectFromZip(target, uri)
        }
    }

    // SAF Launcher: Export a Single Project Back to ZIP
    val exportProjectZipLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/zip")
    ) { uri ->
        val target = pendingExportProject
        if (uri != null && target != null) {
            viewModel.exportProjectToZip(target, uri)
        }
    }

    // SAF Launcher: Bulk Export Selected Projects to ZIP
    val bulkExportZipLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/zip")
    ) { uri ->
        val ids = pendingBulkExportIds
        pendingBulkExportIds = null
        if (uri != null && !ids.isNullOrEmpty()) {
            viewModel.bulkExportProjectsZip(ids, uri)
        }
    }

    // SAF Launcher: Export WebNest Backup (.zip)
    val exportBackupLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/zip")
    ) { uri ->
        val sel = pendingBackupSelection
        pendingBackupSelection = null
        if (uri != null) {
            viewModel.exportBackupWithOptions(
                uri = uri,
                selectedProjectIds = sel?.first,
                includeSettings = sel?.second ?: true
            )
        }
    }

    // SAF Launcher: Inspect & Restore WebNest Backup (.zip)
    val importBackupLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            viewModel.inspectBackupFile(uri)
        }
    }

    // Zero-Permission Photo Picker: Custom App Icon
    val pickCustomIconLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        val proj = inspectingProject
        if (uri != null && proj != null) {
            viewModel.setProjectCustomIconFromUri(proj, uri)
        }
    }

    // Zero-Permission Photo Picker: Custom Cover Banner
    val pickCustomCoverLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        val proj = inspectingProject
        if (uri != null && proj != null) {
            viewModel.setProjectCustomCoverFromUri(proj, uri)
        }
    }

    // Zero-Permission Photo Picker: Custom App Wallpaper
    val pickWallpaperImageLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            viewModel.saveCustomBackgroundImage(context, uri)
        }
    }

    // SAF Launcher: Pick Asset into Active Editor Project
    val importEditorAssetLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            viewModel.importAssetIntoEditorProject(uri)
        }
    }

    // SAF Launcher: Export Playground Single HTML
    val exportPlaygroundHtmlLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("text/html")
    ) { uri ->
        if (uri != null) {
            viewModel.exportPlaygroundSingleHtmlToUri(uri)
        }
    }

    val isEditorFullscreen = currentTab == WebNestTab.EDITOR && (
        (editorStudioMode == EditorStudioMode.PLAYGROUND && playgroundSession.isFullscreenPreview) ||
            (editorStudioMode == EditorStudioMode.PROJECT && projectEditorSession?.isFullscreenPreview == true)
        )
    val isEditorSubMode = currentTab == WebNestTab.EDITOR && editorStudioMode != EditorStudioMode.HOME

    BackHandler(
        enabled = activeRunningProject == null &&
            activeWorkspaceProject == null &&
            (isEditorSubMode || currentTab != WebNestTab.HOME)
    ) {
        when {
            isEditorFullscreen && editorStudioMode == EditorStudioMode.PLAYGROUND ->
                viewModel.setPlaygroundFullscreenPreview(false)
            isEditorFullscreen && editorStudioMode == EditorStudioMode.PROJECT ->
                viewModel.setProjectEditorFullscreenPreview(false)
            currentTab == WebNestTab.EDITOR && editorStudioMode == EditorStudioMode.PLAYGROUND ->
                viewModel.openEditorHome()
            currentTab == WebNestTab.EDITOR && editorStudioMode == EditorStudioMode.PROJECT ->
                viewModel.closeEditorProjectToHome()
            else ->
                viewModel.selectTab(WebNestTab.HOME)
        }
    }

    val triggerImportZip: () -> Unit = {
        importZipLauncher.launch(
            arrayOf("application/zip", "application/x-zip-compressed", "application/octet-stream")
        )
    }

    val triggerExportProjectZip: (com.example.data.WebProjectEntity) -> Unit = { proj ->
        viewModel.setPendingExportProject(proj)
        val slug = ZipProjectManager.resolveUrlSlug(proj)
        exportProjectZipLauncher.launch("$slug.zip")
    }

    val isImeVisible = WindowInsets.ime.getBottom(LocalDensity.current) > 0

    Box(modifier = Modifier.fillMaxSize()) {
        AtmosphericWallpaperBackground(
            preset = preferences.wallpaperPreset,
            backgroundMode = preferences.backgroundMode,
            gradientStartHex = preferences.gradientStartHex,
            gradientEndHex = preferences.gradientEndHex,
            gradientAngleDeg = preferences.gradientAngleDeg,
            customBgImagePath = preferences.customBgImagePath,
            bgBlurRadius = preferences.bgBlurRadius,
            bgDimAlpha = preferences.bgDimAlpha,
            bgParallaxEnabled = preferences.bgParallaxEnabled,
            parallaxOffsetFraction = (currentTab.ordinal - 2) * 0.35f
        )

        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val isExpandedScreen = maxWidth >= 640.dp

            val showFloatingNewButton = preferences.fabVisibility == FabVisibilityMode.ALWAYS_ON_HOME_PROJECTS &&
                (currentTab == WebNestTab.HOME || currentTab == WebNestTab.PROJECTS) &&
                !isImeVisible

            val resolvedFabPosition = when (preferences.fabPosition) {
                FabPositionMode.BOTTOM_LEFT -> FabPosition.Start
                FabPositionMode.BOTTOM_CENTER -> FabPosition.Center
                FabPositionMode.BOTTOM_RIGHT -> FabPosition.End
            }

            val scaffoldInsets = if (isEditorSubMode) {
                WindowInsets.safeDrawing
                    .exclude(WindowInsets.ime)
                    .exclude(WindowInsets.navigationBars)
            } else {
                WindowInsets.safeDrawing
            }

            Scaffold(
                containerColor = Color.Transparent,
                contentWindowInsets = scaffoldInsets,
                snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
                floatingActionButtonPosition = resolvedFabPosition,
                floatingActionButton = {
                    AnimatedVisibility(
                        visible = showFloatingNewButton,
                        enter = scaleIn(initialScale = 0.86f, animationSpec = motion.tweenFast()) + fadeIn(motion.tweenFast()),
                        exit = scaleOut(targetScale = 0.86f, animationSpec = motion.tweenFast()) + fadeOut(motion.tweenFast())
                    ) {
                        ClayCapsuleButton(
                            onClick = { viewModel.setShowQuickBuildSheet(true) },
                            elevation = 7.dp,
                            contentPadding = PaddingValues(horizontal = 18.dp, vertical = 13.dp),
                            modifier = Modifier.testTag("floating_new_button")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Add,
                                contentDescription = null,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = strings.newButtonLabel,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                },
                bottomBar = {
                    if (!isExpandedScreen && !isEditorFullscreen && !isEditorSubMode && !isImeVisible) {
                        WebNestClayBottomBar(
                            currentTab = currentTab,
                            onSelectTab = { viewModel.selectTab(it) },
                            navBarStyle = preferences.navBarStyle,
                            navLabelMode = preferences.navLabelMode,
                            strings = strings
                        )
                    }
                }
            ) { innerPadding ->
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                        .consumeWindowInsets(innerPadding)
                ) {
                    if (isExpandedScreen) {
                        NavigationRail(
                            containerColor = MaterialTheme.colorScheme.surface,
                            modifier = Modifier.fillMaxHeight()
                        ) {
                            WebNestDestinations.forEach { dest ->
                                val selected = currentTab == dest.tab
                                val itemLabel = dest.localizedLabel(strings)
                                NavigationRailItem(
                                    selected = selected,
                                    onClick = { viewModel.selectTab(dest.tab) },
                                    icon = {
                                        Icon(
                                            imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                            contentDescription = itemLabel
                                        )
                                    },
                                    label = { Text(itemLabel) },
                                    modifier = Modifier.testTag(dest.testTag)
                                )
                            }
                        }
                    }

                    AnimatedContent(
                        targetState = currentTab,
                        transitionSpec = {
                            when {
                                !motion.animationsEnabled || preferences.transitionStyle == TransitionStyle.NONE ->
                                    EnterTransition.None togetherWith ExitTransition.None
                                preferences.transitionStyle == TransitionStyle.FADE ->
                                    fadeIn(motion.tweenNormal()) togetherWith fadeOut(motion.tweenFast())
                                preferences.transitionStyle == TransitionStyle.SCALE ->
                                    (scaleIn(initialScale = 0.94f, animationSpec = motion.tweenNormal()) + fadeIn(motion.tweenNormal())) togetherWith
                                        (scaleOut(targetScale = 0.96f, animationSpec = motion.tweenFast()) + fadeOut(motion.tweenFast()))
                                else -> {
                                    val dir = when {
                                        targetState.ordinal > initialState.ordinal -> 1
                                        targetState.ordinal < initialState.ordinal -> -1
                                        else -> 1
                                    }
                                    (slideInHorizontally(motion.tweenNormal()) { dir * tabSlidePx } + fadeIn(motion.tweenNormal())) togetherWith
                                        (slideOutHorizontally(motion.tweenFast()) { -dir * tabSlidePx } + fadeOut(motion.tweenFast()))
                                }
                            }
                        },
                        label = "tab_content_transition",
                        modifier = Modifier.weight(1f)
                    ) { tab ->
                        tabStateHolder.SaveableStateProvider(key = tab.name) {
                            when (tab) {
                            WebNestTab.HOME -> {
                                DashboardScreen(
                                    projects = allProjects,
                                    preferences = preferences,
                                    serverStatus = serverStatus,
                                    totalStorageBytes = totalStorageBytes,
                                    onLaunchProject = { viewModel.requestLaunchProject(it) },
                                    onOpenWorkspace = { viewModel.openProjectWorkspace(it) },
                                    onInspectProject = { viewModel.openProjectInspector(it) },
                                    onToggleFavorite = { viewModel.toggleFavorite(it) },
                                    onCreateShortcut = { viewModel.createHomeScreenShortcut(context, it) },
                                    onExportZip = triggerExportProjectZip,
                                    onDeleteProject = { viewModel.deleteProject(it) },
                                    onImportZipClick = triggerImportZip,
                                    onOpenEditorTab = { viewModel.selectTab(WebNestTab.EDITOR) },
                                    onOpenServerTab = { viewModel.selectTab(WebNestTab.SERVER) },
                                    onLockWorkspaceClick = { viewModel.lockWorkspaceNow() },
                                    onOpenCommandPalette = { showCommandPalette = true },
                                    onTogglePin = { viewModel.togglePinProject(it) },
                                    onDuplicateProject = { viewModel.duplicateProject(it) },
                                    onRenameProject = { renamingProject = it },
                                    onOpenBackupExport = { showBackupExportSheet = true },
                                    onDismissBackupReminder = { viewModel.dismissBackupReminder() }
                                )
                            }

                            WebNestTab.PROJECTS -> {
                                ProjectsScreen(
                                    allProjects = allProjects,
                                    filteredProjects = filteredProjects,
                                    preferences = preferences,
                                    searchQuery = searchQuery,
                                    selectedCategory = selectedCategory,
                                    onlyFavorites = onlyFavorites,
                                    sortOption = sortOption,
                                    totalStorageBytes = totalStorageBytes,
                                    onSearchQueryChange = { viewModel.updateSearchQuery(it) },
                                    onSelectCategory = { viewModel.selectCategory(it) },
                                    onToggleFavoritesOnly = { viewModel.toggleOnlyFavorites() },
                                    onSelectSortOption = { viewModel.setSortOption(it) },
                                    onCycleLayoutMode = { viewModel.setLauncherLayout(it) },
                                    onImportZipClick = triggerImportZip,
                                    onNewProjectClick = { viewModel.setShowQuickBuildSheet(true) },
                                    onOpenWorkspace = { viewModel.openProjectWorkspace(it) },
                                    onLaunchProject = { viewModel.requestLaunchProject(it) },
                                    onInspectProject = { viewModel.openProjectInspector(it) },
                                    onToggleFavorite = { viewModel.toggleFavorite(it) },
                                    onCreateShortcut = { viewModel.createHomeScreenShortcut(context, it) },
                                    onExportZip = triggerExportProjectZip,
                                    onDeleteProject = { viewModel.deleteProject(it) },
                                    trashCount = trashItems.size,
                                    onOpenRecycleBin = { viewModel.setShowRecycleBinSheet(true) },
                                    selectedCollection = selectedCollection,
                                    onSelectCollection = { viewModel.selectCollection(it) },
                                    onOpenCommandPalette = { showCommandPalette = true },
                                    onTogglePin = { viewModel.togglePinProject(it) },
                                    onDuplicateProject = { viewModel.duplicateProject(it) },
                                    onRenameProject = { renamingProject = it },
                                    onMoveCustomOrder = { proj, delta -> viewModel.moveProjectCustomOrder(proj, delta) },
                                    onBulkMoveCategory = { ids, cat -> viewModel.bulkMoveCategory(ids, cat) },
                                    onBulkAddTag = { ids, tag -> viewModel.bulkAddTag(ids, tag) },
                                    onBulkAddCollection = { ids, col -> viewModel.bulkAddCollection(ids, col) },
                                    onBulkExportZip = { ids ->
                                        pendingBulkExportIds = ids
                                        bulkExportZipLauncher.launch("webnest_selected_projects.zip")
                                    },
                                    onBulkDelete = { ids -> viewModel.bulkDeleteProjects(ids) }
                                )
                            }

                            WebNestTab.EDITOR -> {
                                EditorHubScreen(
                                    viewModel = viewModel,
                                    onPickAssetForProject = {
                                        importEditorAssetLauncher.launch(arrayOf("*/*"))
                                    },
                                    onExportPlaygroundHtml = {
                                        exportPlaygroundHtmlLauncher.launch("index.html")
                                    },
                                    onRunFullProjectPreview = { proj ->
                                        viewModel.requestLaunchProject(proj)
                                    }
                                )
                            }

                            WebNestTab.SERVER -> {
                                LocalServerScreen(
                                    projects = allProjects,
                                    preferences = preferences,
                                    serverStatus = serverStatus,
                                    onlineTunnelStatus = onlineTunnelStatus,
                                    requestLogs = requestLogs,
                                    onToggleServer = { viewModel.toggleLocalServer(it) },
                                    onUpdatePort = { viewModel.updateServerPort(it) },
                                    onToggleAllowLan = { viewModel.updateServerAllowLan(it) },
                                    onToggleAutoStart = { viewModel.updateServerAutoStart(it) },
                                    onSetServerAutoStopMinutes = { viewModel.setServerAutoStopMinutes(it) },
                                    onSetCorsEnabled = { viewModel.setServerCorsEnabled(it) },
                                    onSetCustom404Html = { viewModel.setServerCustom404Html(it) },
                                    onSetWifiPinEnabled = { viewModel.setServerWifiPinEnabled(it) },
                                    onSetWifiPin = { viewModel.setServerWifiPin(it) },
                                    onSetLiveReloadEnabled = { viewModel.setLiveReloadEnabled(it) },
                                    onSetRemoteConsoleEnabled = { viewModel.setServerRemoteConsole(it) },
                                    onToggleShareOnline = { viewModel.toggleShareOnline(it) },
                                    onRetryShareOnline = { viewModel.retryShareOnline() },
                                    onAcceptShareOnlineWarning = { viewModel.setShareOnlineWarningAccepted(true) },
                                    onSetShareOnlineProvider = { viewModel.setShareOnlineProvider(it) },
                                    onSetShareOnlineAutoOffMinutes = { viewModel.setShareOnlineAutoOffMinutes(it) },
                                    onSetShareOnlinePasswordEnabled = { viewModel.setShareOnlinePasswordEnabled(it) },
                                    onSetShareOnlinePassword = { viewModel.setShareOnlinePassword(it) },
                                    onUpdateProjectSlug = { proj, slug -> viewModel.updateProjectSlug(proj, slug) },
                                    onClearRequestLogs = { viewModel.clearRequestLogs() },
                                    onEnsureServerAndOpenBrowser = { proj ->
                                        viewModel.ensureServerStartedAndOpenBrowser(context, proj)
                                    },
                                    onNotifyCopied = { viewModel.postMessage(it) }
                                )
                            }

                            WebNestTab.SETTINGS -> {
                                SettingsAndSecurityScreen(
                                    viewModel = viewModel,
                                    preferences = preferences,
                                    serverStatus = serverStatus,
                                    sortOption = sortOption,
                                    projectCount = allProjects.size,
                                    totalFilesCount = totalFilesCount,
                                    totalStorageBytes = totalStorageBytes,
                                    allProjects = allProjects,
                                    trashCount = trashItems.size,
                                    biometricAvailable = biometricAvailable,
                                    onOpenServerScreen = { viewModel.selectTab(WebNestTab.SERVER) },
                                    onExportBackupClick = {
                                        showBackupExportSheet = true
                                    },
                                    onImportBackupClick = {
                                        importBackupLauncher.launch(
                                            arrayOf("application/zip", "application/x-zip-compressed", "application/octet-stream")
                                        )
                                    },
                                    onPickWallpaperImage = {
                                        pickWallpaperImageLauncher.launch(
                                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                        )
                                    }
                                )
                            }
                            }
                        }
                    }
                }
            }
        }

        // Project Workspace Screen (Overview | Files | Preview | Tools)
        var retainedWorkspaceProj by remember { mutableStateOf(activeWorkspaceProject) }
        if (activeWorkspaceProject != null) {
            retainedWorkspaceProj = activeWorkspaceProject
        }
        AnimatedVisibility(
            visible = activeWorkspaceProject != null,
            enter = slideInHorizontally(motion.tweenNormal()) { tabSlidePx } + fadeIn(motion.tweenNormal()),
            exit = slideOutHorizontally(motion.tweenFast()) { tabSlidePx } + fadeOut(motion.tweenFast())
        ) {
            val workspaceProj = activeWorkspaceProject ?: retainedWorkspaceProj
            if (workspaceProj != null) {
                val wsDir = remember(workspaceProj.id) {
                    viewModel.zipManager.getProjectDir(workspaceProj.id)
                }
                val wsFiles = remember(workspaceProj.id, workspaceProj.updatedAt) {
                    viewModel.listFilesForProject(workspaceProj.id)
                }
                val wsCdnLinks = remember(workspaceProj.id, workspaceProj.updatedAt) {
                    viewModel.scanCdnLinksForProject(workspaceProj.id)
                }
                val wsBrokenLinks = remember(workspaceProj.id, workspaceProj.updatedAt) {
                    viewModel.scanBrokenLinksForProject(workspaceProj.id)
                }
                ProjectWorkspaceScreen(
                    project = workspaceProj,
                    projectDir = wsDir,
                    projectFiles = wsFiles,
                    detectedCdnLinks = wsCdnLinks,
                    brokenRelativeLinks = wsBrokenLinks,
                    preferences = preferences,
                    serverStatus = serverStatus,
                    fileManager = viewModel.fileManager,
                    initialTab = activeWorkspaceInitialTab,
                    onBack = { viewModel.closeProjectWorkspace() },
                    onRunFullscreen = { viewModel.requestLaunchProject(workspaceProj) },
                    onOpenEditor = { relPath, lineNum ->
                        viewModel.openCodeEditor(workspaceProj, relPath, lineNum)
                    },
                    onEnsureServerAndOpenBrowser = { proj ->
                        viewModel.ensureServerStartedAndOpenBrowser(context, proj)
                    },
                    onToggleFavorite = { viewModel.toggleFavorite(workspaceProj) },
                    onSaveProjectEntity = { updated -> viewModel.saveProjectCustomizations(updated) },
                    onOpenCustomizeSheet = { viewModel.openProjectInspector(workspaceProj) },
                    onExportZip = { triggerExportProjectZip(workspaceProj) },
                    onReplaceZip = {
                        viewModel.setPendingReplaceProject(workspaceProj)
                        replaceZipLauncher.launch(
                            arrayOf("application/zip", "application/x-zip-compressed", "application/octet-stream")
                        )
                    },
                    onClearProjectData = { viewModel.clearProjectSiteData(workspaceProj) },
                    onAddHomeShortcut = { viewModel.createHomeScreenShortcut(context, workspaceProj) },
                    onDeleteProject = { viewModel.deleteProject(workspaceProj) },
                    onProjectFilesChanged = { viewModel.refreshProjectAfterFileChange(workspaceProj.id) },
                    onToggleLiveReload = { enabled -> viewModel.setLiveReloadEnabled(enabled) },
                    onNotify = { msg -> viewModel.postMessage(msg) },
                    originStorageBytes = projectOriginStorageBytes[workspaceProj.id] ?: 0L,
                    onOpenVersionHistory = { viewModel.openVersionHistory(workspaceProj) },
                    onOpenHealthCheck = { viewModel.openHealthCheck(workspaceProj) },
                    onOpenRecycleBin = { viewModel.setShowRecycleBinSheet(true) },
                    onMoveFileToTrash = { rel -> viewModel.moveProjectFileToTrash(workspaceProj, rel) },
                    onReplaceAllAcrossProject = { q, r -> viewModel.replaceAllInProject(workspaceProj.id, q, r) },
                    onRecordRunError = { entry -> viewModel.recordWebRunError(workspaceProj.id, entry) },
                    onOpenImageOptimizer = { viewModel.openImageOptimizer(workspaceProj) },
                    onDuplicateProject = { viewModel.duplicateProject(workspaceProj) },
                    onTogglePin = { viewModel.togglePinProject(workspaceProj) },
                    onSetCoverBitmap = { bmp -> viewModel.setProjectCoverFromBitmap(workspaceProj, bmp) }
                )
            }
        }

        // Project Details & Customization Bottom Sheet
        val currentInspect = inspectingProject
        if (currentInspect != null) {
            val htmlPages = remember(currentInspect.id, currentInspect.updatedAt) {
                viewModel.listHtmlPagesForProject(currentInspect.id)
            }
            val projectFiles = remember(currentInspect.id, currentInspect.updatedAt) {
                viewModel.listFilesForProject(currentInspect.id)
            }
            val detectedCdnLinks = remember(currentInspect.id, currentInspect.updatedAt) {
                viewModel.scanCdnLinksForProject(currentInspect.id)
            }
            ProjectInspectorSheet(
                project = currentInspect,
                htmlPages = htmlPages,
                projectFiles = projectFiles,
                detectedCdnLinks = detectedCdnLinks,
                iconShape = preferences.iconShape,
                onDismiss = { viewModel.closeProjectInspector() },
                onSave = { updated -> viewModel.saveProjectCustomizations(updated) },
                onPickCustomIcon = {
                    pickCustomIconLauncher.launch(
                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                    )
                },
                onPickCustomCover = {
                    pickCustomCoverLauncher.launch(
                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                    )
                },
                onReplaceFromZip = {
                    viewModel.setPendingReplaceProject(currentInspect)
                    replaceZipLauncher.launch(
                        arrayOf("application/zip", "application/x-zip-compressed", "application/octet-stream")
                    )
                },
                onExportToZip = {
                    triggerExportProjectZip(currentInspect)
                },
                onAddHomeShortcut = {
                    viewModel.createHomeScreenShortcut(context, currentInspect)
                },
                onClearSiteData = {
                    viewModel.clearProjectSiteData(currentInspect)
                },
                onLaunchProject = {
                    viewModel.closeProjectInspector()
                    viewModel.requestLaunchProject(currentInspect)
                },
                onDeleteProject = {
                    viewModel.deleteProject(currentInspect)
                },
                onAutoDetectFavicon = {
                    viewModel.applyAutoFavicon(currentInspect)
                },
                onUseLetterIcon = {
                    viewModel.resetToLetterIcon(currentInspect)
                },
                onDuplicateProject = {
                    viewModel.closeProjectInspector()
                    viewModel.duplicateProject(currentInspect)
                }
            )
        }

        // New Sheet (Playground / Import ZIP / AI Paste / GitHub / Empty Project)
        if (showQuickBuildSheet) {
            NewProjectSheet(
                onDismiss = { viewModel.setShowQuickBuildSheet(false) },
                onNewPlayground = { viewModel.openNewPlayground() },
                onImportZip = triggerImportZip,
                onCreateEmptyProject = { name, category ->
                    viewModel.createEmptyProjectAndOpenEditor(name, category)
                },
                onCreateFromAiBlocks = { name, category, files ->
                    viewModel.createFromAiParsedFiles(name, category, files, openDirectlyInEditor = true)
                },
                onFetchGitHubBranches = { repoUrl ->
                    viewModel.fetchGitHubBranches(repoUrl)
                },
                onImportFromGitHubOrUrl = { url, branch ->
                    viewModel.importFromGitHubOrUrl(url, branch)
                }
            )
        }

        // Offline WebApp Runner Overlay (instant open, skeleton pre-render, deferred launch count write)
        var retainedRunningProject by remember { mutableStateOf(activeRunningProject) }
        if (activeRunningProject != null) {
            retainedRunningProject = activeRunningProject
        }
        AnimatedVisibility(
            visible = activeRunningProject != null,
            enter = fadeIn(motion.tweenFast()) + scaleIn(initialScale = 0.97f, animationSpec = motion.tweenNormal()),
            exit = fadeOut(motion.tweenFast()) + scaleOut(targetScale = 0.97f, animationSpec = motion.tweenFast())
        ) {
            val runningApp = activeRunningProject ?: retainedRunningProject
            if (runningApp != null) {
                val projectDir = remember(runningApp.id) {
                    viewModel.zipManager.getProjectDir(runningApp.id)
                }
                val htmlPages = remember(runningApp.id, runningApp.updatedAt) {
                    viewModel.listHtmlPagesForProject(runningApp.id)
                }
                WebAppRunnerOverlay(
                    project = runningApp,
                    projectDir = projectDir,
                    allHtmlPages = htmlPages,
                    preferences = preferences,
                    onUpdateProjectSettings = { updated -> viewModel.updateRunningProjectSettings(updated) },
                    onFirstRenderReady = { viewModel.markProjectOpenedAsync(runningApp.id) },
                    onRecordRunError = { entry -> viewModel.recordWebRunError(runningApp.id, entry) },
                    onOpenInEditor = if (!runningApp.isTemporary) {
                        { relPath, lineNum -> viewModel.openCodeEditor(runningApp, relPath, lineNum) }
                    } else null,
                    onSaveTemporaryProject = if (runningApp.isTemporary) {
                        { name, category -> viewModel.promoteTemporaryProject(runningApp, name, category) }
                    } else null,
                    onSetCoverBitmap = if (!runningApp.isTemporary) {
                        { bmp -> viewModel.setProjectCoverFromBitmap(runningApp, bmp) }
                    } else null,
                    onNotify = { msg -> viewModel.postMessage(msg) },
                    onExitToLauncher = { viewModel.closeRunningProject() }
                )
            }
        }

        // Phase 3 Overlays: Version History, Health Check & Offline Fixer, Recycle Bin
        val historyProj = activeVersionHistoryProject
        if (historyProj != null) {
            BackHandler { viewModel.closeVersionHistory() }
            VersionHistorySheet(
                project = historyProj,
                versions = versionHistory,
                retentionLimit = preferences.versionHistoryLimit,
                onDismiss = { viewModel.closeVersionHistory() },
                onSaveVersion = { name -> viewModel.saveManualVersion(historyProj, name) },
                onLoadDiff = { versionId -> viewModel.diffVersionAgainstCurrent(historyProj.id, versionId) },
                onRestoreWholeProject = { versionId -> viewModel.restoreWholeProjectVersion(historyProj, versionId) },
                onRestoreSingleFile = { versionId, rel -> viewModel.restoreSingleFileVersion(historyProj, versionId, rel) },
                onDeleteVersion = { versionId -> viewModel.deleteVersion(historyProj.id, versionId) }
            )
        }

        val healthProj = activeHealthCheckProject
        if (healthProj != null) {
            BackHandler { viewModel.closeHealthCheck() }
            ProjectHealthSheet(
                project = healthProj,
                report = healthReport,
                offlineFixProgress = offlineFixProgress,
                onDismiss = { viewModel.closeHealthCheck() },
                onRescan = { viewModel.runHealthCheck(healthProj) },
                onClearRunErrors = { viewModel.clearProjectHealthErrors(healthProj) },
                onRunOfflineFixer = { viewModel.runOfflineFixer(healthProj) },
                onJumpToFileLine = { rel, line ->
                    viewModel.closeHealthCheck()
                    viewModel.openCodeEditor(healthProj, rel, line)
                },
                onNotify = { msg -> viewModel.postMessage(msg) }
            )
        }

        if (showRecycleBinSheet) {
            BackHandler { viewModel.setShowRecycleBinSheet(false) }
            RecycleBinSheet(
                items = trashItems,
                onDismiss = { viewModel.setShowRecycleBinSheet(false) },
                onRestoreItem = { item -> viewModel.restoreTrashItem(item) },
                onDeletePermanently = { item -> viewModel.deleteTrashItemPermanently(item) },
                onEmptyTrash = { viewModel.emptyRecycleBin() }
            )
        }

        // Phase 4 Overlays: Image Optimizer, Command Palette, Backup Export & Restore, Rename, Duplicate Prompt
        val imgOptProj = activeImageOptimizerProject
        if (imgOptProj != null) {
            BackHandler { viewModel.closeImageOptimizer() }
            ImageOptimizerSheet(
                project = imgOptProj,
                images = projectImages,
                isOptimizing = isOptimizingImages,
                lastResults = lastOptimizeResults,
                onDismiss = { viewModel.closeImageOptimizer() },
                onOptimizeOne = { rel, q -> viewModel.optimizeSingleImage(imgOptProj, rel, q) },
                onOptimizeAllLarge = { q -> viewModel.optimizeAllLargeImages(imgOptProj, quality = q) }
            )
        }

        if (showCommandPalette) {
            CommandPaletteModal(
                projects = allProjects,
                preferences = preferences,
                serverStatus = serverStatus,
                fileManager = viewModel.fileManager,
                onDismiss = { showCommandPalette = false },
                onOpenWorkspace = { p -> viewModel.openProjectWorkspace(p) },
                onLaunchProject = { p -> viewModel.requestLaunchProject(p) },
                onOpenFileInEditor = { p, rel ->
                    viewModel.openCodeEditor(p, rel, null)
                },
                onNavigateTab = { tab -> viewModel.selectTab(tab) },
                onTriggerImportZip = triggerImportZip,
                onTriggerNewProject = { viewModel.setShowQuickBuildSheet(true) },
                onOpenEditorTab = { viewModel.selectTab(WebNestTab.EDITOR) },
                onToggleServer = { enable -> viewModel.toggleLocalServer(enable) },
                onOpenRecycleBin = { viewModel.setShowRecycleBinSheet(true) },
                onOpenBackupExport = { showBackupExportSheet = true }
            )
        }

        if (showBackupExportSheet) {
            BackHandler { showBackupExportSheet = false }
            BackupExportSheet(
                projects = allProjects,
                preferences = preferences,
                onDismiss = { showBackupExportSheet = false },
                onProceedCreateDocument = { selectedIds, includeSettings ->
                    showBackupExportSheet = false
                    pendingBackupSelection = selectedIds to includeSettings
                    exportBackupLauncher.launch("webnest_backup.zip")
                }
            )
        }

        val backupPreview = pendingBackupPreview
        if (backupPreview != null) {
            BackHandler { viewModel.dismissBackupPreview() }
            BackupRestorePreviewSheet(
                preview = backupPreview,
                onDismiss = { viewModel.dismissBackupPreview() },
                onConfirmRestore = { mode, restoreSettings ->
                    viewModel.confirmBackupRestore(mode, restoreSettings)
                }
            )
        }

        val restoreSummary = backupRestoreSummary
        if (restoreSummary != null) {
            BackupRestoreSummaryDialog(
                summary = restoreSummary,
                onDismiss = { viewModel.dismissBackupRestoreSummary() }
            )
        }

        val renameTarget = renamingProject
        if (renameTarget != null) {
            RenameProjectDialog(
                project = renameTarget,
                onDismiss = { renamingProject = null },
                onConfirm = { newName ->
                    viewModel.renameProject(renameTarget, newName)
                    renamingProject = null
                }
            )
        }

        val duplicatePending = pendingDuplicateImport
        if (duplicatePending != null) {
            DuplicateImportDialog(
                pending = duplicatePending,
                onResolve = { resolution -> viewModel.resolveDuplicateImport(resolution) }
            )
        }

        // Built-in Security Lock Overlay
        val currentUnlockTarget = unlockTarget
        if (currentUnlockTarget != null) {
            SecurityLockOverlay(
                unlockTarget = currentUnlockTarget,
                lockMethod = preferences.lockMethod,
                onVerifyCredential = { raw -> viewModel.verifyUnlockCredential(raw) },
                onCancelIfOptional = { viewModel.cancelUnlockPrompt() },
                biometricEnabled = preferences.biometricUnlockEnabled && biometricAvailable,
                failedAttempts = preferences.failedLockAttempts,
                lockoutUntilMs = preferences.lockoutUntilMs,
                onRequestBiometricUnlock = launchBiometricPrompt,
                onResetAppLock = { viewModel.resetAppLockCredentials() }
            )
        }

        val activeProgress = importProgress
        if (activeProgress != null) {
            ImportProgressOverlay(state = activeProgress)
        }

        if (isBusy) {
            Surface(
                color = MaterialTheme.colorScheme.background.copy(alpha = 0.68f),
                modifier = Modifier.fillMaxSize()
            ) {
                Box(contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
                }
            }
        }
    }
}
