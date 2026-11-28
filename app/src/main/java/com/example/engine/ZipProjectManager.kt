package com.example.engine

import android.content.Context
import android.net.Uri
import com.example.data.WebProjectEntity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.BufferedInputStream
import java.io.BufferedOutputStream
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.io.InputStream
import java.util.UUID
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream

data class ProjectScanStats(
    val entryHtmlPath: String,
    val totalFiles: Int,
    val htmlCount: Int,
    val cssCount: Int,
    val jsCount: Int,
    val assetCount: Int,
    val totalBytes: Long,
    val allHtmlPaths: List<String>,
    val detectedIconPath: String?
)

data class ProjectFileInfo(
    val relativePath: String,
    val sizeBytes: Long,
    val extension: String
)

data class StagedImportData(
    val tempDir: File,
    val inferredName: String,
    val entryHtmlPath: String,
    val stats: ProjectScanStats,
    val sourceLabel: String,
    val isSingleHtml: Boolean
)

enum class BackupRestoreMode(val label: String) {
    MERGE("Merge with existing"),
    REPLACE("Replace workspace")
}

data class BackupPreviewInfo(
    val stagedDir: File,
    val backupVersion: Int,
    val exportedAt: Long,
    val archiveSizeBytes: Long,
    val projects: List<WebProjectEntity>,
    val hasSettings: Boolean,
    val settingsJson: JSONObject?,
    val conflictingIds: Set<String>,
    val conflictingNames: Set<String>
)

data class BackupRestoreResult(
    val addedCount: Int,
    val updatedCount: Int,
    val skippedCount: Int,
    val removedCount: Int,
    val settingsRestored: Boolean
)

class ZipProjectManager(private val context: Context) {

    val projectsRootDir: File
        get() = File(context.filesDir, "projects").apply { if (!exists()) mkdirs() }

    val mediaRootDir: File
        get() = File(context.filesDir, "project_media").apply { if (!exists()) mkdirs() }

    fun getProjectDir(projectId: String): File {
        return File(projectsRootDir, projectId)
    }

    companion object {
        private const val RESERVED_PREFIX = "__webnest"
        private const val MAX_ZIP_ENTRIES = 5000
        private const val MAX_UNZIPPED_BYTES = 250L * 1024L * 1024L

        fun sanitizeSlug(raw: String): String {
            val cleaned = raw.trim()
                .lowercase()
                .replace(Regex("[^a-z0-9-]+"), "-")
                .replace(Regex("-{2,}"), "-")
                .trim('-')
            return if (cleaned == RESERVED_PREFIX) "app" else cleaned
        }

        fun toUrlSlug(name: String, fallbackId: String): String {
            val slug = sanitizeSlug(name)
            return slug.ifBlank { fallbackId.take(8).lowercase() }
        }

        fun resolveUrlSlug(project: WebProjectEntity): String {
            val custom = sanitizeSlug(project.serverSlug)
            return custom.ifBlank { toUrlSlug(project.name, project.id) }
        }

        fun resolveUniqueSlugs(projects: List<WebProjectEntity>): Map<String, String> {
            val used = HashSet<String>()
            val result = LinkedHashMap<String, String>(projects.size)
            // Sort deterministically by creation time then ID so opening a project never flips slugs
            val ordered = projects.sortedWith(compareBy<WebProjectEntity> { it.createdAt }.thenBy { it.id })
            for (proj in ordered) {
                val base = resolveUrlSlug(proj).ifBlank { proj.id.take(8).lowercase() }
                var candidate = base
                var suffix = 2
                while (!used.add(candidate.lowercase())) {
                    candidate = "$base-$suffix"
                    suffix++
                }
                result[proj.id] = candidate
            }
            return result
        }
    }

    suspend fun stageImportFromZipUri(
        uri: Uri,
        preferredName: String? = null,
        sourceLabel: String = "ZIP Archive",
        onProgress: ((Float, String) -> Unit)? = null
    ): Result<StagedImportData> = withContext(Dispatchers.IO) {
        runCatching {
            val stageId = UUID.randomUUID().toString().take(8)
            val tempExtractDir = File(context.cacheDir, "stage_$stageId").apply {
                deleteRecursively()
                mkdirs()
            }
            onProgress?.invoke(0.15f, "Reading ZIP stream...")
            context.contentResolver.openInputStream(uri)?.use { inputStream ->
                extractZipStream(inputStream, tempExtractDir) { entryName, _ ->
                    onProgress?.invoke(0.55f, "Extracting $entryName")
                }
            } ?: error("Unable to open selected ZIP archive.")

            finalizeStagedDirectory(
                tempExtractDir = tempExtractDir,
                preferredName = preferredName,
                sourceLabel = sourceLabel,
                isSingleHtml = false,
                onProgress = onProgress
            )
        }
    }

    suspend fun stageImportFromZipFile(
        zipFile: File,
        preferredName: String? = null,
        sourceLabel: String = zipFile.name,
        onProgress: ((Float, String) -> Unit)? = null
    ): Result<StagedImportData> = withContext(Dispatchers.IO) {
        runCatching {
            val stageId = UUID.randomUUID().toString().take(8)
            val tempExtractDir = File(context.cacheDir, "stage_$stageId").apply {
                deleteRecursively()
                mkdirs()
            }
            onProgress?.invoke(0.25f, "Extracting downloaded archive...")
            FileInputStream(zipFile).use { fis ->
                extractZipStream(fis, tempExtractDir) { entryName, _ ->
                    onProgress?.invoke(0.65f, "Extracting $entryName")
                }
            }
            finalizeStagedDirectory(
                tempExtractDir = tempExtractDir,
                preferredName = preferredName,
                sourceLabel = sourceLabel,
                isSingleHtml = false,
                onProgress = onProgress
            )
        }
    }

    suspend fun stageImportFromHtmlBytes(
        bytes: ByteArray,
        preferredName: String? = null,
        sourceLabel: String = "HTML File"
    ): Result<StagedImportData> = withContext(Dispatchers.IO) {
        runCatching {
            if (bytes.isEmpty()) error("The HTML file is empty.")
            val stageId = UUID.randomUUID().toString().take(8)
            val tempExtractDir = File(context.cacheDir, "stage_$stageId").apply {
                deleteRecursively()
                mkdirs()
            }
            File(tempExtractDir, "index.html").writeBytes(bytes)
            finalizeStagedDirectory(
                tempExtractDir = tempExtractDir,
                preferredName = preferredName,
                sourceLabel = sourceLabel,
                isSingleHtml = true,
                onProgress = null
            )
        }
    }

