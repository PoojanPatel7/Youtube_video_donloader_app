package com.poojan.yt_downloader.ui.components

import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.DocumentsContract
import android.webkit.MimeTypeMap
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.FolderOpen
import androidx.compose.material.icons.outlined.Pause
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.OpenInNew
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.FileProvider
import com.poojan.yt_downloader.data.DownloadState
import com.poojan.yt_downloader.data.FormatOption
import com.poojan.yt_downloader.data.FormatType
import com.poojan.yt_downloader.ui.theme.*
import java.io.File

@Composable
fun DownloadPanel(
    state: DownloadState,
    selectedFormat: FormatOption?,
    onStartDownload: () -> Unit,
    onTogglePause: () -> Unit,
    onCancel: () -> Unit,
    onReset: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Card(
        modifier = modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 6.dp),
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = MetalSlate),
        border = BorderStroke(1.dp, BorderSubtle),
    ) {
        Column(Modifier.padding(16.dp)) {
            Text("DOWNLOAD", style = MaterialTheme.typography.titleMedium, color = TextTertiary)
            Spacer(Modifier.height(12.dp))

            when (state) {
                is DownloadState.Downloading -> ProgressSection(state, onTogglePause, onCancel)
                is DownloadState.Complete -> CompleteSection(state)
                is DownloadState.Failed -> FailedSection(state)
                else -> {}
            }

            // Main download button
            DownloadButton(state, selectedFormat, onStartDownload, onReset)

            // Chrome-style buttons after download complete
            if (state is DownloadState.Complete) {
                Spacer(Modifier.height(10.dp))
                ChromeStyleButtons(state.filePath)
            }
        }
    }
}

/**
 * Chrome-style "Open" and "Show in Folder" buttons after download.
 */
@Composable
private fun ChromeStyleButtons(filePath: String) {
    val context = LocalContext.current
    val file = File(filePath)
    val isFile = file.isFile

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        // ── OPEN button — plays the video/audio directly ──
        Button(
            onClick = {
                try {
                    val f = File(filePath)
                    val uri = FileProvider.getUriForFile(
                        context,
                        "${context.packageName}.fileprovider",
                        f,
                    )
                    val ext = f.extension.lowercase()
                    val mimeType = when (ext) {
                        "mp4", "mkv", "webm" -> "video/*"
                        "mp3", "m4a", "aac", "ogg", "opus" -> "audio/*"
                        else -> MimeTypeMap.getSingleton()
                            .getMimeTypeFromExtension(ext) ?: "*/*"
                    }
                    val intent = Intent(Intent.ACTION_VIEW).apply {
                        setDataAndType(uri, mimeType)
                        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    }
                    context.startActivity(intent)
                } catch (_: Exception) {
                    // If file-level open fails, try opening the folder
                    try {
                        val intent = Intent(Intent.ACTION_VIEW).apply {
                            data = Uri.parse(
                                "content://com.android.externalstorage.documents/document/primary:Download%2FYtDropPro"
                            )
                            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                        }
                        context.startActivity(intent)
                    } catch (_: Exception) {}
                }
            },
            modifier = Modifier.weight(1f).height(46.dp),
            shape = RoundedCornerShape(10.dp),
            colors = ButtonDefaults.buttonColors(containerColor = AppleBlue),
            enabled = isFile,
        ) {
            Icon(Icons.Outlined.OpenInNew, null, Modifier.size(18.dp), tint = PureWhite)
            Spacer(Modifier.width(8.dp))
            Text(
                "Open",
                fontSize = 15.sp,
                fontWeight = FontWeight.SemiBold,
                color = PureWhite,
            )
        }

        // ── SHOW IN FOLDER button — opens file manager at that location ──
        OutlinedButton(
            onClick = {
                try {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                        val uri = Uri.parse(
                            "content://com.android.externalstorage.documents/document/primary:Download%2FYtDropPro"
                        )
                        val intent = Intent(Intent.ACTION_VIEW).apply {
                            setDataAndType(uri, DocumentsContract.Document.MIME_TYPE_DIR)
                            addFlags(
                                Intent.FLAG_ACTIVITY_NEW_TASK or
                                Intent.FLAG_GRANT_READ_URI_PERMISSION
                            )
                        }
                        context.startActivity(intent)
                    } else {
                        val intent = Intent(Intent.ACTION_VIEW).apply {
                            data = Uri.parse(
                                "content://com.android.externalstorage.documents/root/primary"
                            )
                            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                        }
                        context.startActivity(intent)
                    }
                } catch (_: Exception) {
                    // Fallback: open Files app
                    try {
                        val intent = context.packageManager
                            .getLaunchIntentForPackage("com.google.android.documentsui")
                            ?: context.packageManager
                                .getLaunchIntentForPackage("com.android.documentsui")
                        intent?.let { context.startActivity(it) }
                    } catch (_: Exception) { }
                }
            },
            modifier = Modifier.weight(1f).height(46.dp),
            shape = RoundedCornerShape(10.dp),
            border = BorderStroke(1.dp, Emerald),
            colors = ButtonDefaults.outlinedButtonColors(contentColor = Emerald),
        ) {
            Icon(Icons.Outlined.FolderOpen, null, Modifier.size(18.dp))
            Spacer(Modifier.width(6.dp))
            Text(
                "Show in Folder",
                fontSize = 14.sp,
                fontWeight = FontWeight.SemiBold,
            )
        }
    }
}

