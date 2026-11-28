package com.example.ui.screens

import android.graphics.Color as AndroidColor
import android.os.Build
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BookmarkAdd
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Upload
import androidx.compose.material.icons.outlined.Code
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.AppIconShape
import com.example.data.AppIconSize
import com.example.data.BackgroundMode
import com.example.data.BuiltInThemeBundles
import com.example.data.ClayButtonShape
import com.example.data.ClayCardStyle
import com.example.data.ClayDensity
import com.example.data.ContrastLevel
import com.example.data.CustomThemePreset
import com.example.data.CustomThemePresetCodec
import com.example.data.FontWeightOption
import com.example.data.IconStyleMode
import com.example.data.PerformanceMode
import com.example.data.ReadyThemeBundle
import com.example.data.SurfaceTonePreset
import com.example.data.WebNestPreferences
import com.example.ui.components.ClayCapsuleButton
import com.example.ui.components.ClayCapsuleChip
import com.example.ui.components.ClayCard
import com.example.ui.components.ClayGroupContainer
import com.example.ui.components.ClayIconBadge
import com.example.ui.components.ClaySlider
import com.example.ui.components.ClaySunkenTextField
import com.example.ui.components.ClayToggleRow
import com.example.ui.components.clayRaised
import com.example.ui.components.rememberClayPalette
import com.example.ui.theme.AccentPreset
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.LocalWebNestMotion
import com.example.ui.theme.LocalWebNestStrings
import com.example.ui.theme.LocalWebNestVisualStyle
import com.example.ui.theme.ThemeMode
import com.example.ui.theme.TypographyPreset
import com.example.ui.theme.colorToHex
import com.example.ui.theme.parseHexColor
import com.example.viewmodel.WebNestViewModel
import java.util.Locale
import kotlin.math.roundToInt

private data class GradientPresetPair(
    val label: String,
    val startHex: String,
    val endHex: String
)

private val GradientPresetPairs = listOf(
    GradientPresetPair("Lavender Cloud", "#EAE6F8", "#F2EFE9"),
    GradientPresetPair("Mint Dew", "#DFF4EC", "#EDF6F9"),
    GradientPresetPair("Peach Dusk", "#FCE3D2", "#F7D9E3"),
    GradientPresetPair("Deep Twilight", "#1E1B2E", "#151924"),
    GradientPresetPair("Ocean Slate", "#172538", "#101622")
)

