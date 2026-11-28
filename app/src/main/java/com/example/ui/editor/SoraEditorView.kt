package com.example.ui.editor

import android.graphics.Typeface
import android.view.ViewGroup
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.res.ResourcesCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import com.example.R
import com.example.data.EditorFontPreset
import com.example.data.WebNestPreferences
import com.example.engine.EmmetExpander
import io.github.rosemoe.sora.event.ContentChangeEvent
import io.github.rosemoe.sora.event.SelectionChangeEvent
import io.github.rosemoe.sora.widget.CodeEditor
import io.github.rosemoe.sora.widget.EditorSearcher
import kotlinx.coroutines.delay

private val HTML_VOID_TAGS = setOf(
    "area", "base", "br", "col", "embed", "hr", "img", "input",
    "link", "meta", "param", "source", "track", "wbr"
)

private val HTML_OPENING_TAG_AT_END = Regex("""<([a-zA-Z][a-zA-Z0-9:-]*)(?:\s[^<>]*)?>$""")

class SoraEditorController {
    internal var editor: CodeEditor? = null
    internal var isProgrammaticUpdate: Boolean = false

    var canUndo by mutableStateOf(false)
        internal set
    var canRedo by mutableStateOf(false)
        internal set
    var cursorLine by mutableIntStateOf(1)
        internal set
    var cursorColumn by mutableIntStateOf(1)
        internal set
    var selectionEndLine by mutableIntStateOf(1)
        internal set
    var selectionEndColumn by mutableIntStateOf(1)
        internal set
    var totalLines by mutableIntStateOf(1)
        internal set

    fun getText(): String = editor?.text?.toString() ?: ""

    fun setText(text: String) {
        val ed = editor ?: return
        isProgrammaticUpdate = true
        try {
            ed.setText(text)
            totalLines = ed.lineCount.coerceAtLeast(1)
            refreshUndoRedo()
        } finally {
            isProgrammaticUpdate = false
        }
    }

    fun undo() {
        editor?.undo()
        refreshUndoRedo()
    }

    fun redo() {
        editor?.redo()
        refreshUndoRedo()
    }

    fun refreshUndoRedo() {
        val ed = editor ?: return
        canUndo = ed.canUndo()
        canRedo = ed.canRedo()
        totalLines = ed.lineCount.coerceAtLeast(1)
    }

    fun insertText(text: String) {
        val ed = editor ?: return
        ed.insertText(text, text.length)
        refreshUndoRedo()
    }

    fun handleSmartTab(tabSize: Int) {
        val ed = editor ?: return
        val cursor = ed.cursor
        val lineIdx = cursor.leftLine
        val colIdx = cursor.leftColumn
        val lineStr = ed.text.getLineString(lineIdx)
        val beforeCursor = lineStr.substring(0, colIdx.coerceIn(0, lineStr.length))
        val indentUnit = " ".repeat(tabSize.coerceIn(2, 4))

        val expansion = EmmetExpander.tryExpand(beforeCursor, indentUnit)
        if (expansion != null) {
            val (abbrLen, expanded) = expansion
            val startCol = (colIdx - abbrLen).coerceAtLeast(0)
            ed.text.replace(lineIdx, startCol, lineIdx, colIdx, expanded)
        } else {
            ed.insertText(indentUnit, indentUnit.length)
        }
        refreshUndoRedo()
    }

    fun moveCursor(dx: Int, dy: Int) {
        val ed = editor ?: return
        val cursor = ed.cursor
        val targetLine = (cursor.leftLine + dy).coerceIn(0, (ed.lineCount - 1).coerceAtLeast(0))
        val maxCol = ed.text.getColumnCount(targetLine)
        val targetCol = if (dy != 0) {
            cursor.leftColumn.coerceIn(0, maxCol)
        } else {
            (cursor.leftColumn + dx).coerceIn(0, maxCol)
        }
        ed.setSelection(targetLine, targetCol)
    }

