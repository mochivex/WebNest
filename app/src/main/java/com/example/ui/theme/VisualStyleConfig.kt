package com.example.ui.theme

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import com.example.data.AppLanguage
import com.example.data.ClayButtonShape
import com.example.data.ClayCardStyle
import com.example.data.ClayDensity
import com.example.data.ContrastLevel
import com.example.data.DateFormatStyle
import com.example.data.IconStyleMode
import com.example.data.StorageUnitMode

@Immutable
data class WebNestVisualStyle(
    val cardCornerRadiusDp: Float = 24f,
    val cardStyle: ClayCardStyle = ClayCardStyle.RAISED_CLAY,
    val buttonShape: ClayButtonShape = ClayButtonShape.PILL,
    val shadowIntensity: Float = 1.0f,
    val shadowSoftness: Float = 1.0f,
    val highlightStrength: Float = 1.0f,
    val density: ClayDensity = ClayDensity.COMFORTABLE,
    val perSectionAccents: Boolean = true,
    val iconStyleMode: IconStyleMode = IconStyleMode.FILLED,
    val contrastLevel: ContrastLevel = ContrastLevel.NORMAL,
    val appLanguage: AppLanguage = AppLanguage.EN,
    val dateFormatStyle: DateFormatStyle = DateFormatStyle.RELATIVE,
    val storageUnitMode: StorageUnitMode = StorageUnitMode.AUTO
) {
    val paddingMultiplier: Float
        get() = density.multiplier
}

val LocalWebNestVisualStyle = staticCompositionLocalOf { WebNestVisualStyle() }
