package com.example.ui.components

import android.os.SystemClock
import android.view.HapticFeedbackConstants
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.data.ClayCardStyle
import com.example.ui.theme.ClayPalette
import com.example.ui.theme.LocalClayPalette
import com.example.ui.theme.LocalWebNestMotion
import com.example.ui.theme.LocalWebNestVisualStyle
import kotlin.math.roundToInt

private const val DEFAULT_CLICK_DEBOUNCE_MS = 320L

/**
 * Cached Soft Clay 3D raised modifier using drawWithCache.
 * Honors VisualStyle parameters (shadowIntensity, shadowSoftness, highlightStrength, cardStyle)
 * while staying strictly zero-blur and <=2 cached layers.
 */
fun Modifier.clayRaised(
    surfaceColor: Color,
    highlightColor: Color,
    shadowColor: Color,
    cornerRadius: Dp = 28.dp,
    elevation: Dp = 6.dp,
    isPressed: Boolean = false,
    isDark: Boolean = false,
    flatTonalOnly: Boolean = false,
    shadowIntensity: Float = 1.0f,
    shadowSoftness: Float = 1.0f,
    highlightStrength: Float = 1.0f,
    cardStyle: ClayCardStyle = ClayCardStyle.RAISED_CLAY
): Modifier = this.drawWithCache {
    val radiusPx = if (cornerRadius >= 100.dp) size.minDimension / 2f else cornerRadius.toPx()
    val corner = CornerRadius(radiusPx, radiusPx)
    val effectiveFlat = flatTonalOnly ||
        cardStyle == ClayCardStyle.FLAT ||
        cardStyle == ClayCardStyle.OUTLINED ||
        shadowIntensity <= 0.02f

    val elevPx = if (effectiveFlat) 0f else elevation.toPx() * shadowIntensity.coerceIn(0f, 1.5f)
    val shadowSpread = (if (isDark) 0.62f else 0.92f) * shadowSoftness.coerceIn(0.5f, 1.5f)
    val dropAlpha = ((if (isDark) 0.36f else 0.38f) * shadowIntensity.coerceIn(0f, 1.5f)).coerceIn(0f, 0.75f)
    val hiAlpha = ((if (isDark) 0.20f else 0.68f) * highlightStrength.coerceIn(0f, 1.5f)).coerceIn(0f, 0.95f)
    val dropOffset = Offset(elevPx * 0.72f * shadowSpread, elevPx * 0.72f * shadowSpread)
    val hiOffset = Offset(-elevPx * 0.56f * shadowSpread, -elevPx * 0.56f * shadowSpread)

    val effectiveSurface = if (cardStyle == ClayCardStyle.GLASS_LITE) {
        surfaceColor.copy(alpha = if (isDark) 0.72f else 0.76f)
    } else {
        surfaceColor
    }

    val hiLerpFactor = (if (isDark) 0.08f else 0.28f) * highlightStrength.coerceIn(0f, 1.5f)
    val topColor = if (isPressed) {
        lerp(effectiveSurface, shadowColor, if (isDark) 0.22f else 0.09f)
    } else if (effectiveFlat) {
        lerp(effectiveSurface, highlightColor, (if (isDark) 0.04f else 0.14f) * highlightStrength.coerceIn(0f, 1.5f))
    } else {
        lerp(effectiveSurface, highlightColor, hiLerpFactor.coerceIn(0f, 0.55f))
    }
    val bottomColor = if (isPressed) {
        lerp(effectiveSurface, highlightColor, if (isDark) 0.04f else 0.08f)
    } else if (effectiveFlat) {
        lerp(effectiveSurface, shadowColor, if (isDark) 0.06f else 0.03f)
    } else {
        lerp(effectiveSurface, shadowColor, if (isDark) 0.13f else 0.06f)
    }
    val surfaceBrush = Brush.verticalGradient(colors = listOf(topColor, bottomColor))
    val topEdgeColor = highlightColor.copy(
        alpha = ((if (isDark) 0.18f else 0.58f) * highlightStrength.coerceIn(0f, 1.5f)).coerceIn(0f, 0.92f)
    )
    val edgeInset = (radiusPx * 0.25f).coerceAtLeast(4f)
    val edgeStroke = 1.dp.toPx()

    onDrawBehind {
        if (!effectiveFlat && !isPressed && elevPx > 0f) {
            drawRoundRect(
                color = shadowColor.copy(alpha = dropAlpha),
                topLeft = dropOffset,
                size = size,
                cornerRadius = corner
            )
            if (highlightStrength > 0.02f) {
                drawRoundRect(
                    color = highlightColor.copy(alpha = hiAlpha),
                    topLeft = hiOffset,
                    size = size,
                    cornerRadius = corner
                )
            }
        }

        drawRoundRect(
            brush = surfaceBrush,
            topLeft = Offset.Zero,
            size = size,
            cornerRadius = corner
        )

        if ((effectiveFlat || cardStyle == ClayCardStyle.GLASS_LITE) &&
            highlightStrength > 0.05f &&
            size.width > edgeInset * 2f
        ) {
            drawLine(
                color = topEdgeColor,
                start = Offset(edgeInset, edgeStroke * 0.5f),
                end = Offset(size.width - edgeInset, edgeStroke * 0.5f),
                strokeWidth = edgeStroke
            )
        }
    }
}

