package com.example.data

import android.content.Context
import androidx.compose.runtime.Immutable
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.ui.theme.AccentPreset
import com.example.ui.theme.SurfaceThemeStyle
import com.example.ui.theme.ThemeMode
import com.example.ui.theme.TypographyPreset
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import org.json.JSONArray
import org.json.JSONObject
import java.security.MessageDigest

private val Context.dataStore by preferencesDataStore(name = "webnest_preferences")

enum class EditorRecentKind {
    PLAYGROUND,
    PROJECT_FILE,
    PROJECT
}

@Immutable
data class EditorRecentItem(
    val id: String,
    val kind: EditorRecentKind,
    val title: String,
    val subtitle: String,
    val projectId: String? = null,
    val relativePath: String? = null,
    val lastEditedAt: Long = System.currentTimeMillis()
)

@Immutable
data class WebNestPreferences(
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val surfaceStyle: SurfaceThemeStyle = SurfaceThemeStyle.STUDIO,
    val accentPreset: AccentPreset = AccentPreset.INDIGO,
    val typographyPreset: TypographyPreset = TypographyPreset.CLEAN_GEOMETRIC,
    val pureAmoled: Boolean = false,
    val fontScale: Float = 1.0f,
    val wallpaperPreset: WallpaperPreset = WallpaperPreset.OBSIDIAN_MINIMAL,
    val launcherLayoutMode: LauncherLayoutMode = LauncherLayoutMode.APP_GRID,
    val gridColumns: Int = 3,
    val iconShape: AppIconShape = AppIconShape.SQUIRCLE,
    val iconSize: AppIconSize = AppIconSize.STANDARD,
    val animationPreference: AnimationPreference = AnimationPreference.SMOOTH,
    val showQuickDock: Boolean = true,
    val showAppBadges: Boolean = true,
    val strictOfflineSandbox: Boolean = true,
    val defaultEnableJs: Boolean = true,
    val defaultEnableDomStorage: Boolean = true,
    val showFloatingHudInApps: Boolean = false,
    val serverPort: Int = 8080,
    val serverAllowLan: Boolean = false,
    val serverAutoStart: Boolean = false,
    val appLockEnabled: Boolean = false,
    val lockMethod: LockMethod = LockMethod.PIN,
    val credentialHash: String = "",
    val autoLockTimeout: AutoLockTimeout = AutoLockTimeout.ONE_MINUTE,
    val protectSettingsScreen: Boolean = true,
    val editorTheme: EditorThemePreset = EditorThemePreset.AUTO,
    val editorFontSizeSp: Float = 14f,
    val editorFontFamily: EditorFontPreset = EditorFontPreset.JETBRAINS_MONO,
    val editorTabSize: Int = 2,
    val editorWordWrap: Boolean = true,
    val editorAutoSave: Boolean = true,
    val editorLineNumbers: Boolean = true,
    val editorLigatures: Boolean = false,
    val liveReloadEnabled: Boolean = true,
    // Phase 2: Local Server upgrades + Share Online
    val serverCorsEnabled: Boolean = true,
    val serverCustom404Html: String = "",
    val serverAutoStopMinutes: Int = 0,
    val serverWifiPinEnabled: Boolean = false,
    val serverWifiPin: String = "",
    val serverRemoteConsole: Boolean = false,
    val shareOnlineProvider: TunnelProvider = TunnelProvider.AUTO,
    val shareOnlineAutoOffMinutes: Int = 60,
    val shareOnlinePasswordEnabled: Boolean = false,
    val shareOnlinePassword: String = "",
    val shareOnlineWarningAccepted: Boolean = false,
    // Phase 3: Version History + App Lock Security
    val versionHistoryLimit: Int = 20,
    val autoSnapshotOnSessionEnd: Boolean = false,
    val biometricUnlockEnabled: Boolean = false,
    val lockOnAppSwitch: Boolean = true,
    val lockSelectedProjectsOnly: Boolean = false,
    val hideInRecents: Boolean = false,
    val encryptedCredentialVerifier: String = "",
    val failedLockAttempts: Int = 0,
    val lockoutUntilMs: Long = 0L,
    // Phase 4: Automatic backup reminder & last backup info
    val backupReminderFrequency: BackupReminderFrequency = BackupReminderFrequency.OFF,
    val lastBackupAt: Long = 0L,
    val lastBackupSizeBytes: Long = 0L,
    val backupReminderDismissedAt: Long = 0L,
    // Editor Pro additions
    val editorMinimapEnabled: Boolean = false,
    val editorSplitPreviewEnabled: Boolean = false,
    val recentEditorSessions: List<EditorRecentItem> = emptyList(),
    // UX Pass 1: Performance, Animation Speed & Haptics
    val performanceMode: PerformanceMode = PerformanceMode.BALANCED,
    val animationSpeed: AnimationSpeed = AnimationSpeed.NORMAL,
    val hapticFeedbackEnabled: Boolean = true,
    // UX Pass 2: Deep Appearance Customization
    val dynamicColorEnabled: Boolean = false,
    val customPrimaryHex: String = "",
    val customSecondaryHex: String = "",
    val surfaceTonePreset: SurfaceTonePreset = SurfaceTonePreset.SOFT_CLAY,
    val contrastLevel: ContrastLevel = ContrastLevel.NORMAL,
    val tintedSurfaces: Boolean = false,
    val perSectionAccents: Boolean = true,
    val cardCornerRadiusDp: Float = 24f,
    val cardStyle: ClayCardStyle = ClayCardStyle.RAISED_CLAY,
    val buttonShape: ClayButtonShape = ClayButtonShape.PILL,
    val shadowIntensity: Float = 1.0f,
    val shadowSoftness: Float = 1.0f,
    val highlightStrength: Float = 1.0f,
    val density: ClayDensity = ClayDensity.COMFORTABLE,
    val fontWeightOption: FontWeightOption = FontWeightOption.REGULAR,
    val lineSpacingMultiplier: Float = 1.0f,
    val letterSpacingSp: Float = 0.0f,
    val backgroundMode: BackgroundMode = BackgroundMode.SOLID,
    val gradientStartHex: String = "#EAE6F8",
    val gradientEndHex: String = "#F2EFE9",
    val gradientAngleDeg: Float = 135f,
    val customBgImagePath: String = "",
    val bgBlurRadius: Float = 0f,
    val bgDimAlpha: Float = 0.15f,
    val bgParallaxEnabled: Boolean = true,
    val iconStyleMode: IconStyleMode = IconStyleMode.FILLED,
    val customThemePresetsJson: String = "[]",
    // UX Pass 2: Projects & Grid
    val projectCardSize: ProjectCardSize = ProjectCardSize.MEDIUM,
    val showProjectSize: Boolean = true,
    val showProjectCategory: Boolean = true,
    val showProjectLastOpened: Boolean = true,
    val groupProjectsByCategory: Boolean = false,
    val rememberProjectsScroll: Boolean = true,
    // UX Pass 2: Web Runner defaults & UX
    val defaultFullScreen: Boolean = false,
    val defaultOrientation: ProjectOrientation = ProjectOrientation.UNLOCKED,
    val defaultKeepScreenOn: Boolean = false,
    val defaultExternalLinkPolicy: ExternalLinkPolicy = ExternalLinkPolicy.ASK,
    val runnerBackBehavior: RunnerBackBehavior = RunnerBackBehavior.WEB_BACK_OR_EXIT,
    val runnerConfirmBeforeExit: Boolean = false,
    val runnerLoadingStyle: RunnerLoadingStyle = RunnerLoadingStyle.SPINNER,
    // UX Pass 2: Home & Navigation
    val showHomeGreeting: Boolean = true,
    val homeItemsLimit: Int = 6,
    val homeSectionOrder: String = "CONTINUE,STATS,QUICK_ACTIONS,RECENT,FAVORITES,RECENTLY_IMPORTED",
    val hiddenHomeSections: String = "",
    val navBarStyle: NavBarStyle = NavBarStyle.FLOATING_CLAY,
    val navLabelMode: NavLabelMode = NavLabelMode.ALWAYS,
    val fabVisibility: FabVisibilityMode = FabVisibilityMode.ALWAYS_ON_HOME_PROJECTS,
    val fabPosition: FabPositionMode = FabPositionMode.BOTTOM_RIGHT,
    // UX Pass 2: Editor Pro behavior
    val editorAutoSaveDelayMs: Int = 1500,
    val editorFormatOnSave: Boolean = false,
    val editorAutoCloseBrackets: Boolean = true,
    val editorShowSymbolBar: Boolean = true,
    val editorCustomSymbols: String = "< > / = \" ' { } ( ) [ ] ; : # . , ! & |",
    val editorDefaultView: EditorDefaultView = EditorDefaultView.CODE,
    // UX Pass 2: Motion & Haptics details
    val transitionStyle: TransitionStyle = TransitionStyle.SLIDE,
    val bounceStrength: Float = 1.0f,
    val hapticStrength: Float = 1.0f,
    val hapticOnTabChange: Boolean = true,
    // UX Pass 2: Server & Privacy & Storage & Localization
    val serverMaxLogs: Int = 500,
    val serverShowNotificationActions: Boolean = true,
    val autoClearClipboardMinutes: Int = 0,
    val blockScreenshotsInApps: Boolean = false,
    val trashRetentionDays: Int = 30,
    val appLanguage: AppLanguage = AppLanguage.EN,
    val dateFormatStyle: DateFormatStyle = DateFormatStyle.RELATIVE,
    val storageUnitMode: StorageUnitMode = StorageUnitMode.AUTO
)

class PreferencesRepository(private val context: Context) {

    private object Keys {
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val SURFACE_STYLE = stringPreferencesKey("surface_style")
        val ACCENT_PRESET = stringPreferencesKey("accent_preset")
        val TYPOGRAPHY_PRESET = stringPreferencesKey("typography_preset")
        val PURE_AMOLED = booleanPreferencesKey("pure_amoled")
        val FONT_SCALE = floatPreferencesKey("font_scale")
        val WALLPAPER_PRESET = stringPreferencesKey("wallpaper_preset")
        val LAUNCHER_LAYOUT = stringPreferencesKey("launcher_layout")
        val GRID_COLUMNS = intPreferencesKey("grid_columns")
        val ICON_SHAPE = stringPreferencesKey("icon_shape")
        val ICON_SIZE = stringPreferencesKey("icon_size")
        val ANIMATION_PREF = stringPreferencesKey("animation_pref")
        val SHOW_QUICK_DOCK = booleanPreferencesKey("show_quick_dock")
        val SHOW_APP_BADGES = booleanPreferencesKey("show_app_badges")
        val STRICT_OFFLINE = booleanPreferencesKey("strict_offline")
        val DEFAULT_JS = booleanPreferencesKey("default_js")
        val DEFAULT_DOM_STORAGE = booleanPreferencesKey("default_dom_storage")
        val SHOW_FLOATING_HUD = booleanPreferencesKey("show_floating_hud")
        val SERVER_PORT = intPreferencesKey("server_port")
        val SERVER_ALLOW_LAN = booleanPreferencesKey("server_allow_lan")
        val SERVER_AUTO_START = booleanPreferencesKey("server_auto_start")
        val APP_LOCK_ENABLED = booleanPreferencesKey("app_lock_enabled")
        val LOCK_METHOD = stringPreferencesKey("lock_method")
        val CREDENTIAL_HASH = stringPreferencesKey("credential_hash")
        val AUTO_LOCK_TIMEOUT = stringPreferencesKey("auto_lock_timeout")
        val PROTECT_SETTINGS = booleanPreferencesKey("protect_settings")
        val EDITOR_THEME = stringPreferencesKey("editor_theme")
        val EDITOR_FONT_SIZE = floatPreferencesKey("editor_font_size")
        val EDITOR_FONT_FAMILY = stringPreferencesKey("editor_font_family")
        val EDITOR_TAB_SIZE = intPreferencesKey("editor_tab_size")
        val EDITOR_WORD_WRAP = booleanPreferencesKey("editor_word_wrap")
        val EDITOR_AUTO_SAVE = booleanPreferencesKey("editor_auto_save")
        val EDITOR_LINE_NUMBERS = booleanPreferencesKey("editor_line_numbers")
        val EDITOR_LIGATURES = booleanPreferencesKey("editor_ligatures")
        val LIVE_RELOAD = booleanPreferencesKey("live_reload_enabled")
        val SERVER_CORS_ENABLED = booleanPreferencesKey("server_cors_enabled")
        val SERVER_CUSTOM_404_HTML = stringPreferencesKey("server_custom_404_html")
        val SERVER_AUTO_STOP_MINUTES = intPreferencesKey("server_auto_stop_minutes")
        val SERVER_WIFI_PIN_ENABLED = booleanPreferencesKey("server_wifi_pin_enabled")
        val SERVER_WIFI_PIN = stringPreferencesKey("server_wifi_pin")
        val SERVER_REMOTE_CONSOLE = booleanPreferencesKey("server_remote_console")
        val SHARE_ONLINE_PROVIDER = stringPreferencesKey("share_online_provider")
        val SHARE_ONLINE_AUTO_OFF_MINUTES = intPreferencesKey("share_online_auto_off_minutes")
        val SHARE_ONLINE_PASSWORD_ENABLED = booleanPreferencesKey("share_online_password_enabled")
        val SHARE_ONLINE_PASSWORD = stringPreferencesKey("share_online_password")
        val SHARE_ONLINE_WARNING_ACCEPTED = booleanPreferencesKey("share_online_warning_accepted")
        val VERSION_HISTORY_LIMIT = intPreferencesKey("version_history_limit")
        val AUTO_SNAPSHOT_SESSION_END = booleanPreferencesKey("auto_snapshot_session_end")
        val BIOMETRIC_UNLOCK_ENABLED = booleanPreferencesKey("biometric_unlock_enabled")
        val LOCK_ON_APP_SWITCH = booleanPreferencesKey("lock_on_app_switch")
        val LOCK_SELECTED_PROJECTS_ONLY = booleanPreferencesKey("lock_selected_projects_only")
        val HIDE_IN_RECENTS = booleanPreferencesKey("hide_in_recents")
        val ENCRYPTED_CREDENTIAL_VERIFIER = stringPreferencesKey("encrypted_credential_verifier")
        val FAILED_LOCK_ATTEMPTS = intPreferencesKey("failed_lock_attempts")
        val LOCKOUT_UNTIL_MS = longPreferencesKey("lockout_until_ms")
        val BACKUP_REMINDER_FREQ = stringPreferencesKey("backup_reminder_freq")
        val LAST_BACKUP_AT = longPreferencesKey("last_backup_at")
        val LAST_BACKUP_SIZE_BYTES = longPreferencesKey("last_backup_size_bytes")
        val BACKUP_REMINDER_DISMISSED_AT = longPreferencesKey("backup_reminder_dismissed_at")
        val EDITOR_MINIMAP_ENABLED = booleanPreferencesKey("editor_minimap_enabled")
        val EDITOR_SPLIT_PREVIEW_ENABLED = booleanPreferencesKey("editor_split_preview_enabled")
        val RECENT_EDITOR_SESSIONS = stringPreferencesKey("recent_editor_sessions")
        val PERFORMANCE_MODE = stringPreferencesKey("performance_mode")
        val ANIMATION_SPEED = stringPreferencesKey("animation_speed")
        val HAPTIC_FEEDBACK_ENABLED = booleanPreferencesKey("haptic_feedback_enabled")

