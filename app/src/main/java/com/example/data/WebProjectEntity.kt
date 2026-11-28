package com.example.data

import androidx.compose.runtime.Immutable
import androidx.room.Entity
import androidx.room.PrimaryKey

@Immutable
@Entity(tableName = "web_projects")
data class WebProjectEntity(
    @PrimaryKey val id: String,
    val name: String,
    val description: String,
    val category: String,
    val entryHtmlPath: String = "index.html",
    val iconKey: String = "auto",
    val customIconPath: String? = null,
    val coverImagePath: String? = null,
    val accentColorHex: String = "#5B6AF0",
    val versionName: String = "1.0.0",
    val isFavorite: Boolean = false,
    val isProtected: Boolean = false,
    val fileCount: Int = 1,
    val htmlPageCount: Int = 1,
    val cssFileCount: Int = 0,
    val jsFileCount: Int = 0,
    val assetFileCount: Int = 0,
    val storageBytes: Long = 0L,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis(),
    val lastOpenedAt: Long? = null,
    val launchCount: Int = 0,
    val enableJavaScript: Boolean = true,
    val enableDomStorage: Boolean = true,
    val immersiveFullScreen: Boolean = false,
    val allowZoom: Boolean = false,
    val viewportDesktopMode: Boolean = false,
    val orientationLock: String = ProjectOrientation.UNLOCKED.name,
    val keepScreenOn: Boolean = false,
    val serverSlug: String = "",
    val tags: String = "",
    val isTemporary: Boolean = false,
    // Phase 3: Per-project permissions (default OFF) and external link policy
    val permCamera: String = ProjectPermissionMode.OFF.name,
    val permMicrophone: String = ProjectPermissionMode.OFF.name,
    val permLocation: String = ProjectPermissionMode.OFF.name,
    val permNotifications: String = ProjectPermissionMode.OFF.name,
    val permClipboard: String = ProjectPermissionMode.OFF.name,
    val externalLinkPolicy: String = ExternalLinkPolicy.ASK.name,
    // Phase 4: Collections, Pinned projects, Custom sort order
    val collections: String = "",
    val isPinned: Boolean = false,
    val customOrder: Int = 0
)

enum class ProjectPermissionMode(val label: String) {
    OFF("Off"),
    ASK("Ask"),
    ALLOW("Allow");

    companion object {
        fun fromName(raw: String?): ProjectPermissionMode {
            return entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: OFF
        }
    }
}

enum class ExternalLinkPolicy(val label: String) {
    ASK("Ask"),
    OPEN_BROWSER("Browser"),
    BLOCK("Block");

    companion object {
        fun fromName(raw: String?): ExternalLinkPolicy {
            return entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: ASK
        }
    }
}

val WebProjectEntity.permCameraMode: ProjectPermissionMode
    get() = ProjectPermissionMode.fromName(permCamera)

val WebProjectEntity.permMicrophoneMode: ProjectPermissionMode
    get() = ProjectPermissionMode.fromName(permMicrophone)

val WebProjectEntity.permLocationMode: ProjectPermissionMode
    get() = ProjectPermissionMode.fromName(permLocation)

val WebProjectEntity.permNotificationsMode: ProjectPermissionMode
    get() = ProjectPermissionMode.fromName(permNotifications)

val WebProjectEntity.permClipboardMode: ProjectPermissionMode
    get() = ProjectPermissionMode.fromName(permClipboard)

val WebProjectEntity.externalLinkPolicyMode: ExternalLinkPolicy
    get() = ExternalLinkPolicy.fromName(externalLinkPolicy)

enum class EditorThemePreset(val label: String, val themeName: String, val isDark: Boolean) {
    AUTO("Follow App", "studio", false),
    MONOKAI("Monokai", "monokai", true),
    DRACULA("Dracula", "dracula", true),
    SOLARIZED_LIGHT("Solarized", "solarized_light", false)
}

enum class EditorFontPreset(val label: String) {
    JETBRAINS_MONO("JetBrains Mono"),
    SPACE_GROTESK("Space Grotesk"),
    NOTO_BENGALI("Noto Sans Bengali"),
    SYSTEM_MONO("Monospace")
}