@OptIn(ExperimentalLayoutApi::class)
fun LazyListScope.appearanceSettingsItems(
    preferences: WebNestPreferences,
    viewModel: WebNestViewModel,
    onPickWallpaperImage: () -> Unit,
    onOpenSavePresetDialog: () -> Unit,
    onOpenExportThemeDialog: () -> Unit,
    onOpenImportThemeDialog: () -> Unit
) {
    item(key = "appearance_live_preview", contentType = "live_preview") {
        LiveThemePreviewCard(preferences = preferences)
    }

    item(key = "appearance_theme_presets", contentType = "settings_group") {
        val clay = rememberClayPalette()
        val customPresets = remember(preferences.customThemePresetsJson) {
            CustomThemePresetCodec.decodeList(preferences.customThemePresetsJson)
        }
        ClayGroupContainer {
            AppearanceSectionHeader(
                title = "Ready Theme Presets",
                subtitle = "One-tap bundles updating palette, surfaces, radius & shadows"
            )
            Spacer(modifier = Modifier.height(12.dp))
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(BuiltInThemeBundles, key = { it.id }) { bundle ->
                    ThemeBundleCard(
                        bundle = bundle,
                        selected = isBundleApproximateMatch(preferences, bundle),
                        onClick = { viewModel.applyThemeBundle(bundle) }
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))
            HorizontalDivider(color = clay.divider)
            Spacer(modifier = Modifier.height(12.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                ClayCapsuleButton(
                    onClick = onOpenSavePresetDialog,
                    containerColor = clay.periwinkle,
                    contentColor = clay.textPrimary,
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Filled.BookmarkAdd, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Save Preset", style = MaterialTheme.typography.labelMedium, maxLines = 1)
                }
                ClayCapsuleButton(
                    onClick = onOpenExportThemeDialog,
                    containerColor = clay.surface,
                    contentColor = clay.textPrimary,
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Filled.Upload, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Export", style = MaterialTheme.typography.labelMedium, maxLines = 1)
                }
                ClayCapsuleButton(
                    onClick = onOpenImportThemeDialog,
                    containerColor = clay.mint,
                    contentColor = clay.textPrimary,
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Filled.Download, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Import", style = MaterialTheme.typography.labelMedium, maxLines = 1)
                }
            }

            if (customPresets.isNotEmpty()) {
                Spacer(modifier = Modifier.height(14.dp))
                Text(
                    text = "My Saved Themes (${customPresets.size})",
                    style = MaterialTheme.typography.labelLarge,
                    color = clay.textPrimary
                )
                Spacer(modifier = Modifier.height(8.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    customPresets.forEach { preset ->
                        CustomPresetPill(
                            preset = preset,
                            onApply = { viewModel.importThemeConfigJsonString(preset.configJson) },
                            onDelete = { viewModel.deleteCustomThemePreset(preset.id) }
                        )
                    }
                }
            }
        }
    }

    item(key = "appearance_theme_mode_colors", contentType = "settings_group") {
        val clay = rememberClayPalette()
        val supportsDynamic = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S
        ClayGroupContainer {
            AppearanceSectionHeader(
                title = "Theme Mode & Dynamic Color",
                subtitle = "Light clay, dark charcoal, AMOLED black or Android 12+ Monet"
            )
            Spacer(modifier = Modifier.height(10.dp))
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                ThemeMode.entries.forEach { mode ->
                    ClayCapsuleChip(
                        selected = preferences.themeMode == mode,
                        onClick = { viewModel.setThemeMode(mode) },
                        label = mode.label,
                        modifier = Modifier.testTag("theme_mode_chip_${mode.name}")
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))
            ClayToggleRow(
                title = "AMOLED Pure Black",
                subtitle = "True #000000 canvas and high-contrast surfaces in Dark mode",
                checked = preferences.pureAmoled,
                onCheckedChange = { enabled ->
                    viewModel.setSurfaceStyle(
                        if (enabled) com.example.ui.theme.SurfaceThemeStyle.AMOLED
                        else com.example.ui.theme.SurfaceThemeStyle.STUDIO
                    )
                }
            )
            HorizontalDivider(color = clay.divider)
            ClayToggleRow(
                title = "Material You Dynamic Color",
                subtitle = if (supportsDynamic) {
                    "Extract primary, secondary and pastel accents from your device wallpaper"
                } else {
                    "Requires Android 12 or newer (unavailable on this OS version)"
                },
                checked = preferences.dynamicColorEnabled && supportsDynamic,
                onCheckedChange = { if (supportsDynamic) viewModel.setDynamicColorEnabled(it) }
            )

            Spacer(modifier = Modifier.height(12.dp))
            HorizontalDivider(color = clay.divider)
            Spacer(modifier = Modifier.height(14.dp))

            AppearanceSectionHeader(
                title = "Accent Presets & Custom Color",
                subtitle = "Pick a preset or dial exact HSV/Hex primary & secondary colors"
            )
            Spacer(modifier = Modifier.height(10.dp))
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                AccentPreset.entries.forEach { preset ->
                    val color = parseHexColor(preset.primaryHex)
                    val selected = preferences.accentPreset == preset && preferences.customPrimaryHex.isBlank()
                    ClayCapsuleChip(
                        selected = selected,
                        onClick = {
                            viewModel.setCustomPrimaryHex("")
                            viewModel.setAccentPreset(preset)
                        },
                        label = preset.label,
                        selectedColor = color,
                        selectedContentColor = Color.White,
                        leadingIcon = if (selected) Icons.Filled.Check else null,
                        modifier = Modifier.testTag("accent_preset_${preset.name}")
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))
            CustomAccentColorEditor(
                preferences = preferences,
                onUpdatePrimaryHex = { viewModel.setCustomPrimaryHex(it) },
                onUpdateSecondaryHex = { viewModel.setCustomSecondaryHex(it) }
            )
        }
    }

    item(key = "appearance_surface_contrast", contentType = "settings_group") {
        val clay = rememberClayPalette()
        ClayGroupContainer {
            AppearanceSectionHeader(
                title = "Surface Tone & Contrast",
                subtitle = "Adjust warm/cool clay base tint, contrast and section pastels"
            )
            Spacer(modifier = Modifier.height(10.dp))
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                SurfaceTonePreset.entries.forEach { tone ->
                    ClayCapsuleChip(
                        selected = preferences.surfaceTonePreset == tone,
                        onClick = { viewModel.setSurfaceTonePreset(tone) },
                        label = tone.label
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))
            AppearanceSectionHeader(
                title = "Contrast Level",
                subtitle = "Boost text & divider contrast for sunlight readability"
            )
            Spacer(modifier = Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ContrastLevel.entries.forEach { level ->
                    ClayCapsuleChip(
                        selected = preferences.contrastLevel == level,
                        onClick = { viewModel.setContrastLevel(level) },
                        label = level.label
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))
            HorizontalDivider(color = clay.divider)
            ClayToggleRow(
                title = "Tinted Surfaces",
                subtitle = "Subtly infuse background and cards with your accent hue",
                checked = preferences.tintedSurfaces,
                onCheckedChange = { viewModel.setTintedSurfaces(it) }
            )
            HorizontalDivider(color = clay.divider)
            ClayToggleRow(
                title = "Per-Section Accents",
                subtitle = "Use distinct pastel accents across Home stats and Settings badges",
                checked = preferences.perSectionAccents,
                onCheckedChange = { viewModel.setPerSectionAccents(it) }
            )
        }
    }

    item(key = "appearance_shapes_depth_density", contentType = "settings_group") {
        val clay = rememberClayPalette()
        ClayGroupContainer {
            AppearanceSectionHeader(
                title = "Card Style & Shapes",
                subtitle = "Control surface style, corner roundness, buttons and spacing density"
            )
            Spacer(modifier = Modifier.height(10.dp))
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                ClayCardStyle.entries.forEach { style ->
                    ClayCapsuleChip(
                        selected = preferences.cardStyle == style,
                        onClick = { viewModel.setCardStyle(style) },
                        label = style.label
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))
            Text(
                text = "Button Shape",
                style = MaterialTheme.typography.titleSmall,
                color = clay.textPrimary
            )
            Spacer(modifier = Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ClayButtonShape.entries.forEach { shape ->
                    ClayCapsuleChip(
                        selected = preferences.buttonShape == shape,
                        onClick = { viewModel.setButtonShape(shape) },
                        label = shape.label
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))
            SliderSettingRow(
                label = "Card Corner Radius",
                valueText = "${preferences.cardCornerRadiusDp.roundToInt()} dp",
                value = preferences.cardCornerRadiusDp,
                onValueChange = { viewModel.setCardCornerRadiusDp(it) },
                valueRange = 8f..32f,
                steps = 11
            )

            HorizontalDivider(color = clay.divider)
            Spacer(modifier = Modifier.height(12.dp))

            AppearanceSectionHeader(
                title = "Clay 3D Depth",
                subtitle = if (preferences.performanceMode == PerformanceMode.MAX) {
                    "Performance Mode 'Max' is active — switch to Balanced/Off to render shadows"
                } else {
                    "Dial shadow weight, spread softness and top highlight glow"
                }
            )
            Spacer(modifier = Modifier.height(8.dp))
            SliderSettingRow(
                label = "Shadow Intensity",
                valueText = "${(preferences.shadowIntensity * 100).roundToInt()}%",
                value = preferences.shadowIntensity,
                onValueChange = { viewModel.setShadowIntensity(it) },
                valueRange = 0f..1.5f
            )
            SliderSettingRow(
                label = "Shadow Softness",
                valueText = "${(preferences.shadowSoftness * 100).roundToInt()}%",
                value = preferences.shadowSoftness,
                onValueChange = { viewModel.setShadowSoftness(it) },
                valueRange = 0.5f..1.5f
            )
            SliderSettingRow(
                label = "Highlight Strength",
                valueText = "${(preferences.highlightStrength * 100).roundToInt()}%",
                value = preferences.highlightStrength,
                onValueChange = { viewModel.setHighlightStrength(it) },
                valueRange = 0f..1.5f
            )

            HorizontalDivider(color = clay.divider)
            Spacer(modifier = Modifier.height(12.dp))

            Text(
                text = "UI Density",
                style = MaterialTheme.typography.titleSmall,
                color = clay.textPrimary
            )
            Spacer(modifier = Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ClayDensity.entries.forEach { d ->
                    ClayCapsuleChip(
                        selected = preferences.density == d,
                        onClick = { viewModel.setDensity(d) },
                        label = d.label
                    )
                }
            }
        }
    }

    item(key = "appearance_typography", contentType = "settings_group") {
        val clay = rememberClayPalette()
        ClayGroupContainer {
            AppearanceSectionHeader(
                title = "Typography Studio",
                subtitle = "Font family (incl. বাংলা), text scale, weight, line & letter spacing"
            )
            Spacer(modifier = Modifier.height(10.dp))
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                TypographyPreset.entries.forEach { preset ->
                    ClayCapsuleChip(
                        selected = preferences.typographyPreset == preset,
                        onClick = { viewModel.setTypographyPreset(preset) },
                        label = preset.label
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))
            SliderSettingRow(
                label = "Text Scale",
                valueText = "${(preferences.fontScale * 100).roundToInt()}%",
                value = preferences.fontScale,
                onValueChange = { viewModel.setFontScale(it) },
                valueRange = 0.85f..1.25f,
                steps = 7
            )

            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = "Font Weight",
                style = MaterialTheme.typography.titleSmall,
                color = clay.textPrimary
            )
            Spacer(modifier = Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FontWeightOption.entries.forEach { weight ->
                    ClayCapsuleChip(
                        selected = preferences.fontWeightOption == weight,
                        onClick = { viewModel.setFontWeightOption(weight) },
                        label = weight.label
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))
            SliderSettingRow(
                label = "Line Spacing",
                valueText = String.format(Locale.US, "%.2fx", preferences.lineSpacingMultiplier),
                value = preferences.lineSpacingMultiplier,
                onValueChange = { viewModel.setLineSpacingMultiplier(it) },
                valueRange = 0.95f..1.4f
            )
            SliderSettingRow(
                label = "Letter Spacing",
                valueText = String.format(Locale.US, "%+.2f sp", preferences.letterSpacingSp),
                value = preferences.letterSpacingSp,
                onValueChange = { viewModel.setLetterSpacingSp(it) },
                valueRange = -0.5f..1.5f
            )
        }
    }

    item(key = "appearance_background_icons", contentType = "settings_group") {
        val clay = rememberClayPalette()
        ClayGroupContainer {
            AppearanceSectionHeader(
                title = "Background & Wallpaper",
                subtitle = "Solid, gradients, procedural grain/grids or a custom gallery photo"
            )
            Spacer(modifier = Modifier.height(10.dp))
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                BackgroundMode.entries.forEach { mode ->
                    ClayCapsuleChip(
                        selected = preferences.backgroundMode == mode,
                        onClick = { viewModel.setBackgroundMode(mode) },
                        label = mode.label
                    )
                }
            }

            if (preferences.backgroundMode == BackgroundMode.GRADIENT) {
                Spacer(modifier = Modifier.height(12.dp))
                Text(
                    text = "Gradient Palette",
                    style = MaterialTheme.typography.titleSmall,
                    color = clay.textPrimary
                )
                Spacer(modifier = Modifier.height(8.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    GradientPresetPairs.forEach { pair ->
                        val active = preferences.gradientStartHex.equals(pair.startHex, true) &&
                            preferences.gradientEndHex.equals(pair.endHex, true)
                        ClayCapsuleChip(
                            selected = active,
                            onClick = { viewModel.setGradientColors(pair.startHex, pair.endHex) },
                            label = pair.label
                        )
                    }
                }
                Spacer(modifier = Modifier.height(10.dp))
                SliderSettingRow(
                    label = "Gradient Angle",
                    valueText = "${preferences.gradientAngleDeg.roundToInt()}°",
                    value = preferences.gradientAngleDeg,
                    onValueChange = { viewModel.setGradientAngleDeg(it) },
                    valueRange = 0f..360f
                )
            }

            if (preferences.backgroundMode == BackgroundMode.CUSTOM_IMAGE) {
                Spacer(modifier = Modifier.height(12.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    ClayCapsuleButton(
                        onClick = onPickWallpaperImage,
                        containerColor = clay.periwinkle,
                        contentColor = clay.textPrimary,
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Filled.Image, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            if (preferences.customBgImagePath.isBlank()) "Pick Image" else "Change Image",
                            style = MaterialTheme.typography.labelLarge
                        )
                    }
                    if (preferences.customBgImagePath.isNotBlank()) {
                        ClayCapsuleButton(
                            onClick = { viewModel.clearCustomBackgroundImage() },
                            containerColor = clay.peach,
                            contentColor = clay.textPrimary
                        ) {
                            Text("Remove", style = MaterialTheme.typography.labelLarge)
                        }
                    }
                }
                Spacer(modifier = Modifier.height(10.dp))
                SliderSettingRow(
                    label = "Wallpaper Blur",
                    valueText = "${preferences.bgBlurRadius.roundToInt()} dp",
                    value = preferences.bgBlurRadius,
                    onValueChange = { viewModel.setBgBlurRadius(it) },
                    valueRange = 0f..25f
                )
                SliderSettingRow(
                    label = "Wallpaper Dim",
                    valueText = "${(preferences.bgDimAlpha * 100).roundToInt()}%",
                    value = preferences.bgDimAlpha,
                    onValueChange = { viewModel.setBgDimAlpha(it) },
                    valueRange = 0f..0.85f
                )
            }

            if (preferences.backgroundMode in setOf(
                    BackgroundMode.CUSTOM_IMAGE,
                    BackgroundMode.SUBTLE_GRID,
                    BackgroundMode.DOT_GRID
                )
            ) {
                ClayToggleRow(
                    title = "Background Parallax Shift",
                    subtitle = "Subtle depth motion when switching bottom tabs",
                    checked = preferences.bgParallaxEnabled,
                    onCheckedChange = { viewModel.setBgParallaxEnabled(it) }
                )
            }

            Spacer(modifier = Modifier.height(12.dp))
            HorizontalDivider(color = clay.divider)
            Spacer(modifier = Modifier.height(12.dp))

            AppearanceSectionHeader(
                title = "Icons & Badges",
                subtitle = "Filled/outlined icon emphasis, container shape & size"
            )
            Spacer(modifier = Modifier.height(10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                IconStyleMode.entries.forEach { mode ->
                    ClayCapsuleChip(
                        selected = preferences.iconStyleMode == mode,
                        onClick = { viewModel.setIconStyleMode(mode) },
                        label = mode.label
                    )
                }
            }
            Spacer(modifier = Modifier.height(10.dp))
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                AppIconShape.entries.forEach { shape ->
                    ClayCapsuleChip(
                        selected = preferences.iconShape == shape,
                        onClick = { viewModel.setIconShape(shape) },
                        label = shape.label
                    )
                }
            }
            Spacer(modifier = Modifier.height(10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                AppIconSize.entries.forEach { size ->
                    ClayCapsuleChip(
                        selected = preferences.iconSize == size,
                        onClick = { viewModel.setIconSize(size) },
                        label = "${size.label} (${size.sizeDp}dp)"
                    )
                }
            }
        }
    }
}

@Composable
private fun LiveThemePreviewCard(preferences: WebNestPreferences) {
    val clay = rememberClayPalette()
    val strings = LocalWebNestStrings.current
    val visualStyle = LocalWebNestVisualStyle.current
    val iconShapeCorner = when (preferences.iconShape) {
        AppIconShape.SQUIRCLE -> (preferences.iconSize.sizeDp * 0.34f).dp
        AppIconShape.ROUNDED_SQUARE -> 12.dp
        AppIconShape.CIRCLE -> 100.dp
        AppIconShape.HEX_CUT -> 6.dp
    }
    val previewIcon = if (visualStyle.iconStyleMode == IconStyleMode.FILLED) {
        Icons.Filled.Code
    } else {
        Icons.Outlined.Code
    }
    val paletteIcon = if (visualStyle.iconStyleMode == IconStyleMode.FILLED) {
        Icons.Filled.Palette
    } else {
        Icons.Outlined.Palette
    }
    val motion = LocalWebNestMotion.current

    ClayCard(
        containerColor = clay.surface,
        elevation = 6.dp
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            ClayIconBadge(
                icon = previewIcon,
                containerColor = clay.periwinkle,
                size = preferences.iconSize.sizeDp.dp.coerceIn(42.dp, 64.dp),
                iconSize = 22.dp,
                cornerRadius = iconShapeCorner
            )
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = strings.livePreviewTitle,
                    style = MaterialTheme.typography.titleMedium,
                    color = clay.textPrimary
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = strings.livePreviewBody,
                    style = MaterialTheme.typography.bodySmall,
                    color = clay.textSecondary
                )
            }
        }

        Spacer(modifier = Modifier.height(14.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            val previewBtnShape = RoundedCornerShape(visualStyle.buttonShape.cornerDp.dp)
            Row(
                modifier = Modifier
                    .clayRaised(
                        surfaceColor = MaterialTheme.colorScheme.primary,
                        highlightColor = clay.highlightShadow,
                        shadowColor = clay.dropShadow,
                        cornerRadius = visualStyle.buttonShape.cornerDp.dp,
                        elevation = 4.dp,
                        isDark = clay.isDark,
                        flatTonalOnly = motion.shadowsDisabled,
                        shadowIntensity = visualStyle.shadowIntensity,
                        shadowSoftness = visualStyle.shadowSoftness,
                        highlightStrength = visualStyle.highlightStrength
                    )
                    .clip(previewBtnShape)
                    .padding(horizontal = 14.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    paletteIcon,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onPrimary,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    "Primary",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onPrimary
                )
            }
            Row(
                modifier = Modifier
                    .clayRaised(
                        surfaceColor = MaterialTheme.colorScheme.secondary,
                        highlightColor = clay.highlightShadow,
                        shadowColor = clay.dropShadow,
                        cornerRadius = 100.dp,
                        elevation = 3.dp,
                        isDark = clay.isDark,
                        flatTonalOnly = motion.shadowsDisabled,
                        shadowIntensity = visualStyle.shadowIntensity,
                        shadowSoftness = visualStyle.shadowSoftness,
                        highlightStrength = visualStyle.highlightStrength
                    )
                    .clip(CircleShape)
                    .padding(horizontal = 14.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    "Secondary",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSecondary
                )
            }
            Spacer(modifier = Modifier.weight(1f))
            Text(
                text = "<div>",
                fontFamily = JetBrainsMonoFamily,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.primary
            )
        }
    }
}

@Composable
private fun ThemeBundleCard(
    bundle: ReadyThemeBundle,
    selected: Boolean,
    onClick: () -> Unit
) {
    val clay = rememberClayPalette()
    val swatch = remember(bundle.previewColorHex) { parseHexColor(bundle.previewColorHex) }
    ClayCard(
        containerColor = if (selected) clay.periwinkle else clay.surface,
        elevation = if (selected) 5.dp else 3.dp,
        cornerRadius = 20.dp,
        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
        onClick = onClick,
        modifier = Modifier
            .width(142.dp)
            .then(
                if (selected) Modifier.border(1.5.dp, MaterialTheme.colorScheme.primary, RoundedCornerShape(20.dp))
                else Modifier
            )
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(18.dp)
                    .clip(CircleShape)
                    .background(swatch)
                    .border(1.5.dp, Color.White.copy(alpha = 0.7f), CircleShape)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = bundle.name,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
                color = clay.textPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = bundle.subtitle,
            style = MaterialTheme.typography.bodySmall,
            color = clay.textSecondary,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun CustomPresetPill(
    preset: CustomThemePreset,
    onApply: () -> Unit,
    onDelete: () -> Unit
) {
    val clay = rememberClayPalette()
    val swatch = remember(preset.previewColorHex) { parseHexColor(preset.previewColorHex) }
    ClayCard(
        containerColor = clay.surface,
        cornerRadius = 100.dp,
        elevation = 2.dp,
        contentPadding = PaddingValues(start = 12.dp, end = 4.dp, top = 4.dp, bottom = 4.dp),
        onClick = onApply
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(12.dp)
                    .clip(CircleShape)
                    .background(swatch)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = preset.name,
                style = MaterialTheme.typography.labelMedium,
                color = clay.textPrimary,
                maxLines = 1
            )
            IconButton(
                onClick = onDelete,
                modifier = Modifier.size(28.dp)
            ) {
                Icon(
                    imageVector = Icons.Filled.Close,
                    contentDescription = "Delete preset",
                    tint = clay.textSecondary,
                    modifier = Modifier.size(14.dp)
                )
            }
        }
    }
}

@Composable
private fun CustomAccentColorEditor(
    preferences: WebNestPreferences,
    onUpdatePrimaryHex: (String) -> Unit,
    onUpdateSecondaryHex: (String) -> Unit
) {
    val clay = rememberClayPalette()
    var editingTarget by remember { mutableIntStateOf(0) } // 0 = primary, 1 = secondary
    val fallbackPrimary = MaterialTheme.colorScheme.primary
    val fallbackSecondary = MaterialTheme.colorScheme.secondary

    val activeHex = if (editingTarget == 0) {
        preferences.customPrimaryHex.ifBlank { colorToHex(fallbackPrimary) }
    } else {
        preferences.customSecondaryHex.ifBlank { colorToHex(fallbackSecondary) }
    }
    var hexInput by remember(editingTarget, activeHex) { mutableStateOf(activeHex) }

    val activeColor = remember(activeHex, fallbackPrimary, fallbackSecondary) {
        parseHexColor(activeHex, if (editingTarget == 0) fallbackPrimary else fallbackSecondary)
    }

    val initialHsv = remember(editingTarget, activeColor) {
        FloatArray(3).also { AndroidColor.colorToHSV(activeColor.toArgb(), it) }
    }
    var hue by remember(editingTarget, activeColor) { mutableFloatStateOf(initialHsv[0]) }
    var sat by remember(editingTarget, activeColor) { mutableFloatStateOf(initialHsv[1]) }
    var value by remember(editingTarget, activeColor) { mutableFloatStateOf(initialHsv[2].coerceAtLeast(0.15f)) }

    fun emitHsv(h: Float, s: Float, v: Float) {
        val colorInt = AndroidColor.HSVToColor(floatArrayOf(h.coerceIn(0f, 360f), s.coerceIn(0f, 1f), v.coerceIn(0.15f, 1f)))
        val hex = colorToHex(Color(colorInt))
        hexInput = hex
        if (editingTarget == 0) onUpdatePrimaryHex(hex) else onUpdateSecondaryHex(hex)
    }

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            ClayCapsuleChip(
                selected = editingTarget == 0,
                onClick = { editingTarget = 0 },
                label = "Custom Primary"
            )
            ClayCapsuleChip(
                selected = editingTarget == 1,
                onClick = { editingTarget = 1 },
                label = "Secondary Accent"
            )
        }

        // Hue rainbow strip visual indicator
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(10.dp)
                .clip(RoundedCornerShape(100.dp))
                .background(
                    Brush.horizontalGradient(
                        listOf(
                            Color.Red, Color.Yellow, Color.Green, Color.Cyan, Color.Blue, Color.Magenta, Color.Red
                        )
                    )
                )
        )

        SliderSettingRow(
            label = "Hue",
            valueText = "${hue.roundToInt()}°",
            value = hue,
            onValueChange = {
                hue = it
                emitHsv(it, sat, value)
            },
            valueRange = 0f..360f
        )
        SliderSettingRow(
            label = "Saturation",
            valueText = "${(sat * 100).roundToInt()}%",
            value = sat,
            onValueChange = {
                sat = it
                emitHsv(hue, it, value)
            },
            valueRange = 0f..1f
        )
        SliderSettingRow(
            label = "Brightness",
            valueText = "${(value * 100).roundToInt()}%",
            value = value,
            onValueChange = {
                value = it
                emitHsv(hue, sat, it)
            },
            valueRange = 0.15f..1f
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(CircleShape)
                    .background(activeColor)
                    .border(1.5.dp, clay.divider, CircleShape)
            )
            ClaySunkenTextField(
                value = hexInput,
                onValueChange = { raw ->
                    val cleaned = raw.uppercase(Locale.US).filter { it == '#' || it in '0'..'9' || it in 'A'..'F' }.take(7)
                    hexInput = cleaned
                    if (cleaned.length == 7 && cleaned.startsWith("#")) {
                        if (editingTarget == 0) onUpdatePrimaryHex(cleaned) else onUpdateSecondaryHex(cleaned)
                    }
                },
                placeholder = "#5F6DF2",
                cornerRadius = 18.dp,
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                modifier = Modifier.weight(1f)
            )
            TextButton(
                onClick = {
                    if (editingTarget == 0) onUpdatePrimaryHex("") else onUpdateSecondaryHex("")
                }
            ) {
                Text("Auto", color = MaterialTheme.colorScheme.primary)
            }
        }
    }
}

