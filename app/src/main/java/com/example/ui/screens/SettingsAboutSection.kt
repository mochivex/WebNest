package com.example.ui.screens

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.BugReport
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Gavel
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.NewReleases
import androidx.compose.material.icons.filled.PrivacyTip
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.StarOutline
import androidx.compose.material.icons.filled.Upload
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.BuildConfig
import com.example.R
import com.example.data.WebNestPreferences
import com.example.ui.components.ClayCapsuleButton
import com.example.ui.components.ClayCard
import com.example.ui.components.ClayGroupContainer
import com.example.ui.components.ClayIconBadge
import com.example.ui.components.clayPress
import com.example.ui.components.formatBytes
import com.example.ui.components.rememberClayPalette
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.viewmodel.WebNestViewModel

private const val GITHUB_PROFILE_URL = "https://github.com/mochivex"
private const val GITHUB_REPO_URL = "https://github.com/mochivex/WebNest"
private const val GITHUB_ISSUES_URL = "https://github.com/mochivex/WebNest/issues"
private const val GITHUB_RELEASES_URL = "https://github.com/mochivex/WebNest/releases"

enum class WebNestLegalDoc(
    val title: String,
    val subtitle: String,
    val icon: ImageVector
) {
    PRIVACY_POLICY(
        title = "Privacy Policy",
        subtitle = "Offline storage, permissions & zero tracking",
        icon = Icons.Filled.PrivacyTip
    ),
    TERMS_OF_USE(
        title = "Terms of Use",
        subtitle = "Local authoring, hosting & backup responsibility",
        icon = Icons.Filled.Gavel
    ),
    DISCLAIMER(
        title = "Disclaimer",
        subtitle = "Local runtime scope & user-supplied content",
        icon = Icons.Filled.VerifiedUser
    ),
    OPEN_SOURCE_LICENSES(
        title = "Open-Source Licenses",
        subtitle = "Third-party libraries included in WebNest",
        icon = Icons.Filled.Code
    ),
    APP_LICENSE_MIT(
        title = "App License (MIT)",
        subtitle = "Copyright (c) 2026 mochivex",
        icon = Icons.Filled.Description
    )
}

private data class OssLicenseNotice(
    val library: String,
    val artifact: String,
    val license: String,
    val summary: String
)

private val ACTIVE_OSS_NOTICES = listOf(
    OssLicenseNotice(
        library = "AndroidX & Jetpack Compose",
        artifact = "androidx.* (Core, Activity, Lifecycle, Compose, Room, DataStore, Biometric, ProfileInstaller)",
        license = "Apache License 2.0",
        summary = "UI toolkit, local Room/DataStore persistence, lifecycle integration, biometric prompt & startup profiles."
    ),
    OssLicenseNotice(
        library = "Kotlin & KotlinX Coroutines",
        artifact = "org.jetbrains.kotlin / kotlinx-coroutines",
        license = "Apache License 2.0",
        summary = "Kotlin language runtime and structured asynchronous concurrency."
    ),
    OssLicenseNotice(
        library = "Sora Code Editor & Language TextMate",
        artifact = "io.github.rosemoe:editor, language-textmate",
        license = "LGPL-3.0",
        summary = "Code editor widget with TextMate grammar syntax highlighting and cursor/search engine."
    ),
    OssLicenseNotice(
        library = "Coil Compose",
        artifact = "io.coil-kt:coil-compose",
        license = "Apache License 2.0",
        summary = "Asynchronous image decoding and caching for icons, banners & backgrounds."
    ),
    OssLicenseNotice(
        library = "OkHttp",
        artifact = "com.squareup.okhttp3:okhttp",
        license = "Apache License 2.0",
        summary = "HTTP client used for optional user-initiated GitHub/ZIP imports."
    ),
    OssLicenseNotice(
        library = "JSch (mwiede fork)",
        artifact = "com.github.mwiede:jsch",
        license = "BSD-3-Clause",
        summary = "Pure-Java SSH2 client powering user-initiated Share Online SSH reverse tunnels."
    ),
    OssLicenseNotice(
        library = "Android Core Library Desugaring",
        artifact = "com.android.tools:desugar_jdk_libs",
        license = "GPL-2.0 with Classpath Exception",
        summary = "Backports standard Java time and utility APIs cleanly to Android 7.0+."
    )
)