        // UX Pass 2 Keys
        val DYNAMIC_COLOR_ENABLED = booleanPreferencesKey("dynamic_color_enabled")
        val CUSTOM_PRIMARY_HEX = stringPreferencesKey("custom_primary_hex")
        val CUSTOM_SECONDARY_HEX = stringPreferencesKey("custom_secondary_hex")
        val SURFACE_TONE_PRESET = stringPreferencesKey("surface_tone_preset")
        val CONTRAST_LEVEL = stringPreferencesKey("contrast_level")
        val TINTED_SURFACES = booleanPreferencesKey("tinted_surfaces")
        val PER_SECTION_ACCENTS = booleanPreferencesKey("per_section_accents")
        val CARD_CORNER_RADIUS_DP = floatPreferencesKey("card_corner_radius_dp")
        val CARD_STYLE = stringPreferencesKey("card_style")
        val BUTTON_SHAPE = stringPreferencesKey("button_shape")
        val SHADOW_INTENSITY = floatPreferencesKey("shadow_intensity")
        val SHADOW_SOFTNESS = floatPreferencesKey("shadow_softness")
        val HIGHLIGHT_STRENGTH = floatPreferencesKey("highlight_strength")
        val DENSITY = stringPreferencesKey("density")
        val FONT_WEIGHT_OPTION = stringPreferencesKey("font_weight_option")
        val LINE_SPACING_MULTIPLIER = floatPreferencesKey("line_spacing_multiplier")
        val LETTER_SPACING_SP = floatPreferencesKey("letter_spacing_sp")
        val BACKGROUND_MODE = stringPreferencesKey("background_mode")
        val GRADIENT_START_HEX = stringPreferencesKey("gradient_start_hex")
        val GRADIENT_END_HEX = stringPreferencesKey("gradient_end_hex")
        val GRADIENT_ANGLE_DEG = floatPreferencesKey("gradient_angle_deg")
        val CUSTOM_BG_IMAGE_PATH = stringPreferencesKey("custom_bg_image_path")
        val BG_BLUR_RADIUS = floatPreferencesKey("bg_blur_radius")
        val BG_DIM_ALPHA = floatPreferencesKey("bg_dim_alpha")
        val BG_PARALLAX_ENABLED = booleanPreferencesKey("bg_parallax_enabled")
        val ICON_STYLE_MODE = stringPreferencesKey("icon_style_mode")
        val CUSTOM_THEME_PRESETS_JSON = stringPreferencesKey("custom_theme_presets_json")

        val PROJECT_CARD_SIZE = stringPreferencesKey("project_card_size")
        val SHOW_PROJECT_SIZE = booleanPreferencesKey("show_project_size")
        val SHOW_PROJECT_CATEGORY = booleanPreferencesKey("show_project_category")
        val SHOW_PROJECT_LAST_OPENED = booleanPreferencesKey("show_project_last_opened")
        val GROUP_PROJECTS_BY_CATEGORY = booleanPreferencesKey("group_projects_by_category")
        val REMEMBER_PROJECTS_SCROLL = booleanPreferencesKey("remember_projects_scroll")

        val DEFAULT_FULL_SCREEN = booleanPreferencesKey("default_full_screen")
        val DEFAULT_ORIENTATION = stringPreferencesKey("default_orientation")
        val DEFAULT_KEEP_SCREEN_ON = booleanPreferencesKey("default_keep_screen_on")
        val DEFAULT_EXTERNAL_LINK_POLICY = stringPreferencesKey("default_external_link_policy")
        val RUNNER_BACK_BEHAVIOR = stringPreferencesKey("runner_back_behavior")
        val RUNNER_CONFIRM_BEFORE_EXIT = booleanPreferencesKey("runner_confirm_before_exit")
        val RUNNER_LOADING_STYLE = stringPreferencesKey("runner_loading_style")

        val SHOW_HOME_GREETING = booleanPreferencesKey("show_home_greeting")
        val HOME_ITEMS_LIMIT = intPreferencesKey("home_items_limit")
        val HOME_SECTION_ORDER = stringPreferencesKey("home_section_order")
        val HIDDEN_HOME_SECTIONS = stringPreferencesKey("hidden_home_sections")
        val NAV_BAR_STYLE = stringPreferencesKey("nav_bar_style")
        val NAV_LABEL_MODE = stringPreferencesKey("nav_label_mode")
        val FAB_VISIBILITY = stringPreferencesKey("fab_visibility")
        val FAB_POSITION = stringPreferencesKey("fab_position")

        val EDITOR_AUTO_SAVE_DELAY_MS = intPreferencesKey("editor_auto_save_delay_ms")
        val EDITOR_FORMAT_ON_SAVE = booleanPreferencesKey("editor_format_on_save")
        val EDITOR_AUTO_CLOSE_BRACKETS = booleanPreferencesKey("editor_auto_close_brackets")
        val EDITOR_SHOW_SYMBOL_BAR = booleanPreferencesKey("editor_show_symbol_bar")
        val EDITOR_CUSTOM_SYMBOLS = stringPreferencesKey("editor_custom_symbols")
        val EDITOR_DEFAULT_VIEW = stringPreferencesKey("editor_default_view")

        val TRANSITION_STYLE = stringPreferencesKey("transition_style")
        val BOUNCE_STRENGTH = floatPreferencesKey("bounce_strength")
        val HAPTIC_STRENGTH = floatPreferencesKey("haptic_strength")
        val HAPTIC_ON_TAB_CHANGE = booleanPreferencesKey("haptic_on_tab_change")

        val SERVER_MAX_LOGS = intPreferencesKey("server_max_logs")
        val SERVER_SHOW_NOTIFICATION_ACTIONS = booleanPreferencesKey("server_show_notification_actions")
        val AUTO_CLEAR_CLIPBOARD_MINUTES = intPreferencesKey("auto_clear_clipboard_minutes")
        val BLOCK_SCREENSHOTS_IN_APPS = booleanPreferencesKey("block_screenshots_in_apps")
        val TRASH_RETENTION_DAYS = intPreferencesKey("trash_retention_days")
        val APP_LANGUAGE = stringPreferencesKey("app_language")
        val DATE_FORMAT_STYLE = stringPreferencesKey("date_format_style")
        val STORAGE_UNIT_MODE = stringPreferencesKey("storage_unit_mode")
    }

