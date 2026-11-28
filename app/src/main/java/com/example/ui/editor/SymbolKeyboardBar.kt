package com.example.ui.editor

import android.os.SystemClock
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Redo
import androidx.compose.material.icons.automirrored.filled.Undo
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.parseCustomSymbols
import com.example.ui.components.clayRaised
import com.example.ui.components.rememberClayPalette
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.LocalWebNestMotion

private data class SymbolKeySpec(
    val label: String,
    val action: SymbolKeyAction,
    val icon: ImageVector? = null,
    val enabled: Boolean = true
)

sealed interface SymbolKeyAction {
    data object Undo : SymbolKeyAction
    data object Redo : SymbolKeyAction
    data object SmartTab : SymbolKeyAction
    data class Insert(val text: String) : SymbolKeyAction
    data class MoveCursor(val dx: Int, val dy: Int) : SymbolKeyAction
}

private val NAV_ARROW_KEYS = listOf(
    SymbolKeySpec("←", SymbolKeyAction.MoveCursor(-1, 0)),
    SymbolKeySpec("↑", SymbolKeyAction.MoveCursor(0, -1)),
    SymbolKeySpec("↓", SymbolKeyAction.MoveCursor(0, 1)),
    SymbolKeySpec("→", SymbolKeyAction.MoveCursor(1, 0))
)

@Composable
fun SymbolKeyboardBar(
    onAction: (SymbolKeyAction) -> Unit,
    modifier: Modifier = Modifier,
    customSymbolsRaw: String = "",
    canUndo: Boolean = false,
    canRedo: Boolean = false
) {
    val clay = rememberClayPalette()
    val motion = LocalWebNestMotion.current
    val view = LocalView.current

    val keys = remember(customSymbolsRaw, canUndo, canRedo) {
        val history = listOf(
            SymbolKeySpec(
                label = "Undo",
                action = SymbolKeyAction.Undo,
                icon = Icons.AutoMirrored.Filled.Undo,
                enabled = canUndo
            ),
            SymbolKeySpec(
                label = "Redo",
                action = SymbolKeyAction.Redo,
                icon = Icons.AutoMirrored.Filled.Redo,
                enabled = canRedo
            )
        )
        val tab = listOf(SymbolKeySpec("Tab", SymbolKeyAction.SmartTab))
        val middle = parseCustomSymbols(customSymbolsRaw).map { sym ->
            SymbolKeySpec(sym, SymbolKeyAction.Insert(sym))
        }
        history + tab + middle + NAV_ARROW_KEYS
    }

    Row(
        modifier = modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState())
            .padding(horizontal = 8.dp, vertical = 4.dp)
            .testTag("editor_symbol_bar"),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        val lastClickMs = remember { longArrayOf(0L) }
        keys.forEach { spec ->
            val isTab = spec.action is SymbolKeyAction.SmartTab
            val isArrow = spec.action is SymbolKeyAction.MoveCursor
            val isHistory = spec.action is SymbolKeyAction.Undo || spec.action is SymbolKeyAction.Redo
            val bg = when {
                isTab -> clay.periwinkle
                isArrow -> clay.mint
                isHistory -> clay.lilac
                else -> clay.surface
            }
            val minW = if (isTab) 46.dp else 34.dp
            Box(
                modifier = Modifier
                    .defaultMinSize(minWidth = minW)
                    .height(34.dp)
                    .alpha(if (spec.enabled) 1f else 0.4f)
                    .clayRaised(
                        surfaceColor = bg,
                        highlightColor = clay.highlightShadow,
                        shadowColor = clay.dropShadow,
                        cornerRadius = 100.dp,
                        elevation = if (spec.enabled) 2.dp else 0.dp,
                        isDark = clay.isDark,
                        flatTonalOnly = motion.shadowsDisabled || !spec.enabled
                    )
                    .clip(CircleShape)
                    .clickable(
                        enabled = spec.enabled,
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null
                    ) {
                        val now = SystemClock.uptimeMillis()
                        if (now - lastClickMs[0] >= 35L) {
                            lastClickMs[0] = now
                            motion.performTapHaptic(view)
                            onAction(spec.action)
                        }
                    }
                    .padding(horizontal = 10.dp),
                contentAlignment = Alignment.Center
            ) {
                if (spec.icon != null) {
                    Icon(
                        imageVector = spec.icon,
                        contentDescription = spec.label,
                        tint = clay.textPrimary,
                        modifier = Modifier.size(16.dp)
                    )
                } else {
                    Text(
                        text = spec.label,
                        fontFamily = JetBrainsMonoFamily,
                        fontWeight = if (isTab) FontWeight.SemiBold else FontWeight.Medium,
                        style = MaterialTheme.typography.labelMedium,
                        color = clay.textPrimary,
                        maxLines = 1
                    )
                }
            }
        }
    }
}
