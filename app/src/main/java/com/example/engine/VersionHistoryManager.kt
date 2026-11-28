package com.example.engine

import android.content.Context
import com.example.data.WebProjectEntity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.security.MessageDigest
import java.util.UUID

data class VersionFileEntry(
    val relativePath: String,
    val sha256: String,
    val sizeBytes: Long
)

data class ProjectVersionEntry(
    val id: String,
    val projectId: String,
    val name: String,
    val reason: String,
    val createdAt: Long,
    val totalBytes: Long,
    val deltaBytes: Long,
    val fileCount: Int,
    val changedFiles: List<String>,
    val files: List<VersionFileEntry>
)

enum class VersionDiffStatus {
    MODIFIED,
    ADDED_IN_CURRENT,
    REMOVED_IN_CURRENT
}

data class VersionFileDiff(
    val relativePath: String,
    val status: VersionDiffStatus,
    val snapshotBytes: Long,
    val currentBytes: Long,
    val isTextFile: Boolean,
    val diffLines: List<DiffLine>
)

enum class TrashItemType {
    PROJECT,
    FILE
}

data class TrashItem(
    val trashId: String,
    val type: TrashItemType,
    val displayName: String,
    val projectId: String,
    val projectName: String,
    val originalRelativePath: String,
    val sizeBytes: Long,
    val deletedAt: Long,
    val expiresAt: Long
) {
    val daysRemaining: Int
        get() {
            val remainingMs = (expiresAt - System.currentTimeMillis()).coerceAtLeast(0L)
            return ((remainingMs + 86_399_999L) / 86_400_000L).toInt()
        }
}

/**
 * Manages deduplicated incremental project snapshots and a 30-day Recycle Bin.
 * Blobs are content-addressed by SHA-256 so unchanged files take zero extra disk space across versions.
 */
class VersionHistoryManager(private val context: Context) {

    companion object {
        const val TRASH_RETENTION_MS = 30L * 24L * 60L * 60L * 1000L
    }

    private val projectsRootDir: File
        get() = File(context.filesDir, "projects").apply { if (!exists()) mkdirs() }

    private val versionStoreDir: File
        get() = File(context.filesDir, "version_store").apply { if (!exists()) mkdirs() }

    private val blobsDir: File
        get() = File(versionStoreDir, "blobs").apply { if (!exists()) mkdirs() }

    private val projectManifestsRoot: File
        get() = File(versionStoreDir, "projects").apply { if (!exists()) mkdirs() }

    private val recycleBinDir: File
        get() = File(context.filesDir, "recycle_bin").apply { if (!exists()) mkdirs() }

    private fun projectDir(projectId: String): File = File(projectsRootDir, projectId)

    private fun projectVersionsDir(projectId: String): File =
        File(projectManifestsRoot, projectId).apply { if (!exists()) mkdirs() }

    private fun resolveSafeProjectFile(projectId: String, relativePath: String): File {
        val root = projectDir(projectId)
        val clean = relativePath.trimStart('/').replace('\\', '/')
        val target = if (clean.isEmpty()) root else File(root, clean)
        val canonicalRoot = root.canonicalPath
        val canonicalTarget = target.canonicalPath
        if (canonicalTarget != canonicalRoot && !canonicalTarget.startsWith(canonicalRoot + File.separator)) {
            throw SecurityException("Invalid project path: $relativePath")
        }
        return target
    }

