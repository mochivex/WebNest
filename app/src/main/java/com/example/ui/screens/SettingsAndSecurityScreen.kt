package com.example.ui.screens

import androidx.activity.compose.PredictiveBackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.keyframes
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Backspace
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Apps
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.filled.Dns
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Fingerprint
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Navigation
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material.icons.filled.RestoreFromTrash
import androidx.compose.material.icons.filled.SdStorage
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Upload
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.example.data.AllSettingsSearchEntries
import com.example.data.AnimationSpeed
import com.example.data.AppLanguage
import com.example.data.AutoLockTimeout
import com.example.data.BackupReminderFrequency
import com.example.data.DateFormatStyle
import com.example.data.EditorDefaultView
import com.example.data.EditorFontPreset
import com.example.data.EditorThemePreset
import com.example.data.ExternalLinkPolicy
import com.example.data.FabPositionMode
import com.example.data.FabVisibilityMode
import com.example.data.LauncherLayoutMode
import com.example.data.LockMethod
import com.example.data.NavBarStyle
import com.example.data.NavLabelMode
import com.example.data.PerformanceMode
import com.example.data.ProjectCardSize
import com.example.data.ProjectOrientation
import com.example.data.RunnerBackBehavior
import com.example.data.RunnerLoadingStyle
import com.example.data.ServerAutoStopOption
import com.example.data.SettingsCategory
import com.example.data.SortOption
import com.example.data.StorageUnitMode
import com.example.data.TransitionStyle
import com.example.data.TunnelProvider
import com.example.data.WebNestPreferences
import com.example.data.WebProjectEntity
import com.example.data.parseHiddenHomeSections
import com.example.data.parseHomeSectionOrder
import com.example.engine.LocalServerStatus
import com.example.ui.components.ClayCapsuleButton
import com.example.ui.components.ClayCapsuleChip
import com.example.ui.components.ClayCard
import com.example.ui.components.ClayCircularIconButton
import com.example.ui.components.ClayGroupContainer
import com.example.ui.components.ClayIconBadge
import com.example.ui.components.ClaySunkenTextField
import com.example.ui.components.ClaySwitch
import com.example.ui.components.ClayToggleRow
import com.example.ui.components.clayPress
import com.example.ui.components.formatBytes
import com.example.ui.components.formatShortDate
import com.example.ui.components.rememberClayPalette
import com.example.ui.theme.LocalWebNestMotion
import com.example.ui.theme.LocalWebNestStrings
import com.example.ui.theme.LocalWebNestVisualStyle
import com.example.viewmodel.UnlockTarget
import com.example.viewmodel.WebNestViewModel
import kotlinx.coroutines.delay
import java.util.Locale
import kotlin.coroutines.cancellation.CancellationException
import kotlin.math.roundToInt

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SettingsAndSecurityScreen(
    viewModel: WebNestViewModel,
    preferences: WebNestPreferences,
    serverStatus: LocalServerStatus,
    sortOption: SortOption,
    projectCount: Int,
    totalFilesCount: Int,
    totalStorageBytes: Long,
    allProjects: List<WebProjectEntity> = emptyList(),
    trashCount: Int = 0,
    biometricAvailable: Boolean = false,
    onOpenServerScreen: () -> Unit,
    onExportBackupClick: () -> Unit,
    onImportBackupClick: () -> Unit,
    onPickWallpaperImage: () -> Unit,
    modifier: Modifier = Modifier
) {
    val clay = rememberClayPalette()
    val motion = LocalWebNestMotion.current
    val strings = LocalWebNestStrings.current
    val visualStyle = LocalWebNestVisualStyle.current
    val context = LocalContext.current
    val slideOffsetPx = with(LocalDensity.current) { 24.dp.roundToPx() }

    var activeCategory by remember { mutableStateOf<SettingsCategory?>(null) }
    var activeLegalDoc by remember { mutableStateOf<WebNestLegalDoc?>(null) }
    var searchQuery by remember { mutableStateOf("") }
    var subscreenSwipeProgress by remember { mutableFloatStateOf(0f) }

    var showCredentialSetupDialog by remember { mutableStateOf(false) }
    var showResetLockDialog by remember { mutableStateOf(false) }
    var resetSectionTarget by remember { mutableStateOf<SettingsCategory?>(null) }

    var showSavePresetDialog by remember { mutableStateOf(false) }
    var jsonExportModal by remember { mutableStateOf<Pair<String, String>?>(null) }
    var showThemeImportDialog by remember { mutableStateOf(false) }
    var showAllSettingsImportDialog by remember { mutableStateOf(false) }

    var portInput by remember(preferences.serverPort) { mutableStateOf(preferences.serverPort.toString()) }
    var symbolsInput by remember(preferences.editorCustomSymbols) { mutableStateOf(preferences.editorCustomSymbols) }

    PredictiveBackHandler(enabled = activeLegalDoc != null || activeCategory != null) { progressFlow ->
        try {
            progressFlow.collect { event ->
                subscreenSwipeProgress = event.progress.coerceIn(0f, 1f)
            }
            subscreenSwipeProgress = 0f
            if (activeLegalDoc != null) {
                activeLegalDoc = null
            } else {
                activeCategory = null
            }
        } catch (_: CancellationException) {
            subscreenSwipeProgress = 0f
        }
    }

    val searchResults = remember(searchQuery) {
        val q = searchQuery.trim().lowercase(Locale.US)
        if (q.isBlank()) emptyList()
        else AllSettingsSearchEntries.filter { entry ->
            entry.title.lowercase(Locale.US).contains(q) ||
                entry.titleBn.lowercase(Locale.US).contains(q) ||
                entry.keywords.lowercase(Locale.US).contains(q) ||
                entry.category.title.lowercase(Locale.US).contains(q)
        }
    }

    AnimatedContent(
        targetState = activeCategory,
        transitionSpec = {
            if (targetState != null) {
                (slideInHorizontally(motion.tweenNormal()) { slideOffsetPx } + fadeIn(motion.tweenNormal())) togetherWith
                    (slideOutHorizontally(motion.tweenFast()) { -slideOffsetPx } + fadeOut(motion.tweenFast()))
            } else {
                (slideInHorizontally(motion.tweenNormal()) { -slideOffsetPx } + fadeIn(motion.tweenNormal())) togetherWith
                    (slideOutHorizontally(motion.tweenFast()) { slideOffsetPx } + fadeOut(motion.tweenFast()))
            }
        },
        label = "settings_subscreen",
        modifier = modifier
            .fillMaxSize()
            .testTag("settings_screen")
    ) { category ->
        if (category == null) {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                item(key = "settings_header", contentType = "header") {
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = strings.settingsTitle,
                            style = MaterialTheme.typography.displayLarge,
                            color = clay.textPrimary
                        )
                        Text(
                            text = strings.settingsSubtitle,
                            style = MaterialTheme.typography.bodySmall,
                            color = clay.textSecondary
                        )
                    }
                }

                item(key = "settings_search_bar", contentType = "search") {
                    ClaySunkenTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        placeholder = strings.searchSettingsHint,
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Filled.Search,
                                contentDescription = null,
                                tint = clay.textSecondary,
                                modifier = Modifier.size(18.dp)
                            )
                        },
                        trailingIcon = if (searchQuery.isNotEmpty()) {
                            {
                                IconButton(
                                    onClick = { searchQuery = "" },
                                    modifier = Modifier.size(28.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Close,
                                        contentDescription = "Clear search",
                                        tint = clay.textSecondary,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                        } else null,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("settings_search_input")
                    )
                }

                if (searchQuery.isNotBlank()) {
                    item(key = "settings_search_matches", contentType = "search_results") {
                        if (searchResults.isEmpty()) {
                            ClayGroupContainer {
                                Text(
                                    text = "No matching setting found for \"$searchQuery\"",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = clay.textSecondary
                                )
                            }
                        } else {
                            ClayGroupContainer(contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp)) {
                                searchResults.forEachIndexed { index, match ->
                                    val catTitle = if (preferences.appLanguage == AppLanguage.BN) {
                                        match.category.titleBn
                                    } else {
                                        match.category.title
                                    }
                                    val titleText = if (preferences.appLanguage == AppLanguage.BN) {
                                        match.titleBn
                                    } else {
                                        match.title
                                    }
                                    SettingsCategoryRow(
                                        title = titleText,
                                        description = catTitle,
                                        icon = categoryIcon(match.category),
                                        badgeColor = categoryBadgeColor(match.category, clay, visualStyle.perSectionAccents),
                                        onClick = {
                                            subscreenSwipeProgress = 0f
                                            activeLegalDoc = null
                                            activeCategory = match.category
                                        },
                                        testTag = "settings_search_result_${match.id}"
                                    )
                                    if (index < searchResults.lastIndex) {
                                        HorizontalDivider(color = clay.divider)
                                    }
                                }
                            }
                        }
                    }
                } else {
                    item(key = "settings_categories", contentType = "category_group") {
                        ClayGroupContainer(contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp)) {
                            SettingsCategory.entries.forEachIndexed { index, item ->
                                val titleText = if (preferences.appLanguage == AppLanguage.BN) item.titleBn else item.title
                                SettingsCategoryRow(
                                    title = titleText,
                                    description = item.subtitle,
                                    icon = categoryIcon(item),
                                    badgeColor = categoryBadgeColor(item, clay, visualStyle.perSectionAccents),
                                    onClick = {
                                        subscreenSwipeProgress = 0f
                                        activeLegalDoc = null
                                        activeCategory = item
                                    },
                                    testTag = "settings_row_${item.id}"
                                )
                                if (index < SettingsCategory.entries.lastIndex) {
                                    HorizontalDivider(color = clay.divider)
                                }
                            }
                        }
                    }
                }

                item(key = "settings_bottom_spacer", contentType = "spacer") {
                    Spacer(modifier = Modifier.height(16.dp))
                }
            }
        } else {
            val legalDoc = activeLegalDoc.takeIf { category == SettingsCategory.ABOUT }
            val catTitle = legalDoc?.title ?: if (preferences.appLanguage == AppLanguage.BN) category.titleBn else category.title
            val catSubtitle = legalDoc?.subtitle ?: category.subtitle
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        val p = subscreenSwipeProgress
                        if (p > 0f) {
                            translationX = p * 56.dp.toPx()
                            scaleX = 1f - (p * 0.04f)
                            scaleY = 1f - (p * 0.04f)
                            alpha = 1f - (p * 0.18f)
                        }
                    },
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                item(key = "subscreen_topbar") {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        ClayCircularIconButton(
                            onClick = {
                                if (activeLegalDoc != null) {
                                    activeLegalDoc = null
                                } else {
                                    activeCategory = null
                                }
                            },
                            icon = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = if (legalDoc != null) "Back to About" else "Back to Settings"
                        )
                        Spacer(modifier = Modifier.width(14.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = catTitle,
                                style = MaterialTheme.typography.headlineLarge,
                                color = clay.textPrimary
                            )
                            Text(
                                text = catSubtitle,
                                style = MaterialTheme.typography.bodySmall,
                                color = clay.textSecondary
                            )
                        }
                        if (category != SettingsCategory.ABOUT) {
                            ClayCircularIconButton(
                                onClick = { resetSectionTarget = category },
                                icon = Icons.Filled.RestartAlt,
                                contentDescription = strings.resetSection,
                                containerColor = clay.peach
                            )
                        }
                    }
                }

                when (category) {
                    SettingsCategory.APPEARANCE -> {
                        appearanceSettingsItems(
                            preferences = preferences,
                            viewModel = viewModel,
                            onPickWallpaperImage = onPickWallpaperImage,
                            onOpenSavePresetDialog = { showSavePresetDialog = true },
                            onOpenExportThemeDialog = {
                                jsonExportModal = "Export Theme JSON" to viewModel.exportThemeConfigJsonString()
                            },
                            onOpenImportThemeDialog = { showThemeImportDialog = true }
                        )
                    }

                    SettingsCategory.HOME_LAYOUT -> {
                        item(key = "home_layout_general") {
                            ClayGroupContainer {
                                ClayToggleRow(
                                    title = "Show Home Greeting",
                                    subtitle = "Display header greeting and workspace banner at top of Home",
                                    checked = preferences.showHomeGreeting,
                                    onCheckedChange = { viewModel.setShowHomeGreeting(it) }
                                )
                                HorizontalDivider(color = clay.divider)
                                Spacer(modifier = Modifier.height(12.dp))
                                SliderSettingRow(
                                    label = "Carousel Items Limit",
                                    valueText = "${preferences.homeItemsLimit} items",
                                    value = preferences.homeItemsLimit.toFloat(),
                                    onValueChange = { viewModel.setHomeItemsLimit(it.roundToInt()) },
                                    valueRange = 3f..12f,
                                    steps = 8
                                )
                            }
                        }

                        item(key = "home_section_order") {
                            val order = remember(preferences.homeSectionOrder) {
                                parseHomeSectionOrder(preferences.homeSectionOrder)
                            }
                            val hidden = remember(preferences.hiddenHomeSections) {
                                parseHiddenHomeSections(preferences.hiddenHomeSections)
                            }
                            ClayGroupContainer {
                                SettingsSubHeader(
                                    title = "Home Section Order & Visibility",
                                    subtitle = "Reorder blocks or toggle which sections appear on Home"
                                )
                                Spacer(modifier = Modifier.height(12.dp))
                                order.forEachIndexed { idx, sec ->
                                    val visible = sec !in hidden
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(vertical = 6.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = sec.label,
                                            style = MaterialTheme.typography.titleSmall,
                                            color = if (visible) clay.textPrimary else clay.textSecondary,
                                            modifier = Modifier.weight(1f)
                                        )
                                        IconButton(
                                            onClick = {
                                                if (idx > 0) {
                                                    val mut = order.toMutableList()
                                                    val swapped = mut[idx - 1]
                                                    mut[idx - 1] = mut[idx]
                                                    mut[idx] = swapped
                                                    viewModel.setHomeSectionOrder(mut)
                                                }
                                            },
                                            enabled = idx > 0
                                        ) {
                                            Icon(
                                                imageVector = Icons.Filled.ArrowUpward,
                                                contentDescription = "Move up",
                                                tint = if (idx > 0) clay.textPrimary else clay.divider,
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }
                                        IconButton(
                                            onClick = {
                                                if (idx < order.lastIndex) {
                                                    val mut = order.toMutableList()
                                                    val swapped = mut[idx + 1]
                                                    mut[idx + 1] = mut[idx]
                                                    mut[idx] = swapped
                                                    viewModel.setHomeSectionOrder(mut)
                                                }
                                            },
                                            enabled = idx < order.lastIndex
                                        ) {
                                            Icon(
                                                imageVector = Icons.Filled.ArrowDownward,
                                                contentDescription = "Move down",
                                                tint = if (idx < order.lastIndex) clay.textPrimary else clay.divider,
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }
                                        ClaySwitch(
                                            checked = visible,
                                            onCheckedChange = { show ->
                                                val nextHidden = hidden.toMutableSet()
                                                if (show) nextHidden.remove(sec) else nextHidden.add(sec)
                                                viewModel.setHiddenHomeSections(nextHidden)
                                            }
                                        )
                                    }
                                    if (idx < order.lastIndex) {
                                        HorizontalDivider(color = clay.divider)
                                    }
                                }
                            }
                        }
                    }

                    SettingsCategory.NAVIGATION -> {
                        item(key = "nav_bar_options") {
                            ClayGroupContainer {
                                SettingsSubHeader(
                                    title = "Bottom Navigation Style",
                                    subtitle = "Floating soft clay pill, anchored docked bar or compact height"
                                )
                                Spacer(modifier = Modifier.height(10.dp))
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    NavBarStyle.entries.forEach { style ->
                                        ClayCapsuleChip(
                                            selected = preferences.navBarStyle == style,
                                            onClick = { viewModel.setNavBarStyle(style) },
                                            label = style.label
                                        )
                                    }
                                }

                                Spacer(modifier = Modifier.height(14.dp))
                                HorizontalDivider(color = clay.divider)
                                Spacer(modifier = Modifier.height(14.dp))

                                SettingsSubHeader(
                                    title = "Tab Labels",
                                    subtitle = "Show labels on all tabs, active tab only, or icons only"
                                )
                                Spacer(modifier = Modifier.height(10.dp))
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    NavLabelMode.entries.forEach { mode ->
                                        ClayCapsuleChip(
                                            selected = preferences.navLabelMode == mode,
                                            onClick = { viewModel.setNavLabelMode(mode) },
                                            label = mode.label
                                        )
                                    }
                                }
                            }
                        }

                        item(key = "nav_fab_options") {
                            ClayGroupContainer {
                                SettingsSubHeader(
                                    title = "Floating + New Button",
                                    subtitle = "Visibility & alignment on Home and Projects screens"
                                )
                                Spacer(modifier = Modifier.height(10.dp))
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    FabVisibilityMode.entries.forEach { vis ->
                                        ClayCapsuleChip(
                                            selected = preferences.fabVisibility == vis,
                                            onClick = { viewModel.setFabVisibility(vis) },
                                            label = vis.label
                                        )
                                    }
                                }

                                if (preferences.fabVisibility == FabVisibilityMode.ALWAYS_ON_HOME_PROJECTS) {
                                    Spacer(modifier = Modifier.height(14.dp))
                                    Text(
                                        text = "Horizontal Position",
                                        style = MaterialTheme.typography.titleSmall,
                                        color = clay.textPrimary
                                    )
                                    Spacer(modifier = Modifier.height(8.dp))
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        FabPositionMode.entries.forEach { pos ->
                                            ClayCapsuleChip(
                                                selected = preferences.fabPosition == pos,
                                                onClick = { viewModel.setFabPosition(pos) },
                                                label = pos.label
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    SettingsCategory.PROJECTS_GRID -> {
                        item(key = "projects_layout_card_size") {
                            ClayGroupContainer {
                                SettingsSubHeader(title = "Projects Layout", subtitle = "Default view mode in the Projects tab")
                                Spacer(modifier = Modifier.height(10.dp))
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    LauncherLayoutMode.entries.forEach { mode ->
                                        ClayCapsuleChip(
                                            selected = preferences.launcherLayoutMode == mode,
                                            onClick = { viewModel.setLauncherLayout(mode) },
                                            label = mode.label
                                        )
                                    }
                                }

                                Spacer(modifier = Modifier.height(14.dp))
                                SettingsSubHeader(title = "Grid Columns", subtitle = "Columns when viewing Projects as Grid")
                                Spacer(modifier = Modifier.height(10.dp))
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    listOf(2, 3, 4, 5).forEach { cols ->
                                        ClayCapsuleChip(
                                            selected = preferences.gridColumns == cols,
                                            onClick = { viewModel.setGridColumns(cols) },
                                            label = "$cols Columns"
                                        )
                                    }
                                }

                                Spacer(modifier = Modifier.height(14.dp))
                                HorizontalDivider(color = clay.divider)
                                Spacer(modifier = Modifier.height(14.dp))

                                SettingsSubHeader(title = "Card & Tile Size", subtitle = "Adjust density & padding of project cards")
                                Spacer(modifier = Modifier.height(10.dp))
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    ProjectCardSize.entries.forEach { sz ->
                                        ClayCapsuleChip(
                                            selected = preferences.projectCardSize == sz,
                                            onClick = { viewModel.setProjectCardSize(sz) },
                                            label = sz.label
                                        )
                                    }
                                }

                                Spacer(modifier = Modifier.height(14.dp))
                                HorizontalDivider(color = clay.divider)
                                Spacer(modifier = Modifier.height(14.dp))

                                SettingsSubHeader(title = "Default Sort Order", subtitle = "How projects are ordered by default")
                                Spacer(modifier = Modifier.height(10.dp))
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    SortOption.entries.forEach { option ->
                                        ClayCapsuleChip(
                                            selected = sortOption == option,
                                            onClick = { viewModel.setSortOption(option) },
                                            label = option.label
                                        )
                                    }
                                }
                            }
                        }

                        item(key = "projects_metadata_toggles") {
                            ClayGroupContainer {
                                ClayToggleRow(
                                    title = "Show Icon Badges",
                                    subtitle = "Display favorite star and lock indicators on project icons",
                                    checked = preferences.showAppBadges,
                                    onCheckedChange = { viewModel.setShowAppBadges(it) }
                                )
                                HorizontalDivider(color = clay.divider)
                                ClayToggleRow(
                                    title = "Show Quick Dock Row",
                                    subtitle = "Highlight pinned quick-launch strip where available",
                                    checked = preferences.showQuickDock,
                                    onCheckedChange = { viewModel.setShowQuickDock(it) }
                                )
                                HorizontalDivider(color = clay.divider)
                                ClayToggleRow(
                                    title = "Show Storage Size on Cards",
                                    subtitle = "Display disk footprint under project titles",
                                    checked = preferences.showProjectSize,
                                    onCheckedChange = { viewModel.setShowProjectSize(it) }
                                )
                                HorizontalDivider(color = clay.divider)
                                ClayToggleRow(
                                    title = "Show Category Pill",
                                    subtitle = "Display project category label in card & list views",
                                    checked = preferences.showProjectCategory,
                                    onCheckedChange = { viewModel.setShowProjectCategory(it) }
                                )
                                HorizontalDivider(color = clay.divider)
                                ClayToggleRow(
                                    title = "Show Last Opened Time",
                                    subtitle = "Show last launch timestamp in detailed project rows",
                                    checked = preferences.showProjectLastOpened,
                                    onCheckedChange = { viewModel.setShowProjectLastOpened(it) }
                                )
                                HorizontalDivider(color = clay.divider)
                                ClayToggleRow(
                                    title = "Group by Category",
                                    subtitle = "Add category headers when viewing Cards or List layout",
                                    checked = preferences.groupProjectsByCategory,
                                    onCheckedChange = { viewModel.setGroupProjectsByCategory(it) }
                                )
                                HorizontalDivider(color = clay.divider)
                                ClayToggleRow(
                                    title = "Remember Scroll Position",
                                    subtitle = "Preserve scroll offset in Projects when switching tabs",
                                    checked = preferences.rememberProjectsScroll,
                                    onCheckedChange = { viewModel.setRememberProjectsScroll(it) }
                                )
                            }
                        }
                    }

                    SettingsCategory.EDITOR -> {
                        item(key = "editor_theme_font") {
                            ClayGroupContainer {
                                SettingsSubHeader(title = "Syntax Theme", subtitle = "Code highlighting theme for Sora Editor")
                                Spacer(modifier = Modifier.height(10.dp))
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    EditorThemePreset.entries.forEach { t ->
                                        ClayCapsuleChip(
                                            selected = preferences.editorTheme == t,
                                            onClick = { viewModel.setEditorTheme(t) },
                                            label = t.label
                                        )
                                    }
                                }

                                Spacer(modifier = Modifier.height(14.dp))
                                HorizontalDivider(color = clay.divider)
                                Spacer(modifier = Modifier.height(14.dp))

                                SettingsSubHeader(title = "Editor Font Family", subtitle = "Monospace, geometric or Bangla-friendly face")
                                Spacer(modifier = Modifier.height(10.dp))
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    EditorFontPreset.entries.forEach { f ->
                                        ClayCapsuleChip(
                                            selected = preferences.editorFontFamily == f,
                                            onClick = { viewModel.setEditorFontFamily(f) },
                                            label = f.label
                                        )
                                    }
                                }

                                Spacer(modifier = Modifier.height(12.dp))
                                SliderSettingRow(
                                    label = "Editor Font Size",
                                    valueText = "${preferences.editorFontSizeSp.roundToInt()} sp",
                                    value = preferences.editorFontSizeSp,
                                    onValueChange = { viewModel.setEditorFontSize(it) },
                                    valueRange = 10f..26f,
                                    steps = 15
                                )

                                Spacer(modifier = Modifier.height(8.dp))
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text("Tab Width", style = MaterialTheme.typography.titleSmall, color = clay.textPrimary)
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        listOf(2, 4).forEach { w ->
                                            ClayCapsuleChip(
                                                selected = preferences.editorTabSize == w,
                                                onClick = { viewModel.setEditorTabSize(w) },
                                                label = "$w Spaces"
                                            )
                                        }
                                    }
                                }

                                Spacer(modifier = Modifier.height(12.dp))
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text("Default Open Pane", style = MaterialTheme.typography.titleSmall, color = clay.textPrimary)
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        EditorDefaultView.entries.forEach { v ->
                                            ClayCapsuleChip(
                                                selected = preferences.editorDefaultView == v,
                                                onClick = { viewModel.setEditorDefaultView(v) },
                                                label = v.label
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        item(key = "editor_behavior_controls") {
                            ClayGroupContainer {
                                ClayToggleRow(
                                    title = "Auto-Save Project Edits",
                                    subtitle = "Persist edits to disk automatically after typing pauses",
                                    checked = preferences.editorAutoSave,
                                    onCheckedChange = { viewModel.setEditorAutoSave(it) }
                                )
                                if (preferences.editorAutoSave) {
                                    SliderSettingRow(
                                        label = "Auto-Save Delay",
                                        valueText = "${preferences.editorAutoSaveDelayMs} ms",
                                        value = preferences.editorAutoSaveDelayMs.toFloat(),
                                        onValueChange = { viewModel.setEditorAutoSaveDelayMs(((it / 250f).roundToInt() * 250).coerceIn(500, 5000)) },
                                        valueRange = 500f..5000f,
                                        steps = 17
                                    )
                                }
                                HorizontalDivider(color = clay.divider)
                                ClayToggleRow(
                                    title = "Format Code on Save",
                                    subtitle = "Auto-indent HTML, CSS and JS when saving tabs",
                                    checked = preferences.editorFormatOnSave,
                                    onCheckedChange = { viewModel.setEditorFormatOnSave(it) }
                                )
                                HorizontalDivider(color = clay.divider)
                                ClayToggleRow(
                                    title = "Auto-Close Brackets & Quotes",
                                    subtitle = "Automatically pair (), {}, [], \"\" and '' while typing",
                                    checked = preferences.editorAutoCloseBrackets,
                                    onCheckedChange = { viewModel.setEditorAutoCloseBrackets(it) }
                                )
                                HorizontalDivider(color = clay.divider)
                                ClayToggleRow(
                                    title = "Show Symbol Quick-Bar",
                                    subtitle = "Show extra programming symbol bar above keyboard",
                                    checked = preferences.editorShowSymbolBar,
                                    onCheckedChange = { viewModel.setEditorShowSymbolBar(it) }
                                )
                                if (preferences.editorShowSymbolBar) {
                                    Spacer(modifier = Modifier.height(6.dp))
                                    Text(
                                        text = "Custom Symbol Keys (space-separated)",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = clay.textPrimary
                                    )
                                    Spacer(modifier = Modifier.height(6.dp))
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        ClaySunkenTextField(
                                            value = symbolsInput,
                                            onValueChange = {
                                                symbolsInput = it
                                                viewModel.setEditorCustomSymbols(it)
                                            },
                                            placeholder = "< > / = \" ' { } ( ) [ ] ; : #",
                                            cornerRadius = 16.dp,
                                            modifier = Modifier.weight(1f)
                                        )
                                        TextButton(
                                            onClick = {
                                                val def = "< > / = \" ' { } ( ) [ ] ; : # . , ! & |"
                                                symbolsInput = def
                                                viewModel.setEditorCustomSymbols(def)
                                            }
                                        ) {
                                            Text("Default", color = MaterialTheme.colorScheme.primary)
                                        }
                                    }
                                    Spacer(modifier = Modifier.height(8.dp))
                                }
                                HorizontalDivider(color = clay.divider)
                                ClayToggleRow(
                                    title = "Word Wrap",
                                    subtitle = "Wrap long code lines instead of horizontal scrolling",
                                    checked = preferences.editorWordWrap,
                                    onCheckedChange = { viewModel.setEditorWordWrap(it) }
                                )
                                HorizontalDivider(color = clay.divider)
                                ClayToggleRow(
                                    title = "Line Numbers",
                                    subtitle = "Display line numbers gutter on the left",
                                    checked = preferences.editorLineNumbers,
                                    onCheckedChange = { viewModel.setEditorLineNumbers(it) }
                                )
                                HorizontalDivider(color = clay.divider)
                                ClayToggleRow(
                                    title = "Code Minimap",
                                    subtitle = "Show compact code structure overview",
                                    checked = preferences.editorMinimapEnabled,
                                    onCheckedChange = { viewModel.setEditorMinimapEnabled(it) }
                                )
                                HorizontalDivider(color = clay.divider)
                                ClayToggleRow(
                                    title = "Split Live Preview",
                                    subtitle = "Show editor and live WebView side-by-side when toggled",
                                    checked = preferences.editorSplitPreviewEnabled,
                                    onCheckedChange = { viewModel.setEditorSplitPreviewEnabled(it) }
                                )
                                HorizontalDivider(color = clay.divider)
                                ClayToggleRow(
                                    title = "Font Ligatures",
                                    subtitle = "Combine operator glyphs like => and !== in monospace font",
                                    checked = preferences.editorLigatures,
                                    onCheckedChange = { viewModel.setEditorLigatures(it) }
                                )
                                HorizontalDivider(color = clay.divider)
                                ClayToggleRow(
                                    title = "Live Reload on Save",
                                    subtitle = "Automatically refresh preview when project files change",
                                    checked = preferences.liveReloadEnabled,
                                    onCheckedChange = { viewModel.setLiveReloadEnabled(it) }
                                )
                            }
                        }
                    }

                    SettingsCategory.WEB_RUNNER -> {
                        item(key = "runner_runtime_flags") {
                            ClayGroupContainer {
                                ClayToggleRow(
                                    title = "Strict Offline Sandbox",
                                    subtitle = "Block external HTTP/HTTPS requests while running projects",
                                    checked = preferences.strictOfflineSandbox,
                                    onCheckedChange = { viewModel.setStrictOfflineSandbox(it) }
                                )
                                HorizontalDivider(color = clay.divider)
                                ClayToggleRow(
                                    title = "Enable JavaScript by Default",
                                    subtitle = "Default JS setting applied to newly created/imported apps",
                                    checked = preferences.defaultEnableJs,
                                    onCheckedChange = { viewModel.setDefaultEnableJs(it) }
                                )
                                HorizontalDivider(color = clay.divider)
                                ClayToggleRow(
                                    title = "Enable LocalStorage by Default",
                                    subtitle = "Default DOM Storage persistence for new projects",
                                    checked = preferences.defaultEnableDomStorage,
                                    onCheckedChange = { viewModel.setDefaultEnableDomStorage(it) }
                                )
                                HorizontalDivider(color = clay.divider)
                                ClayToggleRow(
                                    title = "In-App Floating HUD Pill",
                                    subtitle = "Show draggable menu pill inside running web apps",
                                    checked = preferences.showFloatingHudInApps,
                                    onCheckedChange = { viewModel.setShowFloatingHud(it) }
                                )
                            }
                        }

                        item(key = "runner_new_project_defaults") {
                            ClayGroupContainer {
                                SettingsSubHeader(
                                    title = "New Project Defaults & Navigation",
                                    subtitle = "Applied to new apps plus global back-button and loader UX"
                                )
                                Spacer(modifier = Modifier.height(6.dp))
                                ClayToggleRow(
                                    title = "Default Fullscreen Mode",
                                    subtitle = "Start newly imported/created apps in immersive fullscreen",
                                    checked = preferences.defaultFullScreen,
                                    onCheckedChange = { viewModel.setDefaultFullScreen(it) }
                                )
                                HorizontalDivider(color = clay.divider)
                                ClayToggleRow(
                                    title = "Keep Screen On by Default",
                                    subtitle = "Prevent screen sleep while new projects are running",
                                    checked = preferences.defaultKeepScreenOn,
                                    onCheckedChange = { viewModel.setDefaultKeepScreenOn(it) }
                                )
                                HorizontalDivider(color = clay.divider)
                                Spacer(modifier = Modifier.height(12.dp))

                                Text("Default Orientation", style = MaterialTheme.typography.titleSmall, color = clay.textPrimary)
                                Spacer(modifier = Modifier.height(8.dp))
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    ProjectOrientation.entries.forEach { ori ->
                                        ClayCapsuleChip(
                                            selected = preferences.defaultOrientation == ori,
                                            onClick = { viewModel.setDefaultOrientation(ori) },
                                            label = ori.label
                                        )
                                    }
                                }

                                Spacer(modifier = Modifier.height(12.dp))
                                Text("Default External Link Policy", style = MaterialTheme.typography.titleSmall, color = clay.textPrimary)
                                Spacer(modifier = Modifier.height(8.dp))
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    ExternalLinkPolicy.entries.forEach { pol ->
                                        ClayCapsuleChip(
                                            selected = preferences.defaultExternalLinkPolicy == pol,
                                            onClick = { viewModel.setDefaultExternalLinkPolicy(pol) },
                                            label = pol.label
                                        )
                                    }
                                }

                                Spacer(modifier = Modifier.height(14.dp))
                                HorizontalDivider(color = clay.divider)
                                Spacer(modifier = Modifier.height(12.dp))

                                Text("System Back Button Behavior", style = MaterialTheme.typography.titleSmall, color = clay.textPrimary)
                                Spacer(modifier = Modifier.height(8.dp))
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    RunnerBackBehavior.entries.forEach { b ->
                                        ClayCapsuleChip(
                                            selected = preferences.runnerBackBehavior == b,
                                            onClick = { viewModel.setRunnerBackBehavior(b) },
                                            label = b.label
                                        )
                                    }
                                }

                                Spacer(modifier = Modifier.height(10.dp))
                                ClayToggleRow(
                                    title = "Confirm Before Exiting Web App",
                                    subtitle = "Ask confirmation before closing the active running app",
                                    checked = preferences.runnerConfirmBeforeExit,
                                    onCheckedChange = { viewModel.setRunnerConfirmBeforeExit(it) }
                                )

                                HorizontalDivider(color = clay.divider)
                                Spacer(modifier = Modifier.height(12.dp))
                                Text("Loading Indicator Style", style = MaterialTheme.typography.titleSmall, color = clay.textPrimary)
                                Spacer(modifier = Modifier.height(8.dp))
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    RunnerLoadingStyle.entries.forEach { style ->
                                        ClayCapsuleChip(
                                            selected = preferences.runnerLoadingStyle == style,
                                            onClick = { viewModel.setRunnerLoadingStyle(style) },
                                            label = style.label
                                        )
                                    }
                                }
                            }
                        }
                    }

                    SettingsCategory.PERFORMANCE -> {
                        item(key = "perf_mode_group", contentType = "settings_group") {
                            ClayGroupContainer {
                                SettingsSubHeader(
                                    title = "Performance Mode",
                                    subtitle = preferences.performanceMode.description
                                )
                                Spacer(modifier = Modifier.height(10.dp))
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    PerformanceMode.entries.forEach { mode ->
                                        ClayCapsuleChip(
                                            selected = preferences.performanceMode == mode,
                                            onClick = { viewModel.setPerformanceMode(mode) },
                                            label = mode.label,
                                            modifier = Modifier.testTag("perf_mode_${mode.name.lowercase()}")
                                        )
                                    }
                                }

                                Spacer(modifier = Modifier.height(14.dp))
                                HorizontalDivider(color = clay.divider)
                                Spacer(modifier = Modifier.height(14.dp))

                                SettingsSubHeader(
                                    title = "Animation Speed",
                                    subtitle = if (motion.systemAnimatorScale <= 0f) {
                                        "System 'Remove animations' is active and overrides speed"
                                    } else {
                                        "Screen transitions, card bounce and micro-motion (${preferences.animationSpeed.label})"
                                    }
                                )
                                Spacer(modifier = Modifier.height(10.dp))
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    AnimationSpeed.entries.forEach { speed ->
                                        ClayCapsuleChip(
                                            selected = preferences.animationSpeed == speed,
                                            onClick = { viewModel.setAnimationSpeed(speed) },
                                            label = speed.label,
                                            modifier = Modifier.testTag("anim_speed_${speed.name.lowercase()}")
                                        )
                                    }
                                }

                                Spacer(modifier = Modifier.height(14.dp))
                                HorizontalDivider(color = clay.divider)
                                Spacer(modifier = Modifier.height(14.dp))

                                SettingsSubHeader(
                                    title = "Tab Transition Style",
                                    subtitle = "Motion curve when switching top-level tabs"
                                )
                                Spacer(modifier = Modifier.height(10.dp))
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    TransitionStyle.entries.forEach { tStyle ->
                                        ClayCapsuleChip(
                                            selected = preferences.transitionStyle == tStyle,
                                            onClick = { viewModel.setTransitionStyle(tStyle) },
                                            label = tStyle.label
                                        )
                                    }
                                }

                                Spacer(modifier = Modifier.height(12.dp))
                                SliderSettingRow(
                                    label = "Spring Bounce Strength",
                                    valueText = "${(preferences.bounceStrength * 100).roundToInt()}%",
                                    value = preferences.bounceStrength,
                                    onValueChange = { viewModel.setBounceStrength(it) },
                                    valueRange = 0f..1.5f
                                )

                                HorizontalDivider(color = clay.divider)
                                Spacer(modifier = Modifier.height(6.dp))

                                ClayToggleRow(
                                    title = "Haptic Press Feedback",
                                    subtitle = "Subtle tactile tick on buttons, tabs and switches",
                                    checked = preferences.hapticFeedbackEnabled,
                                    onCheckedChange = { viewModel.setHapticFeedbackEnabled(it) },
                                    modifier = Modifier.testTag("haptic_feedback_toggle")
                                )

                                if (preferences.hapticFeedbackEnabled) {
                                    SliderSettingRow(
                                        label = "Haptic Intensity",
                                        valueText = "${(preferences.hapticStrength * 100).roundToInt()}%",
                                        value = preferences.hapticStrength,
                                        onValueChange = { viewModel.setHapticStrength(it) },
                                        valueRange = 0.25f..1.5f
                                    )
                                    HorizontalDivider(color = clay.divider)
                                    ClayToggleRow(
                                        title = "Haptic on Tab Switch",
                                        subtitle = "Trigger feedback when tapping bottom navigation tabs",
                                        checked = preferences.hapticOnTabChange,
                                        onCheckedChange = { viewModel.setHapticOnTabChange(it) }
                                    )
                                }
                            }
                        }
                    }

                    SettingsCategory.SERVER_SHARE -> {
                        item(key = "server_share_config") {
                            ClayGroupContainer {
                                ClayToggleRow(
                                    title = if (serverStatus.isRunning) {
                                        "Server Running (localhost:${serverStatus.port})"
                                    } else {
                                        "Embedded HTTP Server"
                                    },
                                    subtitle = "Serve projects over local HTTP for external browser testing",
                                    checked = serverStatus.isRunning,
                                    onCheckedChange = { viewModel.toggleLocalServer(it) }
                                )

                                HorizontalDivider(color = clay.divider)
                                Spacer(modifier = Modifier.height(10.dp))

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
                                        Text("Server Port", style = MaterialTheme.typography.titleSmall, color = clay.textPrimary)
                                        Text(
                                            "Default 8080 (auto-picks free port if busy)",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = clay.textSecondary
                                        )
                                    }

                                    ClaySunkenTextField(
                                        value = portInput,
                                        onValueChange = { raw ->
                                            val clean = raw.filter { it.isDigit() }.take(5)
                                            portInput = clean
                                            val parsed = clean.toIntOrNull()
                                            if (parsed != null && parsed in 1024..65535) {
                                                viewModel.updateServerPort(parsed)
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

                                ClayToggleRow(
                                    title = "Auto-Start on Launch",
                                    subtitle = "Start local HTTP server automatically when WebNest opens",
                                    checked = preferences.serverAutoStart,
                                    onCheckedChange = { viewModel.updateServerAutoStart(it) }
                                )
                                HorizontalDivider(color = clay.divider)
                                ClayToggleRow(
                                    title = "Allow Other Devices on Wi-Fi",
                                    subtitle = "Expose LAN address and QR code",
                                    checked = preferences.serverAllowLan,
                                    onCheckedChange = { viewModel.updateServerAllowLan(it) }
                                )
                                HorizontalDivider(color = clay.divider)
                                ClayToggleRow(
                                    title = "CORS Headers",
                                    subtitle = "Add Access-Control-Allow-Origin: * for API & ES module tests",
                                    checked = preferences.serverCorsEnabled,
                                    onCheckedChange = { viewModel.setServerCorsEnabled(it) }
                                )
                                HorizontalDivider(color = clay.divider)
                                ClayToggleRow(
                                    title = "Show Stop/Copy Actions in Notification",
                                    subtitle = "Display quick Copy URL and Stop controls in server notification",
                                    checked = preferences.serverShowNotificationActions,
                                    onCheckedChange = { viewModel.setServerShowNotificationActions(it) }
                                )

                                HorizontalDivider(color = clay.divider)
                                Spacer(modifier = Modifier.height(10.dp))
                                SliderSettingRow(
                                    label = "Request Log Retention",
                                    valueText = "${preferences.serverMaxLogs} entries",
                                    value = preferences.serverMaxLogs.toFloat(),
                                    onValueChange = { viewModel.setServerMaxLogs(((it / 50f).roundToInt() * 50).coerceIn(50, 2000)) },
                                    valueRange = 50f..2000f
                                )

                                HorizontalDivider(color = clay.divider)
                                Spacer(modifier = Modifier.height(12.dp))
                                Text("Share Online Tunnel Provider", style = MaterialTheme.typography.titleSmall, color = clay.textPrimary)
                                Spacer(modifier = Modifier.height(8.dp))
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    TunnelProvider.entries.forEach { p ->
                                        ClayCapsuleChip(
                                            selected = preferences.shareOnlineProvider == p,
                                            onClick = { viewModel.setShareOnlineProvider(p) },
                                            label = p.label
                                        )
                                    }
                                }

                                Spacer(modifier = Modifier.height(12.dp))
                                Text("Auto-Stop Timer", style = MaterialTheme.typography.titleSmall, color = clay.textPrimary)
                                Spacer(modifier = Modifier.height(8.dp))
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    ServerAutoStopOption.entries.forEach { opt ->
                                        ClayCapsuleChip(
                                            selected = preferences.serverAutoStopMinutes == opt.minutes,
                                            onClick = { viewModel.setServerAutoStopMinutes(opt.minutes) },
                                            label = opt.label
                                        )
                                    }
                                }

                                Spacer(modifier = Modifier.height(14.dp))
                                ClayCapsuleButton(
                                    onClick = onOpenServerScreen,
                                    containerColor = clay.sky,
                                    contentColor = clay.textPrimary,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text("Open Server Tab & Links", style = MaterialTheme.typography.labelLarge)
                                }
                            }
                        }
                    }

                    SettingsCategory.SECURITY_PRIVACY -> {
                        item(key = "security_privacy_main") {
                            ClayGroupContainer {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
                                        Text(
                                            text = "App Lock (${preferences.lockMethod.label})",
                                            style = MaterialTheme.typography.titleMedium,
                                            color = clay.textPrimary
                                        )
                                        Spacer(modifier = Modifier.height(2.dp))
                                        Text(
                                            text = if (preferences.appLockEnabled) {
                                                "Active for workspace and locked apps"
                                            } else {
                                                "Require PIN or password to open WebNest or protected apps"
                                            },
                                            style = MaterialTheme.typography.bodySmall,
                                            color = clay.textSecondary
                                        )
                                    }

                                    if (preferences.appLockEnabled) {
                                        ClayCapsuleButton(
                                            onClick = { viewModel.disableAppLock() },
                                            containerColor = clay.peach,
                                            contentColor = clay.textPrimary,
                                            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp)
                                        ) {
                                            Text("Disable", style = MaterialTheme.typography.labelLarge)
                                        }
                                    } else {
                                        ClayCapsuleButton(
                                            onClick = { showCredentialSetupDialog = true },
                                            contentPadding = PaddingValues(horizontal = 18.dp, vertical = 10.dp),
                                            modifier = Modifier.testTag("setup_app_lock_button")
                                        ) {
                                            Text("Enable", style = MaterialTheme.typography.labelLarge)
                                        }
                                    }
                                }

                                Spacer(modifier = Modifier.height(14.dp))
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    ClayCapsuleButton(
                                        onClick = { showCredentialSetupDialog = true },
                                        containerColor = clay.periwinkle,
                                        contentColor = clay.textPrimary,
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Text(
                                            text = if (preferences.appLockEnabled) "Change PIN" else "Set Credentials",
                                            style = MaterialTheme.typography.labelMedium
                                        )
                                    }
                                    ClayCapsuleButton(
                                        onClick = { viewModel.lockWorkspaceNow() },
                                        containerColor = clay.lilac,
                                        contentColor = clay.textPrimary,
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Text("Lock Now", style = MaterialTheme.typography.labelMedium)
                                    }
                                }

                                Spacer(modifier = Modifier.height(16.dp))
                                HorizontalDivider(color = clay.divider)
                                Spacer(modifier = Modifier.height(14.dp))

                                SettingsSubHeader(
                                    title = "Automatic Lock Timeout",
                                    subtitle = "Lock automatically after leaving WebNest"
                                )
                                Spacer(modifier = Modifier.height(10.dp))
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    AutoLockTimeout.entries.forEach { timeout ->
                                        ClayCapsuleChip(
                                            selected = preferences.autoLockTimeout == timeout,
                                            onClick = { viewModel.setAutoLockTimeout(timeout) },
                                            label = timeout.label
                                        )
                                    }
                                }

                                Spacer(modifier = Modifier.height(12.dp))
                                HorizontalDivider(color = clay.divider)
                                Spacer(modifier = Modifier.height(6.dp))

                                ClayToggleRow(
                                    title = "Protect Settings Section",
                                    subtitle = "Require PIN or password before viewing Settings",
                                    checked = preferences.protectSettingsScreen,
                                    onCheckedChange = { viewModel.setProtectSettingsScreen(it) }
                                )

                                if (biometricAvailable && preferences.appLockEnabled) {
                                    HorizontalDivider(color = clay.divider)
                                    ClayToggleRow(
                                        title = "Biometric Unlock",
                                        subtitle = "Allow fingerprint or face unlock alongside PIN/password",
                                        checked = preferences.biometricUnlockEnabled,
                                        onCheckedChange = { viewModel.setBiometricUnlockEnabled(it) }
                                    )
                                }

                                HorizontalDivider(color = clay.divider)
                                ClayToggleRow(
                                    title = "Lock on App Switch",
                                    subtitle = "Re-lock automatically when returning after timeout",
                                    checked = preferences.lockOnAppSwitch,
                                    onCheckedChange = { viewModel.setLockOnAppSwitch(it) }
                                )

                                HorizontalDivider(color = clay.divider)
                                ClayToggleRow(
                                    title = "Lock Selected Projects Only",
                                    subtitle = "Only require unlock for marked projects on resume",
                                    checked = preferences.lockSelectedProjectsOnly,
                                    onCheckedChange = { viewModel.setLockSelectedProjectsOnly(it) }
                                )

                                if (preferences.lockSelectedProjectsOnly && allProjects.isNotEmpty()) {
                                    Spacer(modifier = Modifier.height(8.dp))
                                    FlowRow(
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        verticalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        allProjects.forEach { proj ->
                                            ClayCapsuleChip(
                                                selected = proj.isProtected,
                                                onClick = {
                                                    viewModel.saveProjectCustomizations(proj.copy(isProtected = !proj.isProtected))
                                                },
                                                label = proj.name,
                                                leadingIcon = if (proj.isProtected) Icons.Filled.Lock else null
                                            )
                                        }
                                    }
                                    Spacer(modifier = Modifier.height(8.dp))
                                }

                                HorizontalDivider(color = clay.divider)
                                ClayToggleRow(
                                    title = "Hide App Content in Recents",
                                    subtitle = "Protect entire app from Android recents thumbnail & capture (FLAG_SECURE)",
                                    checked = preferences.hideInRecents,
                                    onCheckedChange = { viewModel.setHideInRecents(it) }
                                )

                                HorizontalDivider(color = clay.divider)
                                ClayToggleRow(
                                    title = "Block Screenshots Inside Web Apps",
                                    subtitle = "Enable FLAG_SECURE only while a web app is running fullscreen",
                                    checked = preferences.blockScreenshotsInApps,
                                    onCheckedChange = { viewModel.setBlockScreenshotsInApps(it) }
                                )

                                HorizontalDivider(color = clay.divider)
                                Spacer(modifier = Modifier.height(10.dp))
                                SliderSettingRow(
                                    label = "Auto-Clear Clipboard (After Copy)",
                                    valueText = if (preferences.autoClearClipboardMinutes == 0) "Off" else "${preferences.autoClearClipboardMinutes} min",
                                    value = preferences.autoClearClipboardMinutes.toFloat(),
                                    onValueChange = { viewModel.setAutoClearClipboardMinutes(it.roundToInt()) },
                                    valueRange = 0f..60f
                                )

                                if (preferences.appLockEnabled) {
                                    Spacer(modifier = Modifier.height(10.dp))
                                    ClayCapsuleButton(
                                        onClick = { showResetLockDialog = true },
                                        containerColor = clay.rose,
                                        contentColor = clay.textPrimary,
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Text("Reset App Lock Credentials", style = MaterialTheme.typography.labelLarge)
                                    }
                                }
                            }
                        }
                    }

                    SettingsCategory.STORAGE_BACKUP -> {
                        item(key = "storage_overview_card") {
                            ClayGroupContainer {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text("Local Project Storage", style = MaterialTheme.typography.titleMedium, color = clay.textPrimary)
                                        Text(
                                            "$projectCount projects • $totalFilesCount total files",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = clay.textSecondary
                                        )
                                    }
                                    Text(
                                        text = formatBytes(totalStorageBytes, preferences.storageUnitMode),
                                        style = MaterialTheme.typography.headlineMedium,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }

                                val topStorageProjects = remember(allProjects) {
                                    allProjects.sortedByDescending { it.storageBytes }.take(5)
                                }
                                if (topStorageProjects.isNotEmpty() && totalStorageBytes > 0L) {
                                    Spacer(modifier = Modifier.height(12.dp))
                                    HorizontalDivider(color = clay.divider)
                                    Spacer(modifier = Modifier.height(10.dp))
                                    Text(
                                        "Top Projects by Size",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = clay.textPrimary
                                    )
                                    Spacer(modifier = Modifier.height(8.dp))
                                    topStorageProjects.forEach { proj ->
                                        val frac = (proj.storageBytes.toFloat() / totalStorageBytes.coerceAtLeast(1L)).coerceIn(0.03f, 1f)
                                        Row(
                                            modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(
                                                text = proj.name,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = clay.textPrimary,
                                                maxLines = 1,
                                                modifier = Modifier.weight(1f)
                                            )
                                            Spacer(modifier = Modifier.width(8.dp))
                                            Text(
                                                text = formatBytes(proj.storageBytes, preferences.storageUnitMode),
                                                style = MaterialTheme.typography.labelSmall,
                                                color = clay.textSecondary
                                            )
                                        }
                                        Box(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(5.dp)
                                                .clip(CircleShape)
                                                .background(clay.sunken)
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .fillMaxWidth(frac)
                                                    .height(5.dp)
                                                    .clip(CircleShape)
                                                    .background(MaterialTheme.colorScheme.primary)
                                            )
                                        }
                                        Spacer(modifier = Modifier.height(4.dp))
                                    }
                                }

                                Spacer(modifier = Modifier.height(14.dp))
                                ClayCapsuleButton(
                                    onClick = { viewModel.clearAllWebStorage() },
                                    containerColor = clay.peach,
                                    contentColor = clay.textPrimary,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text("Clear Stored LocalStorage & WebView Data", style = MaterialTheme.typography.labelLarge)
                                }
                                Spacer(modifier = Modifier.height(8.dp))
                                ClayCapsuleButton(
                                    onClick = { viewModel.clearAppTempAndWebCache(context) },
                                    containerColor = clay.sand,
                                    contentColor = clay.textPrimary,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text("Clear Temp Files & Image Cache", style = MaterialTheme.typography.labelLarge)
                                }
                            }
                        }

                        item(key = "storage_history_trash") {
                            ClayGroupContainer {
                                SettingsSubHeader(
                                    title = "Version History Retention",
                                    subtitle = "Maximum snapshots kept per project (content-deduplicated)"
                                )
                                Spacer(modifier = Modifier.height(10.dp))
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    listOf(5, 10, 20, 50, 0).forEach { limit ->
                                        ClayCapsuleChip(
                                            selected = preferences.versionHistoryLimit == limit,
                                            onClick = { viewModel.setVersionHistoryLimit(limit) },
                                            label = if (limit == 0) "Unlimited" else "Last $limit"
                                        )
                                    }
                                }

                                Spacer(modifier = Modifier.height(10.dp))
                                HorizontalDivider(color = clay.divider)
                                ClayToggleRow(
                                    title = "Auto-Snapshot on Editor Exit",
                                    subtitle = "Save a version snapshot automatically when closing the code editor",
                                    checked = preferences.autoSnapshotOnSessionEnd,
                                    onCheckedChange = { viewModel.setAutoSnapshotOnSessionEnd(it) }
                                )
                                HorizontalDivider(color = clay.divider)
                                Spacer(modifier = Modifier.height(10.dp))

                                SliderSettingRow(
                                    label = "Recycle Bin Retention",
                                    valueText = "${preferences.trashRetentionDays} days",
                                    value = preferences.trashRetentionDays.toFloat(),
                                    onValueChange = { viewModel.setTrashRetentionDays(it.roundToInt()) },
                                    valueRange = 1f..90f
                                )

                                Spacer(modifier = Modifier.height(10.dp))
                                ClayCapsuleButton(
                                    onClick = { viewModel.setShowRecycleBinSheet(true) },
                                    containerColor = clay.lilac,
                                    contentColor = clay.textPrimary,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("settings_open_recycle_bin_button")
                                ) {
                                    Icon(Icons.Filled.RestoreFromTrash, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text("Open Recycle Bin ($trashCount items)", style = MaterialTheme.typography.labelLarge)
                                }
                            }
                        }

                        item(key = "backup_export_restore") {
                            ClayGroupContainer {
                                SettingsSubHeader(
                                    title = "Portable Workspace Backup",
                                    subtitle = if (preferences.lastBackupAt > 0L) {
                                        "Last backup: ${formatShortDate(preferences.lastBackupAt)} • ${formatBytes(preferences.lastBackupSizeBytes, preferences.storageUnitMode)}"
                                    } else {
                                        "No backup created yet"
                                    }
                                )
                                Spacer(modifier = Modifier.height(10.dp))
                                Text(
                                    text = "Export all or selected projects, metadata, tags, collections, media and settings into one portable ZIP archive.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = clay.textSecondary
                                )
                                Spacer(modifier = Modifier.height(16.dp))
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    ClayCapsuleButton(
                                        onClick = onExportBackupClick,
                                        modifier = Modifier
                                            .weight(1f)
                                            .testTag("export_backup_button")
                                    ) {
                                        Text("Create Backup", style = MaterialTheme.typography.labelLarge)
                                    }
                                    ClayCapsuleButton(
                                        onClick = onImportBackupClick,
                                        containerColor = clay.mint,
                                        contentColor = clay.textPrimary,
                                        modifier = Modifier
                                            .weight(1f)
                                            .testTag("import_backup_button")
                                    ) {
                                        Text("Restore Backup", style = MaterialTheme.typography.labelLarge)
                                    }
                                }

                                Spacer(modifier = Modifier.height(16.dp))
                                HorizontalDivider(color = clay.divider)
                                Spacer(modifier = Modifier.height(14.dp))

                                SettingsSubHeader(
                                    title = "Automatic Backup Reminder",
                                    subtitle = "Show a friendly reminder on Home when a backup is due"
                                )
                                Spacer(modifier = Modifier.height(10.dp))
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    BackupReminderFrequency.entries.forEach { freq ->
                                        ClayCapsuleChip(
                                            selected = preferences.backupReminderFrequency == freq,
                                            onClick = { viewModel.setBackupReminderFrequency(freq) },
                                            label = freq.label,
                                            modifier = Modifier.testTag("backup_reminder_${freq.name.lowercase()}")
                                        )
                                    }
                                }
                            }
                        }
                    }

                    SettingsCategory.LANGUAGE_FORMAT -> {
                        item(key = "language_and_format_group") {
                            ClayGroupContainer {
                                SettingsSubHeader(
                                    title = "App Language",
                                    subtitle = "Switch core navigation, headers, Home & Settings instantly"
                                )
                                Spacer(modifier = Modifier.height(10.dp))
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    AppLanguage.entries.forEach { lang ->
                                        ClayCapsuleChip(
                                            selected = preferences.appLanguage == lang,
                                            onClick = { viewModel.setAppLanguage(lang) },
                                            label = lang.label
                                        )
                                    }
                                }

                                Spacer(modifier = Modifier.height(14.dp))
                                HorizontalDivider(color = clay.divider)
                                Spacer(modifier = Modifier.height(14.dp))

                                SettingsSubHeader(
                                    title = "Date & Time Format",
                                    subtitle = "How 'Last Opened' timestamps display across cards & lists"
                                )
                                Spacer(modifier = Modifier.height(10.dp))
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    DateFormatStyle.entries.forEach { style ->
                                        ClayCapsuleChip(
                                            selected = preferences.dateFormatStyle == style,
                                            onClick = { viewModel.setDateFormatStyle(style) },
                                            label = style.label
                                        )
                                    }
                                }

                                Spacer(modifier = Modifier.height(14.dp))
                                HorizontalDivider(color = clay.divider)
                                Spacer(modifier = Modifier.height(14.dp))

                                SettingsSubHeader(
                                    title = "Storage Units",
                                    subtitle = "Choose adaptive B/KB/MB formatting or fixed MB values"
                                )
                                Spacer(modifier = Modifier.height(10.dp))
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    StorageUnitMode.entries.forEach { mode ->
                                        ClayCapsuleChip(
                                            selected = preferences.storageUnitMode == mode,
                                            onClick = { viewModel.setStorageUnitMode(mode) },
                                            label = mode.label
                                        )
                                    }
                                }
                            }
                        }
                    }

                    SettingsCategory.ABOUT -> {
                        if (activeLegalDoc != null) {
                            legalDocumentItems(
                                doc = activeLegalDoc!!,
                                onCopyText = { text ->
                                    viewModel.copyWithAutoClear(context, activeLegalDoc!!.title, text)
                                }
                            )
                        } else {
                            aboutSettingsItems(
                                context = context,
                                viewModel = viewModel,
                                preferences = preferences,
                                projectCount = projectCount,
                                totalFilesCount = totalFilesCount,
                                totalStorageBytes = totalStorageBytes,
                                onOpenLegalDoc = { doc -> activeLegalDoc = doc },
                                onExportAllSettingsJson = {
                                    jsonExportModal = "All Settings JSON" to viewModel.exportAllSettingsJsonString()
                                },
                                onOpenImportAllSettingsDialog = { showAllSettingsImportDialog = true }
                            )
                        }
                    }
                }

                item(key = "subscreen_bottom_spacer") {
                    Spacer(modifier = Modifier.height(18.dp))
                }
            }
        }
    }

    if (showCredentialSetupDialog) {
        CredentialSetupDialog(
            initialMethod = preferences.lockMethod,
            onDismiss = { showCredentialSetupDialog = false },
            onSave = { method, secret ->
                viewModel.configureAppLock(true, method, secret)
                showCredentialSetupDialog = false
            }
        )
    }

    if (showResetLockDialog) {
        AlertDialog(
            onDismissRequest = { showResetLockDialog = false },
            containerColor = clay.surface,
            shape = RoundedCornerShape(28.dp),
            title = { Text("Reset App Lock Credentials?", color = clay.textPrimary) },
            text = {
                Text(
                    "This clears your saved PIN/password verifier and disables App Lock until you configure a new credential.",
                    color = clay.textSecondary
                )
            },
            confirmButton = {
                ClayCapsuleButton(
                    onClick = {
                        showResetLockDialog = false
                        viewModel.resetAppLockCredentials()
                    },
                    containerColor = clay.rose,
                    contentColor = clay.textPrimary,
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp)
                ) { Text("Reset") }
            },
            dismissButton = {
                TextButton(onClick = { showResetLockDialog = false }) { Text("Cancel") }
            }
        )
    }

    val resetCat = resetSectionTarget
    if (resetCat != null) {
        AlertDialog(
            onDismissRequest = { resetSectionTarget = null },
            containerColor = clay.surface,
            shape = RoundedCornerShape(28.dp),
            title = { Text(strings.resetConfirmTitle, color = clay.textPrimary) },
            text = { Text(strings.resetConfirmBody, color = clay.textSecondary) },
            confirmButton = {
                ClayCapsuleButton(
                    onClick = {
                        viewModel.resetSettingsSection(resetCat)
                        resetSectionTarget = null
                    },
                    containerColor = clay.peach,
                    contentColor = clay.textPrimary,
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp)
                ) { Text(strings.confirmResetLabel) }
            },
            dismissButton = {
                TextButton(onClick = { resetSectionTarget = null }) {
                    Text(strings.cancelLabel, color = clay.textSecondary)
                }
            }
        )
    }

    if (showSavePresetDialog) {
        SaveCustomPresetDialog(
            onDismiss = { showSavePresetDialog = false },
            onSave = { name ->
                viewModel.saveCustomThemePreset(name)
                showSavePresetDialog = false
            }
        )
    }

    val exportModal = jsonExportModal
    if (exportModal != null) {
        ThemeJsonExportDialog(
            title = exportModal.first,
            jsonText = exportModal.second,
            onCopy = { raw ->
                viewModel.copyWithAutoClear(context, exportModal.first, raw)
            },
            onDismiss = { jsonExportModal = null }
        )
    }

    if (showThemeImportDialog) {
        ThemeJsonImportDialog(
            title = "Import Theme JSON",
            hint = "Paste a theme JSON string exported from WebNest.",
            onApply = { raw ->
                viewModel.importThemeConfigJsonString(raw)
                showThemeImportDialog = false
            },
            onDismiss = { showThemeImportDialog = false }
        )
    }

    if (showAllSettingsImportDialog) {
        ThemeJsonImportDialog(
            title = "Import All Settings JSON",
            hint = "Paste a settings JSON backup exported from WebNest About.",
            onApply = { raw ->
                viewModel.importAllSettingsJsonString(raw)
                showAllSettingsImportDialog = false
            },
            onDismiss = { showAllSettingsImportDialog = false }
        )
    }
}

