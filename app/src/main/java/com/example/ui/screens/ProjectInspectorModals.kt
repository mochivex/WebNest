package com.example.ui.screens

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
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddToHomeScreen
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.FolderZip
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.AppIconShape
import com.example.data.DefaultProjectCategories
import com.example.data.ProjectOrientation
import com.example.data.WebProjectEntity
import com.example.engine.ProjectFileInfo
import com.example.ui.components.AvailableProjectIcons
import com.example.ui.components.ClayCapsuleButton
import com.example.ui.components.ClayCapsuleChip
import com.example.ui.components.ClayCard
import com.example.ui.components.ClaySunkenTextField
import com.example.ui.components.ClayToggleRow
import com.example.ui.components.ProjectAppIcon
import com.example.ui.components.clayRaised
import com.example.ui.components.formatBytes
import com.example.ui.components.rememberClayPalette
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.ProjectPaletteColors
import com.example.ui.theme.parseHexColor

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun ProjectInspectorSheet(
    project: WebProjectEntity,
    htmlPages: List<String>,
    projectFiles: List<ProjectFileInfo>,
    detectedCdnLinks: List<String>,
    iconShape: AppIconShape,
    onDismiss: () -> Unit,
    onSave: (WebProjectEntity) -> Unit,
    onPickCustomIcon: () -> Unit,
    onPickCustomCover: () -> Unit,
    onReplaceFromZip: () -> Unit,
    onExportToZip: () -> Unit,
    onAddHomeShortcut: () -> Unit,
    onClearSiteData: () -> Unit,
    onLaunchProject: () -> Unit,
    onDeleteProject: () -> Unit,
    onAutoDetectFavicon: () -> Unit = {},
    onUseLetterIcon: () -> Unit = {},
    onDuplicateProject: () -> Unit = {}
) {
    val clay = rememberClayPalette()
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    var name by remember(project.id) { mutableStateOf(project.name) }
    var description by remember(project.id) { mutableStateOf(project.description) }
    var category by remember(project.id) { mutableStateOf(project.category) }
    var tags by remember(project.id, project.tags) { mutableStateOf(project.tags) }
    var collections by remember(project.id, project.collections) { mutableStateOf(project.collections) }
    var isPinned by remember(project.id, project.isPinned) { mutableStateOf(project.isPinned) }
    var versionName by remember(project.id) { mutableStateOf(project.versionName) }
    var entryHtmlPath by remember(project.id) { mutableStateOf(project.entryHtmlPath) }
    var iconKey by remember(project.id) { mutableStateOf(project.iconKey) }
    var accentHex by remember(project.id) { mutableStateOf(project.accentColorHex) }
    var isFavorite by remember(project.id) { mutableStateOf(project.isFavorite) }
    var isProtected by remember(project.id) { mutableStateOf(project.isProtected) }
    var enableJs by remember(project.id) { mutableStateOf(project.enableJavaScript) }
    var enableDomStorage by remember(project.id) { mutableStateOf(project.enableDomStorage) }
    var immersiveFullScreen by remember(project.id) { mutableStateOf(project.immersiveFullScreen) }
    var viewportDesktop by remember(project.id) { mutableStateOf(project.viewportDesktopMode) }
    var orientationLock by remember(project.id) { mutableStateOf(project.orientationLock) }
    var keepScreenOn by remember(project.id) { mutableStateOf(project.keepScreenOn) }
    var showFileTree by remember { mutableStateOf(false) }

    val previewEntity = project.copy(
        name = name,
        description = description,
        category = category,
        tags = tags,
        collections = collections,
        isPinned = isPinned,
        versionName = versionName,
        entryHtmlPath = entryHtmlPath,
        iconKey = iconKey,
        accentColorHex = accentHex,
        isFavorite = isFavorite,
        isProtected = isProtected,
        enableJavaScript = enableJs,
        enableDomStorage = enableDomStorage,
        immersiveFullScreen = immersiveFullScreen,
        viewportDesktopMode = viewportDesktop,
        orientationLock = orientationLock,
        keepScreenOn = keepScreenOn
    )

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
                .padding(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Top Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    ProjectAppIcon(
                        project = previewEntity,
                        iconShape = iconShape,
                        sizeDp = 58
                    )
                    Spacer(modifier = Modifier.width(14.dp))
                    Column {
                        Text(
                            text = name.ifBlank { "Untitled" },
                            style = MaterialTheme.typography.titleLarge,
                            color = clay.textPrimary
                        )
                        Text(
                            text = "${project.fileCount} files • ${formatBytes(project.storageBytes)}",
                            style = MaterialTheme.typography.bodySmall,
                            color = clay.textSecondary
                        )
                    }
                }

                ClayCapsuleButton(
                    onClick = {
                        onSave(previewEntity)
                        onLaunchProject()
                    },
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp)
                ) {
                    Icon(Icons.Filled.PlayArrow, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Open", style = MaterialTheme.typography.labelLarge)
                }
            }

            // Offline Check Warning if external CDN links exist
            if (detectedCdnLinks.isNotEmpty()) {
                ClayCard(
                    containerColor = clay.rose,
                    cornerRadius = 22.dp,
                    elevation = 4.dp,
                    contentPadding = PaddingValues(14.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Filled.WarningAmber,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.error,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "External CDN links detected (won't load offline)",
                            style = MaterialTheme.typography.labelLarge,
                            color = clay.textPrimary
                        )
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    detectedCdnLinks.take(4).forEach { link ->
                        Text(
                            text = link,
                            fontFamily = JetBrainsMonoFamily,
                            style = MaterialTheme.typography.labelSmall,
                            color = clay.textPrimary.copy(alpha = 0.8f)
                        )
                    }
                }
            }

            // Quick Actions: Custom Icon, Cover, Home Shortcut
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                ClayCapsuleButton(
                    onClick = onPickCustomIcon,
                    containerColor = clay.periwinkle,
                    contentColor = clay.textPrimary,
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Text("Icon", style = MaterialTheme.typography.labelMedium)
                }
                ClayCapsuleButton(
                    onClick = onPickCustomCover,
                    containerColor = clay.mint,
                    contentColor = clay.textPrimary,
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Text("Cover", style = MaterialTheme.typography.labelMedium)
                }
                ClayCapsuleButton(
                    onClick = onAddHomeShortcut,
                    containerColor = clay.lilac,
                    contentColor = clay.textPrimary,
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp),
                    modifier = Modifier.weight(1.3f)
                ) {
                    Icon(Icons.Filled.AddToHomeScreen, contentDescription = null, modifier = Modifier.size(15.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Shortcut", style = MaterialTheme.typography.labelMedium)
                }
            }

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                ClayCapsuleChip(
                    selected = false,
                    onClick = onAutoDetectFavicon,
                    label = "Auto Favicon"
                )
                ClayCapsuleChip(
                    selected = false,
                    onClick = {
                        iconKey = "auto"
                        onUseLetterIcon()
                    },
                    label = "Letter Icon"
                )
                ClayCapsuleChip(
                    selected = false,
                    onClick = onDuplicateProject,
                    label = "Duplicate",
                    leadingIcon = Icons.Filled.ContentCopy
                )
            }

            // Basic Info (sunken clay inputs, zero borders)
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Project Name", style = MaterialTheme.typography.labelMedium, color = clay.textSecondary)
                ClaySunkenTextField(
                    value = name,
                    onValueChange = { name = it },
                    placeholder = "Project Name",
                    cornerRadius = 18.dp,
                    modifier = Modifier.fillMaxWidth()
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Version", style = MaterialTheme.typography.labelMedium, color = clay.textSecondary)
                    ClaySunkenTextField(
                        value = versionName,
                        onValueChange = { versionName = it },
                        placeholder = "1.0.0",
                        cornerRadius = 18.dp,
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                Column(modifier = Modifier.weight(1.6f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Entry File", style = MaterialTheme.typography.labelMedium, color = clay.textSecondary)
                    ClaySunkenTextField(
                        value = entryHtmlPath,
                        onValueChange = { entryHtmlPath = it },
                        placeholder = "index.html",
                        cornerRadius = 18.dp,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }

            if (htmlPages.size > 1) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    htmlPages.forEach { html ->
                        ClayCapsuleChip(
                            selected = entryHtmlPath == html,
                            onClick = { entryHtmlPath = html },
                            label = html
                        )
                    }
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("Description", style = MaterialTheme.typography.labelMedium, color = clay.textSecondary)
                ClaySunkenTextField(
                    value = description,
                    onValueChange = { description = it },
                    placeholder = "Short description (optional)",
                    singleLine = false,
                    minLines = 2,
                    maxLines = 3,
                    cornerRadius = 18.dp,
                    modifier = Modifier.fillMaxWidth()
                )
            }

            // Category
            Text(
                text = "Category",
                style = MaterialTheme.typography.labelLarge,
                color = clay.textSecondary
            )
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                DefaultProjectCategories.filter { it != "All" }.forEach { cat ->
                    ClayCapsuleChip(
                        selected = category.equals(cat, ignoreCase = true),
                        onClick = { category = cat },
                        label = cat
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Tags", style = MaterialTheme.typography.labelMedium, color = clay.textSecondary)
                    ClaySunkenTextField(
                        value = tags,
                        onValueChange = { tags = it },
                        placeholder = "game, canvas",
                        cornerRadius = 18.dp,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Collections", style = MaterialTheme.typography.labelMedium, color = clay.textSecondary)
                    ClaySunkenTextField(
                        value = collections,
                        onValueChange = { collections = it },
                        placeholder = "Client, Arcade",
                        cornerRadius = 18.dp,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }

            // Symbol & Color
            Text(
                text = "Icon Style & Color",
                style = MaterialTheme.typography.labelLarge,
                color = clay.textSecondary
            )
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                AvailableProjectIcons.forEach { choice ->
                    val selected = iconKey == choice.key
                    ClayCapsuleChip(
                        selected = selected,
                        onClick = { iconKey = choice.key },
                        label = choice.label,
                        leadingIcon = choice.vector
                    )
                }
            }

            Row(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                ProjectPaletteColors.forEach { hex ->
                    val color = parseHexColor(hex)
                    val selected = accentHex.equals(hex, ignoreCase = true)
                    Box(
                        modifier = Modifier
                            .size(32.dp)
                            .clayRaised(
                                surfaceColor = color,
                                highlightColor = Color.White,
                                shadowColor = clay.dropShadow,
                                cornerRadius = 100.dp,
                                elevation = if (selected) 5.dp else 2.dp,
                                isDark = clay.isDark
                            )
                            .clip(CircleShape)
                            .clickable { accentHex = hex },
                        contentAlignment = Alignment.Center
                    ) {
                        if (selected) {
                            Icon(
                                imageVector = Icons.Filled.Check,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }
            }

            HorizontalDivider(color = clay.divider)

            // Per-Project Display & Runtime Settings
            Text(
                text = "Orientation",
                style = MaterialTheme.typography.labelLarge,
                color = clay.textSecondary
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ProjectOrientation.entries.forEach { orient ->
                    ClayCapsuleChip(
                        selected = orientationLock == orient.name,
                        onClick = { orientationLock = orient.name },
                        label = orient.label
                    )
                }
            }

            ClayCard(cornerRadius = 24.dp, contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp)) {
                ClayToggleRow(
                    title = "Fullscreen",
                    checked = immersiveFullScreen,
                    onCheckedChange = { immersiveFullScreen = it }
                )
                HorizontalDivider(color = clay.divider)
                ClayToggleRow(
                    title = "Keep Screen On",
                    checked = keepScreenOn,
                    onCheckedChange = { keepScreenOn = it }
                )
                HorizontalDivider(color = clay.divider)
                ClayToggleRow(
                    title = "Desktop Viewport",
                    checked = viewportDesktop,
                    onCheckedChange = { viewportDesktop = it }
                )
                HorizontalDivider(color = clay.divider)
                ClayToggleRow(
                    title = "Pin to Top",
                    checked = isPinned,
                    onCheckedChange = { isPinned = it }
                )
                HorizontalDivider(color = clay.divider)
                ClayToggleRow(
                    title = "Favorite",
                    checked = isFavorite,
                    onCheckedChange = { isFavorite = it }
                )
                HorizontalDivider(color = clay.divider)
                ClayToggleRow(
                    title = "App Lock",
                    checked = isProtected,
                    onCheckedChange = { isProtected = it }
                )
                HorizontalDivider(color = clay.divider)
                ClayToggleRow(
                    title = "JavaScript",
                    checked = enableJs,
                    onCheckedChange = { enableJs = it }
                )
                HorizontalDivider(color = clay.divider)
                ClayToggleRow(
                    title = "LocalStorage",
                    checked = enableDomStorage,
                    onCheckedChange = { enableDomStorage = it }
                )
            }

            // Data & Package Management
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                ClayCapsuleButton(
                    onClick = { showFileTree = !showFileTree },
                    containerColor = clay.surface,
                    contentColor = clay.textPrimary,
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Text(if (showFileTree) "Hide Files" else "Files (${projectFiles.size})", style = MaterialTheme.typography.labelMedium)
                }
                ClayCapsuleButton(
                    onClick = onClearSiteData,
                    containerColor = clay.surface,
                    contentColor = clay.textPrimary,
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Text("Clear Data", style = MaterialTheme.typography.labelMedium)
                }
            }

            if (showFileTree) {
                ClayCard(
                    containerColor = clay.sunken,
                    cornerRadius = 20.dp,
                    elevation = 0.dp,
                    contentPadding = PaddingValues(14.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        projectFiles.forEach { fileInfo ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = fileInfo.relativePath,
                                    fontFamily = JetBrainsMonoFamily,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = clay.textPrimary,
                                    modifier = Modifier.weight(1f)
                                )
                                Text(
                                    text = formatBytes(fileInfo.sizeBytes),
                                    fontFamily = JetBrainsMonoFamily,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = clay.textSecondary
                                )
                            }
                        }
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                ClayCapsuleButton(
                    onClick = onReplaceFromZip,
                    containerColor = clay.sky,
                    contentColor = clay.textPrimary,
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Text("Update ZIP", style = MaterialTheme.typography.labelMedium)
                }
                ClayCapsuleButton(
                    onClick = onExportToZip,
                    containerColor = clay.sand,
                    contentColor = clay.textPrimary,
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Text("Export ZIP", style = MaterialTheme.typography.labelMedium)
                }
                ClayCapsuleButton(
                    onClick = onDeleteProject,
                    containerColor = clay.rose,
                    contentColor = MaterialTheme.colorScheme.error,
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Filled.DeleteOutline, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Delete", style = MaterialTheme.typography.labelMedium)
                }
            }

            ClayCapsuleButton(
                onClick = {
                    onSave(previewEntity)
                    onDismiss()
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("save_project_customization_button")
            ) {
                Text("Save Changes", style = MaterialTheme.typography.labelLarge)
            }

            Spacer(modifier = Modifier.height(20.dp))
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun QuickBuildProjectSheet(
    onDismiss: () -> Unit,
    onImportZipInstead: () -> Unit,
    onCreateProject: (
        name: String,
        description: String,
        category: String,
        accentHex: String,
        iconKey: String,
        html: String,
        css: String,
        js: String
    ) -> Unit
) {
    val clay = rememberClayPalette()
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var name by remember { mutableStateOf("") }
    var description by remember { mutableStateOf("") }
    var category by remember { mutableStateOf("Utilities") }
    var accentHex by remember { mutableStateOf("#5F6DF2") }
    var iconKey by remember { mutableStateOf("auto") }
    var activeCodeTab by remember { mutableStateOf("HTML") }

    var htmlCode by remember {
        mutableStateOf(
            """
            <!DOCTYPE html>
            <html lang="en">
            <head>
                <meta charset="UTF-8">
                <meta name="viewport" content="width=device-width, initial-scale=1.0">
                <title>App</title>
                <link rel="stylesheet" href="css/style.css">
            </head>
            <body>
                <main id="app"></main>
                <script src="js/app.js"></script>
            </body>
            </html>
            """.trimIndent()
        )
    }

    var cssCode by remember {
        mutableStateOf(
            """
            body {
                margin: 0;
                padding: 24px;
                font-family: system-ui, sans-serif;
            }
            """.trimIndent()
        )
    }

    var jsCode by remember {
        mutableStateOf("")
    }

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
                .padding(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "New Project",
                    style = MaterialTheme.typography.headlineMedium,
                    color = clay.textPrimary
                )
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Filled.Close, contentDescription = "Close", tint = clay.textSecondary)
                }
            }

            ClayCapsuleButton(
                onClick = {
                    onDismiss()
                    onImportZipInstead()
                },
                containerColor = clay.periwinkle,
                contentColor = clay.textPrimary,
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(Icons.Filled.FolderZip, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text("Import ZIP File Instead", style = MaterialTheme.typography.labelLarge)
            }

            HorizontalDivider(color = clay.divider)

            ClaySunkenTextField(
                value = name,
                onValueChange = { name = it },
                placeholder = "Project Name",
                cornerRadius = 18.dp,
                modifier = Modifier.fillMaxWidth()
            )

            ClaySunkenTextField(
                value = description,
                onValueChange = { description = it },
                placeholder = "Description (optional)",
                cornerRadius = 18.dp,
                modifier = Modifier.fillMaxWidth()
            )

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                DefaultProjectCategories.filter { it != "All" }.forEach { cat ->
                    ClayCapsuleChip(
                        selected = category == cat,
                        onClick = { category = cat },
                        label = cat
                    )
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("HTML" to "index.html", "CSS" to "style.css", "JS" to "app.js").forEach { (tab, fileLabel) ->
                    ClayCapsuleChip(
                        selected = activeCodeTab == tab,
                        onClick = { activeCodeTab = tab },
                        label = fileLabel
                    )
                }
            }

            ClaySunkenTextField(
                value = when (activeCodeTab) {
                    "HTML" -> htmlCode
                    "CSS" -> cssCode
                    else -> jsCode
                },
                onValueChange = { updated ->
                    when (activeCodeTab) {
                        "HTML" -> htmlCode = updated
                        "CSS" -> cssCode = updated
                        else -> jsCode = updated
                    }
                },
                placeholder = "Enter $activeCodeTab code...",
                singleLine = false,
                minLines = 7,
                maxLines = 12,
                cornerRadius = 20.dp,
                textStyle = MaterialTheme.typography.bodySmall.copy(fontFamily = JetBrainsMonoFamily),
                modifier = Modifier.fillMaxWidth()
            )

            ClayCapsuleButton(
                onClick = {
                    onCreateProject(
                        name.ifBlank { "Untitled Project" },
                        description,
                        category,
                        accentHex,
                        iconKey,
                        htmlCode,
                        cssCode,
                        jsCode
                    )
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("confirm_quick_build_button")
            ) {
                Text("Create Project", style = MaterialTheme.typography.labelLarge)
            }

            Spacer(modifier = Modifier.height(20.dp))
        }
    }
}
