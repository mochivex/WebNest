package com.example.ui.components

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.CutCornerShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddToHomeScreen
import androidx.compose.material.icons.filled.Analytics
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Calculate
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.DriveFileRenameOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Extension
import androidx.compose.material.icons.filled.FileDownload
import androidx.compose.material.icons.filled.FolderZip
import androidx.compose.material.icons.filled.Games
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.filled.Science
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.StarBorder
import androidx.compose.material.icons.filled.Terminal
import androidx.compose.material.icons.outlined.Analytics
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Bolt
import androidx.compose.material.icons.outlined.Calculate
import androidx.compose.material.icons.outlined.Code
import androidx.compose.material.icons.outlined.Dashboard
import androidx.compose.material.icons.outlined.Extension
import androidx.compose.material.icons.outlined.Games
import androidx.compose.material.icons.outlined.Language
import androidx.compose.material.icons.outlined.MusicNote
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.Science
import androidx.compose.material.icons.outlined.Terminal
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.AppIconShape
import com.example.data.BackgroundMode
import com.example.data.DateFormatStyle
import com.example.data.IconStyleMode
import com.example.data.StorageUnitMode
import com.example.data.WallpaperPreset
import com.example.data.WebProjectEntity
import com.example.engine.QrCodeGenerator
import com.example.ui.theme.DarkLetterIconPastels
import com.example.ui.theme.LightLetterIconPastels
import com.example.ui.theme.LocalWebNestMotion
import com.example.ui.theme.LocalWebNestVisualStyle
import com.example.ui.theme.parseHexColor
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.random.Random

data class IconChoice(
    val key: String,
    val label: String,
    val vector: ImageVector,
    val outlinedVector: ImageVector = vector
)

val AvailableProjectIcons = listOf(
    IconChoice("auto", "Letter", Icons.Filled.AutoAwesome, Icons.Outlined.AutoAwesome),
    IconChoice("code", "Code", Icons.Filled.Code, Icons.Outlined.Code),
    IconChoice("dashboard", "Workspace", Icons.Filled.Dashboard, Icons.Outlined.Dashboard),
    IconChoice("music", "Audio", Icons.Filled.MusicNote, Icons.Outlined.MusicNote),
    IconChoice("palette", "Design", Icons.Filled.Palette, Icons.Outlined.Palette),
    IconChoice("terminal", "Terminal", Icons.Filled.Terminal, Icons.Outlined.Terminal),
    IconChoice("games", "Games", Icons.Filled.Games, Icons.Outlined.Games),
    IconChoice("analytics", "Analytics", Icons.Filled.Analytics, Icons.Outlined.Analytics),
    IconChoice("bolt", "Utility", Icons.Filled.Bolt, Icons.Outlined.Bolt),
    IconChoice("calculate", "Calc", Icons.Filled.Calculate, Icons.Outlined.Calculate),
    IconChoice("science", "Lab", Icons.Filled.Science, Icons.Outlined.Science),
    IconChoice("extension", "Module", Icons.Filled.Extension, Icons.Outlined.Extension),
    IconChoice("web", "Web", Icons.Filled.Language, Icons.Outlined.Language)
)

fun resolveProjectIconVector(
    key: String,
    styleMode: IconStyleMode = IconStyleMode.FILLED
): ImageVector {
    val choice = AvailableProjectIcons.firstOrNull { it.key == key } ?: AvailableProjectIcons[1]
    return if (styleMode == IconStyleMode.OUTLINED) choice.outlinedVector else choice.vector
}

fun resolveAppIconShape(shape: AppIconShape): Shape {
    return when (shape) {
        AppIconShape.SQUIRCLE -> RoundedCornerShape(20.dp)
        AppIconShape.ROUNDED_SQUARE -> RoundedCornerShape(16.dp)
        AppIconShape.CIRCLE -> CircleShape
        AppIconShape.HEX_CUT -> CutCornerShape(12.dp)
    }
}

fun resolveAppIconCornerDp(shape: AppIconShape, sizeDp: Int): Dp {
    return when (shape) {
        AppIconShape.SQUIRCLE -> if (sizeDp <= 44) 16.dp else 20.dp
        AppIconShape.ROUNDED_SQUARE -> if (sizeDp <= 44) 14.dp else 16.dp
        AppIconShape.CIRCLE -> 100.dp
        AppIconShape.HEX_CUT -> 12.dp
    }
}

