package com.example.engine

import android.content.Context
import android.net.Uri
import com.example.data.WebProjectEntity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.util.UUID

enum class HealthSeverity {
    CRITICAL,
    WARNING,
    INFO
}

enum class HealthCategory(val label: String) {
    MISSING_FILE("Missing / Entry"),
    BROKEN_LINK("Broken Link"),
    VIEWPORT("Viewport"),
    LARGE_IMAGE("Large Image"),
    UNUSED_FILE("Unused File"),
    JS_ERROR("Runtime Error"),
    CDN_DEPENDENCY("External CDN")
}

data class HealthIssue(
    val id: String = UUID.randomUUID().toString(),
    val severity: HealthSeverity,
    val category: HealthCategory,
    val title: String,
    val detail: String,
    val relativePath: String? = null,
    val lineNumber: Int? = null,
    val externalUrl: String? = null
)

enum class CdnAssetKind {
    SCRIPT,
    STYLESHEET,
    GOOGLE_FONTS,
    OTHER
}

data class ExternalCdnDependency(
    val url: String,
    val kind: CdnAssetKind,
    val host: String,
    val referencedFrom: String,
    val lineNumber: Int
)

data class ProjectHealthReport(
    val projectId: String,
    val score: Int,
    val scannedAt: Long,
    val totalFiles: Int,
    val issues: List<HealthIssue>,
    val cdnDependencies: List<ExternalCdnDependency>,
    val criticalCount: Int,
    val warningCount: Int,
    val infoCount: Int
) {
    fun formatReportForAi(projectName: String): String {
        val sb = StringBuilder()
        sb.appendLine("Project Health Report: $projectName")
        sb.appendLine("Health Score: $score/100 ($criticalCount critical, $warningCount warnings, $infoCount info)")
        sb.appendLine("Total files scanned: $totalFiles")
        sb.appendLine()
        if (issues.isEmpty()) {
            sb.appendLine("No issues detected.")
        } else {
            sb.appendLine("Issues:")
            issues.forEachIndexed { idx, issue ->
                val loc = listOfNotNull(
                    issue.relativePath,
                    issue.lineNumber?.takeIf { it > 0 }?.let { "line $it" }
                ).joinToString(":")
                val locSuffix = if (loc.isNotBlank()) " [$loc]" else ""
                sb.appendLine("${idx + 1}. [${issue.severity.name}] (${issue.category.label})$locSuffix ${issue.title} — ${issue.detail}")
            }
        }
        if (cdnDependencies.isNotEmpty()) {
            sb.appendLine()
            sb.appendLine("External CDN / Font Dependencies (${cdnDependencies.size}):")
            cdnDependencies.forEach { dep ->
                sb.appendLine("- ${dep.kind.name}: ${dep.url} (${dep.referencedFrom}:${dep.lineNumber})")
            }
        }
        return sb.toString().trim()
    }
}

/**
 * Scans a WebNest project for broken links, missing files, unused assets, oversized images,
 * missing viewport meta tags, persisted JS/HTTP runtime errors, and external CDN dependencies.
 */
class ProjectHealthAnalyzer(private val context: Context) {

    private val healthLogsDir: File
        get() = File(context.filesDir, "health_logs").apply { if (!exists()) mkdirs() }

    private fun errorLogFile(projectId: String): File = File(healthLogsDir, "$projectId.json")

    fun recordRunError(projectId: String, entry: WebConsoleEntry) {
        if (entry.level !in setOf("ERROR", "WARNING") && entry.sourceType != "JS" && entry.sourceType != "PROMISE" && entry.sourceType != "HTTP") {
            return
        }
        runCatching {
            val file = errorLogFile(projectId)
            val arr = if (file.exists()) JSONArray(file.readText(Charsets.UTF_8)) else JSONArray()
            val obj = JSONObject().apply {
                put("level", entry.level)
                put("message", entry.message.take(280))
                put("relativeFilePath", entry.relativeFilePath ?: "")
                put("lineNumber", entry.lineNumber)
                put("sourceType", entry.sourceType)
                put("timestamp", entry.timestamp)
            }
            val updated = JSONArray().apply { put(obj) }
            val limit = minOf(arr.length(), 39)
            for (i in 0 until limit) {
                updated.put(arr.getJSONObject(i))
            }
            file.writeText(updated.toString(), Charsets.UTF_8)
        }
    }

