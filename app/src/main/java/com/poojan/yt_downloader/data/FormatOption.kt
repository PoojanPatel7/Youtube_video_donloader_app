package com.poojan.yt_downloader.data

import androidx.compose.ui.graphics.Color

/**
 * Represents a single downloadable format option.
 * Direct port of the Python dict structure from extract_formats().
 */
data class FormatOption(
    val type: FormatType,
    val label: String,       // e.g. "1080p Full HD"
    val badge: String,       // e.g. "FHD"
    val color: Color,        // Badge color
    val fps: String,         // e.g. "30 fps"
    val bitrate: String,     // e.g. "4500 kbps"
    val size: String,        // e.g. "150.3 MB"
    val formatStr: String,   // yt-dlp format selector string
    val height: Int,         // Resolution height (0 for audio)
    val vcodec: String = "",
    val isMp3: Boolean = false,
)

enum class FormatType {
    VIDEO,
    AUDIO,
}
