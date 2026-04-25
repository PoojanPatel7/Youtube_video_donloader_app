package com.poojan.yt_downloader.viewmodel

import android.app.Application
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.poojan.yt_downloader.data.DownloadState
import com.poojan.yt_downloader.data.FormatOption
import com.poojan.yt_downloader.data.FormatType
import com.poojan.yt_downloader.engine.FormatExtractor
import com.poojan.yt_downloader.engine.YtDlpEngine
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.UUID
import java.util.concurrent.atomic.AtomicBoolean

/**
 * Cached video info that persists across state transitions
 * (so the VideoInfoCard stays visible during downloading/complete/failed).
 */
data class CachedVideoInfo(
    val title: String = "",
    val thumbnail: String = "",
    val duration: String = "",
    val uploader: String = "",
    val views: Long = 0L,
)

class DownloadViewModel(application: Application) : AndroidViewModel(application) {

    private val _state = MutableStateFlow<DownloadState>(DownloadState.Idle)
    val state: StateFlow<DownloadState> = _state.asStateFlow()

    private val _selectedFormat = MutableStateFlow<FormatOption?>(null)
    val selectedFormat: StateFlow<FormatOption?> = _selectedFormat.asStateFlow()

    private val _url = MutableStateFlow("")
    val url: StateFlow<String> = _url.asStateFlow()

    private val _videoInfo = MutableStateFlow(CachedVideoInfo())
    val videoInfo: StateFlow<CachedVideoInfo> = _videoInfo.asStateFlow()

    private val _updateStatus = MutableStateFlow("Initializing...")
    val updateStatus: StateFlow<String> = _updateStatus.asStateFlow()

    private val _isUpdatingYtDlp = MutableStateFlow(false)
    val isUpdatingYtDlp: StateFlow<Boolean> = _isUpdatingYtDlp.asStateFlow()

    private var currentProcessId: String = ""
    private val pauseFlag = AtomicBoolean(false)
    private val cancelFlag = AtomicBoolean(false)
    private var downloadJob: Job? = null
    private var elapsedJob: Job? = null
    private var downloadStartTime: Long = 0L

    init {
        autoUpdateYtDlp()
    }

    // ─── YT-DLP UPDATE ───────────────────────────────────────────────────

    private fun autoUpdateYtDlp() {
        _isUpdatingYtDlp.value = true
        _updateStatus.value = "Updating yt-dlp..."

        viewModelScope.launch {
            try {
                val updated = withContext(Dispatchers.IO) {
                    YtDlpEngine.updateYtDlp(getApplication())
                }
                _updateStatus.value = if (updated) "✓ yt-dlp updated" else "✓ yt-dlp ready"
            } catch (e: Exception) {
                Log.e(TAG, "Auto-update failed", e)
                _updateStatus.value = "Update failed — using bundled version"
            } finally {
                _isUpdatingYtDlp.value = false
            }
        }
    }

    fun manualUpdateYtDlp() {
        if (_isUpdatingYtDlp.value) return
        autoUpdateYtDlp()
    }

    // ─── URL / STATE ──────────────────────────────────────────────────────

    fun updateUrl(newUrl: String) { _url.value = newUrl }

    fun clearAll() {
        _state.value = DownloadState.Idle
        _selectedFormat.value = null
        _url.value = ""
        _videoInfo.value = CachedVideoInfo()
    }

    fun selectFormat(format: FormatOption?) { _selectedFormat.value = format }

    // ─── FETCH ────────────────────────────────────────────────────────────

