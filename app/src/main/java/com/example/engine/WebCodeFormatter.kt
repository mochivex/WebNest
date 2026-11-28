package com.example.engine

import org.json.JSONArray
import org.json.JSONObject

object WebCodeFormatter {

    fun formatCode(extension: String, source: String, tabSize: Int = 2): String {
        val indent = " ".repeat(tabSize.coerceIn(2, 4))
        return when (extension.lowercase()) {
            "json" -> formatJson(source, tabSize)
            "css" -> formatCss(source, indent)
            "html", "htm", "svg", "xml" -> formatHtml(source, indent)
            "js", "mjs", "ts", "jsx", "tsx" -> formatJs(source, indent)
            else -> source
        }
    }

    private fun formatJson(source: String, tabSize: Int): String {
        val trimmed = source.trim()
        return runCatching {
            when {
                trimmed.startsWith("{") -> JSONObject(trimmed).toString(tabSize)
                trimmed.startsWith("[") -> JSONArray(trimmed).toString(tabSize)
                else -> source
            }
        }.getOrDefault(source)
    }

    private fun formatCss(source: String, indent: String): String {
        val out = StringBuilder()
        var level = 0
        var i = 0
        var inString: Char? = null
        var inComment = false
        val len = source.length
        val lineBuf = StringBuilder()

        fun flushLine() {
            val trimmed = lineBuf.toString().trim()
            if (trimmed.isNotEmpty()) {
                out.append(indent.repeat(level)).append(trimmed).append('\n')
            }
            lineBuf.setLength(0)
        }

        while (i < len) {
            val c = source[i]
            val next = if (i + 1 < len) source[i + 1] else '\u0000'

            if (inComment) {
                lineBuf.append(c)
                if (c == '*' && next == '/') {
                    lineBuf.append('/')
                    i += 2
                    inComment = false
                    flushLine()
                    continue
                }
                i++
                continue
            }

            if (inString != null) {
                lineBuf.append(c)
                if (c == '\\' && i + 1 < len) {
                    lineBuf.append(source[i + 1])
                    i += 2
                    continue
                }
                if (c == inString) inString = null
                i++
                continue
            }

            if (c == '/' && next == '*') {
                flushLine()
                inComment = true
                lineBuf.append("/*")
                i += 2
                continue
            }

            if (c == '"' || c == '\'') {
                inString = c
                lineBuf.append(c)
                i++
                continue
            }

            when (c) {
                '{' -> {
                    val selector = lineBuf.toString().trim()
                    lineBuf.setLength(0)
                    out.append(indent.repeat(level)).append(selector).append(" {\n")
                    level++
                }
                '}' -> {
                    flushLine()
                    level = (level - 1).coerceAtLeast(0)
                    out.append(indent.repeat(level)).append("}\n")
                    if (level == 0) out.append('\n')
                }
                ';' -> {
                    lineBuf.append(';')
                    flushLine()
                }
                '\n', '\r', '\t' -> {
                    if (lineBuf.isNotEmpty() && !lineBuf.last().isWhitespace()) {
                        lineBuf.append(' ')
                    }
                }
                ' ' -> {
                    if (lineBuf.isNotEmpty() && !lineBuf.last().isWhitespace()) {
                        lineBuf.append(' ')
                    }
                }
                else -> lineBuf.append(c)
            }
            i++
        }
        flushLine()
        return out.toString().trimEnd() + "\n"
    }

    private fun formatJs(source: String, indent: String): String {
        val lines = source.replace("\r\n", "\n").lines()
        val out = StringBuilder()
        var level = 0

        for (rawLine in lines) {
            val trimmed = rawLine.trim()
            if (trimmed.isEmpty()) {
                if (out.isNotEmpty() && !out.endsWith("\n\n")) {
                    out.append('\n')
                }
                continue
            }
            val leadingCloses = trimmed.takeWhile { it == '}' || it == ']' || it == ')' }.length
            val adjustedLevel = (level - leadingCloses).coerceAtLeast(0)
            out.append(indent.repeat(adjustedLevel)).append(trimmed).append('\n')

            // Count net brace delta ignoring simple string contents
            var delta = 0
            var strQuote: Char? = null
            var idx = 0
            while (idx < trimmed.length) {
                val ch = trimmed[idx]
                if (strQuote != null) {
                    if (ch == '\\') idx++ else if (ch == strQuote) strQuote = null
                } else {
                    if (ch == '/' && idx + 1 < trimmed.length && trimmed[idx + 1] == '/') break
                    when (ch) {
                        '"', '\'', '`' -> strQuote = ch
                        '{', '[' -> delta++
                        '}', ']' -> delta--
                    }
                }
                idx++
            }
            level = (level + delta).coerceAtLeast(0)
        }
        return out.toString().trimEnd() + "\n"
    }

