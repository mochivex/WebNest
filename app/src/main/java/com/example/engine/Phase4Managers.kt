package com.example.engine

import android.content.ContentValues
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.os.Handler
import android.os.Looper
import android.provider.MediaStore
import android.webkit.WebView
import androidx.core.content.FileProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONArray
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream
import java.net.InetAddress
import java.util.concurrent.TimeUnit
import kotlin.math.min
import kotlin.math.roundToInt

data class GitHubRepoRef(
    val owner: String,
    val repo: String,
    val branchHint: String? = null
)

data class RemoteDownloadedPayload(
    val tempFile: File,
    val isZip: Boolean,
    val suggestedName: String,
    val sourceLabel: String
)

data class ProjectImageAsset(
    val relativePath: String,
    val file: File,
    val sizeBytes: Long,
    val width: Int,
    val height: Int,
    val extension: String
)

data class ImageOptimizeResult(
    val relativePath: String,
    val newRelativePath: String,
    val beforeBytes: Long,
    val afterBytes: Long,
    val savedBytes: Long,
    val convertedToWebP: Boolean,
    val skippedReason: String? = null
)

/**
 * Downloads GitHub public repo branches & direct ZIP/HTML URLs into safe cache temp files.
 */
class RemoteImportManager(private val context: Context) {

    private val client = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(35, TimeUnit.SECONDS)
        .followRedirects(true)
        .build()

    fun parseGitHubUrl(rawUrl: String): GitHubRepoRef? {
        val trimmed = rawUrl.trim()
        if (trimmed.isBlank()) return null
        val normalized = if (trimmed.startsWith("http://") || trimmed.startsWith("https://")) {
            trimmed
        } else {
            "https://$trimmed"
        }
        val uri = runCatching { Uri.parse(normalized) }.getOrNull() ?: return null
        val host = uri.host?.lowercase() ?: return null
        if (host != "github.com" && host != "www.github.com") return null

        val segments = uri.pathSegments.filter { it.isNotBlank() }
        if (segments.size < 2) return null
        val owner = segments[0]
        val repo = segments[1].removeSuffix(".git")
        if (owner.isBlank() || repo.isBlank()) return null

        val branchHint = if (segments.size >= 4 && segments[2] == "tree") {
            segments.drop(3).joinToString("/")
        } else {
            null
        }
        return GitHubRepoRef(owner = owner, repo = repo, branchHint = branchHint)
    }

    suspend fun fetchGitHubBranches(repo: GitHubRepoRef): Result<List<String>> = withContext(Dispatchers.IO) {
        runCatching {
            val branches = linkedSetOf<String>()
            repo.branchHint?.takeIf { it.isNotBlank() }?.let { branches.add(it) }

            val apiReq = Request.Builder()
                .url("https://api.github.com/repos/${repo.owner}/${repo.repo}/branches?per_page=30")
                .header("Accept", "application/vnd.github+json")
                .header("User-Agent", "WebNest-Android")
                .build()

            runCatching {
                client.newCall(apiReq).execute().use { resp ->
                    if (resp.isSuccessful) {
                        val bodyStr = resp.body?.string().orEmpty()
                        val arr = JSONArray(bodyStr)
                        for (i in 0 until arr.length()) {
                            val name = arr.getJSONObject(i).optString("name", "")
                            if (name.isNotBlank()) branches.add(name)
                        }
                    }
                }
            }

            if (branches.isEmpty()) {
                // Probe repo metadata for default_branch
                val repoReq = Request.Builder()
                    .url("https://api.github.com/repos/${repo.owner}/${repo.repo}")
                    .header("Accept", "application/vnd.github+json")
                    .header("User-Agent", "WebNest-Android")
                    .build()
                runCatching {
                    client.newCall(repoReq).execute().use { resp ->
                        if (resp.isSuccessful) {
                            val obj = JSONObject(resp.body?.string().orEmpty())
                            val def = obj.optString("default_branch", "")
                            if (def.isNotBlank()) branches.add(def)
                        }
                    }
                }
            }

            if (branches.isEmpty()) {
                branches.add("main")
                branches.add("master")
            }
            branches.toList()
        }
    }