/**
 * Cached Soft Clay 3D sunken/inset modifier using drawWithCache.
 */
fun Modifier.claySunken(
    sunkenColor: Color,
    highlightColor: Color,
    shadowColor: Color,
    cornerRadius: Dp = 100.dp,
    depth: Dp = 4.dp,
    isDark: Boolean = false,
    flatTonalOnly: Boolean = false
): Modifier = this.drawWithCache {
    val radiusPx = if (cornerRadius >= 100.dp) size.minDimension / 2f else cornerRadius.toPx()
    val corner = CornerRadius(radiusPx, radiusPx)
    val depthPx = depth.toPx()
    val clipShapePath = if (!flatTonalOnly && depthPx > 0f) {
        Path().apply {
            addRoundRect(RoundRect(Rect(Offset.Zero, size), corner))
        }
    } else null
    val topShadowColor = shadowColor.copy(alpha = if (isDark) 0.55f else 0.34f)
    val bottomHighlightColor = highlightColor.copy(alpha = if (isDark) 0.16f else 0.42f)
    val topShadowOffset = Offset(-depthPx * 0.55f, -depthPx * 0.55f)
    val innerFillOffset = Offset(depthPx * 0.52f, depthPx * 0.60f)
    val rimBottomSize = Size(
        (size.width - depthPx * 0.2f).coerceAtLeast(0f),
        (size.height - depthPx * 0.2f).coerceAtLeast(0f)
    )
    val rimBottomOffset = Offset(depthPx * 0.35f, depthPx * 0.35f)
    val innerCleanSize = Size(
        (size.width - depthPx * 0.85f).coerceAtLeast(0f),
        (size.height - depthPx * 0.95f).coerceAtLeast(0f)
    )

    onDrawBehind {
        drawRoundRect(
            color = sunkenColor,
            topLeft = Offset.Zero,
            size = size,
            cornerRadius = corner
        )
        if (clipShapePath != null) {
            clipPath(clipShapePath) {
                drawRoundRect(
                    color = topShadowColor,
                    topLeft = topShadowOffset,
                    size = size,
                    cornerRadius = corner
                )
                drawRoundRect(
                    color = sunkenColor,
                    topLeft = innerFillOffset,
                    size = size,
                    cornerRadius = corner
                )
                drawRoundRect(
                    color = bottomHighlightColor,
                    topLeft = rimBottomOffset,
                    size = rimBottomSize,
                    cornerRadius = corner
                )
                drawRoundRect(
                    color = sunkenColor,
                    topLeft = rimBottomOffset,
                    size = innerCleanSize,
                    cornerRadius = corner
                )
            }
        }
    }
}

@Composable
fun rememberClayPalette(): ClayPalette = LocalClayPalette.current

/**
 * Reusable debounced click lambda wrapper preventing accidental double-triggers.
 */
@Composable
fun rememberDebouncedAction(
    debounceMs: Long = DEFAULT_CLICK_DEBOUNCE_MS,
    withHaptic: Boolean = true,
    onAction: () -> Unit
): () -> Unit {
    val motion = LocalWebNestMotion.current
    val view = LocalView.current
    val lastTapRef = remember { longArrayOf(0L) }
    val latestAction by rememberUpdatedState(onAction)
    return remember(debounceMs, withHaptic, motion.hapticEnabled, motion.hapticStrength, view) {
        {
            val now = SystemClock.uptimeMillis()
            if (now - lastTapRef[0] >= debounceMs) {
                lastTapRef[0] = now
                if (withHaptic) {
                    motion.performTapHaptic(view)
                }
                latestAction()
            }
        }
    }
}

