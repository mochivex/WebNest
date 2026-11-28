package com.example.ui.editor

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.OpenInNew
import androidx.compose.material.icons.filled.Terminal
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.engine.WebConsoleEntry
import com.example.ui.components.ClayCapsuleButton
import com.example.ui.components.ClayCapsuleChip
import com.example.ui.components.ClayCard
import com.example.ui.components.ClayCircularIconButton
import com.example.ui.components.ClaySunkenTextField
import com.example.ui.components.rememberClayPalette
import com.example.ui.theme.JetBrainsMonoFamily
import java.io.File

enum class ConsoleFilter(val label: String) {
    ALL("All"),
    ERRORS("Errors"),
    WARNINGS("Warnings"),
    LOGS("Logs")
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ConsoleBottomSheet(
    logs: List<WebConsoleEntry>,
    projectDir: File,
    onDismiss: () -> Unit,
    onClearLogs: () -> Unit,
    onEvaluateJs: (String) -> Unit,
    onJumpToFileLine: ((relativePath: String, line: Int) -> Unit)?,
    onCopiedForAi: (String) -> Unit,
    virtualSources: Map<String, String> = emptyMap()
) {
    val clay = rememberClayPalette()
    val context = LocalContext.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = false)
    var selectedFilter by remember { mutableStateOf(ConsoleFilter.ALL) }
    var jsCommand by remember { mutableStateOf("") }

    val filtered = remember(logs.size, selectedFilter) {
        logs.filter { entry ->
            when (selectedFilter) {
                ConsoleFilter.ALL -> true
                ConsoleFilter.ERRORS -> entry.level.equals("ERROR", true)
                ConsoleFilter.WARNINGS -> entry.level.equals("WARNING", true)
                ConsoleFilter.LOGS -> !entry.level.equals("ERROR", true) && !entry.level.equals("WARNING", true)
            }
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = clay.background,
        shape = RoundedCornerShape(topStart = 30.dp, topEnd = 30.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 6.dp)
                .testTag("console_bottom_sheet"),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Filled.Terminal,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Console (${logs.size})",
                        style = MaterialTheme.typography.titleLarge,
                        color = clay.textPrimary
                    )
                }
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (logs.isNotEmpty()) {
                        ClayCapsuleButton(
                            onClick = {
                                val prompt = buildAllLogsAiDebugPrompt(projectDir, logs, virtualSources)
                                val cb = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                cb.setPrimaryClip(ClipData.newPlainText("WebNest Console For AI", prompt))
                                onCopiedForAi("Copied console errors for AI")
                            },
                            containerColor = clay.periwinkle,
                            contentColor = clay.textPrimary,
                            elevation = 3.dp,
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 7.dp),
                            modifier = Modifier.testTag("console_copy_all_ai_button")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.AutoAwesome,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(14.dp)
                            )
                            Spacer(modifier = Modifier.width(5.dp))
                            Text("Copy for AI", style = MaterialTheme.typography.labelMedium)
                        }
                    }
                    ClayCircularIconButton(
                        onClick = onClearLogs,
                        icon = Icons.Filled.DeleteSweep,
                        contentDescription = "Clear console",
                        size = 40.dp,
                        containerColor = clay.rose
                    )
                    ClayCircularIconButton(
                        onClick = onDismiss,
                        icon = Icons.Filled.Close,
                        contentDescription = "Close console",
                        size = 40.dp
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                ConsoleFilter.entries.forEach { filter ->
                    val count = when (filter) {
                        ConsoleFilter.ALL -> logs.size
                        ConsoleFilter.ERRORS -> logs.count { it.level.equals("ERROR", true) }
                        ConsoleFilter.WARNINGS -> logs.count { it.level.equals("WARNING", true) }
                        ConsoleFilter.LOGS -> logs.count { !it.level.equals("ERROR", true) && !it.level.equals("WARNING", true) }
                    }
                    ClayCapsuleChip(
                        selected = selectedFilter == filter,
                        onClick = { selectedFilter = filter },
                        label = "${filter.label} ($count)"
                    )
                }
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 180.dp, max = 340.dp)
            ) {
                if (filtered.isEmpty()) {
                    ClayCard(
                        containerColor = clay.sunken,
                        cornerRadius = 22.dp,
                        elevation = 0.dp,
                        contentPadding = PaddingValues(18.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "No console entries in ${selectedFilter.label}.",
                            fontFamily = JetBrainsMonoFamily,
                            style = MaterialTheme.typography.bodySmall,
                            color = clay.textSecondary
                        )
                    }
                } else {
                    LazyColumn(
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        contentPadding = PaddingValues(vertical = 4.dp)
                    ) {
                        items(filtered, key = { it.id }) { entry ->
                            ConsoleEntryCard(
                                entry = entry,
                                canJump = entry.relativeFilePath != null && onJumpToFileLine != null,
                                onJump = {
                                    val rel = entry.relativeFilePath
                                    if (rel != null && onJumpToFileLine != null) {
                                        onJumpToFileLine(rel, entry.lineNumber.coerceAtLeast(1))
                                    }
                                },
                                onCopyForAi = {
                                    val prompt = buildAiDebugPrompt(projectDir, entry, virtualSources)
                                    val cb = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                    cb.setPrimaryClip(ClipData.newPlainText("WebNest Error Context", prompt))
                                    onCopiedForAi("Copied error context for AI")
                                }
                            )
                        }
                    }
                }
            }

            HorizontalDivider(color = clay.divider)

            // Interactive JS Command Line
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                ClaySunkenTextField(
                    value = jsCommand,
                    onValueChange = { jsCommand = it },
                    placeholder = "> Evaluate JavaScript expression...",
                    textStyle = MaterialTheme.typography.bodySmall.copy(fontFamily = JetBrainsMonoFamily),
                    cornerRadius = 100.dp,
                    modifier = Modifier.weight(1f)
                )
                ClayCircularIconButton(
                    onClick = {
                        if (jsCommand.isNotBlank()) {
                            onEvaluateJs(jsCommand)
                            jsCommand = ""
                        }
                    },
                    icon = Icons.AutoMirrored.Filled.Send,
                    contentDescription = "Run JS",
                    containerColor = MaterialTheme.colorScheme.primary,
                    iconTint = MaterialTheme.colorScheme.onPrimary,
                    size = 46.dp
                )
            }

            Spacer(modifier = Modifier.height(12.dp))
        }
    }
}