    private fun finalizeStagedDirectory(
        tempExtractDir: File,
        preferredName: String?,
        sourceLabel: String,
        isSingleHtml: Boolean,
        onProgress: ((Float, String) -> Unit)?
    ): StagedImportData {
        onProgress?.invoke(0.80f, "Checking project structure...")
        flattenSingleRootWrapper(tempExtractDir)

        val preStats = scanProjectDirectory(tempExtractDir)
        if (preStats.totalFiles == 0) {
            tempExtractDir.deleteRecursively()
            error("The archive contains no usable files.")
        }

        val resolvedEntry = if (preStats.htmlCount == 0) {
            val fallbackIndex = File(tempExtractDir, "index.html")
            fallbackIndex.writeText(buildAutoGeneratedIndexHtml(preferredName ?: "Project", tempExtractDir))
            "index.html"
        } else {
            preStats.entryHtmlPath
        }

        val finalStats = scanProjectDirectory(tempExtractDir)
        val inferredName = preferredName?.takeIf { it.isNotBlank() }
            ?: extractTitleFromHtml(File(tempExtractDir, resolvedEntry))
            ?: "Web Project"
        onProgress?.invoke(0.95f, "Ready to finalize \"$inferredName\"")
        return StagedImportData(
            tempDir = tempExtractDir,
            inferredName = inferredName,
            entryHtmlPath = resolvedEntry,
            stats = finalStats,
            sourceLabel = sourceLabel,
            isSingleHtml = isSingleHtml
        )
    }

    fun discardStagedImport(staged: StagedImportData) {
        staged.tempDir.deleteRecursively()
    }

    suspend fun commitStagedAsNew(
        staged: StagedImportData,
        customName: String? = null,
        category: String = "Utilities",
        accentColorHex: String = "#5F6DF2",
        iconKey: String = "auto"
    ): Result<WebProjectEntity> = withContext(Dispatchers.IO) {
        runCatching {
            val projectId = UUID.randomUUID().toString()
            val targetDir = getProjectDir(projectId).apply {
                deleteRecursively()
                mkdirs()
            }
            staged.tempDir.copyRecursively(targetDir, overwrite = true)
            staged.tempDir.deleteRecursively()

            val stats = scanProjectDirectory(targetDir)
            val resolvedName = customName?.takeIf { it.isNotBlank() } ?: staged.inferredName
            WebProjectEntity(
                id = projectId,
                name = resolvedName,
                description = "",
                category = category,
                entryHtmlPath = if (stats.htmlCount > 0) stats.entryHtmlPath else staged.entryHtmlPath,
                iconKey = iconKey,
                customIconPath = stats.detectedIconPath,
                accentColorHex = accentColorHex,
                versionName = "1.0.0",
                fileCount = stats.totalFiles,
                htmlPageCount = stats.htmlCount,
                cssFileCount = stats.cssCount,
                jsFileCount = stats.jsCount,
                assetFileCount = stats.assetCount,
                storageBytes = stats.totalBytes,
                createdAt = System.currentTimeMillis(),
                updatedAt = System.currentTimeMillis()
            )
        }
    }

    suspend fun commitStagedReplacing(
        staged: StagedImportData,
        existing: WebProjectEntity
    ): Result<WebProjectEntity> = withContext(Dispatchers.IO) {
        runCatching {
            val targetDir = getProjectDir(existing.id).apply {
                deleteRecursively()
                mkdirs()
            }
            staged.tempDir.copyRecursively(targetDir, overwrite = true)
            staged.tempDir.deleteRecursively()

            val stats = scanProjectDirectory(targetDir)
            val nextVersion = incrementVersion(existing.versionName)
            existing.copy(
                entryHtmlPath = stats.entryHtmlPath,
                customIconPath = existing.customIconPath?.takeIf { File(it).exists() } ?: stats.detectedIconPath,
                versionName = nextVersion,
                fileCount = stats.totalFiles,
                htmlPageCount = stats.htmlCount,
                cssFileCount = stats.cssCount,
                jsFileCount = stats.jsCount,
                assetFileCount = stats.assetCount,
                storageBytes = stats.totalBytes,
                updatedAt = System.currentTimeMillis()
            )
        }
    }

    suspend fun duplicateProjectStorage(
        source: WebProjectEntity,
        newName: String
    ): Result<WebProjectEntity> = withContext(Dispatchers.IO) {
        runCatching {
            val newId = UUID.randomUUID().toString()
            val srcDir = getProjectDir(source.id)
            val dstDir = getProjectDir(newId).apply {
                deleteRecursively()
                mkdirs()
            }
            if (srcDir.exists()) {
                srcDir.copyRecursively(dstDir, overwrite = true)
            }
            val copiedIconPath = source.customIconPath?.let { path ->
                val srcIcon = File(path)
                if (srcIcon.exists() && srcIcon.canonicalPath.startsWith(srcDir.canonicalPath)) {
                    val rel = srcIcon.relativeTo(srcDir).invariantSeparatorsPath
                    File(dstDir, rel).takeIf { it.exists() }?.absolutePath
                } else if (srcIcon.exists()) {
                    val dstIcon = File(mediaRootDir, "icon_${newId.take(6)}_${System.currentTimeMillis()}.jpg")
                    srcIcon.copyTo(dstIcon, overwrite = true)
                    dstIcon.absolutePath
                } else null
            }
            val copiedCoverPath = source.coverImagePath?.let { path ->
                val srcCover = File(path)
                if (srcCover.exists()) {
                    val dstCover = File(mediaRootDir, "cover_${newId.take(6)}_${System.currentTimeMillis()}.jpg")
                    srcCover.copyTo(dstCover, overwrite = true)
                    dstCover.absolutePath
                } else null
            }
            val stats = scanProjectDirectory(dstDir)
            val now = System.currentTimeMillis()
            source.copy(
                id = newId,
                name = newName.trim().ifBlank { "${source.name} Copy" },
                serverSlug = "",
                customIconPath = copiedIconPath ?: stats.detectedIconPath,
                coverImagePath = copiedCoverPath,
                launchCount = 0,
                lastOpenedAt = null,
                createdAt = now,
                updatedAt = now,
                fileCount = stats.totalFiles,
                htmlPageCount = stats.htmlCount,
                cssFileCount = stats.cssCount,
                jsFileCount = stats.jsCount,
                assetFileCount = stats.assetCount,
                storageBytes = stats.totalBytes,
                isTemporary = false
            )
        }
    }

    fun detectProjectFavicon(project: WebProjectEntity): String? {
        val dir = getProjectDir(project.id)
        if (!dir.exists()) return null
        return scanProjectDirectory(dir).detectedIconPath
    }