@OptIn(ExperimentalLayoutApi::class)
fun LazyListScope.aboutSettingsItems(
    context: Context,
    viewModel: WebNestViewModel,
    preferences: WebNestPreferences,
    projectCount: Int,
    totalFilesCount: Int,
    totalStorageBytes: Long,
    onOpenLegalDoc: (WebNestLegalDoc) -> Unit,
    onExportAllSettingsJson: () -> Unit,
    onOpenImportAllSettingsDialog: () -> Unit
) {
    // 1. App Header Card (using existing logo without regeneration)
    item(key = "about_header_card") {
        val clay = rememberClayPalette()
        val appName = stringResource(R.string.app_name)
        val tagline = stringResource(R.string.tagline)
        ClayCard(
            containerColor = clay.periwinkle,
            cornerRadius = 28.dp,
            elevation = 5.dp,
            contentPadding = PaddingValues(18.dp),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("about_header_card")
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(68.dp)
                        .clip(RoundedCornerShape(20.dp))
                        .background(Color(0xFF0B1021))
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.img_launcher_icon_1795518301570),
                        contentDescription = "$appName logo",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.matchParentSize()
                    )
                }

                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = appName,
                        style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.Bold,
                        color = clay.textPrimary
                    )
                    Text(
                        text = tagline,
                        style = MaterialTheme.typography.bodySmall,
                        color = clay.textSecondary
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Box(
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(clay.surface.copy(alpha = 0.85f))
                            .padding(horizontal = 10.dp, vertical = 4.dp)
                    ) {
                        Text(
                            text = "v${BuildConfig.VERSION_NAME} • Build ${BuildConfig.VERSION_CODE}",
                            fontFamily = JetBrainsMonoFamily,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }
        }
    }

    // 2. Developer Card (mochivex + single-resource bio)
    item(key = "about_developer_card") {
        val clay = rememberClayPalette()
        val developerBio = stringResource(R.string.developer_bio)
        ClayGroupContainer {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                ClayIconBadge(
                    icon = Icons.Filled.Code,
                    containerColor = clay.mint,
                    size = 44.dp,
                    iconSize = 21.dp,
                    cornerRadius = 15.dp,
                    flatTonal = true
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Designed & Developed by mochivex",
                        style = MaterialTheme.typography.titleMedium,
                        color = clay.textPrimary
                    )
                    Text(
                        text = "github.com/mochivex",
                        fontFamily = JetBrainsMonoFamily,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }
            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = developerBio,
                style = MaterialTheme.typography.bodyMedium,
                color = clay.textSecondary
            )
            Spacer(modifier = Modifier.height(12.dp))
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                ClayCapsuleButton(
                    onClick = { openExternalUrl(context, viewModel, GITHUB_PROFILE_URL) },
                    containerColor = clay.surface,
                    contentColor = clay.textPrimary,
                    elevation = 2.dp,
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp)
                ) {
                    Icon(Icons.AutoMirrored.Filled.OpenInNew, contentDescription = null, modifier = Modifier.size(15.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("GitHub Profile", style = MaterialTheme.typography.labelMedium)
                }
                ClayCapsuleButton(
                    onClick = { openExternalUrl(context, viewModel, GITHUB_REPO_URL) },
                    containerColor = clay.periwinkle,
                    contentColor = clay.textPrimary,
                    elevation = 2.dp,
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp)
                ) {
                    Icon(Icons.Filled.StarOutline, contentDescription = null, modifier = Modifier.size(15.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("View Repository", style = MaterialTheme.typography.labelMedium)
                }
            }
        }
    }

    // 3. Links & Community
    item(key = "about_links_card") {
        val clay = rememberClayPalette()
        ClayGroupContainer(contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp)) {
            Text(
                text = "Links & Community",
                style = MaterialTheme.typography.titleMedium,
                color = clay.textPrimary
            )
            Spacer(modifier = Modifier.height(6.dp))
            AboutLinkRow(
                title = "Source Code on GitHub",
                subtitle = GITHUB_REPO_URL,
                icon = Icons.Filled.Code,
                badgeColor = clay.periwinkle,
                onClick = { openExternalUrl(context, viewModel, GITHUB_REPO_URL) }
            )
            HorizontalDivider(color = clay.divider)
            AboutLinkRow(
                title = "Report an Issue",
                subtitle = "Bug reports & feature requests",
                icon = Icons.Filled.BugReport,
                badgeColor = clay.peach,
                onClick = { openExternalUrl(context, viewModel, GITHUB_ISSUES_URL) }
            )
            HorizontalDivider(color = clay.divider)
            AboutLinkRow(
                title = "Releases & Changelog",
                subtitle = "Download signed APK releases",
                icon = Icons.Filled.NewReleases,
                badgeColor = clay.mint,
                onClick = { openExternalUrl(context, viewModel, GITHUB_RELEASES_URL) }
            )
            HorizontalDivider(color = clay.divider)
            AboutLinkRow(
                title = "Star on GitHub",
                subtitle = "Support WebNest on GitHub",
                icon = Icons.Filled.StarOutline,
                badgeColor = clay.sand,
                onClick = { openExternalUrl(context, viewModel, GITHUB_REPO_URL) }
            )
            /*
             * Future Links Slot (intentionally hidden until live):
             * Add Website, Documentation, Discord, or Play Store rows using AboutLinkRow(...) here.
             */
        }
    }

    // 4. What's New Card (for current release version)
    item(key = "about_whats_new_card") {
        val clay = rememberClayPalette()
        val notes = remember {
            listOf(
                "Standalone offline HTML/CSS/JS ZIP importer & launcher with isolated per-app local origins",
                "Sora code editor with syntax highlighting, symbol bar, Emmet expansion & live HTML/CSS/JS Playground",
                "Local HTTP/1.1 Foreground Server with LAN access, Wi-Fi PIN lock & remote console",
                "Deep Soft Clay 3D customization presets, wallpapers, density & portable JSON export",
                "Biometric / PIN / Password workspace lock & portable ZIP backup/restore"
            )
        }
        ClayGroupContainer {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                ClayIconBadge(
                    icon = Icons.Filled.NewReleases,
                    containerColor = clay.lilac,
                    size = 38.dp,
                    iconSize = 19.dp,
                    cornerRadius = 13.dp,
                    flatTonal = true
                )
                Column {
                    Text(
                        text = "What's New in ${BuildConfig.VERSION_NAME}",
                        style = MaterialTheme.typography.titleMedium,
                        color = clay.textPrimary
                    )
                    Text(
                        text = "Initial stable release • Build ${BuildConfig.VERSION_CODE}",
                        style = MaterialTheme.typography.bodySmall,
                        color = clay.textSecondary
                    )
                }
            }
            Spacer(modifier = Modifier.height(10.dp))
            notes.forEachIndexed { idx, line ->
                Row(
                    modifier = Modifier.padding(vertical = 3.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "•",
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = line,
                        style = MaterialTheme.typography.bodySmall,
                        color = clay.textSecondary
                    )
                }
            }
        }
    }

    // 5. Legal & Licenses Card (opens dedicated readable sub-screens)
    item(key = "about_legal_card") {
        val clay = rememberClayPalette()
        ClayGroupContainer(contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp)) {
            Text(
                text = "Legal & Licenses",
                style = MaterialTheme.typography.titleMedium,
                color = clay.textPrimary
            )
            Spacer(modifier = Modifier.height(6.dp))
            WebNestLegalDoc.entries.forEachIndexed { idx, doc ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clayPress(
                            clipShape = RoundedCornerShape(16.dp),
                            onClick = { onOpenLegalDoc(doc) }
                        )
                        .padding(vertical = 10.dp)
                        .testTag("about_legal_${doc.name.lowercase()}"),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    ClayIconBadge(
                        icon = doc.icon,
                        containerColor = when (doc) {
                            WebNestLegalDoc.PRIVACY_POLICY -> clay.mint
                            WebNestLegalDoc.TERMS_OF_USE -> clay.periwinkle
                            WebNestLegalDoc.DISCLAIMER -> clay.peach
                            WebNestLegalDoc.OPEN_SOURCE_LICENSES -> clay.sky
                            WebNestLegalDoc.APP_LICENSE_MIT -> clay.lilac
                        },
                        size = 38.dp,
                        iconSize = 18.dp,
                        cornerRadius = 12.dp,
                        flatTonal = true
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = doc.title,
                            style = MaterialTheme.typography.titleSmall,
                            color = clay.textPrimary
                        )
                        Text(
                            text = doc.subtitle,
                            style = MaterialTheme.typography.bodySmall,
                            color = clay.textSecondary
                        )
                    }
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                        contentDescription = null,
                        tint = clay.textSecondary
                    )
                }
                if (idx < WebNestLegalDoc.entries.lastIndex) {
                    HorizontalDivider(color = clay.divider)
                }
            }
        }
    }

    // 6. Device, Storage & Diagnostics Card (with Copy debug info & Share app)
    item(key = "about_diagnostics_card") {
        val clay = rememberClayPalette()
        val storageLabel = formatBytes(totalStorageBytes, preferences.storageUnitMode)
        val androidLabel = "Android ${Build.VERSION.RELEASE} (API ${Build.VERSION.SDK_INT})"
        val deviceLabel = remember {
            val man = Build.MANUFACTURER.replaceFirstChar { it.uppercase() }
            if (Build.MODEL.startsWith(man, ignoreCase = true)) Build.MODEL else "$man ${Build.MODEL}"
        }
        val debugSummary = remember(
            projectCount,
            totalFilesCount,
            storageLabel,
            preferences.performanceMode,
            preferences.themeMode
        ) {
            buildString {
                appendLine("WebNest Debug Info")
                appendLine("App Version: ${BuildConfig.VERSION_NAME} (Build ${BuildConfig.VERSION_CODE})")
                appendLine("Package: ${BuildConfig.APPLICATION_ID}")
                appendLine("Android: $androidLabel")
                appendLine("Device: $deviceLabel")
                appendLine("Projects: $projectCount ($totalFilesCount files)")
                appendLine("Workspace Storage: $storageLabel")
                appendLine("Theme Mode: ${preferences.themeMode.name} | Perf Mode: ${preferences.performanceMode.name}")
                append("Strict Offline Sandbox: ${preferences.strictOfflineSandbox}")
            }
        }

        ClayGroupContainer {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                ClayIconBadge(
                    icon = Icons.Filled.Info,
                    containerColor = clay.sky,
                    size = 38.dp,
                    iconSize = 19.dp,
                    cornerRadius = 13.dp,
                    flatTonal = true
                )
                Column {
                    Text(
                        text = "Device & Diagnostics",
                        style = MaterialTheme.typography.titleMedium,
                        color = clay.textPrimary
                    )
                    Text(
                        text = "Workspace storage, runtime & support details",
                        style = MaterialTheme.typography.bodySmall,
                        color = clay.textSecondary
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))
            DiagnosticKvRow("Version", "${BuildConfig.VERSION_NAME} (Build ${BuildConfig.VERSION_CODE})")
            HorizontalDivider(color = clay.divider, modifier = Modifier.padding(vertical = 8.dp))
            DiagnosticKvRow("Android OS", androidLabel)
            HorizontalDivider(color = clay.divider, modifier = Modifier.padding(vertical = 8.dp))
            DiagnosticKvRow("Device", deviceLabel)
            HorizontalDivider(color = clay.divider, modifier = Modifier.padding(vertical = 8.dp))
            DiagnosticKvRow("Workspace Storage", "$storageLabel across $projectCount projects ($totalFilesCount files)")
            HorizontalDivider(color = clay.divider, modifier = Modifier.padding(vertical = 8.dp))
            DiagnosticKvRow("Runtime & Server", "Isolated WebView Origins • HTTP/1.1 Foreground Server")

            Spacer(modifier = Modifier.height(14.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                ClayCapsuleButton(
                    onClick = {
                        viewModel.copyWithAutoClear(context, "WebNest Debug Info", debugSummary)
                    },
                    containerColor = clay.surface,
                    contentColor = clay.textPrimary,
                    elevation = 3.dp,
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 11.dp),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("about_copy_debug_info")
                ) {
                    Icon(Icons.Filled.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Copy debug info", style = MaterialTheme.typography.labelLarge, maxLines = 1)
                }

                ClayCapsuleButton(
                    onClick = { shareWebNestApp(context, viewModel) },
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary,
                    elevation = 4.dp,
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 11.dp),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("about_share_app")
                ) {
                    Icon(Icons.Filled.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Share app", style = MaterialTheme.typography.labelLarge, maxLines = 1)
                }
            }
        }
    }

    // 7. Credits & Settings Portability
    item(key = "about_credits_and_portability") {
        val clay = rememberClayPalette()
        ClayGroupContainer {
            Text(
                text = "Credits & Settings Portability",
                style = MaterialTheme.typography.titleMedium,
                color = clay.textPrimary
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = "Built with Jetpack Compose & Material 3, Sora Code Editor + TextMate grammars, Coil, OkHttp, JSch, and bundled typography (JetBrains Mono, Space Grotesk, Plus Jakarta Sans & Noto Sans Bengali).",
                style = MaterialTheme.typography.bodySmall,
                color = clay.textSecondary
            )
            Spacer(modifier = Modifier.height(14.dp))
            HorizontalDivider(color = clay.divider)
            Spacer(modifier = Modifier.height(14.dp))
            Text(
                text = "Export or restore non-secret appearance, editor, server & runner preferences as JSON.",
                style = MaterialTheme.typography.bodySmall,
                color = clay.textSecondary
            )
            Spacer(modifier = Modifier.height(12.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                ClayCapsuleButton(
                    onClick = onExportAllSettingsJson,
                    containerColor = clay.periwinkle,
                    contentColor = clay.textPrimary,
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Filled.Upload, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Export JSON", style = MaterialTheme.typography.labelLarge)
                }
                ClayCapsuleButton(
                    onClick = onOpenImportAllSettingsDialog,
                    containerColor = clay.mint,
                    contentColor = clay.textPrimary,
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Filled.Download, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Import JSON", style = MaterialTheme.typography.labelLarge)
                }
            }
        }
    }
}

fun LazyListScope.legalDocumentItems(
    doc: WebNestLegalDoc,
    onCopyText: (String) -> Unit
) {
    if (doc == WebNestLegalDoc.OPEN_SOURCE_LICENSES) {
        item(key = "legal_oss_intro") {
            val clay = rememberClayPalette()
            ClayGroupContainer {
                Text(
                    text = "Third-Party Libraries",
                    style = MaterialTheme.typography.titleMedium,
                    color = clay.textPrimary
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "WebNest bundles the open-source libraries listed below. Licenses apply directly to their respective components.",
                    style = MaterialTheme.typography.bodySmall,
                    color = clay.textSecondary
                )
            }
        }
        ACTIVE_OSS_NOTICES.forEachIndexed { idx, notice ->
            item(key = "legal_oss_$idx") {
                val clay = rememberClayPalette()
                ClayGroupContainer {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = notice.library,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = clay.textPrimary,
                            modifier = Modifier.weight(1f)
                        )
                        Box(
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(clay.periwinkle)
                                .padding(horizontal = 9.dp, vertical = 3.dp)
                        ) {
                            Text(
                                text = notice.license,
                                style = MaterialTheme.typography.labelSmall,
                                color = clay.textPrimary
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = notice.artifact,
                        fontFamily = JetBrainsMonoFamily,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = notice.summary,
                        style = MaterialTheme.typography.bodySmall,
                        color = clay.textSecondary
                    )
                }
            }
        }
    } else {
        val body = legalDocumentText(doc)
        item(key = "legal_doc_body_${doc.name}") {
            val clay = rememberClayPalette()
            ClayGroupContainer {
                Text(
                    text = body,
                    style = MaterialTheme.typography.bodyMedium,
                    color = clay.textPrimary
                )
                Spacer(modifier = Modifier.height(16.dp))
                ClayCapsuleButton(
                    onClick = { onCopyText(body) },
                    containerColor = clay.periwinkle,
                    contentColor = clay.textPrimary,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Filled.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Copy ${doc.title}", style = MaterialTheme.typography.labelLarge)
                }
            }
        }
    }
}

private fun legalDocumentText(doc: WebNestLegalDoc): String = when (doc) {
    WebNestLegalDoc.PRIVACY_POLICY -> """
Privacy Policy — WebNest (Version ${BuildConfig.VERSION_NAME})

1. Offline-First Architecture
WebNest operates locally on your device. All imported HTML, CSS, JavaScript, and media files are extracted and stored strictly inside WebNest's private application storage directory. App settings and project metadata are stored locally using Android Room and DataStore Preferences.

2. Zero Analytics, Ads, or Tracking
WebNest contains no advertising SDKs, analytics trackers, telemetry beacons, or hidden remote data collection.

3. Network Access & Optional Features
Internet access is used solely when you explicitly request an action such as:
• Importing a repository archive or ZIP from GitHub / URL
• Enabling LAN access on the Local HTTP Server or Share Online SSH tunnel
• Opening external documentation/GitHub links from Settings > About
• Loading remote resources inside a web project when you disable Strict Offline Sandbox.

4. Sensitive Device Permissions
• Camera, Microphone, and Location permissions are declared only so local HTML5 apps you run can use WebRTC/getUserMedia or Geolocation after you explicitly grant Android runtime permission and approve the per-project prompt.
• Biometric authentication uses AndroidX BiometricPrompt to unlock protected workspaces and never leaves your device.
• Photo Picker uses Android's zero-permission system media picker for project icons, covers, and wallpapers.

5. Contact
Questions or privacy concerns can be submitted at $GITHUB_ISSUES_URL.
    """.trimIndent()

    WebNestLegalDoc.TERMS_OF_USE -> """
Terms of Use — WebNest (Version ${BuildConfig.VERSION_NAME})

1. Permitted Use
WebNest is provided as an offline web-app studio, code editor, and local HTTP test bench for authoring, inspecting, and running HTML, CSS, and JavaScript projects on Android.

2. User Content Responsibility
You are solely responsible for all code, assets, and archives you import into, edit inside, or serve from WebNest—including ensuring you hold the necessary licenses or rights to any third-party templates, libraries, or media.

3. Local Server & Network Sharing
Enabling LAN Access or Share Online exposes the selected local files over your Wi-Fi network or temporary SSH tunnel while active. Do not serve confidential credentials without enabling Wi-Fi PIN or tunnel password protection.

4. Backups
While WebNest provides portable ZIP backup and JSON settings export tools, you remain responsible for maintaining external copies of important project files.

5. No Warranty
WebNest is distributed under the MIT License without warranties of any kind, as detailed in the Disclaimer and App License notices.
    """.trimIndent()

    WebNestLegalDoc.DISCLAIMER -> """
Disclaimer — WebNest

• Sandbox Scope: WebNest isolates each offline project under dedicated synthetic local origins inside Android WebView. However, Android WebView executes scripts supplied by your imported HTML/JS bundles. Only import and execute code from sources you trust.

• Hardware & Network Exposure: Granting Camera, Microphone, Geolocation, LAN Server access, or Share Online tunnel access allows the active local web project or network peer to interact with those capabilities until stopped or revoked.

• Data Persistence: Uninstalling WebNest deletes application-private storage unless you have exported a portable ZIP backup beforehand.

• Limitation of Liability: To the maximum extent permitted by applicable law, the author (mochivex) and contributors shall not be liable for any data loss, damages, or claims arising from the use of WebNest or user-imported web content.
    """.trimIndent()

    WebNestLegalDoc.APP_LICENSE_MIT -> """
MIT License

Copyright (c) 2026 mochivex

Permission is hereby granted, free of charge, to any person obtaining a copy
of this software and associated documentation files (the "Software"), to deal
in the Software without restriction, including without limitation the rights
to use, copy, modify, merge, publish, distribute, sublicense, and/or sell
copies of the Software, and to permit persons to whom the Software is
furnished to do so, subject to the following conditions:

The above copyright notice and this permission notice shall be included in all
copies or substantial portions of the Software.

THE SOFTWARE IS PROVIDED "AS IS", WITHOUT WARRANTY OF ANY KIND, EXPRESS OR
IMPLIED, INCLUDING BUT NOT LIMITED TO THE WARRANTIES OF MERCHANTABILITY,
FITNESS FOR A PARTICULAR PURPOSE AND NONINFRINGEMENT. IN NO EVENT SHALL THE
AUTHORS OR COPYRIGHT HOLDERS BE LIABLE FOR ANY CLAIM, DAMAGES OR OTHER
LIABILITY, WHETHER IN AN ACTION OF CONTRACT, TORT OR OTHERWISE, ARISING FROM,
OUT OF OR IN CONNECTION WITH THE SOFTWARE OR THE USE OR OTHER DEALINGS IN THE
SOFTWARE.
    """.trimIndent()

    WebNestLegalDoc.OPEN_SOURCE_LICENSES -> ""
}

@Composable
private fun AboutLinkRow(
    title: String,
    subtitle: String,
    icon: ImageVector,
    badgeColor: Color,
    onClick: () -> Unit
) {
    val clay = rememberClayPalette()
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clayPress(
                clipShape = RoundedCornerShape(16.dp),
                onClick = onClick
            )
            .padding(vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        ClayIconBadge(
            icon = icon,
            containerColor = badgeColor,
            size = 38.dp,
            iconSize = 18.dp,
            cornerRadius = 12.dp,
            flatTonal = true
        )
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                color = clay.textPrimary
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = clay.textSecondary
            )
        }
        Icon(
            imageVector = Icons.AutoMirrored.Filled.OpenInNew,
            contentDescription = "Open link",
            tint = clay.textSecondary,
            modifier = Modifier.size(18.dp)
        )
    }
}

@Composable
private fun DiagnosticKvRow(label: String, value: String) {
    val clay = rememberClayPalette()
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = clay.textSecondary
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodySmall,
            color = clay.textPrimary
        )
    }
}

private fun openExternalUrl(
    context: Context,
    viewModel: WebNestViewModel,
    url: String
) {
    runCatching {
        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url)).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(intent)
    }.onFailure {
        viewModel.postMessage("No browser app found to open link")
    }
}

private fun shareWebNestApp(
    context: Context,
    viewModel: WebNestViewModel
) {
    runCatching {
        val shareText = "Check out WebNest v${BuildConfig.VERSION_NAME} — an offline HTML/CSS/JS app launcher, code editor & local HTTP server for Android:\n$GITHUB_REPO_URL"
        val sendIntent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_SUBJECT, "WebNest Offline HTML Studio")
            putExtra(Intent.EXTRA_TEXT, shareText)
        }
        val chooser = Intent.createChooser(sendIntent, "Share WebNest").apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(chooser)
    }.onFailure {
        viewModel.postMessage("Unable to open Android share sheet")
    }
}