@Composable
private fun ConsoleEntryCard(
    entry: WebConsoleEntry,
    canJump: Boolean,
    onJump: () -> Unit,
    onCopyForAi: () -> Unit
) {
    val clay = rememberClayPalette()
    val isError = entry.level.equals("ERROR", true)
    val isWarning = entry.level.equals("WARNING", true)
    val bg = when {
        isError -> clay.rose
        isWarning -> clay.sand
        else -> clay.surface
    }
    val levelColor = when {
        isError -> MaterialTheme.colorScheme.error
        isWarning -> Color(0xFFD97706)
        else -> MaterialTheme.colorScheme.primary
    }

    ClayCard(
        containerColor = bg,
        cornerRadius = 20.dp,
        elevation = 3.dp,
        contentPadding = PaddingValues(12.dp),
        onClick = if (canJump) onJump else null,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                Text(
                    text = "[${entry.level}]",
                    fontFamily = JetBrainsMonoFamily,
                    fontWeight = FontWeight.Bold,
                    style = MaterialTheme.typography.labelSmall,
                    color = levelColor
                )
                Spacer(modifier = Modifier.width(6.dp))
                val loc = buildString {
                    append(entry.relativeFilePath ?: entry.sourceId)
                    if (entry.lineNumber > 0) append(":${entry.lineNumber}")
                }
                Text(
                    text = loc,
                    fontFamily = JetBrainsMonoFamily,
                    style = MaterialTheme.typography.labelSmall,
                    color = clay.textSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            if (canJump) {
                Icon(
                    imageVector = Icons.Filled.OpenInNew,
                    contentDescription = "Open file in editor",
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(16.dp)
                )
            }
        }

        Spacer(modifier = Modifier.height(4.dp))

        Text(
            text = entry.message,
            fontFamily = JetBrainsMonoFamily,
            style = MaterialTheme.typography.bodySmall,
            color = clay.textPrimary
        )

        if (isError || isWarning) {
            Spacer(modifier = Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End
            ) {
                ClayCapsuleButton(
                    onClick = onCopyForAi,
                    containerColor = clay.surface,
                    contentColor = clay.textPrimary,
                    elevation = 2.dp,
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.AutoAwesome,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(14.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Copy for AI", style = MaterialTheme.typography.labelSmall)
                }
            }
        }
    }
}

fun buildAiDebugPrompt(
    projectDir: File,
    entry: WebConsoleEntry,
    virtualSources: Map<String, String> = emptyMap()
): String {
    val relPath = entry.relativeFilePath ?: entry.sourceId
    val virtualText = virtualSources[relPath]
    val file = if (!entry.relativeFilePath.isNullOrBlank()) File(projectDir, entry.relativeFilePath) else null
    val sourceText = when {
        virtualText != null -> virtualText
        file != null && file.exists() && file.isFile -> runCatching { file.readText(Charsets.UTF_8) }.getOrNull()
        else -> null
    }
    val snippet = if (!sourceText.isNullOrBlank()) {
        val lines = sourceText.lines()
        if (lines.isNotEmpty()) {
            val targetLine = (entry.lineNumber - 1).coerceIn(0, (lines.size - 1).coerceAtLeast(0))
            val start = (targetLine - 10).coerceAtLeast(0)
            val end = (targetLine + 10).coerceAtMost(lines.size - 1)
            (start..end).joinToString("\n") { idx ->
                val marker = if (entry.lineNumber > 0 && idx == targetLine) ">>" else "  "
                "$marker ${idx + 1}: ${lines[idx]}"
            }
        } else null
    } else null

    return buildString {
        appendLine("I got an error in my web app project:")
        appendLine("- Level: ${entry.level}")
        appendLine("- Message: ${entry.message}")
        appendLine("- File: $relPath")
        if (entry.lineNumber > 0) appendLine("- Line: ${entry.lineNumber}")
        if (!snippet.isNullOrBlank()) {
            appendLine()
            appendLine("Surrounding code:")
            appendLine("```")
            appendLine(snippet)
            appendLine("```")
        }
        appendLine()
        appendLine("Please explain the cause and provide the fixed code.")
    }
}

fun buildAllLogsAiDebugPrompt(
    projectDir: File,
    logs: List<WebConsoleEntry>,
    virtualSources: Map<String, String> = emptyMap()
): String {
    val focusLogs = logs.filter { it.level.equals("ERROR", true) || it.level.equals("WARNING", true) }
        .ifEmpty { logs.takeLast(12) }
    val primary = focusLogs.lastOrNull() ?: return ""
    return buildString {
        appendLine("Please help me debug my web app. Recent console output:")
        focusLogs.takeLast(10).forEach { entry ->
            val loc = entry.relativeFilePath ?: entry.sourceId
            val linePart = if (entry.lineNumber > 0) ":${entry.lineNumber}" else ""
            appendLine("- [${entry.level}] ($loc$linePart) ${entry.message}")
        }
        appendLine()
        append(buildAiDebugPrompt(projectDir, primary, virtualSources))
    }
}