    val preferencesFlow: Flow<WebNestPreferences> = context.dataStore.data.map { prefs ->
        val legacyWallpaper = prefs[Keys.WALLPAPER_PRESET]?.let {
            runCatching { WallpaperPreset.valueOf(it) }.getOrNull()
        } ?: WallpaperPreset.OBSIDIAN_MINIMAL

        val derivedBackgroundMode = prefs[Keys.BACKGROUND_MODE]?.let {
            runCatching { BackgroundMode.valueOf(it) }.getOrNull()
        } ?: when (legacyWallpaper) {
            WallpaperPreset.OBSIDIAN_MINIMAL -> BackgroundMode.SOLID
            WallpaperPreset.CYBER_GRID -> BackgroundMode.SUBTLE_GRID
            WallpaperPreset.MATRIX_DOTS -> BackgroundMode.DOT_GRID
            WallpaperPreset.AURORA_NEBULA -> BackgroundMode.SOFT_TINT
        }

        WebNestPreferences(
            themeMode = prefs[Keys.THEME_MODE]?.let { runCatching { ThemeMode.valueOf(it) }.getOrNull() } ?: ThemeMode.SYSTEM,
            surfaceStyle = prefs[Keys.SURFACE_STYLE]?.let { runCatching { SurfaceThemeStyle.valueOf(it) }.getOrNull() } ?: SurfaceThemeStyle.STUDIO,
            accentPreset = prefs[Keys.ACCENT_PRESET]?.let { runCatching { AccentPreset.valueOf(it) }.getOrNull() } ?: AccentPreset.INDIGO,
            typographyPreset = prefs[Keys.TYPOGRAPHY_PRESET]?.let { runCatching { TypographyPreset.valueOf(it) }.getOrNull() } ?: TypographyPreset.CLEAN_GEOMETRIC,
            pureAmoled = prefs[Keys.PURE_AMOLED] ?: false,
            fontScale = (prefs[Keys.FONT_SCALE] ?: 1.0f).coerceIn(0.85f, 1.25f),
            wallpaperPreset = legacyWallpaper,
            launcherLayoutMode = prefs[Keys.LAUNCHER_LAYOUT]?.let { runCatching { LauncherLayoutMode.valueOf(it) }.getOrNull() } ?: LauncherLayoutMode.APP_GRID,
            gridColumns = (prefs[Keys.GRID_COLUMNS] ?: 3).coerceIn(2, 5),
            iconShape = prefs[Keys.ICON_SHAPE]?.let { runCatching { AppIconShape.valueOf(it) }.getOrNull() } ?: AppIconShape.SQUIRCLE,
            iconSize = prefs[Keys.ICON_SIZE]?.let { runCatching { AppIconSize.valueOf(it) }.getOrNull() } ?: AppIconSize.STANDARD,
            animationPreference = prefs[Keys.ANIMATION_PREF]?.let { runCatching { AnimationPreference.valueOf(it) }.getOrNull() } ?: AnimationPreference.SMOOTH,
            showQuickDock = prefs[Keys.SHOW_QUICK_DOCK] ?: true,
            showAppBadges = prefs[Keys.SHOW_APP_BADGES] ?: true,
            strictOfflineSandbox = prefs[Keys.STRICT_OFFLINE] ?: true,
            defaultEnableJs = prefs[Keys.DEFAULT_JS] ?: true,
            defaultEnableDomStorage = prefs[Keys.DEFAULT_DOM_STORAGE] ?: true,
            showFloatingHudInApps = prefs[Keys.SHOW_FLOATING_HUD] ?: false,
            serverPort = (prefs[Keys.SERVER_PORT] ?: 8080).coerceIn(1024, 65535),
            serverAllowLan = prefs[Keys.SERVER_ALLOW_LAN] ?: false,
            serverAutoStart = prefs[Keys.SERVER_AUTO_START] ?: false,
            appLockEnabled = prefs[Keys.APP_LOCK_ENABLED] ?: false,
            lockMethod = prefs[Keys.LOCK_METHOD]?.let { runCatching { LockMethod.valueOf(it) }.getOrNull() } ?: LockMethod.PIN,
            credentialHash = prefs[Keys.CREDENTIAL_HASH] ?: "",
            autoLockTimeout = prefs[Keys.AUTO_LOCK_TIMEOUT]?.let { runCatching { AutoLockTimeout.valueOf(it) }.getOrNull() } ?: AutoLockTimeout.ONE_MINUTE,
            protectSettingsScreen = prefs[Keys.PROTECT_SETTINGS] ?: true,
            editorTheme = prefs[Keys.EDITOR_THEME]?.let { runCatching { EditorThemePreset.valueOf(it) }.getOrNull() } ?: EditorThemePreset.AUTO,
            editorFontSizeSp = (prefs[Keys.EDITOR_FONT_SIZE] ?: 14f).coerceIn(10f, 26f),
            editorFontFamily = prefs[Keys.EDITOR_FONT_FAMILY]?.let { runCatching { EditorFontPreset.valueOf(it) }.getOrNull() } ?: EditorFontPreset.JETBRAINS_MONO,
            editorTabSize = if ((prefs[Keys.EDITOR_TAB_SIZE] ?: 2) == 4) 4 else 2,
            editorWordWrap = prefs[Keys.EDITOR_WORD_WRAP] ?: true,
            editorAutoSave = prefs[Keys.EDITOR_AUTO_SAVE] ?: true,
            editorLineNumbers = prefs[Keys.EDITOR_LINE_NUMBERS] ?: true,
            editorLigatures = prefs[Keys.EDITOR_LIGATURES] ?: false,
            liveReloadEnabled = prefs[Keys.LIVE_RELOAD] ?: true,
            serverCorsEnabled = prefs[Keys.SERVER_CORS_ENABLED] ?: true,
            serverCustom404Html = prefs[Keys.SERVER_CUSTOM_404_HTML] ?: "",
            serverAutoStopMinutes = prefs[Keys.SERVER_AUTO_STOP_MINUTES] ?: 0,
            serverWifiPinEnabled = prefs[Keys.SERVER_WIFI_PIN_ENABLED] ?: false,
            serverWifiPin = prefs[Keys.SERVER_WIFI_PIN] ?: "",
            serverRemoteConsole = prefs[Keys.SERVER_REMOTE_CONSOLE] ?: false,
            shareOnlineProvider = prefs[Keys.SHARE_ONLINE_PROVIDER]
                ?.let { runCatching { TunnelProvider.valueOf(it) }.getOrNull() }
                ?: TunnelProvider.AUTO,
            shareOnlineAutoOffMinutes = prefs[Keys.SHARE_ONLINE_AUTO_OFF_MINUTES] ?: 60,
            shareOnlinePasswordEnabled = prefs[Keys.SHARE_ONLINE_PASSWORD_ENABLED] ?: false,
            shareOnlinePassword = prefs[Keys.SHARE_ONLINE_PASSWORD] ?: "",
            shareOnlineWarningAccepted = prefs[Keys.SHARE_ONLINE_WARNING_ACCEPTED] ?: false,
            versionHistoryLimit = (prefs[Keys.VERSION_HISTORY_LIMIT] ?: 20).coerceAtLeast(0),
            autoSnapshotOnSessionEnd = prefs[Keys.AUTO_SNAPSHOT_SESSION_END] ?: false,
            biometricUnlockEnabled = prefs[Keys.BIOMETRIC_UNLOCK_ENABLED] ?: false,
            lockOnAppSwitch = prefs[Keys.LOCK_ON_APP_SWITCH] ?: true,
            lockSelectedProjectsOnly = prefs[Keys.LOCK_SELECTED_PROJECTS_ONLY] ?: false,
            hideInRecents = prefs[Keys.HIDE_IN_RECENTS] ?: false,
            encryptedCredentialVerifier = prefs[Keys.ENCRYPTED_CREDENTIAL_VERIFIER] ?: "",
            failedLockAttempts = (prefs[Keys.FAILED_LOCK_ATTEMPTS] ?: 0).coerceAtLeast(0),
            lockoutUntilMs = (prefs[Keys.LOCKOUT_UNTIL_MS] ?: 0L).coerceAtLeast(0L),
            backupReminderFrequency = prefs[Keys.BACKUP_REMINDER_FREQ]
                ?.let { runCatching { BackupReminderFrequency.valueOf(it) }.getOrNull() }
                ?: BackupReminderFrequency.OFF,
            lastBackupAt = (prefs[Keys.LAST_BACKUP_AT] ?: 0L).coerceAtLeast(0L),
            lastBackupSizeBytes = (prefs[Keys.LAST_BACKUP_SIZE_BYTES] ?: 0L).coerceAtLeast(0L),
            backupReminderDismissedAt = (prefs[Keys.BACKUP_REMINDER_DISMISSED_AT] ?: 0L).coerceAtLeast(0L),
            editorMinimapEnabled = prefs[Keys.EDITOR_MINIMAP_ENABLED] ?: false,
            editorSplitPreviewEnabled = prefs[Keys.EDITOR_SPLIT_PREVIEW_ENABLED] ?: false,
            recentEditorSessions = decodeRecentEditorSessions(prefs[Keys.RECENT_EDITOR_SESSIONS]),
            performanceMode = prefs[Keys.PERFORMANCE_MODE]
                ?.let { runCatching { PerformanceMode.valueOf(it) }.getOrNull() }
                ?: PerformanceMode.BALANCED,
            animationSpeed = prefs[Keys.ANIMATION_SPEED]
                ?.let { runCatching { AnimationSpeed.valueOf(it) }.getOrNull() }
                ?: AnimationSpeed.fromLegacy(
                    prefs[Keys.ANIMATION_PREF]?.let { runCatching { AnimationPreference.valueOf(it) }.getOrNull() }
                        ?: AnimationPreference.SMOOTH
                ),
            hapticFeedbackEnabled = prefs[Keys.HAPTIC_FEEDBACK_ENABLED] ?: true,

            // UX Pass 2
            dynamicColorEnabled = prefs[Keys.DYNAMIC_COLOR_ENABLED] ?: false,
            customPrimaryHex = prefs[Keys.CUSTOM_PRIMARY_HEX] ?: "",
            customSecondaryHex = prefs[Keys.CUSTOM_SECONDARY_HEX] ?: "",
            surfaceTonePreset = prefs[Keys.SURFACE_TONE_PRESET]?.let { runCatching { SurfaceTonePreset.valueOf(it) }.getOrNull() }
                ?: SurfaceTonePreset.SOFT_CLAY,
            contrastLevel = prefs[Keys.CONTRAST_LEVEL]?.let { runCatching { ContrastLevel.valueOf(it) }.getOrNull() }
                ?: ContrastLevel.NORMAL,
            tintedSurfaces = prefs[Keys.TINTED_SURFACES] ?: false,
            perSectionAccents = prefs[Keys.PER_SECTION_ACCENTS] ?: true,
            cardCornerRadiusDp = (prefs[Keys.CARD_CORNER_RADIUS_DP] ?: 24f).coerceIn(8f, 32f),
            cardStyle = prefs[Keys.CARD_STYLE]?.let { runCatching { ClayCardStyle.valueOf(it) }.getOrNull() }
                ?: ClayCardStyle.RAISED_CLAY,
            buttonShape = prefs[Keys.BUTTON_SHAPE]?.let { runCatching { ClayButtonShape.valueOf(it) }.getOrNull() }
                ?: ClayButtonShape.PILL,
            shadowIntensity = (prefs[Keys.SHADOW_INTENSITY] ?: 1.0f).coerceIn(0f, 1.5f),
            shadowSoftness = (prefs[Keys.SHADOW_SOFTNESS] ?: 1.0f).coerceIn(0.5f, 1.5f),
            highlightStrength = (prefs[Keys.HIGHLIGHT_STRENGTH] ?: 1.0f).coerceIn(0f, 1.5f),
            density = prefs[Keys.DENSITY]?.let { runCatching { ClayDensity.valueOf(it) }.getOrNull() }
                ?: ClayDensity.COMFORTABLE,
            fontWeightOption = prefs[Keys.FONT_WEIGHT_OPTION]?.let { runCatching { FontWeightOption.valueOf(it) }.getOrNull() }
                ?: FontWeightOption.REGULAR,
            lineSpacingMultiplier = (prefs[Keys.LINE_SPACING_MULTIPLIER] ?: 1.0f).coerceIn(0.95f, 1.4f),
            letterSpacingSp = (prefs[Keys.LETTER_SPACING_SP] ?: 0f).coerceIn(-0.5f, 1.5f),
            backgroundMode = derivedBackgroundMode,
            gradientStartHex = prefs[Keys.GRADIENT_START_HEX]?.takeIf { it.isNotBlank() } ?: "#EAE6F8",
            gradientEndHex = prefs[Keys.GRADIENT_END_HEX]?.takeIf { it.isNotBlank() } ?: "#F2EFE9",
            gradientAngleDeg = (prefs[Keys.GRADIENT_ANGLE_DEG] ?: 135f).coerceIn(0f, 360f),
            customBgImagePath = prefs[Keys.CUSTOM_BG_IMAGE_PATH] ?: "",
            bgBlurRadius = (prefs[Keys.BG_BLUR_RADIUS] ?: 0f).coerceIn(0f, 25f),
            bgDimAlpha = (prefs[Keys.BG_DIM_ALPHA] ?: 0.15f).coerceIn(0f, 0.85f),
            bgParallaxEnabled = prefs[Keys.BG_PARALLAX_ENABLED] ?: true,
            iconStyleMode = prefs[Keys.ICON_STYLE_MODE]?.let { runCatching { IconStyleMode.valueOf(it) }.getOrNull() }
                ?: IconStyleMode.FILLED,
            customThemePresetsJson = prefs[Keys.CUSTOM_THEME_PRESETS_JSON] ?: "[]",

            projectCardSize = prefs[Keys.PROJECT_CARD_SIZE]?.let { runCatching { ProjectCardSize.valueOf(it) }.getOrNull() }
                ?: ProjectCardSize.MEDIUM,
            showProjectSize = prefs[Keys.SHOW_PROJECT_SIZE] ?: true,
            showProjectCategory = prefs[Keys.SHOW_PROJECT_CATEGORY] ?: true,
            showProjectLastOpened = prefs[Keys.SHOW_PROJECT_LAST_OPENED] ?: true,
            groupProjectsByCategory = prefs[Keys.GROUP_PROJECTS_BY_CATEGORY] ?: false,
            rememberProjectsScroll = prefs[Keys.REMEMBER_PROJECTS_SCROLL] ?: true,

            defaultFullScreen = prefs[Keys.DEFAULT_FULL_SCREEN] ?: false,
            defaultOrientation = prefs[Keys.DEFAULT_ORIENTATION]?.let { runCatching { ProjectOrientation.valueOf(it) }.getOrNull() }
                ?: ProjectOrientation.UNLOCKED,
            defaultKeepScreenOn = prefs[Keys.DEFAULT_KEEP_SCREEN_ON] ?: false,
            defaultExternalLinkPolicy = prefs[Keys.DEFAULT_EXTERNAL_LINK_POLICY]?.let { runCatching { ExternalLinkPolicy.valueOf(it) }.getOrNull() }
                ?: ExternalLinkPolicy.ASK,
            runnerBackBehavior = prefs[Keys.RUNNER_BACK_BEHAVIOR]?.let { runCatching { RunnerBackBehavior.valueOf(it) }.getOrNull() }
                ?: RunnerBackBehavior.WEB_BACK_OR_EXIT,
            runnerConfirmBeforeExit = prefs[Keys.RUNNER_CONFIRM_BEFORE_EXIT] ?: false,
            runnerLoadingStyle = prefs[Keys.RUNNER_LOADING_STYLE]?.let { runCatching { RunnerLoadingStyle.valueOf(it) }.getOrNull() }
                ?: RunnerLoadingStyle.SPINNER,

            showHomeGreeting = prefs[Keys.SHOW_HOME_GREETING] ?: true,
            homeItemsLimit = (prefs[Keys.HOME_ITEMS_LIMIT] ?: 6).coerceIn(3, 12),
            homeSectionOrder = prefs[Keys.HOME_SECTION_ORDER]?.takeIf { it.isNotBlank() }
                ?: "CONTINUE,STATS,QUICK_ACTIONS,RECENT,FAVORITES,RECENTLY_IMPORTED",
            hiddenHomeSections = prefs[Keys.HIDDEN_HOME_SECTIONS] ?: "",
            navBarStyle = prefs[Keys.NAV_BAR_STYLE]?.let { runCatching { NavBarStyle.valueOf(it) }.getOrNull() }
                ?: NavBarStyle.FLOATING_CLAY,
            navLabelMode = prefs[Keys.NAV_LABEL_MODE]?.let { runCatching { NavLabelMode.valueOf(it) }.getOrNull() }
                ?: NavLabelMode.ALWAYS,
            fabVisibility = prefs[Keys.FAB_VISIBILITY]?.let { runCatching { FabVisibilityMode.valueOf(it) }.getOrNull() }
                ?: FabVisibilityMode.ALWAYS_ON_HOME_PROJECTS,
            fabPosition = prefs[Keys.FAB_POSITION]?.let { runCatching { FabPositionMode.valueOf(it) }.getOrNull() }
                ?: FabPositionMode.BOTTOM_RIGHT,

            editorAutoSaveDelayMs = (prefs[Keys.EDITOR_AUTO_SAVE_DELAY_MS] ?: 1500).coerceIn(500, 5000),
            editorFormatOnSave = prefs[Keys.EDITOR_FORMAT_ON_SAVE] ?: false,
            editorAutoCloseBrackets = prefs[Keys.EDITOR_AUTO_CLOSE_BRACKETS] ?: true,
            editorShowSymbolBar = prefs[Keys.EDITOR_SHOW_SYMBOL_BAR] ?: true,
            editorCustomSymbols = prefs[Keys.EDITOR_CUSTOM_SYMBOLS]?.takeIf { it.isNotBlank() }
                ?: "< > / = \" ' { } ( ) [ ] ; : # . , ! & |",
            editorDefaultView = prefs[Keys.EDITOR_DEFAULT_VIEW]?.let { runCatching { EditorDefaultView.valueOf(it) }.getOrNull() }
                ?: EditorDefaultView.CODE,

            transitionStyle = prefs[Keys.TRANSITION_STYLE]?.let { runCatching { TransitionStyle.valueOf(it) }.getOrNull() }
                ?: TransitionStyle.SLIDE,
            bounceStrength = (prefs[Keys.BOUNCE_STRENGTH] ?: 1.0f).coerceIn(0f, 1.5f),
            hapticStrength = (prefs[Keys.HAPTIC_STRENGTH] ?: 1.0f).coerceIn(0.25f, 1.5f),
            hapticOnTabChange = prefs[Keys.HAPTIC_ON_TAB_CHANGE] ?: true,

            serverMaxLogs = (prefs[Keys.SERVER_MAX_LOGS] ?: 500).coerceIn(50, 2000),
            serverShowNotificationActions = prefs[Keys.SERVER_SHOW_NOTIFICATION_ACTIONS] ?: true,
            autoClearClipboardMinutes = (prefs[Keys.AUTO_CLEAR_CLIPBOARD_MINUTES] ?: 0).coerceIn(0, 60),
            blockScreenshotsInApps = prefs[Keys.BLOCK_SCREENSHOTS_IN_APPS] ?: false,
            trashRetentionDays = (prefs[Keys.TRASH_RETENTION_DAYS] ?: 30).coerceIn(1, 90),
            appLanguage = prefs[Keys.APP_LANGUAGE]?.let { runCatching { AppLanguage.valueOf(it) }.getOrNull() }
                ?: AppLanguage.EN,
            dateFormatStyle = prefs[Keys.DATE_FORMAT_STYLE]?.let { runCatching { DateFormatStyle.valueOf(it) }.getOrNull() }
                ?: DateFormatStyle.RELATIVE,
            storageUnitMode = prefs[Keys.STORAGE_UNIT_MODE]?.let { runCatching { StorageUnitMode.valueOf(it) }.getOrNull() }
                ?: StorageUnitMode.AUTO
        )
    }

    suspend fun setThemeMode(mode: ThemeMode) {
        context.dataStore.edit { it[Keys.THEME_MODE] = mode.name }
    }

    suspend fun setSurfaceStyle(style: SurfaceThemeStyle) {
        context.dataStore.edit {
            it[Keys.SURFACE_STYLE] = style.name
            it[Keys.PURE_AMOLED] = (style == SurfaceThemeStyle.AMOLED)
        }
    }