private fun categoryIcon(category: SettingsCategory): ImageVector = when (category) {
    SettingsCategory.APPEARANCE -> Icons.Filled.Palette
    SettingsCategory.HOME_LAYOUT -> Icons.Filled.Home
    SettingsCategory.NAVIGATION -> Icons.Filled.Navigation
    SettingsCategory.PROJECTS_GRID -> Icons.Filled.Apps
    SettingsCategory.EDITOR -> Icons.Filled.Code
    SettingsCategory.WEB_RUNNER -> Icons.Filled.PlayArrow
    SettingsCategory.PERFORMANCE -> Icons.Filled.Bolt
    SettingsCategory.SERVER_SHARE -> Icons.Filled.Dns
    SettingsCategory.SECURITY_PRIVACY -> Icons.Filled.Lock
    SettingsCategory.STORAGE_BACKUP -> Icons.Filled.SdStorage
    SettingsCategory.LANGUAGE_FORMAT -> Icons.Filled.Language
    SettingsCategory.ABOUT -> Icons.Filled.Info
}

@Composable
private fun categoryBadgeColor(
    category: SettingsCategory,
    clay: com.example.ui.theme.ClayPalette,
    perSectionAccents: Boolean
): Color {
    if (!perSectionAccents) return clay.sunken
    return when (category) {
        SettingsCategory.APPEARANCE -> clay.periwinkle
        SettingsCategory.HOME_LAYOUT -> clay.mint
        SettingsCategory.NAVIGATION -> clay.sky
        SettingsCategory.PROJECTS_GRID -> clay.lilac
        SettingsCategory.EDITOR -> clay.peach
        SettingsCategory.WEB_RUNNER -> clay.sand
        SettingsCategory.PERFORMANCE -> clay.sky
        SettingsCategory.SERVER_SHARE -> clay.periwinkle
        SettingsCategory.SECURITY_PRIVACY -> clay.rose
        SettingsCategory.STORAGE_BACKUP -> clay.lilac
        SettingsCategory.LANGUAGE_FORMAT -> clay.mint
        SettingsCategory.ABOUT -> clay.sand
    }
}

