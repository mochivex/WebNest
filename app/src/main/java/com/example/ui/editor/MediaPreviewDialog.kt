package com.example.ui.editor

import android.graphics.Typeface
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AudioFile
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.FontDownload
import androidx.compose.material.icons.filled.InsertDriveFile
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.engine.ProjectFileManager
import com.example.ui.components.ClayCapsuleButton
import com.example.ui.components.ClayCard
import com.example.ui.components.ClayIconBadge
import com.example.ui.components.formatBytes
import com.example.ui.components.rememberClayPalette
import com.example.ui.theme.JetBrainsMonoFamily
import java.io.File

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MediaPreviewSheet(
    relativePath: String,
    file: File,
    onDismiss: () -> Unit,
    onShare: () -> Unit
) {
    val clay = rememberClayPalette()
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val ext = file.extension.lowercase()

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = clay.background,
        shape = RoundedCornerShape(topStart = 30.dp, topEnd = 30.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = file.name,
                        style = MaterialTheme.typography.titleLarge,
                        color = clay.textPrimary
                    )
                    Text(
                        text = "$relativePath • ${formatBytes(file.length())}",
                        fontFamily = JetBrainsMonoFamily,
                        style = MaterialTheme.typography.labelSmall,
                        color = clay.textSecondary
                    )
                }
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Filled.Close, contentDescription = "Close", tint = clay.textSecondary)
                }
            }

            when {
                ProjectFileManager.isImageExtension(ext) -> {
                    ClayCard(
                        containerColor = clay.sunken,
                        cornerRadius = 24.dp,
                        elevation = 0.dp,
                        contentPadding = PaddingValues(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        AsyncImage(
                            model = file,
                            contentDescription = file.name,
                            contentScale = ContentScale.Fit,
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 160.dp, max = 320.dp)
                                .clip(RoundedCornerShape(16.dp))
                        )
                    }
                }

                ProjectFileManager.isFontExtension(ext) -> {
                    val loadedTypeface = remember(file.absolutePath) {
                        runCatching { Typeface.createFromFile(file) }.getOrNull()
                    }
                    ClayCard(
                        containerColor = clay.periwinkle,
                        cornerRadius = 24.dp,
                        contentPadding = PaddingValues(18.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            ClayIconBadge(
                                icon = Icons.Filled.FontDownload,
                                containerColor = clay.surface,
                                size = 40.dp
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Text(
                                text = "Font Specimen",
                                style = MaterialTheme.typography.titleMedium,
                                color = clay.textPrimary
                            )
                        }
                        Spacer(modifier = Modifier.height(14.dp))
                        val fontFamily = loadedTypeface?.let { FontFamily(it) } ?: FontFamily.Default
                        Text(
                            text = "The quick brown fox jumps over the lazy dog.\n0123456789 !@#\$%^&*()",
                            fontFamily = fontFamily,
                            fontSize = 18.sp,
                            lineHeight = 26.sp,
                            color = clay.textPrimary
                        )
                    }
                }

                else -> {
                    ClayCard(
                        containerColor = clay.lilac,
                        cornerRadius = 24.dp,
                        contentPadding = PaddingValues(20.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            ClayIconBadge(
                                icon = if (ext in setOf("mp3", "wav", "ogg", "mp4", "webm")) {
                                    Icons.Filled.AudioFile
                                } else {
                                    Icons.Filled.InsertDriveFile
                                },
                                containerColor = clay.surface,
                                size = 48.dp
                            )
                            Spacer(modifier = Modifier.width(14.dp))
                            Column {
                                Text(
                                    text = "${ext.uppercase().ifBlank { "Binary" }} Asset",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = clay.textPrimary
                                )
                                Text(
                                    text = "Size: ${formatBytes(file.length())}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = clay.textSecondary
                                )
                            }
                        }
                    }
                }
            }

            ClayCapsuleButton(
                onClick = onShare,
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(Icons.Filled.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text("Share File", style = MaterialTheme.typography.labelLarge)
            }

            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}