fun extractInitials(name: String): String {
    val words = name.trim().split(Regex("\\s+")).filter { it.isNotBlank() }
    if (words.isEmpty()) return "W"
    if (words.size == 1) {
        val clean = words[0].filter { it.isLetterOrDigit() }
        return if (clean.isNotEmpty()) clean.take(1).uppercase() else words[0].take(1).uppercase()
    }
    val first = words[0].firstOrNull { it.isLetterOrDigit() } ?: words[0].first()
    val second = words[1].firstOrNull { it.isLetterOrDigit() } ?: words[1].first()
    return "$first$second".uppercase()
}

@Composable
fun ProjectAppIcon(
    project: WebProjectEntity,
    iconShape: AppIconShape,
    sizeDp: Int,
    showBadges: Boolean = true,
    modifier: Modifier = Modifier
) {
    val clay = rememberClayPalette()
    val motion = LocalWebNestMotion.current
    val visualStyle = LocalWebNestVisualStyle.current
    val context = LocalContext.current
    val density = LocalDensity.current
    val dSize: Dp = sizeDp.dp
    val targetPx = remember(sizeDp, density.density) {
        with(density) { dSize.roundToPx() }.coerceAtLeast(48)
    }
    val cornerDp = resolveAppIconCornerDp(iconShape, sizeDp)
    val shape = remember(iconShape, cornerDp) {
        if (iconShape == AppIconShape.CIRCLE) CircleShape else RoundedCornerShape(cornerDp)
    }

    val iconBitmap by produceState<ImageBitmap?>(
        initialValue = null,
        key1 = project.id,
        key2 = project.customIconPath,
        key3 = project.updatedAt
    ) {
        value = ProjectImageCache.resolveAndLoadProjectIcon(
            projectsRoot = File(context.filesDir, "projects"),
            project = project,
            targetSizePx = targetPx
        )
    }

    val pastelPalette = if (clay.isDark) DarkLetterIconPastels else LightLetterIconPastels
    val nameIndex = remember(project.name, pastelPalette.size) {
        abs(project.name.lowercase().hashCode()) % pastelPalette.size
    }
    val letterPastel = pastelPalette[nameIndex]

    val explicitVector = project.iconKey != "auto" && project.iconKey != "code"
    val accent = parseHexColor(project.accentColorHex, MaterialTheme.colorScheme.primary)
    val isOutlinedStyle = visualStyle.iconStyleMode == IconStyleMode.OUTLINED
    val tileColor = when {
        iconBitmap != null -> clay.surface
        isOutlinedStyle -> clay.surface
        explicitVector -> lerp(clay.surface, accent, if (clay.isDark) 0.24f else 0.16f)
        else -> letterPastel
    }
    val highlight = lerp(tileColor, Color.White, if (clay.isDark) 0.16f else 0.55f)
    val shadow = if (clay.isDark) clay.dropShadow else lerp(tileColor, clay.dropShadow, 0.45f)
    val useFlat = motion.shadowsDisabled || (motion.flatDenseRows && sizeDp <= 52) || isOutlinedStyle
    val outlineModifier = if (isOutlinedStyle && iconBitmap == null) {
        Modifier.border(BorderStroke(1.5.dp, accent.copy(alpha = 0.65f)), shape)
    } else Modifier

    Box(modifier = modifier.size(dSize)) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .clayRaised(
                    surfaceColor = tileColor,
                    highlightColor = highlight,
                    shadowColor = shadow,
                    cornerRadius = cornerDp,
                    elevation = 4.dp,
                    isPressed = false,
                    isDark = clay.isDark,
                    flatTonalOnly = useFlat,
                    shadowIntensity = visualStyle.shadowIntensity,
                    shadowSoftness = visualStyle.shadowSoftness,
                    highlightStrength = visualStyle.highlightStrength
                )
                .then(outlineModifier)
                .clip(shape),
            contentAlignment = Alignment.Center
        ) {
            val loaded = iconBitmap
            if (loaded != null) {
                Image(
                    bitmap = loaded,
                    contentDescription = project.name,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            } else if (explicitVector) {
                Icon(
                    imageVector = resolveProjectIconVector(project.iconKey, visualStyle.iconStyleMode),
                    contentDescription = project.name,
                    tint = if (clay.isDark && !isOutlinedStyle) clay.textPrimary else accent,
                    modifier = Modifier.size((sizeDp * 0.45f).dp)
                )
            } else {
                val initials = remember(project.name) { extractInitials(project.name) }
                Text(
                    text = initials,
                    style = MaterialTheme.typography.titleLarge.copy(
                        fontSize = (sizeDp * (if (initials.length > 1) 0.34f else 0.42f)).sp,
                        fontWeight = FontWeight.SemiBold
                    ),
                    color = if (isOutlinedStyle) accent else clay.textPrimary,
                    textAlign = TextAlign.Center
                )
            }
        }

        if (showBadges && project.isProtected) {
            Box(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .offset(x = 2.dp, y = 2.dp)
                    .size(18.dp)
                    .clayRaised(
                        surfaceColor = clay.surface,
                        highlightColor = clay.highlightShadow,
                        shadowColor = clay.dropShadow,
                        cornerRadius = 100.dp,
                        elevation = 2.dp,
                        isDark = clay.isDark,
                        flatTonalOnly = motion.flatDenseRows
                    )
                    .clip(CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Filled.Lock,
                    contentDescription = "Protected",
                    tint = clay.textPrimary,
                    modifier = Modifier.size(10.dp)
                )
            }
        } else if (showBadges && project.isFavorite) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .offset(x = 2.dp, y = (-2).dp)
                    .size(18.dp)
                    .clayRaised(
                        surfaceColor = clay.sand,
                        highlightColor = Color.White,
                        shadowColor = clay.dropShadow,
                        cornerRadius = 100.dp,
                        elevation = 2.dp,
                        isDark = clay.isDark,
                        flatTonalOnly = motion.flatDenseRows
                    )
                    .clip(CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Filled.Star,
                    contentDescription = "Favorite",
                    tint = if (clay.isDark) Color(0xFFF6C453) else Color(0xFFD97706),
                    modifier = Modifier.size(11.dp)
                )
            }
        }

        if (showBadges && project.isPinned) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .offset(x = (-2).dp, y = (-2).dp)
                    .size(18.dp)
                    .clayRaised(
                        surfaceColor = clay.periwinkle,
                        highlightColor = Color.White,
                        shadowColor = clay.dropShadow,
                        cornerRadius = 100.dp,
                        elevation = 2.dp,
                        isDark = clay.isDark,
                        flatTonalOnly = motion.flatDenseRows
                    )
                    .clip(CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Filled.PushPin,
                    contentDescription = "Pinned",
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(10.dp)
                )
            }
        }
    }
}