    suspend fun importZipFromUri(
        uri: Uri,
        customName: String? = null,
        category: String = "Utilities",
        accentColorHex: String = "#5F6DF2",
        iconKey: String = "auto"
    ): Result<WebProjectEntity> = withContext(Dispatchers.IO) {
        val stagedRes = stageImportFromZipUri(uri, customName, "ZIP Archive")
        stagedRes.fold(
            onSuccess = { staged ->
                commitStagedAsNew(staged, customName, category, accentColorHex, iconKey)
            },
            onFailure = { Result.failure(it) }
        )
    }

    suspend fun updateProjectFromZipUri(
        existing: WebProjectEntity,
        uri: Uri
    ): Result<WebProjectEntity> = withContext(Dispatchers.IO) {
        val stagedRes = stageImportFromZipUri(uri, existing.name, "ZIP Update")
        stagedRes.fold(
            onSuccess = { staged ->
                commitStagedReplacing(staged, existing)
            },
            onFailure = { Result.failure(it) }
        )
    }

    suspend fun createQuickHtmlProject(
        name: String,
        description: String,
        category: String,
        accentColorHex: String,
        iconKey: String,
        htmlContent: String,
        cssContent: String,
        jsContent: String,
        singleHtmlMode: Boolean = false,
        isTemporary: Boolean = false
    ): Result<WebProjectEntity> = withContext(Dispatchers.IO) {
        runCatching {
            val projectId = UUID.randomUUID().toString()
            val dir = getProjectDir(projectId).apply {
                deleteRecursively()
                mkdirs()
            }
            if (singleHtmlMode) {
                File(dir, "index.html").writeText(htmlContent, Charsets.UTF_8)
            } else {
                File(dir, "index.html").writeText(htmlContent, Charsets.UTF_8)
                if (cssContent.isNotBlank()) {
                    File(dir, "css").mkdirs()
                    File(dir, "css/style.css").writeText(cssContent, Charsets.UTF_8)
                }
                if (jsContent.isNotBlank()) {
                    File(dir, "js").mkdirs()
                    File(dir, "js/app.js").writeText(jsContent, Charsets.UTF_8)
                }
            }

            val stats = scanProjectDirectory(dir)
            WebProjectEntity(
                id = projectId,
                name = name.ifBlank { if (isTemporary) "Quick Run" else "Untitled Project" },
                description = description.trim(),
                category = category,
                entryHtmlPath = stats.entryHtmlPath,
                iconKey = iconKey,
                accentColorHex = accentColorHex,
                versionName = "1.0.0",
                fileCount = stats.totalFiles,
                htmlPageCount = stats.htmlCount,
                cssFileCount = stats.cssCount,
                jsFileCount = stats.jsCount,
                assetFileCount = stats.assetCount,
                storageBytes = stats.totalBytes,
                createdAt = System.currentTimeMillis(),
                updatedAt = System.currentTimeMillis(),
                isTemporary = isTemporary
            )
        }
    }

    suspend fun createEmptyStarterProject(
        name: String,
        category: String = "Utilities",
        accentColorHex: String = "#5F6DF2"
    ): Result<WebProjectEntity> = withContext(Dispatchers.IO) {
        val safeTitle = name.ifBlank { "New Web App" }
        val html = """
            <!DOCTYPE html>
            <html lang="en">
            <head>
              <meta charset="UTF-8">
              <meta name="viewport" content="width=device-width, initial-scale=1.0">
              <title>$safeTitle</title>
              <link rel="stylesheet" href="style.css">
            </head>
            <body>
              <main class="container">
                <h1>$safeTitle</h1>
                <p>Edit index.html, style.css, or app.js and tap Run.</p>
                <button id="actionBtn">Tap me</button>
              </main>
              <script src="app.js"></script>
            </body>
            </html>
        """.trimIndent()
        val css = """
            * { box-sizing: border-box; }
            body {
              margin: 0;
              min-height: 100vh;
              display: grid;
              place-items: center;
              font-family: system-ui, -apple-system, sans-serif;
              background: #f5f6fb;
              color: #1f2430;
              padding: 24px;
            }
            .container {
              background: #ffffff;
              padding: 28px;
              border-radius: 24px;
              box-shadow: 0 12px 28px rgba(31, 36, 48, 0.08);
              max-width: 420px;
              width: 100%;
            }
            button {
              margin-top: 12px;
              padding: 10px 18px;
              border: none;
              border-radius: 999px;
              background: #5b6af0;
              color: #ffffff;
              font-weight: 600;
              cursor: pointer;
            }
        """.trimIndent()
        val js = """
            document.getElementById('actionBtn')?.addEventListener('click', () => {
              console.log('Button clicked in $safeTitle');
            });
        """.trimIndent()

        createProjectFromFileMap(
            name = safeTitle,
            category = category,
            accentColorHex = accentColorHex,
            files = mapOf(
                "index.html" to html,
                "style.css" to css,
                "app.js" to js
            )
        )
    }

    suspend fun createProjectFromFileMap(
        name: String,
        category: String = "Utilities",
        accentColorHex: String = "#5F6DF2",
        files: Map<String, String>
    ): Result<WebProjectEntity> = withContext(Dispatchers.IO) {
        runCatching {
            val projectId = UUID.randomUUID().toString()
            val dir = getProjectDir(projectId).apply {
                deleteRecursively()
                mkdirs()
            }
            files.forEach { (rawPath, content) ->
                val clean = rawPath.replace('\\', '/').trimStart('/')
                if (clean.isNotBlank() && !clean.contains("..")) {
                    val outFile = File(dir, clean)
                    outFile.parentFile?.mkdirs()
                    outFile.writeText(content, Charsets.UTF_8)
                }
            }
            var stats = scanProjectDirectory(dir)
            if (stats.htmlCount == 0) {
                File(dir, "index.html").writeText(
                    buildAutoGeneratedIndexHtml(name.ifBlank { "Project" }, dir),
                    Charsets.UTF_8
                )
                stats = scanProjectDirectory(dir)
            }
            val inferredTitle = name.takeIf { it.isNotBlank() }
                ?: extractTitleFromHtml(File(dir, stats.entryHtmlPath))
                ?: "AI Project"
            WebProjectEntity(
                id = projectId,
                name = inferredTitle,
                description = "",
                category = category,
                entryHtmlPath = stats.entryHtmlPath,
                iconKey = "auto",
                customIconPath = stats.detectedIconPath,
                accentColorHex = accentColorHex,
                versionName = "1.0.0",
                fileCount = stats.totalFiles,
                htmlPageCount = stats.htmlCount,
                cssFileCount = stats.cssCount,
                jsFileCount = stats.jsCount,
                assetFileCount = stats.assetCount,
                storageBytes = stats.totalBytes,
                createdAt = System.currentTimeMillis(),
                updatedAt = System.currentTimeMillis()
            )
        }
    }