    suspend fun setAccentPreset(preset: AccentPreset) {
        context.dataStore.edit {
            it[Keys.ACCENT_PRESET] = preset.name
            it[Keys.CUSTOM_PRIMARY_HEX] = ""
        }
    }

    suspend fun setTypographyPreset(preset: TypographyPreset) {
        context.dataStore.edit { it[Keys.TYPOGRAPHY_PRESET] = preset.name }
    }

    suspend fun setPureAmoled(enabled: Boolean) {
        context.dataStore.edit { it[Keys.PURE_AMOLED] = enabled }
    }

    suspend fun setFontScale(scale: Float) {
        context.dataStore.edit { it[Keys.FONT_SCALE] = scale.coerceIn(0.85f, 1.25f) }
    }

    suspend fun setWallpaperPreset(preset: WallpaperPreset) {
        context.dataStore.edit {
            it[Keys.WALLPAPER_PRESET] = preset.name
            it[Keys.BACKGROUND_MODE] = when (preset) {
                WallpaperPreset.OBSIDIAN_MINIMAL -> BackgroundMode.SOLID.name
                WallpaperPreset.CYBER_GRID -> BackgroundMode.SUBTLE_GRID.name
                WallpaperPreset.MATRIX_DOTS -> BackgroundMode.DOT_GRID.name
                WallpaperPreset.AURORA_NEBULA -> BackgroundMode.SOFT_TINT.name
            }
        }
    }

    suspend fun setLauncherLayout(mode: LauncherLayoutMode) {
        context.dataStore.edit { it[Keys.LAUNCHER_LAYOUT] = mode.name }
    }

    suspend fun setGridColumns(columns: Int) {
        context.dataStore.edit { it[Keys.GRID_COLUMNS] = columns.coerceIn(2, 5) }
    }

    suspend fun setIconShape(shape: AppIconShape) {
        context.dataStore.edit { it[Keys.ICON_SHAPE] = shape.name }
    }

    suspend fun setIconSize(size: AppIconSize) {
        context.dataStore.edit { it[Keys.ICON_SIZE] = size.name }
    }

    suspend fun setAnimationPreference(pref: AnimationPreference) {
        context.dataStore.edit {
            it[Keys.ANIMATION_PREF] = pref.name
            it[Keys.ANIMATION_SPEED] = AnimationSpeed.fromLegacy(pref).name
        }
    }

    suspend fun setPerformanceMode(mode: PerformanceMode) {
        context.dataStore.edit { it[Keys.PERFORMANCE_MODE] = mode.name }
    }

    suspend fun setAnimationSpeed(speed: AnimationSpeed) {
        context.dataStore.edit {
            it[Keys.ANIMATION_SPEED] = speed.name
            it[Keys.ANIMATION_PREF] = when (speed) {
                AnimationSpeed.OFF -> AnimationPreference.REDUCED.name
                AnimationSpeed.REDUCED -> AnimationPreference.SNAPPY.name
                AnimationSpeed.NORMAL, AnimationSpeed.EXPRESSIVE -> AnimationPreference.SMOOTH.name
            }
        }
    }

    suspend fun setHapticFeedbackEnabled(enabled: Boolean) {
        context.dataStore.edit { it[Keys.HAPTIC_FEEDBACK_ENABLED] = enabled }
    }

    suspend fun setShowQuickDock(show: Boolean) {
        context.dataStore.edit { it[Keys.SHOW_QUICK_DOCK] = show }
    }

    suspend fun setShowAppBadges(show: Boolean) {
        context.dataStore.edit { it[Keys.SHOW_APP_BADGES] = show }
    }

    suspend fun setStrictOfflineSandbox(strict: Boolean) {
        context.dataStore.edit { it[Keys.STRICT_OFFLINE] = strict }
    }

    suspend fun setDefaultEnableJs(enabled: Boolean) {
        context.dataStore.edit { it[Keys.DEFAULT_JS] = enabled }
    }

    suspend fun setDefaultEnableDomStorage(enabled: Boolean) {
        context.dataStore.edit { it[Keys.DEFAULT_DOM_STORAGE] = enabled }
    }

    suspend fun setShowFloatingHud(show: Boolean) {
        context.dataStore.edit { it[Keys.SHOW_FLOATING_HUD] = show }
    }

    suspend fun setServerPort(port: Int) {
        context.dataStore.edit { it[Keys.SERVER_PORT] = port.coerceIn(1024, 65535) }
    }

    suspend fun setServerAllowLan(allow: Boolean) {
        context.dataStore.edit { it[Keys.SERVER_ALLOW_LAN] = allow }
    }

    suspend fun setServerAutoStart(auto: Boolean) {
        context.dataStore.edit { it[Keys.SERVER_AUTO_START] = auto }
    }

    suspend fun configureAppLock(enabled: Boolean, method: LockMethod, sealedVerifier: String?) {
        context.dataStore.edit { prefs ->
            prefs[Keys.APP_LOCK_ENABLED] = enabled
            prefs[Keys.LOCK_METHOD] = method.name
            if (!sealedVerifier.isNullOrBlank()) {
                prefs[Keys.ENCRYPTED_CREDENTIAL_VERIFIER] = sealedVerifier
                prefs[Keys.CREDENTIAL_HASH] = ""
                prefs[Keys.FAILED_LOCK_ATTEMPTS] = 0
                prefs[Keys.LOCKOUT_UNTIL_MS] = 0L
            }
        }
    }

    suspend fun setAutoLockTimeout(timeout: AutoLockTimeout) {
        context.dataStore.edit { it[Keys.AUTO_LOCK_TIMEOUT] = timeout.name }
    }

    suspend fun setProtectSettingsScreen(protect: Boolean) {
        context.dataStore.edit { it[Keys.PROTECT_SETTINGS] = protect }
    }

    suspend fun disableAppLock() {
        context.dataStore.edit { prefs ->
            prefs[Keys.APP_LOCK_ENABLED] = false
            prefs[Keys.FAILED_LOCK_ATTEMPTS] = 0
            prefs[Keys.LOCKOUT_UNTIL_MS] = 0L
        }
    }

    suspend fun resetAppLockCredentials() {
        context.dataStore.edit { prefs ->
            prefs[Keys.APP_LOCK_ENABLED] = false
            prefs[Keys.BIOMETRIC_UNLOCK_ENABLED] = false
            prefs[Keys.ENCRYPTED_CREDENTIAL_VERIFIER] = ""
            prefs[Keys.CREDENTIAL_HASH] = ""
            prefs[Keys.FAILED_LOCK_ATTEMPTS] = 0
            prefs[Keys.LOCKOUT_UNTIL_MS] = 0L
        }
    }

    suspend fun setEditorTheme(preset: EditorThemePreset) {
        context.dataStore.edit { it[Keys.EDITOR_THEME] = preset.name }
    }

    suspend fun setEditorFontSize(sizeSp: Float) {
        context.dataStore.edit { it[Keys.EDITOR_FONT_SIZE] = sizeSp.coerceIn(10f, 26f) }
    }

    suspend fun setEditorFontFamily(preset: EditorFontPreset) {
        context.dataStore.edit { it[Keys.EDITOR_FONT_FAMILY] = preset.name }
    }

    suspend fun setEditorTabSize(tabSize: Int) {
        context.dataStore.edit { it[Keys.EDITOR_TAB_SIZE] = if (tabSize == 4) 4 else 2 }
    }

    suspend fun setEditorWordWrap(enabled: Boolean) {
        context.dataStore.edit { it[Keys.EDITOR_WORD_WRAP] = enabled }
    }

    suspend fun setEditorAutoSave(enabled: Boolean) {
        context.dataStore.edit { it[Keys.EDITOR_AUTO_SAVE] = enabled }
    }

    suspend fun setEditorLineNumbers(enabled: Boolean) {
        context.dataStore.edit { it[Keys.EDITOR_LINE_NUMBERS] = enabled }
    }

    suspend fun setEditorLigatures(enabled: Boolean) {
        context.dataStore.edit { it[Keys.EDITOR_LIGATURES] = enabled }
    }

    suspend fun setLiveReloadEnabled(enabled: Boolean) {
        context.dataStore.edit { it[Keys.LIVE_RELOAD] = enabled }
    }

    suspend fun setEditorMinimapEnabled(enabled: Boolean) {
        context.dataStore.edit { it[Keys.EDITOR_MINIMAP_ENABLED] = enabled }
    }

    suspend fun setEditorSplitPreviewEnabled(enabled: Boolean) {
        context.dataStore.edit { it[Keys.EDITOR_SPLIT_PREVIEW_ENABLED] = enabled }
    }

    suspend fun recordRecentEditorSession(item: EditorRecentItem) {
        context.dataStore.edit { prefs ->
            val current = decodeRecentEditorSessions(prefs[Keys.RECENT_EDITOR_SESSIONS]).toMutableList()
            current.removeAll { it.id == item.id }
            current.add(0, item)
            val trimmed = current.take(15)
            prefs[Keys.RECENT_EDITOR_SESSIONS] = encodeRecentEditorSessions(trimmed)
        }
    }

    suspend fun clearRecentEditorSessions() {
        context.dataStore.edit { it[Keys.RECENT_EDITOR_SESSIONS] = "[]" }
    }

    suspend fun setServerCorsEnabled(enabled: Boolean) {
        context.dataStore.edit { it[Keys.SERVER_CORS_ENABLED] = enabled }
    }

    suspend fun setServerCustom404Html(html: String) {
        context.dataStore.edit { it[Keys.SERVER_CUSTOM_404_HTML] = html }
    }

    suspend fun setServerAutoStopMinutes(minutes: Int) {
        context.dataStore.edit { it[Keys.SERVER_AUTO_STOP_MINUTES] = minutes.coerceAtLeast(0) }
    }

    suspend fun setServerWifiPinEnabled(enabled: Boolean) {
        context.dataStore.edit { it[Keys.SERVER_WIFI_PIN_ENABLED] = enabled }
    }

    suspend fun setServerWifiPin(pin: String) {
        context.dataStore.edit { it[Keys.SERVER_WIFI_PIN] = pin.trim() }
    }

    suspend fun setServerRemoteConsole(enabled: Boolean) {
        context.dataStore.edit { it[Keys.SERVER_REMOTE_CONSOLE] = enabled }
    }

    suspend fun setShareOnlineProvider(provider: TunnelProvider) {
        context.dataStore.edit { it[Keys.SHARE_ONLINE_PROVIDER] = provider.name }
    }

    suspend fun setShareOnlineAutoOffMinutes(minutes: Int) {
        context.dataStore.edit { it[Keys.SHARE_ONLINE_AUTO_OFF_MINUTES] = minutes.coerceAtLeast(0) }
    }

    suspend fun setShareOnlinePasswordEnabled(enabled: Boolean) {
        context.dataStore.edit { it[Keys.SHARE_ONLINE_PASSWORD_ENABLED] = enabled }
    }

    suspend fun setShareOnlinePassword(password: String) {
        context.dataStore.edit { it[Keys.SHARE_ONLINE_PASSWORD] = password }
    }

    suspend fun setShareOnlineWarningAccepted(accepted: Boolean) {
        context.dataStore.edit { it[Keys.SHARE_ONLINE_WARNING_ACCEPTED] = accepted }
    }

    suspend fun setVersionHistoryLimit(limit: Int) {
        context.dataStore.edit { it[Keys.VERSION_HISTORY_LIMIT] = limit.coerceAtLeast(0) }
    }

    suspend fun setAutoSnapshotOnSessionEnd(enabled: Boolean) {
        context.dataStore.edit { it[Keys.AUTO_SNAPSHOT_SESSION_END] = enabled }
    }

    suspend fun setBiometricUnlockEnabled(enabled: Boolean) {
        context.dataStore.edit { it[Keys.BIOMETRIC_UNLOCK_ENABLED] = enabled }
    }

    suspend fun setLockOnAppSwitch(enabled: Boolean) {
        context.dataStore.edit { it[Keys.LOCK_ON_APP_SWITCH] = enabled }
    }

    suspend fun setLockSelectedProjectsOnly(enabled: Boolean) {
        context.dataStore.edit { it[Keys.LOCK_SELECTED_PROJECTS_ONLY] = enabled }
    }

    suspend fun setHideInRecents(enabled: Boolean) {
        context.dataStore.edit { it[Keys.HIDE_IN_RECENTS] = enabled }
    }

    suspend fun setBackupReminderFrequency(freq: BackupReminderFrequency) {
        context.dataStore.edit { it[Keys.BACKUP_REMINDER_FREQ] = freq.name }
    }

    suspend fun recordBackupCompleted(timestampMs: Long, sizeBytes: Long) {
        context.dataStore.edit {
            it[Keys.LAST_BACKUP_AT] = timestampMs
            it[Keys.LAST_BACKUP_SIZE_BYTES] = sizeBytes.coerceAtLeast(0L)
            it[Keys.BACKUP_REMINDER_DISMISSED_AT] = timestampMs
        }
    }

    suspend fun dismissBackupReminder(timestampMs: Long = System.currentTimeMillis()) {
        context.dataStore.edit { it[Keys.BACKUP_REMINDER_DISMISSED_AT] = timestampMs }
    }

    // --- UX Pass 2 setters ---
    suspend fun setDynamicColorEnabled(enabled: Boolean) {
        context.dataStore.edit { it[Keys.DYNAMIC_COLOR_ENABLED] = enabled }
    }

    suspend fun setCustomPrimaryHex(hex: String) {
        context.dataStore.edit { it[Keys.CUSTOM_PRIMARY_HEX] = hex.trim() }
    }

    suspend fun setCustomSecondaryHex(hex: String) {
        context.dataStore.edit { it[Keys.CUSTOM_SECONDARY_HEX] = hex.trim() }
    }

    suspend fun setSurfaceTonePreset(tone: SurfaceTonePreset) {
        context.dataStore.edit { it[Keys.SURFACE_TONE_PRESET] = tone.name }
    }

    suspend fun setContrastLevel(level: ContrastLevel) {
        context.dataStore.edit { it[Keys.CONTRAST_LEVEL] = level.name }
    }

    suspend fun setTintedSurfaces(enabled: Boolean) {
        context.dataStore.edit { it[Keys.TINTED_SURFACES] = enabled }
    }

