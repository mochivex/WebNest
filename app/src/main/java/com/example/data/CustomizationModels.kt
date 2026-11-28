package com.example.data

import androidx.compose.runtime.Immutable
import com.example.ui.theme.AccentPreset
import com.example.ui.theme.ThemeMode
import com.example.ui.theme.TypographyPreset
import org.json.JSONArray
import org.json.JSONObject

enum class SurfaceTonePreset(val label: String) {
    SOFT_CLAY("Soft Clay"),
    WARM_LINEN("Warm Linen"),
    COOL_SLATE("Cool Slate"),
    PURE_MINT("Mist Mint"),
    ROSE_QUARTZ("Rose Clay"),
    DEEP_OBSIDIAN("Deep Slate")
}

enum class ContrastLevel(val label: String) {
    NORMAL("Normal"),
    HIGH("High")
}

enum class ClayCardStyle(val label: String) {
    RAISED_CLAY("Raised Clay"),
    FLAT("Flat"),
    OUTLINED("Outlined"),
    GLASS_LITE("Glass-lite")
}

enum class ClayButtonShape(val label: String, val cornerDp: Int) {
    PILL("Pill", 100),
    ROUNDED("Rounded", 16),
    SOFT_SQUARE("Soft Square", 10)
}

enum class ClayDensity(val label: String, val multiplier: Float) {
    COMPACT("Compact", 0.82f),
    COMFORTABLE("Comfortable", 1.0f),
    SPACIOUS("Spacious", 1.22f)
}

enum class FontWeightOption(val label: String) {
    LIGHT("Light"),
    REGULAR("Regular"),
    MEDIUM("Medium")
}

enum class BackgroundMode(val label: String) {
    SOLID("Solid"),
    SOFT_TINT("Soft Tint"),
    GRADIENT("Gradient"),
    NOISE("Noise Grain"),
    SUBTLE_GRID("Subtle Grid"),
    DOT_GRID("Dot Grid"),
    CUSTOM_IMAGE("Gallery Image")
}

enum class IconStyleMode(val label: String) {
    FILLED("Filled"),
    OUTLINED("Outlined")
}

enum class ProjectCardSize(val label: String) {
    COMPACT("Compact"),
    MEDIUM("Medium"),
    LARGE("Large")
}

enum class RunnerBackBehavior(val label: String) {
    WEB_BACK_OR_EXIT("Web Back / Exit"),
    EXIT_IMMEDIATELY("Exit Immediately"),
    DOUBLE_BACK_TO_EXIT("Double-back to Exit")
}

enum class RunnerLoadingStyle(val label: String) {
    SPINNER("Spinner"),
    PROGRESS_BAR("Progress Bar"),
    SKELETON("Skeleton")
}

enum class HomeSectionId(val label: String) {
    CONTINUE("Continue"),
    STATS("Stats Overview"),
    QUICK_ACTIONS("Quick Actions"),
    RECENT("Recently Opened"),
    FAVORITES("Favorites"),
    RECENTLY_IMPORTED("Recently Imported")
}

enum class NavBarStyle(val label: String) {
    FLOATING_CLAY("Floating Pill"),
    DOCKED_FLAT("Docked Bar"),
    MINIMAL_COMPACT("Compact")
}

enum class NavLabelMode(val label: String) {
    ALWAYS("Always"),
    SELECTED_ONLY("Active Only"),
    HIDDEN("Icons Only")
}

enum class FabVisibilityMode(val label: String) {
    ALWAYS_ON_HOME_PROJECTS("Visible"),
    HIDDEN("Hidden")
}

enum class FabPositionMode(val label: String) {
    BOTTOM_RIGHT("Right"),
    BOTTOM_CENTER("Center"),
    BOTTOM_LEFT("Left")
}

enum class EditorDefaultView(val label: String) {
    CODE("Code"),
    PREVIEW("Preview")
}

enum class TransitionStyle(val label: String) {
    SLIDE("Slide"),
    FADE("Fade"),
    SCALE("Scale"),
    NONE("Instant")
}

enum class AppLanguage(val label: String, val code: String) {
    EN("English", "en"),
    BN("বাংলা", "bn")
}

enum class DateFormatStyle(val label: String) {
    RELATIVE("Relative"),
    SHORT_DATE("Short Date"),
    ISO_DATE("YYYY-MM-DD")
}

enum class StorageUnitMode(val label: String) {
    AUTO("Auto"),
    MB("Always MB")
}