    fun rescanProjectEntity(existing: WebProjectEntity): WebProjectEntity {
        val dir = getProjectDir(existing.id)
        val stats = scanProjectDirectory(dir)
        val entryExists = File(dir, existing.entryHtmlPath).let { it.exists() && it.isFile }
        return existing.copy(
            entryHtmlPath = if (entryExists) existing.entryHtmlPath else stats.entryHtmlPath,
            fileCount = stats.totalFiles,
            htmlPageCount = stats.htmlCount,
            cssFileCount = stats.cssCount,
            jsFileCount = stats.jsCount,
            assetFileCount = stats.assetCount,
            storageBytes = stats.totalBytes,
            updatedAt = System.currentTimeMillis()
        )
    }

    fun scanBrokenRelativeLinks(projectId: String): List<String> {
        val dir = getProjectDir(projectId)
        if (!dir.exists()) return emptyList()
        val canonicalRoot = dir.canonicalPath
        val broken = linkedSetOf<String>()
        val attrRegex = Regex("""(?:src|href)\s*=\s*["']([^"'#?]+)["']""", RegexOption.IGNORE_CASE)

        dir.walkTopDown()
            .filter { it.isFile && it.extension.lowercase() in setOf("html", "htm") }
            .forEach { htmlFile ->
                runCatching {
                    val text = htmlFile.readText(Charsets.UTF_8)
                    val parent = htmlFile.parentFile ?: dir
                    val relHtml = htmlFile.relativeTo(dir).invariantSeparatorsPath
                    attrRegex.findAll(text).forEach { m ->
                        val ref = m.groupValues[1].trim()
                        val lower = ref.lowercase()
                        if (ref.isBlank() ||
                            lower.startsWith("http://") ||
                            lower.startsWith("https://") ||
                            lower.startsWith("data:") ||
                            lower.startsWith("mailto:") ||
                            lower.startsWith("tel:") ||
                            lower.startsWith("javascript:") ||
                            lower.startsWith("blob:")
                        ) return@forEach
                        val target = if (ref.startsWith("/")) {
                            File(dir, ref.trimStart('/'))
                        } else {
                            File(parent, ref)
                        }
                        if (!target.canonicalPath.startsWith(canonicalRoot) || !target.exists()) {
                            broken.add("$relHtml -> $ref")
                        }
                    }
                }
            }
        return broken.toList()
    }