@Composable
fun ProjectLongPressMenu(
    expanded: Boolean,
    isFavorite: Boolean,
    onDismiss: () -> Unit,
    onOpen: () -> Unit,
    onToggleFavorite: () -> Unit,
    onEdit: () -> Unit,
    onShortcut: () -> Unit,
    onExportZip: () -> Unit,
    onDelete: () -> Unit,
    isPinned: Boolean = false,
    onTogglePin: (() -> Unit)? = null,
    onDuplicate: (() -> Unit)? = null,
    onRename: (() -> Unit)? = null
) {
    val clay = rememberClayPalette()
    DropdownMenu(
        expanded = expanded,
        onDismissRequest = onDismiss,
        containerColor = clay.surface,
        shape = RoundedCornerShape(22.dp)
    ) {
        DropdownMenuItem(
            text = { Text("Open", color = clay.textPrimary) },
            leadingIcon = { Icon(Icons.Filled.PlayArrow, contentDescription = null, tint = MaterialTheme.colorScheme.primary) },
            onClick = {
                onDismiss()
                onOpen()
            }
        )
        DropdownMenuItem(
            text = { Text(if (isFavorite) "Unfavorite" else "Favorite", color = clay.textPrimary) },
            leadingIcon = {
                Icon(
                    imageVector = if (isFavorite) Icons.Filled.Star else Icons.Filled.StarBorder,
                    contentDescription = null,
                    tint = clay.textPrimary
                )
            },
            onClick = {
                onDismiss()
                onToggleFavorite()
            }
        )
        if (onTogglePin != null) {
            DropdownMenuItem(
                text = { Text(if (isPinned) "Unpin" else "Pin to top", color = clay.textPrimary) },
                leadingIcon = { Icon(Icons.Filled.PushPin, contentDescription = null, tint = clay.textPrimary) },
                onClick = {
                    onDismiss()
                    onTogglePin()
                }
            )
        }
        DropdownMenuItem(
            text = { Text("Customize", color = clay.textPrimary) },
            leadingIcon = { Icon(Icons.Filled.Edit, contentDescription = null, tint = clay.textPrimary) },
            onClick = {
                onDismiss()
                onEdit()
            }
        )
        if (onRename != null) {
            DropdownMenuItem(
                text = { Text("Rename", color = clay.textPrimary) },
                leadingIcon = { Icon(Icons.Filled.DriveFileRenameOutline, contentDescription = null, tint = clay.textPrimary) },
                onClick = {
                    onDismiss()
                    onRename()
                }
            )
        }
        if (onDuplicate != null) {
            DropdownMenuItem(
                text = { Text("Duplicate", color = clay.textPrimary) },
                leadingIcon = { Icon(Icons.Filled.ContentCopy, contentDescription = null, tint = clay.textPrimary) },
                onClick = {
                    onDismiss()
                    onDuplicate()
                }
            )
        }
        DropdownMenuItem(
            text = { Text("Shortcut", color = clay.textPrimary) },
            leadingIcon = { Icon(Icons.Filled.AddToHomeScreen, contentDescription = null, tint = clay.textPrimary) },
            onClick = {
                onDismiss()
                onShortcut()
            }
        )
        DropdownMenuItem(
            text = { Text("Export ZIP", color = clay.textPrimary) },
            leadingIcon = { Icon(Icons.Filled.FileDownload, contentDescription = null, tint = clay.textPrimary) },
            onClick = {
                onDismiss()
                onExportZip()
            }
        )
        HorizontalDivider(color = clay.divider)
        DropdownMenuItem(
            text = { Text("Delete", color = MaterialTheme.colorScheme.error) },
            leadingIcon = { Icon(Icons.Filled.DeleteOutline, contentDescription = null, tint = MaterialTheme.colorScheme.error) },
            onClick = {
                onDismiss()
                onDelete()
            }
        )
    }
}

