package com.example.engine

data class ParsedCodeBlock(
    val id: Int,
    val suggestedFilename: String,
    val language: String,
    val content: String,
    val selected: Boolean = true
) {
    val byteSize: Int get() = content.toByteArray(Charsets.UTF_8).size
}

object AiCodeParser {

    private val FILE_PATH_REGEX = Regex(
        """([a-zA-Z0-9_./-]+\.(?:html|htm|css|js|mjs|json|svg|md|txt))""",
        RegexOption.IGNORE_CASE
    )

    fun parseMarkdownResponse(rawInput: String): List<ParsedCodeBlock> {
        val text = rawInput.replace("\r\n", "\n").trim()
        if (text.isEmpty()) return emptyList()

        val fenceRegex = Regex("""```([^\n]*)\n([\s\S]*?)```""")
        val matches = fenceRegex.findAll(text).toList()

        if (matches.isEmpty()) {
            // No fenced code blocks — treat raw code as index.html if it looks like code
            return listOf(
                ParsedCodeBlock(
                    id = 0,
                    suggestedFilename = "index.html",
                    language = guessLanguageFromContent(text),
                    content = text
                )
            )
        }

        val usedNames = mutableSetOf<String>()
        val blocks = mutableListOf<ParsedCodeBlock>()

        matches.forEachIndexed { idx, match ->
            val info = match.groupValues[1].trim()
            val body = match.groupValues[2].trimEnd()
            if (body.isBlank()) return@forEachIndexed

            val tokens = info.split(Regex("\\s+")).filter { it.isNotBlank() }
            val rawLang = tokens.firstOrNull()?.substringBefore(':')?.lowercase() ?: ""
            val lang = normalizeLanguage(rawLang, body)

            // Look for filename in fence info (e.g., ```html:index.html or ```js app.js)
            var detectedName = FILE_PATH_REGEX.find(info)?.groupValues?.getOrNull(1)

            // Look in up to 3 lines immediately preceding the code fence
            if (detectedName == null) {
                val beforeFence = text.substring(0, match.range.first)
                val precedingLines = beforeFence.lines().takeLast(3).reversed()
                for (line in precedingLines) {
                    val found = FILE_PATH_REGEX.find(line)?.groupValues?.getOrNull(1)
                    if (found != null) {
                        detectedName = found
                        break
                    }
                }
            }

            // Look in the first 2 lines of the code block itself (comments like <!-- index.html --> or // app.js)
            if (detectedName == null) {
                val firstLines = body.lines().take(2)
                for (line in firstLines) {
                    val trimmedLine = line.trim()
                    if (trimmedLine.startsWith("//") ||
                        trimmedLine.startsWith("/*") ||
                        trimmedLine.startsWith("<!--")
                    ) {
                        val found = FILE_PATH_REGEX.find(trimmedLine)?.groupValues?.getOrNull(1)
                        if (found != null) {
                            detectedName = found
                            break
                        }
                    }
                }
            }

            val finalName = if (matches.size == 1 && detectedName == null) {
                // Spec: "If no filenames are detected and there's one code block, treat it as index.html."
                "index.html"
            } else {
                val candidate = sanitizeRelativePath(detectedName ?: defaultFilenameForLang(lang))
                deduplicateFilename(candidate, usedNames)
            }

            usedNames.add(finalName.lowercase())
            blocks.add(
                ParsedCodeBlock(
                    id = idx,
                    suggestedFilename = finalName,
                    language = lang,
                    content = body
                )
            )
        }

        return blocks
    }

    private fun normalizeLanguage(raw: String, body: String): String {
        return when (raw) {
            "html", "htm" -> "html"
            "css", "scss" -> "css"
            "js", "javascript", "mjs", "jsx", "ts" -> "js"
            "json" -> "json"
            "md", "markdown" -> "md"
            "svg", "xml" -> "svg"
            else -> guessLanguageFromContent(body)
        }
    }

    private fun guessLanguageFromContent(content: String): String {
        val sample = content.trimStart().take(300).lowercase()
        return when {
            sample.startsWith("<!doctype") || sample.startsWith("<html") || "<body" in sample || "<div" in sample -> "html"
            sample.startsWith("{") && "\":" in sample -> "json"
            Regex("""[.#a-z0-9_-]+\s*\{[\s\S]*?:[\s\S]*?\}""").containsMatchIn(sample) && !sample.contains("function ") -> "css"
            else -> "js"
        }
    }

    private fun defaultFilenameForLang(lang: String): String {
        return when (lang) {
            "html" -> "index.html"
            "css" -> "style.css"
            "js" -> "script.js"
            "json" -> "data.json"
            "md" -> "README.md"
            "svg" -> "icon.svg"
            else -> "index.html"
        }
    }

    private fun sanitizeRelativePath(raw: String): String {
        return raw.trim()
            .replace('\\', '/')
            .trimStart('/')
            .split('/')
            .filter { it.isNotBlank() && it != "." && it != ".." }
            .joinToString("/")
            .ifBlank { "index.html" }
    }

    private fun deduplicateFilename(candidate: String, usedLowercase: Set<String>): String {
        if (candidate.lowercase() !in usedLowercase) return candidate
        val dot = candidate.lastIndexOf('.')
        val base = if (dot > 0) candidate.substring(0, dot) else candidate
        val ext = if (dot > 0) candidate.substring(dot) else ""
        var count = 2
        while ("${base}_$count$ext".lowercase() in usedLowercase) {
            count++
        }
        return "${base}_$count$ext"
    }
}