    suspend fun downloadGitHubBranchZip(
        repo: GitHubRepoRef,
        branch: String,
        onProgress: (Float, String) -> Unit
    ): Result<RemoteDownloadedPayload> = withContext(Dispatchers.IO) {
        val cleanBranch = branch.trim().ifBlank { "main" }
        val encodedBranch = Uri.encode(cleanBranch, "/")
        val url = "https://codeload.github.com/${repo.owner}/${repo.repo}/zip/refs/heads/$encodedBranch"
        downloadDirectUrlInternal(
            rawUrl = url,
            forcedName = repo.repo,
            sourceLabel = "GitHub ${repo.owner}/${repo.repo}@$cleanBranch",
            forceZipHint = true,
            onProgress = onProgress
        )
    }

    suspend fun downloadDirectUrl(
        rawUrl: String,
        onProgress: (Float, String) -> Unit
    ): Result<RemoteDownloadedPayload> = withContext(Dispatchers.IO) {
        val normalized = rawUrl.trim().let {
            if (it.startsWith("http://") || it.startsWith("https://")) it else "https://$it"
        }
        downloadDirectUrlInternal(
            rawUrl = normalized,
            forcedName = null,
            sourceLabel = normalized,
            forceZipHint = false,
            onProgress = onProgress
        )
    }

    private fun downloadDirectUrlInternal(
        rawUrl: String,
        forcedName: String?,
        sourceLabel: String,
        forceZipHint: Boolean,
        onProgress: (Float, String) -> Unit
    ): Result<RemoteDownloadedPayload> = runCatching {
        validatePublicHttpUrl(rawUrl)
        onProgress(0.08f, "Connecting...")

        val req = Request.Builder()
            .url(rawUrl)
            .header("User-Agent", "WebNest-Android")
            .build()

        val tempFile = File(context.cacheDir, "remote_${System.currentTimeMillis()}.download")
        var contentType = ""
        var totalRead = 0L
        val maxBytes = 120L * 1024L * 1024L

        client.newCall(req).execute().use { resp ->
            if (!resp.isSuccessful) {
                error("Download failed (HTTP ${resp.code})")
            }
            contentType = resp.header("Content-Type")?.lowercase().orEmpty()
            val body = resp.body ?: error("Empty response body")
            val contentLength = body.contentLength()
            if (contentLength > maxBytes) {
                error("Remote file exceeds 120 MB limit")
            }

            body.byteStream().use { input ->
                FileOutputStream(tempFile).use { fos ->
                    val buffer = ByteArray(16 * 1024)
                    var read: Int
                    while (input.read(buffer).also { read = it } != -1) {
                        totalRead += read
                        if (totalRead > maxBytes) {
                            tempFile.delete()
                            error("Remote file exceeds 120 MB safety limit")
                        }
                        fos.write(buffer, 0, read)
                        if (contentLength > 0) {
                            val ratio = (totalRead.toFloat() / contentLength.toFloat()).coerceIn(0.1f, 0.9f)
                            onProgress(ratio, "Downloaded ${totalRead / 1024} KB")
                        } else {
                            onProgress(0.45f, "Downloaded ${totalRead / 1024} KB")
                        }
                    }
                }
            }
        }

        if (totalRead == 0L || !tempFile.exists()) {
            tempFile.delete()
            error("Downloaded file is empty")
        }

        val magic = ByteArray(4)
        tempFile.inputStream().use { it.read(magic) }
        val isZipMagic = magic[0] == 0x50.toByte() && magic[1] == 0x4B.toByte()
        val pathLast = rawUrl.substringBefore('?').substringBefore('#').substringAfterLast('/')
        val isZip = forceZipHint || isZipMagic ||
            "zip" in contentType ||
            pathLast.endsWith(".zip", ignoreCase = true)

        val inferredName = forcedName?.takeIf { it.isNotBlank() }
            ?: pathLast
                .removeSuffix(".zip")
                .removeSuffix(".html")
                .removeSuffix(".htm")
                .takeIf { it.isNotBlank() && it.length <= 48 }
            ?: Uri.parse(rawUrl).host?.removePrefix("www.")
            ?: "Remote Project"

        RemoteDownloadedPayload(
            tempFile = tempFile,
            isZip = isZip,
            suggestedName = inferredName,
            sourceLabel = sourceLabel
        )
    }