@Composable
fun SliderSettingRow(
    label: String,
    valueText: String,
    value: Float,
    onValueChange: (Float) -> Unit,
    valueRange: ClosedFloatingPointRange<Float>,
    steps: Int = 0
) {
    val clay = rememberClayPalette()
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.titleSmall,
                color = clay.textPrimary
            )
            Text(
                text = valueText,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.primary
            )
        }
        Spacer(modifier = Modifier.height(4.dp))
        ClaySlider(
            value = value,
            onValueChange = onValueChange,
            valueRange = valueRange,
            steps = steps
        )
    }
}

@Composable
fun AppearanceSectionHeader(
    title: String,
    subtitle: String
) {
    val clay = rememberClayPalette()
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            color = clay.textPrimary
        )
        Text(
            text = subtitle,
            style = MaterialTheme.typography.bodySmall,
            color = clay.textSecondary
        )
    }
}

@Composable
fun SaveCustomPresetDialog(
    onDismiss: () -> Unit,
    onSave: (String) -> Unit
) {
    val clay = rememberClayPalette()
    var name by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = clay.surface,
        shape = RoundedCornerShape(28.dp),
        title = { Text("Save Theme Preset", color = clay.textPrimary) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    "Save your current colors, card style, radius, depth, font & background as a reusable preset.",
                    style = MaterialTheme.typography.bodySmall,
                    color = clay.textSecondary
                )
                ClaySunkenTextField(
                    value = name,
                    onValueChange = { name = it.take(32) },
                    placeholder = "My Studio Theme",
                    cornerRadius = 18.dp,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            ClayCapsuleButton(
                onClick = { if (name.isNotBlank()) onSave(name.trim()) },
                enabled = name.isNotBlank(),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp)
            ) { Text("Save") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel", color = clay.textSecondary) }
        }
    )
}

