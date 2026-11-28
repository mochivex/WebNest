package com.example.ui.theme

import android.database.ContentObserver
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.data.AnimationSpeed
import com.example.data.AppLanguage
import com.example.data.ClayButtonShape
import com.example.data.ClayCardStyle
import com.example.data.ClayDensity
import com.example.data.ContrastLevel
import com.example.data.DateFormatStyle
import com.example.data.FontWeightOption
import com.example.data.IconStyleMode
import com.example.data.PerformanceMode
import com.example.data.StorageUnitMode
import com.example.data.SurfaceTonePreset
import com.example.data.TransitionStyle

enum class ThemeMode(val label: String) {
    SYSTEM("System"),
    DARK("Dark"),
    LIGHT("Light")
}

val LocalClayPalette = staticCompositionLocalOf { LightClayPalette }

val ClayShapes = Shapes(
    extraSmall = RoundedCornerShape(16.dp),
    small = RoundedCornerShape(20.dp),
    medium = RoundedCornerShape(24.dp),
    large = RoundedCornerShape(28.dp),
    extraLarge = RoundedCornerShape(32.dp)
)

fun buildDynamicShapes(cornerRadiusDp: Float): Shapes {
    val r = cornerRadiusDp.coerceIn(8f, 32f)
    return Shapes(
        extraSmall = RoundedCornerShape((r * 0.6f).dp),
        small = RoundedCornerShape((r * 0.8f).dp),
        medium = RoundedCornerShape(r.dp),
        large = RoundedCornerShape((r + 4f).coerceAtMost(36f).dp),
        extraLarge = RoundedCornerShape((r + 8f).coerceAtMost(40f).dp)
    )
}

fun buildDarkClayPalette(
    surfaceStyle: SurfaceThemeStyle,
    pureAmoled: Boolean,
    surfaceTone: SurfaceTonePreset = SurfaceTonePreset.SOFT_CLAY
): ClayPalette {
    val effectivePure = pureAmoled || surfaceStyle == SurfaceThemeStyle.AMOLED
    val effectiveTone = if (surfaceStyle == SurfaceThemeStyle.OBSIDIAN && surfaceTone == SurfaceTonePreset.SOFT_CLAY) {
        SurfaceTonePreset.COOL_SLATE
    } else {
        surfaceTone
    }
    return buildBaseClayPalette(isDark = true, surfaceTone = effectiveTone, pureAmoled = effectivePure)
}

fun buildDarkScheme(
    primary: Color,
    secondary: Color,
    clay: ClayPalette
): ColorScheme {
    return darkColorScheme(
        primary = primary,
        onPrimary = Color(0xFF12141B),
        primaryContainer = clay.periwinkle,
        onPrimaryContainer = clay.textPrimary,
        secondary = secondary,
        onSecondary = Color(0xFF12141B),
        secondaryContainer = clay.mint,
        onSecondaryContainer = clay.textPrimary,
        tertiary = secondary,
        onTertiary = Color(0xFF12141B),
        tertiaryContainer = clay.lilac,
        onTertiaryContainer = clay.textPrimary,
        background = clay.background,
        onBackground = clay.textPrimary,
        surface = clay.surface,
        onSurface = clay.textPrimary,
        surfaceVariant = clay.sunken,
        onSurfaceVariant = clay.textSecondary,
        outline = clay.divider,
        outlineVariant = clay.divider,
        error = Color(0xFFF47B7B),
        onError = Color(0xFF240B0B)
    )
}

fun buildLightScheme(
    primary: Color,
    secondary: Color,
    clay: ClayPalette
): ColorScheme {
    return lightColorScheme(
        primary = primary,
        onPrimary = Color.White,
        primaryContainer = clay.periwinkle,
        onPrimaryContainer = clay.textPrimary,
        secondary = secondary,
        onSecondary = Color.White,
        secondaryContainer = clay.mint,
        onSecondaryContainer = clay.textPrimary,
        tertiary = secondary,
        onTertiary = Color.White,
        tertiaryContainer = clay.lilac,
        onTertiaryContainer = clay.textPrimary,
        background = clay.background,
        onBackground = clay.textPrimary,
        surface = clay.surface,
        onSurface = clay.textPrimary,
        surfaceVariant = clay.sunken,
        onSurfaceVariant = clay.textSecondary,
        outline = clay.divider,
        outlineVariant = clay.divider,
        error = Color(0xFFD94040),
        onError = Color.White
    )
}