enum class SettingsCategory(
    val id: String,
    val title: String,
    val titleBn: String,
    val subtitle: String
) {
    APPEARANCE("appearance", "Appearance", "চেহারা ও থিম", "Themes, colors, clay depth, typography, wallpaper & live preview"),
    HOME_LAYOUT("home_layout", "Home Layout", "হোম লেআউট", "Greeting, section order, visible blocks & item counts"),
    NAVIGATION("navigation", "Navigation", "নেভিগেশন", "Bottom bar style, labels, floating + New button position"),
    PROJECTS_GRID("projects_grid", "Projects & Grid", "প্রজেক্ট ও গ্রিড", "Columns, card size, badges, category grouping & scroll memory"),
    EDITOR("editor", "Editor", "কোড এডিটর", "Theme, font, symbol bar, auto-save delay & format on save"),
    WEB_RUNNER("web_runner", "Web Runner", "ওয়েব রানার", "Default runtime flags, back behavior, exit confirm & loading style"),
    PERFORMANCE("performance", "Performance", "পারফরম্যান্স", "Shadow caching tier, animation style, bounce & haptic strength"),
    SERVER_SHARE("server_share", "Server & Share", "সার্ভার ও শেয়ার", "Local HTTP port, LAN, CORS, request log retention & tunnel"),
    SECURITY_PRIVACY("security_privacy", "Security & Privacy", "সুরক্ষা ও গোপনীয়তা", "App lock, screenshot blocking, clipboard auto-clear & sandbox"),
    STORAGE_BACKUP("storage_backup", "Storage & Backup", "স্টোরেজ ও ব্যাকআপ", "Project disk usage, trash retention, cache cleanup & reminders"),
    LANGUAGE_FORMAT("language_format", "Language & Format", "ভাষা ও ফরম্যাট", "English / বাংলা, date format & storage units"),
    ABOUT("about", "About", "সম্পর্কে", "Version, author credit & export/import settings")
}

@Immutable
data class SettingSearchEntry(
    val id: String,
    val category: SettingsCategory,
    val title: String,
    val titleBn: String = title,
    val keywords: String
)

@Immutable
data class ReadyThemeBundle(
    val id: String,
    val name: String,
    val subtitle: String,
    val themeMode: ThemeMode,
    val pureAmoled: Boolean = false,
    val accentPreset: AccentPreset,
    val customPrimaryHex: String = "",
    val customSecondaryHex: String = "",
    val surfaceTonePreset: SurfaceTonePreset,
    val contrastLevel: ContrastLevel = ContrastLevel.NORMAL,
    val tintedSurfaces: Boolean = false,
    val cardStyle: ClayCardStyle = ClayCardStyle.RAISED_CLAY,
    val cardCornerRadiusDp: Float = 24f,
    val buttonShape: ClayButtonShape = ClayButtonShape.PILL,
    val iconShape: AppIconShape = AppIconShape.SQUIRCLE,
    val shadowIntensity: Float = 1.0f,
    val shadowSoftness: Float = 1.0f,
    val highlightStrength: Float = 1.0f,
    val backgroundMode: BackgroundMode = BackgroundMode.SOLID,
    val gradientStartHex: String = "",
    val gradientEndHex: String = "",
    val gradientAngleDeg: Float = 135f,
    val typographyPreset: TypographyPreset = TypographyPreset.CLEAN_GEOMETRIC,
    val previewColorHex: String
)

