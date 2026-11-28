package com.example.ui.editor

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.ExperimentalMaterial3Api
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
import com.example.engine.DiffLine
import com.example.engine.DiffLineType
import com.example.engine.ProjectFileManager
import com.example.ui.components.ClayCapsuleButton
import com.example.ui.components.ClayCard
import com.example.ui.components.ClaySunkenTextField
import com.example.ui.components.rememberClayPalette
import com.example.ui.theme.JetBrainsMonoFamily

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DiffReviewSheet(
    filename: String,
    currentContent: String,
    onDismiss: () -> Unit,
    onApplyReplacement: (newContent: String) -> Unit
) {
    val clay = rememberClayPalette()
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var pastedReplacement by remember { mutableStateOf("") }
    var diffLines by remember { mutableStateOf<List<DiffLine>?>(null) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = clay.background,
        shape = RoundedCornerShape(topStart = 30.dp, topEnd = 30.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp, vertical = 8.dp)
                .testTag("diff_review_sheet"),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (diffLines == null) "Paste Replacement" else "Review Diff",
                        style = MaterialTheme.typography.titleLarge,
                        color = clay.textPrimary
                    )
                    Text(
                        text = filename,
                        fontFamily = JetBrainsMonoFamily,
                        style = MaterialTheme.typography.labelSmall,
                        color = clay.textSecondary
                    )
                }
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Filled.Close, contentDescription = "Close", tint = clay.textSecondary)
                }
            }

            if (diffLines == null) {
                ClaySunkenTextField(
                    value = pastedReplacement,
                    onValueChange = { pastedReplacement = it },
                    placeholder = "Paste updated code for $filename here...",
                    singleLine = false,
                    minLines = 8,
                    maxLines = 14,
                    cornerRadius = 20.dp,
                    textStyle = MaterialTheme.typography.bodySmall.copy(fontFamily = JetBrainsMonoFamily),
                    modifier = Modifier.fillMaxWidth()
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    ClayCapsuleButton(
                        onClick = onDismiss,
                        containerColor = clay.surface,
                        contentColor = clay.textPrimary,
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Cancel", style = MaterialTheme.typography.labelLarge)
                    }
                    ClayCapsuleButton(
                        onClick = {
                            diffLines = ProjectFileManager.computeLineDiff(currentContent, pastedReplacement)
                        },
                        enabled = pastedReplacement.isNotEmpty(),
                        modifier = Modifier.weight(1.4f)
                    ) {
                        Text("Preview Diff", style = MaterialTheme.typography.labelLarge)
                    }
                }
            } else {
                val lines = diffLines ?: emptyList()
                val addedCount = lines.count { it.type == DiffLineType.ADDED }
                val removedCount = lines.count { it.type == DiffLineType.REMOVED }

                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(
                        text = "+$addedCount added",
                        fontFamily = JetBrainsMonoFamily,
                        style = MaterialTheme.typography.labelMedium,
                        color = Color(0xFF16A34A)
                    )
                    Text(
                        text = "-$removedCount removed",
                        fontFamily = JetBrainsMonoFamily,
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.error
                    )
                }

                ClayCard(
                    containerColor = clay.sunken,
                    cornerRadius = 20.dp,
                    elevation = 0.dp,
                    contentPadding = PaddingValues(10.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 180.dp, max = 360.dp)
                ) {
                    LazyColumn(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        itemsIndexed(
                            items = lines,
                            key = { idx, line -> "${idx}_${line.type.name}_${line.oldLineNumber ?: -1}_${line.newLineNumber ?: -1}" },
                            contentType = { _, _ -> "diff_line" }
                        ) { _, line ->
                            val rowBg = when (line.type) {
                                DiffLineType.ADDED -> Color(0xFF16A34A).copy(alpha = if (clay.isDark) 0.24f else 0.14f)
                                DiffLineType.REMOVED -> Color(0xFFDC2626).copy(alpha = if (clay.isDark) 0.24f else 0.14f)
                                DiffLineType.CONTEXT -> Color.Transparent
                            }
                            val prefix = when (line.type) {
                                DiffLineType.ADDED -> "+"
                                DiffLineType.REMOVED -> "-"
                                DiffLineType.CONTEXT -> " "
                            }
                            val textColor = when (line.type) {
                                DiffLineType.ADDED -> if (clay.isDark) Color(0xFF86EFAC) else Color(0xFF166534)
                                DiffLineType.REMOVED -> if (clay.isDark) Color(0xFFFCA5A5) else Color(0xFF991B1B)
                                DiffLineType.CONTEXT -> clay.textSecondary
                            }
                            val lineNum = (line.newLineNumber ?: line.oldLineNumber ?: 0)
                                .toString()
                                .padStart(3, ' ')
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(rowBg)
                                    .padding(horizontal = 6.dp, vertical = 2.dp)
                            ) {
                                Text(
                                    text = "$lineNum $prefix ${line.content}",
                                    fontFamily = JetBrainsMonoFamily,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = textColor
                                )
                            }
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    ClayCapsuleButton(
                        onClick = { diffLines = null },
                        containerColor = clay.surface,
                        contentColor = clay.textPrimary,
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Back", style = MaterialTheme.typography.labelLarge)
                    }
                    ClayCapsuleButton(
                        onClick = {
                            onApplyReplacement(pastedReplacement)
                        },
                        modifier = Modifier.weight(1.4f)
                    ) {
                        Icon(Icons.Filled.Check, contentDescription = null)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Apply (Saves Snapshot)", style = MaterialTheme.typography.labelLarge)
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}