/**
 * Global Soft Clay press animation modifier.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun Modifier.clayPress(
    enabled: Boolean = true,
    clipShape: Shape? = null,
    role: Role? = null,
    debounceMs: Long = DEFAULT_CLICK_DEBOUNCE_MS,
    withHaptic: Boolean = true,
    onLongClick: (() -> Unit)? = null,
    onPressedStateChanged: ((Boolean) -> Unit)? = null,
    onClick: () -> Unit
): Modifier {
    val motion = LocalWebNestMotion.current
    val view = LocalView.current
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    onPressedStateChanged?.invoke(enabled && isPressed)

    val scale by animateFloatAsState(
        targetValue = if (enabled && isPressed) 0.96f else 1f,
        animationSpec = motion.pressSpring(),
        label = "clay_press_scale"
    )

    val debouncedClick = rememberDebouncedAction(
        debounceMs = debounceMs,
        withHaptic = withHaptic,
        onAction = onClick
    )

    val shaped = if (clipShape != null) this.clip(clipShape) else this
    val pressable = if (onLongClick != null) {
        shaped.combinedClickable(
            enabled = enabled,
            interactionSource = interactionSource,
            indication = null,
            role = role,
            onClick = debouncedClick,
            onLongClick = {
                if (withHaptic && motion.hapticEnabled) {
                    view.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)
                }
                onLongClick()
            }
        )
    } else {
        shaped.clickable(
            enabled = enabled,
            interactionSource = interactionSource,
            indication = null,
            role = role,
            onClick = debouncedClick
        )
    }

    return pressable.graphicsLayer {
        scaleX = scale
        scaleY = scale
    }
}

/**
 * Raised or Tonal Soft Clay Card honoring LocalWebNestVisualStyle (cornerRadius, cardStyle, shadow depth, density).
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun ClayCard(
    modifier: Modifier = Modifier,
    containerColor: Color? = null,
    cornerRadius: Dp? = null,
    elevation: Dp = 6.dp,
    flatTonal: Boolean? = null,
    contentPadding: PaddingValues = PaddingValues(18.dp),
    onClick: (() -> Unit)? = null,
    onLongClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val clay = rememberClayPalette()
    val motion = LocalWebNestMotion.current
    val visualStyle = LocalWebNestVisualStyle.current
    val layoutDirection = LocalLayoutDirection.current
    val bg = containerColor ?: clay.surface

    val resolvedRadius = cornerRadius ?: visualStyle.cardCornerRadiusDp.dp
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (onClick != null && isPressed) 0.96f else 1f,
        animationSpec = motion.pressSpring(),
        label = "clay_card_scale"
    )
    val useFlat = motion.shadowsDisabled ||
        (flatTonal ?: false) ||
        visualStyle.cardStyle == ClayCardStyle.FLAT ||
        visualStyle.cardStyle == ClayCardStyle.OUTLINED

    val shape = remember(resolvedRadius) { RoundedCornerShape(resolvedRadius) }
    val view = LocalView.current
    val debouncedClick = onClick?.let {
        rememberDebouncedAction(withHaptic = true, onAction = it)
    }

    val scaledPadding = remember(contentPadding, visualStyle.paddingMultiplier, layoutDirection) {
        val m = visualStyle.paddingMultiplier
        PaddingValues(
            start = contentPadding.calculateStartPadding(layoutDirection) * m,
            top = contentPadding.calculateTopPadding() * m,
            end = contentPadding.calculateEndPadding(layoutDirection) * m,
            bottom = contentPadding.calculateBottomPadding() * m
        )
    }

    val outlineMod = when (visualStyle.cardStyle) {
        ClayCardStyle.OUTLINED -> Modifier.border(BorderStroke(1.2.dp, clay.divider), shape)
        ClayCardStyle.GLASS_LITE -> Modifier.border(
            BorderStroke(0.8.dp, clay.highlightShadow.copy(alpha = if (clay.isDark) 0.35f else 0.7f)),
            shape
        )
        else -> Modifier
    }

    val clickableModifier = when {
        debouncedClick != null && onLongClick != null -> Modifier.combinedClickable(
            interactionSource = interactionSource,
            indication = null,
            onClick = debouncedClick,
            onLongClick = {
                if (motion.hapticEnabled) {
                    view.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)
                }
                onLongClick()
            }
        )
        debouncedClick != null -> Modifier.clickable(
            interactionSource = interactionSource,
            indication = null,
            onClick = debouncedClick
        )
        else -> Modifier
    }

    Column(
        modifier = modifier
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clayRaised(
                surfaceColor = bg,
                highlightColor = clay.highlightShadow,
                shadowColor = clay.dropShadow,
                cornerRadius = resolvedRadius,
                elevation = elevation,
                isPressed = (onClick != null && isPressed),
                isDark = clay.isDark,
                flatTonalOnly = useFlat,
                shadowIntensity = visualStyle.shadowIntensity,
                shadowSoftness = visualStyle.shadowSoftness,
                highlightStrength = visualStyle.highlightStrength,
                cardStyle = visualStyle.cardStyle
            )
            .then(outlineMod)
            .clip(shape)
            .then(clickableModifier)
            .padding(scaledPadding),
        content = content
    )
}

/**
 * Raised Soft Clay 3D Capsule/Shaped Button (honors visualStyle.buttonShape & shadow depth).
 */