val BuiltInThemeBundles: List<ReadyThemeBundle> = listOf(
    ReadyThemeBundle(
        id = "soft_clay_studio",
        name = "Soft Clay",
        subtitle = "Warm paper clay + periwinkle",
        themeMode = ThemeMode.LIGHT,
        accentPreset = AccentPreset.INDIGO,
        surfaceTonePreset = SurfaceTonePreset.SOFT_CLAY,
        cardStyle = ClayCardStyle.RAISED_CLAY,
        cardCornerRadiusDp = 24f,
        buttonShape = ClayButtonShape.PILL,
        iconShape = AppIconShape.SQUIRCLE,
        shadowIntensity = 1.0f,
        highlightStrength = 1.0f,
        backgroundMode = BackgroundMode.SOFT_TINT,
        previewColorHex = "#5F6DF2"
    ),
    ReadyThemeBundle(
        id = "midnight_slate",
        name = "Midnight Clay",
        subtitle = "Cool charcoal slate + sky",
        themeMode = ThemeMode.DARK,
        accentPreset = AccentPreset.CYAN,
        surfaceTonePreset = SurfaceTonePreset.COOL_SLATE,
        tintedSurfaces = true,
        cardStyle = ClayCardStyle.RAISED_CLAY,
        cardCornerRadiusDp = 22f,
        buttonShape = ClayButtonShape.ROUNDED,
        iconShape = AppIconShape.SQUIRCLE,
        shadowIntensity = 1.15f,
        highlightStrength = 1.05f,
        backgroundMode = BackgroundMode.SUBTLE_GRID,
        previewColorHex = "#56B4F9"
    ),
    ReadyThemeBundle(
        id = "amoled_neon",
        name = "AMOLED Ink",
        subtitle = "Pure black + crisp cyan edge",
        themeMode = ThemeMode.DARK,
        pureAmoled = true,
        accentPreset = AccentPreset.CYAN,
        customPrimaryHex = "#22D3EE",
        customSecondaryHex = "#A78BFA",
        surfaceTonePreset = SurfaceTonePreset.DEEP_OBSIDIAN,
        contrastLevel = ContrastLevel.HIGH,
        cardStyle = ClayCardStyle.OUTLINED,
        cardCornerRadiusDp = 18f,
        buttonShape = ClayButtonShape.ROUNDED,
        iconShape = AppIconShape.HEX_CUT,
        shadowIntensity = 0.25f,
        highlightStrength = 0.6f,
        backgroundMode = BackgroundMode.SOLID,
        previewColorHex = "#22D3EE"
    ),
    ReadyThemeBundle(
        id = "mint_garden",
        name = "Mint Garden",
        subtitle = "Fresh sage surfaces + mint",
        themeMode = ThemeMode.LIGHT,
        accentPreset = AccentPreset.EMERALD,
        customPrimaryHex = "#1E9E75",
        customSecondaryHex = "#3B82F6",
        surfaceTonePreset = SurfaceTonePreset.PURE_MINT,
        tintedSurfaces = true,
        cardStyle = ClayCardStyle.RAISED_CLAY,
        cardCornerRadiusDp = 26f,
        buttonShape = ClayButtonShape.PILL,
        iconShape = AppIconShape.CIRCLE,
        shadowIntensity = 0.95f,
        highlightStrength = 1.1f,
        backgroundMode = BackgroundMode.DOT_GRID,
        previewColorHex = "#1E9E75"
    ),
    ReadyThemeBundle(
        id = "sunset_peach",
        name = "Sunset Clay",
        subtitle = "Warm linen + terracotta peach",
        themeMode = ThemeMode.LIGHT,
        accentPreset = AccentPreset.AMBER,
        customPrimaryHex = "#DF742B",
        customSecondaryHex = "#E85D75",
        surfaceTonePreset = SurfaceTonePreset.WARM_LINEN,
        tintedSurfaces = true,
        cardStyle = ClayCardStyle.RAISED_CLAY,
        cardCornerRadiusDp = 28f,
        buttonShape = ClayButtonShape.PILL,
        iconShape = AppIconShape.SQUIRCLE,
        shadowIntensity = 1.1f,
        highlightStrength = 1.15f,
        backgroundMode = BackgroundMode.GRADIENT,
        gradientStartHex = "#FFF3E6",
        gradientEndHex = "#F7DFD2",
        gradientAngleDeg = 135f,
        typographyPreset = TypographyPreset.EDITORIAL,
        previewColorHex = "#DF742B"
    ),
    ReadyThemeBundle(
        id = "rose_velvet",
        name = "Rose Velvet",
        subtitle = "Petal clay + coral rose",
        themeMode = ThemeMode.LIGHT,
        accentPreset = AccentPreset.ROSE,
        customPrimaryHex = "#D94761",
        customSecondaryHex = "#8A63E8",
        surfaceTonePreset = SurfaceTonePreset.ROSE_QUARTZ,
        tintedSurfaces = true,
        cardStyle = ClayCardStyle.GLASS_LITE,
        cardCornerRadiusDp = 24f,
        buttonShape = ClayButtonShape.PILL,
        iconShape = AppIconShape.ROUNDED_SQUARE,
        shadowIntensity = 0.85f,
        highlightStrength = 1.25f,
        backgroundMode = BackgroundMode.SOFT_TINT,
        previewColorHex = "#D94761"
    ),
    ReadyThemeBundle(
        id = "cyber_lilac",
        name = "Cyber Lilac",
        subtitle = "Deep slate + electric violet",
        themeMode = ThemeMode.DARK,
        accentPreset = AccentPreset.VIOLET,
        customPrimaryHex = "#A788F5",
        customSecondaryHex = "#38BDF8",
        surfaceTonePreset = SurfaceTonePreset.DEEP_OBSIDIAN,
        tintedSurfaces = true,
        cardStyle = ClayCardStyle.GLASS_LITE,
        cardCornerRadiusDp = 20f,
        buttonShape = ClayButtonShape.ROUNDED,
        iconShape = AppIconShape.SQUIRCLE,
        shadowIntensity = 1.0f,
        highlightStrength = 1.1f,
        backgroundMode = BackgroundMode.GRADIENT,
        gradientStartHex = "#1E1B2E",
        gradientEndHex = "#151924",
        gradientAngleDeg = 155f,
        typographyPreset = TypographyPreset.MODERN_TECH,
        previewColorHex = "#A788F5"
    ),
    ReadyThemeBundle(
        id = "mono_terminal",
        name = "Dev Terminal",
        subtitle = "Sharp geometry + monospace",
        themeMode = ThemeMode.DARK,
        accentPreset = AccentPreset.EMERALD,
        customPrimaryHex = "#34D399",
        customSecondaryHex = "#60A5FA",
        surfaceTonePreset = SurfaceTonePreset.COOL_SLATE,
        cardStyle = ClayCardStyle.OUTLINED,
        cardCornerRadiusDp = 12f,
        buttonShape = ClayButtonShape.SOFT_SQUARE,
        iconShape = AppIconShape.HEX_CUT,
        shadowIntensity = 0.45f,
        highlightStrength = 0.8f,
        backgroundMode = BackgroundMode.SUBTLE_GRID,
        typographyPreset = TypographyPreset.DEV_TERMINAL,
        previewColorHex = "#34D399"
    ),
    ReadyThemeBundle(
        id = "paper_flat",
        name = "Swiss Paper",
        subtitle = "Crisp flat paper + high contrast",
        themeMode = ThemeMode.LIGHT,
        accentPreset = AccentPreset.INDIGO,
        customPrimaryHex = "#3B4CE2",
        customSecondaryHex = "#0F766E",
        surfaceTonePreset = SurfaceTonePreset.SOFT_CLAY,
        contrastLevel = ContrastLevel.HIGH,
        cardStyle = ClayCardStyle.FLAT,
        cardCornerRadiusDp = 16f,
        buttonShape = ClayButtonShape.SOFT_SQUARE,
        iconShape = AppIconShape.ROUNDED_SQUARE,
        shadowIntensity = 0.0f,
        highlightStrength = 0.7f,
        backgroundMode = BackgroundMode.NOISE,
        typographyPreset = TypographyPreset.MODERN_TECH,
        previewColorHex = "#3B4CE2"
    )
)