    fun fetchInfo() {
        val urlStr = _url.value.trim()
        if (urlStr.isBlank()) return
        if ("youtube.com" !in urlStr && "youtu.be" !in urlStr && "youtube" !in urlStr) {
            _state.value = DownloadState.FetchError("Please enter a valid YouTube URL")
            return
        }

        _state.value = DownloadState.Fetching
        _selectedFormat.value = null

        viewModelScope.launch {
            try {
                val info = withContext(Dispatchers.IO) { YtDlpEngine.getInfo(urlStr) }

                val title = info.title ?: "Unknown"
                val thumbnail = info.thumbnail ?: ""
                val duration = FormatExtractor.formatDuration(info.duration)
                val uploader = info.uploader ?: ""
                val viewsStr = info.viewCount
                val views = try { viewsStr?.toLongOrNull() ?: 0L } catch (_: Exception) { 0L }

                _videoInfo.value = CachedVideoInfo(
                    title = title, thumbnail = thumbnail,
                    duration = duration, uploader = uploader, views = views,
                )

                val formats = withContext(Dispatchers.IO) { FormatExtractor.extract(info) }

                _state.value = DownloadState.Ready(
                    title = title, thumbnail = thumbnail, duration = duration,
                    uploader = uploader, views = views, formats = formats,
                )
            } catch (e: Exception) {
                Log.e(TAG, "Fetch failed", e)
                _state.value = DownloadState.FetchError(friendlyError(e.message ?: "Unknown error"))
            }
        }
    }

    // ─── DOWNLOAD ─────────────────────────────────────────────────────────

    fun startDownload() {
        val format = _selectedFormat.value ?: return
        val currentState = _state.value
        if (currentState !is DownloadState.Ready &&
            currentState !is DownloadState.Complete &&
            currentState !is DownloadState.Failed) return

        pauseFlag.set(false)
        cancelFlag.set(false)
        currentProcessId = "ytdrop_${UUID.randomUUID().toString().take(8)}"
        downloadStartTime = System.currentTimeMillis()

        _state.value = DownloadState.Downloading(
            progress = 0f, downloaded = "—", total = "—",
            speed = "—", eta = "", elapsed = "0:00", isPaused = false,
        )

        elapsedJob?.cancel()
        elapsedJob = viewModelScope.launch {
            while (isActive) {
                delay(1000)
                val current = _state.value
                if (current is DownloadState.Downloading) {
                    val elapsedSec = ((System.currentTimeMillis() - downloadStartTime) / 1000).toInt()
                    _state.value = current.copy(elapsed = formatElapsed(elapsedSec))
                } else break
            }
        }

        downloadJob = viewModelScope.launch {
            var actualFilePath = YtDlpEngine.getDefaultDownloadDir().absolutePath
            try {
                withContext(Dispatchers.IO) {
                    val outputDir = YtDlpEngine.getDefaultDownloadDir()
                    val title = YtDlpEngine.sanitizeTitle(_videoInfo.value.title)

                    YtDlpEngine.download(
                        url = _url.value.trim(),
                        formatStr = format.formatStr,
                        outputDir = outputDir,
                        title = title,
                        isMp3 = format.isMp3,
                        isAudioOnly = format.type == FormatType.AUDIO,
                        processId = currentProcessId,
                        progressCallback = { progress: Float, etaSec: Long, line: String ->
                            while (pauseFlag.get() && !cancelFlag.get()) {
                                Thread.sleep(500)
                            }
                            if (cancelFlag.get()) return@download

                            val pct = progress.coerceIn(0f, 100f)
                            val current = _state.value
                            if (current is DownloadState.Downloading) {
                                val speed = parseSpeed(line)
                                val downloaded = parseDownloaded(line)
                                val total = parseTotal(line)

                                _state.value = current.copy(
                                    progress = pct / 100f,
                                    speed = when {
                                        pct >= 99.5f -> "Merging..."
                                        speed.isNotEmpty() -> speed
                                        else -> current.speed
                                    },
                                    eta = if (etaSec > 0) formatElapsed(etaSec.toInt()) else current.eta,
                                    downloaded = if (downloaded.isNotEmpty()) downloaded else current.downloaded,
                                    total = if (total.isNotEmpty()) total else current.total,
                                )
                            }
                        }
                    )

                    // ✅ Scan the downloaded file into Gallery
                    YtDlpEngine.scanDownloadDirToGallery(getApplication())

                    // Find the actual downloaded file for "Open" button
                    actualFilePath = YtDlpEngine.findDownloadedFile(title)?.absolutePath
                        ?: YtDlpEngine.getDefaultDownloadDir().absolutePath
                }

                elapsedJob?.cancel()
                val elapsedSec = ((System.currentTimeMillis() - downloadStartTime) / 1000).toInt()
                _state.value = DownloadState.Complete(
                    elapsed = formatElapsed(elapsedSec),
                    filePath = actualFilePath,
                )
            } catch (e: Exception) {
                elapsedJob?.cancel()
                Log.e(TAG, "Download failed", e)
                val msg = e.message ?: "Unknown error"
                val isCancelled = cancelFlag.get() ||
                        "cancelled" in msg.lowercase() ||
                        "destroyed" in msg.lowercase()
                _state.value = DownloadState.Failed(
                    message = if (isCancelled) "Download was cancelled" else friendlyError(msg),
                    isCancelled = isCancelled,
                )
            }
        }
    }

