package com.example.ui.editor

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.EditorFontPreset
import com.example.data.EditorThemePreset
import com.example.data.WebNestPreferences
import com.example.ui.components.ClayCapsuleButton
import com.example.ui.components.ClaySlider
import com.example.ui.components.ClayCapsuleChip
import com.example.ui.components.ClayCard
import com.example.ui.components.ClayCircularIconButton
import com.example.ui.components.ClaySegmentedControl
import com.example.ui.components.ClaySunkenTextField
import com.example.ui.components.ClayToggleRow
import com.example.ui.components.rememberClayPalette
import kotlin.math.roundToInt

/**
 * Fast sampled Compose minimap rail synced with SoraEditorController.
 * Samples up to 140 lines so even 1MB+ files draw cleanly at 60fps.
 */
@Composable
fun CodeMinimapRail(
    content: String,
    cursorLine: Int,
    totalLines: Int,
    onJumpToLine: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val clay = rememberClayPalette()
    val primaryColor = MaterialTheme.colorScheme.primary

    var lineWidths by remember { mutableStateOf(listOf(0.2f)) }
    LaunchedEffect(content.length, totalLines) {
        if (content.length > 40_000) delay(180)
        val sampled = withContext(Dispatchers.Default) {
            val rawLines = content.lineSequence().take(2400).toList()
            if (rawLines.isEmpty()) listOf(0.2f)
            else {
                val maxSamples = 140
                val step = (rawLines.size.toFloat() / maxSamples).coerceAtLeast(1f)
                buildList {
                    var idx = 0f
                    while (idx.toInt() < rawLines.size && size < maxSamples) {
                        val line = rawLines[idx.toInt()]
                        val ratio = (line.length.coerceAtMost(90) / 90f).coerceIn(0.08f, 1f)
                        add(if (line.isBlank()) 0f else ratio)
                        idx += step
                    }
                }
            }
        }
        lineWidths = sampled
    }

    val safeTotal = totalLines.coerceAtLeast(1)
    val cursorFrac = ((cursorLine - 1).toFloat() / safeTotal.toFloat()).coerceIn(0f, 1f)

    Canvas(
        modifier = modifier
            .width(44.dp)
            .fillMaxHeight()
            .background(clay.surface.copy(alpha = 0.85f))
            .padding(horizontal = 4.dp, vertical = 6.dp)
            .pointerInput(safeTotal) {
                detectTapGestures { offset ->
                    val frac = (offset.y / size.height.coerceAtLeast(1)).coerceIn(0f, 1f)
                    val target = (frac * safeTotal).roundToInt().coerceIn(1, safeTotal)
                    onJumpToLine(target)
                }
            }
            .pointerInput(safeTotal) {
                detectDragGestures { change, _ ->
                    change.consume()
                    val frac = (change.position.y / size.height.coerceAtLeast(1)).coerceIn(0f, 1f)
                    val target = (frac * safeTotal).roundToInt().coerceIn(1, safeTotal)
                    onJumpToLine(target)
                }
            }
    ) {
        val bandH = (size.height * 0.12f).coerceIn(18f, size.height)
        val bandTop = (cursorFrac * (size.height - bandH)).coerceIn(0f, (size.height - bandH).coerceAtLeast(0f))
        drawRoundRect(
            color = primaryColor.copy(alpha = 0.16f),
            topLeft = Offset(0f, bandTop),
            size = Size(size.width, bandH),
            cornerRadius = CornerRadius(6f, 6f)
        )

        val n = lineWidths.size.coerceAtLeast(1)
        val rowPitch = (size.height / n.toFloat()).coerceAtLeast(2f)
        val barH = (rowPitch * 0.58f).coerceIn(1.5f, 3.5f)
        val barColor = clay.textSecondary.copy(alpha = 0.46f)

        for (i in 0 until n) {
            val wFrac = lineWidths[i]
            if (wFrac > 0f) {
                val y = i * rowPitch
                if (y <= size.height - barH) {
                    drawRoundRect(
                        color = barColor,
                        topLeft = Offset(2f, y),
                        size = Size((size.width - 4f) * wFrac, barH),
                        cornerRadius = CornerRadius(2f, 2f)
                    )
                }
            }
        }

        val cursorY = (cursorFrac * (size.height - 4f)).coerceIn(0f, size.height - 4f)
        drawRoundRect(
            color = primaryColor,
            topLeft = Offset(0f, cursorY),
            size = Size(size.width, 3.dp.toPx()),
            cornerRadius = CornerRadius(3f, 3f)
        )
    }
}