    fun setSelectionSafe(
        oneBasedLine: Int,
        oneBasedCol: Int,
        oneBasedEndLine: Int = oneBasedLine,
        oneBasedEndCol: Int = oneBasedCol
    ) {
        val ed = editor ?: return
        val maxLine = (ed.lineCount - 1).coerceAtLeast(0)
        val lineIdx = (oneBasedLine - 1).coerceIn(0, maxLine)
        val maxCol = ed.text.getColumnCount(lineIdx)
        val colIdx = (oneBasedCol - 1).coerceIn(0, maxCol)

        val endLineIdx = (oneBasedEndLine - 1).coerceIn(0, maxLine)
        val maxEndCol = ed.text.getColumnCount(endLineIdx)
        val endColIdx = (oneBasedEndCol - 1).coerceIn(0, maxEndCol)

        if (endLineIdx != lineIdx || endColIdx != colIdx) {
            ed.setSelectionRegion(lineIdx, colIdx, endLineIdx, endColIdx)
        } else {
            ed.setSelection(lineIdx, colIdx)
        }
        cursorLine = lineIdx + 1
        cursorColumn = colIdx + 1
        selectionEndLine = endLineIdx + 1
        selectionEndColumn = endColIdx + 1
    }

    fun jumpToLine(oneBasedLine: Int) {
        val ed = editor ?: return
        val target = (oneBasedLine - 1).coerceIn(0, (ed.lineCount - 1).coerceAtLeast(0))
        ed.jumpToLine(target)
        ed.requestFocus()
        cursorLine = target + 1
    }

    fun scrollToLineNoFocus(oneBasedLine: Int) {
        val ed = editor ?: return
        val target = (oneBasedLine - 1).coerceIn(0, (ed.lineCount - 1).coerceAtLeast(0))
        ed.jumpToLine(target)
    }

    fun toggleLineComment(extension: String) {
        val ed = editor ?: return
        val lineIdx = ed.cursor.leftLine
        val lineText = ed.text.getLineString(lineIdx)
        val trimmed = lineText.trimStart()
        val leadingSpaces = lineText.length - trimmed.length
        val ext = extension.lowercase()

        when (ext) {
            "html", "htm", "svg", "xml" -> {
                if (trimmed.startsWith("<!--") && trimmed.endsWith("-->")) {
                    val inner = trimmed.removePrefix("<!--").removeSuffix("-->").trim()
                    val replacement = " ".repeat(leadingSpaces) + inner
                    ed.text.replace(lineIdx, 0, lineIdx, lineText.length, replacement)
                } else {
                    val replacement = " ".repeat(leadingSpaces) + "<!-- $trimmed -->"
                    ed.text.replace(lineIdx, 0, lineIdx, lineText.length, replacement)
                }
            }
            "css" -> {
                if (trimmed.startsWith("/*") && trimmed.endsWith("*/")) {
                    val inner = trimmed.removePrefix("/*").removeSuffix("*/").trim()
                    val replacement = " ".repeat(leadingSpaces) + inner
                    ed.text.replace(lineIdx, 0, lineIdx, lineText.length, replacement)
                } else {
                    val replacement = " ".repeat(leadingSpaces) + "/* $trimmed */"
                    ed.text.replace(lineIdx, 0, lineIdx, lineText.length, replacement)
                }
            }
            else -> {
                if (trimmed.startsWith("//")) {
                    val inner = trimmed.removePrefix("//").let { if (it.startsWith(" ")) it.drop(1) else it }
                    val replacement = " ".repeat(leadingSpaces) + inner
                    ed.text.replace(lineIdx, 0, lineIdx, lineText.length, replacement)
                } else {
                    val replacement = " ".repeat(leadingSpaces) + "// $trimmed"
                    ed.text.replace(lineIdx, 0, lineIdx, lineText.length, replacement)
                }
            }
        }
        refreshUndoRedo()
    }

    fun duplicateCurrentLine() {
        val ed = editor ?: return
        val lineIdx = ed.cursor.leftLine
        val lineText = ed.text.getLineString(lineIdx)
        ed.text.insert(lineIdx, ed.text.getColumnCount(lineIdx), "\n$lineText")
        ed.setSelection(lineIdx + 1, ed.cursor.leftColumn.coerceAtMost(lineText.length))
        refreshUndoRedo()
    }

    fun moveLineUp() {
        val ed = editor ?: return
        val lineIdx = ed.cursor.leftLine
        if (lineIdx <= 0) return
        val current = ed.text.getLineString(lineIdx)
        val above = ed.text.getLineString(lineIdx - 1)
        val col = ed.cursor.leftColumn
        ed.text.replace(lineIdx - 1, 0, lineIdx, current.length, "$current\n$above")
        ed.setSelection(lineIdx - 1, col.coerceAtMost(current.length))
        refreshUndoRedo()
    }

