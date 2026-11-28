package com.example.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Backup
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.Dns
import androidx.compose.material.icons.filled.FolderZip
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.MoreHoriz
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.StarBorder
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.BackupReminderFrequency
import com.example.data.HomeSectionId
import com.example.data.WebNestPreferences
import com.example.data.WebProjectEntity
import com.example.data.parseHiddenHomeSections
import com.example.data.parseHomeSectionOrder
import com.example.engine.LocalServerStatus
import com.example.ui.components.ClayCapsuleButton
import com.example.ui.components.ClayCard
import com.example.ui.components.ClayCircularIconButton
import com.example.ui.components.ClayGroupContainer
import com.example.ui.components.ClayIconBadge
import com.example.ui.components.ProjectAppIcon
import com.example.ui.components.ProjectLongPressMenu
import com.example.ui.components.SectionEmptyPlaceholder
import com.example.ui.components.clayPress
import com.example.ui.components.clayRaised
import com.example.ui.components.formatBytes
import com.example.ui.components.formatRelativeTime
import com.example.ui.components.formatShortDate
import com.example.ui.components.rememberClayPalette
import com.example.ui.theme.LocalWebNestMotion
import com.example.ui.theme.LocalWebNestStrings
import com.example.ui.theme.LocalWebNestVisualStyle
import java.util.Calendar