    suspend fun saveSnapshot(
        projectId: String,
        name: String,
        reason: String,
        maxVersions: Int,
        forceIfUnchanged: Boolean = false
    ): Result<ProjectVersionEntry?> = withContext(Dispatchers.IO) {
        runCatching {
            val root = projectDir(projectId)
            if (!root.exists()) return@runCatching null

            val currentEntries = mutableListOf<VersionFileEntry>()
            var totalBytes = 0L

            root.walkTopDown()
                .filter { it.isFile }
                .sortedBy { it.relativeTo(root).invariantSeparatorsPath }
                .forEach { file ->
                    val rel = file.relativeTo(root).invariantSeparatorsPath
                    val hash = sha256File(file)
                    val blob = File(blobsDir, hash)
                    if (!blob.exists()) {
                        file.copyTo(blob, overwrite = false)
                    }
                    val len = file.length()
                    totalBytes += len
                    currentEntries.add(VersionFileEntry(rel, hash, len))
                }

            val existingVersions = listVersionsSync(projectId)
            val previous = existingVersions.firstOrNull()
            val prevMap = previous?.files?.associateBy { it.relativePath }.orEmpty()
            val currMap = currentEntries.associateBy { it.relativePath }

            val changed = mutableListOf<String>()
            var deltaBytes = 0L
            for ((path, entry) in currMap) {
                val old = prevMap[path]
                if (old == null || old.sha256 != entry.sha256) {
                    changed.add(path)
                    deltaBytes += entry.sizeBytes
                }
            }
            for ((path, _) in prevMap) {
                if (path !in currMap) {
                    changed.add(path)
                }
            }

            if (!forceIfUnchanged && previous != null && changed.isEmpty()) {
                return@runCatching null
            }

            val id = UUID.randomUUID().toString().take(12)
            val now = System.currentTimeMillis()
            val entry = ProjectVersionEntry(
                id = id,
                projectId = projectId,
                name = name.trim().ifBlank { "Snapshot" },
                reason = reason,
                createdAt = now,
                totalBytes = totalBytes,
                deltaBytes = if (previous == null) totalBytes else deltaBytes,
                fileCount = currentEntries.size,
                changedFiles = changed.sorted(),
                files = currentEntries
            )

            val manifestFile = File(projectVersionsDir(projectId), "${now}_$id.json")
            manifestFile.writeText(serializeVersion(entry).toString(2), Charsets.UTF_8)

            pruneVersionsSync(projectId, maxVersions)
            entry
        }
    }

    suspend fun listVersions(projectId: String): List<ProjectVersionEntry> = withContext(Dispatchers.IO) {
        listVersionsSync(projectId)
    }

    private fun listVersionsSync(projectId: String): List<ProjectVersionEntry> {
        val dir = projectVersionsDir(projectId)
        if (!dir.exists()) return emptyList()
        return dir.listFiles()
            ?.filter { it.isFile && it.extension.equals("json", true) }
            ?.mapNotNull { runCatching { parseVersion(JSONObject(it.readText(Charsets.UTF_8))) }.getOrNull() }
            ?.sortedByDescending { it.createdAt }
            ?: emptyList()
    }

    suspend fun diffVersionAgainstCurrent(
        projectId: String,
        versionId: String
    ): List<VersionFileDiff> = withContext(Dispatchers.IO) {
        val version = listVersionsSync(projectId).firstOrNull { it.id == versionId } ?: return@withContext emptyList()
        val root = projectDir(projectId)
        val currentMap = mutableMapOf<String, File>()
        if (root.exists()) {
            root.walkTopDown().filter { it.isFile }.forEach { f ->
                currentMap[f.relativeTo(root).invariantSeparatorsPath] = f
            }
        }
        val snapMap = version.files.associateBy { it.relativePath }
        val allPaths = (snapMap.keys + currentMap.keys).sorted()
        val diffs = mutableListOf<VersionFileDiff>()

        for (rel in allPaths) {
            val snapEntry = snapMap[rel]
            val currFile = currentMap[rel]
            when {
                snapEntry != null && currFile != null -> {
                    val currHash = sha256File(currFile)
                    if (currHash != snapEntry.sha256) {
                        val ext = currFile.extension.lowercase()
                        val isText = ProjectFileManager.isTextEditableExtension(ext)
                        val diffLines = if (isText && snapEntry.sizeBytes <= 600_000L && currFile.length() <= 600_000L) {
                            val blob = File(blobsDir, snapEntry.sha256)
                            val oldText = if (blob.exists()) blob.readText(Charsets.UTF_8) else ""
                            val newText = currFile.readText(Charsets.UTF_8)
                            ProjectFileManager.computeLineDiff(oldText, newText)
                        } else {
                            emptyList()
                        }
                        diffs.add(
                            VersionFileDiff(
                                relativePath = rel,
                                status = VersionDiffStatus.MODIFIED,
                                snapshotBytes = snapEntry.sizeBytes,
                                currentBytes = currFile.length(),
                                isTextFile = isText,
                                diffLines = diffLines
                            )
                        )
                    }
                }
                snapEntry == null && currFile != null -> {
                    val ext = currFile.extension.lowercase()
                    val isText = ProjectFileManager.isTextEditableExtension(ext)
                    diffs.add(
                        VersionFileDiff(
                            relativePath = rel,
                            status = VersionDiffStatus.ADDED_IN_CURRENT,
                            snapshotBytes = 0L,
                            currentBytes = currFile.length(),
                            isTextFile = isText,
                            diffLines = emptyList()
                        )
                    )
                }
                snapEntry != null && currFile == null -> {
                    val ext = rel.substringAfterLast('.', "").lowercase()
                    val isText = ProjectFileManager.isTextEditableExtension(ext)
                    diffs.add(
                        VersionFileDiff(
                            relativePath = rel,
                            status = VersionDiffStatus.REMOVED_IN_CURRENT,
                            snapshotBytes = snapEntry.sizeBytes,
                            currentBytes = 0L,
                            isTextFile = isText,
                            diffLines = emptyList()
                        )
                    )
                }
            }
        }
        diffs
    }

