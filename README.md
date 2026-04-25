<p align="center">
  <img src="https://img.shields.io/badge/Android-3DDC84?style=for-the-badge&logo=android&logoColor=white" />
  <img src="https://img.shields.io/badge/Kotlin-7F52FF?style=for-the-badge&logo=kotlin&logoColor=white" />
  <img src="https://img.shields.io/badge/Jetpack_Compose-4285F4?style=for-the-badge&logo=jetpackcompose&logoColor=white" />
  <img src="https://img.shields.io/badge/yt--dlp-FF0000?style=for-the-badge&logo=youtube&logoColor=white" />
  <img src="https://img.shields.io/badge/FFmpeg-007808?style=for-the-badge&logo=ffmpeg&logoColor=white" />
</p>

<h1 align="center">▶ YTDROP PRO</h1>
<h3 align="center">Premium YouTube Video & Audio Downloader for Android</h3>

<p align="center">
  <em>Download any YouTube video in up to 4K Ultra HD or extract audio as MP3 — directly to your device gallery.</em>
</p>

<p align="center">
  <img src="https://img.shields.io/badge/Min_SDK-24_(Android_7.0)-green?style=flat-square" />
  <img src="https://img.shields.io/badge/Target_SDK-34_(Android_14)-blue?style=flat-square" />
  <img src="https://img.shields.io/badge/License-MIT-yellow?style=flat-square" />
  <img src="https://img.shields.io/badge/Status-Active-brightgreen?style=flat-square" />
</p>

---

## ✨ Features

| Feature | Description |
|---------|-------------|
| 🎬 **All Quality Options** | Download in **4K**, 2K, 1080p, 720p, 480p, 360p, 240p, 144p |
| 🎵 **Audio Extraction** | Extract audio as **MP3**, M4A, or other formats |
| 📊 **Real-Time Progress** | Live speed, ETA, downloaded/total size, elapsed time |
| 🎨 **Obsidian Cinematic UI** | Premium dark-mode interface with glassmorphism effects |
| 📱 **Gallery Integration** | Downloaded files appear directly in your device gallery |
| 📂 **Chrome-Style Actions** | "Open" to play instantly or "Show in Folder" after download |
| ⏸️ **Pause & Resume** | Full download control with pause, resume, and cancel |
| 🔄 **Auto-Update Engine** | yt-dlp updates to nightly builds on every launch for maximum compatibility |
| 🛡️ **No Ads, No Tracking** | 100% open source, no telemetry |

---

## 🏗️ Architecture

```
com.poojan.yt_downloader/
├── data/
│   ├── DownloadState.kt          # Sealed state machine (Idle→Fetching→Ready→Downloading→Complete/Failed)
│   └── FormatOption.kt           # Format data model (quality, badge, size, codec)
├── engine/
│   ├── YtDlpEngine.kt           # Core engine — yt-dlp + FFmpeg wrapper, gallery scanner
│   └── FormatExtractor.kt       # Extracts & groups available formats by quality tier
├── ui/
│   ├── theme/
│   │   ├── Color.kt             # Obsidian Cinematic color palette
│   │   ├── Theme.kt             # Material3 dark theme configuration
│   │   └── Type.kt              # Typography system (Inter font family)
│   ├── components/
│   │   ├── FormatCard.kt        # Quality selection card with badge, size, codec
│   │   ├── DownloadPanel.kt     # Progress bar, stats, Chrome-style Open/Show in Folder
│   │   └── VideoInfoCard.kt     # Thumbnail, title, duration, uploader display
│   └── YtDropApp.kt             # Main app scaffold with TopAppBar and update button
├── viewmodel/
│   └── DownloadViewModel.kt     # MVI state management, download orchestration
├── YtDropApplication.kt         # App-level initialization (yt-dlp + FFmpeg)
└── MainActivity.kt              # Single-activity entry point
```

---

## 📱 How It Works

```mermaid
graph LR
    A[Paste URL] --> B[Fetch Info]
    B --> C[Show Formats]
    C --> D[Select Quality]
    D --> E[Download]
    E --> F[Merge via FFmpeg]
    F --> G[Save to Gallery]
    G --> H[Open / Show in Folder]
```

1. **Paste** a YouTube URL
2. **Fetch** — retrieves video metadata and all available formats
3. **Select** — choose from 4K to 144p video or MP3/M4A audio
4. **Download** — real-time progress with speed, ETA, and transfer stats
5. **Done** — file saved to `Downloads/YtDropPro/`, scanned to gallery
6. **Open** — play instantly or browse the folder in Files

---

## 🛠️ Tech Stack