@Composable
fun BalancedEmptyStateCard(
    onImportZipClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val clay = rememberClayPalette()
    ClayCard(
        modifier = modifier.fillMaxWidth(),
        cornerRadius = 30.dp,
        contentPadding = PaddingValues(22.dp)
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier
                    .size(76.dp)
                    .clayRaised(
                        surfaceColor = clay.periwinkle,
                        highlightColor = Color.White,
                        shadowColor = clay.dropShadow,
                        cornerRadius = 20.dp,
                        elevation = 5.dp,
                        isDark = clay.isDark
                    )
                    .clip(RoundedCornerShape(20.dp)),
                contentAlignment = Alignment.Center
            ) {
                Image(
                    painter = painterResource(id = R.drawable.img_empty_vault_1795518303904),
                    contentDescription = "Empty WebNest Library",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            }

            Spacer(modifier = Modifier.height(16.dp))

            Text(
                text = "No projects yet",
                style = MaterialTheme.typography.headlineMedium,
                color = clay.textPrimary,
                textAlign = TextAlign.Center
            )

            Spacer(modifier = Modifier.height(6.dp))

            Text(
                text = "Import a ZIP to add your first offline web app",
                style = MaterialTheme.typography.bodyMedium,
                color = clay.textSecondary,
                textAlign = TextAlign.Center
            )

            Spacer(modifier = Modifier.height(18.dp))

            ClayCapsuleButton(onClick = onImportZipClick) {
                Icon(
                    imageVector = Icons.Filled.FolderZip,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(text = "Import ZIP", style = MaterialTheme.typography.labelLarge)
            }

            Spacer(modifier = Modifier.height(20.dp))
            HorizontalDivider(color = clay.divider)
            Spacer(modifier = Modifier.height(16.dp))

            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = "What you can do",
                    style = MaterialTheme.typography.labelLarge,
                    color = clay.textSecondary
                )

                WhatYouCanDoRow(
                    icon = Icons.Filled.FolderZip,
                    badgeColor = clay.periwinkle,
                    title = "Import ZIP projects",
                    subtitle = "Keep multi-page HTML, CSS, JS, images and fonts together"
                )
                WhatYouCanDoRow(
                    icon = Icons.Filled.CloudOff,
                    badgeColor = clay.mint,
                    title = "Run offline",
                    subtitle = "Launch projects anytime without internet or external hosting"
                )
                WhatYouCanDoRow(
                    icon = Icons.Filled.Palette,
                    badgeColor = clay.lilac,
                    title = "Customize",
                    subtitle = "Personalize icons, covers, themes and launcher layouts"
                )
                WhatYouCanDoRow(
                    icon = Icons.Filled.Lock,
                    badgeColor = clay.peach,
                    title = "App lock",
                    subtitle = "Protect your workspace or selected projects with PIN or password"
                )
            }
        }
    }
}