    fun clearRunErrors(projectId: String) {
        runCatching { errorLogFile(projectId).delete() }
    }

    private fun loadRunErrors(projectId: String): List<WebConsoleEntry> {
        val file = errorLogFile(projectId)
        if (!file.exists()) return emptyList()
        return runCatching {
            val arr = JSONArray(file.readText(Charsets.UTF_8))
            buildList {
                for (i in 0 until arr.length()) {
                    val obj = arr.getJSONObject(i)
                    add(
                        WebConsoleEntry(
                            level = obj.optString("level", "ERROR"),
                            message = obj.optString("message", ""),
                            sourceId = obj.optString("relativeFilePath", "script"),
                            relativeFilePath = obj.optString("relativeFilePath", "").ifBlank { null },
                            lineNumber = obj.optInt("lineNumber", 0),
                            sourceType = obj.optString("sourceType", "JS"),
                            timestamp = obj.optLong("timestamp", 0L)
                        )
                    )
                }
            }
        }.getOrDefault(emptyList())
    }

    suspend fun analyzeProject(
        project: WebProjectEntity,
        projectDir: File
    ): ProjectHealthReport = withContext(Dispatchers.IO) {
        if (!projectDir.exists()) {
            val missing = HealthIssue(
                severity = HealthSeverity.CRITICAL,
                category = HealthCategory.MISSING_FILE,
                title = "Project folder missing",
                detail = "Files directory for ${project.name} does not exist on disk."
            )
            return@withContext ProjectHealthReport(
                projectId = project.id,
                score = 0,
                scannedAt = System.currentTimeMillis(),
                totalFiles = 0,
                issues = listOf(missing),
                cdnDependencies = emptyList(),
                criticalCount = 1,
                warningCount = 0,
                infoCount = 0
            )
        }

        val issues = mutableListOf<HealthIssue>()
        val cdnDeps = linkedMapOf<String, ExternalCdnDependency>()
        val allFiles = projectDir.walkTopDown().filter { it.isFile }.toList()
        val canonicalRoot = projectDir.canonicalPath
        val referencedCanonicalPaths = HashSet<String>()

        // 1. Check Entry HTML file
        val entryFile = File(projectDir, project.entryHtmlPath)
        if (!entryFile.exists() || !entryFile.isFile) {
            issues.add(
                HealthIssue(
                    severity = HealthSeverity.CRITICAL,
                    category = HealthCategory.MISSING_FILE,
                    title = "Missing entry file",
                    detail = "Configured entry file '${project.entryHtmlPath}' does not exist.",
                    relativePath = null,
                    lineNumber = null
                )
            )
        } else {
            referencedCanonicalPaths.add(entryFile.canonicalPath)
        }

        val htmlAttrRegex = Regex("""(?:src|href|poster)\s*=\s*["']([^"'#]+)["']""", RegexOption.IGNORE_CASE)
        val scriptSrcRegex = Regex("""<script\b[^>]*\bsrc\s*=\s*["'](https?://[^"']+)["']""", RegexOption.IGNORE_CASE)
        val linkSheetRegex = Regex("""<link\b[^>]*\bhref\s*=\s*["'](https?://[^"']+)["'][^>]*>""", RegexOption.IGNORE_CASE)
        val cssUrlRegex = Regex("""url\(\s*["']?([^"')#]+)["']?\s*\)""", RegexOption.IGNORE_CASE)
        val cssImportRegex = Regex("""@import\s+(?:url\(\s*)?["']([^"']+)["']\s*\)?""", RegexOption.IGNORE_CASE)
        val viewportMetaRegex = Regex("""<meta\b[^>]*name\s*=\s*["']viewport["']""", RegexOption.IGNORE_CASE)
        val urlAnyRegex = Regex("""https?://[a-zA-Z0-9.-]+\.[a-zA-Z]{2,}(?:/[^\s"'<>)]*)?""")

        val seenBroken = HashSet<String>()

        // 2. Scan HTML files
        val htmlFiles = allFiles.filter { it.extension.lowercase() in setOf("html", "htm") }
        for (htmlFile in htmlFiles) {
            val relHtml = htmlFile.relativeTo(projectDir).invariantSeparatorsPath
            val lines = runCatching { htmlFile.readLines(Charsets.UTF_8) }.getOrDefault(emptyList())
            val fullText = lines.joinToString("\n")
            val parent = htmlFile.parentFile ?: projectDir

            // Missing viewport check
            if (!viewportMetaRegex.containsMatchIn(fullText)) {
                val headLine = lines.indexOfFirst { it.contains("<head", ignoreCase = true) }
                    .takeIf { it >= 0 }?.plus(1) ?: 1
                issues.add(
                    HealthIssue(
                        severity = HealthSeverity.WARNING,
                        category = HealthCategory.VIEWPORT,
                        title = "Missing viewport meta tag",
                        detail = "$relHtml lacks <meta name=\"viewport\" ...> for mobile scaling.",
                        relativePath = relHtml,
                        lineNumber = headLine
                    )
                )
            }

            // Line-by-line scan for broken relative links & CDN references
            lines.forEachIndexed { idx, lineText ->
                val lineNum = idx + 1

                htmlAttrRegex.findAll(lineText).forEach { match ->
                    val rawRef = match.groupValues[1].trim()
                    val cleanRef = rawRef.substringBefore('?').substringBefore('#').trim()
                    val lower = cleanRef.lowercase()
                    if (cleanRef.isBlank() ||
                        lower.startsWith("http://") ||
                        lower.startsWith("https://") ||
                        lower.startsWith("//") ||
                        lower.startsWith("data:") ||
                        lower.startsWith("mailto:") ||
                        lower.startsWith("tel:") ||
                        lower.startsWith("javascript:") ||
                        lower.startsWith("blob:")
                    ) {
                        return@forEach
                    }

                    val target = if (cleanRef.startsWith("/")) {
                        File(projectDir, cleanRef.trimStart('/'))
                    } else {
                        File(parent, cleanRef)
                    }
                    val targetCanon = runCatching { target.canonicalPath }.getOrDefault("")
                    if (!targetCanon.startsWith(canonicalRoot) || !target.exists()) {
                        val key = "$relHtml:$cleanRef"
                        if (seenBroken.add(key)) {
                            issues.add(
                                HealthIssue(
                                    severity = HealthSeverity.CRITICAL,
                                    category = HealthCategory.BROKEN_LINK,
                                    title = "Broken link: $cleanRef",
                                    detail = "Referenced in $relHtml (line $lineNum) but file does not exist.",
                                    relativePath = relHtml,
                                    lineNumber = lineNum
                                )
                            )
                        }
                    } else {
                        referencedCanonicalPaths.add(targetCanon)
                    }
                }

                scriptSrcRegex.findAll(lineText).forEach { m ->
                    val url = m.groupValues[1].trim()
                    registerCdnUrl(cdnDeps, url, CdnAssetKind.SCRIPT, relHtml, lineNum)
                }
                linkSheetRegex.findAll(lineText).forEach { m ->
                    val fullTag = m.value.lowercase()
                    val url = m.groupValues[1].trim()
                    val kind = when {
                        "fonts.googleapis.com" in url.lowercase() -> CdnAssetKind.GOOGLE_FONTS
                        "stylesheet" in fullTag || url.lowercase().contains(".css") -> CdnAssetKind.STYLESHEET
                        else -> CdnAssetKind.OTHER
                    }
                    if (kind != CdnAssetKind.OTHER || "icon" !in fullTag) {
                        registerCdnUrl(cdnDeps, url, kind, relHtml, lineNum)
                    }
                }
            }
        }

        // 3. Scan CSS files for url(...) & @import references
        val cssFiles = allFiles.filter { it.extension.lowercase() == "css" }
        for (cssFile in cssFiles) {
            val relCss = cssFile.relativeTo(projectDir).invariantSeparatorsPath
            val lines = runCatching { cssFile.readLines(Charsets.UTF_8) }.getOrDefault(emptyList())
            val parent = cssFile.parentFile ?: projectDir

            lines.forEachIndexed { idx, lineText ->
                val lineNum = idx + 1
                cssUrlRegex.findAll(lineText).forEach { m ->
                    val raw = m.groupValues[1].trim()
                    val clean = raw.substringBefore('?').substringBefore('#').trim()
                    val lower = clean.lowercase()
                    if (clean.isNotBlank() && !lower.startsWith("data:") && !lower.startsWith("blob:")) {
                        if (lower.startsWith("http://") || lower.startsWith("https://")) {
                            val kind = if ("fonts.googleapis.com" in lower) CdnAssetKind.GOOGLE_FONTS else CdnAssetKind.OTHER
                            registerCdnUrl(cdnDeps, raw, kind, relCss, lineNum)
                        } else if (!lower.startsWith("//")) {
                            val target = if (clean.startsWith("/")) {
                                File(projectDir, clean.trimStart('/'))
                            } else {
                                File(parent, clean)
                            }
                            val targetCanon = runCatching { target.canonicalPath }.getOrDefault("")
                            if (!targetCanon.startsWith(canonicalRoot) || !target.exists()) {
                                val key = "$relCss:$clean"
                                if (seenBroken.add(key)) {
                                    issues.add(
                                        HealthIssue(
                                            severity = HealthSeverity.WARNING,
                                            category = HealthCategory.BROKEN_LINK,
                                            title = "Missing CSS asset: $clean",
                                            detail = "Referenced in $relCss (line $lineNum) but file was not found.",
                                            relativePath = relCss,
                                            lineNumber = lineNum
                                        )
                                    )
                                }
                            } else {
                                referencedCanonicalPaths.add(targetCanon)
                            }
                        }
                    }
                }

                cssImportRegex.findAll(lineText).forEach { m ->
                    val raw = m.groupValues[1].trim()
                    val lower = raw.lowercase()
                    if (lower.startsWith("http://") || lower.startsWith("https://")) {
                        val kind = if ("fonts.googleapis.com" in lower) CdnAssetKind.GOOGLE_FONTS else CdnAssetKind.STYLESHEET
                        registerCdnUrl(cdnDeps, raw, kind, relCss, lineNum)
                    }
                }
            }
        }

        // 4. Scan JS/text files for string-referenced assets (so unused check doesn't false-positive dynamic assets)
        val jsFiles = allFiles.filter { it.extension.lowercase() in setOf("js", "mjs", "ts", "jsx", "tsx", "json") }
        val nonCodeAssetNames = allFiles.associateBy { it.name.lowercase() }
        for (jsFile in jsFiles) {
            val relJs = jsFile.relativeTo(projectDir).invariantSeparatorsPath
            val lines = runCatching { jsFile.readLines(Charsets.UTF_8) }.getOrDefault(emptyList())
            val fullText = lines.joinToString("\n")
            nonCodeAssetNames.forEach { (fileName, assetFile) ->
                if (fileName.length >= 4 && fullText.contains(fileName, ignoreCase = false)) {
                    referencedCanonicalPaths.add(assetFile.canonicalPath)
                }
            }
            lines.forEachIndexed { idx, line ->
                urlAnyRegex.findAll(line).forEach { m ->
                    val u = m.value
                    val host = runCatching { Uri.parse(u).host?.lowercase() ?: "" }.getOrDefault("")
                    if (isTrackableCdnHost(host) && (u.contains(".js") || u.contains(".css") || "cdn" in host || "unpkg" in host || "jsdelivr" in host)) {
                        registerCdnUrl(cdnDeps, u, CdnAssetKind.OTHER, relJs, idx + 1)
                    }
                }
            }
        }

        // 5. Large image check (> 500 KB)
        val largeThreshold = 500L * 1024L
        allFiles.filter { ProjectFileManager.isImageExtension(it.extension.lowercase()) && it.length() > largeThreshold }
            .forEach { img ->
                val rel = img.relativeTo(projectDir).invariantSeparatorsPath
                val kb = img.length() / 1024L
                issues.add(
                    HealthIssue(
                        severity = HealthSeverity.WARNING,
                        category = HealthCategory.LARGE_IMAGE,
                        title = "Large image: ${img.name} ($kb KB)",
                        detail = "Images over 500 KB slow offline startup. Consider compressing or resizing $rel.",
                        relativePath = rel,
                        lineNumber = null
                    )
                )
            }

        // 6. Unused files check (ignore HTML pages, vendor/, dotfiles, favicons/manifests)
        val rootIgnoreNames = setOf("favicon.ico", "manifest.json", "robots.txt", "sitemap.xml")
        allFiles.filter { f ->
            val rel = f.relativeTo(projectDir).invariantSeparatorsPath
            val ext = f.extension.lowercase()
            !rel.startsWith("vendor/") &&
                !f.name.startsWith(".") &&
                f.name.lowercase() !in rootIgnoreNames &&
                ext !in setOf("html", "htm", "md") &&
                f.canonicalPath !in referencedCanonicalPaths
        }.take(25).forEach { unused ->
            val rel = unused.relativeTo(projectDir).invariantSeparatorsPath
            issues.add(
                HealthIssue(
                    severity = HealthSeverity.INFO,
                    category = HealthCategory.UNUSED_FILE,
                    title = "Unused file: ${unused.name}",
                    detail = "$rel is not referenced by any HTML, CSS, or JS file.",
                    relativePath = rel,
                    lineNumber = null
                )
            )
        }

        // 7. Persisted runtime JS/HTTP errors from last runs
        loadRunErrors(project.id)
            .distinctBy { "${it.sourceType}:${it.relativeFilePath}:${it.lineNumber}:${it.message}" }
            .take(10)
            .forEach { err ->
                issues.add(
                    HealthIssue(
                        severity = if (err.level == "ERROR") HealthSeverity.CRITICAL else HealthSeverity.WARNING,
                        category = HealthCategory.JS_ERROR,
                        title = "${err.sourceType}: ${err.message.take(72)}",
                        detail = err.message,
                        relativePath = err.relativeFilePath,
                        lineNumber = err.lineNumber.takeIf { it > 0 }
                    )
                )
            }

        // 8. External CDN dependencies listed as actionable issues
        cdnDeps.values.forEach { dep ->
            issues.add(
                HealthIssue(
                    severity = HealthSeverity.WARNING,
                    category = HealthCategory.CDN_DEPENDENCY,
                    title = "External ${dep.kind.name.lowercase().replace('_', ' ')}: ${dep.host}",
                    detail = "${dep.url} (referenced in ${dep.referencedFrom}:${dep.lineNumber})",
                    relativePath = dep.referencedFrom,
                    lineNumber = dep.lineNumber,
                    externalUrl = dep.url
                )
            )
        }

        val criticalCount = issues.count { it.severity == HealthSeverity.CRITICAL }
        val warningCount = issues.count { it.severity == HealthSeverity.WARNING }
        val infoCount = issues.count { it.severity == HealthSeverity.INFO }

        val penalty = (criticalCount * 15) + (warningCount * 5) + (infoCount * 2).coerceAtMost(14)
        val score = (100 - penalty).coerceIn(0, 100)

        ProjectHealthReport(
            projectId = project.id,
            score = score,
            scannedAt = System.currentTimeMillis(),
            totalFiles = allFiles.size,
            issues = issues.sortedBy { it.severity.ordinal },
            cdnDependencies = cdnDeps.values.toList(),
            criticalCount = criticalCount,
            warningCount = warningCount,
            infoCount = infoCount
        )
    }

    private fun registerCdnUrl(
        map: MutableMap<String, ExternalCdnDependency>,
        rawUrl: String,
        kind: CdnAssetKind,
        referencedFrom: String,
        lineNumber: Int
    ) {
        val host = runCatching { Uri.parse(rawUrl).host?.lowercase() ?: "" }.getOrDefault("")
        if (!isTrackableCdnHost(host)) return
        if (!map.containsKey(rawUrl)) {
            map[rawUrl] = ExternalCdnDependency(
                url = rawUrl,
                kind = kind,
                host = host,
                referencedFrom = referencedFrom,
                lineNumber = lineNumber
            )
        }
    }

    private fun isTrackableCdnHost(host: String): Boolean {
        if (host.isBlank()) return false
        return host != "localhost" &&
            host != "127.0.0.1" &&
            host != "webnest.local" &&
            !host.endsWith(".webnest.local") &&
            !host.endsWith("w3.org")
    }
}
