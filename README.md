# JDM

JDM is an Android media downloader, browser, file manager and player in one app.

## Features

- **Link analysis** — paste a video or media page link to see the title, thumbnail, duration and available qualities (video with audio, video + audio merge, audio only).
- **Built-in browser** — address bar with search, bookmarks, history, JavaScript, desktop site and ad-block toggles, plus automatic direct media link detection.
- **Downloads** — foreground service with progress notifications, pause/resume, cancel, retry, resume all, configurable parallel downloads, retries, Wi-Fi-only mode and speed limit.
- **Video + audio merge** — downloads video-only and audio-only streams separately and combines them into MP4 on-device with `MediaMuxer`.
- **Files** — browse downloads by category (videos, audio, images, documents, archives, other), open, share or delete files.
- **Player** — built-in playback for downloaded video and audio with optional opening in other apps.
- **Settings** — system/dark/light theme, download controls, browser options, storage info and data cleanup.
- **Share target** — share a link from another app to JDM and it starts analysing it right away.

## Tech stack

- Kotlin, Jetpack Compose with Material 3
- Chaquopy Python runtime with `yt-dlp` for link extraction
- OkHttp for resumable downloads
- AndroidX Media3 ExoPlayer for playback
- Coil for image loading
- Plain `SQLiteOpenHelper` for downloads, bookmarks and history
- Single activity, state-based navigation

## Project layout

```
app/src/main/java/com/git2320/JDM/
  MainActivity.kt          Entry point, share/view intents
  JdmApp.kt                Application setup
  data/                    Models, database, preferences, repositories
  download/                Download engine, foreground service, MP4 merger
  extractor/               yt-dlp bridge and direct-link fallback
  ui/                      Root navigation and theme
  ui/screens/              Home, Browser, Downloads, Files, Player, Settings
  util/                    Formatting, file helpers, media types
app/src/main/python/
  jdm_extractor.py         Python extraction module
```

## Building

The app is built with GitHub Actions. Every push and pull request runs the **Build JDM** workflow, which compiles the debug APK and uploads it as the `JDM-debug-apk` artifact. Pushing a tag like `v1.0.0` also builds a release APK and attaches it to a GitHub release.

To build locally on a machine with JDK 17 and Python 3:

```bash
./gradlew :app:assembleDebug
```

## Notes

- Minimum Android version: 8.0 (API 28). Native libraries target `arm64-v8a`.
- Files are stored in the app-specific Downloads folder; no storage permission is required.
- Some sites change frequently or require sign-in; extraction may fail for those links. Only download content you have the right to save.
