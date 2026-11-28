package com.example.engine

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.net.Uri
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import java.net.InetAddress
import java.net.URL
import java.security.MessageDigest
import java.util.concurrent.TimeUnit

enum class OfflineDownloadStatus {
    PENDING,
    DOWNLOADING,
    DONE,
    FAILED
}

data class OfflineFixItemStatus(
    val url: String,
    val label: String,
    val localPath: String? = null,
    val status: OfflineDownloadStatus = OfflineDownloadStatus.PENDING,
    val error: String? = null
)

data class OfflineFixProgress(
    val isRunning: Boolean = false,
    val total: Int = 0,
    val completed: Int = 0,
    val currentLabel: String = "",
    val items: List<OfflineFixItemStatus> = emptyList(),
    val errorMessage: String? = null,
    val successSummary: String? = null
)

/**
 * Downloads external CDN scripts, stylesheets, Google Fonts, and referenced font/image assets
 * into `<projectDir>/vendor/` and rewrites HTML/CSS links cleanly for full offline operation.
 */
class OfflineFixerManager(private val context: Context) {

    private val client = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(25, TimeUnit.SECONDS)
        .followRedirects(true)
        .build()

    // Mobile Chrome User-Agent ensures Google Fonts CSS returns modern .woff2 URLs
    private val browserUserAgent =
        "Mozilla/5.0 (Linux; Android 14; Pixel 8) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/126.0.0.0 Mobile Safari/537.36"

    private val _progress = MutableStateFlow(OfflineFixProgress())
    val progress: StateFlow<OfflineFixProgress> = _progress.asStateFlow()

    fun resetProgress() {
        _progress.value = OfflineFixProgress()
    }

    fun isOnline(): Boolean {
        return runCatching {
            val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
                ?: return false
            val network = cm.activeNetwork ?: return false
            val caps = cm.getNetworkCapabilities(network) ?: return false
            caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
        }.getOrDefault(false)
    }

    suspend fun downloadAndMakeOffline(
        projectDir: File,
        dependencies: List<ExternalCdnDependency>
    ): Result<String> = withContext(Dispatchers.IO) {
        if (dependencies.isEmpty()) {
            val msg = "No external CDN dependencies found."
            _progress.value = OfflineFixProgress(successSummary = msg)
            return@withContext Result.success(msg)
        }

        if (!isOnline()) {
            val msg = "No internet connection. Connect to Wi-Fi or mobile data to download CDN assets."
            _progress.value = OfflineFixProgress(errorMessage = msg)
            return@withContext Result.failure(IllegalStateException(msg))
        }

        val initialItems = dependencies.map { dep ->
            OfflineFixItemStatus(
                url = dep.url,
                label = "${dep.host}/${dep.url.substringAfterLast('/').substringBefore('?').ifBlank { "asset" }}",
                status = OfflineDownloadStatus.PENDING
            )
        }.toMutableList()

        _progress.value = OfflineFixProgress(
            isRunning = true,
            total = initialItems.size,
            completed = 0,
            currentLabel = "Preparing downloads...",
            items = initialItems.toList()
        )

        val downloadedVendorRelByUrl = LinkedHashMap<String, String>()
        var downloadedCount = 0
        var failedCount = 0

        for ((idx, dep) in dependencies.withIndex()) {
            initialItems[idx] = initialItems[idx].copy(status = OfflineDownloadStatus.DOWNLOADING)
            _progress.value = _progress.value.copy(
                currentLabel = initialItems[idx].label,
                items = initialItems.toList()
            )

            val downloadResult = runCatching {
                downloadDependencyAndNestedAssets(projectDir, dep.url, dep.kind)
            }

            downloadResult.onSuccess { vendorRel ->
                downloadedVendorRelByUrl[dep.url] = vendorRel
                downloadedCount++
                initialItems[idx] = initialItems[idx].copy(
                    status = OfflineDownloadStatus.DONE,
                    localPath = vendorRel
                )
            }.onFailure { err ->
                failedCount++
                initialItems[idx] = initialItems[idx].copy(
                    status = OfflineDownloadStatus.FAILED,
                    error = err.message ?: "Download failed"
                )
            }

            _progress.value = _progress.value.copy(
                completed = idx + 1,
                items = initialItems.toList()
            )
        }

        if (downloadedVendorRelByUrl.isNotEmpty()) {
            rewriteProjectReferences(projectDir, downloadedVendorRelByUrl)
        }

        val summary = if (failedCount == 0) {
            "Saved $downloadedCount dependencies into /vendor and updated project links."
        } else {
            "Saved $downloadedCount dependencies ($failedCount failed — see list for details)."
        }

        _progress.value = _progress.value.copy(
            isRunning = false,
            currentLabel = "",
            successSummary = summary,
            errorMessage = if (downloadedCount == 0) "All downloads failed." else null
        )

        if (downloadedCount > 0) Result.success(summary)
        else Result.failure(IllegalStateException("Could not download any external dependencies."))
    }

