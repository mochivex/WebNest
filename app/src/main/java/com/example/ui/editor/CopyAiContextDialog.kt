package com.example.ui.editor

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.WebProjectEntity
import com.example.engine.ProjectFileInfo
import com.example.engine.ProjectFileManager
import com.example.ui.components.ClayCapsuleButton
import com.example.ui.components.ClayCard
import com.example.ui.components.formatBytes
import com.example.ui.components.rememberClayPalette
import com.example.ui.theme.JetBrainsMonoFamily
import java.io.File

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CopyAiContextSheet(
    project: WebProjectEntity,
    projectDir: File,
    files: List<ProjectFileInfo>,
    onDismiss: () -> Unit,
    onCopied: (String) -> Unit
) {
    val clay = rememberClayPalette()
    val context = LocalContext.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    val textFiles = remember(files) {
        files.filter { ProjectFileManager.isTextEditableExtension(it.extension) }
    }

    val selectedMap = remember(textFiles) {
        mutableStateMapOf<String, Boolean>().apply {
            textFiles.forEach { info ->
                // Select files up to 100 KB by default
                put(info.relativePath, info.sizeBytes <= 102_400L)
            }
        }
    }

    val selectedFiles = textFiles.filter { selectedMap[it.relativePath] == true }
    val selectedBytes = selectedFiles.sumOf { it.sizeBytes }
    val largeWarning = selectedBytes > 65_536L

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = clay.background,
        shape = RoundedCornerShape(topStart = 30.dp, topEnd = 30.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Copy as AI Context",
                        style = MaterialTheme.typography.titleLarge,
                        color = clay.textPrimary
                    )
                    Text(
                        text = "${selectedFiles.size}/${textFiles.size} files • ${formatBytes(selectedBytes)}",
                        style = MaterialTheme.typography.bodySmall,
                        color = clay.textSecondary
                    )
                }
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Filled.Close, contentDescription = "Close", tint = clay.textSecondary)
                }
            }

            if (largeWarning) {
                ClayCard(
                    containerColor = clay.sand,
                    cornerRadius = 18.dp,
                    elevation = 2.dp,
                    contentPadding = PaddingValues(12.dp),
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
                            text = if (selectedBytes > 200_000L) {
                                "Very large context (${formatBytes(selectedBytes)}). Uncheck unused files to fit AI chat limits."
                            } else {
                                "Large context (${formatBytes(selectedBytes)}). May take extra tokens in AI chat."
                            },
                            style = MaterialTheme.typography.labelMedium,
                            color = clay.textPrimary
                        )
                    }
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                ClayCapsuleButton(
                    onClick = { textFiles.forEach { selectedMap[it.relativePath] = true } },
                    containerColor = clay.periwinkle,
                    contentColor = clay.textPrimary,
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp)
                ) {
                    Text("Select All", style = MaterialTheme.typography.labelMedium)
                }
                ClayCapsuleButton(
                    onClick = { textFiles.forEach { selectedMap[it.relativePath] = false } },
                    containerColor = clay.surface,
                    contentColor = clay.textPrimary,
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp)
                ) {
                    Text("Clear", style = MaterialTheme.typography.labelMedium)
                }
            }

            ClayCard(
                containerColor = clay.sunken,
                cornerRadius = 22.dp,
                elevation = 0.dp,
                contentPadding = PaddingValues(10.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 140.dp, max = 300.dp)
            ) {
                LazyColumn(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    items(textFiles, key = { it.relativePath }) { info ->
                        val checked = selectedMap[info.relativePath] == true
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { selectedMap[info.relativePath] = !checked }
                                .padding(vertical = 4.dp, horizontal = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Checkbox(
                                checked = checked,
                                onCheckedChange = { selectedMap[info.relativePath] = it }
                            )
                            Text(
                                text = info.relativePath,
                                fontFamily = JetBrainsMonoFamily,
                                style = MaterialTheme.typography.labelMedium,
                                color = clay.textPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            Text(
                                text = formatBytes(info.sizeBytes),
                                fontFamily = JetBrainsMonoFamily,
                                style = MaterialTheme.typography.labelSmall,
                                color = clay.textSecondary
                            )
                        }
                    }
                }
            }

            ClayCapsuleButton(
                onClick = {
                    val contextText = buildAiContextPayload(project, projectDir, files, selectedFiles)
                    val cb = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                    cb.setPrimaryClip(ClipData.newPlainText("WebNest AI Project Context", contextText))
                    onCopied("Copied ${selectedFiles.size} files (${contextText.length} chars) for AI")
                    onDismiss()
                },
                enabled = selectedFiles.isNotEmpty(),
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(Icons.Filled.ContentCopy, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text("Copy Context to Clipboard", style = MaterialTheme.typography.labelLarge)
            }

            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}

private fun buildAiContextPayload(
    project: WebProjectEntity,
    projectDir: File,
    allFiles: List<ProjectFileInfo>,
    selectedFiles: List<ProjectFileInfo>
): String {
    return buildString {
        appendLine("# Project: ${project.name}")
        appendLine("Entry file: ${project.entryHtmlPath}")
        appendLine()
        appendLine("## File Tree")
        allFiles.forEach { info ->
            appendLine("- ${info.relativePath} (${info.sizeBytes} bytes)")
        }
        appendLine()
        appendLine("## File Contents")
        selectedFiles.forEach { info ->
            val file = File(projectDir, info.relativePath)
            val content = runCatching { file.readText(Charsets.UTF_8) }.getOrDefault("// Unable to read")
            val fence = info.extension.ifBlank { "txt" }
            appendLine()
            appendLine("### ${info.relativePath}")
            appendLine("```$fence")
            appendLine(content)
            appendLine("```")
        }
    }
}