    suspend fun setPerSectionAccents(enabled: Boolean) {
        context.dataStore.edit { it[Keys.PER_SECTION_ACCENTS] = enabled }
    }

    suspend fun setCardCornerRadiusDp(radiusDp: Float) {
        context.dataStore.edit { it[Keys.CARD_CORNER_RADIUS_DP] = radiusDp.coerceIn(8f, 32f) }
    }

    suspend fun setCardStyle(style: ClayCardStyle) {
        context.dataStore.edit { it[Keys.CARD_STYLE] = style.name }
    }

    suspend fun setButtonShape(shape: ClayButtonShape) {
        context.dataStore.edit { it[Keys.BUTTON_SHAPE] = shape.name }
    }

    suspend fun setShadowIntensity(value: Float) {
        context.dataStore.edit { it[Keys.SHADOW_INTENSITY] = value.coerceIn(0f, 1.5f) }
    }

    suspend fun setShadowSoftness(value: Float) {
        context.dataStore.edit { it[Keys.SHADOW_SOFTNESS] = value.coerceIn(0.5f, 1.5f) }
    }

    suspend fun setHighlightStrength(value: Float) {
        context.dataStore.edit { it[Keys.HIGHLIGHT_STRENGTH] = value.coerceIn(0f, 1.5f) }
    }

    suspend fun setDensity(density: ClayDensity) {
        context.dataStore.edit { it[Keys.DENSITY] = density.name }
    }

    suspend fun setFontWeightOption(weight: FontWeightOption) {
        context.dataStore.edit { it[Keys.FONT_WEIGHT_OPTION] = weight.name }
    }

    suspend fun setLineSpacingMultiplier(multiplier: Float) {
        context.dataStore.edit { it[Keys.LINE_SPACING_MULTIPLIER] = multiplier.coerceIn(0.95f, 1.4f) }
    }

    suspend fun setLetterSpacingSp(spacingSp: Float) {
        context.dataStore.edit { it[Keys.LETTER_SPACING_SP] = spacingSp.coerceIn(-0.5f, 1.5f) }
    }

    suspend fun setBackgroundMode(mode: BackgroundMode) {
        context.dataStore.edit {
            it[Keys.BACKGROUND_MODE] = mode.name
            it[Keys.WALLPAPER_PRESET] = when (mode) {
                BackgroundMode.SUBTLE_GRID -> WallpaperPreset.CYBER_GRID.name
                BackgroundMode.DOT_GRID -> WallpaperPreset.MATRIX_DOTS.name
                BackgroundMode.SOFT_TINT, BackgroundMode.GRADIENT -> WallpaperPreset.AURORA_NEBULA.name
                else -> WallpaperPreset.OBSIDIAN_MINIMAL.name
            }
        }
    }

    suspend fun setGradientColors(startHex: String, endHex: String) {
        context.dataStore.edit {
            it[Keys.GRADIENT_START_HEX] = startHex.trim()
            it[Keys.GRADIENT_END_HEX] = endHex.trim()
        }
    }

    suspend fun setGradientAngleDeg(angle: Float) {
        context.dataStore.edit { it[Keys.GRADIENT_ANGLE_DEG] = angle.coerceIn(0f, 360f) }
    }

    suspend fun setCustomBgImagePath(path: String) {
        context.dataStore.edit {
            it[Keys.CUSTOM_BG_IMAGE_PATH] = path
            if (path.isNotBlank()) it[Keys.BACKGROUND_MODE] = BackgroundMode.CUSTOM_IMAGE.name
        }
    }

    suspend fun setBgBlurRadius(blur: Float) {
        context.dataStore.edit { it[Keys.BG_BLUR_RADIUS] = blur.coerceIn(0f, 25f) }
    }

    suspend fun setBgDimAlpha(dim: Float) {
        context.dataStore.edit { it[Keys.BG_DIM_ALPHA] = dim.coerceIn(0f, 0.85f) }
    }

    suspend fun setBgParallaxEnabled(enabled: Boolean) {
        context.dataStore.edit { it[Keys.BG_PARALLAX_ENABLED] = enabled }
    }

    suspend fun setIconStyleMode(mode: IconStyleMode) {
        context.dataStore.edit { it[Keys.ICON_STYLE_MODE] = mode.name }
    }

    suspend fun applyThemeBundle(bundle: ReadyThemeBundle) {
        context.dataStore.edit {
            it[Keys.THEME_MODE] = bundle.themeMode.name
            it[Keys.PURE_AMOLED] = bundle.pureAmoled
            it[Keys.SURFACE_STYLE] = if (bundle.pureAmoled) SurfaceThemeStyle.AMOLED.name else SurfaceThemeStyle.STUDIO.name
            it[Keys.ACCENT_PRESET] = bundle.accentPreset.name
            it[Keys.CUSTOM_PRIMARY_HEX] = bundle.customPrimaryHex
            it[Keys.CUSTOM_SECONDARY_HEX] = bundle.customSecondaryHex
            it[Keys.SURFACE_TONE_PRESET] = bundle.surfaceTonePreset.name
            it[Keys.CONTRAST_LEVEL] = bundle.contrastLevel.name
            it[Keys.TINTED_SURFACES] = bundle.tintedSurfaces
            it[Keys.CARD_STYLE] = bundle.cardStyle.name
            it[Keys.CARD_CORNER_RADIUS_DP] = bundle.cardCornerRadiusDp
            it[Keys.BUTTON_SHAPE] = bundle.buttonShape.name
            it[Keys.ICON_SHAPE] = bundle.iconShape.name
            it[Keys.SHADOW_INTENSITY] = bundle.shadowIntensity
            it[Keys.SHADOW_SOFTNESS] = bundle.shadowSoftness
            it[Keys.HIGHLIGHT_STRENGTH] = bundle.highlightStrength
            it[Keys.BACKGROUND_MODE] = bundle.backgroundMode.name
            if (bundle.gradientStartHex.isNotBlank()) it[Keys.GRADIENT_START_HEX] = bundle.gradientStartHex
            if (bundle.gradientEndHex.isNotBlank()) it[Keys.GRADIENT_END_HEX] = bundle.gradientEndHex
            it[Keys.GRADIENT_ANGLE_DEG] = bundle.gradientAngleDeg
            it[Keys.TYPOGRAPHY_PRESET] = bundle.typographyPreset.name
            it[Keys.DYNAMIC_COLOR_ENABLED] = false
        }
    }

    fun exportThemeConfigJson(prefs: WebNestPreferences): JSONObject = JSONObject().apply {
        put("themeMode", prefs.themeMode.name)
        put("pureAmoled", prefs.pureAmoled)
        put("dynamicColorEnabled", prefs.dynamicColorEnabled)
        put("accentPreset", prefs.accentPreset.name)
        put("customPrimaryHex", prefs.customPrimaryHex)
        put("customSecondaryHex", prefs.customSecondaryHex)
        put("surfaceTonePreset", prefs.surfaceTonePreset.name)
        put("contrastLevel", prefs.contrastLevel.name)
        put("tintedSurfaces", prefs.tintedSurfaces)
        put("perSectionAccents", prefs.perSectionAccents)
        put("cardCornerRadiusDp", prefs.cardCornerRadiusDp.toDouble())
        put("cardStyle", prefs.cardStyle.name)
        put("buttonShape", prefs.buttonShape.name)
        put("shadowIntensity", prefs.shadowIntensity.toDouble())
        put("shadowSoftness", prefs.shadowSoftness.toDouble())
        put("highlightStrength", prefs.highlightStrength.toDouble())
        put("density", prefs.density.name)
        put("typographyPreset", prefs.typographyPreset.name)
        put("fontScale", prefs.fontScale.toDouble())
        put("fontWeightOption", prefs.fontWeightOption.name)
        put("lineSpacingMultiplier", prefs.lineSpacingMultiplier.toDouble())
        put("letterSpacingSp", prefs.letterSpacingSp.toDouble())
        put("backgroundMode", prefs.backgroundMode.name)
        put("gradientStartHex", prefs.gradientStartHex)
        put("gradientEndHex", prefs.gradientEndHex)
        put("gradientAngleDeg", prefs.gradientAngleDeg.toDouble())
        put("bgBlurRadius", prefs.bgBlurRadius.toDouble())
        put("bgDimAlpha", prefs.bgDimAlpha.toDouble())
        put("bgParallaxEnabled", prefs.bgParallaxEnabled)
        put("iconShape", prefs.iconShape.name)
        put("iconSize", prefs.iconSize.name)
        put("iconStyleMode", prefs.iconStyleMode.name)
    }

    suspend fun importThemeConfigJson(obj: JSONObject) {
        context.dataStore.edit { prefs ->
            applyAppearanceJson(prefs, obj)
        }
    }

    suspend fun saveCustomThemePreset(name: String, currentPrefs: WebNestPreferences) {
        val cleanName = name.trim().take(36)
        if (cleanName.isBlank()) return
        val themeJson = exportThemeConfigJson(currentPrefs).toString()
        val previewHex = currentPrefs.customPrimaryHex.takeIf { it.isNotBlank() }
            ?: currentPrefs.accentPreset.primaryHex
        context.dataStore.edit { prefs ->
            val list = CustomThemePresetCodec.decodeList(prefs[Keys.CUSTOM_THEME_PRESETS_JSON]).toMutableList()
            val preset = CustomThemePreset(
                id = "custom_${System.currentTimeMillis()}",
                name = cleanName,
                configJson = themeJson,
                previewColorHex = previewHex,
                createdAt = System.currentTimeMillis()
            )
            list.add(0, preset)
            prefs[Keys.CUSTOM_THEME_PRESETS_JSON] = CustomThemePresetCodec.encodeList(list.take(16))
        }
    }

    suspend fun deleteCustomThemePreset(id: String) {
        context.dataStore.edit { prefs ->
            val list = CustomThemePresetCodec.decodeList(prefs[Keys.CUSTOM_THEME_PRESETS_JSON])
                .filterNot { it.id == id }
            prefs[Keys.CUSTOM_THEME_PRESETS_JSON] = CustomThemePresetCodec.encodeList(list)
        }
    }

    suspend fun setProjectCardSize(size: ProjectCardSize) {
        context.dataStore.edit { it[Keys.PROJECT_CARD_SIZE] = size.name }
    }

    suspend fun setShowProjectSize(show: Boolean) {
        context.dataStore.edit { it[Keys.SHOW_PROJECT_SIZE] = show }
    }

    suspend fun setShowProjectCategory(show: Boolean) {
        context.dataStore.edit { it[Keys.SHOW_PROJECT_CATEGORY] = show }
    }

    suspend fun setShowProjectLastOpened(show: Boolean) {
        context.dataStore.edit { it[Keys.SHOW_PROJECT_LAST_OPENED] = show }
    }

    suspend fun setGroupProjectsByCategory(enabled: Boolean) {
        context.dataStore.edit { it[Keys.GROUP_PROJECTS_BY_CATEGORY] = enabled }
    }

    suspend fun setRememberProjectsScroll(enabled: Boolean) {
        context.dataStore.edit { it[Keys.REMEMBER_PROJECTS_SCROLL] = enabled }
    }

    suspend fun setDefaultFullScreen(enabled: Boolean) {
        context.dataStore.edit { it[Keys.DEFAULT_FULL_SCREEN] = enabled }
    }

    suspend fun setDefaultOrientation(orientation: ProjectOrientation) {
        context.dataStore.edit { it[Keys.DEFAULT_ORIENTATION] = orientation.name }
    }

    suspend fun setDefaultKeepScreenOn(enabled: Boolean) {
        context.dataStore.edit { it[Keys.DEFAULT_KEEP_SCREEN_ON] = enabled }
    }

    suspend fun setDefaultExternalLinkPolicy(policy: ExternalLinkPolicy) {
        context.dataStore.edit { it[Keys.DEFAULT_EXTERNAL_LINK_POLICY] = policy.name }
    }

    suspend fun setRunnerBackBehavior(behavior: RunnerBackBehavior) {
        context.dataStore.edit { it[Keys.RUNNER_BACK_BEHAVIOR] = behavior.name }
    }

    suspend fun setRunnerConfirmBeforeExit(enabled: Boolean) {
        context.dataStore.edit { it[Keys.RUNNER_CONFIRM_BEFORE_EXIT] = enabled }
    }

    suspend fun setRunnerLoadingStyle(style: RunnerLoadingStyle) {
        context.dataStore.edit { it[Keys.RUNNER_LOADING_STYLE] = style.name }
    }

    suspend fun setShowHomeGreeting(show: Boolean) {
        context.dataStore.edit { it[Keys.SHOW_HOME_GREETING] = show }
    }

    suspend fun setHomeItemsLimit(limit: Int) {
        context.dataStore.edit { it[Keys.HOME_ITEMS_LIMIT] = limit.coerceIn(3, 12) }
    }

    suspend fun setHomeSectionOrder(order: List<HomeSectionId>) {
        context.dataStore.edit { it[Keys.HOME_SECTION_ORDER] = order.joinToString(",") { s -> s.name } }
    }

    suspend fun setHiddenHomeSections(hidden: Set<HomeSectionId>) {
        context.dataStore.edit { it[Keys.HIDDEN_HOME_SECTIONS] = hidden.joinToString(",") { s -> s.name } }
    }

    suspend fun setNavBarStyle(style: NavBarStyle) {
        context.dataStore.edit { it[Keys.NAV_BAR_STYLE] = style.name }
    }

    suspend fun setNavLabelMode(mode: NavLabelMode) {
        context.dataStore.edit { it[Keys.NAV_LABEL_MODE] = mode.name }
    }

    suspend fun setFabVisibility(mode: FabVisibilityMode) {
        context.dataStore.edit { it[Keys.FAB_VISIBILITY] = mode.name }
    }

    suspend fun setFabPosition(pos: FabPositionMode) {
        context.dataStore.edit { it[Keys.FAB_POSITION] = pos.name }
    }

    suspend fun setEditorAutoSaveDelayMs(delayMs: Int) {
        context.dataStore.edit { it[Keys.EDITOR_AUTO_SAVE_DELAY_MS] = delayMs.coerceIn(500, 5000) }
    }

