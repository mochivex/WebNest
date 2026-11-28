package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CheckBox
import androidx.compose.material.icons.filled.CheckBoxOutlineBlank
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.CollectionsBookmark
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.DriveFileMove
import androidx.compose.material.icons.filled.FolderZip
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.Label
import androidx.compose.material.icons.filled.MoreHoriz
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.SearchOff
import androidx.compose.material.icons.filled.Sort
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.StarBorder
import androidx.compose.material.icons.filled.ViewAgenda
import androidx.compose.material.icons.filled.ViewList
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.DefaultProjectCategories
import com.example.data.LauncherLayoutMode
import com.example.data.ProjectCardSize
import com.example.data.SortOption
import com.example.data.WebNestPreferences
import com.example.data.WebProjectEntity
import com.example.ui.components.BalancedEmptyStateCard
import com.example.ui.components.ClayCapsuleButton
import com.example.ui.components.ClayCapsuleChip
import com.example.ui.components.ClayCard
import com.example.ui.components.ClayCircularIconButton
import com.example.ui.components.ClaySegmentedControl
import com.example.ui.components.ClaySunkenTextField
import com.example.ui.components.ProjectAppIcon
import com.example.ui.components.ProjectImageCache
import com.example.ui.components.ProjectLongPressMenu
import com.example.ui.components.SectionEmptyPlaceholder
import com.example.ui.components.clayPress
import com.example.ui.components.formatBytes
import com.example.ui.components.formatRelativeTime
import com.example.ui.components.rememberClayPalette
import com.example.ui.theme.LocalWebNestMotion
import com.example.ui.theme.LocalWebNestStrings

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ProjectsScreen(
    allProjects: List<WebProjectEntity>,
    filteredProjects: List<WebProjectEntity>,
    preferences: WebNestPreferences,
    searchQuery: String,
    selectedCategory: String,
    onlyFavorites: Boolean,
    sortOption: SortOption,
    totalStorageBytes: Long,
    onSearchQueryChange: (String) -> Unit,
    onSelectCategory: (String) -> Unit,
    onToggleFavoritesOnly: () -> Unit,
    onSelectSortOption: (SortOption) -> Unit,
    onCycleLayoutMode: (LauncherLayoutMode) -> Unit,
    onImportZipClick: () -> Unit,
    onNewProjectClick: () -> Unit,
    onOpenWorkspace: (WebProjectEntity) -> Unit,
    onLaunchProject: (WebProjectEntity) -> Unit,
    onInspectProject: (WebProjectEntity) -> Unit,
    onToggleFavorite: (WebProjectEntity) -> Unit,
    onCreateShortcut: (WebProjectEntity) -> Unit,
    onExportZip: (WebProjectEntity) -> Unit,
    onDeleteProject: (WebProjectEntity) -> Unit,
    trashCount: Int = 0,
    onOpenRecycleBin: () -> Unit = {},
    selectedCollection: String = "All",
    onSelectCollection: (String) -> Unit = {},
    onOpenCommandPalette: () -> Unit = {},
    onTogglePin: (WebProjectEntity) -> Unit = {},
    onDuplicateProject: (WebProjectEntity) -> Unit = {},
    onRenameProject: (WebProjectEntity) -> Unit = {},
    onMoveCustomOrder: (WebProjectEntity, Int) -> Unit = { _, _ -> },
    onBulkMoveCategory: (Set<String>, String) -> Unit = { _, _ -> },
    onBulkAddTag: (Set<String>, String) -> Unit = { _, _ -> },
    onBulkAddCollection: (Set<String>, String) -> Unit = { _, _ -> },
    onBulkExportZip: (Set<String>) -> Unit = {},
    onBulkDelete: (Set<String>) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val clay = rememberClayPalette()
    val strings = LocalWebNestStrings.current
    var showSortMenu by remember { mutableStateOf(false) }
    val savedGridState = rememberLazyGridState()
    val savedCardsState = rememberLazyListState()
    val savedCompactState = rememberLazyListState()
    val gridState = if (preferences.rememberProjectsScroll) savedGridState else remember(filteredProjects.size, selectedCategory, searchQuery) { LazyGridState() }
    val cardsListState = if (preferences.rememberProjectsScroll) savedCardsState else remember(filteredProjects.size, selectedCategory, searchQuery) { LazyListState() }
    val compactListState = if (preferences.rememberProjectsScroll) savedCompactState else remember(filteredProjects.size, selectedCategory, searchQuery) { LazyListState() }

    // Phase 4: Multi-select & bulk action state
    var multiSelectMode by remember { mutableStateOf(false) }
    var selectedIds by remember { mutableStateOf<Set<String>>(emptySet()) }
    var showBulkMoveDialog by remember { mutableStateOf(false) }
    var showBulkTagDialog by remember { mutableStateOf(false) }
    var showBulkCollectionDialog by remember { mutableStateOf(false) }
    var showBulkDeleteConfirm by remember { mutableStateOf(false) }
    var bulkTagInput by remember { mutableStateOf("") }
    var bulkCollectionInput by remember { mutableStateOf("") }

    BackHandler(enabled = multiSelectMode) {
        multiSelectMode = false
        selectedIds = emptySet()
    }

    val collectionsList = remember(allProjects) {
        allProjects.flatMap { it.collections.split(',') }
            .map { it.trim() }
            .filter { it.isNotBlank() }
            .distinctBy { it.lowercase() }
            .sorted()
    }

    fun toggleSelection(project: WebProjectEntity) {
        selectedIds = if (project.id in selectedIds) selectedIds - project.id else selectedIds + project.id
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp)
            .testTag("projects_screen")
    ) {
        Spacer(modifier = Modifier.height(16.dp))

        // Header Row
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = if (multiSelectMode) "${selectedIds.size} Selected" else strings.allProjectsTitle,
                    style = MaterialTheme.typography.displayLarge,
                    color = clay.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "${allProjects.size} ${strings.statsProjects} • ${formatBytes(totalStorageBytes, preferences.storageUnitMode)}",
                    style = MaterialTheme.typography.bodySmall,
                    color = clay.textSecondary
                )
            }

            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                ClayCircularIconButton(
                    onClick = onOpenCommandPalette,
                    icon = Icons.Filled.Search,
                    contentDescription = "Command palette",
                    size = 40.dp,
                    modifier = Modifier.testTag("projects_command_palette_button")
                )

                ClayCapsuleButton(
                    onClick = onOpenRecycleBin,
                    containerColor = if (trashCount > 0) clay.rose else clay.surface,
                    contentColor = clay.textPrimary,
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                    modifier = Modifier.testTag("projects_recycle_bin_button")
                ) {
                    Icon(Icons.Filled.DeleteOutline, contentDescription = "Recycle Bin", modifier = Modifier.size(16.dp))
                    if (trashCount > 0) {
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("$trashCount", style = MaterialTheme.typography.labelMedium)
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        // Sunken Clay Search Bar
        ClaySunkenTextField(
            value = searchQuery,
            onValueChange = onSearchQueryChange,
            placeholder = "Search projects, tags, collections...",
            leadingIcon = {
                Icon(
                    imageVector = Icons.Filled.Search,
                    contentDescription = "Search",
                    tint = clay.textSecondary,
                    modifier = Modifier.size(20.dp)
                )
            },
            trailingIcon = if (searchQuery.isNotEmpty()) {
                {
                    IconButton(
                        onClick = { onSearchQueryChange("") },
                        modifier = Modifier.size(28.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Clear,
                            contentDescription = "Clear search",
                            tint = clay.textSecondary,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            } else null,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("projects_search_input")
        )

        Spacer(modifier = Modifier.height(12.dp))

        // View Mode Segmented Control + Select Mode + Sort Menu
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            ClaySegmentedControl(
                items = LauncherLayoutMode.entries,
                selectedItem = preferences.launcherLayoutMode,
                onSelect = onCycleLayoutMode,
                labelProvider = { it.label },
                iconProvider = { mode ->
                    when (mode) {
                        LauncherLayoutMode.APP_GRID -> Icons.Filled.GridView
                        LauncherLayoutMode.SHOWCASE_CARDS -> Icons.Filled.ViewAgenda
                        LauncherLayoutMode.COMPACT_DOCK -> Icons.Filled.ViewList
                    }
                }
            )

            Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (allProjects.isNotEmpty()) {
                    ClayCapsuleChip(
                        selected = multiSelectMode,
                        onClick = {
                            multiSelectMode = !multiSelectMode
                            if (!multiSelectMode) selectedIds = emptySet()
                        },
                        label = if (multiSelectMode) "Done" else "Select",
                        leadingIcon = if (multiSelectMode) Icons.Filled.CheckBox else Icons.Filled.CheckBoxOutlineBlank,
                        selectedColor = clay.mint,
                        selectedContentColor = clay.textPrimary,
                        modifier = Modifier.testTag("projects_multiselect_toggle")
                    )
                }

                Box {
                    ClayCapsuleChip(
                        selected = false,
                        onClick = { showSortMenu = true },
                        label = sortOption.label,
                        leadingIcon = Icons.Filled.Sort,
                        modifier = Modifier.testTag("projects_sort_button")
                    )

                    DropdownMenu(
                        expanded = showSortMenu,
                        onDismissRequest = { showSortMenu = false },
                        containerColor = clay.surface,
                        shape = RoundedCornerShape(20.dp)
                    ) {
                        SortOption.entries.forEach { option ->
                            DropdownMenuItem(
                                text = { Text(option.label, color = clay.textPrimary) },
                                onClick = {
                                    onSelectSortOption(option)
                                    showSortMenu = false
                                }
                            )
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        // Category & Favorites Clay Capsule Chips
        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            contentPadding = PaddingValues(vertical = 4.dp)
        ) {
            item(key = "chip_favorites", contentType = "filter_chip") {
                ClayCapsuleChip(
                    selected = onlyFavorites,
                    onClick = onToggleFavoritesOnly,
                    label = "Favorites",
                    leadingIcon = if (onlyFavorites) Icons.Filled.Star else Icons.Filled.StarBorder,
                    selectedColor = clay.sand,
                    selectedContentColor = clay.textPrimary,
                    modifier = Modifier.testTag("projects_favorites_chip")
                )
            }
            items(
                items = DefaultProjectCategories,
                key = { "cat_$it" },
                contentType = { "filter_chip" }
            ) { category ->
                ClayCapsuleChip(
                    selected = selectedCategory.equals(category, ignoreCase = true),
                    onClick = { onSelectCategory(category) },
                    label = category,
                    selectedColor = clay.periwinkle,
                    selectedContentColor = clay.textPrimary
                )
            }
        }

        // Dynamic Collections Row (shown when user has assigned any collections)
        if (collectionsList.isNotEmpty()) {
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                contentPadding = PaddingValues(vertical = 4.dp)
            ) {
                item(key = "col_all", contentType = "collection_chip") {
                    ClayCapsuleChip(
                        selected = selectedCollection.equals("All", ignoreCase = true),
                        onClick = { onSelectCollection("All") },
                        label = "All Collections",
                        leadingIcon = Icons.Filled.CollectionsBookmark,
                        selectedColor = clay.lilac,
                        selectedContentColor = clay.textPrimary
                    )
                }
                items(
                    items = collectionsList,
                    key = { "col_$it" },
                    contentType = { "collection_chip" }
                ) { col ->
                    ClayCapsuleChip(
                        selected = selectedCollection.equals(col, ignoreCase = true),
                        onClick = { onSelectCollection(col) },
                        label = col,
                        selectedColor = clay.lilac,
                        selectedContentColor = clay.textPrimary
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        // Content Area
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
        ) {
            if (allProjects.isEmpty()) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .padding(bottom = 92.dp)
                ) {
                    BalancedEmptyStateCard(onImportZipClick = onImportZipClick)
                }
            } else if (filteredProjects.isEmpty()) {
                Column(
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.padding(top = 8.dp)
                ) {
                    SectionEmptyPlaceholder(
                        icon = Icons.Filled.SearchOff,
                        message = "No projects match your current search or filters",
                        badgeColor = clay.peach
                    )
                    ClayCapsuleButton(
                        onClick = {
                            onSearchQueryChange("")
                            onSelectCategory("All")
                            onSelectCollection("All")
                            if (onlyFavorites) onToggleFavoritesOnly()
                        },
                        containerColor = clay.periwinkle,
                        contentColor = clay.textPrimary
                    ) {
                        Text("Clear filters", style = MaterialTheme.typography.labelLarge)
                    }
                }
            } else {
                val showCustomReorder = sortOption == SortOption.CUSTOM && !multiSelectMode
                val bottomPad = if (multiSelectMode) 152.dp else 92.dp

                when (preferences.launcherLayoutMode) {
                    LauncherLayoutMode.APP_GRID -> {
                        LazyVerticalGrid(
                            state = gridState,
                            columns = GridCells.Fixed(preferences.gridColumns.coerceIn(2, 5)),
                            contentPadding = PaddingValues(top = 6.dp, bottom = bottomPad),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            verticalArrangement = Arrangement.spacedBy(14.dp),
                            modifier = Modifier.fillMaxSize()
                        ) {
                            items(
                                items = filteredProjects,
                                key = { "grid_${it.id}" },
                                contentType = { "grid_project" }
                            ) { project ->
                                val isSel = project.id in selectedIds
                                ClayGridProjectTile(
                                    project = project,
                                    preferences = preferences,
                                    multiSelectMode = multiSelectMode,
                                    isSelected = isSel,
                                    showCustomReorder = showCustomReorder,
                                    onTapProject = {
                                        if (multiSelectMode) toggleSelection(project)
                                        else onOpenWorkspace(project)
                                    },
                                    onOpen = { onLaunchProject(project) },
                                    onToggleFavorite = { onToggleFavorite(project) },
                                    onTogglePin = { onTogglePin(project) },
                                    onDuplicate = { onDuplicateProject(project) },
                                    onRename = { onRenameProject(project) },
                                    onEdit = { onInspectProject(project) },
                                    onShortcut = { onCreateShortcut(project) },
                                    onExportZip = { onExportZip(project) },
                                    onDelete = { onDeleteProject(project) },
                                    onMoveUp = { onMoveCustomOrder(project, -1) },
                                    onMoveDown = { onMoveCustomOrder(project, 1) }
                                )
                            }
                        }
                    }

                    LauncherLayoutMode.SHOWCASE_CARDS -> {
                        val grouped = remember(filteredProjects, preferences.groupProjectsByCategory) {
                            if (preferences.groupProjectsByCategory) {
                                filteredProjects.groupBy { it.category.ifBlank { "General" } }.toSortedMap()
                            } else {
                                mapOf("" to filteredProjects)
                            }
                        }
                        LazyColumn(
                            state = cardsListState,
                            contentPadding = PaddingValues(top = 6.dp, bottom = bottomPad),
                            verticalArrangement = Arrangement.spacedBy(14.dp),
                            modifier = Modifier.fillMaxSize()
                        ) {
                            grouped.forEach { (groupName, groupProjects) ->
                                if (groupName.isNotEmpty()) {
                                    item(key = "grp_card_$groupName", contentType = "group_header") {
                                        Text(
                                            text = "$groupName (${groupProjects.size})",
                                            style = MaterialTheme.typography.titleSmall,
                                            color = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.padding(top = 6.dp, start = 4.dp)
                                        )
                                    }
                                }
                                items(
                                    items = groupProjects,
                                    key = { "card_${it.id}" },
                                    contentType = { "showcase_card" }
                                ) { project ->
                                    val isSel = project.id in selectedIds
                                    ClayShowcaseProjectCard(
                                        project = project,
                                        preferences = preferences,
                                        multiSelectMode = multiSelectMode,
                                        isSelected = isSel,
                                        showCustomReorder = showCustomReorder,
                                        onTapProject = {
                                            if (multiSelectMode) toggleSelection(project)
                                            else onOpenWorkspace(project)
                                        },
                                        onOpen = { onLaunchProject(project) },
                                        onToggleFavorite = { onToggleFavorite(project) },
                                        onTogglePin = { onTogglePin(project) },
                                        onDuplicate = { onDuplicateProject(project) },
                                        onRename = { onRenameProject(project) },
                                        onEdit = { onInspectProject(project) },
                                        onShortcut = { onCreateShortcut(project) },
                                        onExportZip = { onExportZip(project) },
                                        onDelete = { onDeleteProject(project) },
                                        onMoveUp = { onMoveCustomOrder(project, -1) },
                                        onMoveDown = { onMoveCustomOrder(project, 1) }
                                    )
                                }
                            }
                        }
                    }

                    LauncherLayoutMode.COMPACT_DOCK -> {
                        val grouped = remember(filteredProjects, preferences.groupProjectsByCategory) {
                            if (preferences.groupProjectsByCategory) {
                                filteredProjects.groupBy { it.category.ifBlank { "General" } }.toSortedMap()
                            } else {
                                mapOf("" to filteredProjects)
                            }
                        }
                        LazyColumn(
                            state = compactListState,
                            contentPadding = PaddingValues(top = 6.dp, bottom = bottomPad),
                            modifier = Modifier.fillMaxSize()
                        ) {
                            grouped.forEach { (groupName, groupProjects) ->
                                if (groupName.isNotEmpty()) {
                                    item(key = "grp_list_$groupName", contentType = "group_header") {
                                        Text(
                                            text = "$groupName (${groupProjects.size})",
                                            style = MaterialTheme.typography.titleSmall,
                                            color = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.padding(top = 10.dp, bottom = 4.dp, start = 6.dp)
                                        )
                                    }
                                }
                                items(
                                    items = groupProjects,
                                    key = { "list_${it.id}" },
                                    contentType = { "compact_row" }
                                ) { project ->
                                    val isSel = project.id in selectedIds
                                    CompactProjectListRow(
                                        project = project,
                                        preferences = preferences,
                                        multiSelectMode = multiSelectMode,
                                        isSelected = isSel,
                                        showCustomReorder = showCustomReorder,
                                        onTapProject = {
                                            if (multiSelectMode) toggleSelection(project)
                                            else onOpenWorkspace(project)
                                        },
                                        onOpen = { onLaunchProject(project) },
                                        onToggleFavorite = { onToggleFavorite(project) },
                                        onTogglePin = { onTogglePin(project) },
                                        onDuplicate = { onDuplicateProject(project) },
                                        onRename = { onRenameProject(project) },
                                        onEdit = { onInspectProject(project) },
                                        onShortcut = { onCreateShortcut(project) },
                                        onExportZip = { onExportZip(project) },
                                        onDelete = { onDeleteProject(project) },
                                        onMoveUp = { onMoveCustomOrder(project, -1) },
                                        onMoveDown = { onMoveCustomOrder(project, 1) }
                                    )
                                    HorizontalDivider(color = clay.divider)
                                }
                            }
                        }
                    }
                }
            }

            // Bulk Actions Floating Soft Clay Bar
            if (multiSelectMode) {
                ClayCard(
                    containerColor = clay.surface,
                    cornerRadius = 26.dp,
                    elevation = 8.dp,
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                        .padding(bottom = 76.dp)
                        .testTag("bulk_actions_bar")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        ClayCapsuleChip(
                            selected = selectedIds.size == filteredProjects.size && filteredProjects.isNotEmpty(),
                            onClick = {
                                selectedIds = if (selectedIds.size == filteredProjects.size) {
                                    emptySet()
                                } else {
                                    filteredProjects.map { it.id }.toSet()
                                }
                            },
                            label = if (selectedIds.size == filteredProjects.size && filteredProjects.isNotEmpty()) "None" else "All"
                        )
                        ClayCapsuleChip(
                            selected = false,
                            onClick = { if (selectedIds.isNotEmpty()) showBulkMoveDialog = true },
                            label = "Move",
                            leadingIcon = Icons.Filled.DriveFileMove
                        )
                        ClayCapsuleChip(
                            selected = false,
                            onClick = { if (selectedIds.isNotEmpty()) showBulkTagDialog = true },
                            label = "Tag",
                            leadingIcon = Icons.Filled.Label
                        )
                        ClayCapsuleChip(
                            selected = false,
                            onClick = { if (selectedIds.isNotEmpty()) showBulkCollectionDialog = true },
                            label = "Collection",
                            leadingIcon = Icons.Filled.CollectionsBookmark
                        )
                        ClayCapsuleChip(
                            selected = false,
                            onClick = {
                                if (selectedIds.isNotEmpty()) {
                                    onBulkExportZip(selectedIds)
                                }
                            },
                            label = "Export",
                            leadingIcon = Icons.Filled.FolderZip
                        )
                        ClayCapsuleChip(
                            selected = false,
                            onClick = { if (selectedIds.isNotEmpty()) showBulkDeleteConfirm = true },
                            label = "Delete",
                            leadingIcon = Icons.Filled.DeleteOutline,
                            selectedColor = clay.rose
                        )
                    }
                }
            }
        }
    }

    if (showBulkMoveDialog) {
        AlertDialog(
            onDismissRequest = { showBulkMoveDialog = false },
            containerColor = clay.surface,
            shape = RoundedCornerShape(28.dp),
            title = { Text("Move ${selectedIds.size} Projects to Category", color = clay.textPrimary) },
            text = {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    DefaultProjectCategories.filter { it != "All" }.forEach { cat ->
                        ClayCapsuleChip(
                            selected = false,
                            onClick = {
                                onBulkMoveCategory(selectedIds, cat)
                                showBulkMoveDialog = false
                                multiSelectMode = false
                                selectedIds = emptySet()
                            },
                            label = cat
                        )
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showBulkMoveDialog = false }) { Text("Cancel") }
            }
        )
    }

    if (showBulkTagDialog) {
        AlertDialog(
            onDismissRequest = { showBulkTagDialog = false },
            containerColor = clay.surface,
            shape = RoundedCornerShape(28.dp),
            title = { Text("Add Tag to ${selectedIds.size} Projects", color = clay.textPrimary) },
            text = {
                ClaySunkenTextField(
                    value = bulkTagInput,
                    onValueChange = { bulkTagInput = it },
                    placeholder = "e.g. responsive, game, demo",
                    cornerRadius = 18.dp,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                ClayCapsuleButton(
                    onClick = {
                        onBulkAddTag(selectedIds, bulkTagInput)
                        bulkTagInput = ""
                        showBulkTagDialog = false
                        multiSelectMode = false
                        selectedIds = emptySet()
                    },
                    enabled = bulkTagInput.isNotBlank(),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp)
                ) { Text("Apply Tag") }
            },
            dismissButton = {
                TextButton(onClick = { showBulkTagDialog = false }) { Text("Cancel") }
            }
        )
    }

    if (showBulkCollectionDialog) {
        AlertDialog(
            onDismissRequest = { showBulkCollectionDialog = false },
            containerColor = clay.surface,
            shape = RoundedCornerShape(28.dp),
            title = { Text("Add ${selectedIds.size} Projects to Collection", color = clay.textPrimary) },
            text = {
                ClaySunkenTextField(
                    value = bulkCollectionInput,
                    onValueChange = { bulkCollectionInput = it },
                    placeholder = "e.g. Client Work, Arcade, Prototypes",
                    cornerRadius = 18.dp,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                ClayCapsuleButton(
                    onClick = {
                        onBulkAddCollection(selectedIds, bulkCollectionInput)
                        bulkCollectionInput = ""
                        showBulkCollectionDialog = false
                        multiSelectMode = false
                        selectedIds = emptySet()
                    },
                    enabled = bulkCollectionInput.isNotBlank(),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp)
                ) { Text("Add Collection") }
            },
            dismissButton = {
                TextButton(onClick = { showBulkCollectionDialog = false }) { Text("Cancel") }
            }
        )
    }

    if (showBulkDeleteConfirm) {
        AlertDialog(
            onDismissRequest = { showBulkDeleteConfirm = false },
            containerColor = clay.surface,
            shape = RoundedCornerShape(28.dp),
            title = { Text("Move ${selectedIds.size} Projects to Recycle Bin?", color = clay.textPrimary) },
            text = {
                Text(
                    "Deleted projects remain in the Recycle Bin for 30 days and can be restored anytime.",
                    color = clay.textSecondary
                )
            },
            confirmButton = {
                ClayCapsuleButton(
                    onClick = {
                        onBulkDelete(selectedIds)
                        showBulkDeleteConfirm = false
                        multiSelectMode = false
                        selectedIds = emptySet()
                    },
                    containerColor = clay.rose,
                    contentColor = MaterialTheme.colorScheme.error,
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp)
                ) { Text("Delete") }
            },
            dismissButton = {
                TextButton(onClick = { showBulkDeleteConfirm = false }) { Text("Cancel") }
            }
        )
    }
}

@Composable
private fun ClayGridProjectTile(
    project: WebProjectEntity,
    preferences: WebNestPreferences,
    multiSelectMode: Boolean,
    isSelected: Boolean,
    showCustomReorder: Boolean,
    onTapProject: () -> Unit,
    onOpen: () -> Unit,
    onToggleFavorite: () -> Unit,
    onTogglePin: () -> Unit,
    onDuplicate: () -> Unit,
    onRename: () -> Unit,
    onEdit: () -> Unit,
    onShortcut: () -> Unit,
    onExportZip: () -> Unit,
    onDelete: () -> Unit,
    onMoveUp: () -> Unit,
    onMoveDown: () -> Unit
) {
    val clay = rememberClayPalette()
    val motion = LocalWebNestMotion.current
    var showMenu by remember { mutableStateOf(false) }

    val vPad = when (preferences.projectCardSize) {
        ProjectCardSize.COMPACT -> 8.dp
        ProjectCardSize.MEDIUM -> 14.dp
        ProjectCardSize.LARGE -> 18.dp
    }
    val metaParts = remember(project, preferences.showProjectCategory, preferences.showProjectSize, preferences.storageUnitMode) {
        buildList {
            if (preferences.showProjectCategory) add(project.category)
            if (preferences.showProjectSize) add(formatBytes(project.storageBytes, preferences.storageUnitMode))
        }.joinToString(" • ")
    }

    Box {
        ClayCard(
            containerColor = if (isSelected) clay.mint else null,
            cornerRadius = 28.dp,
            elevation = 5.dp,
            flatTonal = motion.flatDenseRows,
            onClick = onTapProject,
            onLongClick = { if (!multiSelectMode) showMenu = true },
            contentPadding = PaddingValues(vertical = vPad, horizontal = 10.dp),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("launcher_grid_item_${project.id}")
        ) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Box {
                    ProjectAppIcon(
                        project = project,
                        iconShape = preferences.iconShape,
                        sizeDp = preferences.iconSize.sizeDp,
                        showBadges = preferences.showAppBadges
                    )
                    if (multiSelectMode) {
                        Icon(
                            imageVector = if (isSelected) Icons.Filled.CheckCircle else Icons.Filled.CheckBoxOutlineBlank,
                            contentDescription = null,
                            tint = if (isSelected) MaterialTheme.colorScheme.primary else clay.textSecondary,
                            modifier = Modifier
                                .align(Alignment.BottomEnd)
                                .size(20.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(if (preferences.projectCardSize == ProjectCardSize.COMPACT) 6.dp else 10.dp))

                Text(
                    text = project.name,
                    style = MaterialTheme.typography.titleSmall,
                    color = clay.textPrimary,
                    textAlign = TextAlign.Center,
                    maxLines = if (preferences.projectCardSize == ProjectCardSize.COMPACT) 1 else 2,
                    overflow = TextOverflow.Ellipsis
                )

                if (metaParts.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(4.dp))

                    Text(
                        text = metaParts,
                        style = MaterialTheme.typography.labelSmall,
                        color = clay.textSecondary,
                        textAlign = TextAlign.Center,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                if (showCustomReorder) {
                    Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                        IconButton(onClick = onMoveUp, modifier = Modifier.size(28.dp)) {
                            Icon(Icons.Filled.KeyboardArrowUp, contentDescription = "Move up", modifier = Modifier.size(18.dp))
                        }
                        IconButton(onClick = onMoveDown, modifier = Modifier.size(28.dp)) {
                            Icon(Icons.Filled.KeyboardArrowDown, contentDescription = "Move down", modifier = Modifier.size(18.dp))
                        }
                    }
                }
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

@Composable
private fun ClayShowcaseProjectCard(
    project: WebProjectEntity,
    preferences: WebNestPreferences,
    multiSelectMode: Boolean,
    isSelected: Boolean,
    showCustomReorder: Boolean,
    onTapProject: () -> Unit,
    onOpen: () -> Unit,
    onToggleFavorite: () -> Unit,
    onTogglePin: () -> Unit,
    onDuplicate: () -> Unit,
    onRename: () -> Unit,
    onEdit: () -> Unit,
    onShortcut: () -> Unit,
    onExportZip: () -> Unit,
    onDelete: () -> Unit,
    onMoveUp: () -> Unit,
    onMoveDown: () -> Unit
) {
    val clay = rememberClayPalette()
    val motion = LocalWebNestMotion.current
    val density = LocalDensity.current
    val coverReqWidth = remember(density.density) { with(density) { 360.dp.roundToPx() } }
    val coverReqHeight = remember(density.density) { with(density) { 120.dp.roundToPx() } }
    val coverBitmap by produceState<ImageBitmap?>(
        initialValue = null,
        key1 = project.id,
        key2 = project.coverImagePath,
        key3 = project.updatedAt
    ) {
        value = ProjectImageCache.loadProjectCover(
            projectId = project.id,
            coverImagePath = project.coverImagePath,
            updatedAt = project.updatedAt,
            reqWidthPx = coverReqWidth,
            reqHeightPx = coverReqHeight
        )
    }
    var showMenu by remember { mutableStateOf(false) }

    val coverHeight = when (preferences.projectCardSize) {
        ProjectCardSize.COMPACT -> 84.dp
        ProjectCardSize.MEDIUM -> 120.dp
        ProjectCardSize.LARGE -> 156.dp
    }
    val cardPad = when (preferences.projectCardSize) {
        ProjectCardSize.COMPACT -> 12.dp
        ProjectCardSize.MEDIUM -> 16.dp
        ProjectCardSize.LARGE -> 20.dp
    }
    val metaLine = remember(
        project,
        preferences.showProjectCategory,
        preferences.showProjectSize,
        preferences.showProjectLastOpened,
        preferences.storageUnitMode,
        preferences.dateFormatStyle
    ) {
        buildList {
            if (preferences.showProjectCategory) add(project.category)
            if (preferences.showProjectSize) add(formatBytes(project.storageBytes, preferences.storageUnitMode))
            if (preferences.showProjectLastOpened) add(formatRelativeTime(project.lastOpenedAt, preferences.dateFormatStyle))
        }.joinToString(" • ")
    }

    Box {
        ClayCard(
            containerColor = if (isSelected) clay.mint else null,
            cornerRadius = 28.dp,
            elevation = 6.dp,
            flatTonal = motion.flatDenseRows,
            onClick = onTapProject,
            onLongClick = { if (!multiSelectMode) showMenu = true },
            contentPadding = PaddingValues(0.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            val loadedCover = coverBitmap
            if (loadedCover != null) {
                Image(
                    bitmap = loadedCover,
                    contentDescription = project.name,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(coverHeight)
                )
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(cardPad),
                verticalAlignment = Alignment.CenterVertically
            ) {
                ProjectAppIcon(
                    project = project,
                    iconShape = preferences.iconShape,
                    sizeDp = if (preferences.projectCardSize == ProjectCardSize.COMPACT) 44 else 52,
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
                    if (metaLine.isNotEmpty()) {
                        Spacer(modifier = Modifier.height(3.dp))
                        Text(
                            text = metaLine,
                            style = MaterialTheme.typography.bodySmall,
                            color = clay.textSecondary,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                if (multiSelectMode) {
                    Icon(
                        imageVector = if (isSelected) Icons.Filled.CheckCircle else Icons.Filled.CheckBoxOutlineBlank,
                        contentDescription = null,
                        tint = if (isSelected) MaterialTheme.colorScheme.primary else clay.textSecondary
                    )
                } else {
                    if (showCustomReorder) {
                        IconButton(onClick = onMoveUp) {
                            Icon(Icons.Filled.KeyboardArrowUp, contentDescription = "Move up", tint = clay.textSecondary)
                        }
                        IconButton(onClick = onMoveDown) {
                            Icon(Icons.Filled.KeyboardArrowDown, contentDescription = "Move down", tint = clay.textSecondary)
                        }
                    }

                    IconButton(onClick = onToggleFavorite) {
                        Icon(
                            imageVector = if (project.isFavorite) Icons.Filled.Star else Icons.Filled.StarBorder,
                            contentDescription = "Favorite",
                            tint = if (project.isFavorite) Color(0xFFD97706) else clay.textSecondary
                        )
                    }

                    IconButton(onClick = { showMenu = true }) {
                        Icon(
                            imageVector = Icons.Filled.MoreHoriz,
                            contentDescription = "Project menu",
                            tint = clay.textSecondary
                        )
                    }
                }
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

@Composable
private fun CompactProjectListRow(
    project: WebProjectEntity,
    preferences: WebNestPreferences,
    multiSelectMode: Boolean,
    isSelected: Boolean,
    showCustomReorder: Boolean,
    onTapProject: () -> Unit,
    onOpen: () -> Unit,
    onToggleFavorite: () -> Unit,
    onTogglePin: () -> Unit,
    onDuplicate: () -> Unit,
    onRename: () -> Unit,
    onEdit: () -> Unit,
    onShortcut: () -> Unit,
    onExportZip: () -> Unit,
    onDelete: () -> Unit,
    onMoveUp: () -> Unit,
    onMoveDown: () -> Unit
) {
    val clay = rememberClayPalette()
    var showMenu by remember { mutableStateOf(false) }

    val rowVPad = when (preferences.projectCardSize) {
        ProjectCardSize.COMPACT -> 8.dp
        ProjectCardSize.MEDIUM -> 12.dp
        ProjectCardSize.LARGE -> 16.dp
    }
    val rowMeta = remember(
        project,
        preferences.showProjectCategory,
        preferences.showProjectSize,
        preferences.showProjectLastOpened,
        preferences.storageUnitMode,
        preferences.dateFormatStyle
    ) {
        buildList {
            if (preferences.showProjectCategory) add(project.category)
            if (preferences.showProjectSize) add(formatBytes(project.storageBytes, preferences.storageUnitMode))
            if (preferences.showProjectLastOpened) add(formatRelativeTime(project.lastOpenedAt, preferences.dateFormatStyle))
            add("${project.fileCount} files")
        }.joinToString(" • ")
    }

    Box {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(if (isSelected) clay.mint.copy(alpha = 0.55f) else Color.Transparent, RoundedCornerShape(18.dp))
                .clayPress(
                    clipShape = RoundedCornerShape(18.dp),
                    onLongClick = { if (!multiSelectMode) showMenu = true },
                    onClick = onTapProject
                )
                .padding(vertical = rowVPad, horizontal = 6.dp)
                .testTag("library_project_card_${project.id}"),
            verticalAlignment = Alignment.CenterVertically
        ) {
            ProjectAppIcon(
                project = project,
                iconShape = preferences.iconShape,
                sizeDp = if (preferences.projectCardSize == ProjectCardSize.COMPACT) 40 else 46,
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
                    text = rowMeta,
                    style = MaterialTheme.typography.bodySmall,
                    color = clay.textSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            if (multiSelectMode) {
                Icon(
                    imageVector = if (isSelected) Icons.Filled.CheckCircle else Icons.Filled.CheckBoxOutlineBlank,
                    contentDescription = null,
                    tint = if (isSelected) MaterialTheme.colorScheme.primary else clay.textSecondary,
                    modifier = Modifier.padding(end = 6.dp)
                )
            } else {
                if (showCustomReorder) {
                    IconButton(onClick = onMoveUp) {
                        Icon(Icons.Filled.KeyboardArrowUp, contentDescription = "Move up", tint = clay.textSecondary)
                    }
                    IconButton(onClick = onMoveDown) {
                        Icon(Icons.Filled.KeyboardArrowDown, contentDescription = "Move down", tint = clay.textSecondary)
                    }
                }

                IconButton(onClick = onToggleFavorite) {
                    Icon(
                        imageVector = if (project.isFavorite) Icons.Filled.Star else Icons.Filled.StarBorder,
                        contentDescription = "Favorite",
                        tint = if (project.isFavorite) Color(0xFFD97706) else clay.textSecondary
                    )
                }

                IconButton(onClick = { showMenu = true }) {
                    Icon(
                        imageVector = Icons.Filled.MoreHoriz,
                        contentDescription = "Actions",
                        tint = clay.textSecondary
                    )
                }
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