    private fun validatePublicHttpUrl(rawUrl: String) {
        val parsed = runCatching { Uri.parse(rawUrl) }.getOrNull() ?: error("Invalid URL")
        val scheme = parsed.scheme?.lowercase()
        if (scheme != "http" && scheme != "https") error("Only HTTP and HTTPS links are supported")
        val host = parsed.host?.lowercase() ?: error("Missing host name")
        if (host == "localhost" || host == "127.0.0.1" || host == "::1" || host.endsWith(".local")) {
            error("Localhost or private LAN URLs are blocked")
        }
        val addrs = runCatching { InetAddress.getAllByName(host) }.getOrDefault(emptyArray())
        if (addrs.any { it.isLoopbackAddress || it.isSiteLocalAddress || it.isLinkLocalAddress }) {
            error("Private network addresses are blocked")
        }
    }
}

/**
 * Scans large project images and compresses/converts them to WebP with before/after tracking & link updates.
 */
object ImageOptimizerManager {

    private val supportedExts = setOf("png", "jpg", "jpeg", "webp", "bmp")
    private val refTargetExts = setOf("html", "htm", "css", "js", "mjs")

    fun scanProjectImages(projectDir: File): List<ProjectImageAsset> {
        if (!projectDir.exists()) return emptyList()
        return projectDir.walkTopDown()
            .filter { file ->
                file.isFile &&
                    !file.relativeTo(projectDir).invariantSeparatorsPath.startsWith(".webnest") &&
                    file.extension.lowercase() in supportedExts
            }
            .map { file ->
                val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                BitmapFactory.decodeFile(file.absolutePath, bounds)
                ProjectImageAsset(
                    relativePath = file.relativeTo(projectDir).invariantSeparatorsPath,
                    file = file,
                    sizeBytes = file.length(),
                    width = bounds.outWidth.coerceAtLeast(0),
                    height = bounds.outHeight.coerceAtLeast(0),
                    extension = file.extension.lowercase()
                )
            }
            .sortedByDescending { it.sizeBytes }
            .toList()
    }

    suspend fun optimizeImageToWebP(
        projectDir: File,
        relativePath: String,
        quality: Int = 82,
        maxDimension: Int = 1920
    ): Result<ImageOptimizeResult> = withContext(Dispatchers.IO) {
        runCatching {
            val sourceFile = File(projectDir, relativePath)
            if (!sourceFile.canonicalPath.startsWith(projectDir.canonicalPath) || !sourceFile.exists()) {
                error("Image not found: $relativePath")
            }
            val beforeBytes = sourceFile.length()

            val boundsOpts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeFile(sourceFile.absolutePath, boundsOpts)
            if (boundsOpts.outWidth <= 0 || boundsOpts.outHeight <= 0) {
                error("Unable to decode image dimensions")
            }

            var sampleSize = 1
            while ((boundsOpts.outWidth / sampleSize) > maxDimension * 2 ||
                (boundsOpts.outHeight / sampleSize) > maxDimension * 2
            ) {
                sampleSize *= 2
            }

            val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sampleSize }
            val decoded = BitmapFactory.decodeFile(sourceFile.absolutePath, decodeOpts)
                ?: error("Could not decode image")

            val scaledBitmap = if (decoded.width > maxDimension || decoded.height > maxDimension) {
                val scale = min(
                    maxDimension.toFloat() / decoded.width.toFloat(),
                    maxDimension.toFloat() / decoded.height.toFloat()
                )
                val targetW = (decoded.width * scale).roundToInt().coerceAtLeast(1)
                val targetH = (decoded.height * scale).roundToInt().coerceAtLeast(1)
                Bitmap.createScaledBitmap(decoded, targetW, targetH, true).also {
                    if (it !== decoded) decoded.recycle()
                }
            } else {
                decoded
            }

            val format = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                Bitmap.CompressFormat.WEBP_LOSSY
            } else {
                @Suppress("DEPRECATION")
                Bitmap.CompressFormat.WEBP
            }

            val baos = ByteArrayOutputStream()
            scaledBitmap.compress(format, quality.coerceIn(25, 95), baos)
            scaledBitmap.recycle()
            val encodedBytes = baos.toByteArray()