    suspend fun setEditorFormatOnSave(enabled: Boolean) {
        context.dataStore.edit { it[Keys.EDITOR_FORMAT_ON_SAVE] = enabled }
    }

    suspend fun setEditorAutoCloseBrackets(enabled: Boolean) {
        context.dataStore.edit { it[Keys.EDITOR_AUTO_CLOSE_BRACKETS] = enabled }
    }

    suspend fun setEditorShowSymbolBar(enabled: Boolean) {
        context.dataStore.edit { it[Keys.EDITOR_SHOW_SYMBOL_BAR] = enabled }
    }

    suspend fun setEditorCustomSymbols(symbols: String) {
        context.dataStore.edit { it[Keys.EDITOR_CUSTOM_SYMBOLS] = symbols }
    }

    suspend fun setEditorDefaultView(view: EditorDefaultView) {
        context.dataStore.edit { it[Keys.EDITOR_DEFAULT_VIEW] = view.name }
    }

    suspend fun setTransitionStyle(style: TransitionStyle) {
        context.dataStore.edit { it[Keys.TRANSITION_STYLE] = style.name }
    }

    suspend fun setBounceStrength(strength: Float) {
        context.dataStore.edit { it[Keys.BOUNCE_STRENGTH] = strength.coerceIn(0f, 1.5f) }
    }

    suspend fun setHapticStrength(strength: Float) {
        context.dataStore.edit { it[Keys.HAPTIC_STRENGTH] = strength.coerceIn(0.25f, 1.5f) }
    }

    suspend fun setHapticOnTabChange(enabled: Boolean) {
        context.dataStore.edit { it[Keys.HAPTIC_ON_TAB_CHANGE] = enabled }
    }

    suspend fun setServerMaxLogs(maxLogs: Int) {
        context.dataStore.edit { it[Keys.SERVER_MAX_LOGS] = maxLogs.coerceIn(50, 2000) }
    }

    suspend fun setServerShowNotificationActions(show: Boolean) {
        context.dataStore.edit { it[Keys.SERVER_SHOW_NOTIFICATION_ACTIONS] = show }
    }

    suspend fun setAutoClearClipboardMinutes(minutes: Int) {
        context.dataStore.edit { it[Keys.AUTO_CLEAR_CLIPBOARD_MINUTES] = minutes.coerceIn(0, 60) }
    }

    suspend fun setBlockScreenshotsInApps(block: Boolean) {
        context.dataStore.edit { it[Keys.BLOCK_SCREENSHOTS_IN_APPS] = block }
    }

    suspend fun setTrashRetentionDays(days: Int) {
        context.dataStore.edit { it[Keys.TRASH_RETENTION_DAYS] = days.coerceIn(1, 90) }
    }

    suspend fun setAppLanguage(language: AppLanguage) {
        context.dataStore.edit { it[Keys.APP_LANGUAGE] = language.name }
    }

    suspend fun setDateFormatStyle(style: DateFormatStyle) {
        context.dataStore.edit { it[Keys.DATE_FORMAT_STYLE] = style.name }
    }

    suspend fun setStorageUnitMode(mode: StorageUnitMode) {
        context.dataStore.edit { it[Keys.STORAGE_UNIT_MODE] = mode.name }
    }

    suspend fun resetSettingsSection(category: SettingsCategory) {
        context.dataStore.edit { prefs ->
            when (category) {
                SettingsCategory.APPEARANCE -> {
                    prefs.remove(Keys.THEME_MODE)
                    prefs.remove(Keys.SURFACE_STYLE)
                    prefs.remove(Keys.PURE_AMOLED)
                    prefs.remove(Keys.DYNAMIC_COLOR_ENABLED)
                    prefs.remove(Keys.ACCENT_PRESET)
                    prefs.remove(Keys.CUSTOM_PRIMARY_HEX)
                    prefs.remove(Keys.CUSTOM_SECONDARY_HEX)
                    prefs.remove(Keys.SURFACE_TONE_PRESET)
                    prefs.remove(Keys.CONTRAST_LEVEL)
                    prefs.remove(Keys.TINTED_SURFACES)
                    prefs.remove(Keys.PER_SECTION_ACCENTS)
                    prefs.remove(Keys.CARD_CORNER_RADIUS_DP)
                    prefs.remove(Keys.CARD_STYLE)
                    prefs.remove(Keys.BUTTON_SHAPE)
                    prefs.remove(Keys.SHADOW_INTENSITY)
                    prefs.remove(Keys.SHADOW_SOFTNESS)
                    prefs.remove(Keys.HIGHLIGHT_STRENGTH)
                    prefs.remove(Keys.DENSITY)
                    prefs.remove(Keys.TYPOGRAPHY_PRESET)
                    prefs.remove(Keys.FONT_SCALE)
                    prefs.remove(Keys.FONT_WEIGHT_OPTION)
                    prefs.remove(Keys.LINE_SPACING_MULTIPLIER)
                    prefs.remove(Keys.LETTER_SPACING_SP)
                    prefs.remove(Keys.WALLPAPER_PRESET)
                    prefs.remove(Keys.BACKGROUND_MODE)
                    prefs.remove(Keys.GRADIENT_START_HEX)
                    prefs.remove(Keys.GRADIENT_END_HEX)
                    prefs.remove(Keys.GRADIENT_ANGLE_DEG)
                    prefs.remove(Keys.CUSTOM_BG_IMAGE_PATH)
                    prefs.remove(Keys.BG_BLUR_RADIUS)
                    prefs.remove(Keys.BG_DIM_ALPHA)
                    prefs.remove(Keys.BG_PARALLAX_ENABLED)
                    prefs.remove(Keys.ICON_SHAPE)
                    prefs.remove(Keys.ICON_SIZE)
                    prefs.remove(Keys.ICON_STYLE_MODE)
                }
                SettingsCategory.HOME_LAYOUT -> {
                    prefs.remove(Keys.SHOW_HOME_GREETING)
                    prefs.remove(Keys.HOME_ITEMS_LIMIT)
                    prefs.remove(Keys.HOME_SECTION_ORDER)
                    prefs.remove(Keys.HIDDEN_HOME_SECTIONS)
                }
                SettingsCategory.NAVIGATION -> {
                    prefs.remove(Keys.NAV_BAR_STYLE)
                    prefs.remove(Keys.NAV_LABEL_MODE)
                    prefs.remove(Keys.FAB_VISIBILITY)
                    prefs.remove(Keys.FAB_POSITION)
                }
                SettingsCategory.PROJECTS_GRID -> {
                    prefs.remove(Keys.LAUNCHER_LAYOUT)
                    prefs.remove(Keys.GRID_COLUMNS)
                    prefs.remove(Keys.PROJECT_CARD_SIZE)
                    prefs.remove(Keys.SHOW_QUICK_DOCK)
                    prefs.remove(Keys.SHOW_APP_BADGES)
                    prefs.remove(Keys.SHOW_PROJECT_SIZE)
                    prefs.remove(Keys.SHOW_PROJECT_CATEGORY)
                    prefs.remove(Keys.SHOW_PROJECT_LAST_OPENED)
                    prefs.remove(Keys.GROUP_PROJECTS_BY_CATEGORY)
                    prefs.remove(Keys.REMEMBER_PROJECTS_SCROLL)
                }
                SettingsCategory.EDITOR -> {
                    prefs.remove(Keys.EDITOR_THEME)
                    prefs.remove(Keys.EDITOR_FONT_SIZE)
                    prefs.remove(Keys.EDITOR_FONT_FAMILY)
                    prefs.remove(Keys.EDITOR_TAB_SIZE)
                    prefs.remove(Keys.EDITOR_WORD_WRAP)
                    prefs.remove(Keys.EDITOR_AUTO_SAVE)
                    prefs.remove(Keys.EDITOR_LINE_NUMBERS)
                    prefs.remove(Keys.EDITOR_LIGATURES)
                    prefs.remove(Keys.LIVE_RELOAD)
                    prefs.remove(Keys.EDITOR_MINIMAP_ENABLED)
                    prefs.remove(Keys.EDITOR_SPLIT_PREVIEW_ENABLED)
                    prefs.remove(Keys.EDITOR_AUTO_SAVE_DELAY_MS)
                    prefs.remove(Keys.EDITOR_FORMAT_ON_SAVE)
                    prefs.remove(Keys.EDITOR_AUTO_CLOSE_BRACKETS)
                    prefs.remove(Keys.EDITOR_SHOW_SYMBOL_BAR)
                    prefs.remove(Keys.EDITOR_CUSTOM_SYMBOLS)
                    prefs.remove(Keys.EDITOR_DEFAULT_VIEW)
                }
                SettingsCategory.WEB_RUNNER -> {
                    prefs.remove(Keys.STRICT_OFFLINE)
                    prefs.remove(Keys.DEFAULT_JS)
                    prefs.remove(Keys.DEFAULT_DOM_STORAGE)
                    prefs.remove(Keys.SHOW_FLOATING_HUD)
                    prefs.remove(Keys.DEFAULT_FULL_SCREEN)
                    prefs.remove(Keys.DEFAULT_ORIENTATION)
                    prefs.remove(Keys.DEFAULT_KEEP_SCREEN_ON)
                    prefs.remove(Keys.DEFAULT_EXTERNAL_LINK_POLICY)
                    prefs.remove(Keys.RUNNER_BACK_BEHAVIOR)
                    prefs.remove(Keys.RUNNER_CONFIRM_BEFORE_EXIT)
                    prefs.remove(Keys.RUNNER_LOADING_STYLE)
                }
                SettingsCategory.PERFORMANCE -> {
                    prefs.remove(Keys.PERFORMANCE_MODE)
                    prefs.remove(Keys.ANIMATION_SPEED)
                    prefs.remove(Keys.ANIMATION_PREF)
                    prefs.remove(Keys.TRANSITION_STYLE)
                    prefs.remove(Keys.BOUNCE_STRENGTH)
                    prefs.remove(Keys.HAPTIC_FEEDBACK_ENABLED)
                    prefs.remove(Keys.HAPTIC_STRENGTH)
                    prefs.remove(Keys.HAPTIC_ON_TAB_CHANGE)
                }
                SettingsCategory.SERVER_SHARE -> {
                    prefs.remove(Keys.SERVER_PORT)
                    prefs.remove(Keys.SERVER_ALLOW_LAN)
                    prefs.remove(Keys.SERVER_AUTO_START)
                    prefs.remove(Keys.SERVER_CORS_ENABLED)
                    prefs.remove(Keys.SERVER_CUSTOM_404_HTML)
                    prefs.remove(Keys.SERVER_AUTO_STOP_MINUTES)
                    prefs.remove(Keys.SERVER_WIFI_PIN_ENABLED)
                    prefs.remove(Keys.SERVER_WIFI_PIN)
                    prefs.remove(Keys.SERVER_REMOTE_CONSOLE)
                    prefs.remove(Keys.SHARE_ONLINE_PROVIDER)
                    prefs.remove(Keys.SHARE_ONLINE_AUTO_OFF_MINUTES)
                    prefs.remove(Keys.SHARE_ONLINE_PASSWORD_ENABLED)
                    prefs.remove(Keys.SHARE_ONLINE_PASSWORD)
                    prefs.remove(Keys.SERVER_MAX_LOGS)
                    prefs.remove(Keys.SERVER_SHOW_NOTIFICATION_ACTIONS)
                }
                SettingsCategory.SECURITY_PRIVACY -> {
                    prefs.remove(Keys.PROTECT_SETTINGS)
                    prefs.remove(Keys.AUTO_LOCK_TIMEOUT)
                    prefs.remove(Keys.BIOMETRIC_UNLOCK_ENABLED)
                    prefs.remove(Keys.LOCK_ON_APP_SWITCH)
                    prefs.remove(Keys.LOCK_SELECTED_PROJECTS_ONLY)
                    prefs.remove(Keys.HIDE_IN_RECENTS)
                    prefs.remove(Keys.BLOCK_SCREENSHOTS_IN_APPS)
                    prefs.remove(Keys.AUTO_CLEAR_CLIPBOARD_MINUTES)
                }
                SettingsCategory.STORAGE_BACKUP -> {
                    prefs.remove(Keys.VERSION_HISTORY_LIMIT)
                    prefs.remove(Keys.AUTO_SNAPSHOT_SESSION_END)
                    prefs.remove(Keys.BACKUP_REMINDER_FREQ)
                    prefs.remove(Keys.TRASH_RETENTION_DAYS)
                }
                SettingsCategory.LANGUAGE_FORMAT -> {
                    prefs.remove(Keys.APP_LANGUAGE)
                    prefs.remove(Keys.DATE_FORMAT_STYLE)
                    prefs.remove(Keys.STORAGE_UNIT_MODE)
                }
                SettingsCategory.ABOUT -> Unit
            }
        }
    }