@Composable
private fun SettingsCategoryRow(
    title: String,
    description: String,
    icon: ImageVector,
    badgeColor: Color,
    onClick: () -> Unit,
    testTag: String
) {
    val clay = rememberClayPalette()
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clayPress(
                clipShape = RoundedCornerShape(20.dp),
                onClick = onClick
            )
            .padding(vertical = 12.dp)
            .testTag(testTag),
        verticalAlignment = Alignment.CenterVertically
    ) {
        ClayIconBadge(
            icon = icon,
            containerColor = badgeColor,
            size = 46.dp,
            iconSize = 22.dp,
            cornerRadius = 100.dp,
            iconTint = clay.textPrimary,
            flatTonal = true
        )

        Spacer(modifier = Modifier.width(14.dp))

        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = clay.textPrimary
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = description,
                style = MaterialTheme.typography.bodySmall,
                color = clay.textSecondary
            )
        }

        Icon(
            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
            contentDescription = null,
            tint = clay.textSecondary,
            modifier = Modifier.size(22.dp)
        )
    }
}

@Composable
private fun SettingsSubHeader(
    title: String,
    subtitle: String
) {
    val clay = rememberClayPalette()
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            color = clay.textPrimary
        )
        Text(
            text = subtitle,
            style = MaterialTheme.typography.bodySmall,
            color = clay.textSecondary
        )
    }
}