@Composable
fun ClayCapsuleButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    containerColor: Color = MaterialTheme.colorScheme.primary,
    contentColor: Color = MaterialTheme.colorScheme.onPrimary,
    elevation: Dp = 5.dp,
    enabled: Boolean = true,
    contentPadding: PaddingValues = PaddingValues(horizontal = 18.dp, vertical = 12.dp),
    content: @Composable RowScope.() -> Unit
) {
    val clay = rememberClayPalette()
    val motion = LocalWebNestMotion.current
    val visualStyle = LocalWebNestVisualStyle.current
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (enabled && isPressed) 0.96f else 1f,
        animationSpec = motion.pressSpring(),
        label = "clay_btn_scale"
    )
    val effectiveBg = if (enabled) containerColor else clay.sunken
    val effectiveFg = if (enabled) contentColor else clay.textSecondary
    val highlight = lerp(effectiveBg, Color.White, if (clay.isDark) 0.22f else 0.45f)
    val shadow = if (clay.isDark) clay.dropShadow else lerp(effectiveBg, clay.dropShadow, 0.55f)
    val debouncedClick = rememberDebouncedAction(withHaptic = true, onAction = onClick)
    val buttonCornerDp = visualStyle.buttonShape.cornerDp.dp
    val buttonShape = remember(buttonCornerDp) {
        if (buttonCornerDp >= 100.dp) CircleShape else RoundedCornerShape(buttonCornerDp)
    }

    Row(
        modifier = modifier
            .defaultMinSize(minHeight = 46.dp)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clayRaised(
                surfaceColor = effectiveBg,
                highlightColor = highlight,
                shadowColor = shadow,
                cornerRadius = buttonCornerDp,
                elevation = if (enabled) elevation else 0.dp,
                isPressed = enabled && isPressed,
                isDark = clay.isDark,
                flatTonalOnly = motion.shadowsDisabled || !enabled,
                shadowIntensity = visualStyle.shadowIntensity,
                shadowSoftness = visualStyle.shadowSoftness,
                highlightStrength = visualStyle.highlightStrength
            )
            .clip(buttonShape)
            .clickable(
                enabled = enabled,
                interactionSource = interactionSource,
                indication = null,
                role = Role.Button,
                onClick = debouncedClick
            )
            .padding(contentPadding),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically
    ) {
        CompositionLocalProvider(
            androidx.compose.material3.LocalContentColor provides effectiveFg
        ) {
            content()
        }
    }
}

/**
 * Tiered Soft Clay Capsule Chip.
 */