    private fun applyAppearanceJson(
        prefs: androidx.datastore.preferences.core.MutablePreferences,
        obj: JSONObject
    ) {
        obj.optString("themeMode").takeIf { it.isNotBlank() }?.let { raw ->
            runCatching { ThemeMode.valueOf(raw) }.getOrNull()?.let { prefs[Keys.THEME_MODE] = it.name }
        }
        obj.optString("surfaceStyle").takeIf { it.isNotBlank() }?.let { raw ->
            runCatching { SurfaceThemeStyle.valueOf(raw) }.getOrNull()?.let {
                prefs[Keys.SURFACE_STYLE] = it.name
                prefs[Keys.PURE_AMOLED] = (it == SurfaceThemeStyle.AMOLED)
            }
        }
        if (obj.has("pureAmoled")) prefs[Keys.PURE_AMOLED] = obj.optBoolean("pureAmoled", false)
        if (obj.has("dynamicColorEnabled")) prefs[Keys.DYNAMIC_COLOR_ENABLED] = obj.optBoolean("dynamicColorEnabled", false)
        obj.optString("accentPreset").takeIf { it.isNotBlank() }?.let { raw ->
            runCatching { AccentPreset.valueOf(raw) }.getOrNull()?.let { prefs[Keys.ACCENT_PRESET] = it.name }
        }
        if (obj.has("customPrimaryHex")) prefs[Keys.CUSTOM_PRIMARY_HEX] = obj.optString("customPrimaryHex", "")
        if (obj.has("customSecondaryHex")) prefs[Keys.CUSTOM_SECONDARY_HEX] = obj.optString("customSecondaryHex", "")
        obj.optString("surfaceTonePreset").takeIf { it.isNotBlank() }?.let { raw ->
            runCatching { SurfaceTonePreset.valueOf(raw) }.getOrNull()?.let { prefs[Keys.SURFACE_TONE_PRESET] = it.name }
        }
        obj.optString("contrastLevel").takeIf { it.isNotBlank() }?.let { raw ->
            runCatching { ContrastLevel.valueOf(raw) }.getOrNull()?.let { prefs[Keys.CONTRAST_LEVEL] = it.name }
        }
        if (obj.has("tintedSurfaces")) prefs[Keys.TINTED_SURFACES] = obj.optBoolean("tintedSurfaces", false)
        if (obj.has("perSectionAccents")) prefs[Keys.PER_SECTION_ACCENTS] = obj.optBoolean("perSectionAccents", true)
        if (obj.has("cardCornerRadiusDp")) prefs[Keys.CARD_CORNER_RADIUS_DP] = obj.optDouble("cardCornerRadiusDp", 24.0).toFloat().coerceIn(8f, 32f)
        obj.optString("cardStyle").takeIf { it.isNotBlank() }?.let { raw ->
            runCatching { ClayCardStyle.valueOf(raw) }.getOrNull()?.let { prefs[Keys.CARD_STYLE] = it.name }
        }
        obj.optString("buttonShape").takeIf { it.isNotBlank() }?.let { raw ->
            runCatching { ClayButtonShape.valueOf(raw) }.getOrNull()?.let { prefs[Keys.BUTTON_SHAPE] = it.name }
        }
        if (obj.has("shadowIntensity")) prefs[Keys.SHADOW_INTENSITY] = obj.optDouble("shadowIntensity", 1.0).toFloat().coerceIn(0f, 1.5f)
        if (obj.has("shadowSoftness")) prefs[Keys.SHADOW_SOFTNESS] = obj.optDouble("shadowSoftness", 1.0).toFloat().coerceIn(0.5f, 1.5f)
        if (obj.has("highlightStrength")) prefs[Keys.HIGHLIGHT_STRENGTH] = obj.optDouble("highlightStrength", 1.0).toFloat().coerceIn(0f, 1.5f)
        obj.optString("density").takeIf { it.isNotBlank() }?.let { raw ->
            runCatching { ClayDensity.valueOf(raw) }.getOrNull()?.let { prefs[Keys.DENSITY] = it.name }
        }
        obj.optString("typographyPreset").takeIf { it.isNotBlank() }?.let { raw ->
            runCatching { TypographyPreset.valueOf(raw) }.getOrNull()?.let { prefs[Keys.TYPOGRAPHY_PRESET] = it.name }
        }
        if (obj.has("fontScale")) prefs[Keys.FONT_SCALE] = obj.optDouble("fontScale", 1.0).toFloat().coerceIn(0.85f, 1.25f)
        obj.optString("fontWeightOption").takeIf { it.isNotBlank() }?.let { raw ->
            runCatching { FontWeightOption.valueOf(raw) }.getOrNull()?.let { prefs[Keys.FONT_WEIGHT_OPTION] = it.name }
        }
        if (obj.has("lineSpacingMultiplier")) prefs[Keys.LINE_SPACING_MULTIPLIER] = obj.optDouble("lineSpacingMultiplier", 1.0).toFloat().coerceIn(0.95f, 1.4f)
        if (obj.has("letterSpacingSp")) prefs[Keys.LETTER_SPACING_SP] = obj.optDouble("letterSpacingSp", 0.0).toFloat().coerceIn(-0.5f, 1.5f)
        obj.optString("wallpaperPreset").takeIf { it.isNotBlank() }?.let { raw ->
            runCatching { WallpaperPreset.valueOf(raw) }.getOrNull()?.let { prefs[Keys.WALLPAPER_PRESET] = it.name }
        }
        obj.optString("backgroundMode").takeIf { it.isNotBlank() }?.let { raw ->
            runCatching { BackgroundMode.valueOf(raw) }.getOrNull()?.let { prefs[Keys.BACKGROUND_MODE] = it.name }
        }
        if (obj.has("gradientStartHex")) prefs[Keys.GRADIENT_START_HEX] = obj.optString("gradientStartHex", "#EAE6F8")
        if (obj.has("gradientEndHex")) prefs[Keys.GRADIENT_END_HEX] = obj.optString("gradientEndHex", "#F2EFE9")
        if (obj.has("gradientAngleDeg")) prefs[Keys.GRADIENT_ANGLE_DEG] = obj.optDouble("gradientAngleDeg", 135.0).toFloat().coerceIn(0f, 360f)
        if (obj.has("bgBlurRadius")) prefs[Keys.BG_BLUR_RADIUS] = obj.optDouble("bgBlurRadius", 0.0).toFloat().coerceIn(0f, 25f)
        if (obj.has("bgDimAlpha")) prefs[Keys.BG_DIM_ALPHA] = obj.optDouble("bgDimAlpha", 0.15).toFloat().coerceIn(0f, 0.85f)
        if (obj.has("bgParallaxEnabled")) prefs[Keys.BG_PARALLAX_ENABLED] = obj.optBoolean("bgParallaxEnabled", true)
        obj.optString("iconShape").takeIf { it.isNotBlank() }?.let { raw ->
            runCatching { AppIconShape.valueOf(raw) }.getOrNull()?.let { prefs[Keys.ICON_SHAPE] = it.name }
        }
        obj.optString("iconSize").takeIf { it.isNotBlank() }?.let { raw ->
            runCatching { AppIconSize.valueOf(raw) }.getOrNull()?.let { prefs[Keys.ICON_SIZE] = it.name }
        }
        obj.optString("iconStyleMode").takeIf { it.isNotBlank() }?.let { raw ->
            runCatching { IconStyleMode.valueOf(raw) }.getOrNull()?.let { prefs[Keys.ICON_STYLE_MODE] = it.name }
        }
    }

    fun exportNonSecretSettingsJson(prefs: WebNestPreferences): JSONObject {
        return exportThemeConfigJson(prefs).apply {
            put("launcherLayoutMode", prefs.launcherLayoutMode.name)
            put("gridColumns", prefs.gridColumns)
            put("animationPreference", prefs.animationPreference.name)
            put("showQuickDock", prefs.showQuickDock)
            put("showAppBadges", prefs.showAppBadges)
            put("strictOfflineSandbox", prefs.strictOfflineSandbox)
            put("defaultEnableJs", prefs.defaultEnableJs)
            put("defaultEnableDomStorage", prefs.defaultEnableDomStorage)
            put("showFloatingHudInApps", prefs.showFloatingHudInApps)
            put("serverPort", prefs.serverPort)
            put("serverAllowLan", prefs.serverAllowLan)
            put("serverAutoStart", prefs.serverAutoStart)
            put("editorTheme", prefs.editorTheme.name)
            put("editorFontSizeSp", prefs.editorFontSizeSp.toDouble())
            put("editorFontFamily", prefs.editorFontFamily.name)
            put("editorTabSize", prefs.editorTabSize)
            put("editorWordWrap", prefs.editorWordWrap)
            put("editorAutoSave", prefs.editorAutoSave)
            put("editorLineNumbers", prefs.editorLineNumbers)
            put("editorLigatures", prefs.editorLigatures)
            put("liveReloadEnabled", prefs.liveReloadEnabled)
            put("serverCorsEnabled", prefs.serverCorsEnabled)
            put("serverCustom404Html", prefs.serverCustom404Html)
            put("serverAutoStopMinutes", prefs.serverAutoStopMinutes)
            put("versionHistoryLimit", prefs.versionHistoryLimit)
            put("autoSnapshotOnSessionEnd", prefs.autoSnapshotOnSessionEnd)
            put("backupReminderFrequency", prefs.backupReminderFrequency.name)
            put("editorMinimapEnabled", prefs.editorMinimapEnabled)
            put("editorSplitPreviewEnabled", prefs.editorSplitPreviewEnabled)
            put("performanceMode", prefs.performanceMode.name)
            put("animationSpeed", prefs.animationSpeed.name)
            put("hapticFeedbackEnabled", prefs.hapticFeedbackEnabled)
            // UX Pass 2 extras
            put("projectCardSize", prefs.projectCardSize.name)
            put("showProjectSize", prefs.showProjectSize)
            put("showProjectCategory", prefs.showProjectCategory)
            put("showProjectLastOpened", prefs.showProjectLastOpened)
            put("groupProjectsByCategory", prefs.groupProjectsByCategory)
            put("rememberProjectsScroll", prefs.rememberProjectsScroll)
            put("defaultFullScreen", prefs.defaultFullScreen)
            put("defaultOrientation", prefs.defaultOrientation.name)
            put("defaultKeepScreenOn", prefs.defaultKeepScreenOn)
            put("defaultExternalLinkPolicy", prefs.defaultExternalLinkPolicy.name)
            put("runnerBackBehavior", prefs.runnerBackBehavior.name)
            put("runnerConfirmBeforeExit", prefs.runnerConfirmBeforeExit)
            put("runnerLoadingStyle", prefs.runnerLoadingStyle.name)
            put("showHomeGreeting", prefs.showHomeGreeting)
            put("homeItemsLimit", prefs.homeItemsLimit)
            put("homeSectionOrder", prefs.homeSectionOrder)
            put("hiddenHomeSections", prefs.hiddenHomeSections)
            put("navBarStyle", prefs.navBarStyle.name)
            put("navLabelMode", prefs.navLabelMode.name)
            put("fabVisibility", prefs.fabVisibility.name)
            put("fabPosition", prefs.fabPosition.name)
            put("editorAutoSaveDelayMs", prefs.editorAutoSaveDelayMs)
            put("editorFormatOnSave", prefs.editorFormatOnSave)
            put("editorAutoCloseBrackets", prefs.editorAutoCloseBrackets)
            put("editorShowSymbolBar", prefs.editorShowSymbolBar)
            put("editorCustomSymbols", prefs.editorCustomSymbols)
            put("editorDefaultView", prefs.editorDefaultView.name)
            put("transitionStyle", prefs.transitionStyle.name)
            put("bounceStrength", prefs.bounceStrength.toDouble())
            put("hapticStrength", prefs.hapticStrength.toDouble())
            put("hapticOnTabChange", prefs.hapticOnTabChange)
            put("serverMaxLogs", prefs.serverMaxLogs)
            put("serverShowNotificationActions", prefs.serverShowNotificationActions)
            put("autoClearClipboardMinutes", prefs.autoClearClipboardMinutes)
            put("blockScreenshotsInApps", prefs.blockScreenshotsInApps)
            put("trashRetentionDays", prefs.trashRetentionDays)
            put("appLanguage", prefs.appLanguage.name)
            put("dateFormatStyle", prefs.dateFormatStyle.name)
            put("storageUnitMode", prefs.storageUnitMode.name)
        }
    }