@Composable
fun ThemeJsonExportDialog(
    title: String,
    jsonText: String,
    onCopy: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val clay = rememberClayPalette()
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = clay.surface,
        shape = RoundedCornerShape(28.dp),
        title = { Text(title, color = clay.textPrimary) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = jsonText,
                    fontFamily = JetBrainsMonoFamily,
                    style = MaterialTheme.typography.bodySmall,
                    color = clay.textPrimary,
                    maxLines = 12,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(clay.sunken)
                        .padding(12.dp)
                )
            }
        },
        confirmButton = {
            ClayCapsuleButton(
                onClick = {
                    onCopy(jsonText)
                    onDismiss()
                },
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp)
            ) {
                Icon(Icons.Filled.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Copy JSON")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Close", color = clay.textSecondary) }
        }
    )
}

@Composable
fun ThemeJsonImportDialog(
    title: String,
    hint: String,
    onApply: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val clay = rememberClayPalette()
    var input by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = clay.surface,
        shape = RoundedCornerShape(28.dp),
        title = { Text(title, color = clay.textPrimary) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(hint, style = MaterialTheme.typography.bodySmall, color = clay.textSecondary)
                ClaySunkenTextField(
                    value = input,
                    onValueChange = { input = it },
                    placeholder = "{ \"themeMode\": \"DARK\", ... }",
                    singleLine = false,
                    minLines = 4,
                    maxLines = 8,
                    cornerRadius = 18.dp,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            ClayCapsuleButton(
                onClick = { onApply(input) },
                enabled = input.isNotBlank(),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp)
            ) { Text("Apply") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel", color = clay.textSecondary) }
        }
    )
}

private fun isBundleApproximateMatch(
    prefs: WebNestPreferences,
    bundle: ReadyThemeBundle
): Boolean {
    return prefs.themeMode == bundle.themeMode &&
        prefs.pureAmoled == bundle.pureAmoled &&
        prefs.accentPreset == bundle.accentPreset &&
        prefs.customPrimaryHex.equals(bundle.customPrimaryHex, ignoreCase = true) &&
        prefs.surfaceTonePreset == bundle.surfaceTonePreset &&
        prefs.cardStyle == bundle.cardStyle &&
        !prefs.dynamicColorEnabled
}