    private fun downloadDependencyAndNestedAssets(
        projectDir: File,
        rawUrl: String,
        kind: CdnAssetKind
    ): String {
        validatePublicHttpUrl(rawUrl)
        val (bytes, contentType) = fetchBytes(rawUrl)

        val isCss = kind == CdnAssetKind.STYLESHEET ||
            kind == CdnAssetKind.GOOGLE_FONTS ||
            (contentType?.contains("css", ignoreCase = true) == true) ||
            rawUrl.substringBefore('?').lowercase().endsWith(".css")

        val isJs = kind == CdnAssetKind.SCRIPT ||
            (contentType?.contains("javascript", ignoreCase = true) == true) ||
            rawUrl.substringBefore('?').lowercase().endsWith(".js")

        val subFolder = when {
            isCss -> "vendor/css"
            isJs -> "vendor/js"
            else -> "vendor/assets"
        }

        val ext = when {
            isCss -> "css"
            isJs -> "js"
            else -> guessExtension(rawUrl, contentType)
        }

        val safeName = buildSafeFileName(rawUrl, ext)
        val destRel = "$subFolder/$safeName"
        val destFile = resolveSafeVendorFile(projectDir, destRel)
        destFile.parentFile?.mkdirs()

        if (isCss) {
            val cssText = String(bytes, Charsets.UTF_8)
            val rewrittenCss = resolveAndDownloadCssAssets(projectDir, destRel, rawUrl, cssText)
            destFile.writeText(rewrittenCss, Charsets.UTF_8)
        } else {
            destFile.writeBytes(bytes)
        }
        return destRel
    }

    private fun resolveAndDownloadCssAssets(
        projectDir: File,
        cssVendorRel: String,
        baseCssUrl: String,
        cssText: String
    ): String {
        val urlRegex = Regex("""url\(\s*(['"]?)([^'")]+)\1\s*\)""", RegexOption.IGNORE_CASE)
        val cssDirRel = cssVendorRel.substringBeforeLast('/', "")

        return urlRegex.replace(cssText) { match ->
            val quote = match.groupValues[1]
            val ref = match.groupValues[2].trim()
            val lower = ref.lowercase()
            if (ref.isBlank() || lower.startsWith("data:") || lower.startsWith("blob:") || lower.startsWith("#")) {
                return@replace match.value
            }

            val resolvedUrl = runCatching {
                URL(URL(baseCssUrl), ref).toString()
            }.getOrNull() ?: return@replace match.value

            val downloadedRel = runCatching {
                validatePublicHttpUrl(resolvedUrl)
                val (assetBytes, contentType) = fetchBytes(resolvedUrl)
                val ext = guessExtension(resolvedUrl, contentType)
                val folder = if (ext in setOf("woff2", "woff", "ttf", "otf", "eot")) {
                    "vendor/fonts"
                } else {
                    "vendor/assets"
                }
                val assetName = buildSafeFileName(resolvedUrl, ext)
                val assetRel = "$folder/$assetName"
                val assetFile = resolveSafeVendorFile(projectDir, assetRel)
                assetFile.parentFile?.mkdirs()
                if (!assetFile.exists()) {
                    assetFile.writeBytes(assetBytes)
                }
                assetRel
            }.getOrNull() ?: return@replace match.value

            val relativeFromCss = computeRelativePath(cssDirRel, downloadedRel)
            "url($quote$relativeFromCss$quote)"
        }
    }