@Immutable
data class CustomThemePreset(
    val id: String,
    val name: String,
    val configJson: String,
    val previewColorHex: String,
    val createdAt: Long
)

object CustomThemePresetCodec {
    fun decodeList(raw: String?): List<CustomThemePreset> {
        if (raw.isNullOrBlank()) return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    val obj = arr.optJSONObject(i) ?: continue
                    val id = obj.optString("id").takeIf { it.isNotBlank() } ?: continue
                    val name = obj.optString("name").takeIf { it.isNotBlank() } ?: continue
                    val configJson = obj.optString("configJson").takeIf { it.isNotBlank() } ?: continue
                    add(
                        CustomThemePreset(
                            id = id,
                            name = name,
                            configJson = configJson,
                            previewColorHex = obj.optString("previewColorHex", "#5F6DF2"),
                            createdAt = obj.optLong("createdAt", 0L)
                        )
                    )
                }
            }
        }.getOrDefault(emptyList())
    }

    fun encodeList(items: List<CustomThemePreset>): String {
        val arr = JSONArray()
        items.forEach { item ->
            arr.put(
                JSONObject().apply {
                    put("id", item.id)
                    put("name", item.name)
                    put("configJson", item.configJson)
                    put("previewColorHex", item.previewColorHex)
                    put("createdAt", item.createdAt)
                }
            )
        }
        return arr.toString()
    }
}

