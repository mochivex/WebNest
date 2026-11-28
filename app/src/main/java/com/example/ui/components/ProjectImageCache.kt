package com.example.ui.components

import android.graphics.BitmapFactory
import android.util.LruCache
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import com.example.data.WebProjectEntity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.util.concurrent.ConcurrentHashMap

/**
 * Downsampled off-main-thread image cache + project icon path resolver.
 * Eliminates main-thread File.exists() scans and full-resolution Bitmap decodes inside Lazy lists.
 */
object ProjectImageCache {

    private const val MAX_CACHE_KB = 16 * 1024 // 16 MB capped in-memory thumbnail cache
    private const val NEGATIVE_PATH_SENTINEL = ""

    private val bitmapCache = object : LruCache<String, ImageBitmap>(MAX_CACHE_KB) {
        override fun sizeOf(key: String, value: ImageBitmap): Int {
            val kb = (value.width * value.height * 4) / 1024
            return kb.coerceAtLeast(1)
        }
    }

    private val resolvedIconPathCache = ConcurrentHashMap<String, String>()

    private val iconCandidates = listOf(
        "apple-touch-icon.png",
        "apple-touch-icon-180x180.png",
        "favicon.png",
        "favicon.ico",
        "icon.png",
        "logo.png",
        "assets/favicon.png",
        "assets/icon.png",
        "images/favicon.png",
        "images/icon.png",
        "og-image.png",
        "og-image.jpg"
    )

    suspend fun resolveAndLoadProjectIcon(
        projectsRoot: File,
        project: WebProjectEntity,
        targetSizePx: Int
    ): ImageBitmap? {
        val cacheKey = "icon:${project.id}:${project.updatedAt}:${project.customIconPath.orEmpty()}:$targetSizePx"
        bitmapCache.get(cacheKey)?.let { return it }

        return withContext(Dispatchers.IO) {
            bitmapCache.get(cacheKey)?.let { return@withContext it }

            val pathCacheKey = "${project.id}:${project.updatedAt}:${project.customIconPath.orEmpty()}"
            val iconPath = resolvedIconPathCache[pathCacheKey] ?: run {
                val found = findIconPathOnDisk(projectsRoot, project)
                val stored = found ?: NEGATIVE_PATH_SENTINEL
                resolvedIconPathCache[pathCacheKey] = stored
                stored
            }
            if (iconPath.isEmpty()) return@withContext null

            val decoded = decodeSampledBitmap(File(iconPath), targetSizePx, targetSizePx)
            if (decoded != null) {
                bitmapCache.put(cacheKey, decoded)
            }
            decoded
        }
    }

    suspend fun loadProjectCover(
        projectId: String,
        coverImagePath: String?,
        updatedAt: Long,
        reqWidthPx: Int,
        reqHeightPx: Int
    ): ImageBitmap? {
        if (coverImagePath.isNullOrBlank()) return null
        val cacheKey = "cover:$projectId:$updatedAt:$coverImagePath:${reqWidthPx}x$reqHeightPx"
        bitmapCache.get(cacheKey)?.let { return it }

        return withContext(Dispatchers.IO) {
            bitmapCache.get(cacheKey)?.let { return@withContext it }
            val file = File(coverImagePath)
            if (!file.exists() || !file.isFile || file.length() <= 0L) return@withContext null
            val decoded = decodeSampledBitmap(file, reqWidthPx, reqHeightPx)
            if (decoded != null) {
                bitmapCache.put(cacheKey, decoded)
            }
            decoded
        }
    }

    fun invalidateProject(projectId: String) {
        resolvedIconPathCache.keys
            .filter { it.startsWith("$projectId:") }
            .forEach { resolvedIconPathCache.remove(it) }
        val keys = bitmapCache.snapshot().keys
        keys.filter { it.contains(":$projectId:") }.forEach { bitmapCache.remove(it) }
    }

    fun clear() {
        resolvedIconPathCache.clear()
        bitmapCache.evictAll()
    }

    private fun findIconPathOnDisk(projectsRoot: File, project: WebProjectEntity): String? {
        val custom = project.customIconPath?.takeIf { it.isNotBlank() }?.let { File(it) }
        if (custom != null && custom.exists() && custom.isFile && custom.length() > 0L) {
            return custom.absolutePath
        }
        val dir = File(projectsRoot, project.id)
        if (!dir.exists()) return null
        for (rel in iconCandidates) {
            val file = File(dir, rel)
            if (file.exists() && file.isFile && file.length() > 0L) {
                return file.absolutePath
            }
        }
        return null
    }

    private fun decodeSampledBitmap(file: File, reqWidth: Int, reqHeight: Int): ImageBitmap? {
        return runCatching {
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeFile(file.absolutePath, bounds)
            if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null

            val sampleSize = calculateInSampleSize(
                outWidth = bounds.outWidth,
                outHeight = bounds.outHeight,
                reqWidth = reqWidth.coerceAtLeast(32),
                reqHeight = reqHeight.coerceAtLeast(32)
            )
            val opts = BitmapFactory.Options().apply {
                inSampleSize = sampleSize
                inPreferredConfig = android.graphics.Bitmap.Config.ARGB_8888
            }
            BitmapFactory.decodeFile(file.absolutePath, opts)?.asImageBitmap()
        }.getOrNull()
    }

    private fun calculateInSampleSize(
        outWidth: Int,
        outHeight: Int,
        reqWidth: Int,
        reqHeight: Int
    ): Int {
        var inSampleSize = 1
        if (outHeight > reqHeight || outWidth > reqWidth) {
            val halfHeight = outHeight / 2
            val halfWidth = outWidth / 2
            while ((halfHeight / inSampleSize) >= reqHeight && (halfWidth / inSampleSize) >= reqWidth) {
                inSampleSize *= 2
            }
        }
        return inSampleSize.coerceAtLeast(1)
    }
}