@Composable
fun EditorFindReplaceBar(
    visible: Boolean,
    findQuery: String,
    onFindQueryChange: (String) -> Unit,
    replaceQuery: String,
    onReplaceQueryChange: (String) -> Unit,
    caseSensitive: Boolean,
    onToggleCaseSensitive: () -> Unit,
    wholeWord: Boolean,
    onToggleWholeWord: () -> Unit,
    useRegex: Boolean,
    onToggleRegex: () -> Unit,
    onFindPrevious: () -> Unit,
    onFindNext: () -> Unit,
    onReplaceCurrent: () -> Unit,
    onReplaceAll: () -> Unit,
    onClose: () -> Unit
) {
    val clay = rememberClayPalette()
    AnimatedVisibility(visible = visible) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(clay.surface)
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                ClaySunkenTextField(
                    value = findQuery,
                    onValueChange = onFindQueryChange,
                    placeholder = "Find...",
                    cornerRadius = 14.dp,
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                    modifier = Modifier.weight(1f)
                )
                ClayCircularIconButton(
                    onClick = onFindPrevious,
                    icon = Icons.Filled.KeyboardArrowUp,
                    contentDescription = "Previous match",
                    size = 38.dp
                )
                ClayCircularIconButton(
                    onClick = onFindNext,
                    icon = Icons.Filled.KeyboardArrowDown,
                    contentDescription = "Next match",
                    size = 38.dp
                )
                ClayCircularIconButton(
                    onClick = onClose,
                    icon = Icons.Filled.Close,
                    contentDescription = "Close Find",
                    size = 38.dp
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                ClaySunkenTextField(
                    value = replaceQuery,
                    onValueChange = onReplaceQueryChange,
                    placeholder = "Replace...",
                    cornerRadius = 14.dp,
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                    modifier = Modifier.weight(1f)
                )
                ClayCapsuleButton(
                    onClick = onReplaceCurrent,
                    containerColor = clay.periwinkle,
                    contentColor = clay.textPrimary,
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                ) {
                    Text("Replace", style = MaterialTheme.typography.labelSmall)
                }
                ClayCapsuleButton(
                    onClick = onReplaceAll,
                    containerColor = clay.mint,
                    contentColor = clay.textPrimary,
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                ) {
                    Text("All", style = MaterialTheme.typography.labelSmall)
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                ClayCapsuleChip(
                    selected = caseSensitive,
                    onClick = onToggleCaseSensitive,
                    label = "Aa"
                )
                ClayCapsuleChip(
                    selected = wholeWord,
                    onClick = onToggleWholeWord,
                    label = "Whole"
                )
                ClayCapsuleChip(
                    selected = useRegex,
                    onClick = onToggleRegex,
                    label = "Regex"
                )
            }
        }
    }
}