| Component | Technology |
|-----------|-----------|
| **Language** | Kotlin 2.0 |
| **UI Framework** | Jetpack Compose + Material3 |
| **Download Engine** | [yt-dlp](https://github.com/yt-dlp/yt-dlp) via [youtubedl-android](https://github.com/yausername/youtubedl-android) |
| **Media Processing** | FFmpeg (bundled — merges video+audio streams) |
| **Image Loading** | Coil (async thumbnail loading) |
| **Architecture** | MVI (Model-View-Intent) with StateFlow |
| **State Management** | Sealed class state machine |
| **File Sharing** | FileProvider + MediaScannerConnection |

---

## 🚀 Getting Started

### Prerequisites

- **Android Studio** Ladybug (2024.2.1) or newer
- **JDK 17+**
- **Android SDK** API 34

### Build & Run

```bash
# Clone the repository
git clone https://github.com/PoojanPatel7/Youtube_video_donloader_app.git

# Open in Android Studio
# File → Open → select the cloned directory

# Build debug APK
./gradlew assembleDebug

# APK location
app/build/outputs/apk/debug/app-debug.apk
```

### Install on Device

```bash
adb install app/build/outputs/apk/debug/app-debug.apk
```

> **Note:** On first launch, the app automatically downloads the latest yt-dlp binary. Ensure your device has an active internet connection.

---

## 📋 Permissions

| Permission | Purpose | API Level |
|-----------|---------|-----------|
| `INTERNET` | Download videos from YouTube | All |
| `WRITE_EXTERNAL_STORAGE` | Save files to Downloads | ≤ 28 |
| `READ_MEDIA_VIDEO` | Gallery integration | 33+ |
| `READ_MEDIA_AUDIO` | Gallery integration | 33+ |
| `POST_NOTIFICATIONS` | Download notifications | 33+ |

---

## 📦 Download Formats

### Video Formats
| Quality | Resolution | Badge | Merge Strategy |
|---------|-----------|-------|---------------|
| 4K Ultra HD | 2160p | 🟠 4K | bestvideo + bestaudio → MP4 |
| 2K QHD | 1440p | 🟠 2K | bestvideo + bestaudio → MP4 |
| Full HD | 1080p | 🔵 FHD | bestvideo + bestaudio → MP4 |
| HD | 720p | 🔵 HD | bestvideo + bestaudio → MP4 |
| SD | 480p | ⚪ SD | bestvideo + bestaudio → MP4 |
| Low | 360p | ⚪ 360 | best combined → MP4 |
| Lower | 240p | ⚪ 240 | best combined → MP4 |
| Lowest | 144p | ⚪ 144 | best combined → MP4 |

### Audio Formats
| Format | Badge | Source |
|--------|-------|--------|
| MP3 (Best) | 🟣 MP3 | bestaudio → FFmpeg transcode |
| M4A | 🟣 M4A | Direct audio stream |
| WebM/Opus | 🟣 WEBM | Direct audio stream |

---

## 🎨 Design System

The app uses the **Obsidian Cinematic** theme — a premium dark-mode palette inspired by professional video editing software:

| Token | Color | Usage |
|-------|-------|-------|
| `ObsidianBlack` | `#0D0D0F` | Background |
| `MetalSlate` | `#1A1A1E` | Cards |
| `AppleBlue` | `#0A84FF` | Primary accent |
| `Emerald` | `#30D158` | Success states |
| `WarnOrange` | `#FF9F0A` | 4K/2K badges |
| `PinkAccent` | `#FF375F` | Audio badges |
| `ErrorRed` | `#FF453A` | Error states |

---

## 🔧 Key Implementation Details

### Format Extraction Strategy
The format extractor is a 1:1 port of the Python YTDROP PRO's `extract_formats()`:
- Groups streams by **8 standard quality tiers** (4K → 144p)
- Prefers **video-only + bestaudio merge** for maximum quality (FFmpeg always bundled)
- Falls back to combined streams for lower resolutions
- Uses `snapToTier()` to normalize non-standard heights (e.g., 1088 → 1080)

### Download Engine
- **Auto-update**: yt-dlp updates to the `NIGHTLY` channel on every app launch
- **Smart format strings**: Multi-fallback format selectors ensure downloads work even when specific formats are unavailable
- **Gallery sync**: `MediaScannerConnection.scanFile()` makes downloads appear in the device gallery immediately
- **FileProvider**: Enables Chrome-style "Open" functionality via content:// URIs

### State Machine
```
Idle → Fetching → Ready → Downloading → Complete
                    ↑                      ↓
                    └──── Failed ←─────────┘
```

---

## 👤 Author

**Poojan Patel**

- GitHub: [@PoojanPatel7](https://github.com/PoojanPatel7)

---

## 📄 License

This project is licensed under the MIT License — see the [LICENSE](LICENSE) file for details.

---

## ⚠️ Disclaimer

This application is intended for **personal use only**. Users are responsible for complying with YouTube's Terms of Service and applicable copyright laws. The developers are not responsible for any misuse of this software.

---

<p align="center">
  <strong>Built with ❤️ using Kotlin & Jetpack Compose</strong>
</p>
