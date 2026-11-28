package com.example.engine

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.OpenableColumns
import androidx.core.content.FileProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class ProjectTreeNode(
    val relativePath: String,
    val name: String,
    val isDirectory: Boolean,
    val sizeBytes: Long,
    val extension: String,
    val depth: Int,
    val childrenCount: Int = 0
)

data class GlobalSearchMatch(
    val relativePath: String,
    val lineNumber: Int,
    val linePreview: String
)

enum class DiffLineType {
    CONTEXT,
    ADDED,
    REMOVED
}

data class DiffLine(
    val type: DiffLineType,
    val oldLineNumber: Int?,
    val newLineNumber: Int?,
    val content: String
)

data class ReplaceSummary(
    val filesModified: Int,
    val occurrencesReplaced: Int
)

class ProjectFileManager(private val context: Context) {

    private val projectsRootDir: File
        get() = File(context.filesDir, "projects").apply { if (!exists()) mkdirs() }

    private val snapshotsRootDir: File
        get() = File(context.filesDir, "snapshots").apply { if (!exists()) mkdirs() }

    fun getProjectDir(projectId: String): File = File(projectsRootDir, projectId)

    private fun resolveSafeFile(projectId: String, relativePath: String): File {
        val root = getProjectDir(projectId)
        val clean = relativePath.trimStart('/').replace('\\', '/')
        val target = if (clean.isEmpty()) root else File(root, clean)
        val canonicalRoot = root.canonicalPath
        val canonicalTarget = target.canonicalPath
        if (canonicalTarget != canonicalRoot && !canonicalTarget.startsWith(canonicalRoot + File.separator)) {
            throw SecurityException("Invalid project path: $relativePath")
        }
        return target
    }

    fun buildFlattenedTree(
        projectId: String,
        expandedDirs: Set<String>
    ): List<ProjectTreeNode> {
        val root = getProjectDir(projectId)
        if (!root.exists()) return emptyList()
        val result = mutableListOf<ProjectTreeNode>()

        fun walk(dir: File, depth: Int) {
            val children = dir.listFiles()?.sortedWith(
                compareBy<File> { !it.isDirectory }.thenBy { it.name.lowercase() }
            ) ?: return

            for (child in children) {
                val rel = child.relativeTo(root).invariantSeparatorsPath
                if (child.isDirectory) {
                    val count = child.listFiles()?.size ?: 0
                    result.add(
                        ProjectTreeNode(
                            relativePath = rel,
                            name = child.name,
                            isDirectory = true,
                            sizeBytes = 0L,
                            extension = "",
                            depth = depth,
                            childrenCount = count
                        )
                    )
                    if (expandedDirs.contains(rel)) {
                        walk(child, depth + 1)
                    }
                } else {
                    result.add(
                        ProjectTreeNode(
                            relativePath = rel,
                            name = child.name,
                            isDirectory = false,
                            sizeBytes = child.length(),
                            extension = child.extension.lowercase(),
                            depth = depth
                        )
                    )
                }
            }
        }

        walk(root, 0)
        return result
    }

    fun listAllDirectories(projectId: String): List<String> {
        val root = getProjectDir(projectId)
        if (!root.exists()) return listOf("")
        val dirs = mutableListOf("")
        root.walkTopDown()
            .filter { it.isDirectory && it != root }
            .forEach { dirs.add(it.relativeTo(root).invariantSeparatorsPath) }
        return dirs.sorted()
    }