    suspend fun restoreWholeProject(
        projectId: String,
        versionId: String,
        maxVersions: Int
    ): Result<ProjectVersionEntry> = withContext(Dispatchers.IO) {
        runCatching {
            val targetVersion = listVersionsSync(projectId).firstOrNull { it.id == versionId }
                ?: error("Snapshot not found")

            saveSnapshot(
                projectId = projectId,
                name = "Before restore to ${targetVersion.name}",
                reason = "restore",
                maxVersions = maxVersions,
                forceIfUnchanged = false
            )

            val root = projectDir(projectId)
            root.deleteRecursively()
            root.mkdirs()

            for (fileEntry in targetVersion.files) {
                val blob = File(blobsDir, fileEntry.sha256)
                if (!blob.exists()) continue
                val dest = resolveSafeProjectFile(projectId, fileEntry.relativePath)
                dest.parentFile?.mkdirs()
                blob.copyTo(dest, overwrite = true)
            }
            targetVersion
        }
    }

    suspend fun restoreSingleFile(
        projectId: String,
        versionId: String,
        relativePath: String,
        maxVersions: Int
    ): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            val targetVersion = listVersionsSync(projectId).firstOrNull { it.id == versionId }
                ?: error("Snapshot not found")
            val fileEntry = targetVersion.files.firstOrNull { it.relativePath == relativePath }
                ?: error("File $relativePath not in snapshot")
            val blob = File(blobsDir, fileEntry.sha256)
            if (!blob.exists()) error("Stored file data is missing")

            saveSnapshot(
                projectId = projectId,
                name = "Before restoring $relativePath",
                reason = "restore_file",
                maxVersions = maxVersions,
                forceIfUnchanged = false
            )