@Composable
fun ClayCapsuleChip(
    selected: Boolean,
    onClick: () -> Unit,
    label: String,
    modifier: Modifier = Modifier,
    selectedColor: Color = MaterialTheme.colorScheme.primary,
    selectedContentColor: Color = MaterialTheme.colorScheme.onPrimary,
    leadingIcon: ImageVector? = null
) {
    val clay = rememberClayPalette()
    val motion = LocalWebNestMotion.current
    val visualStyle = LocalWebNestVisualStyle.current
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isPressed) 0.96f else 1f,
        animationSpec = motion.pressSpring(),
        label = "clay_chip_scale"
    )
    val bg by animateColorAsState(
        targetValue = if (selected) selectedColor else clay.surface,
        animationSpec = motion.tweenFast(),
        label = "clay_chip_bg"
    )
    val fg = if (selected) selectedContentColor else clay.textPrimary
    val highlight = if (selected) lerp(bg, Color.White, if (clay.isDark) 0.20f else 0.45f) else clay.highlightShadow
    val shadow = if (selected && !clay.isDark) lerp(bg, clay.dropShadow, 0.48f) else clay.dropShadow
    val useFlat = motion.shadowsDisabled || (!selected && motion.flatDenseRows)
    val debouncedClick = rememberDebouncedAction(debounceMs = 200L, withHaptic = true, onAction = onClick)

    Row(
        modifier = modifier
            .defaultMinSize(minHeight = 38.dp)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clayRaised(
                surfaceColor = bg,
                highlightColor = highlight,
                shadowColor = shadow,
                cornerRadius = 100.dp,
                elevation = if (selected) 4.dp else 2.dp,
                isPressed = isPressed,
                isDark = clay.isDark,
                flatTonalOnly = useFlat,
                shadowIntensity = visualStyle.shadowIntensity,
                shadowSoftness = visualStyle.shadowSoftness,
                highlightStrength = visualStyle.highlightStrength
            )
            .clip(CircleShape)
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = debouncedClick
            )
            .padding(horizontal = 14.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center
    ) {
        if (leadingIcon != null) {
            Icon(
                imageVector = leadingIcon,
                contentDescription = null,
                tint = fg,
                modifier = Modifier.size(15.dp)
            )
            Spacer(modifier = Modifier.width(6.dp))
        }
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
            color = fg,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

/**
 * Raised Circular Clay Icon Button (48dp touch accessibility friendly, spring press, haptic tick).
 */
@Composable
fun ClayCircularIconButton(
    onClick: () -> Unit,
    icon: ImageVector,
    contentDescription: String,
    modifier: Modifier = Modifier,
    size: Dp = 46.dp,
    containerColor: Color? = null,
    iconTint: Color? = null
) {
    val clay = rememberClayPalette()
    val motion = LocalWebNestMotion.current
    val visualStyle = LocalWebNestVisualStyle.current
    val bg = containerColor ?: clay.surface
    val fg = iconTint ?: clay.textPrimary
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isPressed) 0.96f else 1f,
        animationSpec = motion.pressSpring(),
        label = "clay_icon_btn_scale"
    )
    val highlight = lerp(bg, Color.White, if (clay.isDark) 0.16f else 0.55f)
    val debouncedClick = rememberDebouncedAction(withHaptic = true, onAction = onClick)

    Box(
        modifier = modifier
            .size(size)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clayRaised(
                surfaceColor = bg,
                highlightColor = highlight,
                shadowColor = clay.dropShadow,
                cornerRadius = 100.dp,
                elevation = 4.dp,
                isPressed = isPressed,
                isDark = clay.isDark,
                flatTonalOnly = motion.shadowsDisabled,
                shadowIntensity = visualStyle.shadowIntensity,
                shadowSoftness = visualStyle.shadowSoftness,
                highlightStrength = visualStyle.highlightStrength
            )
            .clip(CircleShape)
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                role = Role.Button,
                onClick = debouncedClick
            ),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = fg,
            modifier = Modifier.size(20.dp)
        )
    }
}

/**
 * Pastel Clay Icon Container.
 */
@Composable
fun ClayIconBadge(
    icon: ImageVector,
    containerColor: Color,
    modifier: Modifier = Modifier,
    size: Dp = 44.dp,
    iconSize: Dp = 20.dp,
    cornerRadius: Dp = 100.dp,
    iconTint: Color? = null,
    flatTonal: Boolean? = null
) {
    val clay = rememberClayPalette()
    val motion = LocalWebNestMotion.current
    val visualStyle = LocalWebNestVisualStyle.current
    val fg = iconTint ?: clay.textPrimary
    val highlight = lerp(containerColor, Color.White, if (clay.isDark) 0.18f else 0.50f)
    val shadow = if (clay.isDark) clay.dropShadow else lerp(containerColor, clay.dropShadow, 0.5f)
    val shape = remember(cornerRadius) {
        if (cornerRadius >= 100.dp) CircleShape else RoundedCornerShape(cornerRadius)
    }
    val useFlat = motion.shadowsDisabled || (flatTonal ?: motion.flatDenseRows)

    Box(
        modifier = modifier
            .size(size)
            .clayRaised(
                surfaceColor = containerColor,
                highlightColor = highlight,
                shadowColor = shadow,
                cornerRadius = cornerRadius,
                elevation = 3.dp,
                isPressed = false,
                isDark = clay.isDark,
                flatTonalOnly = useFlat,
                shadowIntensity = visualStyle.shadowIntensity,
                shadowSoftness = visualStyle.shadowSoftness,
                highlightStrength = visualStyle.highlightStrength
            )
            .clip(shape),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = fg,
            modifier = Modifier.size(iconSize)
        )
    }
}

/**
 * Capsule Segmented Control in Soft Clay 3D with a spring-animated sliding raised capsule indicator.
 */
