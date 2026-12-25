# Tunevya — First Architecture (Phase 1: ₹0 Free & Legal Launch)

**Goal:** Remove `innertube` coupling (83 dependent files) and run Tunevya with **100% legal, ₹0 API cost** using a **policy-enforced, provider-independent** `:core-catalog` abstraction.

---

## 1. Architecture Diagram

```text
+-------------------------------------------------------------------+
|                   Tunevya Compose UI & ViewModels                 |
|        (Home, Search, Player, Queue, Library, Lyrics)             |
+---------------------------------+---------------------------------+
                                  |
                                  v
+-------------------------------------------------------------------+
|                 Domain & Policy Layer (:core-catalog)             |
|  - TunevyaTrack / TunevyaAlbum / TunevyaArtist / TunevyaPlaylist  |
|  - CatalogProvider interface                                      |
|  - ProviderCapabilityPolicy (canPlayBg, canCache, canDownload)    |
|  - AudioSessionCoordinator (ensures 1 active player at a time)    |
+--------+------------------+-------------------+-------------------+
         |                  |                   |
         v                  v                   v
+----------------+ +------------------+ +---------------------------+
| LocalProvider  | | Indie / CC       | | YouTubeOfficialProvider   |
| (MediaStore)   | | (Jamendo /       | | (Data API v3 + IFrame     |
|                | |  Archive.org /   | |  WebView Player)          |
|                | |  SoundCloud)     | | + ApplePreview (30s)      |
+--------+-------+ +--------+---------+ +-------------+-------------+
         |                  |                         |
         v                  v                         v
+------------------------------------+  +---------------------------+
|      Media3PlaybackBackend         |  | ForegroundWebViewBackend  |
|  (ExoPlayer, BG Play, EQ, Offline  |  | (NO BG Play, NO Cache,    |
|   only for Local / permitted CC)   |  |  NO Download, Auto-Pause) |
+------------------------------------+  +---------------------------+
```

---

## 2. Core Interfaces (Target Design)

- **`CatalogProvider`**
  - `val providerId: ProviderId` (`LOCAL`, `YOUTUBE_IFRAME`, `JAMENDO`, `ARCHIVE_ORG`, `SOUNDCLOUD`, `APPLE_PREVIEW`)
  - `val capabilities: ProviderCapabilities`
  - `suspend fun search(query: String, filters: SearchFilter): Result<CatalogPage>`
  - `suspend fun getTrack(id: ProviderTrackId): Result<TunevyaTrack>`
  - `suspend fun getAlbum(id: ProviderAlbumId): Result<TunevyaAlbum>`
  - `suspend fun getArtist(id: ProviderArtistId): Result<TunevyaArtist>`
- **`PlaybackBackend`**
  - `Media3PlaybackBackend` — ExoPlayer / `MediaLibrarySessionService` for Local, Indie/CC, and transient 30s previews.
  - `ForegroundWebViewBackend` — Official YouTube IFrame Player wrapper (auto-pauses on `onPause`/`onStop`).
- **`AudioSessionCoordinator`**
  - Handles audio focus and mutual exclusion (pauses Media3 when YouTube WebView starts, and vice versa).
  - Exposes a single `StateFlow<PlaybackState>` to UI (`Player.kt`, `FloatingMiniPlayer.kt`).

---

## 3. Enforced Policy Matrix (`ProviderCapabilityPolicy`)

| Provider | Background Play | Audio Cache | Offline Download | Equalizer | Notes |
|---|---|---|---|---|---|
| `LOCAL` | YES | Local file | Local file | YES | Full device playback |
| `JAMENDO` | YES | Per contract | Only if `audiodownload_allowed` & license permits | YES | Non-commercial free tier (≤35k req/mo) |
| `ARCHIVE_ORG` | YES | Transient | Per-item CC/PD license check | YES | Respect rate limits |
| `SOUNDCLOUD` | Creator-permitted only | NO | NO | YES | Official OAuth 2.1 + PKCE only |
| `YOUTUBE_IFRAME` | **NO** | **NO** | **NO** | **NO** | Visible player; auto-pause on minimize/screen-off |
| `APPLE_PREVIEW` | **NO** | **NO** | **NO** | **NO** | Transient 30s AAC preview only |

---

## 4. InnerTube Migration Scope (Verified Scan)

Direct `com.music.innertube` imports outside `:innertube`:
- `app/`: **76 files** (UI screens, menus, ViewModels, `MusicService`, `DownloadUtil`, `AudioExportService`, AI playlist helpers, `SpotifyImportRepository`, `ListenTogetherManager`)
- `playback/`: **5 files**
- `lyrics/`: **2 files** (`LyricsHelper.kt`)