val DefaultHomeSectionOrder: List<HomeSectionId> = listOf(
    HomeSectionId.CONTINUE,
    HomeSectionId.STATS,
    HomeSectionId.QUICK_ACTIONS,
    HomeSectionId.RECENT,
    HomeSectionId.FAVORITES,
    HomeSectionId.RECENTLY_IMPORTED
)

fun parseHomeSectionOrder(raw: String?): List<HomeSectionId> {
    if (raw.isNullOrBlank()) return DefaultHomeSectionOrder
    val parsed = raw.split(",")
        .mapNotNull { token -> runCatching { HomeSectionId.valueOf(token.trim()) }.getOrNull() }
        .distinct()
    val missing = DefaultHomeSectionOrder.filter { it !in parsed }
    return parsed + missing
}

fun parseHiddenHomeSections(raw: String?): Set<HomeSectionId> {
    if (raw.isNullOrBlank()) return emptySet()
    return raw.split(",")
        .mapNotNull { token -> runCatching { HomeSectionId.valueOf(token.trim()) }.getOrNull() }
        .toSet()
}

fun parseCustomSymbols(raw: String?): List<String> {
    val defaultSymbols = listOf("<", ">", "/", "=", "\"", "'", "{", "}", "(", ")", "[", "]", ";", ":", "#", ".", ",", "!", "&", "|")
    if (raw.isNullOrBlank()) return defaultSymbols
    val tokens = raw.split(" ").map { it.trim() }.filter { it.isNotEmpty() }.distinct()
    return if (tokens.isEmpty()) defaultSymbols else tokens
}

