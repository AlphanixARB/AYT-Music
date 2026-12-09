# AYT Music

**AYT Music** is an ethical, lightweight Android client for YouTube Music built with Kotlin and `WebView`. It is designed to protect the listener's focus and well-being from excessive dopamine triggers and inappropriate ad visuals, while ensuring content creators still receive their rightful ad revenue—all with seamless background playback.

## Philosophy & Core Goals

- **Respecting Content Creators:** Ads are never blocked from playing, ensuring that creators continue to receive views and monetization.
- **Reducing Dopamine Overload:** Replaces album art and track thumbnails with a clean black cover to eliminate constant visual triggers and mindless browsing while keeping playback buttons accessible.
- **Visual Protection from Unwanted Ads:** Masks and blacks out video ad visuals and intrusive banners on screen so the listener is shielded from inappropriate or distracting ad content.
- **Seamless Background Playback:** Keeps music playing reliably when switching apps or locking the screen, with full notification, lock screen, and headphone media controls.

## Tech Stack

- **Language:** Kotlin
- **UI & Web:** Android Views (`WebView` / `BackgroundWebView`), `WebViewCompat`, custom JavaScript & CSS injection (`MutationObserver` + `JavascriptInterface`)
- **Background & Media:** `ForegroundService` (`mediaPlayback`), `MediaSessionCompat`, `MediaButtonReceiver`, `WakeLock`

## Download
Go to [releases](https://github.com/AlphanixARB/AYT-Music/releases/tag/v1.0)
## Getting Started

1. Clone this repository and open it in **Android Studio**.
2. Sync Gradle (`Gradle 8.7` / Android Gradle Plugin) and build the project.
3. Install and run on an Android device or emulator (Android 7.0 / API 24+).

## Disclaimer

- AYT Music is an independent open-source client wrapper around the YouTube Music web interface and is not affiliated with Google or YouTube.