            if (encodedBytes.size >= beforeBytes && sourceFile.extension.equals("webp", ignoreCase = true)) {
                return@runCatching ImageOptimizeResult(
                    relativePath = relativePath,
                    newRelativePath = relativePath,
                    beforeBytes = beforeBytes,
                    afterBytes = beforeBytes,
                    savedBytes = 0L,
                    convertedToWebP = false,
                    skippedReason = "Already smaller than re-encoded WebP"
                )
            }

            // Pick target relative path
            val dotIdx = relativePath.lastIndexOf('.')
            val baseRel = if (dotIdx > 0) relativePath.substring(0, dotIdx) else relativePath
            var newRelPath = "$baseRel.webp"
            val destFile = File(projectDir, newRelPath)
            if (destFile.exists() && destFile.canonicalPath != sourceFile.canonicalPath) {
                // Keep unique filename if another file already uses the .webp name
                newRelPath = "${baseRel}_opt.webp"
            }

            val finalFile = File(projectDir, newRelPath)
            finalFile.parentFile?.mkdirs()
            finalFile.writeBytes(encodedBytes)

            val extChanged = finalFile.canonicalPath != sourceFile.canonicalPath
            if (extChanged) {
                sourceFile.delete()
                rewriteImageReferences(projectDir, relativePath, newRelPath)
            }

            val afterBytes = finalFile.length()
            ImageOptimizeResult(
                relativePath = relativePath,
                newRelativePath = newRelPath,
                beforeBytes = beforeBytes,
                afterBytes = afterBytes,
                savedBytes = (beforeBytes - afterBytes),
                convertedToWebP = extChanged || sourceFile.extension.equals("webp", true)
            )
        }
    }

    private fun rewriteImageReferences(projectDir: File, oldRelPath: String, newRelPath: String) {
        val oldFileName = oldRelPath.substringAfterLast('/')
        val newFileName = newRelPath.substringAfterLast('/')
        projectDir.walkTopDown()
            .filter { it.isFile && it.extension.lowercase() in refTargetExts }
            .forEach { file ->
                runCatching {
                    val original = file.readText(Charsets.UTF_8)
                    var updated = original
                    if (updated.contains(oldRelPath)) {
                        updated = updated.replace(oldRelPath, newRelPath)
                    } else if (oldFileName.isNotBlank() && updated.contains(oldFileName)) {
                        updated = updated.replace(oldFileName, newFileName)
                    }
                    if (updated != original) {
                        file.writeText(updated, Charsets.UTF_8)
                    }
                }
            }
    }
}

/**
 * Captures current WebView viewport or full scrolled page into a Bitmap, and saves/shares cleanly.
 */
object ScreenshotCaptureHelper {

    fun captureWebViewBitmap(
        webView: WebView,
        fullPage: Boolean,
        onCaptured: (Bitmap?) -> Unit
    ) {
        val viewW = webView.width
        val viewH = webView.height
        if (viewW <= 0 || viewH <= 0) {
            onCaptured(null)
            return
        }

        if (!fullPage) {
            val bmp = runCatching {
                Bitmap.createBitmap(viewW, viewH, Bitmap.Config.ARGB_8888).also { bitmap ->
                    val canvas = Canvas(bitmap)
                    webView.draw(canvas)
                }
            }.getOrNull()
            onCaptured(bmp)
            return
        }

        // Query true CSS scroll height and scale cleanly for full-page stitching
        webView.evaluateJavascript(
            "(function(){var d=document.documentElement,b=document.body;return Math.max(d?d.scrollHeight:0,b?b.scrollHeight:0)||0;})()"
        ) { raw ->
            val cssHeight = raw?.trim()?.trim('"')?.toFloatOrNull() ?: 0f
            @Suppress("DEPRECATION")
            val scale = webView.scale.coerceAtLeast(webView.resources.displayMetrics.density)
            val estimatedPx = (cssHeight * scale).roundToInt()
            val totalHeight = estimatedPx.coerceIn(viewH, min(6000, viewH * 8))

            if (totalHeight <= viewH + 24) {
                val single = runCatching {
                    Bitmap.createBitmap(viewW, viewH, Bitmap.Config.ARGB_8888).also { bitmap ->
                        webView.draw(Canvas(bitmap))
                    }
                }.getOrNull()
                onCaptured(single)
                return@evaluateJavascript
            }

            val fullBitmap = runCatching {
                Bitmap.createBitmap(viewW, totalHeight, Bitmap.Config.ARGB_8888)
            }.getOrNull()
            if (fullBitmap == null) {
                onCaptured(null)
                return@evaluateJavascript
            }

            val origX = webView.scrollX
            val origY = webView.scrollY
            val canvas = Canvas(fullBitmap)
            val handler = Handler(Looper.getMainLooper())

            val offsets = mutableListOf<Int>()
            var pos = 0
            while (pos < totalHeight) {
                offsets.add(minOf(pos, totalHeight - viewH))
                pos += viewH
            }
            val distinctOffsets = offsets.distinct()

            fun stepDraw(idx: Int) {
                if (idx >= distinctOffsets.size) {
                    webView.scrollTo(origX, origY)
                    onCaptured(fullBitmap)
                    return
                }
                val targetY = distinctOffsets[idx]
                webView.scrollTo(0, targetY)
                handler.postDelayed({
                    val strip = runCatching {
                        Bitmap.createBitmap(viewW, viewH, Bitmap.Config.ARGB_8888).also {
                            webView.draw(Canvas(it))
                        }
                    }.getOrNull()
                    if (strip != null) {
                        canvas.drawBitmap(strip, 0f, targetY.toFloat(), null)
                        strip.recycle()
                    }
                    stepDraw(idx + 1)
                }, 45L)
            }
            stepDraw(0)
        }
    }