val AllSettingsSearchEntries: List<SettingSearchEntry> = listOf(
    SettingSearchEntry("theme_mode", SettingsCategory.APPEARANCE, "Theme Mode (System / Light / Dark)", "থিম মোড", "dark light system appearance"),
    SettingSearchEntry("amoled_black", SettingsCategory.APPEARANCE, "AMOLED Pure Black", "AMOLED কালো", "oled dark black amoled"),
    SettingSearchEntry("dynamic_color", SettingsCategory.APPEARANCE, "Material You Dynamic Color", "ডায়নামিক কালার", "wallpaper monet android 12"),
    SettingSearchEntry("theme_presets", SettingsCategory.APPEARANCE, "Ready & Custom Theme Presets", "প্রস্তুত থিম প্রিসেট", "bundle theme share import export preset"),
    SettingSearchEntry("accent_colors", SettingsCategory.APPEARANCE, "Primary & Secondary Accent Color", "অ্যাকসেন্ট রঙ", "hex hsv color picker tint"),
    SettingSearchEntry("surface_tone", SettingsCategory.APPEARANCE, "Surface Tone, Contrast & Tinted Surfaces", "সারফেস টোন ও কনট্রাস্ট", "palette contrast tinted"),
    SettingSearchEntry("per_section_accents", SettingsCategory.APPEARANCE, "Per-Section Accents", "সেকশন অ্যাকসেন্ট", "section pastel accents"),
    SettingSearchEntry("shapes_depth", SettingsCategory.APPEARANCE, "Corner Radius, Card Style & Shadow Depth", "কর্নার, কার্ড স্টাইল ও ছায়া", "radius outline glass flat clay shadow highlight"),
    SettingSearchEntry("density", SettingsCategory.APPEARANCE, "UI Density (Compact / Comfortable / Spacious)", "ইউআই ডেনসিটি", "spacing padding compact"),
    SettingSearchEntry("typography", SettingsCategory.APPEARANCE, "Font Family, Scale, Weight & Spacing", "ফন্ট ও টাইপোগ্রাফি", "bangla noto scale weight line letter spacing"),
    SettingSearchEntry("wallpaper", SettingsCategory.APPEARANCE, "Background Wallpaper, Gradient, Blur & Dim", "ব্যাকগ্রাউন্ড ও ওয়ালপেপার", "solid gradient noise grid dots gallery image parallax"),
    SettingSearchEntry("icons", SettingsCategory.APPEARANCE, "Icon Style, Project Icon Shape & Size", "আইকন স্টাইল ও আকার", "filled outlined squircle circle badge"),
    SettingSearchEntry("home_greeting", SettingsCategory.HOME_LAYOUT, "Show Home Greeting", "হোম অভিবাদন", "greeting header"),
    SettingSearchEntry("home_limits", SettingsCategory.HOME_LAYOUT, "Home Section Items Limit & Ordering", "হোম সেকশন ও ক্রম", "reorder hide continue stats favorites recent"),
    SettingSearchEntry("nav_bar_style", SettingsCategory.NAVIGATION, "Bottom Bar Style & Label Mode", "নেভিগেশন বার স্টাইল", "floating docked compact labels icons"),
    SettingSearchEntry("fab_options", SettingsCategory.NAVIGATION, "Floating + New Button Visibility & Position", "ফ্লোটিং + New বোতাম", "fab bottom right center left"),
    SettingSearchEntry("grid_cols", SettingsCategory.PROJECTS_GRID, "Grid Columns, Card Size & Layout Mode", "গ্রিড কলাম ও কার্ড আকার", "2 3 4 5 grid list cards"),
    SettingSearchEntry("card_meta", SettingsCategory.PROJECTS_GRID, "Card Badges, Size, Category & Last Opened", "প্রজেক্ট কার্ড মেটাডাটা", "group category remember scroll"),
    SettingSearchEntry("editor_theme_font", SettingsCategory.EDITOR, "Editor Theme, Font, Size & Tab Width", "এডিটর থিম ও ফন্ট", "monokai dracula solarized ligatures word wrap"),
    SettingSearchEntry("editor_behavior", SettingsCategory.EDITOR, "Auto-Save Delay, Format on Save & Auto-Close Brackets", "অটো-সেভ ও ফরম্যাট", "delay ms brackets symbol bar minimap split"),
    SettingSearchEntry("runner_defaults", SettingsCategory.WEB_RUNNER, "Default Fullscreen, Orientation & Keep Screen On", "ডিফল্ট রানার সেটিংস", "js dom storage offline sandbox external link hud"),
    SettingSearchEntry("runner_ux", SettingsCategory.WEB_RUNNER, "Back Button Behavior, Exit Confirm & Loading Style", "ব্যাক আচরণ ও লোডিং", "double back skeleton spinner progress"),
    SettingSearchEntry("perf_mode", SettingsCategory.PERFORMANCE, "Performance Mode & Animation Speed", "পারফরম্যান্স মোড", "off balanced max lag shadows"),
    SettingSearchEntry("motion_haptics", SettingsCategory.PERFORMANCE, "Transition Style, Bounce & Haptic Strength", "ট্রানজিশন ও হ্যাপটিক", "slide fade scale vibration"),
    SettingSearchEntry("server_cfg", SettingsCategory.SERVER_SHARE, "Port, LAN Access, CORS & Auto-Start", "লোকাল সার্ভার", "8080 wifi pin 404 console"),
    SettingSearchEntry("server_logs", SettingsCategory.SERVER_SHARE, "Max Request Logs & Notification Actions", "সার্ভার লগ ও নোটিফিকেশন", "log cap stop copy tunnel provider"),
    SettingSearchEntry("app_lock", SettingsCategory.SECURITY_PRIVACY, "App Lock, Biometric & Auto-Lock Timeout", "অ্যাপ লক ও বায়োমেট্রিক", "pin password fingerprint"),
    SettingSearchEntry("privacy_guard", SettingsCategory.SECURITY_PRIVACY, "Hide in Recents, Block Screenshots & Auto-Clear Clipboard", "স্ক্রিনশট ব্লক ও ক্লিপবোর্ড", "flag secure clipboard privacy"),
    SettingSearchEntry("storage_usage", SettingsCategory.STORAGE_BACKUP, "Project Storage Breakdown & Clear Cache", "স্টোরেজ ও ক্যাশ পরিষ্কার", "webview cache temp size"),
    SettingSearchEntry("trash_backup", SettingsCategory.STORAGE_BACKUP, "Version Limit, Trash Retention & Backup Reminder", "ট্র্যাশ ও ব্যাকআপ", "history days snapshot"),
    SettingSearchEntry("language_format", SettingsCategory.LANGUAGE_FORMAT, "App Language (EN / বাংলা), Date & Storage Units", "ভাষা ও তারিখ ফরম্যাট", "english bangla relative iso mb"),
    SettingSearchEntry("about_export", SettingsCategory.ABOUT, "About WebNest, Legal, Debug Info & Settings JSON", "অ্যাপ সম্পর্কে ও সেটিংস এক্সপোর্ট", "mochivex github license privacy terms debug share json reset")
)