    suspend fun readTextFile(projectId: String, relativePath: String): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            val file = resolveSafeFile(projectId, relativePath)
            if (!file.exists() || !file.isFile) error("File not found: $relativePath")
            file.readText(Charsets.UTF_8)
        }
    }

    suspend fun writeTextFile(projectId: String, relativePath: String, content: String): Result<Unit> =
        withContext(Dispatchers.IO) {
            runCatching {
                val file = resolveSafeFile(projectId, relativePath)
                file.parentFile?.mkdirs()
                file.writeText(content, Charsets.UTF_8)
            }
        }

    suspend fun saveSnapshot(
        projectId: String,
        relativePath: String,
        content: String,
        reason: String = "manual"
    ) = withContext(Dispatchers.IO) {
        runCatching {
            val stamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date())
            val safeRel = relativePath.replace('/', '_').replace('\\', '_')
            val snapDir = File(snapshotsRootDir, projectId).apply { mkdirs() }
            File(snapDir, "${stamp}_${reason}_$safeRel.bak").writeText(content, Charsets.UTF_8)
        }
    }

    suspend fun createFile(projectId: String, relativePath: String, initialContent: String = ""): Result<String> =
        withContext(Dispatchers.IO) {
            runCatching {
                val file = resolveSafeFile(projectId, relativePath)
                if (file.exists()) error("A file already exists at $relativePath")
                file.parentFile?.mkdirs()
                val starter = initialContent.ifEmpty {
                    defaultTemplateForExtension(file.extension.lowercase(), file.nameWithoutExtension)
                }
                file.writeText(starter, Charsets.UTF_8)
                file.relativeTo(getProjectDir(projectId)).invariantSeparatorsPath
            }
        }

    suspend fun createFolder(projectId: String, relativePath: String): Result<String> =
        withContext(Dispatchers.IO) {
            runCatching {
                val dir = resolveSafeFile(projectId, relativePath)
                if (dir.exists()) error("Folder already exists")
                if (!dir.mkdirs()) error("Could not create folder")
                dir.relativeTo(getProjectDir(projectId)).invariantSeparatorsPath
            }
        }

    suspend fun renameEntry(projectId: String, relativePath: String, newName: String): Result<String> =
        withContext(Dispatchers.IO) {
            runCatching {
                val cleanNew = newName.trim().replace('/', '_').replace('\\', '_')
                if (cleanNew.isBlank()) error("Name cannot be empty")
                val src = resolveSafeFile(projectId, relativePath)
                if (!src.exists()) error("Source does not exist")
                val dest = File(src.parentFile ?: getProjectDir(projectId), cleanNew)
                val root = getProjectDir(projectId)
                if (!dest.canonicalPath.startsWith(root.canonicalPath + File.separator)) {
                    error("Invalid destination name")
                }
                if (dest.exists()) error("An item named '$cleanNew' already exists")
                if (!src.renameTo(dest)) error("Rename failed")
                dest.relativeTo(root).invariantSeparatorsPath
            }
        }

    suspend fun duplicateEntry(projectId: String, relativePath: String): Result<String> =
        withContext(Dispatchers.IO) {
            runCatching {
                val src = resolveSafeFile(projectId, relativePath)
                if (!src.exists()) error("Source does not exist")
                val parent = src.parentFile ?: getProjectDir(projectId)
                val baseName = if (src.isDirectory) src.name else src.nameWithoutExtension
                val ext = if (src.isDirectory || src.extension.isEmpty()) "" else ".${src.extension}"
                var idx = 1
                var candidate: File
                do {
                    val suffix = if (idx == 1) "_copy" else "_copy_$idx"
                    candidate = File(parent, "$baseName$suffix$ext")
                    idx++
                } while (candidate.exists())
                if (src.isDirectory) {
                    src.copyRecursively(candidate, overwrite = false)
                } else {
                    src.copyTo(candidate, overwrite = false)
                }
                candidate.relativeTo(getProjectDir(projectId)).invariantSeparatorsPath
            }
        }

    suspend fun moveEntry(projectId: String, relativePath: String, targetFolderRel: String): Result<String> =
        withContext(Dispatchers.IO) {
            runCatching {
                val src = resolveSafeFile(projectId, relativePath)
                if (!src.exists()) error("Source does not exist")
                val destDir = resolveSafeFile(projectId, targetFolderRel)
                if (!destDir.exists()) destDir.mkdirs()
                if (!destDir.isDirectory) error("Target is not a folder")
                val dest = File(destDir, src.name)
                if (dest.canonicalPath == src.canonicalPath) return@runCatching relativePath
                if (src.isDirectory && dest.canonicalPath.startsWith(src.canonicalPath + File.separator)) {
                    error("Cannot move a folder inside itself")
                }
                if (dest.exists()) error("Destination already has '${src.name}'")
                if (!src.renameTo(dest)) {
                    if (src.isDirectory) {
                        src.copyRecursively(dest, overwrite = false)
                        src.deleteRecursively()
                    } else {
                        src.copyTo(dest, overwrite = false)
                        src.delete()
                    }
                }
                dest.relativeTo(getProjectDir(projectId)).invariantSeparatorsPath
            }
        }

    suspend fun deleteEntry(projectId: String, relativePath: String): Result<Unit> =
        withContext(Dispatchers.IO) {
            runCatching {
                val target = resolveSafeFile(projectId, relativePath)
                if (target.exists()) {
                    if (target.isDirectory) target.deleteRecursively() else target.delete()
                }
                Unit
            }
        }

    suspend fun importUriIntoProject(
        projectId: String,
        targetFolderRel: String,
        uri: Uri,
        fallbackPrefix: String = "asset"
    ): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            val root = getProjectDir(projectId)
            val destDir = resolveSafeFile(projectId, targetFolderRel).apply { mkdirs() }
            val resolvedName = resolveDisplayName(uri)
                ?: "${fallbackPrefix}_${System.currentTimeMillis()}.${guessExtensionFromMime(uri)}"
            val cleanName = resolvedName.replace('/', '_').replace('\\', '_')
            var destFile = File(destDir, cleanName)
            var counter = 1
            while (destFile.exists()) {
                val base = destFile.nameWithoutExtension
                val ext = if (destFile.extension.isNotEmpty()) ".${destFile.extension}" else ""
                destFile = File(destDir, "${base}_$counter$ext")
                counter++
            }
            context.contentResolver.openInputStream(uri)?.use { input ->
                FileOutputStream(destFile).use { output ->
                    input.copyTo(output)
                }
            } ?: error("Unable to read selected file")
            destFile.relativeTo(root).invariantSeparatorsPath
        }
    }

    fun shareProjectFile(projectId: String, relativePath: String): Boolean {
        return runCatching {
            val file = resolveSafeFile(projectId, relativePath)
            if (!file.exists() || !file.isFile) return false
            val authority = "${context.packageName}.fileprovider"
            val contentUri = FileProvider.getUriForFile(context, authority, file)
            val mime = guessShareMime(file.extension.lowercase())
            val intent = Intent(Intent.ACTION_SEND).apply {
                type = mime
                putExtra(Intent.EXTRA_STREAM, contentUri)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            val chooser = Intent.createChooser(intent, "Share ${file.name}").apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(chooser)
            true
        }.getOrDefault(false)
    }

    suspend fun searchAcrossProject(
        projectId: String,
        query: String,
        caseSensitive: Boolean = false
    ): List<GlobalSearchMatch> = withContext(Dispatchers.IO) {
        if (query.isBlank()) return@withContext emptyList()
        val root = getProjectDir(projectId)
        if (!root.exists()) return@withContext emptyList()

        val matches = mutableListOf<GlobalSearchMatch>()
        root.walkTopDown()
            .filter { it.isFile && isTextEditableExtension(it.extension.lowercase()) && it.length() <= 2_500_000L }
            .sortedBy { it.relativeTo(root).invariantSeparatorsPath }
            .forEach { file ->
                val rel = file.relativeTo(root).invariantSeparatorsPath
                runCatching {
                    file.bufferedReader(Charsets.UTF_8).useLines { seq ->
                        seq.forEachIndexed { idx, line ->
                            if (line.contains(query, ignoreCase = !caseSensitive)) {
                                matches.add(
                                    GlobalSearchMatch(
                                        relativePath = rel,
                                        lineNumber = idx + 1,
                                        linePreview = line.trim().take(120)
                                    )
                                )
                            }
                            if (matches.size >= 300) return@useLines
                        }
                    }
                }
                if (matches.size >= 300) return@forEach
            }
        matches
    }

    suspend fun replaceAcrossProject(
        projectId: String,
        query: String,
        replacement: String,
        caseSensitive: Boolean = false
    ): Result<ReplaceSummary> = withContext(Dispatchers.IO) {
        runCatching {
            if (query.isEmpty()) error("Search query cannot be empty")
            val root = getProjectDir(projectId)
            if (!root.exists()) error("Project folder not found")

            var filesModified = 0
            var totalOccurrences = 0
            val regex = Regex(Regex.escape(query), if (caseSensitive) emptySet() else setOf(RegexOption.IGNORE_CASE))

            root.walkTopDown()
                .filter { it.isFile && isTextEditableExtension(it.extension.lowercase()) && it.length() <= 2_500_000L }
                .forEach { file ->
                    val content = file.readText(Charsets.UTF_8)
                    val count = regex.findAll(content).count()
                    if (count > 0) {
                        val rel = file.relativeTo(root).invariantSeparatorsPath
                        saveSnapshot(projectId, rel, content, reason = "replace_all")
                        val updated = regex.replace(content) { replacement }
                        file.writeText(updated, Charsets.UTF_8)
                        filesModified++
                        totalOccurrences += count
                    }
                }
            ReplaceSummary(filesModified = filesModified, occurrencesReplaced = totalOccurrences)
        }
    }

    fun getFile(projectId: String, relativePath: String): File? {
        return runCatching { resolveSafeFile(projectId, relativePath) }.getOrNull()
    }

    private fun resolveDisplayName(uri: Uri): String? {
        return runCatching {
            context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { cursor ->
                if (cursor.moveToFirst()) {
                    val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                    if (idx >= 0) cursor.getString(idx) else null
                } else null
            }
        }.getOrNull()
    }

    private fun guessExtensionFromMime(uri: Uri): String {
        val mime = context.contentResolver.getType(uri)?.lowercase() ?: return "bin"
        return when {
            "png" in mime -> "png"
            "webp" in mime -> "webp"
            "gif" in mime -> "gif"
            "svg" in mime -> "svg"
            "jpeg" in mime || "jpg" in mime -> "jpg"
            "html" in mime -> "html"
            "css" in mime -> "css"
            "javascript" in mime -> "js"
            "json" in mime -> "json"
            "ttf" in mime -> "ttf"
            "woff2" in mime -> "woff2"
            else -> "bin"
        }
    }

    private fun guessShareMime(ext: String): String {
        return when (ext) {
            "html", "htm" -> "text/html"
            "css" -> "text/css"
            "js", "mjs", "json", "md", "txt", "xml", "svg" -> "text/plain"
            "png", "jpg", "jpeg", "webp", "gif" -> "image/*"
            else -> "*/*"
        }
    }

    private fun defaultTemplateForExtension(ext: String, baseName: String): String {
        return when (ext) {
            "html", "htm" -> """
                <!DOCTYPE html>
                <html lang="en">
                <head>
                    <meta charset="UTF-8">
                    <meta name="viewport" content="width=device-width, initial-scale=1.0">
                    <title>$baseName</title>
                </head>
                <body>
                    <h1>$baseName</h1>
                </body>
                </html>
            """.trimIndent()
            "css" -> "/* $baseName.css */\nbody {\n  margin: 0;\n  font-family: system-ui, sans-serif;\n}\n"
            "js", "mjs" -> "// $baseName.js\ndocument.addEventListener('DOMContentLoaded', () => {\n  console.log('$baseName ready');\n});\n"
            "json" -> "{\n  \"name\": \"$baseName\"\n}\n"
            "md" -> "# $baseName\n\n"
            else -> ""
        }
    }

    companion object {
        private val TEXT_EXTENSIONS = setOf(
            "html", "htm", "css", "js", "mjs", "jsx", "ts", "tsx",
            "json", "md", "txt", "svg", "xml", "yaml", "yml", "csv", "env"
        )
        private val IMAGE_EXTENSIONS = setOf("png", "jpg", "jpeg", "webp", "gif", "bmp", "ico", "svg")
        private val FONT_EXTENSIONS = setOf("ttf", "otf", "woff", "woff2")
        private val AUDIO_VIDEO_EXTENSIONS = setOf("mp3", "wav", "ogg", "mp4", "webm")

        fun isTextEditableExtension(ext: String): Boolean = ext.lowercase() in TEXT_EXTENSIONS
        fun isImageExtension(ext: String): Boolean = ext.lowercase() in IMAGE_EXTENSIONS
        fun isFontExtension(ext: String): Boolean = ext.lowercase() in FONT_EXTENSIONS
        fun isMediaExtension(ext: String): Boolean =
            isImageExtension(ext) || isFontExtension(ext) || ext.lowercase() in AUDIO_VIDEO_EXTENSIONS

        /**
         * Computes a clean line-by-line diff (LCS on reasonably sized files, fast fallback for huge files).
         */
        fun computeLineDiff(oldText: String, newText: String): List<DiffLine> {
            val oldLines = oldText.lines()
            val newLines = newText.lines()
            val m = oldLines.size
            val n = newLines.size

            if (m * n > 400_000) {
                // Fast bounded diff for very large files
                val out = mutableListOf<DiffLine>()
                val minLen = minOf(m, n)
                for (i in 0 until minLen) {
                    if (oldLines[i] == newLines[i]) {
                        out.add(DiffLine(DiffLineType.CONTEXT, i + 1, i + 1, oldLines[i]))
                    } else {
                        out.add(DiffLine(DiffLineType.REMOVED, i + 1, null, oldLines[i]))
                        out.add(DiffLine(DiffLineType.ADDED, null, i + 1, newLines[i]))
                    }
                }
                for (i in minLen until m) {
                    out.add(DiffLine(DiffLineType.REMOVED, i + 1, null, oldLines[i]))
                }
                for (j in minLen until n) {
                    out.add(DiffLine(DiffLineType.ADDED, null, j + 1, newLines[j]))
                }
                return out
            }

            val dp = Array(m + 1) { IntArray(n + 1) }
            for (i in m - 1 downTo 0) {
                for (j in n - 1 downTo 0) {
                    dp[i][j] = if (oldLines[i] == newLines[j]) {
                        1 + dp[i + 1][j + 1]
                    } else {
                        maxOf(dp[i + 1][j], dp[i][j + 1])
                    }
                }
            }

            val result = mutableListOf<DiffLine>()
            var i = 0
            var j = 0
            while (i < m && j < n) {
                when {
                    oldLines[i] == newLines[j] -> {
                        result.add(DiffLine(DiffLineType.CONTEXT, i + 1, j + 1, oldLines[i]))
                        i++
                        j++
                    }
                    dp[i + 1][j] >= dp[i][j + 1] -> {
                        result.add(DiffLine(DiffLineType.REMOVED, i + 1, null, oldLines[i]))
                        i++
                    }
                    else -> {
                        result.add(DiffLine(DiffLineType.ADDED, null, j + 1, newLines[j]))
                        j++
                    }
                }
            }
            while (i < m) {
                result.add(DiffLine(DiffLineType.REMOVED, i + 1, null, oldLines[i]))
                i++
            }
            while (j < n) {
                result.add(DiffLine(DiffLineType.ADDED, null, j + 1, newLines[j]))
                j++
            }
            return result
        }
    }
}