    fun togglePause() {
        val isPaused = !pauseFlag.get()
        pauseFlag.set(isPaused)
        val current = _state.value
        if (current is DownloadState.Downloading) {
            _state.value = current.copy(
                isPaused = isPaused,
                speed = if (isPaused) "Paused" else "Resuming...",
            )
        }
    }

    fun cancelDownload() {
        cancelFlag.set(true)
        pauseFlag.set(false)
        try { YtDlpEngine.cancel(currentProcessId) } catch (_: Exception) {}
    }

    fun resetToReady() {
        val current = _state.value
        if (current is DownloadState.Complete || current is DownloadState.Failed) {
            fetchInfo()
        }
    }

    // ─── PARSERS ──────────────────────────────────────────────────────────

    private fun parseSpeed(line: String): String {
        val regex = Regex("""(\d+\.?\d*)\s*(KiB|MiB|GiB)/s""")
        val match = regex.find(line) ?: return ""
        return "${match.groupValues[1]} ${match.groupValues[2]}/s"
    }

    private fun parseDownloaded(line: String): String {
        val regex = Regex("""(\d+\.?\d*)(KiB|MiB|GiB)\s+at""")
        val match = regex.find(line) ?: return ""
        return "${match.groupValues[1]} ${match.groupValues[2]}"
    }

    private fun parseTotal(line: String): String {
        val regex = Regex("""of\s+~?(\d+\.?\d*)(KiB|MiB|GiB)""")
        val match = regex.find(line) ?: return ""
        return "${match.groupValues[1]} ${match.groupValues[2]}"
    }

    private fun formatElapsed(totalSeconds: Int): String {
        val h = totalSeconds / 3600
        val m = (totalSeconds % 3600) / 60
        val s = totalSeconds % 60
        return if (h > 0) "$h:${"%02d".format(m)}:${"%02d".format(s)}"
        else "$m:${"%02d".format(s)}"
    }

    private fun friendlyError(raw: String): String {
        val r = raw.lowercase()
        return when {
            "sign in" in r || "age" in r -> "Age-restricted content — try updating yt-dlp"
            "private" in r -> "This video is private"
            "unavailable" in r || "removed" in r -> "Video is unavailable or has been removed"
            "requested format" in r -> "Selected format unavailable — try a different quality"
            "403" in r || "forbidden" in r -> "Request blocked — tap ↻ update button then retry"
            "ssl" in r || "certificate" in r -> "SSL error — try updating yt-dlp"
            "unable to extract" in r -> "Extraction failed — try updating yt-dlp"
            "no video formats" in r -> "No formats found — try a different URL"
            else -> "Error: ${raw.take(180)}"
        }
    }

    companion object { private const val TAG = "DownloadVM" }
}