@Composable
private fun ProgressSection(
    state: DownloadState.Downloading,
    onTogglePause: () -> Unit,
    onCancel: () -> Unit,
) {
    val animatedProgress by animateFloatAsState(
        targetValue = state.progress,
        animationSpec = tween(300),
        label = "progress",
    )

    Surface(
        shape = RoundedCornerShape(10.dp),
        color = Surface,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(Modifier.padding(14.dp)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(
                    text = "%.1f%%".format(state.progress * 100),
                    style = MaterialTheme.typography.displayLarge,
                    color = AppleBlueHi,
                )
                if (state.eta.isNotEmpty()) {
                    Text(
                        text = "ETA ${state.eta}",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextTertiary,
                        modifier = Modifier.align(Alignment.Bottom),
                    )
                }
            }

            Spacer(Modifier.height(8.dp))

            LinearProgressIndicator(
                progress = { animatedProgress },
                modifier = Modifier.fillMaxWidth().height(6.dp),
                color = if (state.isPaused) WarnOrange else AppleBlue,
                trackColor = ObsidianBlack,
                drawStopIndicator = {},
            )

            Spacer(Modifier.height(12.dp))

            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                StatItem("Downloaded", state.downloaded)
                StatItem("Total", state.total)
                StatItem("Speed", state.speed)
                StatItem("Elapsed", state.elapsed)
            }

            Spacer(Modifier.height(12.dp))

            Row {
                OutlinedButton(
                    onClick = onTogglePause,
                    modifier = Modifier.height(36.dp),
                    shape = RoundedCornerShape(6.dp),
                    border = BorderStroke(1.dp, if (state.isPaused) AppleBlue else BorderSubtle),
                    colors = ButtonDefaults.outlinedButtonColors(
                        containerColor = if (state.isPaused) AppleBlue else Surface,
                    ),
                    contentPadding = PaddingValues(horizontal = 12.dp),
                ) {
                    Icon(
                        if (state.isPaused) Icons.Outlined.PlayArrow else Icons.Outlined.Pause,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp),
                        tint = PureWhite,
                    )
                    Spacer(Modifier.width(4.dp))
                    Text(
                        if (state.isPaused) "Resume" else "Pause",
                        style = MaterialTheme.typography.bodySmall,
                        color = PureWhite,
                    )
                }

                Spacer(Modifier.width(10.dp))

                OutlinedButton(
                    onClick = onCancel,
                    modifier = Modifier.height(36.dp),
                    shape = RoundedCornerShape(6.dp),
                    border = BorderStroke(1.dp, ErrorRed),
                    colors = ButtonDefaults.outlinedButtonColors(containerColor = ErrorDim),
                    contentPadding = PaddingValues(horizontal = 12.dp),
                ) {
                    Icon(Icons.Outlined.Close, null, Modifier.size(16.dp), tint = ErrorRed)
                    Spacer(Modifier.width(4.dp))
                    Text("Cancel", style = MaterialTheme.typography.bodySmall, color = ErrorRed)
                }
            }
        }
    }

    Spacer(Modifier.height(10.dp))
}