@Composable
private fun WhatYouCanDoRow(
    icon: ImageVector,
    badgeColor: Color,
    title: String,
    subtitle: String
) {
    val clay = rememberClayPalette()
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        ClayIconBadge(
            icon = icon,
            containerColor = badgeColor,
            size = 40.dp,
            iconSize = 18.dp,
            cornerRadius = 14.dp
        )
        Spacer(modifier = Modifier.width(12.dp))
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
    }
}

@Composable
fun SectionEmptyPlaceholder(
    icon: ImageVector,
    message: String,
    badgeColor: Color? = null,
    modifier: Modifier = Modifier
) {
    val clay = rememberClayPalette()
    ClayCard(
        modifier = modifier.fillMaxWidth(),
        cornerRadius = 24.dp,
        elevation = 4.dp,
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            ClayIconBadge(
                icon = icon,
                containerColor = badgeColor ?: clay.periwinkle,
                size = 38.dp,
                iconSize = 18.dp,
                cornerRadius = 100.dp
            )
            Spacer(modifier = Modifier.width(12.dp))
            Text(
                text = message,
                style = MaterialTheme.typography.bodyMedium,
                color = clay.textSecondary,
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
fun QrCodeView(
    content: String,
    sizeDp: Int = 156,
    modifier: Modifier = Modifier
) {
    val clay = rememberClayPalette()
    val matrix = remember(content) { QrCodeGenerator.encode(content) }
    Box(
        modifier = modifier
            .size(sizeDp.dp)
            .clayRaised(
                surfaceColor = Color.White,
                highlightColor = Color.White,
                shadowColor = clay.dropShadow,
                cornerRadius = 22.dp,
                elevation = 5.dp,
                isDark = false
            )
            .clip(RoundedCornerShape(22.dp))
            .padding(14.dp)
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val count = matrix.size
            if (count > 0) {
                val cell = size.width / count
                for (r in 0 until count) {
                    for (c in 0 until count) {
                        if (matrix[r][c]) {
                            drawRect(
                                color = Color(0xFF1B1D26),
                                topLeft = Offset(c * cell, r * cell),
                                size = Size(cell + 0.5f, cell + 0.5f)
                            )
                        }
                    }
                }
            }
        }
    }
}

/**
 * Full Wallpaper & Atmospheric Background Engine supporting all 7 UX Pass 2 modes:
 * SOLID, SOFT_TINT, GRADIENT (custom 2-color + angle), NOISE (cached grain bitmap),
 * SUBTLE_GRID, DOT_GRID, CUSTOM_IMAGE (off-thread downsampled + blur + dim + parallax).
 */
@Composable
fun AtmosphericWallpaperBackground(
    preset: WallpaperPreset = WallpaperPreset.OBSIDIAN_MINIMAL,
    backgroundMode: BackgroundMode? = null,
    gradientStartHex: String = "#EAE6F8",
    gradientEndHex: String = "#F2EFE9",
    gradientAngleDeg: Float = 135f,
    customBgImagePath: String = "",
    bgBlurRadius: Float = 0f,
    bgDimAlpha: Float = 0.15f,
    bgParallaxEnabled: Boolean = true,
    parallaxOffsetFraction: Float = 0f,
    modifier: Modifier = Modifier
) {
    val clay = rememberClayPalette()
    val primary = MaterialTheme.colorScheme.primary
    val bg = clay.background

    val mode = backgroundMode ?: when (preset) {
        WallpaperPreset.OBSIDIAN_MINIMAL -> BackgroundMode.SOLID
        WallpaperPreset.CYBER_GRID -> BackgroundMode.SUBTLE_GRID
        WallpaperPreset.MATRIX_DOTS -> BackgroundMode.DOT_GRID
        WallpaperPreset.AURORA_NEBULA -> BackgroundMode.SOFT_TINT
    }

    // Load custom image wallpaper asynchronously off the main thread
    val customBitmap by produceState<ImageBitmap?>(
        initialValue = null,
        key1 = mode,
        key2 = customBgImagePath
    ) {
        value = if (mode == BackgroundMode.CUSTOM_IMAGE && customBgImagePath.isNotBlank()) {
            withContext(Dispatchers.IO) {
                decodeDownsampledWallpaper(customBgImagePath, maxDimPx = 1440)
            }
        } else {
            null
        }
    }

    // Procedural noise grain cached once in memory for NOISE mode
    val noiseBitmap = remember(mode, clay.isDark) {
        if (mode == BackgroundMode.NOISE) generateNoiseTileBitmap(clay.isDark) else null
    }

    Box(modifier = modifier.fillMaxSize().background(bg)) {
        if (mode == BackgroundMode.CUSTOM_IMAGE && customBitmap != null) {
            val scaleFactor = if (bgParallaxEnabled) 1.08f else 1f
            val shiftY = if (bgParallaxEnabled) ((parallaxOffsetFraction.coerceIn(-1f, 1f)) * 28f) else 0f
            Image(
                bitmap = customBitmap!!,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        scaleX = scaleFactor
                        scaleY = scaleFactor
                        translationY = shiftY
                    }
                    .then(if (bgBlurRadius > 0.5f) Modifier.blur(bgBlurRadius.dp) else Modifier)
            )
            val overlayColor = if (clay.isDark) Color.Black else bg
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(overlayColor.copy(alpha = bgDimAlpha.coerceIn(0f, 0.85f)))
            )
        } else {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val w = size.width
                val h = size.height
                val pShift = if (bgParallaxEnabled) parallaxOffsetFraction.coerceIn(-1f, 1f) * 18.dp.toPx() else 0f

                when (mode) {
                    BackgroundMode.SOLID -> {
                        drawRect(
                            brush = Brush.verticalGradient(
                                colors = listOf(
                                    lerp(bg, clay.highlightShadow, if (clay.isDark) 0.05f else 0.14f),
                                    bg
                                )
                            )
                        )
                    }

                    BackgroundMode.SOFT_TINT -> {
                        drawCircle(
                            brush = Brush.radialGradient(
                                colors = listOf(primary.copy(alpha = 0.13f), Color.Transparent),
                                center = Offset(w * 0.85f, h * 0.14f + pShift),
                                radius = w * 0.82f
                            ),
                            center = Offset(w * 0.85f, h * 0.14f + pShift),
                            radius = w * 0.82f
                        )
                    }

                    BackgroundMode.GRADIENT -> {
                        val c1 = parseHexColor(gradientStartHex, lerp(bg, primary, 0.18f))
                        val c2 = parseHexColor(gradientEndHex, bg)
                        val rad = (gradientAngleDeg * PI / 180.0).toFloat()
                        val dx = cos(rad) * w * 0.5f
                        val dy = sin(rad) * h * 0.5f
                        val center = Offset(w * 0.5f, h * 0.5f + pShift)
                        drawRect(
                            brush = Brush.linearGradient(
                                colors = listOf(c1, c2),
                                start = Offset(center.x - dx, center.y - dy),
                                end = Offset(center.x + dx, center.y + dy)
                            )
                        )
                    }

                    BackgroundMode.NOISE -> {
                        noiseBitmap?.let { tile ->
                            val tileW = tile.width
                            val tileH = tile.height
                            var y = 0
                            while (y < h) {
                                var x = 0
                                while (x < w) {
                                    drawImage(
                                        image = tile,
                                        topLeft = Offset(x.toFloat(), y.toFloat()),
                                        alpha = if (clay.isDark) 0.16f else 0.22f
                                    )
                                    x += tileW
                                }
                                y += tileH
                            }
                        }
                    }

                    BackgroundMode.SUBTLE_GRID -> {
                        val step = 44.dp.toPx()
                        val lineColor = clay.divider.copy(alpha = 0.45f)
                        var x = 0f
                        while (x < w) {
                            drawLine(lineColor, Offset(x, 0f), Offset(x, h), strokeWidth = 1f)
                            x += step
                        }
                        var y = pShift % step
                        while (y < h) {
                            drawLine(lineColor, Offset(0f, y), Offset(w, y), strokeWidth = 1f)
                            y += step
                        }
                    }

                    BackgroundMode.DOT_GRID -> {
                        val spacing = 30.dp.toPx()
                        val dotColor = clay.divider.copy(alpha = 0.72f)
                        var x = spacing
                        while (x < w) {
                            var y = spacing + (pShift % spacing)
                            while (y < h) {
                                drawCircle(dotColor, radius = 1.4.dp.toPx(), center = Offset(x, y))
                                y += spacing
                            }
                            x += spacing
                        }
                    }

                    BackgroundMode.CUSTOM_IMAGE -> Unit
                }
            }
        }
    }
}