@Composable
fun WebNestTheme(
    themeMode: ThemeMode = ThemeMode.SYSTEM,
    accentPreset: AccentPreset = AccentPreset.INDIGO,
    surfaceStyle: SurfaceThemeStyle = SurfaceThemeStyle.STUDIO,
    typographyPreset: TypographyPreset = TypographyPreset.CLEAN_GEOMETRIC,
    pureAmoled: Boolean = false,
    fontScale: Float = 1.0f,
    performanceMode: PerformanceMode = PerformanceMode.BALANCED,
    animationSpeed: AnimationSpeed = AnimationSpeed.NORMAL,
    hapticFeedbackEnabled: Boolean = true,
    dynamicColorEnabled: Boolean = false,
    customPrimaryHex: String = "",
    customSecondaryHex: String = "",
    surfaceTonePreset: SurfaceTonePreset = SurfaceTonePreset.SOFT_CLAY,
    contrastLevel: ContrastLevel = ContrastLevel.NORMAL,
    tintedSurfaces: Boolean = false,
    perSectionAccents: Boolean = true,
    cardCornerRadiusDp: Float = 24f,
    cardStyle: ClayCardStyle = ClayCardStyle.RAISED_CLAY,
    buttonShape: ClayButtonShape = ClayButtonShape.PILL,
    shadowIntensity: Float = 1.0f,
    shadowSoftness: Float = 1.0f,
    highlightStrength: Float = 1.0f,
    density: ClayDensity = ClayDensity.COMFORTABLE,
    fontWeightOption: FontWeightOption = FontWeightOption.REGULAR,
    lineSpacingMultiplier: Float = 1.0f,
    letterSpacingSp: Float = 0.0f,
    iconStyleMode: IconStyleMode = IconStyleMode.FILLED,
    transitionStyle: TransitionStyle = TransitionStyle.SLIDE,
    bounceStrength: Float = 1.0f,
    hapticStrength: Float = 1.0f,
    hapticOnTabChange: Boolean = true,
    appLanguage: AppLanguage = AppLanguage.EN,
    dateFormatStyle: DateFormatStyle = DateFormatStyle.RELATIVE,
    storageUnitMode: StorageUnitMode = StorageUnitMode.AUTO,
    content: @Composable () -> Unit
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    var systemAnimatorScale by remember(context) {
        mutableFloatStateOf(WebNestMotionConfig.readSystemAnimatorScale(context))
    }

    DisposableEffect(context, lifecycleOwner) {
        val observer = object : ContentObserver(Handler(Looper.getMainLooper())) {
            override fun onChange(selfChange: Boolean) {
                systemAnimatorScale = WebNestMotionConfig.readSystemAnimatorScale(context)
            }
        }
        runCatching {
            context.contentResolver.registerContentObserver(
                Settings.Global.getUriFor(Settings.Global.ANIMATOR_DURATION_SCALE),
                false,
                observer
            )
        }
        val lifeObserver = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                systemAnimatorScale = WebNestMotionConfig.readSystemAnimatorScale(context)
            }
        }
        lifecycleOwner.lifecycle.addObserver(lifeObserver)
        onDispose {
            runCatching { context.contentResolver.unregisterContentObserver(observer) }
            lifecycleOwner.lifecycle.removeObserver(lifeObserver)
        }
    }

    val motionConfig = remember(
        performanceMode,
        animationSpeed,
        systemAnimatorScale,
        hapticFeedbackEnabled,
        transitionStyle,
        bounceStrength,
        hapticStrength,
        hapticOnTabChange
    ) {
        WebNestMotionConfig(
            performanceMode = performanceMode,
            animationSpeed = animationSpeed,
            systemAnimatorScale = systemAnimatorScale,
            hapticEnabled = hapticFeedbackEnabled,
            transitionStyle = transitionStyle,
            bounceStrength = bounceStrength,
            hapticStrength = hapticStrength,
            hapticOnTabChange = hapticOnTabChange
        )
    }

    val useDark = when (themeMode) {
        ThemeMode.DARK -> true
        ThemeMode.LIGHT -> false
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
    }

    val dynamicScheme = remember(context, useDark, dynamicColorEnabled) {
        if (dynamicColorEnabled && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            if (useDark) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        } else {
            null
        }
    }

    val defaultPrimary = if (useDark) accentPreset.darkAccent else accentPreset.lightAccent
    val resolvedPrimary = remember(dynamicScheme, customPrimaryHex, defaultPrimary) {
        when {
            customPrimaryHex.isNotBlank() -> parseHexColor(customPrimaryHex, defaultPrimary)
            dynamicScheme != null -> dynamicScheme.primary
            else -> defaultPrimary
        }
    }
    val resolvedSecondary = remember(dynamicScheme, customSecondaryHex, resolvedPrimary) {
        when {
            customSecondaryHex.isNotBlank() -> parseHexColor(customSecondaryHex, resolvedPrimary)
            dynamicScheme != null -> dynamicScheme.secondary
            else -> resolvedPrimary
        }
    }

    val clayPalette = remember(
        useDark,
        surfaceStyle,
        pureAmoled,
        surfaceTonePreset,
        resolvedPrimary,
        tintedSurfaces,
        contrastLevel,
        dynamicScheme
    ) {
        val base = if (useDark) {
            buildDarkClayPalette(surfaceStyle, pureAmoled, surfaceTonePreset)
        } else {
            buildBaseClayPalette(isDark = false, surfaceTone = surfaceTonePreset, pureAmoled = false)
        }
        val withDynamicPastels = if (dynamicScheme != null) {
            base.copy(
                periwinkle = dynamicScheme.primaryContainer,
                mint = dynamicScheme.secondaryContainer,
                lilac = dynamicScheme.tertiaryContainer
            )
        } else {
            base
        }
        withDynamicPastels.applyTintAndContrast(
            primary = resolvedPrimary,
            tintedSurfaces = tintedSurfaces,
            contrastLevel = contrastLevel
        )
    }

    val colorScheme = remember(useDark, resolvedPrimary, resolvedSecondary, clayPalette) {
        if (useDark) {
            buildDarkScheme(resolvedPrimary, resolvedSecondary, clayPalette)
        } else {
            buildLightScheme(resolvedPrimary, resolvedSecondary, clayPalette)
        }
    }

    val typography = remember(
        typographyPreset,
        fontScale,
        fontWeightOption,
        lineSpacingMultiplier,
        letterSpacingSp
    ) {
        buildWebNestTypography(
            preset = typographyPreset,
            fontScaleMultiplier = fontScale,
            fontWeightOption = fontWeightOption,
            lineSpacingMultiplier = lineSpacingMultiplier,
            letterSpacingSp = letterSpacingSp
        )
    }

    val shapes = remember(cardCornerRadiusDp) {
        buildDynamicShapes(cardCornerRadiusDp)
    }

    val visualStyle = remember(
        cardCornerRadiusDp,
        cardStyle,
        buttonShape,
        shadowIntensity,
        shadowSoftness,
        highlightStrength,
        density,
        perSectionAccents,
        iconStyleMode,
        contrastLevel,
        appLanguage,
        dateFormatStyle,
        storageUnitMode
    ) {
        WebNestVisualStyle(
            cardCornerRadiusDp = cardCornerRadiusDp,
            cardStyle = cardStyle,
            buttonShape = buttonShape,
            shadowIntensity = shadowIntensity,
            shadowSoftness = shadowSoftness,
            highlightStrength = highlightStrength,
            density = density,
            perSectionAccents = perSectionAccents,
            iconStyleMode = iconStyleMode,
            contrastLevel = contrastLevel,
            appLanguage = appLanguage,
            dateFormatStyle = dateFormatStyle,
            storageUnitMode = storageUnitMode
        )
    }

    val strings = remember(appLanguage) { stringsForLanguage(appLanguage) }

    CompositionLocalProvider(
        LocalClayPalette provides clayPalette,
        LocalWebNestMotion provides motionConfig,
        LocalWebNestVisualStyle provides visualStyle,
        LocalWebNestStrings provides strings
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = typography,
            shapes = shapes,
            content = content
        )
    }
}