@Composable
fun EditorGoToLineDialog(
    onDismiss: () -> Unit,
    onJumpToLine: (Int) -> Unit
) {
    val clay = rememberClayPalette()
    var lineInput by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = clay.surface,
        shape = RoundedCornerShape(28.dp),
        title = { Text("Go to Line", color = clay.textPrimary) },
        text = {
            ClaySunkenTextField(
                value = lineInput,
                onValueChange = { lineInput = it.filter { ch -> ch.isDigit() }.take(6) },
                placeholder = "Line number (e.g. 42)",
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                cornerRadius = 16.dp,
                modifier = Modifier.fillMaxWidth()
            )
        },
        confirmButton = {
            ClayCapsuleButton(
                onClick = {
                    val ln = lineInput.toIntOrNull()
                    if (ln != null && ln > 0) onJumpToLine(ln)
                    onDismiss()
                },
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp)
            ) {
                Text("Jump", style = MaterialTheme.typography.labelLarge)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun EditorSettingsSheet(
    preferences: WebNestPreferences,
    onDismiss: () -> Unit,
    onUpdateEditorTheme: (EditorThemePreset) -> Unit,
    onUpdateEditorFontSize: (Float) -> Unit,
    onUpdateEditorFontFamily: (EditorFontPreset) -> Unit,
    onUpdateEditorTabSize: (Int) -> Unit,
    onUpdateEditorWordWrap: (Boolean) -> Unit,
    onUpdateEditorAutoSave: (Boolean) -> Unit,
    onUpdateEditorLineNumbers: (Boolean) -> Unit,
    onUpdateEditorLigatures: (Boolean) -> Unit,
    onUpdateEditorMinimap: (Boolean) -> Unit,
    onUpdateSplitPreview: (Boolean) -> Unit,
    onUpdateLiveReload: (Boolean) -> Unit
) {
    val clay = rememberClayPalette()
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = clay.background,
        shape = RoundedCornerShape(topStart = 30.dp, topEnd = 30.dp)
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
                Text("Editor Settings", style = MaterialTheme.typography.titleLarge, color = clay.textPrimary)
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Filled.Close, contentDescription = "Close", tint = clay.textSecondary)
                }
            }

            Text("Editor Theme", style = MaterialTheme.typography.labelLarge, color = clay.textSecondary)
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                EditorThemePreset.entries.forEach { theme ->
                    ClayCapsuleChip(
                        selected = preferences.editorTheme == theme,
                        onClick = { onUpdateEditorTheme(theme) },
                        label = theme.label
                    )
                }
            }

            Text("Font Family", style = MaterialTheme.typography.labelLarge, color = clay.textSecondary)
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                EditorFontPreset.entries.forEach { font ->
                    ClayCapsuleChip(
                        selected = preferences.editorFontFamily == font,
                        onClick = { onUpdateEditorFontFamily(font) },
                        label = font.label
                    )
                }
            }

            ClayCard(cornerRadius = 24.dp, contentPadding = PaddingValues(16.dp)) {
                Text(
                    text = "Font Size: ${preferences.editorFontSizeSp.roundToInt()} sp",
                    style = MaterialTheme.typography.titleSmall,
                    color = clay.textPrimary
                )
                ClaySlider(
                    value = preferences.editorFontSizeSp,
                    onValueChange = { onUpdateEditorFontSize(it) },
                    valueRange = 10f..26f
                )

                HorizontalDivider(color = clay.divider)
                Spacer(modifier = Modifier.height(10.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Tab Size", style = MaterialTheme.typography.titleSmall, color = clay.textPrimary)
                    ClaySegmentedControl(
                        items = listOf(2, 4),
                        selectedItem = preferences.editorTabSize,
                        onSelect = onUpdateEditorTabSize,
                        labelProvider = { "$it spaces" }
                    )
                }

                Spacer(modifier = Modifier.height(8.dp))
                HorizontalDivider(color = clay.divider)
                ClayToggleRow(
                    title = "Auto-save (${String.format(java.util.Locale.US, "%.1fs", preferences.editorAutoSaveDelayMs / 1000f)})",
                    checked = preferences.editorAutoSave,
                    onCheckedChange = onUpdateEditorAutoSave
                )
                HorizontalDivider(color = clay.divider)
                ClayToggleRow(
                    title = "Split preview (half screen)",
                    subtitle = "Show live preview below code (off by default)",
                    checked = preferences.editorSplitPreviewEnabled,
                    onCheckedChange = onUpdateSplitPreview
                )
                HorizontalDivider(color = clay.divider)
                ClayToggleRow(
                    title = "Live Reload in Preview",
                    checked = preferences.liveReloadEnabled,
                    onCheckedChange = onUpdateLiveReload
                )
                HorizontalDivider(color = clay.divider)
                ClayToggleRow(
                    title = "Word Wrap",
                    checked = preferences.editorWordWrap,
                    onCheckedChange = onUpdateEditorWordWrap
                )
                HorizontalDivider(color = clay.divider)
                ClayToggleRow(
                    title = "Line Numbers",
                    checked = preferences.editorLineNumbers,
                    onCheckedChange = onUpdateEditorLineNumbers
                )
                HorizontalDivider(color = clay.divider)
                ClayToggleRow(
                    title = "Minimap Rail",
                    checked = preferences.editorMinimapEnabled,
                    onCheckedChange = onUpdateEditorMinimap
                )
                HorizontalDivider(color = clay.divider)
                ClayToggleRow(
                    title = "Font Ligatures",
                    checked = preferences.editorLigatures,
                    onCheckedChange = onUpdateEditorLigatures
                )
            }

            Spacer(modifier = Modifier.height(18.dp))
        }
    }
}