            val dest = resolveSafeProjectFile(projectId, relativePath)
            dest.parentFile?.mkdirs()
            blob.copyTo(dest, overwrite = true)
            relativePath
        }
    }

    suspend fun deleteVersion(projectId: String, versionId: String) = withContext(Dispatchers.IO) {
        val dir = projectVersionsDir(projectId)
        dir.listFiles()
            ?.filter { it.isFile && it.name.endsWith("_$versionId.json") }
            ?.forEach { it.delete() }
        garbageCollectOrphanBlobs()
    }

    suspend fun pruneAllProjects(maxVersions: Int) = withContext(Dispatchers.IO) {
        if (maxVersions <= 0) return@withContext
        projectManifestsRoot.listFiles()?.filter { it.isDirectory }?.forEach { projDir ->
            pruneVersionsSync(projDir.name, maxVersions)
        }
        garbageCollectOrphanBlobs()
    }

    fun deleteAllVersionsForProject(projectId: String) {
        projectVersionsDir(projectId).deleteRecursively()
        garbageCollectOrphanBlobs()
    }

    private fun pruneVersionsSync(projectId: String, maxVersions: Int) {
        if (maxVersions <= 0) return
        val dir = projectVersionsDir(projectId)
        val files = dir.listFiles()
            ?.filter { it.isFile && it.extension.equals("json", true) }
            ?.sortedByDescending { it.name }
            ?: return
        if (files.size > maxVersions) {
            files.drop(maxVersions).forEach { it.delete() }
            garbageCollectOrphanBlobs()
        }
    }

    private fun garbageCollectOrphanBlobs() {
        val referenced = HashSet<String>()
        projectManifestsRoot.listFiles()?.filter { it.isDirectory }?.forEach { dir ->
            dir.listFiles()?.filter { it.isFile && it.extension == "json" }?.forEach { manifest ->
                runCatching {
                    val obj = JSONObject(manifest.readText(Charsets.UTF_8))
                    val arr = obj.optJSONArray("files") ?: return@runCatching
                    for (i in 0 until arr.length()) {
                        referenced.add(arr.getJSONObject(i).optString("sha256"))
                    }
                }
            }
        }
        blobsDir.listFiles()?.forEach { blob ->
            if (blob.isFile && blob.name !in referenced) {
                blob.delete()
            }
        }
    }

    // ==================== 30-DAY RECYCLE BIN ====================

    suspend fun moveProjectToTrash(
        project: WebProjectEntity,
        retentionDays: Int = 30
    ): Result<TrashItem> = withContext(Dispatchers.IO) {
        runCatching {
            val trashId = "proj_${System.currentTimeMillis()}_${UUID.randomUUID().toString().take(8)}"
            val entryDir = File(recycleBinDir, trashId).apply { mkdirs() }
            val payloadDir = File(entryDir, "payload").apply { mkdirs() }
            val srcDir = projectDir(project.id)
            if (srcDir.exists()) {
                srcDir.copyRecursively(payloadDir, overwrite = true)
                srcDir.deleteRecursively()
            }
            val now = System.currentTimeMillis()
            val expiresAt = now + retentionDays.coerceIn(1, 90).toLong() * 86_400_000L
            val sizeBytes = payloadDir.walkTopDown().filter { it.isFile }.sumOf { it.length() }

            val meta = JSONObject().apply {
                put("trashId", trashId)
                put("type", TrashItemType.PROJECT.name)
                put("displayName", project.name)
                put("projectId", project.id)
                put("projectName", project.name)
                put("originalRelativePath", "")
                put("sizeBytes", sizeBytes)
                put("deletedAt", now)
                put("expiresAt", expiresAt)
                put("entity", serializeProjectEntity(project))
            }
            File(entryDir, "meta.json").writeText(meta.toString(2), Charsets.UTF_8)

            TrashItem(
                trashId = trashId,
                type = TrashItemType.PROJECT,
                displayName = project.name,
                projectId = project.id,
                projectName = project.name,
                originalRelativePath = "",
                sizeBytes = sizeBytes,
                deletedAt = now,
                expiresAt = expiresAt
            )
        }
    }

    suspend fun moveFileToTrash(
        projectId: String,
        projectName: String,
        relativePath: String,
        retentionDays: Int = 30
    ): Result<TrashItem> = withContext(Dispatchers.IO) {
        runCatching {
            val src = resolveSafeProjectFile(projectId, relativePath)
            if (!src.exists()) error("File not found: $relativePath")

            val trashId = "file_${System.currentTimeMillis()}_${UUID.randomUUID().toString().take(8)}"
            val entryDir = File(recycleBinDir, trashId).apply { mkdirs() }
            val payloadTarget = File(entryDir, "payload")
            if (src.isDirectory) {
                src.copyRecursively(payloadTarget, overwrite = true)
                src.deleteRecursively()
            } else {
                src.copyTo(payloadTarget, overwrite = true)
                src.delete()
            }

            val sizeBytes = if (payloadTarget.isDirectory) {
                payloadTarget.walkTopDown().filter { it.isFile }.sumOf { it.length() }
            } else {
                payloadTarget.length()
            }
            val now = System.currentTimeMillis()
            val expiresAt = now + retentionDays.coerceIn(1, 90).toLong() * 86_400_000L
            val display = src.name

            val meta = JSONObject().apply {
                put("trashId", trashId)
                put("type", TrashItemType.FILE.name)
                put("displayName", display)
                put("projectId", projectId)
                put("projectName", projectName)
                put("originalRelativePath", relativePath)
                put("sizeBytes", sizeBytes)
                put("deletedAt", now)
                put("expiresAt", expiresAt)
            }
            File(entryDir, "meta.json").writeText(meta.toString(2), Charsets.UTF_8)

            TrashItem(
                trashId = trashId,
                type = TrashItemType.FILE,
                displayName = display,
                projectId = projectId,
                projectName = projectName,
                originalRelativePath = relativePath,
                sizeBytes = sizeBytes,
                deletedAt = now,
                expiresAt = expiresAt
            )
        }
    }

    suspend fun listTrashItems(): List<TrashItem> = withContext(Dispatchers.IO) {
        val now = System.currentTimeMillis()
        recycleBinDir.listFiles()
            ?.filter { it.isDirectory }
            ?.mapNotNull { dir ->
                val metaFile = File(dir, "meta.json")
                if (!metaFile.exists()) return@mapNotNull null
                runCatching {
                    val obj = JSONObject(metaFile.readText(Charsets.UTF_8))
                    val expiresAt = obj.optLong("expiresAt", 0L)
                    if (expiresAt <= now) {
                        dir.deleteRecursively()
                        null
                    } else {
                        TrashItem(
                            trashId = obj.getString("trashId"),
                            type = TrashItemType.valueOf(obj.getString("type")),
                            displayName = obj.optString("displayName", "Item"),
                            projectId = obj.getString("projectId"),
                            projectName = obj.optString("projectName", "Project"),
                            originalRelativePath = obj.optString("originalRelativePath", ""),
                            sizeBytes = obj.optLong("sizeBytes", 0L),
                            deletedAt = obj.optLong("deletedAt", 0L),
                            expiresAt = expiresAt
                        )
                    }
                }.getOrNull()
            }
            ?.sortedByDescending { it.deletedAt }
            ?: emptyList()
    }

    suspend fun restoreProjectFromTrash(trashId: String): Result<WebProjectEntity> = withContext(Dispatchers.IO) {
        runCatching {
            val entryDir = File(recycleBinDir, trashId)
            val metaFile = File(entryDir, "meta.json")
            if (!metaFile.exists()) error("Trash entry not found")
            val obj = JSONObject(metaFile.readText(Charsets.UTF_8))
            if (obj.optString("type") != TrashItemType.PROJECT.name) error("Not a trashed project")
            val entityObj = obj.getJSONObject("entity")
            val entity = deserializeProjectEntity(entityObj)

            val payload = File(entryDir, "payload")
            val dest = projectDir(entity.id)
            dest.deleteRecursively()
            dest.mkdirs()
            if (payload.exists()) {
                payload.copyRecursively(dest, overwrite = true)
            }
            entryDir.deleteRecursively()
            entity.copy(updatedAt = System.currentTimeMillis())
        }
    }

    suspend fun restoreFileFromTrash(trashId: String): Result<Pair<String, String>> = withContext(Dispatchers.IO) {
        runCatching {
            val entryDir = File(recycleBinDir, trashId)
            val metaFile = File(entryDir, "meta.json")
            if (!metaFile.exists()) error("Trash entry not found")
            val obj = JSONObject(metaFile.readText(Charsets.UTF_8))
            if (obj.optString("type") != TrashItemType.FILE.name) error("Not a trashed file")
            val projectId = obj.getString("projectId")
            val relPath = obj.getString("originalRelativePath")
            val payload = File(entryDir, "payload")
            if (!payload.exists()) error("Trashed file payload missing")

            val destRoot = projectDir(projectId)
            if (!destRoot.exists()) error("Original project no longer exists")
            var dest = resolveSafeProjectFile(projectId, relPath)
            if (dest.exists()) {
                val parent = dest.parentFile ?: destRoot
                val base = if (dest.isDirectory) dest.name else dest.nameWithoutExtension
                val ext = if (dest.isDirectory || dest.extension.isEmpty()) "" else ".${dest.extension}"
                dest = File(parent, "${base}_restored$ext")
            }
            dest.parentFile?.mkdirs()
            if (payload.isDirectory) {
                payload.copyRecursively(dest, overwrite = true)
            } else {
                payload.copyTo(dest, overwrite = true)
            }
            entryDir.deleteRecursively()
            projectId to dest.relativeTo(destRoot).invariantSeparatorsPath
        }
    }

    suspend fun deleteTrashItemPermanently(trashId: String) = withContext(Dispatchers.IO) {
        val dir = File(recycleBinDir, trashId)
        if (dir.exists() && dir.canonicalPath.startsWith(recycleBinDir.canonicalPath + File.separator)) {
            dir.deleteRecursively()
        }
    }

    suspend fun emptyTrash() = withContext(Dispatchers.IO) {
        recycleBinDir.listFiles()?.forEach { it.deleteRecursively() }
    }

    suspend fun purgeExpiredTrash(retentionDays: Int = 30): Int = withContext(Dispatchers.IO) {
        val now = System.currentTimeMillis()
        val windowMs = retentionDays.coerceIn(1, 90).toLong() * 86_400_000L
        var purged = 0
        recycleBinDir.listFiles()?.filter { it.isDirectory }?.forEach { dir ->
            val metaFile = File(dir, "meta.json")
            val expired = runCatching {
                val obj = JSONObject(metaFile.readText(Charsets.UTF_8))
                val deletedAt = obj.optLong("deletedAt", 0L)
                val storedExpiry = obj.optLong("expiresAt", 0L)
                val effectiveExpiry = if (deletedAt > 0L) minOf(storedExpiry, deletedAt + windowMs) else storedExpiry
                effectiveExpiry <= now
            }.getOrDefault(false)
            if (expired || !metaFile.exists()) {
                dir.deleteRecursively()
                purged++
            }
        }
        purged
    }

    fun getHistoryAndTrashStorageBytes(): Long {
        val history = versionStoreDir.walkTopDown().filter { it.isFile }.sumOf { it.length() }
        val trash = recycleBinDir.walkTopDown().filter { it.isFile }.sumOf { it.length() }
        return history + trash
    }

    private fun sha256File(file: File): String {
        val md = MessageDigest.getInstance("SHA-256")
        file.inputStream().use { input ->
            val buf = ByteArray(8192)
            while (true) {
                val read = input.read(buf)
                if (read <= 0) break
                md.update(buf, 0, read)
            }
        }
        return md.digest().joinToString("") { "%02x".format(it) }
    }

    private fun serializeVersion(entry: ProjectVersionEntry): JSONObject {
        val filesArr = JSONArray()
        entry.files.forEach { f ->
            filesArr.put(
                JSONObject().apply {
                    put("relativePath", f.relativePath)
                    put("sha256", f.sha256)
                    put("sizeBytes", f.sizeBytes)
                }
            )
        }
        val changedArr = JSONArray().apply { entry.changedFiles.forEach { put(it) } }
        return JSONObject().apply {
            put("id", entry.id)
            put("projectId", entry.projectId)
            put("name", entry.name)
            put("reason", entry.reason)
            put("createdAt", entry.createdAt)
            put("totalBytes", entry.totalBytes)
            put("deltaBytes", entry.deltaBytes)
            put("fileCount", entry.fileCount)
            put("changedFiles", changedArr)
            put("files", filesArr)
        }
    }

    private fun parseVersion(obj: JSONObject): ProjectVersionEntry {
        val filesArr = obj.optJSONArray("files") ?: JSONArray()
        val files = buildList {
            for (i in 0 until filesArr.length()) {
                val f = filesArr.getJSONObject(i)
                add(
                    VersionFileEntry(
                        relativePath = f.getString("relativePath"),
                        sha256 = f.getString("sha256"),
                        sizeBytes = f.optLong("sizeBytes", 0L)
                    )
                )
            }
        }
        val changedArr = obj.optJSONArray("changedFiles") ?: JSONArray()
        val changed = buildList {
            for (i in 0 until changedArr.length()) {
                add(changedArr.getString(i))
            }
        }
        return ProjectVersionEntry(
            id = obj.getString("id"),
            projectId = obj.getString("projectId"),
            name = obj.optString("name", "Snapshot"),
            reason = obj.optString("reason", "manual"),
            createdAt = obj.optLong("createdAt", 0L),
            totalBytes = obj.optLong("totalBytes", 0L),
            deltaBytes = obj.optLong("deltaBytes", 0L),
            fileCount = obj.optInt("fileCount", files.size),
            changedFiles = changed,
            files = files
        )
    }

    private fun serializeProjectEntity(p: WebProjectEntity): JSONObject = JSONObject().apply {
        put("id", p.id)
        put("name", p.name)
        put("description", p.description)
        put("category", p.category)
        put("entryHtmlPath", p.entryHtmlPath)
        put("iconKey", p.iconKey)
        put("customIconPath", p.customIconPath ?: "")
        put("coverImagePath", p.coverImagePath ?: "")
        put("accentColorHex", p.accentColorHex)
        put("versionName", p.versionName)
        put("isFavorite", p.isFavorite)
        put("isProtected", p.isProtected)
        put("fileCount", p.fileCount)
        put("htmlPageCount", p.htmlPageCount)
        put("cssFileCount", p.cssFileCount)
        put("jsFileCount", p.jsFileCount)
        put("assetFileCount", p.assetFileCount)
        put("storageBytes", p.storageBytes)
        put("createdAt", p.createdAt)
        put("updatedAt", p.updatedAt)
        put("lastOpenedAt", p.lastOpenedAt ?: -1L)
        put("launchCount", p.launchCount)
        put("enableJavaScript", p.enableJavaScript)
        put("enableDomStorage", p.enableDomStorage)
        put("immersiveFullScreen", p.immersiveFullScreen)
        put("allowZoom", p.allowZoom)
        put("viewportDesktopMode", p.viewportDesktopMode)
        put("orientationLock", p.orientationLock)
        put("keepScreenOn", p.keepScreenOn)
        put("serverSlug", p.serverSlug)
        put("tags", p.tags)
        put("permCamera", p.permCamera)
        put("permMicrophone", p.permMicrophone)
        put("permLocation", p.permLocation)
        put("permNotifications", p.permNotifications)
        put("permClipboard", p.permClipboard)
        put("externalLinkPolicy", p.externalLinkPolicy)
    }

    private fun deserializeProjectEntity(obj: JSONObject): WebProjectEntity {
        val lastOpened = obj.optLong("lastOpenedAt", -1L).takeIf { it > 0L }
        return WebProjectEntity(
            id = obj.getString("id"),
            name = obj.optString("name", "Restored Project"),
            description = obj.optString("description", ""),
            category = obj.optString("category", "Utilities"),
            entryHtmlPath = obj.optString("entryHtmlPath", "index.html"),
            iconKey = obj.optString("iconKey", "auto"),
            customIconPath = obj.optString("customIconPath", "").ifBlank { null },
            coverImagePath = obj.optString("coverImagePath", "").ifBlank { null },
            accentColorHex = obj.optString("accentColorHex", "#5F6DF2"),
            versionName = obj.optString("versionName", "1.0.0"),
            isFavorite = obj.optBoolean("isFavorite", false),
            isProtected = obj.optBoolean("isProtected", false),
            fileCount = obj.optInt("fileCount", 0),
            htmlPageCount = obj.optInt("htmlPageCount", 0),
            cssFileCount = obj.optInt("cssFileCount", 0),
            jsFileCount = obj.optInt("jsFileCount", 0),
            assetFileCount = obj.optInt("assetFileCount", 0),
            storageBytes = obj.optLong("storageBytes", 0L),
            createdAt = obj.optLong("createdAt", System.currentTimeMillis()),
            updatedAt = obj.optLong("updatedAt", System.currentTimeMillis()),
            lastOpenedAt = lastOpened,
            launchCount = obj.optInt("launchCount", 0),
            enableJavaScript = obj.optBoolean("enableJavaScript", true),
            enableDomStorage = obj.optBoolean("enableDomStorage", true),
            immersiveFullScreen = obj.optBoolean("immersiveFullScreen", false),
            allowZoom = obj.optBoolean("allowZoom", false),
            viewportDesktopMode = obj.optBoolean("viewportDesktopMode", false),
            orientationLock = obj.optString("orientationLock", "UNLOCKED"),
            keepScreenOn = obj.optBoolean("keepScreenOn", false),
            serverSlug = obj.optString("serverSlug", ""),
            tags = obj.optString("tags", ""),
            permCamera = obj.optString("permCamera", "OFF"),
            permMicrophone = obj.optString("permMicrophone", "OFF"),
            permLocation = obj.optString("permLocation", "OFF"),
            permNotifications = obj.optString("permNotifications", "OFF"),
            permClipboard = obj.optString("permClipboard", "OFF"),
            externalLinkPolicy = obj.optString("externalLinkPolicy", "ASK")
        )
    }
}
