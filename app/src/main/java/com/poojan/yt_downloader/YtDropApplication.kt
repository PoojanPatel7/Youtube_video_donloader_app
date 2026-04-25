package com.poojan.yt_downloader

import android.app.Application
import android.util.Log
import com.poojan.yt_downloader.engine.YtDlpEngine

/**
 * Application class — initializes YoutubeDL + FFmpeg native libraries once on cold start.
 * Referenced in AndroidManifest.xml via android:name=".YtDropApplication"
 */
class YtDropApplication : Application() {

    override fun onCreate() {
        super.onCreate()
        try {
            YtDlpEngine.initialize(this)
            Log.i(TAG, "YoutubeDL + FFmpeg initialized successfully")
        } catch (e: Exception) {
            Log.e(TAG, "Failed to initialize YoutubeDL engine", e)
        }
    }

    companion object {
        private const val TAG = "YtDropApp"
    }
}