private fun decodeDownsampledWallpaper(path: String, maxDimPx: Int): ImageBitmap? {
    return runCatching {
        val file = File(path)
        if (!file.exists()) return null
        val opts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(file.absolutePath, opts)
        var inSample = 1
        while ((opts.outWidth / inSample) > maxDimPx || (opts.outHeight / inSample) > maxDimPx) {
            inSample *= 2
        }
        val decodeOpts = BitmapFactory.Options().apply { inSampleSize = inSample }
        BitmapFactory.decodeFile(file.absolutePath, decodeOpts)?.asImageBitmap()
    }.getOrNull()
}

private fun generateNoiseTileBitmap(isDark: Boolean): ImageBitmap {
    val size = 128
    val pixels = IntArray(size * size)
    val rng = Random(42)
    val base = if (isDark) 220 else 30
    for (i in pixels.indices) {
        val alpha = rng.nextInt(8, 36)
        pixels[i] = (alpha shl 24) or (base shl 16) or (base shl 8) or base
    }
    return Bitmap.createBitmap(pixels, size, size, Bitmap.Config.ARGB_8888).asImageBitmap()
}

fun formatBytes(
    bytes: Long,
    unitMode: StorageUnitMode = StorageUnitMode.AUTO
): String {
    if (bytes <= 0L) return if (unitMode == StorageUnitMode.MB) "0.00 MB" else "0 B"
    if (unitMode == StorageUnitMode.MB) {
        return String.format(Locale.US, "%.2f MB", bytes / (1024.0 * 1024.0))
    }
    if (bytes < 1024) return "$bytes B"
    val kb = bytes / 1024.0
    if (kb < 1024) return String.format(Locale.US, "%.1f KB", kb)
    val mb = kb / 1024.0
    return String.format(Locale.US, "%.1f MB", mb)
}

fun formatRelativeTime(
    timestamp: Long?,
    dateStyle: DateFormatStyle = DateFormatStyle.RELATIVE
): String {
    if (timestamp == null || timestamp <= 0L) return "Never opened"
    return when (dateStyle) {
        DateFormatStyle.RELATIVE -> {
            val diff = System.currentTimeMillis() - timestamp
            val mins = diff / 60_000L
            when {
                mins < 1 -> "Just now"
                mins < 60 -> "${mins}m ago"
                mins < 1440 -> "${mins / 60}h ago"
                else -> SimpleDateFormat("MMM d", Locale.US).format(Date(timestamp))
            }
        }
        DateFormatStyle.SHORT_DATE -> SimpleDateFormat("MMM d, yyyy", Locale.US).format(Date(timestamp))
        DateFormatStyle.ISO_DATE -> SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date(timestamp))
    }
}

fun formatShortDate(timestamp: Long): String {
    return SimpleDateFormat("MMM d, yyyy", Locale.US).format(Date(timestamp))
}
