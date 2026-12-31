<div align="center">

  <img src="docs/tunevya-brand/assets/tunevya_logo_horizontal_dark.svg" alt="Tunevya Logo" width="320" />

  <h1>Tunevya</h1>

  <p><b>Every beat finds you.</b></p>

  <p>
    A fast, modern, ad-free Android music player crafted with the <b>Emerald Rhythm</b> design system,
    real-time synchronized lyrics, smart caching, Firebase account sync, and a compact <b>20.53 MB</b> <code>arm64-v8a</code> build.
  </p>

  [![Release](https://img.shields.io/badge/Release-v1.6.3-49E5B4?style=for-the-badge)](https://github.com/rajeshh-builds/Tunevya/releases/tag/v1.6.3)
  [![APK Size](https://img.shields.io/badge/APK%20Size-20.53%20MB-123D35?style=for-the-badge)](https://github.com/rajeshh-builds/Tunevya/releases/download/v1.6.3/Tunevya-v1.6.3-arm64.apk)
  [![Platform](https://img.shields.io/badge/Android-8.0%2B%20(API%2026–35)-3DDC84?style=for-the-badge&logo=android&logoColor=white)](https://android.com)
  [![Kotlin](https://img.shields.io/badge/Kotlin-2.3.10-A89CFF?style=for-the-badge&logo=kotlin&logoColor=white)](https://kotlinlang.org)
  [![License: GPL-3.0](https://img.shields.io/badge/License-GPL--3.0-blue.svg?style=for-the-badge)](LICENSE)

  <br/>

  <a href="https://github.com/rajeshh-builds/Tunevya/releases/download/v1.6.3/Tunevya-v1.6.3-arm64.apk"><b>Download Latest APK (v1.6.3 • 20.53 MB)</b></a>
  &nbsp;•&nbsp;
  <a href="https://github.com/rajeshh-builds/Tunevya/releases/tag/v1.6.3">Release Notes</a>
  &nbsp;•&nbsp;
  <a href="docs/tunevya-brand/BRAND_GUIDELINES.md">Brand Guidelines</a>

</div>

---

## Download & Upgrade Notes

| Field | Value |
| :--- | :--- |
| **Latest Version** | `v1.6.3` (`versionCode = 174`) |
| **File** | [`Tunevya-v1.6.3-arm64.apk`](https://github.com/rajeshh-builds/Tunevya/releases/download/v1.6.3/Tunevya-v1.6.3-arm64.apk) |
| **Size** | `20.53 MB` (`21,529,190` bytes) |
| **Supported Devices** | Android `8.0+` (`minSdk = 26`, `targetSdk = 35`), `arm64-v8a` |
| **SHA-256** | `6438AE53504EC24C97271305C2C95CA535BCA77EB53F35870811A77D9C4FCE18` |

> **Upgrade Note for `v1.6.0 (171)` Users:** Older `v1.6.0` builds lacked `android.permission.REQUEST_INSTALL_PACKAGES` in the merged manifest, which causes a `SecurityException` when tapping **Install** inside the `v1.6.0` updater on Android 16/17 devices. Download and install **`Tunevya-v1.6.3-arm64.apk`** manually **once** (same signing key — updates in-place without losing data or login). From `v1.6.2+` onward, 1-tap in-app updates work cleanly with automatic browser fallback.

---

## Brand Identity — Emerald Rhythm

Tunevya uses a unified design token system defined in `app/src/main/kotlin/com/music/echo/ui/theme/TunevyaDesignSystem.kt` and documented in [`docs/tunevya-brand/BRAND_GUIDELINES.md`](docs/tunevya-brand/BRAND_GUIDELINES.md).

| Token | Hex | Role |
| :--- | :--- | :--- |
| **Midnight Black** | `#0A0E12` | Primary dark canvas |
| **Emerald Mint** | `#49E5B4` | Primary accent, active controls & scrubber |
| **Deep Evergreen** | `#123D35` | Tinted surfaces & subtle containers |
| **Soft Ivory** | `#F2F5F3` | Primary light text |
| **Muted Slate** | `#88949B` | Secondary text & metadata |
| **Ambient Violet** | `#A89CFF` | Secondary gradient & loader highlight |

---

## Key Features (`v1.6.3`)

- **Redesigned Emerald Rhythm Player:** Minimalist top bar (`Collapse` / `NOW PLAYING` / `More`), spring-scaled rounded hero artwork with soft shadow, spacious metadata row with ghost Heart burst and translucent Download circle, slim Emerald Mint gradient scrubber with glowing thumb (`tnum` timestamps), balanced 5-button transport row (`Shuffle`, `Previous`, `70dp` circular Play/Pause, `Next`, `Repeat`), and clean bottom utility bar (`Audio Output`, `Sleep Timer`, `Lyrics` pill, `Queue`).
- **App-Wide Branded Loader:** Rotating emerald-to-violet gradient arc + pulsing Tunevya logo (`TunevyaLoadingIndicator` & `TunevyaPullToRefreshIndicator`) across 69 loading and pull-to-refresh surfaces, while keeping determinate progress rings for battery, export, and playlist download percentages.
- **Fast Concurrent Synced Lyrics:** Races enabled lyrics providers (`LrcLib`, `BetterLyrics`, `SimpMusic`, `Kugou`, `YouTubeSubtitle`, `YouTubeMusic`, `YouLyPlus`, `Paxsenix`, `Unison`) concurrently with per-provider timeouts, fade-masked scrollable inline lyrics, Retry fallback, and R8 keep rules.
- **Compact & Fast (`20.53 MB`):** Shrunk from `85.42 MB` (`-76%`) via R8 minification, resource shrinking, legacy JNI packaging, WebP mipmap optimization, and consolidated font families. Draw-phase-only `graphicsLayer` animations eliminate unnecessary per-frame recompositions.
- **Hardened In-App Auto-Updater:** Checks `rajeshh-builds/Tunevya` GitHub Releases with ABI-aware APK selection, `REQUEST_INSTALL_PACKAGES` verification, `runCatching` guards around `FileProvider` and installer intents, snackbar permission guidance, **Download directly in browser** quick action, and WorkManager download verification.
- **5-Tab Glass Navigation & Profile:** `Home`, `Recognition (Mic)`, `Library`, `Stats`, and `History` with translucent glass styling, Firebase Auth / Google Sign-In, Firestore REST cloud sync, and smart habit notification toggles.
- **Additional Audio Tools:** Equalizer & audio settings, Sleep Timer, Audio Output device sheet, Listen Together (`unison`), and Ringtone Trimmer / Audio Export.

---

## Architecture & Modules

```text
Tunevya/
├── app/                   # Jetpack Compose UI, Tunevya design system, ViewModels, Hilt DI, updater
├── core/                  # Shared models, Room database, preferences, utilities
├── playback/              # AndroidX Media3 (1.7.1) ExoPlayer service & caching pipeline
├── innertube/             # YouTube Music / InnerTube client & parsers
├── lyrics/                # Unified lyrics resolver racing multiple providers concurrently
├── betterlyrics/          # BetterLyrics provider module
├── lrclib/                # LrcLib provider module
├── kugou/                 # KuGou provider module
├── simpmusic/             # SimpMusic provider module
├── paxsenixlyrics/        # Paxsenix provider module
├── youlyplus/             # YouLyPlus provider module
├── artistvideo/           # Artist video support
├── canvas/                # Canvas artwork integration
├── applecanvas/           # Apple canvas artwork provider
├── echomusiccanvas/       # Canvas provider integration
├── unison/                # Listen Together synchronized playback engine
├── shazamkit/             # Music recognition module
├── docs/                  # Brand guidelines & architecture documentation
└── tools/                 # Isolated music provider feasibility audit scripts
```

---

## Tech Stack

- **Language:** Kotlin `2.3.10`
- **UI:** Jetpack Compose `1.10.2` & Material 3 (Expressive APIs)
- **Media:** AndroidX Media3 `1.7.1` (ExoPlayer)
- **DI & Persistence:** Hilt, Room, DataStore Preferences, WorkManager
- **Cloud Auth & Sync:** Firebase Authentication (Google Sign-In + Email) & Cloud Firestore REST API v1
- **Build:** Gradle `9.5+` wrapper, R8 minification & resource shrinking

---

## Building from Source

### Prerequisites
1. **JDK 21** (OpenJDK 21 or JetBrains Runtime)
2. **Android SDK** (API Level `35`, Build Tools `35.0.0+`)
3. **Local gitignored config files** (not committed to the repo):
   - `app/google-services.json` (for Firebase Auth / Google Sign-In)
   - `innertube/src/main/kotlin/com/music/innertube/YouTubeApiKey.kt` (API key provider)

### Clone & Build

```bash
git clone https://github.com/rajeshh-builds/Tunevya.git
cd Tunevya

# Windows (compact R8 local-signed arm64 build)
gradlew.bat :app:assembleArm64FossLocalRelease

# Linux / macOS
./gradlew :app:assembleArm64FossLocalRelease
```

Output APK:
`app/build/outputs/apk/arm64Foss/localRelease/app-arm64-foss-localRelease.apk`

> **Low-RAM Windows Tip:** Use `--no-daemon --max-workers=2 "-Dorg.gradle.jvmargs=-Xmx2560m -XX:MaxMetaspaceSize=768m -XX:+UseG1GC -Dfile.encoding=UTF-8" "-Dkotlin.compiler.execution.strategy=in-process"`.

---

## Upstream Credits & Open-Source Attribution

**Tunevya** is a rebranded and performance-engineered music player edition maintained by **[Rajesh (`rajeshh-builds`)](https://github.com/rajeshh-builds)**.

This project preserves full compliance with the **GNU General Public License v3.0 (GPL-3.0)** and builds upon the foundational open-source work of:

| Project / Contributor | Contribution / Reference |
| :--- | :--- |
| **[Echo Music](https://github.com/EchoMusicApp/Echo-Music)** by **Aditya Yadav** | Foundational open-source Android music player |
| **[Metrolist](https://github.com/MetrolistGroup/Metrolist)** | Core architecture and InnerTube integration reference |
| **[Vivi Music](https://github.com/vivizzz007/vivi-music)** | Client implementation concepts |
| **[Better Lyrics](https://better-lyrics.boidu.dev/)** | Synchronized lyrics engine and formatting |
| **[SimpMusic](https://github.com/maxrave-dev/SimpMusic)** | Synchronized lyric parsing references |
| **[ArchiveTune](https://github.com/koiverse/ArchiveTune)** | Material You expressive UI patterns |
| **[BravePipe](https://github.com/bravepipeproject/BravePipe)** | Media decryption and stream resolution |

---

## Legal Disclaimer

- **Free & Non-Commercial:** Tunevya is an open-source project maintained for educational, personal, and research purposes with no ads or paid tiers.
- **No Media Hosting:** Tunevya does not host, store, or distribute copyrighted media files; it acts as a client for publicly accessible streaming endpoints.
- **Support Artists:** Please support artists through official music stores and streaming services such as [YouTube Premium](https://www.youtube.com/premium), [Apple Music](https://music.apple.com/), and [Spotify](https://spotify.com).

---

<div align="center">
  <p><b>Tunevya — Every beat finds you.</b></p>
  <p>Maintained by <a href="https://github.com/rajeshh-builds">Rajesh</a> • Licensed under <a href="LICENSE">GNU General Public License v3.0</a></p>
</div>