    private fun formatHtml(source: String, indent: String): String {
        val voidTags = setOf(
            "area", "base", "br", "col", "embed", "hr", "img", "input",
            "link", "meta", "param", "source", "track", "wbr"
        )
        val lines = source.replace("\r\n", "\n")
            .replace(Regex(">\\s*<"), ">\n<")
            .lines()

        val out = StringBuilder()
        var level = 0

        for (raw in lines) {
            val line = raw.trim()
            if (line.isEmpty()) continue

            val isClosing = line.startsWith("</")
            if (isClosing) {
                level = (level - 1).coerceAtLeast(0)
            }
            out.append(indent.repeat(level)).append(line).append('\n')

            if (!isClosing && line.startsWith("<") && !line.startsWith("<!") && !line.startsWith("<?")) {
                val tagMatch = Regex("""^<([a-zA-Z0-9:-]+)""").find(line)
                val tagName = tagMatch?.groupValues?.getOrNull(1)?.lowercase()
                val selfClosing = line.endsWith("/>") || (tagName != null && tagName in voidTags)
                val closesSameLine = tagName != null && line.contains("</$tagName>", ignoreCase = true)
                if (tagName != null && !selfClosing && !closesSameLine) {
                    level++
                }
            }
        }
        return out.toString().trimEnd() + "\n"
    }
}

object EmmetExpander {

    private val EMMET_TOKEN_REGEX = Regex("""([a-zA-Z!][a-zA-Z0-9.#>*:_-]*)$""")

    /**
     * Checks if the text right before cursor is a supported Emmet abbreviation.
     * Returns Pair(replaceLength, expandedText) or null.
     */
    fun tryExpand(lineBeforeCursor: String, indentUnit: String = "  "): Pair<Int, String>? {
        val match = EMMET_TOKEN_REGEX.find(lineBeforeCursor) ?: return null
        val abbr = match.groupValues[1]

        // Special full shortcuts
        when (abbr.lowercase()) {
            "!" -> {
                val html5 = """
                    <!DOCTYPE html>
                    <html lang="en">
                    <head>
                    ${indentUnit}<meta charset="UTF-8">
                    ${indentUnit}<meta name="viewport" content="width=device-width, initial-scale=1.0">
                    ${indentUnit}<title>Document</title>
                    </head>
                    <body>
                    ${indentUnit}
                    </body>
                    </html>
                """.trimIndent()
                return abbr.length to html5
            }
            "link:css" -> return abbr.length to """<link rel="stylesheet" href="style.css">"""
            "script:src" -> return abbr.length to """<script src="app.js"></script>"""
            "btn" -> return abbr.length to """<button type="button"></button>"""
            "input:text" -> return abbr.length to """<input type="text" placeholder="">"""
            "a" -> return abbr.length to """<a href="#"></a>"""
            "img" -> return abbr.length to """<img src="" alt="">"""
        }

        // Only expand compound/known HTML tag abbreviations so normal prose/JS words aren't hijacked
        val isCompound = '>' in abbr || '+' in abbr || '*' in abbr || '.' in abbr || '#' in abbr
        val knownSingleTags = setOf(
            "div", "section", "main", "header", "footer", "nav", "article", "aside",
            "h1", "h2", "h3", "p", "span", "ul", "ol", "li", "form", "label", "button",
            "table", "thead", "tbody", "tr", "td", "th", "canvas", "video", "audio"
        )
        if (!isCompound && abbr.lowercase() !in knownSingleTags) return null

        val expanded = expandExpression(abbr, indentUnit) ?: return null
        return abbr.length to expanded
    }

    private fun expandExpression(expr: String, indentUnit: String): String? {
        val parts = expr.split('>').filter { it.isNotBlank() }
        if (parts.isEmpty()) return null
        return renderSegments(parts, 0, indentUnit)
    }

    private fun renderSegments(parts: List<String>, index: Int, indentUnit: String): String {
        val segment = parts[index]
        val siblings = segment.split('+').filter { it.isNotBlank() }
        val indent = indentUnit.repeat(index)

        return siblings.joinToString("\n") { rawItem ->
            val multSplit = rawItem.split('*')
            val count = multSplit.getOrNull(1)?.toIntOrNull()?.coerceIn(1, 20) ?: 1
            val token = multSplit[0]

            val (tag, idAttr, classes) = parseTagToken(token)
            val attrs = buildString {
                if (!idAttr.isNullOrBlank()) append(""" id="$idAttr"""")
                if (classes.isNotEmpty()) append(""" class="${classes.joinToString(" ")}"""")
                if (tag == "a") append(""" href="#"""")
                if (tag == "img") append(""" src="" alt=""""")
                if (tag == "input") append(""" type="text"""")
            }

            (1..count).joinToString("\n") {
                if (tag in setOf("img", "input", "br", "hr", "meta", "link")) {
                    "$indent<$tag$attrs>"
                } else if (index == parts.lastIndex) {
                    "$indent<$tag$attrs></$tag>"
                } else {
                    val inner = renderSegments(parts, index + 1, indentUnit)
                    "$indent<$tag$attrs>\n$inner\n$indent</$tag>"
                }
            }
        }
    }

    private fun parseTagToken(token: String): Triple<String, String?, List<String>> {
        var remaining = token
        var idAttr: String? = null
        val classes = mutableListOf<String>()

        val tagPart = remaining.takeWhile { it != '.' && it != '#' }
        val tag = tagPart.ifBlank { "div" }
        remaining = remaining.drop(tagPart.length)

        val modRegex = Regex("""([.#])([a-zA-Z0-9_-]+)""")
        modRegex.findAll(remaining).forEach { m ->
            if (m.groupValues[1] == "#") {
                idAttr = m.groupValues[2]
            } else {
                classes.add(m.groupValues[2])
            }
        }
        return Triple(tag, idAttr, classes)
    }
}