    fun moveLineDown() {
        val ed = editor ?: return
        val lineIdx = ed.cursor.leftLine
        if (lineIdx >= ed.lineCount - 1) return
        val current = ed.text.getLineString(lineIdx)
        val below = ed.text.getLineString(lineIdx + 1)
        val col = ed.cursor.leftColumn
        ed.text.replace(lineIdx, 0, lineIdx + 1, below.length, "$below\n$current")
        ed.setSelection(lineIdx + 1, col.coerceAtMost(current.length))
        refreshUndoRedo()
    }

    fun search(query: String, caseSensitive: Boolean, wholeWord: Boolean, useRegex: Boolean) {
        val ed = editor ?: return
        if (query.isEmpty()) {
            ed.searcher.stopSearch()
            return
        }
        val type = when {
            useRegex -> EditorSearcher.SearchOptions.TYPE_REGULAR_EXPRESSION
            wholeWord -> EditorSearcher.SearchOptions.TYPE_WHOLE_WORD
            else -> EditorSearcher.SearchOptions.TYPE_NORMAL
        }
        runCatching {
            ed.searcher.search(query, EditorSearcher.SearchOptions(type, !caseSensitive))
        }
    }

    fun stopSearch() {
        editor?.searcher?.stopSearch()
    }

    fun findNext() {
        editor?.searcher?.gotoNext()
    }

    fun findPrevious() {
        editor?.searcher?.gotoPrevious()
    }

    fun replaceCurrent(replacement: String) {
        editor?.searcher?.replaceCurrentMatch(replacement)
        refreshUndoRedo()
    }

    fun replaceAll(replacement: String) {
        editor?.searcher?.replaceAll(replacement)
        refreshUndoRedo()
    }
}

private fun tryAutoCloseHtmlTag(ed: CodeEditor, event: ContentChangeEvent, controller: SoraEditorController) {
    if (event.action != ContentChangeEvent.ACTION_INSERT) return
    val inserted = event.changedText?.toString() ?: return
    if (inserted != ">") return

    val lineIdx = event.changeEnd.line
    val colIdx = event.changeEnd.column
    val lineText = runCatching { ed.text.getLineString(lineIdx) }.getOrNull() ?: return
    if (colIdx <= 0 || colIdx > lineText.length) return

    val before = lineText.substring(0, colIdx)
    if (before.endsWith("/>") || before.endsWith("-->")) return

    val match = HTML_OPENING_TAG_AT_END.find(before) ?: return
    val wholeMatch = match.value
    if (wholeMatch.startsWith("</") || wholeMatch.startsWith("<!") || wholeMatch.startsWith("<?")) return

    val tagName = match.groupValues[1]
    if (tagName.lowercase() in HTML_VOID_TAGS) return

    val after = lineText.substring(colIdx)
    if (after.startsWith("</$tagName>", ignoreCase = true)) return

    controller.isProgrammaticUpdate = true
    try {
        ed.text.insert(lineIdx, colIdx, "</$tagName>")
        ed.setSelection(lineIdx, colIdx)
    } finally {
        controller.isProgrammaticUpdate = false
    }
}