    private fun rewriteProjectReferences(
        projectDir: File,
        urlToVendorRel: Map<String, String>
    ) {
        val targetExts = setOf("html", "htm", "css")
        val sriAttrRegex = Regex("""\s+(?:integrity|crossorigin)\s*=\s*["'][^"']*["']""", RegexOption.IGNORE_CASE)

        projectDir.walkTopDown()
            .filter { it.isFile && it.extension.lowercase() in targetExts }
            .forEach { file ->
                val rel = file.relativeTo(projectDir).invariantSeparatorsPath
                if (rel.startsWith("vendor/")) return@forEach
                val fileDirRel = rel.substringBeforeLast('/', "")
                var content = file.readText(Charsets.UTF_8)
                var changed = false

                urlToVendorRel.forEach { (remoteUrl, vendorRel) ->
                    if (content.contains(remoteUrl)) {
                        val localRef = computeRelativePath(fileDirRel, vendorRel)
                        // Strip SRI integrity/crossorigin attributes on lines referencing this CDN URL
                        if (file.extension.lowercase() in setOf("html", "htm")) {
                            val lines = content.lines().map { line ->
                                if (line.contains(remoteUrl)) {
                                    sriAttrRegex.replace(line, "").replace(remoteUrl, localRef)
                                } else {
                                    line
                                }
                            }
                            content = lines.joinToString("\n")
                        } else {
                            content = content.replace(remoteUrl, localRef)
                        }
                        changed = true
                    }
                }

                if (changed) {
                    file.writeText(content, Charsets.UTF_8)
                }
            }
    }

    private fun fetchBytes(url: String): Pair<ByteArray, String?> {
        val request = Request.Builder()
            .url(url)
            .header("User-Agent", browserUserAgent)
            .build()
        client.newCall(request).execute().use { response ->
            if (!response.isSuccessful) {
                error("HTTP ${response.code}")
            }
            val body = response.body ?: error("Empty response body")
            val bytes = body.bytes()
            if (bytes.size > 25 * 1024 * 1024) {
                error("File exceeds 25 MB safety limit")
            }
            return bytes to response.header("Content-Type")
        }
    }

    private fun validatePublicHttpUrl(rawUrl: String) {
        val parsed = runCatching { Uri.parse(rawUrl) }.getOrNull() ?: error("Invalid URL")
        val scheme = parsed.scheme?.lowercase()
        if (scheme != "http" && scheme != "https") error("Unsupported URL scheme")
        val host = parsed.host?.lowercase() ?: error("Missing host")
        if (host == "localhost" || host == "127.0.0.1" || host == "::1" || host.endsWith(".local")) {
            error("Private hosts cannot be downloaded")
        }
        val addrs = runCatching { InetAddress.getAllByName(host) }.getOrDefault(emptyArray())
        if (addrs.any { it.isLoopbackAddress || it.isSiteLocalAddress || it.isLinkLocalAddress }) {
            error("Private network addresses are blocked")
        }
    }

    private fun resolveSafeVendorFile(projectDir: File, relPath: String): File {
        val target = File(projectDir, relPath)
        val canonRoot = projectDir.canonicalPath
        val canonTarget = target.canonicalPath
        if (!canonTarget.startsWith(canonRoot + File.separator)) {
            throw SecurityException("Invalid vendor path: $relPath")
        }
        return target
    }

    private fun buildSafeFileName(rawUrl: String, ext: String): String {
        val pathPart = rawUrl.substringBefore('?').substringBefore('#').substringAfterLast('/')
        val baseRaw = pathPart.substringBeforeLast('.').ifBlank {
            Uri.parse(rawUrl).host?.replace('.', '_') ?: "asset"
        }
        val cleanBase = baseRaw.replace(Regex("[^a-zA-Z0-9_-]"), "_").take(36).ifBlank { "asset" }
        val shortHash = MessageDigest.getInstance("SHA-256")
            .digest(rawUrl.toByteArray(Charsets.UTF_8))
            .take(4)
            .joinToString("") { "%02x".format(it) }
        return "${cleanBase}_$shortHash.$ext"
    }

    private fun guessExtension(url: String, contentType: String?): String {
        val fromUrl = url.substringBefore('?').substringBefore('#')
            .substringAfterLast('/').substringAfterLast('.', "").lowercase()
        if (fromUrl.length in 2..6 && fromUrl.all { it.isLetterOrDigit() }) {
            return fromUrl
        }
        val ct = contentType?.lowercase() ?: ""
        return when {
            "woff2" in ct -> "woff2"
            "woff" in ct -> "woff"
            "ttf" in ct -> "ttf"
            "otf" in ct -> "otf"
            "css" in ct -> "css"
            "javascript" in ct -> "js"
            "svg" in ct -> "svg"
            "png" in ct -> "png"
            "webp" in ct -> "webp"
            "jpeg" in ct || "jpg" in ct -> "jpg"
            else -> "bin"
        }
    }

    private fun computeRelativePath(fromDirRel: String, toFileRel: String): String {
        if (fromDirRel.isBlank()) return toFileRel
        val depth = fromDirRel.split('/').count { it.isNotBlank() }
        val up = "../".repeat(depth)
        return "$up$toFileRel"
    }
}