enum class PreviewDeviceWidth(val label: String, val widthPx: Int?) {
    RESPONSIVE("Full", null),
    PHONE("Phone 375", 375),
    TABLET("Tablet 768", 768),
    DESKTOP("Desktop 1280", 1280),
    CUSTOM("Custom", -1)
}

enum class ProjectOrientation(val label: String) {
    UNLOCKED("Auto"),
    PORTRAIT("Portrait"),
    LANDSCAPE("Landscape")
}

enum class LauncherLayoutMode(val label: String) {
    APP_GRID("Grid"),
    SHOWCASE_CARDS("Cards"),
    COMPACT_DOCK("List")
}

enum class AppIconShape(val label: String) {
    SQUIRCLE("Squircle"),
    ROUNDED_SQUARE("Rounded"),
    CIRCLE("Circle"),
    HEX_CUT("Sharp")
}

enum class AppIconSize(val label: String, val sizeDp: Int) {
    COMPACT("Small", 48),
    STANDARD("Medium", 56),
    LARGE("Large", 68)
}

enum class WallpaperPreset(val label: String) {
    OBSIDIAN_MINIMAL("Studio Flat"),
    CYBER_GRID("Subtle Grid"),
    MATRIX_DOTS("Dot Grid"),
    AURORA_NEBULA("Soft Tint")
}

enum class AnimationPreference(val label: String, val durationMs: Int) {
    SMOOTH("Normal", 180),
    SNAPPY("Fast", 110),
    REDUCED("None", 0)
}

enum class PerformanceMode(val label: String, val description: String) {
    OFF("Off", "Full multi-layer shadows and rich motion"),
    BALANCED("Balanced", "Cached clay surfaces with smooth springs"),
    MAX("Max", "Flat surfaces, zero shadows, minimal motion")
}

enum class AnimationSpeed(val label: String, val multiplier: Float) {
    OFF("Off", 0f),
    REDUCED("Reduced", 0.55f),
    NORMAL("Normal", 1.0f),
    EXPRESSIVE("Expressive", 1.35f);

    companion object {
        fun fromLegacy(pref: AnimationPreference): AnimationSpeed = when (pref) {
            AnimationPreference.SMOOTH -> NORMAL
            AnimationPreference.SNAPPY -> REDUCED
            AnimationPreference.REDUCED -> OFF
        }
    }
}

enum class LockMethod(val label: String) {
    PIN("PIN"),
    PASSWORD("Password")
}

enum class AutoLockTimeout(val label: String, val millis: Long) {
    IMMEDIATE("Immediately", 0L),
    THIRTY_SECONDS("30s", 30_000L),
    ONE_MINUTE("1m", 60_000L),
    FIVE_MINUTES("5m", 300_000L),
    FIFTEEN_MINUTES("15m", 900_000L)
}

enum class SortOption(val label: String) {
    RECENTLY_OPENED("Recent"),
    NAME_ASC("Name"),
    DATE_ADDED("Newest"),
    MOST_LAUNCHED("Most Used"),
    STORAGE_SIZE("Size"),
    CUSTOM("Custom")
}

enum class BackupReminderFrequency(val label: String, val intervalMs: Long) {
    OFF("Off", 0L),
    WEEKLY("Weekly", 7L * 24 * 60 * 60 * 1000L),
    MONTHLY("Monthly", 30L * 24 * 60 * 60 * 1000L)
}

enum class TunnelProvider(val label: String, val hostHint: String) {
    AUTO("Auto", "localhost.run + fallbacks"),
    LOCALHOST_RUN("localhost.run", "nokey@localhost.run"),
    PINGGY("Pinggy", "free.pinggy.io"),
    SERVEO("Serveo", "serveo.net")
}

enum class ServerAutoStopOption(val minutes: Int, val label: String) {
    OFF(0, "Off"),
    MIN_15(15, "15 min"),
    MIN_30(30, "30 min"),
    HOUR_1(60, "1h"),
    HOUR_3(180, "3h");

    companion object {
        fun fromMinutes(minutes: Int): ServerAutoStopOption {
            return entries.firstOrNull { it.minutes == minutes } ?: OFF
        }
    }
}

val DefaultProjectCategories = listOf(
    "All",
    "Productivity",
    "Games",
    "Utilities",
    "Creative",
    "Dashboards",
    "Experiments"
)