    suspend fun exportSingleProjectToZip(
        project: WebProjectEntity,
        outputUri: Uri
    ): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val projectDir = getProjectDir(project.id)
            if (!projectDir.exists()) error("Project directory does not exist.")
            context.contentResolver.openOutputStream(outputUri)?.use { rawOut ->
                ZipOutputStream(BufferedOutputStream(rawOut)).use { zos ->
                    projectDir.walkTopDown().filter { it.isFile }.forEach { file ->
                        val relPath = file.relativeTo(projectDir).invariantSeparatorsPath
                        zos.putNextEntry(ZipEntry(relPath))
                        FileInputStream(file).use { fis -> fis.copyTo(zos) }
                        zos.closeEntry()
                    }
                }
            } ?: error("Unable to write to target ZIP file.")
        }
    }

    fun scanExternalCdnLinks(projectId: String): List<String> {
        val dir = getProjectDir(projectId)
        if (!dir.exists()) return emptyList()
        val urlRegex = Regex("""https?://[a-zA-Z0-9.-]+\.[a-zA-Z]{2,}(/[^\s"'<>)]*)?""")
        val detected = linkedSetOf<String>()

        dir.walkTopDown()
            .filter {
                it.isFile && it.extension.lowercase() in setOf("html", "htm", "css", "js", "mjs")
            }
            .forEach { file ->
                runCatching {
                    val content = file.readText()
                    urlRegex.findAll(content).forEach { match ->
                        val url = match.value
                        val host = runCatching { Uri.parse(url).host?.lowercase() ?: "" }.getOrDefault("")
                        // Ignore localhost/w3.org XML namespaces
                        if (host.isNotBlank() &&
                            host != "localhost" &&
                            host != "127.0.0.1" &&
                            host != "webnest.local" &&
                            !host.endsWith(".webnest.local") &&
                            !host.endsWith("w3.org")
                        ) {
                            detected.add(url.take(90))
                        }
                    }
                }
            }
        return detected.toList()
    }

    suspend fun copyPickedMediaToInternalStorage(uri: Uri, prefix: String): String? = withContext(Dispatchers.IO) {
        runCatching {
            val fileName = "${prefix}_${System.currentTimeMillis()}.jpg"
            val destFile = File(mediaRootDir, fileName)
            context.contentResolver.openInputStream(uri)?.use { input ->
                FileOutputStream(destFile).use { output ->
                    input.copyTo(output)
                }
            }
            destFile.absolutePath
        }.getOrNull()
    }

    fun deleteProjectFiles(projectId: String) {
        getProjectDir(projectId).deleteRecursively()
    }

    fun listProjectHtmlPages(projectId: String): List<String> {
        val dir = getProjectDir(projectId)
        if (!dir.exists()) return emptyList()
        return dir.walkTopDown()
            .filter { it.isFile && (it.extension.equals("html", true) || it.extension.equals("htm", true)) }
            .map { it.relativeTo(dir).invariantSeparatorsPath }
            .sortedWith(compareBy({ it != "index.html" }, { it.length }, { it }))
            .toList()
    }

    fun listProjectFiles(projectId: String): List<ProjectFileInfo> {
        val dir = getProjectDir(projectId)
        if (!dir.exists()) return emptyList()
        return dir.walkTopDown()
            .filter { it.isFile }
            .map {
                ProjectFileInfo(
                    relativePath = it.relativeTo(dir).invariantSeparatorsPath,
                    sizeBytes = it.length(),
                    extension = it.extension.lowercase()
                )
            }
            .sortedBy { it.relativePath }
            .toList()
    }

    fun getTotalStorageUsedBytes(): Long {
        val projectsSize = projectsRootDir.walkTopDown().filter { it.isFile }.sumOf { it.length() }
        val mediaSize = mediaRootDir.walkTopDown().filter { it.isFile }.sumOf { it.length() }
        return projectsSize + mediaSize
    }

    suspend fun exportSelectedProjectsToZip(
        projects: List<WebProjectEntity>,
        outputUri: Uri
    ): Result<Int> = withContext(Dispatchers.IO) {
        runCatching {
            if (projects.isEmpty()) error("No projects selected.")
            val slugs = resolveUniqueSlugs(projects)
            context.contentResolver.openOutputStream(outputUri)?.use { rawOut ->
                ZipOutputStream(BufferedOutputStream(rawOut)).use { zos ->
                    for (project in projects) {
                        val folder = slugs[project.id] ?: project.id.take(8)
                        val projectDir = getProjectDir(project.id)
                        if (projectDir.exists()) {
                            projectDir.walkTopDown().filter { it.isFile }.forEach { file ->
                                val rel = file.relativeTo(projectDir).invariantSeparatorsPath
                                zos.putNextEntry(ZipEntry("$folder/$rel"))
                                FileInputStream(file).use { fis -> fis.copyTo(zos) }
                                zos.closeEntry()
                            }
                        }
                    }
                }
            } ?: error("Unable to write bundle ZIP file.")
            projects.size
        }
    }

    suspend fun exportFullBackupZip(
        outputUri: Uri,
        projects: List<WebProjectEntity>
    ): Result<Int> = exportBackupBundle(outputUri, projects, null).map { it.first }

    suspend fun exportBackupBundle(
        outputUri: Uri,
        projects: List<WebProjectEntity>,
        settingsJson: JSONObject? = null,
        onProgress: ((Float, String) -> Unit)? = null
    ): Result<Pair<Int, Long>> = withContext(Dispatchers.IO) {
        runCatching {
            onProgress?.invoke(0.10f, "Preparing backup archive...")
            context.contentResolver.openOutputStream(outputUri)?.use { rawOut ->
                ZipOutputStream(BufferedOutputStream(rawOut)).use { zos ->
                    val manifestArray = JSONArray()
                    val total = projects.size.coerceAtLeast(1)

                    projects.forEachIndexed { idx, project ->
                        onProgress?.invoke(
                            0.15f + (0.75f * idx / total),
                            "Backing up ${project.name}..."
                        )
                        val projectDir = getProjectDir(project.id)
                        var iconBackupRel: String? = null
                        var coverBackupRel: String? = null

                        project.customIconPath?.let { path ->
                            val f = File(path)
                            if (f.exists() && f.isFile) {
                                if (projectDir.exists() && f.canonicalPath.startsWith(projectDir.canonicalPath)) {
                                    iconBackupRel = "project:${f.relativeTo(projectDir).invariantSeparatorsPath}"
                                } else {
                                    val mediaEntry = "media/${project.id}/icon_${f.name}"
                                    zos.putNextEntry(ZipEntry(mediaEntry))
                                    FileInputStream(f).use { fis -> fis.copyTo(zos) }
                                    zos.closeEntry()
                                    iconBackupRel = "media:$mediaEntry"
                                }
                            }
                        }
                        project.coverImagePath?.let { path ->
                            val f = File(path)
                            if (f.exists() && f.isFile) {
                                val mediaEntry = "media/${project.id}/cover_${f.name}"
                                zos.putNextEntry(ZipEntry(mediaEntry))
                                FileInputStream(f).use { fis -> fis.copyTo(zos) }
                                zos.closeEntry()
                                coverBackupRel = "media:$mediaEntry"
                            }
                        }

                        val obj = JSONObject().apply {
                            put("id", project.id)
                            put("name", project.name)
                            put("description", project.description)
                            put("category", project.category)
                            put("entryHtmlPath", project.entryHtmlPath)
                            put("iconKey", project.iconKey)
                            put("accentColorHex", project.accentColorHex)
                            put("versionName", project.versionName)
                            put("isFavorite", project.isFavorite)
                            put("isProtected", project.isProtected)
                            put("enableJavaScript", project.enableJavaScript)
                            put("enableDomStorage", project.enableDomStorage)
                            put("immersiveFullScreen", project.immersiveFullScreen)
                            put("allowZoom", project.allowZoom)
                            put("viewportDesktopMode", project.viewportDesktopMode)
                            put("orientationLock", project.orientationLock)
                            put("keepScreenOn", project.keepScreenOn)
                            put("serverSlug", project.serverSlug)
                            put("tags", project.tags)
                            put("collections", project.collections)
                            put("isPinned", project.isPinned)
                            put("customOrder", project.customOrder)
                            put("permCamera", project.permCamera)
                            put("permMicrophone", project.permMicrophone)
                            put("permLocation", project.permLocation)
                            put("permNotifications", project.permNotifications)
                            put("permClipboard", project.permClipboard)
                            put("externalLinkPolicy", project.externalLinkPolicy)
                            put("createdAt", project.createdAt)
                            put("updatedAt", project.updatedAt)
                            if (iconBackupRel != null) put("backupIconRef", iconBackupRel)
                            if (coverBackupRel != null) put("backupCoverRef", coverBackupRel)
                        }
                        manifestArray.put(obj)

                        if (projectDir.exists()) {
                            projectDir.walkTopDown().filter { it.isFile }.forEach { file ->
                                val rel = file.relativeTo(projectDir).invariantSeparatorsPath
                                val entryName = "projects/${project.id}/$rel"
                                zos.putNextEntry(ZipEntry(entryName))
                                FileInputStream(file).use { fis -> fis.copyTo(zos) }
                                zos.closeEntry()
                            }
                        }
                    }

                    val rootManifest = JSONObject().apply {
                        put("backupVersion", 4)
                        put("exportedAt", System.currentTimeMillis())
                        put("projects", manifestArray)
                        if (settingsJson != null) {
                            put("settings", settingsJson)
                        }
                    }
                    zos.putNextEntry(ZipEntry("webnest_manifest.json"))
                    zos.write(rootManifest.toString(2).toByteArray(Charsets.UTF_8))
                    zos.closeEntry()
                }
            } ?: error("Could not open backup output stream.")

            val writtenBytes = runCatching {
                context.contentResolver.openAssetFileDescriptor(outputUri, "r")?.use { it.length }
            }.getOrNull()?.takeIf { it > 0L }
                ?: projects.sumOf { it.storageBytes }
            onProgress?.invoke(1.0f, "Backup saved")
            projects.size to writtenBytes
        }
    }

    suspend fun inspectBackupArchive(
        inputUri: Uri,
        existingProjects: List<WebProjectEntity>
    ): Result<BackupPreviewInfo> = withContext(Dispatchers.IO) {
        runCatching {
            val tempDir = File(context.cacheDir, "restore_preview_${System.currentTimeMillis()}").apply {
                deleteRecursively()
                mkdirs()
            }
            val archiveSize = runCatching {
                context.contentResolver.openAssetFileDescriptor(inputUri, "r")?.use { it.length }
            }.getOrNull()?.takeIf { it > 0L } ?: 0L

            context.contentResolver.openInputStream(inputUri)?.use { input ->
                extractZipStream(input, tempDir)
            } ?: error("Could not read backup archive.")

            val manifestFile = File(tempDir, "webnest_manifest.json")
            if (!manifestFile.exists()) {
                tempDir.deleteRecursively()
                error("Invalid WebNest backup file (missing webnest_manifest.json).")
            }

            val rootJson = JSONObject(manifestFile.readText())
            val backupVersion = rootJson.optInt("backupVersion", 1)
            val exportedAt = rootJson.optLong("exportedAt", 0L)
            val settingsJson = rootJson.optJSONObject("settings")
            val projectsArray = rootJson.getJSONArray("projects")

            val existingIds = existingProjects.map { it.id }.toSet()
            val existingNamesLower = existingProjects.map { it.name.trim().lowercase() }.toSet()
            val conflictIds = linkedSetOf<String>()
            val conflictNames = linkedSetOf<String>()
            val previewProjects = mutableListOf<WebProjectEntity>()

            for (i in 0 until projectsArray.length()) {
                val obj = projectsArray.getJSONObject(i)
                val id = obj.getString("id")
                val name = obj.optString("name", "Restored App")
                if (id in existingIds) conflictIds.add(id)
                if (name.trim().lowercase() in existingNamesLower) conflictNames.add(name)

                val sourceProjectDir = File(tempDir, "projects/$id")
                val stats = scanProjectDirectory(sourceProjectDir)
                previewProjects.add(
                    parseProjectFromManifestObj(
                        obj = obj,
                        stats = stats,
                        resolvedIconPath = null,
                        resolvedCoverPath = null
                    )
                )
            }

            BackupPreviewInfo(
                stagedDir = tempDir,
                backupVersion = backupVersion,
                exportedAt = exportedAt,
                archiveSizeBytes = if (archiveSize > 0L) archiveSize else previewProjects.sumOf { it.storageBytes },
                projects = previewProjects,
                hasSettings = settingsJson != null,
                settingsJson = settingsJson,
                conflictingIds = conflictIds,
                conflictingNames = conflictNames
            )
        }
    }

    suspend fun applyBackupPreview(
        preview: BackupPreviewInfo,
        mode: BackupRestoreMode,
        restoreSettings: Boolean,
        existingProjects: List<WebProjectEntity>,
        onDeleteProjectFiles: (String) -> Unit
    ): Result<Pair<List<WebProjectEntity>, BackupRestoreResult>> = withContext(Dispatchers.IO) {
        runCatching {
            val manifestFile = File(preview.stagedDir, "webnest_manifest.json")
            if (!manifestFile.exists()) error("Staged backup manifest missing.")
            val rootJson = JSONObject(manifestFile.readText())
            val projectsArray = rootJson.getJSONArray("projects")

            var removedCount = 0
            if (mode == BackupRestoreMode.REPLACE) {
                existingProjects.forEach { old ->
                    deleteProjectFiles(old.id)
                    onDeleteProjectFiles(old.id)
                    removedCount++
                }
            }

            val existingById = existingProjects.associateBy { it.id }
            var addedCount = 0
            var updatedCount = 0
            val restoredEntities = mutableListOf<WebProjectEntity>()

            for (i in 0 until projectsArray.length()) {
                val obj = projectsArray.getJSONObject(i)
                val id = obj.getString("id")
                val isUpdate = mode == BackupRestoreMode.MERGE && existingById.containsKey(id)
                if (isUpdate) updatedCount++ else addedCount++

                val sourceProjectDir = File(preview.stagedDir, "projects/$id")
                val destProjectDir = getProjectDir(id).apply {
                    deleteRecursively()
                    mkdirs()
                }
                if (sourceProjectDir.exists()) {
                    sourceProjectDir.copyRecursively(destProjectDir, overwrite = true)
                }

                // Restore custom icon & cover if stored in backup archive
                val iconRef = obj.optString("backupIconRef", "")
                val restoredIconPath = when {
                    iconRef.startsWith("project:") -> {
                        val rel = iconRef.removePrefix("project:")
                        File(destProjectDir, rel).takeIf { it.exists() }?.absolutePath
                    }
                    iconRef.startsWith("media:") -> {
                        val rel = iconRef.removePrefix("media:")
                        val srcMedia = File(preview.stagedDir, rel)
                        if (srcMedia.exists()) {
                            val dst = File(mediaRootDir, "icon_${id.take(6)}_${System.currentTimeMillis()}.jpg")
                            srcMedia.copyTo(dst, overwrite = true)
                            dst.absolutePath
                        } else null
                    }
                    else -> null
                }

                val coverRef = obj.optString("backupCoverRef", "")
                val restoredCoverPath = if (coverRef.startsWith("media:")) {
                    val rel = coverRef.removePrefix("media:")
                    val srcMedia = File(preview.stagedDir, rel)
                    if (srcMedia.exists()) {
                        val dst = File(mediaRootDir, "cover_${id.take(6)}_${System.currentTimeMillis()}.jpg")
                        srcMedia.copyTo(dst, overwrite = true)
                        dst.absolutePath
                    } else null
                } else null

                val stats = scanProjectDirectory(destProjectDir)
                restoredEntities.add(
                    parseProjectFromManifestObj(
                        obj = obj,
                        stats = stats,
                        resolvedIconPath = restoredIconPath ?: stats.detectedIconPath,
                        resolvedCoverPath = restoredCoverPath
                    )
                )
            }

            preview.stagedDir.deleteRecursively()
            val result = BackupRestoreResult(
                addedCount = addedCount,
                updatedCount = updatedCount,
                skippedCount = 0,
                removedCount = removedCount,
                settingsRestored = restoreSettings && preview.hasSettings
            )
            restoredEntities to result
        }
    }

    fun discardBackupPreview(preview: BackupPreviewInfo) {
        preview.stagedDir.deleteRecursively()
    }

    private fun parseProjectFromManifestObj(
        obj: JSONObject,
        stats: ProjectScanStats,
        resolvedIconPath: String?,
        resolvedCoverPath: String?
    ): WebProjectEntity {
        val now = System.currentTimeMillis()
        return WebProjectEntity(
            id = obj.getString("id"),
            name = obj.optString("name", "Restored App"),
            description = obj.optString("description", ""),
            category = obj.optString("category", "Utilities"),
            entryHtmlPath = obj.optString("entryHtmlPath", stats.entryHtmlPath),
            iconKey = obj.optString("iconKey", "auto"),
            customIconPath = resolvedIconPath,
            coverImagePath = resolvedCoverPath,
            accentColorHex = obj.optString("accentColorHex", "#5F6DF2"),
            versionName = obj.optString("versionName", "1.0.0"),
            isFavorite = obj.optBoolean("isFavorite", false),
            isProtected = obj.optBoolean("isProtected", false),
            fileCount = stats.totalFiles,
            htmlPageCount = stats.htmlCount,
            cssFileCount = stats.cssCount,
            jsFileCount = stats.jsCount,
            assetFileCount = stats.assetCount,
            storageBytes = stats.totalBytes,
            createdAt = obj.optLong("createdAt", now).takeIf { it > 0L } ?: now,
            updatedAt = obj.optLong("updatedAt", now).takeIf { it > 0L } ?: now,
            enableJavaScript = obj.optBoolean("enableJavaScript", true),
            enableDomStorage = obj.optBoolean("enableDomStorage", true),
            immersiveFullScreen = obj.optBoolean("immersiveFullScreen", false),
            allowZoom = obj.optBoolean("allowZoom", false),
            viewportDesktopMode = obj.optBoolean("viewportDesktopMode", false),
            orientationLock = obj.optString("orientationLock", "UNLOCKED"),
            keepScreenOn = obj.optBoolean("keepScreenOn", false),
            serverSlug = obj.optString("serverSlug", ""),
            tags = obj.optString("tags", ""),
            collections = obj.optString("collections", ""),
            isPinned = obj.optBoolean("isPinned", false),
            customOrder = obj.optInt("customOrder", 0),
            permCamera = obj.optString("permCamera", "OFF"),
            permMicrophone = obj.optString("permMicrophone", "OFF"),
            permLocation = obj.optString("permLocation", "OFF"),
            permNotifications = obj.optString("permNotifications", "OFF"),
            permClipboard = obj.optString("permClipboard", "OFF"),
            externalLinkPolicy = obj.optString("externalLinkPolicy", "ASK")
        )
    }

    suspend fun importFullBackupZip(
        inputUri: Uri
    ): Result<List<WebProjectEntity>> = withContext(Dispatchers.IO) {
        val previewRes = inspectBackupArchive(inputUri, emptyList())
        previewRes.fold(
            onSuccess = { preview ->
                applyBackupPreview(preview, BackupRestoreMode.MERGE, false, emptyList()) {}
                    .map { it.first }
            },
            onFailure = { Result.failure(it) }
        )
    }

    private fun extractZipStream(
        inputStream: InputStream,
        destDir: File,
        onProgress: ((entryName: String, totalBytesRead: Long) -> Unit)? = null
    ) {
        val canonicalDestPath = destDir.canonicalPath
        var entryCount = 0
        var totalUnzippedBytes = 0L
        val buffer = ByteArray(16 * 1024)

        ZipInputStream(BufferedInputStream(inputStream)).use { zis ->
            var entry: ZipEntry? = zis.nextEntry
            while (entry != null) {
                val rawName = entry.name.replace('\\', '/')
                if (!rawName.startsWith("__MACOSX") && !rawName.endsWith(".DS_Store")) {
                    entryCount++
                    if (entryCount > MAX_ZIP_ENTRIES) {
                        throw SecurityException("ZIP archive exceeds maximum $MAX_ZIP_ENTRIES files limit.")
                    }
                    val outFile = File(destDir, rawName)
                    val canonicalOutPath = outFile.canonicalPath
                    if (!canonicalOutPath.startsWith(canonicalDestPath + File.separator)) {
                        throw SecurityException("Blocked path traversal entry: ${entry.name}")
                    }
                    if (entry.isDirectory) {
                        outFile.mkdirs()
                    } else {
                        outFile.parentFile?.mkdirs()
                        FileOutputStream(outFile).use { fos ->
                            BufferedOutputStream(fos).use { bos ->
                                var read: Int
                                while (zis.read(buffer).also { read = it } != -1) {
                                    totalUnzippedBytes += read
                                    if (totalUnzippedBytes > MAX_UNZIPPED_BYTES) {
                                        throw SecurityException("ZIP archive exceeds 250 MB extracted safety limit.")
                                    }
                                    bos.write(buffer, 0, read)
                                }
                            }
                        }
                        if (entryCount % 15 == 0) {
                            onProgress?.invoke(rawName.substringAfterLast('/'), totalUnzippedBytes)
                        }
                    }
                }
                zis.closeEntry()
                entry = zis.nextEntry
            }
        }
    }

    private fun flattenSingleRootWrapper(dir: File) {
        while (true) {
            val children = dir.listFiles()?.filter { it.name != "__MACOSX" && it.name != ".DS_Store" } ?: break
            val hasRootHtml = children.any { it.isFile && (it.extension.equals("html", true) || it.extension.equals("htm", true)) }
            if (!hasRootHtml && children.size == 1 && children.first().isDirectory) {
                val singleSubDir = children.first()
                val tempMove = File(dir.parentFile, "${dir.name}_flatten_tmp").apply {
                    deleteRecursively()
                    mkdirs()
                }
                singleSubDir.copyRecursively(tempMove, overwrite = true)
                dir.deleteRecursively()
                dir.mkdirs()
                tempMove.copyRecursively(dir, overwrite = true)
                tempMove.deleteRecursively()
            } else {
                break
            }
        }
    }

    fun scanProjectDirectory(dir: File): ProjectScanStats {
        if (!dir.exists()) {
            return ProjectScanStats("index.html", 0, 0, 0, 0, 0, 0L, emptyList(), null)
        }
        var totalFiles = 0
        var htmlCount = 0
        var cssCount = 0
        var jsCount = 0
        var assetCount = 0
        var totalBytes = 0L
        val htmlPaths = mutableListOf<String>()
        val imageCandidates = mutableListOf<File>()

        dir.walkTopDown().filter { it.isFile }.forEach { file ->
            totalFiles++
            totalBytes += file.length()
            val relPath = file.relativeTo(dir).invariantSeparatorsPath
            when (file.extension.lowercase()) {
                "html", "htm" -> {
                    htmlCount++
                    htmlPaths.add(relPath)
                }
                "css" -> cssCount++
                "js", "mjs" -> jsCount++
                else -> {
                    assetCount++
                    val ext = file.extension.lowercase()
                    if (ext in setOf("png", "jpg", "jpeg", "webp", "gif", "ico", "bmp")) {
                        imageCandidates.add(file)
                    }
                }
            }
        }

        val sortedHtml = htmlPaths.sortedWith(
            compareBy(
                { !it.equals("index.html", ignoreCase = true) },
                { !it.endsWith("/index.html", ignoreCase = true) },
                { it.count { ch -> ch == '/' } },
                { it.length }
            )
        )
        val bestEntry = sortedHtml.firstOrNull() ?: "index.html"
        val detectedIcon = detectBestProjectIcon(dir, bestEntry, imageCandidates)

        return ProjectScanStats(
            entryHtmlPath = bestEntry,
            totalFiles = totalFiles,
            htmlCount = htmlCount,
            cssCount = cssCount,
            jsCount = jsCount,
            assetCount = assetCount,
            totalBytes = totalBytes,
            allHtmlPaths = sortedHtml,
            detectedIconPath = detectedIcon
        )
    }

    private fun detectBestProjectIcon(
        projectDir: File,
        entryHtmlPath: String,
        imageCandidates: List<File>
    ): String? {
        val supportedExts = setOf("png", "jpg", "jpeg", "webp", "gif", "ico", "bmp")
        val entryFile = File(projectDir, entryHtmlPath)
        val entryParent = entryFile.parentFile ?: projectDir

        if (entryFile.exists() && entryFile.isFile) {
            runCatching {
                val htmlHead = entryFile.readText().take(32_768)
                val hrefCandidates = mutableListOf<String>()

                // Match <link ... rel="apple-touch-icon|icon|shortcut icon" ... href="...">
                val linkTagRegex = Regex("<link\\b[^>]*>", RegexOption.IGNORE_CASE)
                val relRegex = Regex("""rel\s*=\s*["']([^"']+)["']""", RegexOption.IGNORE_CASE)
                val hrefRegex = Regex("""href\s*=\s*["']([^"']+)["']""", RegexOption.IGNORE_CASE)

                val touchIcons = mutableListOf<String>()
                val favicons = mutableListOf<String>()

                linkTagRegex.findAll(htmlHead).forEach { match ->
                    val tag = match.value
                    val rel = relRegex.find(tag)?.groupValues?.getOrNull(1)?.lowercase() ?: ""
                    val href = hrefRegex.find(tag)?.groupValues?.getOrNull(1)?.trim() ?: ""
                    if (href.isNotBlank()) {
                        when {
                            "apple-touch-icon" in rel -> touchIcons.add(href)
                            "icon" in rel -> favicons.add(href)
                        }
                    }
                }

                // Match <meta property="og:image" content="..."> or <meta name="twitter:image" content="...">
                val metaTagRegex = Regex("<meta\\b[^>]*>", RegexOption.IGNORE_CASE)
                val propOrNameRegex = Regex("""(?:property|name)\s*=\s*["']([^"']+)["']""", RegexOption.IGNORE_CASE)
                val contentRegex = Regex("""content\s*=\s*["']([^"']+)["']""", RegexOption.IGNORE_CASE)
                val ogImages = mutableListOf<String>()

                metaTagRegex.findAll(htmlHead).forEach { match ->
                    val tag = match.value
                    val key = propOrNameRegex.find(tag)?.groupValues?.getOrNull(1)?.lowercase() ?: ""
                    val content = contentRegex.find(tag)?.groupValues?.getOrNull(1)?.trim() ?: ""
                    if (content.isNotBlank() && (key == "og:image" || key == "twitter:image")) {
                        ogImages.add(content)
                    }
                }

                hrefCandidates.addAll(touchIcons)
                hrefCandidates.addAll(favicons)
                hrefCandidates.addAll(ogImages)

                val canonicalRoot = projectDir.canonicalPath
                for (rawHref in hrefCandidates) {
                    val lower = rawHref.lowercase()
                    if (lower.startsWith("http://") || lower.startsWith("https://") || lower.startsWith("data:")) {
                        continue
                    }
                    val cleaned = rawHref.substringBefore('?').substringBefore('#').trim()
                    if (cleaned.isBlank()) continue
                    val candidateFile = if (cleaned.startsWith("/")) {
                        File(projectDir, cleaned.trimStart('/'))
                    } else {
                        File(entryParent, cleaned)
                    }
                    if (candidateFile.exists() &&
                        candidateFile.isFile &&
                        candidateFile.length() > 0L &&
                        candidateFile.canonicalPath.startsWith(canonicalRoot) &&
                        candidateFile.extension.lowercase() in supportedExts
                    ) {
                        return candidateFile.absolutePath
                    }
                }
            }
        }

        // Fallback filename priority search across extracted project files
        val prioritized = imageCandidates.sortedBy { file ->
            val name = file.name.lowercase()
            val ext = file.extension.lowercase()
            val nameScore = when {
                name.startsWith("apple-touch-icon") -> 0
                name.startsWith("favicon") && ext != "ico" -> 1
                name.startsWith("favicon") -> 2
                name.contains("icon") -> 3
                name.contains("logo") -> 4
                name.contains("og-image") || name.contains("og_image") -> 5
                else -> 99
            }
            nameScore * 10 + file.relativeTo(projectDir).invariantSeparatorsPath.count { it == '/' }
        }
        val bestFallback = prioritized.firstOrNull { file ->
            val n = file.name.lowercase()
            n.startsWith("apple-touch-icon") ||
                n.startsWith("favicon") ||
                n.contains("icon") ||
                n.contains("logo") ||
                n.contains("og-image") ||
                n.contains("og_image")
        }
        return bestFallback?.absolutePath
    }

    private fun extractTitleFromHtml(htmlFile: File): String? {
        if (!htmlFile.exists() || !htmlFile.isFile) return null
        return runCatching {
            val snippet = htmlFile.readText().take(4096)
            val regex = Regex("<title[^>]*>(.*?)</title>", setOf(RegexOption.IGNORE_CASE, RegexOption.DOT_MATCHES_ALL))
            regex.find(snippet)?.groupValues?.getOrNull(1)?.trim()?.takeIf { it.isNotBlank() && it.length <= 45 }
        }.getOrNull()
    }

    private fun incrementVersion(version: String): String {
        val parts = version.split(".").mapNotNull { it.toIntOrNull() }
        return if (parts.size == 3) {
            "${parts[0]}.${parts[1]}.${parts[2] + 1}"
        } else {
            "1.0.1"
        }
    }

    private fun buildAutoGeneratedIndexHtml(title: String, dir: File): String {
        val filesList = dir.walkTopDown()
            .filter { it.isFile }
            .map { it.relativeTo(dir).invariantSeparatorsPath }
            .joinToString("") { "<li><a href=\"$it\">$it</a></li>" }

        return """
            <!DOCTYPE html>
            <html lang="en">
            <head>
                <meta charset="UTF-8">
                <meta name="viewport" content="width=device-width, initial-scale=1.0">
                <title>$title</title>
                <style>
                    body { font-family: system-ui, sans-serif; background: #111214; color: #ECEEF2; padding: 24px; }
                    ul { line-height: 1.9; }
                    a { color: #7C88F8; text-decoration: none; }
                </style>
            </head>
            <body>
                <h1>$title</h1>
                <ul>$filesList</ul>
            </body>
            </html>
        """.trimIndent()
    }
}