    suspend fun importSettingsFromJson(obj: JSONObject) {
        context.dataStore.edit { prefs ->
            applyAppearanceJson(prefs, obj)
            obj.optString("launcherLayoutMode").takeIf { it.isNotBlank() }?.let { raw ->
                runCatching { LauncherLayoutMode.valueOf(raw) }.getOrNull()?.let { prefs[Keys.LAUNCHER_LAYOUT] = it.name }
            }
            if (obj.has("gridColumns")) prefs[Keys.GRID_COLUMNS] = obj.optInt("gridColumns", 3).coerceIn(2, 5)
            obj.optString("animationPreference").takeIf { it.isNotBlank() }?.let { raw ->
                runCatching { AnimationPreference.valueOf(raw) }.getOrNull()?.let { prefs[Keys.ANIMATION_PREF] = it.name }
            }
            if (obj.has("showQuickDock")) prefs[Keys.SHOW_QUICK_DOCK] = obj.optBoolean("showQuickDock", true)
            if (obj.has("showAppBadges")) prefs[Keys.SHOW_APP_BADGES] = obj.optBoolean("showAppBadges", true)
            if (obj.has("strictOfflineSandbox")) prefs[Keys.STRICT_OFFLINE] = obj.optBoolean("strictOfflineSandbox", true)
            if (obj.has("defaultEnableJs")) prefs[Keys.DEFAULT_JS] = obj.optBoolean("defaultEnableJs", true)
            if (obj.has("defaultEnableDomStorage")) prefs[Keys.DEFAULT_DOM_STORAGE] = obj.optBoolean("defaultEnableDomStorage", true)
            if (obj.has("showFloatingHudInApps")) prefs[Keys.SHOW_FLOATING_HUD] = obj.optBoolean("showFloatingHudInApps", false)
            if (obj.has("serverPort")) prefs[Keys.SERVER_PORT] = obj.optInt("serverPort", 8080).coerceIn(1024, 65535)
            if (obj.has("serverAllowLan")) prefs[Keys.SERVER_ALLOW_LAN] = obj.optBoolean("serverAllowLan", false)
            if (obj.has("serverAutoStart")) prefs[Keys.SERVER_AUTO_START] = obj.optBoolean("serverAutoStart", false)
            obj.optString("editorTheme").takeIf { it.isNotBlank() }?.let { raw ->
                runCatching { EditorThemePreset.valueOf(raw) }.getOrNull()?.let { prefs[Keys.EDITOR_THEME] = it.name }
            }
            if (obj.has("editorFontSizeSp")) prefs[Keys.EDITOR_FONT_SIZE] = obj.optDouble("editorFontSizeSp", 14.0).toFloat().coerceIn(10f, 26f)
            obj.optString("editorFontFamily").takeIf { it.isNotBlank() }?.let { raw ->
                runCatching { EditorFontPreset.valueOf(raw) }.getOrNull()?.let { prefs[Keys.EDITOR_FONT_FAMILY] = it.name }
            }
            if (obj.has("editorTabSize")) prefs[Keys.EDITOR_TAB_SIZE] = if (obj.optInt("editorTabSize", 2) == 4) 4 else 2
            if (obj.has("editorWordWrap")) prefs[Keys.EDITOR_WORD_WRAP] = obj.optBoolean("editorWordWrap", true)
            if (obj.has("editorAutoSave")) prefs[Keys.EDITOR_AUTO_SAVE] = obj.optBoolean("editorAutoSave", true)
            if (obj.has("editorLineNumbers")) prefs[Keys.EDITOR_LINE_NUMBERS] = obj.optBoolean("editorLineNumbers", true)
            if (obj.has("editorLigatures")) prefs[Keys.EDITOR_LIGATURES] = obj.optBoolean("editorLigatures", false)
            if (obj.has("liveReloadEnabled")) prefs[Keys.LIVE_RELOAD] = obj.optBoolean("liveReloadEnabled", true)
            if (obj.has("serverCorsEnabled")) prefs[Keys.SERVER_CORS_ENABLED] = obj.optBoolean("serverCorsEnabled", true)
            if (obj.has("serverCustom404Html")) prefs[Keys.SERVER_CUSTOM_404_HTML] = obj.optString("serverCustom404Html", "")
            if (obj.has("serverAutoStopMinutes")) prefs[Keys.SERVER_AUTO_STOP_MINUTES] = obj.optInt("serverAutoStopMinutes", 0).coerceAtLeast(0)
            if (obj.has("versionHistoryLimit")) prefs[Keys.VERSION_HISTORY_LIMIT] = obj.optInt("versionHistoryLimit", 20).coerceAtLeast(0)
            if (obj.has("autoSnapshotOnSessionEnd")) prefs[Keys.AUTO_SNAPSHOT_SESSION_END] = obj.optBoolean("autoSnapshotOnSessionEnd", false)
            if (obj.has("editorMinimapEnabled")) prefs[Keys.EDITOR_MINIMAP_ENABLED] = obj.optBoolean("editorMinimapEnabled", false)
            if (obj.has("editorSplitPreviewEnabled")) prefs[Keys.EDITOR_SPLIT_PREVIEW_ENABLED] = obj.optBoolean("editorSplitPreviewEnabled", false)
            obj.optString("backupReminderFrequency").takeIf { it.isNotBlank() }?.let { raw ->
                runCatching { BackupReminderFrequency.valueOf(raw) }.getOrNull()?.let { prefs[Keys.BACKUP_REMINDER_FREQ] = it.name }
            }
            obj.optString("performanceMode").takeIf { it.isNotBlank() }?.let { raw ->
                runCatching { PerformanceMode.valueOf(raw) }.getOrNull()?.let { prefs[Keys.PERFORMANCE_MODE] = it.name }
            }
            obj.optString("animationSpeed").takeIf { it.isNotBlank() }?.let { raw ->
                runCatching { AnimationSpeed.valueOf(raw) }.getOrNull()?.let { prefs[Keys.ANIMATION_SPEED] = it.name }
            }
            if (obj.has("hapticFeedbackEnabled")) prefs[Keys.HAPTIC_FEEDBACK_ENABLED] = obj.optBoolean("hapticFeedbackEnabled", true)

            obj.optString("projectCardSize").takeIf { it.isNotBlank() }?.let { raw ->
                runCatching { ProjectCardSize.valueOf(raw) }.getOrNull()?.let { prefs[Keys.PROJECT_CARD_SIZE] = it.name }
            }
            if (obj.has("showProjectSize")) prefs[Keys.SHOW_PROJECT_SIZE] = obj.optBoolean("showProjectSize", true)
            if (obj.has("showProjectCategory")) prefs[Keys.SHOW_PROJECT_CATEGORY] = obj.optBoolean("showProjectCategory", true)
            if (obj.has("showProjectLastOpened")) prefs[Keys.SHOW_PROJECT_LAST_OPENED] = obj.optBoolean("showProjectLastOpened", true)
            if (obj.has("groupProjectsByCategory")) prefs[Keys.GROUP_PROJECTS_BY_CATEGORY] = obj.optBoolean("groupProjectsByCategory", false)
            if (obj.has("rememberProjectsScroll")) prefs[Keys.REMEMBER_PROJECTS_SCROLL] = obj.optBoolean("rememberProjectsScroll", true)

            if (obj.has("defaultFullScreen")) prefs[Keys.DEFAULT_FULL_SCREEN] = obj.optBoolean("defaultFullScreen", false)
            obj.optString("defaultOrientation").takeIf { it.isNotBlank() }?.let { raw ->
                runCatching { ProjectOrientation.valueOf(raw) }.getOrNull()?.let { prefs[Keys.DEFAULT_ORIENTATION] = it.name }
            }
            if (obj.has("defaultKeepScreenOn")) prefs[Keys.DEFAULT_KEEP_SCREEN_ON] = obj.optBoolean("defaultKeepScreenOn", false)
            obj.optString("defaultExternalLinkPolicy").takeIf { it.isNotBlank() }?.let { raw ->
                runCatching { ExternalLinkPolicy.valueOf(raw) }.getOrNull()?.let { prefs[Keys.DEFAULT_EXTERNAL_LINK_POLICY] = it.name }
            }
            obj.optString("runnerBackBehavior").takeIf { it.isNotBlank() }?.let { raw ->
                runCatching { RunnerBackBehavior.valueOf(raw) }.getOrNull()?.let { prefs[Keys.RUNNER_BACK_BEHAVIOR] = it.name }
            }
            if (obj.has("runnerConfirmBeforeExit")) prefs[Keys.RUNNER_CONFIRM_BEFORE_EXIT] = obj.optBoolean("runnerConfirmBeforeExit", false)
            obj.optString("runnerLoadingStyle").takeIf { it.isNotBlank() }?.let { raw ->
                runCatching { RunnerLoadingStyle.valueOf(raw) }.getOrNull()?.let { prefs[Keys.RUNNER_LOADING_STYLE] = it.name }
            }

            if (obj.has("showHomeGreeting")) prefs[Keys.SHOW_HOME_GREETING] = obj.optBoolean("showHomeGreeting", true)
            if (obj.has("homeItemsLimit")) prefs[Keys.HOME_ITEMS_LIMIT] = obj.optInt("homeItemsLimit", 6).coerceIn(3, 12)
            if (obj.has("homeSectionOrder")) prefs[Keys.HOME_SECTION_ORDER] = obj.optString("homeSectionOrder", "CONTINUE,STATS,QUICK_ACTIONS,RECENT,FAVORITES,RECENTLY_IMPORTED")
            if (obj.has("hiddenHomeSections")) prefs[Keys.HIDDEN_HOME_SECTIONS] = obj.optString("hiddenHomeSections", "")
            obj.optString("navBarStyle").takeIf { it.isNotBlank() }?.let { raw ->
                runCatching { NavBarStyle.valueOf(raw) }.getOrNull()?.let { prefs[Keys.NAV_BAR_STYLE] = it.name }
            }
            obj.optString("navLabelMode").takeIf { it.isNotBlank() }?.let { raw ->
                runCatching { NavLabelMode.valueOf(raw) }.getOrNull()?.let { prefs[Keys.NAV_LABEL_MODE] = it.name }
            }
            obj.optString("fabVisibility").takeIf { it.isNotBlank() }?.let { raw ->
                runCatching { FabVisibilityMode.valueOf(raw) }.getOrNull()?.let { prefs[Keys.FAB_VISIBILITY] = it.name }
            }
            obj.optString("fabPosition").takeIf { it.isNotBlank() }?.let { raw ->
                runCatching { FabPositionMode.valueOf(raw) }.getOrNull()?.let { prefs[Keys.FAB_POSITION] = it.name }
            }

            if (obj.has("editorAutoSaveDelayMs")) prefs[Keys.EDITOR_AUTO_SAVE_DELAY_MS] = obj.optInt("editorAutoSaveDelayMs", 1500).coerceIn(500, 5000)
            if (obj.has("editorFormatOnSave")) prefs[Keys.EDITOR_FORMAT_ON_SAVE] = obj.optBoolean("editorFormatOnSave", false)
            if (obj.has("editorAutoCloseBrackets")) prefs[Keys.EDITOR_AUTO_CLOSE_BRACKETS] = obj.optBoolean("editorAutoCloseBrackets", true)
            if (obj.has("editorShowSymbolBar")) prefs[Keys.EDITOR_SHOW_SYMBOL_BAR] = obj.optBoolean("editorShowSymbolBar", true)
            if (obj.has("editorCustomSymbols")) prefs[Keys.EDITOR_CUSTOM_SYMBOLS] = obj.optString("editorCustomSymbols", "< > / = \" ' { } ( ) [ ] ; : # . , ! & |")
            obj.optString("editorDefaultView").takeIf { it.isNotBlank() }?.let { raw ->
                runCatching { EditorDefaultView.valueOf(raw) }.getOrNull()?.let { prefs[Keys.EDITOR_DEFAULT_VIEW] = it.name }
            }

            obj.optString("transitionStyle").takeIf { it.isNotBlank() }?.let { raw ->
                runCatching { TransitionStyle.valueOf(raw) }.getOrNull()?.let { prefs[Keys.TRANSITION_STYLE] = it.name }
            }
            if (obj.has("bounceStrength")) prefs[Keys.BOUNCE_STRENGTH] = obj.optDouble("bounceStrength", 1.0).toFloat().coerceIn(0f, 1.5f)
            if (obj.has("hapticStrength")) prefs[Keys.HAPTIC_STRENGTH] = obj.optDouble("hapticStrength", 1.0).toFloat().coerceIn(0.25f, 1.5f)
            if (obj.has("hapticOnTabChange")) prefs[Keys.HAPTIC_ON_TAB_CHANGE] = obj.optBoolean("hapticOnTabChange", true)

            if (obj.has("serverMaxLogs")) prefs[Keys.SERVER_MAX_LOGS] = obj.optInt("serverMaxLogs", 500).coerceIn(50, 2000)
            if (obj.has("serverShowNotificationActions")) prefs[Keys.SERVER_SHOW_NOTIFICATION_ACTIONS] = obj.optBoolean("serverShowNotificationActions", true)
            if (obj.has("autoClearClipboardMinutes")) prefs[Keys.AUTO_CLEAR_CLIPBOARD_MINUTES] = obj.optInt("autoClearClipboardMinutes", 0).coerceIn(0, 60)
            if (obj.has("blockScreenshotsInApps")) prefs[Keys.BLOCK_SCREENSHOTS_IN_APPS] = obj.optBoolean("blockScreenshotsInApps", false)
            if (obj.has("trashRetentionDays")) prefs[Keys.TRASH_RETENTION_DAYS] = obj.optInt("trashRetentionDays", 30).coerceIn(1, 90)
            obj.optString("appLanguage").takeIf { it.isNotBlank() }?.let { raw ->
                runCatching { AppLanguage.valueOf(raw) }.getOrNull()?.let { prefs[Keys.APP_LANGUAGE] = it.name }
            }
            obj.optString("dateFormatStyle").takeIf { it.isNotBlank() }?.let { raw ->
                runCatching { DateFormatStyle.valueOf(raw) }.getOrNull()?.let { prefs[Keys.DATE_FORMAT_STYLE] = it.name }
            }
            obj.optString("storageUnitMode").takeIf { it.isNotBlank() }?.let { raw ->
                runCatching { StorageUnitMode.valueOf(raw) }.getOrNull()?.let { prefs[Keys.STORAGE_UNIT_MODE] = it.name }
            }
        }
    }

    suspend fun recordFailedLockAttempt(attempts: Int, lockoutUntilMs: Long) {
        context.dataStore.edit {
            it[Keys.FAILED_LOCK_ATTEMPTS] = attempts.coerceAtLeast(0)
            it[Keys.LOCKOUT_UNTIL_MS] = lockoutUntilMs.coerceAtLeast(0L)
        }
    }

    suspend fun clearLockAttempts() {
        context.dataStore.edit {
            it[Keys.FAILED_LOCK_ATTEMPTS] = 0
            it[Keys.LOCKOUT_UNTIL_MS] = 0L
        }
    }

    companion object {
        fun hashCredential(raw: String): String {
            val salted = "webnest_salt_v1::$raw"
            val digest = MessageDigest.getInstance("SHA-256").digest(salted.toByteArray())
            return digest.joinToString("") { "%02x".format(it) }
        }

        private fun decodeRecentEditorSessions(raw: String?): List<EditorRecentItem> {
            if (raw.isNullOrBlank()) return emptyList()
            return runCatching {
                val arr = JSONArray(raw)
                buildList {
                    for (i in 0 until arr.length()) {
                        val obj = arr.optJSONObject(i) ?: continue
                        val kind = obj.optString("kind")
                            .let { k -> runCatching { EditorRecentKind.valueOf(k) }.getOrNull() }
                            ?: continue
                        val id = obj.optString("id").takeIf { it.isNotBlank() } ?: continue
                        val title = obj.optString("title").takeIf { it.isNotBlank() } ?: continue
                        add(
                            EditorRecentItem(
                                id = id,
                                kind = kind,
                                title = title,
                                subtitle = obj.optString("subtitle", ""),
                                projectId = obj.optString("projectId").takeIf { it.isNotBlank() },
                                relativePath = obj.optString("relativePath").takeIf { it.isNotBlank() },
                                lastEditedAt = obj.optLong("lastEditedAt", 0L)
                            )
                        )
                    }
                }
            }.getOrDefault(emptyList())
        }

        private fun encodeRecentEditorSessions(items: List<EditorRecentItem>): String {
            val arr = JSONArray()
            items.forEach { item ->
                arr.put(
                    JSONObject().apply {
                        put("id", item.id)
                        put("kind", item.kind.name)
                        put("title", item.title)
                        put("subtitle", item.subtitle)
                        if (!item.projectId.isNullOrBlank()) put("projectId", item.projectId)
                        if (!item.relativePath.isNullOrBlank()) put("relativePath", item.relativePath)
                        put("lastEditedAt", item.lastEditedAt)
                    }
                )
            }
            return arr.toString()
        }
    }
}