@Composable
private fun CredentialSetupDialog(
    initialMethod: LockMethod,
    onDismiss: () -> Unit,
    onSave: (LockMethod, String) -> Unit
) {
    val clay = rememberClayPalette()
    var method by remember { mutableStateOf(initialMethod) }
    var secret by remember { mutableStateOf("") }
    var confirmSecret by remember { mutableStateOf("") }
    var errorText by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = clay.surface,
        shape = RoundedCornerShape(28.dp),
        title = { Text("App Lock", color = clay.textPrimary) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    LockMethod.entries.forEach { m ->
                        ClayCapsuleChip(
                            selected = method == m,
                            onClick = {
                                method = m
                                secret = ""
                                confirmSecret = ""
                                errorText = null
                            },
                            label = m.label
                        )
                    }
                }

                ClaySunkenTextField(
                    value = secret,
                    onValueChange = {
                        secret = if (method == LockMethod.PIN) it.filter { ch -> ch.isDigit() }.take(6) else it
                        errorText = null
                    },
                    placeholder = if (method == LockMethod.PIN) "PIN (4–6 digits)" else "Password",
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(
                        keyboardType = if (method == LockMethod.PIN) KeyboardType.NumberPassword else KeyboardType.Password
                    ),
                    cornerRadius = 18.dp,
                    modifier = Modifier.fillMaxWidth()
                )

                ClaySunkenTextField(
                    value = confirmSecret,
                    onValueChange = {
                        confirmSecret = if (method == LockMethod.PIN) it.filter { ch -> ch.isDigit() }.take(6) else it
                        errorText = null
                    },
                    placeholder = "Confirm credential",
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(
                        keyboardType = if (method == LockMethod.PIN) KeyboardType.NumberPassword else KeyboardType.Password
                    ),
                    cornerRadius = 18.dp,
                    modifier = Modifier.fillMaxWidth()
                )

                if (errorText != null) {
                    Text(
                        text = errorText!!,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error
                    )
                }
            }
        },
        confirmButton = {
            ClayCapsuleButton(
                onClick = {
                    when {
                        secret.length < 4 -> errorText = "Minimum 4 characters"
                        secret != confirmSecret -> errorText = "Does not match"
                        else -> onSave(method, secret)
                    }
                },
                contentPadding = PaddingValues(horizontal = 18.dp, vertical = 10.dp)
            ) {
                Text("Save", style = MaterialTheme.typography.labelLarge)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", color = clay.textSecondary)
            }
        }
    )
}