@Composable
private fun CompleteSection(state: DownloadState.Complete) {
    val file = File(state.filePath)
    val fileName = if (file.isFile) file.name else ""

    Surface(
        shape = RoundedCornerShape(10.dp),
        color = Surface,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(Modifier.padding(14.dp)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text("✓ Complete", style = MaterialTheme.typography.displayLarge, color = Emerald)
                Text(state.elapsed, style = MaterialTheme.typography.bodySmall, color = TextTertiary,
                    modifier = Modifier.align(Alignment.Bottom))
            }
            Spacer(Modifier.height(4.dp))
            if (fileName.isNotEmpty()) {
                Text(
                    fileName,
                    style = MaterialTheme.typography.bodySmall,
                    color = TextTertiary,
                    maxLines = 1,
                )
            }
            Text(
                "Saved to Downloads/YtDropPro/",
                style = MaterialTheme.typography.bodySmall,
                color = DimGrey,
            )
            Spacer(Modifier.height(8.dp))
            LinearProgressIndicator(
                progress = { 1f },
                modifier = Modifier.fillMaxWidth().height(6.dp),
                color = Emerald,
                trackColor = ObsidianBlack,
                drawStopIndicator = {},
            )
        }
    }
    Spacer(Modifier.height(10.dp))
}

@Composable
private fun FailedSection(state: DownloadState.Failed) {
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = Surface,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(Modifier.padding(14.dp)) {
            Text(
                if (state.isCancelled) "✗ Cancelled" else "✗ Failed",
                style = MaterialTheme.typography.displayLarge,
                color = ErrorRed,
            )
            Spacer(Modifier.height(4.dp))
            Text(state.message, style = MaterialTheme.typography.bodySmall, color = TextTertiary)
            Spacer(Modifier.height(8.dp))
            LinearProgressIndicator(
                progress = { 1f },
                modifier = Modifier.fillMaxWidth().height(6.dp),
                color = ErrorRed,
                trackColor = ObsidianBlack,
                drawStopIndicator = {},
            )
        }
    }
    Spacer(Modifier.height(10.dp))
}

@Composable
private fun StatItem(label: String, value: String) {
    Column {
        Text(label, style = MaterialTheme.typography.bodySmall, color = DimGrey)
        Text(value, style = MaterialTheme.typography.bodyLarge, color = PureWhite)
    }
}

@Composable
private fun DownloadButton(
    state: DownloadState,
    selectedFormat: FormatOption?,
    onStartDownload: () -> Unit,
    onReset: () -> Unit,
) {
    val (text, containerColor, textColor, enabled, onClick) = when {
        state is DownloadState.Downloading -> ButtonConfig(
            "Downloading...", Surface, TextTertiary, false, {}
        )
        state is DownloadState.Complete -> ButtonConfig(
            "✓  Download complete  ·  Tap to download again",
            EmeraldDim, Emerald, true, onReset
        )
        state is DownloadState.Failed && state.isCancelled -> ButtonConfig(
            "↻  Restart download", ErrorDim, ErrorRed, true, onReset
        )
        state is DownloadState.Failed -> ButtonConfig(
            "✗  Failed — Tap to retry", ErrorDim, ErrorRed, true, onReset
        )
        selectedFormat != null -> {
            val ext = if (selectedFormat.type == FormatType.VIDEO) "MP4" else selectedFormat.badge
            ButtonConfig(
                "⬇  Download  ·  ${selectedFormat.label}  [$ext]",
                AppleBlue, PureWhite, true, onStartDownload
            )
        }
        else -> ButtonConfig(
            "⬇  Select a quality first", Surface, DimGrey, false, {}
        )
    }

    Button(
        onClick = onClick,
        enabled = enabled,
        modifier = Modifier.fillMaxWidth().height(48.dp),
        shape = RoundedCornerShape(10.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = containerColor,
            disabledContainerColor = containerColor,
        ),
    ) {
        Text(text, style = MaterialTheme.typography.labelLarge, color = textColor)
    }
}

private data class ButtonConfig(
    val text: String,
    val containerColor: androidx.compose.ui.graphics.Color,
    val textColor: androidx.compose.ui.graphics.Color,
    val enabled: Boolean,
    val onClick: () -> Unit,
)
