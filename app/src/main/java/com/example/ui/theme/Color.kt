package com.example.ui.theme

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import com.example.data.ContrastLevel
import com.example.data.SurfaceTonePreset

enum class AccentPreset(
    val label: String,
    val primaryHex: String,
    val darkAccent: Color,
    val lightAccent: Color
) {
    INDIGO(
        label = "Periwinkle",
        primaryHex = "#5F6DF2",
        darkAccent = Color(0xFF8390FA),
        lightAccent = Color(0xFF5361E8)
    ),
    CYAN(
        label = "Sky",
        primaryHex = "#2A9DF4",
        darkAccent = Color(0xFF56B4F9),
        lightAccent = Color(0xFF1A87DB)
    ),
    EMERALD(
        label = "Mint",
        primaryHex = "#26A67E",
        darkAccent = Color(0xFF47C79F),
        lightAccent = Color(0xFF1B8F6B)
    ),
    AMBER(
        label = "Peach",
        primaryHex = "#E68A3E",
        darkAccent = Color(0xFFF3A766),
        lightAccent = Color(0xFFD67629)
    ),
    ROSE(
        label = "Coral",
        primaryHex = "#E85D75",
        darkAccent = Color(0xFFF37D91),
        lightAccent = Color(0xFFD94761)
    ),
    VIOLET(
        label = "Lilac",
        primaryHex = "#8A63E8",
        darkAccent = Color(0xFFA788F5),
        lightAccent = Color(0xFF764ED9)
    )
}

enum class SurfaceThemeStyle(val label: String) {
    STUDIO("Soft Clay"),
    OBSIDIAN("Deep Slate"),
    AMOLED("Charcoal")
}

@Immutable
data class ClayPalette(
    val isDark: Boolean,
    val background: Color,
    val surface: Color,
    val sunken: Color,
    val highlightShadow: Color,
    val dropShadow: Color,
    val divider: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val periwinkle: Color,
    val mint: Color,
    val peach: Color,
    val lilac: Color,
    val sand: Color,
    val sky: Color,
    val rose: Color
)

val LightClayPalette = ClayPalette(
    isDark = false,
    background = Color(0xFFF2EFE9),
    surface = Color(0xFFFAF8F4),
    sunken = Color(0xFFE7E2D8),
    highlightShadow = Color(0xFFFFFFFF),
    dropShadow = Color(0xFFD4CEC3),
    divider = Color(0xFFE2DCD0),
    textPrimary = Color(0xFF1B1D26),
    textSecondary = Color(0xFF555A6B),
    periwinkle = Color(0xFFDFE4FB),
    mint = Color(0xFFD7F2E5),
    peach = Color(0xFFFCE2D4),
    lilac = Color(0xFFECE0FA),
    sand = Color(0xFFF7ECD0),
    sky = Color(0xFFD8EEFA),
    rose = Color(0xFFFADCE6)
)

val DarkClayPalette = ClayPalette(
    isDark = true,
    background = Color(0xFF212329),
    surface = Color(0xFF2B2E36),
    sunken = Color(0xFF181A1F),
    highlightShadow = Color(0xFF3A3E4A),
    dropShadow = Color(0xFF141519),
    divider = Color(0xFF353944),
    textPrimary = Color(0xFFF3F4F8),
    textSecondary = Color(0xFFA9AFBF),
    periwinkle = Color(0xFF343C5E),
    mint = Color(0xFF27473D),
    peach = Color(0xFF4F382F),
    lilac = Color(0xFF413459),
    sand = Color(0xFF4A422D),
    sky = Color(0xFF294154),
    rose = Color(0xFF50303E)
)