@Composable
fun SoraCodeEditorView(
    fileKey: String,
    initialContent: String,
    fileExtension: String,
    preferences: WebNestPreferences,
    isAppDark: Boolean,
    controller: SoraEditorController,
    onContentChanged: (String) -> Unit,
    modifier: Modifier = Modifier,
    initialCursorLine: Int = 1,
    initialCursorColumn: Int = 1,
    initialSelectionEndLine: Int = initialCursorLine,
    initialSelectionEndColumn: Int = initialCursorColumn,
    onDirtySignal: () -> Unit = {},
    onCursorChanged: (line: Int, col: Int, endLine: Int, endCol: Int) -> Unit = { _, _, _, _ -> },
    onFlushStateOnDispose: (text: String, line: Int, col: Int, endLine: Int, endCol: Int) -> Unit = { _, _, _, _, _ -> }
) {
    var appliedFileKey by remember { mutableStateOf<String?>(null) }
    var appliedExtension by remember { mutableStateOf<String?>(null) }
    var appliedThemeKey by remember { mutableStateOf<String?>(null) }
    var appliedFontKey by remember { mutableStateOf<String?>(null) }
    var appliedFontSizeSp by remember { mutableFloatStateOf(-1f) }
    var appliedTabSize by remember { mutableIntStateOf(-1) }
    var appliedWordWrap by remember { mutableStateOf<Boolean?>(null) }
    var appliedLineNumbers by remember { mutableStateOf<Boolean?>(null) }
    var appliedAutoCloseBrackets by remember { mutableStateOf<Boolean?>(null) }
    var contentRevision by remember { mutableIntStateOf(0) }
    var cursorRevision by remember { mutableIntStateOf(0) }
    var dirtyNotifiedForKey by remember { mutableStateOf(false) }

    val latestExt by rememberUpdatedState(fileExtension)
    val latestOnContentChanged by rememberUpdatedState(onContentChanged)
    val latestOnDirtySignal by rememberUpdatedState(onDirtySignal)
    val latestOnCursorChanged by rememberUpdatedState(onCursorChanged)
    val latestOnFlushStateOnDispose by rememberUpdatedState(onFlushStateOnDispose)

    // Debounced content extraction so large files never serialize the entire buffer per keystroke
    LaunchedEffect(contentRevision, appliedFileKey) {
        if (contentRevision <= 0) return@LaunchedEffect
        val ed = controller.editor ?: return@LaunchedEffect
        val waitMs = if (ed.text.length > 50_000) 850L else 280L
        delay(waitMs)
        latestOnContentChanged(ed.text.toString())
    }

    // Debounced cursor/selection sync to ViewModel so typing doesn't recompose the whole screen
    LaunchedEffect(cursorRevision, appliedFileKey) {
        if (cursorRevision <= 0) return@LaunchedEffect
        delay(450)
        latestOnCursorChanged(
            controller.cursorLine,
            controller.cursorColumn,
            controller.selectionEndLine,
            controller.selectionEndColumn
        )
    }

    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_PAUSE) {
                controller.editor?.let { ed ->
                    runCatching {
                        val c = ed.cursor
                        latestOnFlushStateOnDispose(
                            ed.text.toString(),
                            c.leftLine + 1,
                            c.leftColumn + 1,
                            c.rightLine + 1,
                            c.rightColumn + 1
                        )
                    }
                }
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            controller.editor?.let { ed ->
                runCatching {
                    val c = ed.cursor
                    latestOnFlushStateOnDispose(
                        ed.text.toString(),
                        c.leftLine + 1,
                        c.leftColumn + 1,
                        c.rightLine + 1,
                        c.rightColumn + 1
                    )
                }
                ed.release()
            }
            controller.editor = null
        }
    }

    AndroidView(
        modifier = modifier,
        factory = { context ->
            CodeEditor(context).apply {
                layoutParams = ViewGroup.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.MATCH_PARENT
                )
                isScalable = true
                setLineSpacing(2f, 1.15f)
                isHighlightCurrentLine = true
                isHighlightBracketPair = true
                props.apply {
                    symbolPairAutoCompletion = true
                    autoIndent = true
                    drawSideBlockLine = true
                    stickyScroll = false
                }
                controller.editor = this

                addOnLayoutChangeListener { _, _, top, _, bottom, _, oldTop, _, oldBottom ->
                    val oldH = oldBottom - oldTop
                    val newH = bottom - top
                    if (newH > 0 && newH < oldH && (isFocused || hasFocus())) {
                        post {
                            runCatching { ensureSelectionVisible() }
                        }
                    }
                }

                subscribeAlways(ContentChangeEvent::class.java) { event ->
                    controller.refreshUndoRedo()
                    if (!controller.isProgrammaticUpdate) {
                        val ext = latestExt.lowercase()
                        if (ext == "html" || ext == "htm") {
                            tryAutoCloseHtmlTag(this, event, controller)
                        }
                        if (!dirtyNotifiedForKey) {
                            dirtyNotifiedForKey = true
                            latestOnDirtySignal()
                        }
                        contentRevision++
                    }
                }

                subscribeAlways(SelectionChangeEvent::class.java) { event ->
                    val ln = event.left.line + 1
                    val col = event.left.column + 1
                    val endLn = event.right.line + 1
                    val endCol = event.right.column + 1
                    controller.cursorLine = ln
                    controller.cursorColumn = col
                    controller.selectionEndLine = endLn
                    controller.selectionEndColumn = endCol
                    if (!controller.isProgrammaticUpdate) {
                        cursorRevision++
                    }
                }
            }
        },
        update = { editor ->
            val context = editor.context

            // Apply Theme
            val themeKey = "${preferences.editorTheme.name}_$isAppDark"
            if (appliedThemeKey != themeKey) {
                appliedThemeKey = themeKey
                TextMateManager.createColorScheme(context, preferences.editorTheme, isAppDark)?.let { scheme ->
                    editor.colorScheme = scheme
                }
            }

            // Apply Language Grammar
            if (appliedExtension != fileExtension || appliedFileKey != fileKey) {
                appliedExtension = fileExtension
                editor.setEditorLanguage(TextMateManager.createLanguageForExtension(context, fileExtension))
            }

            // Apply Font & Visual Settings
            val fontKey = "${preferences.editorFontFamily.name}_${preferences.editorLigatures}"
            if (appliedFontKey != fontKey) {
                appliedFontKey = fontKey
                val typeface = when (preferences.editorFontFamily) {
                    EditorFontPreset.JETBRAINS_MONO ->
                        runCatching { ResourcesCompat.getFont(context, R.font.jetbrains_mono) }.getOrNull() ?: Typeface.MONOSPACE
                    EditorFontPreset.SPACE_GROTESK ->
                        runCatching { ResourcesCompat.getFont(context, R.font.space_grotesk) }.getOrNull() ?: Typeface.MONOSPACE
                    EditorFontPreset.NOTO_BENGALI ->
                        runCatching { ResourcesCompat.getFont(context, R.font.noto_sans_bengali) }.getOrNull() ?: Typeface.MONOSPACE
                    EditorFontPreset.SYSTEM_MONO -> Typeface.MONOSPACE
                }
                editor.typefaceText = typeface
                editor.typefaceLineNumber = typeface
                editor.isLigatureEnabled = preferences.editorLigatures
            }

            // Apply font size only when settings preference changes so pinch-to-zoom is preserved
            if (appliedFontSizeSp != preferences.editorFontSizeSp) {
                appliedFontSizeSp = preferences.editorFontSizeSp
                editor.setTextSize(preferences.editorFontSizeSp)
            }

            if (appliedTabSize != preferences.editorTabSize) {
                appliedTabSize = preferences.editorTabSize
                editor.tabWidth = preferences.editorTabSize
            }
            if (appliedWordWrap != preferences.editorWordWrap) {
                appliedWordWrap = preferences.editorWordWrap
                editor.isWordwrap = preferences.editorWordWrap
            }
            if (appliedLineNumbers != preferences.editorLineNumbers) {
                appliedLineNumbers = preferences.editorLineNumbers
                editor.isLineNumberEnabled = preferences.editorLineNumbers
            }
            if (appliedAutoCloseBrackets != preferences.editorAutoCloseBrackets) {
                appliedAutoCloseBrackets = preferences.editorAutoCloseBrackets
                editor.props.symbolPairAutoCompletion = preferences.editorAutoCloseBrackets
            }

            // Load Document Content only when switching file tabs or explicit reload
            if (appliedFileKey != fileKey) {
                appliedFileKey = fileKey
                contentRevision = 0
                cursorRevision = 0
                dirtyNotifiedForKey = false
                controller.isProgrammaticUpdate = true
                try {
                    editor.setText(initialContent)
                    controller.totalLines = editor.lineCount.coerceAtLeast(1)
                    controller.setSelectionSafe(
                        oneBasedLine = initialCursorLine,
                        oneBasedCol = initialCursorColumn,
                        oneBasedEndLine = initialSelectionEndLine,
                        oneBasedEndCol = initialSelectionEndColumn
                    )
                    if (initialCursorLine > 1) {
                        editor.jumpToLine((initialCursorLine - 1).coerceIn(0, (editor.lineCount - 1).coerceAtLeast(0)))
                    }
                    controller.refreshUndoRedo()
                } finally {
                    controller.isProgrammaticUpdate = false
                }
            }
        }
    )
}