@Composable
fun SecurityLockOverlay(
    unlockTarget: UnlockTarget,
    lockMethod: LockMethod,
    onVerifyCredential: (String) -> Boolean,
    onCancelIfOptional: () -> Unit,
    biometricEnabled: Boolean = false,
    failedAttempts: Int = 0,
    lockoutUntilMs: Long = 0L,
    onRequestBiometricUnlock: (() -> Unit)? = null,
    onResetAppLock: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val clay = rememberClayPalette()
    var input by remember { mutableStateOf("") }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var shakeTrigger by remember { mutableIntStateOf(0) }
    var showForgotResetDialog by remember { mutableStateOf(false) }
    val shakeOffset = remember { Animatable(0f) }

    var remainingLockoutSeconds by remember(lockoutUntilMs) {
        mutableIntStateOf(((lockoutUntilMs - System.currentTimeMillis()).coerceAtLeast(0L) / 1000L).toInt())
    }

    LaunchedEffect(lockoutUntilMs) {
        while (true) {
            val rem = ((lockoutUntilMs - System.currentTimeMillis()).coerceAtLeast(0L) / 1000L).toInt()
            remainingLockoutSeconds = rem
            if (rem <= 0) break
            delay(500L)
        }
    }

    LaunchedEffect(shakeTrigger) {
        if (shakeTrigger > 0) {
            shakeOffset.snapTo(0f)
            shakeOffset.animateTo(
                targetValue = 0f,
                animationSpec = keyframes {
                    durationMillis = 360
                    -18f at 60
                    18f at 120
                    -12f at 180
                    12f at 240
                    -6f at 300
                    0f at 360
                }
            )
        }
    }

    LaunchedEffect(unlockTarget, biometricEnabled, remainingLockoutSeconds) {
        if (biometricEnabled && onRequestBiometricUnlock != null && remainingLockoutSeconds == 0) {
            onRequestBiometricUnlock()
        }
    }

    val isLockedOut = remainingLockoutSeconds > 0
    val title = when (unlockTarget) {
        is UnlockTarget.GlobalWorkspace -> "WebNest Locked"
        is UnlockTarget.ProtectedProject -> unlockTarget.project.name
        is UnlockTarget.ProtectedWorkspace -> unlockTarget.project.name
        is UnlockTarget.ProtectedSettings -> "Settings Locked"
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(clay.background)
            .padding(24.dp)
            .testTag("security_lock_overlay"),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            ClayIconBadge(
                icon = Icons.Filled.Lock,
                containerColor = clay.periwinkle,
                size = 64.dp,
                iconSize = 28.dp,
                cornerRadius = 22.dp
            )

            Text(
                text = title,
                style = MaterialTheme.typography.headlineLarge,
                color = clay.textPrimary,
                textAlign = TextAlign.Center
            )

            if (isLockedOut) {
                ClayCard(
                    containerColor = clay.rose,
                    cornerRadius = 18.dp,
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp)
                ) {
                    Text(
                        text = "Too many failed attempts. Try again in ${remainingLockoutSeconds}s",
                        style = MaterialTheme.typography.bodySmall,
                        color = clay.textPrimary,
                        textAlign = TextAlign.Center
                    )
                }
            }

            if (lockMethod == LockMethod.PIN) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .padding(vertical = 8.dp)
                        .offset { IntOffset(shakeOffset.value.roundToInt(), 0) }
                ) {
                    val dotCount = input.length.coerceAtLeast(4).coerceAtMost(6)
                    for (i in 0 until dotCount) {
                        val filled = i < input.length
                        Box(
                            modifier = Modifier
                                .size(14.dp)
                                .clip(CircleShape)
                                .background(
                                    if (filled) MaterialTheme.colorScheme.primary
                                    else clay.sunken
                                )
                        )
                    }
                }

                AnimatedVisibility(visible = errorMessage != null && !isLockedOut) {
                    Text(
                        text = errorMessage ?: "",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error
                    )
                }

                val rows = listOf(
                    listOf("1", "2", "3"),
                    listOf("4", "5", "6"),
                    listOf("7", "8", "9"),
                    listOf("CLR", "0", "DEL")
                )

                Column(
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    rows.forEach { rowKeys ->
                        Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                            rowKeys.forEach { key ->
                                ClayCard(
                                    cornerRadius = 24.dp,
                                    elevation = 5.dp,
                                    contentPadding = PaddingValues(0.dp),
                                    onClick = {
                                        if (isLockedOut) return@ClayCard
                                        errorMessage = null
                                        when (key) {
                                            "CLR" -> input = ""
                                            "DEL" -> if (input.isNotEmpty()) input = input.dropLast(1)
                                            else -> {
                                                if (input.length < 6) {
                                                    input += key
                                                    if (input.length >= 4 && onVerifyCredential(input)) {
                                                        input = ""
                                                    } else if (input.length == 6) {
                                                        errorMessage = "Incorrect PIN"
                                                        shakeTrigger++
                                                        input = ""
                                                    }
                                                }
                                            }
                                        }
                                    },
                                    modifier = Modifier.size(68.dp)
                                ) {
                                    Box(
                                        modifier = Modifier.fillMaxSize(),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        if (key == "DEL") {
                                            Icon(
                                                imageVector = Icons.AutoMirrored.Filled.Backspace,
                                                contentDescription = "Delete",
                                                tint = clay.textPrimary
                                            )
                                        } else {
                                            Text(
                                                text = key,
                                                style = MaterialTheme.typography.titleLarge,
                                                fontWeight = FontWeight.SemiBold,
                                                color = clay.textPrimary
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    if (unlockTarget !is UnlockTarget.GlobalWorkspace) {
                        ClayCapsuleButton(
                            onClick = onCancelIfOptional,
                            containerColor = clay.surface,
                            contentColor = clay.textPrimary
                        ) {
                            Text("Cancel")
                        }
                    }
                    if (biometricEnabled && onRequestBiometricUnlock != null) {
                        ClayCapsuleButton(
                            onClick = onRequestBiometricUnlock,
                            enabled = !isLockedOut,
                            containerColor = clay.mint,
                            contentColor = clay.textPrimary
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Fingerprint,
                                contentDescription = "Biometric unlock",
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Biometric")
                        }
                    }
                    ClayCapsuleButton(
                        onClick = {
                            if (input.length < 4) {
                                errorMessage = "Enter at least 4 digits"
                                shakeTrigger++
                            } else if (!onVerifyCredential(input)) {
                                errorMessage = "Incorrect PIN"
                                shakeTrigger++
                                input = ""
                            }
                        },
                        enabled = !isLockedOut
                    ) {
                        Text("Unlock")
                    }
                }
            } else {
                ClaySunkenTextField(
                    value = input,
                    onValueChange = {
                        input = it
                        errorMessage = null
                    },
                    placeholder = "Enter Password",
                    visualTransformation = PasswordVisualTransformation(),
                    cornerRadius = 22.dp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .offset { IntOffset(shakeOffset.value.roundToInt(), 0) }
                )

                if (errorMessage != null && !isLockedOut) {
                    Text(
                        text = errorMessage!!,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if (unlockTarget !is UnlockTarget.GlobalWorkspace) {
                        ClayCapsuleButton(
                            onClick = onCancelIfOptional,
                            containerColor = clay.surface,
                            contentColor = clay.textPrimary,
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("Cancel")
                        }
                    }
                    if (biometricEnabled && onRequestBiometricUnlock != null) {
                        ClayCapsuleButton(
                            onClick = onRequestBiometricUnlock,
                            enabled = !isLockedOut,
                            containerColor = clay.mint,
                            contentColor = clay.textPrimary
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Fingerprint,
                                contentDescription = "Biometric unlock",
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                    ClayCapsuleButton(
                        onClick = {
                            if (!onVerifyCredential(input)) {
                                errorMessage = "Incorrect password"
                                shakeTrigger++
                                input = ""
                            }
                        },
                        enabled = !isLockedOut,
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Unlock")
                    }
                }
            }

            if (onResetAppLock != null && failedAttempts >= 3) {
                TextButton(onClick = { showForgotResetDialog = true }) {
                    Text(
                        text = "Forgot? Reset App Lock",
                        style = MaterialTheme.typography.labelMedium,
                        color = clay.textSecondary
                    )
                }
            }
        }
    }

    if (showForgotResetDialog && onResetAppLock != null) {
        AlertDialog(
            onDismissRequest = { showForgotResetDialog = false },
            containerColor = clay.surface,
            shape = RoundedCornerShape(28.dp),
            title = { Text("Reset App Lock?", color = clay.textPrimary) },
            text = {
                Text(
                    "Resets App Lock settings and clears your saved PIN/password verifier. Your project files stay untouched.",
                    color = clay.textSecondary
                )
            },
            confirmButton = {
                ClayCapsuleButton(
                    onClick = {
                        showForgotResetDialog = false
                        onResetAppLock()
                    },
                    containerColor = clay.rose,
                    contentColor = clay.textPrimary,
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp)
                ) { Text("Reset Lock") }
            },
            dismissButton = {
                TextButton(onClick = { showForgotResetDialog = false }) { Text("Cancel") }
            }
        )
    }
}
