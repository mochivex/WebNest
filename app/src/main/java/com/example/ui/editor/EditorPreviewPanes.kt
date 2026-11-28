package com.example.ui.editor

import android.view.ViewGroup
import android.webkit.WebView
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.Redo
import androidx.compose.material.icons.automirrored.filled.Undo
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.OpenInBrowser
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Terminal
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshots.SnapshotStateList
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.example.data.PreviewDeviceWidth
import com.example.engine.WebConsoleEntry
import com.example.ui.components.ClayCapsuleChip
import com.example.ui.components.clayPress
import com.example.ui.components.clayRaised
import com.example.ui.components.claySunken
import com.example.ui.components.rememberClayPalette
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.LocalWebNestMotion
import com.example.viewmodel.EditorViewPane

/**
 * Compact Soft Clay "Code | Preview" segmented switch for the editor top bar.
 */
@Composable
fun EditorModeSwitch(
    selectedPane: EditorViewPane,
    onSelect: (EditorViewPane) -> Unit,
    modifier: Modifier = Modifier,
    compact: Boolean = false
) {
    val clay = rememberClayPalette()
    val motion = LocalWebNestMotion.current
    Row(
        modifier = modifier
            .claySunken(
                sunkenColor = clay.sunken,
                highlightColor = clay.highlightShadow,
                shadowColor = clay.dropShadow,
                cornerRadius = 100.dp,
                depth = 2.dp,
                isDark = clay.isDark,
                flatTonalOnly = motion.shadowsDisabled
            )
            .padding(if (compact) 2.dp else 3.dp),
        horizontalArrangement = Arrangement.spacedBy(if (compact) 2.dp else 3.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        EditorViewPane.entries.forEach { pane ->
            val selected = pane == selectedPane
            val pillColor by animateColorAsState(
                targetValue = if (selected) MaterialTheme.colorScheme.primary else Color.Transparent,
                animationSpec = motion.tweenFast(),
                label = "editor_mode_bg"
            )
            val fg by animateColorAsState(
                targetValue = if (selected) MaterialTheme.colorScheme.onPrimary else clay.textSecondary,
                animationSpec = motion.tweenFast(),
                label = "editor_mode_fg"
            )
            val pillModifier = if (selected) {
                Modifier.clayRaised(
                    surfaceColor = pillColor,
                    highlightColor = clay.highlightShadow,
                    shadowColor = clay.dropShadow,
                    cornerRadius = 100.dp,
                    elevation = 3.dp,
                    isPressed = false,
                    isDark = clay.isDark,
                    flatTonalOnly = motion.shadowsDisabled
                )
            } else {
                Modifier
            }
            Box(
                modifier = pillModifier
                    .clayPress(
                        clipShape = CircleShape,
                        debounceMs = 150L,
                        onClick = { onSelect(pane) }
                    )
                    .padding(
                        horizontal = if (compact) 8.dp else 10.dp,
                        vertical = if (compact) 3.dp else 5.dp
                    )
                    .testTag("editor_pane_${pane.name.lowercase()}"),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = pane.label,
                    style = if (compact) MaterialTheme.typography.labelSmall else MaterialTheme.typography.labelMedium,
                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                    color = fg,
                    maxLines = 1
                )
            }
        }
    }
}

/**
 * Isolated leaf composable so cursor line/col updates never recompose toolbars, tabs, or Sora editor.
 */
@Composable
fun CursorPositionLabel(
    prefix: String,
    controller: SoraEditorController,
    color: Color,
    modifier: Modifier = Modifier
) {
    Text(
        text = "$prefix • Ln ${controller.cursorLine}, Col ${controller.cursorColumn}",
        fontFamily = JetBrainsMonoFamily,
        style = MaterialTheme.typography.labelSmall,
        color = color,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        modifier = modifier
    )
}

/**
 * Isolated leaf composable so Undo/Redo state changes never recompose the parent editor layout.
 */
@Composable
fun EditorUndoRedoButtons(
    controller: SoraEditorController,
    hasFallbackUndo: Boolean,
    hasFallbackRedo: Boolean,
    onUndo: () -> Unit,
    onRedo: () -> Unit,
    iconTint: Color
) {
    val canUndo = controller.canUndo || hasFallbackUndo
    val canRedo = controller.canRedo || hasFallbackRedo

    Row(verticalAlignment = Alignment.CenterVertically) {
        IconButton(
            onClick = onUndo,
            enabled = canUndo,
            modifier = Modifier.size(34.dp)
        ) {
            Icon(
                imageVector = Icons.AutoMirrored.Filled.Undo,
                contentDescription = "Undo",
                tint = if (canUndo) iconTint else iconTint.copy(alpha = 0.35f),
                modifier = Modifier.size(18.dp)
            )
        }
        IconButton(
            onClick = onRedo,
            enabled = canRedo,
            modifier = Modifier.size(34.dp)
        ) {
            Icon(
                imageVector = Icons.AutoMirrored.Filled.Redo,
                contentDescription = "Redo",
                tint = if (canRedo) iconTint else iconTint.copy(alpha = 0.35f),
                modifier = Modifier.size(18.dp)
            )
        }
    }
}

