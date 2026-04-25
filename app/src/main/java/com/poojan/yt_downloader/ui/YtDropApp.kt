package com.poojan.yt_downloader.ui

import androidx.compose.animation.*
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Update
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.poojan.yt_downloader.data.DownloadState
import com.poojan.yt_downloader.ui.components.*
import com.poojan.yt_downloader.ui.theme.*
import com.poojan.yt_downloader.viewmodel.CachedVideoInfo
import com.poojan.yt_downloader.viewmodel.DownloadViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun YtDropApp(viewModel: DownloadViewModel = viewModel()) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val url by viewModel.url.collectAsStateWithLifecycle()
    val selectedFormat by viewModel.selectedFormat.collectAsStateWithLifecycle()
    val videoInfo by viewModel.videoInfo.collectAsStateWithLifecycle()
    val updateStatus by viewModel.updateStatus.collectAsStateWithLifecycle()
    val isUpdating by viewModel.isUpdatingYtDlp.collectAsStateWithLifecycle()

    Scaffold(
        containerColor = ObsidianBlack,
        topBar = {
            YtDropTopBar(
                state = state,
                updateStatus = updateStatus,
                isUpdating = isUpdating,
                onUpdateYtDlp = { viewModel.manualUpdateYtDlp() },
            )
        },
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .background(ObsidianBlack),
        ) {
            // URL Input
            URLInputCard(
                url = url,
                onUrlChange = { viewModel.updateUrl(it) },
                onFetch = { viewModel.fetchInfo() },
                onClear = { viewModel.clearAll() },
                isFetching = state is DownloadState.Fetching,
                message = when (state) {
                    is DownloadState.Fetching -> "Connecting to YouTube..."
                    is DownloadState.Ready -> {
                        val s = state as DownloadState.Ready
                        "✓  Video loaded — ${s.formats.size} download options available"
                    }
                    is DownloadState.FetchError -> (state as DownloadState.FetchError).message
                    else -> ""
                },
                messageColor = when (state) {
                    is DownloadState.Fetching -> TextTertiary
                    is DownloadState.Ready -> Emerald
                    is DownloadState.FetchError -> ErrorRed
                    else -> TextTertiary
                },
            )

            // Video Info Card — uses cached info so it persists across state changes
            val hasVideoInfo = videoInfo.title.isNotEmpty()
            AnimatedVisibility(
                visible = hasVideoInfo && state !is DownloadState.Idle && state !is DownloadState.FetchError,
                enter = fadeIn() + slideInVertically { -20 },
            ) {
                VideoInfoCard(
                    title = videoInfo.title,
                    thumbnail = videoInfo.thumbnail,
                    duration = videoInfo.duration,
                    uploader = videoInfo.uploader,
                    views = videoInfo.views,
                )
            }

            // Format Grid (visible only in Ready state)
            AnimatedVisibility(
                visible = state is DownloadState.Ready,
                enter = fadeIn() + slideInVertically { -20 },
            ) {
                val ready = state as? DownloadState.Ready
                if (ready != null) {
                    FormatGrid(
                        formats = ready.formats,
                        selectedFormat = selectedFormat,
                        onSelectFormat = { viewModel.selectFormat(it) },
                    )
                }
            }

            // Download Panel
            AnimatedVisibility(
                visible = state is DownloadState.Ready || state is DownloadState.Downloading
                        || state is DownloadState.Complete || state is DownloadState.Failed,
                enter = fadeIn() + slideInVertically { -20 },
            ) {
                DownloadPanel(
                    state = state,
                    selectedFormat = selectedFormat,
                    onStartDownload = { viewModel.startDownload() },
                    onTogglePause = { viewModel.togglePause() },
                    onCancel = { viewModel.cancelDownload() },
                    onReset = { viewModel.resetToReady() },
                )
            }

            Spacer(Modifier.height(24.dp))
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun YtDropTopBar(
    state: DownloadState,
    updateStatus: String,
    isUpdating: Boolean,
    onUpdateYtDlp: () -> Unit,
) {
    Column {
        TopAppBar(
            title = {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        "▶ YTDROP",
                        style = MaterialTheme.typography.headlineLarge,
                        color = AppleBlueHi,
                    )
                    Spacer(Modifier.width(4.dp))
                    Text(
                        "PRO",
                        style = MaterialTheme.typography.titleMedium,
                        color = TextTertiary,
                    )
                }
            },
            actions = {
                // Update yt-dlp button
                IconButton(
                    onClick = onUpdateYtDlp,
                    enabled = !isUpdating,
                ) {
                    if (isUpdating) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(16.dp),
                            color = WarnOrange,
                            strokeWidth = 2.dp,
                        )
                    } else {
                        Icon(
                            Icons.Outlined.Update,
                            contentDescription = "Update yt-dlp",
                            tint = TextTertiary,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                }

                // Status badge
                val (statusText, statusColor) = when (state) {
                    is DownloadState.Idle -> "Ready" to TextTertiary
                    is DownloadState.Fetching -> "Fetching..." to WarnOrange
                    is DownloadState.Ready -> {
                        "${(state as DownloadState.Ready).formats.size} formats" to Emerald
                    }
                    is DownloadState.Downloading -> {
                        if ((state as DownloadState.Downloading).isPaused) "Paused" to WarnOrange
                        else "Downloading" to WarnOrange
                    }
                    is DownloadState.Complete -> "Complete" to Emerald
                    is DownloadState.Failed -> "Stopped" to ErrorRed
                    is DownloadState.FetchError -> "Failed" to ErrorRed
                }
                Text(
                    statusText,
                    style = MaterialTheme.typography.bodySmall,
                    color = statusColor,
                    modifier = Modifier.padding(end = 8.dp),
                )

                // FFmpeg badge
                Surface(
                    shape = RoundedCornerShape(6.dp),
                    color = EmeraldDim,
                    modifier = Modifier.padding(end = 8.dp),
                ) {
                    Text(
                        "✓ FFmpeg",
                        style = MaterialTheme.typography.labelSmall,
                        color = Emerald,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                    )
                }
            },
            colors = TopAppBarDefaults.topAppBarColors(
                containerColor = ObsidianDark,
            ),
        )
        // Accent line
        HorizontalDivider(color = AppleBlue, thickness = 2.dp)

        // Update status bar (shows while updating)
        AnimatedVisibility(visible = isUpdating) {
            Surface(
                color = AppleBlueDim,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(12.dp),
                        color = AppleBlue,
                        strokeWidth = 1.5.dp,
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        updateStatus,
                        style = MaterialTheme.typography.bodySmall,
                        color = AppleBlueHi,
                    )
                }
            }
        }
    }
}
