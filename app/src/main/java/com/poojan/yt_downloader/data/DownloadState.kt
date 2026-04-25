package com.poojan.yt_downloader.data

/**
 * Sealed hierarchy representing the complete download workflow state machine.
 *
 * State flow:  Idle → Fetching → Ready → Downloading → Complete/Failed
 *                                   ↑______________________________|  (retry)
 */
sealed class DownloadState {
    /** App just opened or cleared */
    data object Idle : DownloadState()

    /** Fetching video info from YouTube */
    data object Fetching : DownloadState()

    /** Video info loaded, user picks a format */
    data class Ready(
        val title: String,
        val thumbnail: String,
        val duration: String,
        val uploader: String,
        val views: Long,
        val formats: List<FormatOption>,
    ) : DownloadState()

    /** Actively downloading a file */
    data class Downloading(
        val progress: Float,       // 0.0 .. 1.0
        val downloaded: String,    // "45.3 MB"
        val total: String,         // "150.3 MB"
        val speed: String,         // "3.2 MiB/s"
        val eta: String,           // "0:42"
        val elapsed: String,       // "1:15"
        val isPaused: Boolean,
    ) : DownloadState()

    /** Download completed successfully */
    data class Complete(
        val elapsed: String,
        val filePath: String,
    ) : DownloadState()

    /** Download failed or was cancelled */
    data class Failed(
        val message: String,
        val isCancelled: Boolean,
    ) : DownloadState()

    /** Fetch error (couldn't load video info) */
    data class FetchError(
        val message: String,
    ) : DownloadState()
}
