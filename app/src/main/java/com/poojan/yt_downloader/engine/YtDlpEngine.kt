package com.poojan.yt_downloader.engine

import android.content.ContentValues
import android.content.Context
import android.media.MediaScannerConnection
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import android.util.Log
import com.yausername.ffmpeg.FFmpeg
import com.yausername.youtubedl_android.YoutubeDL
import com.yausername.youtubedl_android.YoutubeDLRequest
import com.yausername.youtubedl_android.mapper.VideoInfo
import java.io.File

/**
 * Thin wrapper around YoutubeDL and FFmpeg instances.
 */
object YtDlpEngine {

    private const val TAG = "YtDlpEngine"

    @Volatile
    private var initialized = false

    @Volatile
    var isUpdating = false
        private set

    fun initialize(context: Context) {
        if (initialized) return
        synchronized(this) {
            if (initialized) return
            YoutubeDL.getInstance().init(context)
            FFmpeg.getInstance().init(context)
            initialized = true
        }
    }

    /**
     * Update yt-dlp to the latest version.
     * MUST be called on a background thread (Dispatchers.IO).
     */
    fun updateYtDlp(context: Context): Boolean {
        if (isUpdating) return false
        isUpdating = true
        return try {
            Log.i(TAG, "Checking for yt-dlp updates...")
            val status = YoutubeDL.getInstance().updateYoutubeDL(
                context,
                YoutubeDL.UpdateChannel._NIGHTLY
            )
            when (status) {
                YoutubeDL.UpdateStatus.DONE -> {
                    Log.i(TAG, "yt-dlp updated successfully")
                    true
                }
                YoutubeDL.UpdateStatus.ALREADY_UP_TO_DATE -> {
                    Log.i(TAG, "yt-dlp is already up-to-date")
                    false
                }
                else -> {
                    Log.w(TAG, "yt-dlp update returned: $status")
                    false
                }
            }
        } catch (e: Exception) {
            Log.e(TAG, "yt-dlp update failed", e)
            false
        } finally {
            isUpdating = false
        }
    }

    /**
     * Extract video info including all available formats.
     *
     * IMPORTANT: Do NOT add --dump-json (getInfo adds it internally).
     * Do NOT use --flat-playlist (it prevents format extraction!).
     * Do NOT use --extractor-args here (it limits format list to specific clients).
     * The Python version uses NO extractor-args for info fetching.
     */
    fun getInfo(url: String): VideoInfo {
        val request = YoutubeDLRequest(url).apply {
            addOption("--no-playlist")
            addOption("--no-warnings")
            // No --extractor-args here! Let yt-dlp use all default clients
            // to get the FULL format list (all resolutions up to 4K).
        }
        return YoutubeDL.getInstance().getInfo(request)
    }

    /**
     * Execute a download with progress callback.
     */
    fun download(
        url: String,
        formatStr: String,
        outputDir: File,
        title: String,
        isMp3: Boolean,
        isAudioOnly: Boolean,
        processId: String,
        progressCallback: (Float, Long, String) -> Unit,
    ) {
        outputDir.mkdirs()

        val request = YoutubeDLRequest(url).apply {
            addOption("-o", File(outputDir, "${title}.%(ext)s").absolutePath)
            addOption("--no-mtime")
            addOption("--no-playlist")
            // NO --extractor-args here! It forces android client = only 360p.
            // The yt-dlp NIGHTLY auto-update handles 403 bypasses instead.

            if (isMp3) {
                addOption("-f", "bestaudio/best")
                addOption("-x")
                addOption("--audio-format", "mp3")
                addOption("--audio-quality", "192K")
            } else if (isAudioOnly) {
                addOption("-f", formatStr)
            } else {
                addOption("-f", formatStr)
                addOption("--merge-output-format", "mp4")
            }
        }

        YoutubeDL.getInstance().execute(request, processId, progressCallback)
    }

    fun cancel(processId: String): Boolean {
        return YoutubeDL.getInstance().destroyProcessById(processId)
    }

    /**
     * Scan a downloaded file so it appears in the device Gallery.
     * Uses MediaScannerConnection which works on all API levels.
     */
    fun scanFileToGallery(context: Context, filePath: String) {
        val file = File(filePath)
        if (!file.exists()) {
            // Try to find files in the download directory matching the title
            val dir = getDefaultDownloadDir()
            val files = dir.listFiles()
            files?.forEach { f ->
                scanSingleFile(context, f.absolutePath)
            }
            return
        }
        scanSingleFile(context, filePath)
    }

    /**
     * Scan all files in the download directory to make them appear in Gallery.
     */
    fun scanDownloadDirToGallery(context: Context) {
        val dir = getDefaultDownloadDir()
        val files = dir.listFiles() ?: return
        val paths = files.map { it.absolutePath }.toTypedArray()
        if (paths.isNotEmpty()) {
            MediaScannerConnection.scanFile(context, paths, null) { path, uri ->
                Log.i(TAG, "Scanned to gallery: $path -> $uri")
            }
        }
    }

    private fun scanSingleFile(context: Context, path: String) {
        MediaScannerConnection.scanFile(context, arrayOf(path), null) { scannedPath, uri ->
            Log.i(TAG, "Scanned to gallery: $scannedPath -> $uri")
        }
    }

    fun getDefaultDownloadDir(): File {
        val downloads = Environment.getExternalStoragePublicDirectory(
            Environment.DIRECTORY_DOWNLOADS
        )
        return File(downloads, "YtDropPro").also { it.mkdirs() }
    }

    fun sanitizeTitle(name: String): String {
        return name.replace(Regex("[\\\\/*?:\"<>|]"), "_").take(80)
    }

    /**
     * Find the actual downloaded file by matching the sanitized title prefix.
     * Returns the most recently modified matching file, or null.
     */
    fun findDownloadedFile(sanitizedTitle: String): File? {
        val dir = getDefaultDownloadDir()
        return dir.listFiles()
            ?.filter { it.name.startsWith(sanitizedTitle) && it.isFile }
            ?.maxByOrNull { it.lastModified() }
    }
}