@Composable
fun <T> ClaySegmentedControl(
    items: List<T>,
    selectedItem: T,
    onSelect: (T) -> Unit,
    labelProvider: (T) -> String,
    modifier: Modifier = Modifier,
    iconProvider: ((T) -> ImageVector)? = null,
    testTagProvider: ((T) -> String)? = null
) {
    val clay = rememberClayPalette()
    val motion = LocalWebNestMotion.current
    val visualStyle = LocalWebNestVisualStyle.current
    if (items.isEmpty()) return

    val selectedIndex = remember(items, selectedItem) {
        items.indexOf(selectedItem).coerceAtLeast(0)
    }
    val view = LocalView.current

    BoxWithConstraints(
        modifier = modifier
            .claySunken(
                sunkenColor = clay.sunken,
                highlightColor = clay.highlightShadow,
                shadowColor = clay.dropShadow,
                cornerRadius = 100.dp,
                depth = 3.dp,
                isDark = clay.isDark,
                flatTonalOnly = motion.shadowsDisabled
            )
            .padding(4.dp)
    ) {
        val segmentWidth = maxWidth / items.size
        val indicatorOffset by animateDpAsState(
            targetValue = segmentWidth * selectedIndex,
            animationSpec = motion.navDpSpring(),
            label = "seg_indicator_offset"
        )

        Box(
            modifier = Modifier
                .offset(x = indicatorOffset)
                .width(segmentWidth)
                .height(34.dp)
                .clayRaised(
                    surfaceColor = clay.surface,
                    highlightColor = clay.highlightShadow,
                    shadowColor = clay.dropShadow,
                    cornerRadius = 100.dp,
                    elevation = 4.dp,
                    isPressed = false,
                    isDark = clay.isDark,
                    flatTonalOnly = motion.shadowsDisabled,
                    shadowIntensity = visualStyle.shadowIntensity,
                    shadowSoftness = visualStyle.shadowSoftness,
                    highlightStrength = visualStyle.highlightStrength
                )
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            items.forEach { item ->
                val selected = item == selectedItem
                val interactionSource = remember { MutableInteractionSource() }
                val isPressed by interactionSource.collectIsPressedAsState()
                val scale by animateFloatAsState(
                    targetValue = if (isPressed) 0.96f else 1f,
                    animationSpec = motion.pressSpring(),
                    label = "seg_scale"
                )
                val segFg by animateColorAsState(
                    targetValue = if (selected) MaterialTheme.colorScheme.primary else clay.textSecondary,
                    animationSpec = motion.tweenFast(),
                    label = "seg_fg"
                )
                val tagMod = if (testTagProvider != null) Modifier.testTag(testTagProvider(item)) else Modifier

                Row(
                    modifier = Modifier
                        .weight(1f)
                        .height(34.dp)
                        .graphicsLayer {
                            scaleX = scale
                            scaleY = scale
                        }
                        .clip(CircleShape)
                        .clickable(
                            interactionSource = interactionSource,
                            indication = null,
                            onClick = {
                                motion.performTapHaptic(view)
                                onSelect(item)
                            }
                        )
                        .then(tagMod)
                        .padding(horizontal = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    if (iconProvider != null) {
                        Icon(
                            imageVector = iconProvider(item),
                            contentDescription = labelProvider(item),
                            tint = segFg,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(5.dp))
                    }
                    Text(
                        text = labelProvider(item),
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                        color = segFg,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

/**
 * Custom Soft Clay 3D Capsule Switch with spring-animated thumb & light haptic tick.
 */
@Composable
fun ClaySwitch(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    val clay = rememberClayPalette()
    val motion = LocalWebNestMotion.current
    val view = LocalView.current
    val trackColor by animateColorAsState(
        targetValue = if (checked) MaterialTheme.colorScheme.primary else clay.sunken,
        animationSpec = motion.tweenFast(),
        label = "clay_switch_track"
    )
    val thumbOffset by animateDpAsState(
        targetValue = if (checked) 24.dp else 4.dp,
        animationSpec = motion.navDpSpring(),
        label = "clay_switch_thumb"
    )
    val thumbColor = if (clay.isDark && !checked) clay.surface else Color.White

    Box(
        modifier = modifier
            .size(width = 54.dp, height = 32.dp)
            .claySunken(
                sunkenColor = trackColor,
                highlightColor = if (checked) lerp(trackColor, Color.White, 0.25f) else clay.highlightShadow,
                shadowColor = if (checked) lerp(trackColor, Color.Black, 0.25f) else clay.dropShadow,
                cornerRadius = 100.dp,
                depth = 3.dp,
                isDark = clay.isDark,
                flatTonalOnly = motion.shadowsDisabled
            )
            .clip(CircleShape)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                role = Role.Switch,
                onClick = {
                    motion.performTapHaptic(view)
                    onCheckedChange(!checked)
                }
            ),
        contentAlignment = Alignment.CenterStart
    ) {
        Box(
            modifier = Modifier
                .offset(x = thumbOffset)
                .size(24.dp)
                .clayRaised(
                    surfaceColor = thumbColor,
                    highlightColor = Color.White,
                    shadowColor = clay.dropShadow,
                    cornerRadius = 100.dp,
                    elevation = 3.dp,
                    isPressed = false,
                    isDark = false,
                    flatTonalOnly = motion.shadowsDisabled
                )
        )
    }
}

/**
 * Custom Soft Clay 3D Slider replacing stock Material3 Sliders whose flat tracks/step ticks look broken.
 * Features a sunken clay groove, filled primary capsule bar, and raised clay thumb with smooth drag/tap.
 */
@Composable
fun ClaySlider(
    value: Float,
    onValueChange: (Float) -> Unit,
    valueRange: ClosedFloatingPointRange<Float> = 0f..1f,
    modifier: Modifier = Modifier,
    steps: Int = 0,
    enabled: Boolean = true,
    activeColor: Color = MaterialTheme.colorScheme.primary
) {
    val clay = rememberClayPalette()
    val motion = LocalWebNestMotion.current
    val visualStyle = LocalWebNestVisualStyle.current
    val density = LocalDensity.current
    val view = LocalView.current

    val span = (valueRange.endInclusive - valueRange.start).coerceAtLeast(0.0001f)
    val clampedFraction = ((value - valueRange.start) / span).coerceIn(0f, 1f)

    var trackWidthPx by remember { mutableFloatStateOf(1f) }
    var isDragging by remember { mutableStateOf(false) }

    val latestOnChange by rememberUpdatedState(onValueChange)
    val latestRange by rememberUpdatedState(valueRange)
    val latestSteps by rememberUpdatedState(steps)

    fun quantizeAndEmit(fraction: Float) {
        val f = fraction.coerceIn(0f, 1f)
        val snapped = if (latestSteps > 0) {
            val segments = latestSteps + 1
            (f * segments).roundToInt() / segments.toFloat()
        } else f
        val mapped = latestRange.start + snapped * (latestRange.endInclusive - latestRange.start)
        latestOnChange(mapped.coerceIn(latestRange.start, latestRange.endInclusive))
    }

    val thumbScale by animateFloatAsState(
        targetValue = if (isDragging) 1.15f else 1.0f,
        animationSpec = motion.pressSpring(),
        label = "clay_slider_thumb_scale"
    )
    val thumbSize = 24.dp
    val thumbRadiusPx = with(density) { (thumbSize / 2).toPx() }
    val usableWidthPx = (trackWidthPx - thumbRadiusPx * 2f).coerceAtLeast(1f)
    val thumbOffsetDp = with(density) { (clampedFraction * usableWidthPx).toDp() }
    val fillFractionWidthDp = with(density) { (thumbRadiusPx + clampedFraction * usableWidthPx).toDp() }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = 42.dp)
            .onSizeChanged { trackWidthPx = it.width.toFloat().coerceAtLeast(1f) }
            .pointerInput(enabled) {
                if (!enabled) return@pointerInput
                detectTapGestures { offset ->
                    val fraction = (offset.x - thumbRadiusPx) / usableWidthPx
                    motion.performTapHaptic(view)
                    quantizeAndEmit(fraction)
                }
            }
            .pointerInput(enabled) {
                if (!enabled) return@pointerInput
                detectDragGestures(
                    onDragStart = { startOffset ->
                        isDragging = true
                        val fraction = (startOffset.x - thumbRadiusPx) / usableWidthPx
                        quantizeAndEmit(fraction)
                    },
                    onDragEnd = { isDragging = false },
                    onDragCancel = { isDragging = false },
                    onDrag = { change, _ ->
                        change.consume()
                        val fraction = (change.position.x - thumbRadiusPx) / usableWidthPx
                        quantizeAndEmit(fraction)
                    }
                )
            },
        contentAlignment = Alignment.CenterStart
    ) {
        // Sunken clay groove track
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(10.dp)
                .claySunken(
                    sunkenColor = clay.sunken,
                    highlightColor = clay.highlightShadow,
                    shadowColor = clay.dropShadow,
                    cornerRadius = 100.dp,
                    depth = 3.dp,
                    isDark = clay.isDark,
                    flatTonalOnly = motion.shadowsDisabled
                )
        )

        // Active filled gradient bar inside groove
        val fillColor = if (enabled) activeColor else clay.textSecondary
        Box(
            modifier = Modifier
                .width(fillFractionWidthDp.coerceAtLeast(10.dp))
                .height(10.dp)
                .clayRaised(
                    surfaceColor = fillColor,
                    highlightColor = lerp(fillColor, Color.White, 0.3f),
                    shadowColor = lerp(fillColor, Color.Black, 0.2f),
                    cornerRadius = 100.dp,
                    elevation = 1.dp,
                    isDark = clay.isDark,
                    flatTonalOnly = true
                )
        )

        // Raised circular clay thumb
        val thumbBg = if (clay.isDark) lerp(clay.surface, Color.White, 0.08f) else Color.White
        Box(
            modifier = Modifier
                .offset(x = thumbOffsetDp)
                .size(thumbSize)
                .graphicsLayer {
                    scaleX = thumbScale
                    scaleY = thumbScale
                }
                .clayRaised(
                    surfaceColor = thumbBg,
                    highlightColor = Color.White,
                    shadowColor = clay.dropShadow,
                    cornerRadius = 100.dp,
                    elevation = 4.dp,
                    isPressed = isDragging,
                    isDark = clay.isDark,
                    flatTonalOnly = motion.shadowsDisabled,
                    shadowIntensity = visualStyle.shadowIntensity,
                    shadowSoftness = visualStyle.shadowSoftness,
                    highlightStrength = visualStyle.highlightStrength
                )
                .border(2.dp, fillColor, CircleShape)
        )
    }
}

/**
 * Sunken Soft Clay Text Input / Search Bar.
 */
@Composable
fun ClaySunkenTextField(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    modifier: Modifier = Modifier,
    leadingIcon: (@Composable () -> Unit)? = null,
    trailingIcon: (@Composable () -> Unit)? = null,
    singleLine: Boolean = true,
    minLines: Int = 1,
    maxLines: Int = if (singleLine) 1 else 6,
    cornerRadius: Dp = 100.dp,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
    visualTransformation: VisualTransformation = VisualTransformation.None,
    textStyle: TextStyle = MaterialTheme.typography.bodyMedium,
    contentPadding: PaddingValues = PaddingValues(horizontal = 16.dp, vertical = 12.dp)
) {
    val clay = rememberClayPalette()
    val motion = LocalWebNestMotion.current
    val effectiveStyle = textStyle.copy(color = clay.textPrimary)

    BasicTextField(
        value = value,
        onValueChange = onValueChange,
        singleLine = singleLine,
        minLines = minLines,
        maxLines = maxLines,
        keyboardOptions = keyboardOptions,
        visualTransformation = visualTransformation,
        textStyle = effectiveStyle,
        cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
        modifier = modifier
            .defaultMinSize(minHeight = 48.dp)
            .claySunken(
                sunkenColor = clay.sunken,
                highlightColor = clay.highlightShadow,
                shadowColor = clay.dropShadow,
                cornerRadius = cornerRadius,
                depth = 4.dp,
                isDark = clay.isDark,
                flatTonalOnly = motion.shadowsDisabled
            ),
        decorationBox = { innerTextField ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(contentPadding),
                verticalAlignment = if (singleLine) Alignment.CenterVertically else Alignment.Top
            ) {
                if (leadingIcon != null) {
                    leadingIcon()
                    Spacer(modifier = Modifier.width(10.dp))
                }
                Box(modifier = Modifier.weight(1f)) {
                    if (value.isEmpty()) {
                        Text(
                            text = placeholder,
                            style = textStyle,
                            color = clay.textSecondary,
                            maxLines = if (singleLine) 1 else 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    innerTextField()
                }
                if (trailingIcon != null) {
                    Spacer(modifier = Modifier.width(8.dp))
                    trailingIcon()
                }
            }
        }
    )
}

/**
 * Grouped Soft Clay container honoring density & card corner radius.
 */
@Composable
fun ClayGroupContainer(
    modifier: Modifier = Modifier,
    containerColor: Color? = null,
    contentPadding: PaddingValues = PaddingValues(18.dp),
    content: @Composable ColumnScope.() -> Unit
) {
    val motion = LocalWebNestMotion.current
    val visualStyle = LocalWebNestVisualStyle.current
    ClayCard(
        modifier = modifier.fillMaxWidth(),
        containerColor = containerColor,
        cornerRadius = visualStyle.cardCornerRadiusDp.dp,
        elevation = 5.dp,
        flatTonal = motion.flatDenseRows,
        contentPadding = contentPadding,
        content = content
    )
}

@Composable
fun ClayToggleRow(
    title: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    subtitle: String? = null
) {
    val clay = rememberClayPalette()
    val motion = LocalWebNestMotion.current
    val view = LocalView.current

    Row(
        modifier = modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = 48.dp)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null
            ) {
                motion.performTapHaptic(view)
                onCheckedChange(!checked)
            }
            .padding(vertical = 6.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                color = clay.textPrimary
            )
            if (!subtitle.isNullOrBlank()) {
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = clay.textSecondary
                )
            }
        }
        ClaySwitch(
            checked = checked,
            onCheckedChange = onCheckedChange
        )
    }
}
