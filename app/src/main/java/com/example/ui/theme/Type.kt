package com.example.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.FontWeightOption

val SpaceGroteskFamily = FontFamily(
    Font(R.font.space_grotesk, FontWeight.Normal),
    Font(R.font.space_grotesk, FontWeight.Medium),
    Font(R.font.space_grotesk, FontWeight.SemiBold)
)

val PlusJakartaSansFamily = FontFamily(
    Font(R.font.plus_jakarta_sans, FontWeight.Normal),
    Font(R.font.plus_jakarta_sans, FontWeight.Medium),
    Font(R.font.plus_jakarta_sans, FontWeight.SemiBold)
)

val JetBrainsMonoFamily = FontFamily(
    Font(R.font.jetbrains_mono, FontWeight.Normal),
    Font(R.font.jetbrains_mono, FontWeight.Medium)
)

val PlayfairDisplayFamily = FontFamily(
    Font(R.font.playfair_display, FontWeight.Normal),
    Font(R.font.playfair_display, FontWeight.Medium)
)

val NotoSansBengaliFamily = FontFamily(
    Font(R.font.noto_sans_bengali, FontWeight.Normal),
    Font(R.font.noto_sans_bengali, FontWeight.Medium),
    Font(R.font.noto_sans_bengali, FontWeight.SemiBold)
)

enum class TypographyPreset(
    val label: String,
    val headingFont: FontFamily,
    val bodyFont: FontFamily
) {
    CLEAN_GEOMETRIC(
        label = "Soft Sans",
        headingFont = PlusJakartaSansFamily,
        bodyFont = PlusJakartaSansFamily
    ),
    MODERN_TECH(
        label = "Space Grotesk",
        headingFont = SpaceGroteskFamily,
        bodyFont = PlusJakartaSansFamily
    ),
    DEV_TERMINAL(
        label = "JetBrains Mono",
        headingFont = JetBrainsMonoFamily,
        bodyFont = PlusJakartaSansFamily
    ),
    EDITORIAL(
        label = "Playfair Serif",
        headingFont = PlayfairDisplayFamily,
        bodyFont = PlusJakartaSansFamily
    ),
    BANGLA_SANS(
        label = "Noto Bengali",
        headingFont = NotoSansBengaliFamily,
        bodyFont = NotoSansBengaliFamily
    )
}

fun buildWebNestTypography(
    preset: TypographyPreset,
    fontScaleMultiplier: Float = 1.0f,
    fontWeightOption: FontWeightOption = FontWeightOption.REGULAR,
    lineSpacingMultiplier: Float = 1.0f,
    letterSpacingSp: Float = 0.0f
): Typography {
    val heading = preset.headingFont
    val body = preset.bodyFont
    val s = fontScaleMultiplier.coerceIn(0.85f, 1.25f)
    val ls = lineSpacingMultiplier.coerceIn(0.95f, 1.4f)
    val track = letterSpacingSp.coerceIn(-0.5f, 1.5f)

    val bodyWeight = when (fontWeightOption) {
        FontWeightOption.LIGHT -> FontWeight.Light
        FontWeightOption.REGULAR -> FontWeight.Normal
        FontWeightOption.MEDIUM -> FontWeight.Medium
    }
    val headingWeight = when (fontWeightOption) {
        FontWeightOption.LIGHT -> FontWeight.Medium
        FontWeightOption.REGULAR -> FontWeight.SemiBold
        FontWeightOption.MEDIUM -> FontWeight.Bold
    }

    return Typography(
        displayLarge = TextStyle(
            fontFamily = heading,
            fontWeight = headingWeight,
            fontSize = (32 * s).sp,
            lineHeight = (38 * s * ls).sp,
            letterSpacing = (-0.5f + track).sp
        ),
        displayMedium = TextStyle(
            fontFamily = heading,
            fontWeight = headingWeight,
            fontSize = (28 * s).sp,
            lineHeight = (34 * s * ls).sp,
            letterSpacing = (-0.3f + track).sp
        ),
        headlineLarge = TextStyle(
            fontFamily = heading,
            fontWeight = headingWeight,
            fontSize = (28 * s).sp,
            lineHeight = (34 * s * ls).sp,
            letterSpacing = (-0.3f + track).sp
        ),
        headlineMedium = TextStyle(
            fontFamily = heading,
            fontWeight = headingWeight,
            fontSize = (21 * s).sp,
            lineHeight = (27 * s * ls).sp,
            letterSpacing = track.sp
        ),
        titleLarge = TextStyle(
            fontFamily = heading,
            fontWeight = headingWeight,
            fontSize = (18 * s).sp,
            lineHeight = (24 * s * ls).sp,
            letterSpacing = track.sp
        ),
        titleMedium = TextStyle(
            fontFamily = body,
            fontWeight = headingWeight,
            fontSize = (15.5f * s).sp,
            lineHeight = (21 * s * ls).sp,
            letterSpacing = track.sp
        ),
        titleSmall = TextStyle(
            fontFamily = body,
            fontWeight = FontWeight.Medium,
            fontSize = (14 * s).sp,
            lineHeight = (19 * s * ls).sp,
            letterSpacing = track.sp
        ),
        bodyLarge = TextStyle(
            fontFamily = body,
            fontWeight = bodyWeight,
            fontSize = (15 * s).sp,
            lineHeight = (22 * s * ls).sp,
            letterSpacing = track.sp
        ),
        bodyMedium = TextStyle(
            fontFamily = body,
            fontWeight = bodyWeight,
            fontSize = (13.5f * s).sp,
            lineHeight = (19 * s * ls).sp,
            letterSpacing = track.sp
        ),
        bodySmall = TextStyle(
            fontFamily = body,
            fontWeight = bodyWeight,
            fontSize = (12 * s).sp,
            lineHeight = (16 * s * ls).sp,
            letterSpacing = track.sp
        ),
        labelLarge = TextStyle(
            fontFamily = body,
            fontWeight = headingWeight,
            fontSize = (13.5f * s).sp,
            lineHeight = (18 * s * ls).sp,
            letterSpacing = track.sp
        ),
        labelMedium = TextStyle(
            fontFamily = body,
            fontWeight = FontWeight.Medium,
            fontSize = (12 * s).sp,
            lineHeight = (16 * s * ls).sp,
            letterSpacing = track.sp
        ),
        labelSmall = TextStyle(
            fontFamily = body,
            fontWeight = bodyWeight,
            fontSize = (11 * s).sp,
            lineHeight = (15 * s * ls).sp,
            letterSpacing = track.sp
        )
    )
}