fun buildBaseClayPalette(
    isDark: Boolean,
    surfaceTone: SurfaceTonePreset,
    pureAmoled: Boolean
): ClayPalette {
    if (!isDark) {
        return when (surfaceTone) {
            SurfaceTonePreset.SOFT_CLAY -> LightClayPalette
            SurfaceTonePreset.WARM_LINEN -> LightClayPalette.copy(
                background = Color(0xFFF5EFE6),
                surface = Color(0xFFFDF8F1),
                sunken = Color(0xFFEADFCC),
                dropShadow = Color(0xFFD8CBBA),
                divider = Color(0xFFE4D8C6)
            )
            SurfaceTonePreset.COOL_SLATE -> LightClayPalette.copy(
                background = Color(0xFFEBEEF5),
                surface = Color(0xFFF7F9FC),
                sunken = Color(0xFFDCE1EC),
                dropShadow = Color(0xFFC6CEDD),
                divider = Color(0xFFD5DCE8)
            )
            SurfaceTonePreset.PURE_MINT -> LightClayPalette.copy(
                background = Color(0xFFEAF3EE),
                surface = Color(0xFFF5FAF7),
                sunken = Color(0xFFD7E8DF),
                dropShadow = Color(0xFFC1D6CB),
                divider = Color(0xFFCEE0D6)
            )
            SurfaceTonePreset.ROSE_QUARTZ -> LightClayPalette.copy(
                background = Color(0xFFF5ECEF),
                surface = Color(0xFFFDF7F9),
                sunken = Color(0xFFEBD9E0),
                dropShadow = Color(0xFFD6C0C8),
                divider = Color(0xFFE3CED6)
            )
            SurfaceTonePreset.DEEP_OBSIDIAN -> LightClayPalette.copy(
                background = Color(0xFFE6E8EF),
                surface = Color(0xFFF3F5FA),
                sunken = Color(0xFFD4D8E3),
                dropShadow = Color(0xFFBFC4D2),
                divider = Color(0xFFCFD4E0)
            )
        }
    }

    if (pureAmoled) {
        return DarkClayPalette.copy(
            background = Color(0xFF000000),
            surface = Color(0xFF0E1014),
            sunken = Color(0xFF07080A),
            highlightShadow = Color(0xFF22252E),
            dropShadow = Color(0xFF000000),
            divider = Color(0xFF242834)
        )
    }

    return when (surfaceTone) {
        SurfaceTonePreset.SOFT_CLAY -> DarkClayPalette
        SurfaceTonePreset.WARM_LINEN -> DarkClayPalette.copy(
            background = Color(0xFF23201E),
            surface = Color(0xFF2E2A27),
            sunken = Color(0xFF1A1715),
            highlightShadow = Color(0xFF403A35),
            dropShadow = Color(0xFF13110F),
            divider = Color(0xFF3C3632)
        )
        SurfaceTonePreset.COOL_SLATE -> DarkClayPalette.copy(
            background = Color(0xFF1B202A),
            surface = Color(0xFF242B38),
            sunken = Color(0xFF141820),
            highlightShadow = Color(0xFF333D4F),
            dropShadow = Color(0xFF0F131A),
            divider = Color(0xFF303848)
        )
        SurfaceTonePreset.PURE_MINT -> DarkClayPalette.copy(
            background = Color(0xFF192320),
            surface = Color(0xFF222E2A),
            sunken = Color(0xFF121A17),
            highlightShadow = Color(0xFF2F403A),
            dropShadow = Color(0xFF0E1412),
            divider = Color(0xFF2B3A35)
        )
        SurfaceTonePreset.ROSE_QUARTZ -> DarkClayPalette.copy(
            background = Color(0xFF241C20),
            surface = Color(0xFF30252A),
            sunken = Color(0xFF1B1417),
            highlightShadow = Color(0xFF42343A),
            dropShadow = Color(0xFF140F11),
            divider = Color(0xFF3D2E35)
        )
        SurfaceTonePreset.DEEP_OBSIDIAN -> DarkClayPalette.copy(
            background = Color(0xFF14161C),
            surface = Color(0xFF1D2028),
            sunken = Color(0xFF0E1015),
            highlightShadow = Color(0xFF2C303D),
            dropShadow = Color(0xFF090B0E),
            divider = Color(0xFF292D38)
        )
    }
}

fun ClayPalette.applyTintAndContrast(
    primary: Color,
    tintedSurfaces: Boolean,
    contrastLevel: ContrastLevel
): ClayPalette {
    var result = this
    if (tintedSurfaces) {
        val bgTint = if (isDark) 0.08f else 0.06f
        val sfTint = if (isDark) 0.11f else 0.07f
        val skTint = if (isDark) 0.09f else 0.08f
        result = result.copy(
            background = lerp(result.background, primary, bgTint),
            surface = lerp(result.surface, primary, sfTint),
            sunken = lerp(result.sunken, primary, skTint),
            divider = lerp(result.divider, primary, 0.12f)
        )
    }
    if (contrastLevel == ContrastLevel.HIGH) {
        result = if (isDark) {
            result.copy(
                textPrimary = Color(0xFFFFFFFF),
                textSecondary = Color(0xFFD1D6E5),
                divider = lerp(result.divider, Color.White, 0.25f)
            )
        } else {
            result.copy(
                textPrimary = Color(0xFF0D0F14),
                textSecondary = Color(0xFF2E3342),
                divider = lerp(result.divider, Color.Black, 0.22f)
            )
        }
    }
    return result
}

// Stable high-contrast pastel colors for auto-generated letter app icons
val LightLetterIconPastels = listOf(
    Color(0xFFDFE4FB), // Periwinkle
    Color(0xFFD7F2E5), // Mint
    Color(0xFFFCE2D4), // Peach
    Color(0xFFECE0FA), // Lilac
    Color(0xFFF7ECD0), // Sand
    Color(0xFFD8EEFA), // Sky
    Color(0xFFFADCE6), // Rose
    Color(0xFFE1F2D5)  // Sage
)

val DarkLetterIconPastels = listOf(
    Color(0xFF3B456E),
    Color(0xFF2D5447),
    Color(0xFF5E4136),
    Color(0xFF4D3D6B),
    Color(0xFF594E34),
    Color(0xFF2F4D63),
    Color(0xFF5E3647),
    Color(0xFF395434)
)

val ProjectPaletteColors = listOf(
    "#5F6DF2",
    "#2A9DF4",
    "#26A67E",
    "#E68A3E",
    "#E85D75",
    "#8A63E8",
    "#6B7280",
    "#EC6AA0"
)

fun parseHexColor(hex: String, fallback: Color = Color(0xFF5F6DF2)): Color {
    return try {
        val clean = hex.trim().removePrefix("#")
        if (clean.length != 6 && clean.length != 8) return fallback
        val value = clean.toLong(16)
        if (clean.length == 6) {
            Color(value or 0xFF000000)
        } else {
            Color(value)
        }
    } catch (_: Exception) {
        fallback
    }
}

fun colorToHex(color: Color): String {
    val r = (color.red * 255).toInt().coerceIn(0, 255)
    val g = (color.green * 255).toInt().coerceIn(0, 255)
    val b = (color.blue * 255).toInt().coerceIn(0, 255)
    return "#%02X%02X%02X".format(r, g, b)
}