/**
 * Isolated minimap wrapper so reading controller.cursorLine/totalLines only redraws the minimap.
 */
@Composable
fun IsolatedCodeMinimapRail(
    content: String,
    controller: SoraEditorController,
    modifier: Modifier = Modifier
) {
    CodeMinimapRail(
        content = content,
        cursorLine = controller.cursorLine,
        totalLines = controller.totalLines,
        onJumpToLine = { controller.scrollToLineNoFocus(it) },
        modifier = modifier
    )
}

@Composable
fun SplitPreviewCollapsedBar(
    onExpand: () -> Unit,
    onOpenFullscreenPreview: () -> Unit,
    modifier: Modifier = Modifier
) {
    val clay = rememberClayPalette()
    Row(
        modifier = modifier
            .fillMaxWidth()
            .background(clay.surface)
            .clickable(onClick = onExpand)
            .padding(horizontal = 12.dp, vertical = 6.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(
                imageVector = Icons.Filled.KeyboardArrowUp,
                contentDescription = "Expand split preview",
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(18.dp)
            )
            Text(
                text = "Split Preview (collapsed)",
                style = MaterialTheme.typography.labelMedium,
                color = clay.textPrimary
            )
        }
        Text(
            text = "Fullscreen",
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier
                .clip(RoundedCornerShape(10.dp))
                .clickable(onClick = onOpenFullscreenPreview)
                .padding(horizontal = 8.dp, vertical = 2.dp)
        )
    }
}

@Composable
private fun PreviewConsoleBadgeButton(
    consoleLogs: SnapshotStateList<WebConsoleEntry>,
    onOpenConsole: () -> Unit,
    tint: Color
) {
    val hasError = consoleLogs.any { it.level.equals("ERROR", true) }
    Box {
        IconButton(onClick = onOpenConsole, modifier = Modifier.size(32.dp)) {
            Icon(
                imageVector = Icons.Filled.Terminal,
                contentDescription = "Console",
                tint = tint,
                modifier = Modifier.size(17.dp)
            )
        }
        if (hasError) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .size(9.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.error)
            )
        }
    }
}

@Composable
fun PlaygroundPreviewPane(
    webView: WebView,
    deviceWidth: PreviewDeviceWidth,
    consoleLogs: SnapshotStateList<WebConsoleEntry>,
    onReload: () -> Unit,
    onOpenInBrowser: () -> Unit,
    onSelectDeviceWidth: (PreviewDeviceWidth) -> Unit,
    onOpenConsole: () -> Unit,
    onCollapseSplit: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val clay = rememberClayPalette()
    var showWidthMenu by remember { mutableStateOf(false) }

    Column(modifier = modifier.background(clay.sunken)) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(clay.surface)
                .padding(horizontal = 6.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(2.dp),
                modifier = Modifier
                    .weight(1f)
                    .horizontalScroll(rememberScrollState())
            ) {
                IconButton(
                    onClick = { if (webView.canGoBack()) webView.goBack() },
                    modifier = Modifier.size(32.dp)
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Back",
                        tint = clay.textPrimary,
                        modifier = Modifier.size(16.dp)
                    )
                }
                IconButton(
                    onClick = { if (webView.canGoForward()) webView.goForward() },
                    modifier = Modifier.size(32.dp)
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                        contentDescription = "Forward",
                        tint = clay.textPrimary,
                        modifier = Modifier.size(16.dp)
                    )
                }
                IconButton(
                    onClick = onReload,
                    modifier = Modifier.size(32.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.Refresh,
                        contentDescription = "Reload",
                        tint = clay.textPrimary,
                        modifier = Modifier.size(16.dp)
                    )
                }
                Spacer(modifier = Modifier.width(2.dp))
                Box {
                    ClayCapsuleChip(
                        selected = deviceWidth != PreviewDeviceWidth.RESPONSIVE,
                        onClick = { showWidthMenu = true },
                        label = deviceWidth.label
                    )
                    DropdownMenu(
                        expanded = showWidthMenu,
                        onDismissRequest = { showWidthMenu = false },
                        containerColor = clay.surface,
                        shape = RoundedCornerShape(18.dp)
                    ) {
                        PreviewDeviceWidth.entries
                            .filter { it != PreviewDeviceWidth.CUSTOM }
                            .forEach { preset ->
                                DropdownMenuItem(
                                    text = { Text(preset.label, color = clay.textPrimary) },
                                    onClick = {
                                        showWidthMenu = false
                                        onSelectDeviceWidth(preset)
                                    }
                                )
                            }
                    }
                }
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                PreviewConsoleBadgeButton(
                    consoleLogs = consoleLogs,
                    onOpenConsole = onOpenConsole,
                    tint = clay.textPrimary
                )
                IconButton(onClick = onOpenInBrowser, modifier = Modifier.size(32.dp)) {
                    Icon(
                        imageVector = Icons.Filled.OpenInBrowser,
                        contentDescription = "Open in browser",
                        tint = clay.textPrimary,
                        modifier = Modifier.size(17.dp)
                    )
                }
                if (onCollapseSplit != null) {
                    IconButton(onClick = onCollapseSplit, modifier = Modifier.size(32.dp)) {
                        Icon(
                            imageVector = Icons.Filled.KeyboardArrowDown,
                            contentDescription = "Collapse split preview",
                            tint = clay.textSecondary,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            contentAlignment = Alignment.TopCenter
        ) {
            val frameWidthMod = when (val px = deviceWidth.widthPx) {
                null, -1 -> Modifier.fillMaxSize()
                else -> Modifier
                    .widthIn(max = px.dp)
                    .fillMaxSize()
            }
            AndroidView(
                factory = {
                    (webView.parent as? ViewGroup)?.removeView(webView)
                    webView
                },
                onRelease = { view ->
                    (view.parent as? ViewGroup)?.removeView(view)
                },
                modifier = frameWidthMod
            )
        }
    }
}

