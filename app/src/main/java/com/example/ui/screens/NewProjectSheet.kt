package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AddCircleOutline
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.FolderZip
import androidx.compose.material.icons.filled.Public
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.DefaultProjectCategories
import com.example.engine.AiCodeParser
import com.example.engine.GitHubRepoRef
import com.example.engine.ParsedCodeBlock
import com.example.ui.components.ClayCapsuleButton
import com.example.ui.components.ClayCapsuleChip
import com.example.ui.components.ClayCard
import com.example.ui.components.ClayIconBadge
import com.example.ui.components.ClaySunkenTextField
import com.example.ui.components.formatBytes
import com.example.ui.components.rememberClayPalette
import com.example.ui.theme.JetBrainsMonoFamily
import kotlinx.coroutines.launch

private enum class NewProjectStep {
    MENU,
    GITHUB_OR_URL,
    AI_PASTE_IMPORT,
    EMPTY_PROJECT
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun NewProjectSheet(
    onDismiss: () -> Unit,
    onNewPlayground: () -> Unit,
    onImportZip: () -> Unit,
    onCreateEmptyProject: (name: String, category: String) -> Unit,
    onCreateFromAiBlocks: (name: String, category: String, files: Map<String, String>) -> Unit,
    onFetchGitHubBranches: suspend (String) -> Result<Pair<GitHubRepoRef, List<String>>> = {
        Result.failure(UnsupportedOperationException("Branch lookup unavailable"))
    },
    onImportFromGitHubOrUrl: (url: String, branch: String?) -> Unit = { _, _ -> }
) {
    val clay = rememberClayPalette()
    val scope = rememberCoroutineScope()
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var step by remember { mutableStateOf(NewProjectStep.MENU) }

    // GitHub / URL Import state
    var remoteUrlInput by remember { mutableStateOf("") }
    var branchInput by remember { mutableStateOf("main") }
    var fetchedRepoRef by remember { mutableStateOf<GitHubRepoRef?>(null) }
    var fetchedBranches by remember { mutableStateOf<List<String>>(emptyList()) }
    var isFetchingBranches by remember { mutableStateOf(false) }
    var branchError by remember { mutableStateOf<String?>(null) }

    // AI Paste Import state
    var rawAiAnswer by remember { mutableStateOf("") }
    var aiProjectName by remember { mutableStateOf("") }
    var aiCategory by remember { mutableStateOf("Utilities") }
    val parsedBlocks = remember { mutableStateListOf<ParsedCodeBlock>() }
    var hasParsedAi by remember { mutableStateOf(false) }

    // Empty Project state
    var emptyName by remember { mutableStateOf("") }
    var emptyCategory by remember { mutableStateOf("Utilities") }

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
                .testTag("new_project_sheet"),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (step != NewProjectStep.MENU) {
                        IconButton(onClick = { step = NewProjectStep.MENU }) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = "Back",
                                tint = clay.textPrimary
                            )
                        }
                    }
                    Text(
                        text = when (step) {
                            NewProjectStep.MENU -> "New"
                            NewProjectStep.GITHUB_OR_URL -> "Import from GitHub"
                            NewProjectStep.AI_PASTE_IMPORT -> "AI Paste Import"
                            NewProjectStep.EMPTY_PROJECT -> "Empty Project"
                        },
                        style = MaterialTheme.typography.headlineMedium,
                        color = clay.textPrimary
                    )
                }
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Filled.Close, contentDescription = "Close", tint = clay.textSecondary)
                }
            }

            when (step) {
                NewProjectStep.MENU -> {
                    NewOptionCapsuleCard(
                        title = "New Playground",
                        subtitle = "Open the HTML, CSS & JS sandbox in Editor",
                        icon = Icons.Filled.Code,
                        containerColor = clay.surface,
                        badgeColor = clay.periwinkle,
                        iconTint = MaterialTheme.colorScheme.primary,
                        onClick = {
                            onDismiss()
                            onNewPlayground()
                        },
                        modifier = Modifier.testTag("new_option_playground")
                    )

                    NewOptionCapsuleCard(
                        title = "Import ZIP",
                        subtitle = "Select a complete multi-file web archive",
                        icon = Icons.Filled.FolderZip,
                        containerColor = clay.surface,
                        badgeColor = clay.periwinkle,
                        onClick = {
                            onDismiss()
                            onImportZip()
                        },
                        modifier = Modifier.testTag("new_option_import_zip")
                    )

                    NewOptionCapsuleCard(
                        title = "AI Paste Import",
                        subtitle = "Paste a full AI answer to extract code files automatically",
                        icon = Icons.Filled.AutoAwesome,
                        containerColor = clay.surface,
                        badgeColor = clay.periwinkle,
                        onClick = { step = NewProjectStep.AI_PASTE_IMPORT },
                        modifier = Modifier.testTag("new_option_ai_paste")
                    )

                    NewOptionCapsuleCard(
                        title = "Import from GitHub",
                        subtitle = "Import a public GitHub repo branch or direct ZIP / HTML link",
                        icon = Icons.Filled.Public,
                        containerColor = clay.surface,
                        badgeColor = clay.periwinkle,
                        onClick = { step = NewProjectStep.GITHUB_OR_URL },
                        modifier = Modifier.testTag("new_option_github_url")
                    )

                    NewOptionCapsuleCard(
                        title = "Empty Project",
                        subtitle = "Create a starter HTML, CSS & JS folder and edit immediately",
                        icon = Icons.Filled.AddCircleOutline,
                        containerColor = clay.surface,
                        badgeColor = clay.periwinkle,
                        onClick = { step = NewProjectStep.EMPTY_PROJECT },
                        modifier = Modifier.testTag("new_option_empty_project")
                    )
                }

                NewProjectStep.GITHUB_OR_URL -> {
                    Text(
                        text = "Paste a public GitHub repository URL or any direct link to a .zip or .html file.",
                        style = MaterialTheme.typography.bodySmall,
                        color = clay.textSecondary
                    )

                    ClaySunkenTextField(
                        value = remoteUrlInput,
                        onValueChange = {
                            remoteUrlInput = it
                            branchError = null
                        },
                        placeholder = "https://github.com/owner/repo or https://.../app.zip",
                        cornerRadius = 18.dp,
                        textStyle = MaterialTheme.typography.bodySmall.copy(fontFamily = JetBrainsMonoFamily),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("github_url_input")
                    )

                    val looksLikeGitHub = remoteUrlInput.contains("github.com", ignoreCase = true)
                    if (looksLikeGitHub) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            ClaySunkenTextField(
                                value = branchInput,
                                onValueChange = { branchInput = it },
                                placeholder = "Branch (e.g. main)",
                                cornerRadius = 16.dp,
                                textStyle = MaterialTheme.typography.bodySmall.copy(fontFamily = JetBrainsMonoFamily),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("github_branch_input")
                            )
                            ClayCapsuleButton(
                                onClick = {
                                    scope.launch {
                                        isFetchingBranches = true
                                        branchError = null
                                        val res = onFetchGitHubBranches(remoteUrlInput)
                                        isFetchingBranches = false
                                        res.onSuccess { (ref, list) ->
                                            fetchedRepoRef = ref
                                            fetchedBranches = list
                                            if (list.isNotEmpty() && branchInput !in list) {
                                                branchInput = ref.branchHint ?: list.first()
                                            }
                                        }.onFailure { err ->
                                            branchError = err.message ?: "Could not fetch branches"
                                        }
                                    }
                                },
                                enabled = remoteUrlInput.isNotBlank() && !isFetchingBranches,
                                containerColor = clay.periwinkle,
                                contentColor = clay.textPrimary,
                                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                                modifier = Modifier.testTag("fetch_github_branches_button")
                            ) {
                                if (isFetchingBranches) {
                                    CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                                } else {
                                    Text("Branches", style = MaterialTheme.typography.labelLarge)
                                }
                            }
                        }

                        if (!branchError.isNullOrBlank()) {
                            Text(
                                text = branchError.orEmpty(),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.error
                            )
                        }

                        if (fetchedBranches.isNotEmpty()) {
                            val headerRepo = fetchedRepoRef?.let { "${it.owner}/${it.repo}" } ?: "Branches"
                            Text(
                                text = "$headerRepo branches:",
                                style = MaterialTheme.typography.labelMedium,
                                color = clay.textSecondary
                            )
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                fetchedBranches.take(12).forEach { branchName ->
                                    ClayCapsuleChip(
                                        selected = branchInput == branchName,
                                        onClick = { branchInput = branchName },
                                        label = branchName
                                    )
                                }
                            }
                        }
                    }

                    ClayCapsuleButton(
                        onClick = {
                            onImportFromGitHubOrUrl(
                                remoteUrlInput.trim(),
                                if (looksLikeGitHub) branchInput.trim().ifBlank { "main" } else null
                            )
                        },
                        enabled = remoteUrlInput.isNotBlank(),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("confirm_github_url_import_button")
                    ) {
                        Icon(Icons.Filled.Public, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Download & Import", style = MaterialTheme.typography.labelLarge)
                    }
                }

                NewProjectStep.AI_PASTE_IMPORT -> {
                    if (!hasParsedAi) {
                        ClaySunkenTextField(
                            value = rawAiAnswer,
                            onValueChange = { rawAiAnswer = it },
                            placeholder = "Paste the full AI answer (with markdown ```html / ```css / ```js blocks)...",
                            singleLine = false,
                            minLines = 9,
                            maxLines = 15,
                            cornerRadius = 20.dp,
                            textStyle = MaterialTheme.typography.bodySmall.copy(fontFamily = JetBrainsMonoFamily),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("ai_paste_input")
                        )
                        ClayCapsuleButton(
                            onClick = {
                                parsedBlocks.clear()
                                parsedBlocks.addAll(AiCodeParser.parseMarkdownResponse(rawAiAnswer))
                                hasParsedAi = true
                            },
                            enabled = rawAiAnswer.isNotBlank(),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("ai_parse_blocks_button")
                        ) {
                            Icon(Icons.Filled.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Detect Files", style = MaterialTheme.typography.labelLarge)
                        }
                    } else {
                        ClaySunkenTextField(
                            value = aiProjectName,
                            onValueChange = { aiProjectName = it },
                            placeholder = "Project Name (optional)",
                            cornerRadius = 18.dp,
                            modifier = Modifier.fillMaxWidth()
                        )

                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            DefaultProjectCategories.filter { it != "All" }.forEach { cat ->
                                ClayCapsuleChip(
                                    selected = aiCategory == cat,
                                    onClick = { aiCategory = cat },
                                    label = cat
                                )
                            }
                        }

                        Text(
                            text = "Detected files (${parsedBlocks.count { it.selected }} selected)",
                            style = MaterialTheme.typography.labelLarge,
                            color = clay.textSecondary
                        )

                        LazyColumn(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 120.dp, max = 280.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            itemsIndexed(parsedBlocks, key = { _, b -> b.id }) { idx, block ->
                                ClayCard(
                                    containerColor = clay.surface,
                                    cornerRadius = 20.dp,
                                    elevation = 3.dp,
                                    contentPadding = PaddingValues(10.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Checkbox(
                                            checked = block.selected,
                                            onCheckedChange = { checked ->
                                                parsedBlocks[idx] = block.copy(selected = checked)
                                            }
                                        )
                                        Column(modifier = Modifier.weight(1f)) {
                                            ClaySunkenTextField(
                                                value = block.suggestedFilename,
                                                onValueChange = { newName ->
                                                    parsedBlocks[idx] = block.copy(suggestedFilename = newName)
                                                },
                                                placeholder = "filename.ext",
                                                cornerRadius = 12.dp,
                                                textStyle = MaterialTheme.typography.labelMedium.copy(fontFamily = JetBrainsMonoFamily),
                                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                                                modifier = Modifier.fillMaxWidth()
                                            )
                                            Spacer(modifier = Modifier.height(4.dp))
                                            Text(
                                                text = "${block.language.uppercase()} • ${formatBytes(block.byteSize.toLong())}",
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
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            ClayCapsuleButton(
                                onClick = { hasParsedAi = false },
                                containerColor = clay.surface,
                                contentColor = clay.textPrimary,
                                modifier = Modifier.weight(1f)
                            ) {
                                Text("Re-paste", style = MaterialTheme.typography.labelLarge)
                            }
                            ClayCapsuleButton(
                                onClick = {
                                    val filesMap = parsedBlocks
                                        .filter { it.selected && it.suggestedFilename.isNotBlank() }
                                        .associate { it.suggestedFilename.trim() to it.content }
                                    onCreateFromAiBlocks(
                                        aiProjectName.trim(),
                                        aiCategory,
                                        filesMap
                                    )
                                },
                                enabled = parsedBlocks.any { it.selected && it.suggestedFilename.isNotBlank() },
                                modifier = Modifier
                                    .weight(1.4f)
                                    .testTag("ai_create_project_button")
                            ) {
                                Text("Create Project", style = MaterialTheme.typography.labelLarge)
                            }
                        }
                    }
                }

                NewProjectStep.EMPTY_PROJECT -> {
                    ClaySunkenTextField(
                        value = emptyName,
                        onValueChange = { emptyName = it },
                        placeholder = "Project Name (e.g. Portfolio)",
                        cornerRadius = 18.dp,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("empty_project_name_input")
                    )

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
                                selected = emptyCategory == cat,
                                onClick = { emptyCategory = cat },
                                label = cat
                            )
                        }
                    }

                    ClayCapsuleButton(
                        onClick = {
                            onDismiss()
                            onCreateEmptyProject(emptyName.trim().ifBlank { "New Web App" }, emptyCategory)
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("empty_project_create_button")
                    ) {
                        Icon(Icons.Filled.AddCircleOutline, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Create & Open Editor", style = MaterialTheme.typography.labelLarge)
                    }
                }
            }

            Spacer(modifier = Modifier.height(20.dp))
        }
    }
}

@Composable
private fun NewOptionCapsuleCard(
    title: String,
    subtitle: String,
    icon: ImageVector,
    containerColor: Color,
    badgeColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    iconTint: Color? = null
) {
    val clay = rememberClayPalette()
    ClayCard(
        containerColor = containerColor,
        cornerRadius = 26.dp,
        elevation = 4.dp,
        onClick = onClick,
        contentPadding = PaddingValues(14.dp),
        modifier = modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            ClayIconBadge(
                icon = icon,
                containerColor = badgeColor,
                iconTint = iconTint ?: clay.textPrimary,
                size = 44.dp,
                iconSize = 22.dp,
                cornerRadius = 15.dp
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
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = clay.textSecondary
                )
            }
        }
    }
}