@Composable
fun DashboardScreen(
    projects: List<WebProjectEntity>,
    preferences: WebNestPreferences,
    serverStatus: LocalServerStatus,
    totalStorageBytes: Long,
    onLaunchProject: (WebProjectEntity) -> Unit,
    onOpenWorkspace: (WebProjectEntity) -> Unit,
    onInspectProject: (WebProjectEntity) -> Unit,
    onToggleFavorite: (WebProjectEntity) -> Unit,
    onCreateShortcut: (WebProjectEntity) -> Unit,
    onExportZip: (WebProjectEntity) -> Unit,
    onDeleteProject: (WebProjectEntity) -> Unit,
    onImportZipClick: () -> Unit,
    onOpenEditorTab: () -> Unit,
    onOpenServerTab: () -> Unit,
    onLockWorkspaceClick: () -> Unit,
    onOpenCommandPalette: () -> Unit = {},
    onTogglePin: (WebProjectEntity) -> Unit = {},
    onDuplicateProject: (WebProjectEntity) -> Unit = {},
    onRenameProject: (WebProjectEntity) -> Unit = {},
    onOpenBackupExport: () -> Unit = {},
    onDismissBackupReminder: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val clay = rememberClayPalette()
    val strings = LocalWebNestStrings.current
    val visualStyle = LocalWebNestVisualStyle.current
    val itemsLimit = preferences.homeItemsLimit.coerceIn(3, 12)
    val favoritesCount = remember(projects) { projects.count { it.isFavorite } }
    val categoriesCount = remember(projects) { projects.map { it.category }.distinct().size }
    val recentlyOpened = remember(projects, itemsLimit) {
        projects.filter { it.lastOpenedAt != null }
            .sortedByDescending { it.lastOpenedAt }
            .take(itemsLimit)
    }
    val lastOpenedProject = remember(projects) {
        projects.filter { it.lastOpenedAt != null }.maxByOrNull { it.lastOpenedAt ?: 0L }
    }
    val favoriteProjects = remember(projects, itemsLimit) {
        projects.filter { it.isFavorite }.take(itemsLimit)
    }
    val recentlyImported = remember(projects, itemsLimit) {
        projects.sortedByDescending { it.createdAt }.take(itemsLimit)
    }
    val sectionOrder = remember(preferences.homeSectionOrder) {
        parseHomeSectionOrder(preferences.homeSectionOrder)
    }
    val hiddenSections = remember(preferences.hiddenHomeSections) {
        parseHiddenHomeSections(preferences.hiddenHomeSections)
    }
    val showBackupReminder = remember(
        preferences.backupReminderFrequency,
        preferences.lastBackupAt,
        preferences.backupReminderDismissedAt,
        projects.size
    ) {
        val freq = preferences.backupReminderFrequency
        if (freq == BackupReminderFrequency.OFF || projects.isEmpty()) false
        else {
            val latestEvent = maxOf(preferences.lastBackupAt, preferences.backupReminderDismissedAt)
            val now = System.currentTimeMillis()
            latestEvent == 0L || (now - latestEvent) >= freq.intervalMs
        }
    }

    val greeting = remember {
        val hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
        when {
            hour < 12 -> "Good morning"
            hour < 18 -> "Good afternoon"
            else -> "Good evening"
        }
    }

    val unitMode = preferences.storageUnitMode
    val dateStyle = preferences.dateFormatStyle
    val densitySpacing = (16f * visualStyle.paddingMultiplier).dp

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .testTag("dashboard_screen"),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 14.dp, bottom = 92.dp),
        verticalArrangement = Arrangement.spacedBy(densitySpacing)
    ) {
        // 1. Compact Header: Greeting + Smaller "WebNest" + Search Icon
        item(key = "dash_header", contentType = "header") {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    if (preferences.showHomeGreeting) {
                        Text(
                            text = if (strings.navHome == "হোম") strings.greetingPrefix else greeting,
                            style = MaterialTheme.typography.bodySmall,
                            color = clay.textSecondary
                        )
                    }
                    Text(
                        text = "WebNest",
                        style = MaterialTheme.typography.headlineLarge,
                        color = clay.textPrimary
                    )
                }

                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    ClayCircularIconButton(
                        onClick = onOpenCommandPalette,
                        icon = Icons.Filled.Search,
                        contentDescription = strings.quickSearch,
                        size = 44.dp,
                        modifier = Modifier.testTag("dashboard_search_palette_button")
                    )

                    if (preferences.appLockEnabled) {
                        ClayCircularIconButton(
                            onClick = onLockWorkspaceClick,
                            icon = Icons.Filled.Lock,
                            contentDescription = "Lock Workspace",
                            size = 44.dp,
                            modifier = Modifier.testTag("lock_now_button")
                        )
                    }
                }
            }
        }

        if (showBackupReminder) {
            item(key = "dash_backup_reminder", contentType = "banner") {
                ClayCard(
                    containerColor = clay.surface,
                    cornerRadius = 24.dp,
                    elevation = 4.dp,
                    contentPadding = PaddingValues(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("backup_reminder_card")
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        ClayIconBadge(
                            icon = Icons.Filled.Backup,
                            containerColor = clay.periwinkle,
                            size = 38.dp,
                            iconSize = 19.dp,
                            cornerRadius = 14.dp
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Backup Reminder (${preferences.backupReminderFrequency.label})",
                                style = MaterialTheme.typography.titleSmall,
                                color = clay.textPrimary
                            )
                            Text(
                                text = if (preferences.lastBackupAt > 0L) {
                                    "Last backup: ${formatShortDate(preferences.lastBackupAt)}"
                                } else {
                                    "Export your projects & settings to a ZIP"
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = clay.textSecondary
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        ClayCapsuleButton(
                            onClick = onDismissBackupReminder,
                            containerColor = clay.sunken,
                            contentColor = clay.textPrimary,
                            elevation = 0.dp,
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("Later", style = MaterialTheme.typography.labelMedium)
                        }
                        ClayCapsuleButton(
                            onClick = onOpenBackupExport,
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                            modifier = Modifier.weight(1.3f)
                        ) {
                            Text("Backup Now", style = MaterialTheme.typography.labelMedium)
                        }
                    }
                }
            }
        }

        sectionOrder.forEach { sec ->
            if (sec !in hiddenSections) {
                when (sec) {
                    HomeSectionId.CONTINUE -> {
                        item(key = "dash_continue_hero", contentType = "hero") {
                            ContinueHeroCard(
                                lastOpenedProject = lastOpenedProject,
                                totalProjectCount = projects.size,
                                preferences = preferences,
                                onOpenWorkspace = onOpenWorkspace,
                                onOpenProject = onLaunchProject,
                                onImportZipClick = onImportZipClick
                            )
                        }
                    }

                    HomeSectionId.STATS -> {
                        item(key = "dash_stats_panel", contentType = "stats") {
                            ClayCompactStatsPanel(
                                projectsCount = projects.size,
                                favoritesCount = favoritesCount,
                                categoriesCount = categoriesCount,
                                storageText = formatBytes(totalStorageBytes, unitMode),
                                labels = listOf(
                                    strings.statsProjects,
                                    strings.statsFavorites,
                                    strings.statsCategories,
                                    strings.statsStorage
                                )
                            )
                        }
                    }

                    HomeSectionId.QUICK_ACTIONS -> {
                        item(key = "dash_quick_actions", contentType = "quick_actions") {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.Top
                            ) {
                                QuickActionCircleItem(
                                    label = strings.quickImport,
                                    icon = Icons.Filled.FolderZip,
                                    containerColor = clay.surface,
                                    onClick = onImportZipClick,
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("hero_import_zip_button")
                                )
                                QuickActionCircleItem(
                                    label = strings.quickEditor,
                                    icon = Icons.Filled.Code,
                                    containerColor = if (visualStyle.perSectionAccents) clay.periwinkle else clay.surface,
                                    iconTint = MaterialTheme.colorScheme.primary,
                                    onClick = onOpenEditorTab,
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("quick_action_editor")
                                )
                                QuickActionCircleItem(
                                    label = strings.quickServer,
                                    icon = Icons.Filled.Dns,
                                    containerColor = clay.surface,
                                    showRunningDot = serverStatus.isRunning,
                                    onClick = onOpenServerTab,
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("quick_action_local_server")
                                )
                                QuickActionCircleItem(
                                    label = strings.quickSearch,
                                    icon = Icons.Filled.Search,
                                    containerColor = clay.surface,
                                    onClick = onOpenCommandPalette,
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("quick_action_search")
                                )
                            }
                        }
                    }

                    HomeSectionId.RECENT -> {
                        item(key = "dash_recent_section", contentType = "horizontal_section") {
                            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Text(
                                    text = strings.sectionRecent,
                                    style = MaterialTheme.typography.titleLarge,
                                    color = clay.textPrimary
                                )

                                if (recentlyOpened.isEmpty()) {
                                    SectionEmptyPlaceholder(
                                        icon = Icons.Filled.History,
                                        message = "Open any project and it will appear here",
                                        badgeColor = if (visualStyle.perSectionAccents) clay.periwinkle else clay.sunken
                                    )
                                } else {
                                    LazyRow(
                                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                                        contentPadding = PaddingValues(horizontal = 2.dp, vertical = 4.dp)
                                    ) {
                                        items(
                                            items = recentlyOpened,
                                            key = { "rec_${it.id}" },
                                            contentType = { "recent_tile" }
                                        ) { project ->
                                            RecentHorizontalClayTile(
                                                project = project,
                                                preferences = preferences,
                                                onTapProject = { onOpenWorkspace(project) },
                                                onOpen = { onLaunchProject(project) },
                                                onToggleFavorite = { onToggleFavorite(project) },
                                                onTogglePin = { onTogglePin(project) },
                                                onDuplicate = { onDuplicateProject(project) },
                                                onRename = { onRenameProject(project) },
                                                onEdit = { onInspectProject(project) },
                                                onShortcut = { onCreateShortcut(project) },
                                                onExportZip = { onExportZip(project) },
                                                onDelete = { onDeleteProject(project) }
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    HomeSectionId.FAVORITES -> {
                        item(key = "dash_fav_header", contentType = "section_header") {
                            Text(
                                text = strings.sectionFavorites,
                                style = MaterialTheme.typography.titleLarge,
                                color = clay.textPrimary
                            )
                        }

                        if (favoriteProjects.isEmpty()) {
                            item(key = "dash_fav_empty", contentType = "empty_placeholder") {
                                SectionEmptyPlaceholder(
                                    icon = Icons.Filled.StarBorder,
                                    message = "Star or long-press a project to pin it to Favorites",
                                    badgeColor = if (visualStyle.perSectionAccents) clay.sand else clay.sunken
                                )
                            }
                        } else {
                            item(key = "dash_fav_list", contentType = "project_group") {
                                ClayGroupContainer(contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp)) {
                                    favoriteProjects.forEachIndexed { index, project ->
                                        DashboardProjectRow(
                                            project = project,
                                            preferences = preferences,
                                            subtitle = "${project.category} • ${formatBytes(project.storageBytes, unitMode)}",
                                            onTapProject = { onOpenWorkspace(project) },
                                            onOpen = { onLaunchProject(project) },
                                            onToggleFavorite = { onToggleFavorite(project) },
                                            onTogglePin = { onTogglePin(project) },
                                            onDuplicate = { onDuplicateProject(project) },
                                            onRename = { onRenameProject(project) },
                                            onEdit = { onInspectProject(project) },
                                            onShortcut = { onCreateShortcut(project) },
                                            onExportZip = { onExportZip(project) },
                                            onDelete = { onDeleteProject(project) }
                                        )
                                        if (index < favoriteProjects.lastIndex) {
                                            HorizontalDivider(color = clay.divider)
                                        }
                                    }
                                }
                            }
                        }
                    }

                    HomeSectionId.RECENTLY_IMPORTED -> {
                        item(key = "dash_imp_header", contentType = "section_header") {
                            Text(
                                text = strings.sectionImported,
                                style = MaterialTheme.typography.titleLarge,
                                color = clay.textPrimary
                            )
                        }

                        if (recentlyImported.isEmpty()) {
                            item(key = "dash_imp_empty", contentType = "empty_placeholder") {
                                SectionEmptyPlaceholder(
                                    icon = Icons.Filled.FolderZip,
                                    message = "Imported ZIP web projects will be listed here",
                                    badgeColor = if (visualStyle.perSectionAccents) clay.mint else clay.sunken
                                )
                            }
                        } else {
                            item(key = "dash_imp_list", contentType = "project_group") {
                                ClayGroupContainer(contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp)) {
                                    recentlyImported.forEachIndexed { index, project ->
                                        DashboardProjectRow(
                                            project = project,
                                            preferences = preferences,
                                            subtitle = "${formatRelativeTime(project.createdAt, dateStyle)} • ${formatBytes(project.storageBytes, unitMode)} • ${project.category}",
                                            onTapProject = { onOpenWorkspace(project) },
                                            onOpen = { onLaunchProject(project) },
                                            onToggleFavorite = { onToggleFavorite(project) },
                                            onTogglePin = { onTogglePin(project) },
                                            onDuplicate = { onDuplicateProject(project) },
                                            onRename = { onRenameProject(project) },
                                            onEdit = { onInspectProject(project) },
                                            onShortcut = { onCreateShortcut(project) },
                                            onExportZip = { onExportZip(project) },
                                            onDelete = { onDeleteProject(project) }
                                        )
                                        if (index < recentlyImported.lastIndex) {
                                            HorizontalDivider(color = clay.divider)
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
}

@Composable
private fun ContinueHeroCard(
    lastOpenedProject: WebProjectEntity?,
    totalProjectCount: Int,
    preferences: WebNestPreferences,
    onOpenWorkspace: (WebProjectEntity) -> Unit,
    onOpenProject: (WebProjectEntity) -> Unit,
    onImportZipClick: () -> Unit
) {
    val clay = rememberClayPalette()
    val strings = LocalWebNestStrings.current
    val unitMode = preferences.storageUnitMode
    val dateStyle = preferences.dateFormatStyle

    if (lastOpenedProject != null) {
        ClayCard(
            cornerRadius = 26.dp,
            elevation = 5.dp,
            containerColor = clay.surface,
            onClick = { onOpenWorkspace(lastOpenedProject) },
            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 14.dp),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("continue_hero_card")
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                ProjectAppIcon(
                    project = lastOpenedProject,
                    iconShape = preferences.iconShape,
                    sizeDp = 48,
                    showBadges = preferences.showAppBadges
                )
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = strings.continuePlaying.uppercase(),
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = lastOpenedProject.name,
                        style = MaterialTheme.typography.titleMedium,
                        color = clay.textPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "${lastOpenedProject.category} • ${formatBytes(lastOpenedProject.storageBytes, unitMode)} • ${formatRelativeTime(lastOpenedProject.lastOpenedAt, dateStyle)}",
                        style = MaterialTheme.typography.bodySmall,
                        color = clay.textSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Spacer(modifier = Modifier.width(10.dp))
                ClayCapsuleButton(
                    onClick = { onOpenProject(lastOpenedProject) },
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                    modifier = Modifier.testTag("continue_open_button")
                ) {
                    Icon(
                        imageVector = Icons.Filled.PlayArrow,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(strings.openLabel, style = MaterialTheme.typography.labelLarge)
                }
            }
        }
    } else {
        ClayCard(
            cornerRadius = 26.dp,
            elevation = 5.dp,
            containerColor = clay.surface,
            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 14.dp),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("continue_hero_card_empty")
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clayRaised(
                            surfaceColor = clay.periwinkle,
                            highlightColor = clay.highlightShadow,
                            shadowColor = clay.dropShadow,
                            cornerRadius = 16.dp,
                            elevation = 3.dp,
                            isDark = clay.isDark
                        )
                        .clip(RoundedCornerShape(16.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.img_empty_vault_1795518303904),
                        contentDescription = "Import ZIP project",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (totalProjectCount == 0) "No projects yet" else "Ready to launch",
                        style = MaterialTheme.typography.titleMedium,
                        color = clay.textPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = if (totalProjectCount == 0) {
                            strings.emptyProjectsHint
                        } else {
                            "Launch any project or add a ZIP"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = clay.textSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Spacer(modifier = Modifier.width(10.dp))
                ClayCapsuleButton(
                    onClick = onImportZipClick,
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.FolderZip,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(5.dp))
                    Text(strings.quickImport, style = MaterialTheme.typography.labelLarge)
                }
            }
        }
    }
}

@Composable
private fun ClayCompactStatsPanel(
    projectsCount: Int,
    favoritesCount: Int,
    categoriesCount: Int,
    storageText: String,
    labels: List<String> = listOf("Projects", "Favorites", "Categories", "Storage")
) {
    val clay = rememberClayPalette()
    ClayCard(
        containerColor = clay.surface,
        cornerRadius = 24.dp,
        elevation = 4.dp,
        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 12.dp),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("compact_stats_panel")
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            StatInlineColumn(
                value = "$projectsCount",
                label = labels.getOrElse(0) { "Projects" },
                modifier = Modifier.weight(1f)
            )
            StatsVerticalDivider()
            StatInlineColumn(
                value = "$favoritesCount",
                label = labels.getOrElse(1) { "Favorites" },
                modifier = Modifier.weight(1f)
            )
            StatsVerticalDivider()
            StatInlineColumn(
                value = "$categoriesCount",
                label = labels.getOrElse(2) { "Categories" },
                modifier = Modifier.weight(1f)
            )
            StatsVerticalDivider()
            StatInlineColumn(
                value = storageText,
                label = labels.getOrElse(3) { "Storage" },
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
private fun StatInlineColumn(
    value: String,
    label: String,
    modifier: Modifier = Modifier
) {
    val clay = rememberClayPalette()
    Column(
        modifier = modifier.padding(horizontal = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = value,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = clay.textPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = clay.textSecondary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun StatsVerticalDivider() {
    val clay = rememberClayPalette()
    Box(
        modifier = Modifier
            .width(1.dp)
            .height(26.dp)
            .background(clay.divider)
    )
}

@Composable
private fun QuickActionCircleItem(
    label: String,
    icon: ImageVector,
    containerColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    iconTint: Color? = null,
    showRunningDot: Boolean = false
) {
    val clay = rememberClayPalette()
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(contentAlignment = Alignment.TopEnd) {
            ClayCircularIconButton(
                onClick = onClick,
                icon = icon,
                contentDescription = label,
                size = 50.dp,
                containerColor = containerColor,
                iconTint = iconTint ?: clay.textPrimary
            )
            if (showRunningDot) {
                Box(
                    modifier = Modifier
                        .padding(2.dp)
                        .size(10.dp)
                        .clip(CircleShape)
                        .background(Color(0xFF16A34A))
                )
            }
        }
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = clay.textPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun RecentHorizontalClayTile(
    project: WebProjectEntity,
    preferences: WebNestPreferences,
    onTapProject: () -> Unit,
    onOpen: () -> Unit,
    onToggleFavorite: () -> Unit,
    onTogglePin: () -> Unit,
    onDuplicate: () -> Unit,
    onRename: () -> Unit,
    onEdit: () -> Unit,
    onShortcut: () -> Unit,
    onExportZip: () -> Unit,
    onDelete: () -> Unit
) {
    val clay = rememberClayPalette()
    val motion = LocalWebNestMotion.current
    var showMenu by remember { mutableStateOf(false) }

    Box {
        ClayCard(
            cornerRadius = 26.dp,
            elevation = 4.dp,
            flatTonal = motion.flatDenseRows,
            onClick = onTapProject,
            onLongClick = { showMenu = true },
            contentPadding = PaddingValues(14.dp),
            modifier = Modifier
                .width(150.dp)
                .testTag("recent_opened_tile_${project.id}")
        ) {
            ProjectAppIcon(
                project = project,
                iconShape = preferences.iconShape,
                sizeDp = 48,
                showBadges = preferences.showAppBadges
            )
            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = project.name,
                style = MaterialTheme.typography.titleSmall,
                color = clay.textPrimary,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "${project.category} • ${formatBytes(project.storageBytes, preferences.storageUnitMode)}",
                style = MaterialTheme.typography.labelSmall,
                color = clay.textSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }

        ProjectLongPressMenu(
            expanded = showMenu,
            isFavorite = project.isFavorite,
            isPinned = project.isPinned,
            onDismiss = { showMenu = false },
            onOpen = onOpen,
            onToggleFavorite = onToggleFavorite,
            onTogglePin = onTogglePin,
            onDuplicate = onDuplicate,
            onRename = onRename,
            onEdit = onEdit,
            onShortcut = onShortcut,
            onExportZip = onExportZip,
            onDelete = onDelete
        )
    }
}

@Composable
private fun DashboardProjectRow(
    project: WebProjectEntity,
    preferences: WebNestPreferences,
    subtitle: String,
    onTapProject: () -> Unit,
    onOpen: () -> Unit,
    onToggleFavorite: () -> Unit,
    onTogglePin: () -> Unit,
    onDuplicate: () -> Unit,
    onRename: () -> Unit,
    onEdit: () -> Unit,
    onShortcut: () -> Unit,
    onExportZip: () -> Unit,
    onDelete: () -> Unit
) {
    val clay = rememberClayPalette()
    var showMenu by remember { mutableStateOf(false) }

    Box {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clayPress(
                    clipShape = RoundedCornerShape(18.dp),
                    onLongClick = { showMenu = true },
                    onClick = onTapProject
                )
                .padding(vertical = 10.dp)
                .testTag("dashboard_app_card_${project.id}"),
            verticalAlignment = Alignment.CenterVertically
        ) {
            ProjectAppIcon(
                project = project,
                iconShape = preferences.iconShape,
                sizeDp = 46,
                showBadges = preferences.showAppBadges
            )

            Spacer(modifier = Modifier.width(14.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = project.name,
                    style = MaterialTheme.typography.titleMedium,
                    color = clay.textPrimary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = clay.textSecondary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }

            IconButton(
                onClick = { showMenu = true },
                modifier = Modifier.testTag("inspect_app_button_${project.id}")
            ) {
                Icon(
                    imageVector = Icons.Filled.MoreHoriz,
                    contentDescription = "Project actions",
                    tint = clay.textSecondary
                )
            }
        }

        ProjectLongPressMenu(
            expanded = showMenu,
            isFavorite = project.isFavorite,
            isPinned = project.isPinned,
            onDismiss = { showMenu = false },
            onOpen = onOpen,
            onToggleFavorite = onToggleFavorite,
            onTogglePin = onTogglePin,
            onDuplicate = onDuplicate,
            onRename = onRename,
            onEdit = onEdit,
            onShortcut = onShortcut,
            onExportZip = onExportZip,
            onDelete = onDelete
        )
    }
}
