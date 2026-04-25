package com.poojan.yt_downloader.engine

import com.poojan.yt_downloader.data.FormatOption
import com.poojan.yt_downloader.data.FormatType
import com.poojan.yt_downloader.ui.theme.*
import com.yausername.youtubedl_android.mapper.VideoFormat
import com.yausername.youtubedl_android.mapper.VideoInfo

/**
 * Port of the Python extract_formats().
 *
 * APPROACH: Always show all 8 standard quality tiers (4K → 144p).
 * For each tier, try to find real format data (fps, bitrate, size) from
 * the format list. At download time, yt-dlp's smart format selection
 * picks the best available stream at that resolution automatically.
 *
 * This is bulletproof — even if the format list is incomplete,
 * the user always sees all quality options.
 */
object FormatExtractor {

    private data class QualityTier(
        val height: Int,
        val label: String,
        val badge: String,
        val color: androidx.compose.ui.graphics.Color,
    )

    /** The 8 standard tiers — same as Python QUAL dict */
    private val TIERS = listOf(
        QualityTier(2160, "4K Ultra HD",   "4K",  WarnOrange),
        QualityTier(1440, "2K QHD",        "2K",  WarnOrange),
        QualityTier(1080, "1080p Full HD", "FHD", AppleBlue),
        QualityTier(720,  "720p HD",       "HD",  CyanLight),
        QualityTier(480,  "480p SD",       "SD",  TextSecondary),
        QualityTier(360,  "360p",          "360", TextTertiary),
        QualityTier(240,  "240p",          "240", DimGrey),
        QualityTier(144,  "144p",          "144", DimGrey),
    )

    fun extract(info: VideoInfo): List<FormatOption> {
        val out = mutableListOf<FormatOption>()
        val formats: List<VideoFormat> = info.formats ?: emptyList()

        // ── Collect all video streams by height ──
        // Gather info about what's actually available to show real fps/size/bitrate
        val allVideo = formats.filter { f ->
            (f.height > 0) &&
            (f.vcodec == null || f.vcodec != "none" || f.acodec == null || f.acodec != "none")
        }

        // Map: height -> best format at that height (highest tbr)
        val bestByHeight = mutableMapOf<Int, VideoFormat>()
        for (f in allVideo) {
            val h = f.height
            val existing = bestByHeight[h]
            if (existing == null || f.tbr > existing.tbr) {
                bestByHeight[h] = f
            }
        }

        // Find the max available height to know which tiers to show
        val maxHeight = if (bestByHeight.isNotEmpty()) {
            bestByHeight.keys.max()
        } else {
            // If we can't parse formats, assume 1080p is available
            1080
        }

        // ── Build video options for each standard tier ──
        for (tier in TIERS) {
            // Only show tiers up to the max available height
            // (don't show 4K option if max is 720p)
            if (tier.height > maxHeight && bestByHeight.isNotEmpty()) continue

            // Find the best matching format for this tier
            // Look for exact match first, then closest height <= tier height
            val matchedFormat = findBestMatch(bestByHeight, tier.height)

            val fps = matchedFormat?.fps ?: 0
            val vcodec = (matchedFormat?.vcodec ?: "").take(12)
            val tbr = matchedFormat?.tbr ?: 0
            val size = if (matchedFormat != null) {
                formatBytes(
                    matchedFormat.fileSize.takeIf { it > 0 }
                        ?: matchedFormat.fileSizeApproximate.takeIf { it > 0 }
                )
            } else "—"

            // yt-dlp format string: tries multiple strategies with fallbacks
            val fmtStr = "bestvideo[height<=${tier.height}][ext=mp4]+bestaudio[ext=m4a]" +
                    "/bestvideo[height<=${tier.height}]+bestaudio" +
                    "/best[height<=${tier.height}]"

            out.add(
                FormatOption(
                    type = FormatType.VIDEO,
                    label = tier.label,
                    badge = tier.badge,
                    color = tier.color,
                    fps = if (fps > 0) "$fps fps" else "",
                    bitrate = if (tbr > 0) "$tbr kbps" else "",
                    size = size,
                    formatStr = fmtStr,
                    height = tier.height,
                    vcodec = vcodec,
                )
            )
        }

        // ── Audio formats — one per unique extension ──
        val audioOnly = formats.filter { f ->
            (f.vcodec == null || f.vcodec == "none") &&
            f.acodec != null && f.acodec != "none"
        }.sortedByDescending { it.abr }

        val seenExt = mutableSetOf<String>()
        for (f in audioOnly) {
            val ext = f.ext ?: "m4a"
            if (ext in seenExt) continue
            seenExt.add(ext)
            out.add(
                FormatOption(
                    type = FormatType.AUDIO,
                    label = "Audio · ${ext.uppercase()}",
                    badge = ext.uppercase(),
                    color = PinkAccent,
                    fps = "",
                    bitrate = if (f.abr > 0) "${f.abr} kbps" else "",
                    size = formatBytes(
                        f.fileSize.takeIf { it > 0 }
                            ?: f.fileSizeApproximate.takeIf { it > 0 }
                    ),
                    formatStr = f.formatId ?: "bestaudio",
                    height = 0,
                    isMp3 = false,
                )
            )
        }

        // ── Best audio as MP3 (FFmpeg always bundled) ──
        out.add(
            FormatOption(
                type = FormatType.AUDIO,
                label = "Audio · MP3 (Best)",
                badge = "MP3",
                color = PinkAccent,
                fps = "",
                bitrate = "Best",
                size = "~varies",
                formatStr = "bestaudio/best",
                height = 0,
                isMp3 = true,
            )
        )

        return out
    }

    /**
     * Find the best format matching a target height.
     * Tries exact match, then formats within ±25% of target.
     */
    private fun findBestMatch(
        byHeight: Map<Int, VideoFormat>,
        targetHeight: Int,
    ): VideoFormat? {
        // Exact match
        byHeight[targetHeight]?.let { return it }

        // Find closest height within ±25%
        val tolerance = targetHeight * 0.25
        return byHeight.entries
            .filter { kotlin.math.abs(it.key - targetHeight) <= tolerance }
            .minByOrNull { kotlin.math.abs(it.key - targetHeight) }
            ?.value
    }

    fun formatBytes(bytes: Long?): String {
        if (bytes == null || bytes <= 0) return "—"
        return when {
            bytes >= 1_073_741_824 -> "%.2f GB".format(bytes / 1_073_741_824.0)
            // Everything else in MB (no KB — convert small values to MB)
            else -> "%.1f MB".format(bytes / 1_048_576.0)
        }
    }

    fun formatDuration(seconds: Int): String {
        if (seconds <= 0) return "0:00"
        val h = seconds / 3600
        val m = (seconds % 3600) / 60
        val s = seconds % 60
        return if (h > 0) "$h:${"%02d".format(m)}:${"%02d".format(s)}"
        else "$m:${"%02d".format(s)}"
    }
}