@Composable
fun ProjectPreviewPane(
    webView: WebView,
    liveReloadEnabled: Boolean,
    deviceWidth: PreviewDeviceWidth,
    consoleLogs: SnapshotStateList<WebConsoleEntry>,
    onReload: () -> Unit,
    onOpenInBrowser: () -> Unit,
    onToggleLiveReload: () -> Unit,
    onSelectDeviceWidth: (PreviewDeviceWidth) -> Unit,
    onOpenConsole: () -> Unit,
    onCollapseSplit: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val clay = rememberClayPalette()
    var showWidthMenu by remember { mutableStateOf(false) }

    Column(modifier = modifier.background(clay.sunken)) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(clay.surface)
                .padding(horizontal = 6.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(2.dp),
                modifier = Modifier
                    .weight(1f)
                    .horizontalScroll(rememberScrollState())
            ) {
                IconButton(
                    onClick = { if (webView.canGoBack()) webView.goBack() },
                    modifier = Modifier.size(32.dp)
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Back",
                        tint = clay.textPrimary,
                        modifier = Modifier.size(16.dp)
                    )
                }
                IconButton(
                    onClick = { if (webView.canGoForward()) webView.goForward() },
                    modifier = Modifier.size(32.dp)
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                        contentDescription = "Forward",
                        tint = clay.textPrimary,
                        modifier = Modifier.size(16.dp)
                    )
                }
                IconButton(
                    onClick = onReload,
                    modifier = Modifier.size(32.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.Refresh,
                        contentDescription = "Reload",
                        tint = clay.textPrimary,
                        modifier = Modifier.size(16.dp)
                    )
                }
                ClayCapsuleChip(
                    selected = liveReloadEnabled,
                    onClick = onToggleLiveReload,
                    label = if (liveReloadEnabled) "Auto" else "Manual"
                )
                Spacer(modifier = Modifier.width(4.dp))
                Box {
                    ClayCapsuleChip(
                        selected = deviceWidth != PreviewDeviceWidth.RESPONSIVE,
                        onClick = { showWidthMenu = true },
                        label = deviceWidth.label
                    )
                    DropdownMenu(
                        expanded = showWidthMenu,
                        onDismissRequest = { showWidthMenu = false },
                        containerColor = clay.surface,
                        shape = RoundedCornerShape(18.dp)
                    ) {
                        PreviewDeviceWidth.entries
                            .filter { it != PreviewDeviceWidth.CUSTOM }
                            .forEach { preset ->
                                DropdownMenuItem(
                                    text = { Text(preset.label, color = clay.textPrimary) },
                                    onClick = {
                                        showWidthMenu = false
                                        onSelectDeviceWidth(preset)
                                    }
                                )
                            }
                    }
                }
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                PreviewConsoleBadgeButton(
                    consoleLogs = consoleLogs,
                    onOpenConsole = onOpenConsole,
                    tint = clay.textPrimary
                )
                IconButton(onClick = onOpenInBrowser, modifier = Modifier.size(32.dp)) {
                    Icon(
                        imageVector = Icons.Filled.OpenInBrowser,
                        contentDescription = "Open in browser",
                        tint = clay.textPrimary,
                        modifier = Modifier.size(17.dp)
                    )
                }
                if (onCollapseSplit != null) {
                    IconButton(onClick = onCollapseSplit, modifier = Modifier.size(32.dp)) {
                        Icon(
                            imageVector = Icons.Filled.KeyboardArrowDown,
                            contentDescription = "Collapse split preview",
                            tint = clay.textSecondary,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            contentAlignment = Alignment.TopCenter
        ) {
            val frameWidthMod = when (val px = deviceWidth.widthPx) {
                null, -1 -> Modifier.fillMaxSize()
                else -> Modifier
                    .widthIn(max = px.dp)
                    .fillMaxSize()
            }
            AndroidView(
                factory = {
                    (webView.parent as? ViewGroup)?.removeView(webView)
                    webView
                },
                onRelease = { view ->
                    (view.parent as? ViewGroup)?.removeView(view)
                },
                modifier = frameWidthMod
            )
        }
    }
}