    suspend fun saveBitmapToGallery(
        context: Context,
        bitmap: Bitmap,
        projectName: String
    ): Result<Uri> = withContext(Dispatchers.IO) {
        runCatching {
            val safeName = projectName.replace(Regex("[^a-zA-Z0-9_-]"), "_").take(24).ifBlank { "webnest" }
            val filename = "${safeName}_${System.currentTimeMillis()}.png"

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                val values = ContentValues().apply {
                    put(MediaStore.Images.Media.DISPLAY_NAME, filename)
                    put(MediaStore.Images.Media.MIME_TYPE, "image/png")
                    put(MediaStore.Images.Media.RELATIVE_PATH, Environment.DIRECTORY_PICTURES + "/WebNest")
                    put(MediaStore.Images.Media.IS_PENDING, 1)
                }
                val uri = context.contentResolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values)
                    ?: error("Could not create MediaStore entry")
                context.contentResolver.openOutputStream(uri)?.use { out ->
                    bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
                } ?: error("Could not write screenshot")
                values.clear()
                values.put(MediaStore.Images.Media.IS_PENDING, 0)
                context.contentResolver.update(uri, values, null, null)
                uri
            } else {
                // Zero-permission fallback: save into app external pictures or shareable cache without broad storage permissions
                val picturesDir = context.getExternalFilesDir(Environment.DIRECTORY_PICTURES)
                    ?: File(context.filesDir, "screenshots")
                val dest = File(picturesDir, "WebNest").apply { mkdirs() }
                val file = File(dest, filename)
                FileOutputStream(file).use { out ->
                    bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
                }
                Uri.fromFile(file)
            }
        }
    }

    suspend fun createShareablePngUri(
        context: Context,
        bitmap: Bitmap,
        projectName: String
    ): Result<Uri> = withContext(Dispatchers.IO) {
        runCatching {
            val safeName = projectName.replace(Regex("[^a-zA-Z0-9_-]"), "_").take(24).ifBlank { "webnest" }
            val cacheFolder = File(context.cacheDir, "screenshots").apply { mkdirs() }
            val file = File(cacheFolder, "${safeName}_${System.currentTimeMillis()}.png")
            FileOutputStream(file).use { out ->
                bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
            }
            FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        }
    }

    suspend fun saveBitmapAsCoverFile(
        context: Context,
        projectId: String,
        bitmap: Bitmap
    ): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            val mediaDir = File(context.filesDir, "project_media").apply { mkdirs() }
            val dest = File(mediaDir, "cover_${projectId.take(6)}_${System.currentTimeMillis()}.jpg")
            FileOutputStream(dest).use { out ->
                bitmap.compress(Bitmap.CompressFormat.JPEG, 90, out)
            }
            dest.absolutePath
        }
    }
}
