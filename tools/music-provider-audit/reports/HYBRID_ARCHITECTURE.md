# Tunevya — Hybrid Provider-Independent Architecture (Phase 2)

**Date:** 2026-12-10  
**Constraint:** Architecture specification only; no production Android code modified.

---

## 1. Architectural Goals

1. **Decouple UI & Domain from InnerTube:** Eliminate direct `com.music.innertube.*` imports across `app` (76 files), `playback` (5 files), and `lyrics` (2 files).
2. **Multi-Engine Playback:** Support **Media3 / ExoPlayer** (local files, direct/indie HTTP/HLS streams, Tuned Global/CDN) AND **Apple MusicKit** (`MediaPlayerController` for DRM-protected Apple Music subscriber playback) behind a unified `PlaybackController` / `AudioSessionCoordinator`.
3. **Policy-Enforced Capabilities:** Enforce per-provider legal & technical constraints for **playback, caching, downloading, artwork, and lyrics** at the domain/repository boundary so UI never triggers an unauthorized action.

---

## 2. Core Domain & Provider Abstraction

```
+-------------------------------------------------------------------+
|                        Tunevya UI / Compose                        |
|   (Search, Home, Player, Queue, Library, Playlists, Lyrics)       |
+---------------------------------+---------------------------------+
                                  |
                                  v
+-------------------------------------------------------------------+
|                  Tunevya Domain & Policy Layer                     |
|  - Unified Track / Album / Artist / Playlist / SearchResult DTOs  |
|  - ProviderCapabilityPolicy (playback, cache, download, art, lyrics)|
|  - AudioSessionCoordinator (routes queue items to active engine)  |
+--------+-----------------+-----------------+----------------------+
         |                 |                 |
         v                 v                 v
+----------------+ +---------------+ +------------------------------+
| LocalProvider  | | MusicKitProv. | | Commercial / Indie Providers |
| (MediaStore)   | | (Apple SDK)   | | (Jamendo / Tuned Global /    |
|                | |               | |  Direct Labels / Chordal)    |
+--------+-------+ +-------+-------+ +--------------+---------------+
         |                 |                        |
         v                 v                        v
+----------------+ +---------------+ +------------------------------+
| Media3 Engine  | | MusicKit      | | Media3 Engine (HLS/DASH/MP3) |
| (ExoPlayer)    | | MediaPlayer   | | + License/Token Interceptor  |
+----------------+ +---------------+ +------------------------------+
```

### Key Interfaces (Kotlin / Clean Architecture)

- **`CatalogProvider`**:
  - `val providerId: ProviderId` (`LOCAL`, `APPLE_MUSICKIT`, `APPLE_PREVIEW`, `JAMENDO`, `TUNED_GLOBAL`, `DIRECT_LABEL`)
  - `val capabilities: ProviderCapabilities`
  - `suspend fun search(query: String, filters: SearchFilter): Result<CatalogPage>`
  - `suspend fun getTrack(id: ProviderTrackId): Result<TunevyaTrack>`
  - `suspend fun getAlbum(id: ProviderAlbumId): Result<TunevyaAlbum>`
  - `suspend fun getArtist(id: ProviderArtistId): Result<TunevyaArtist>`
- **`PlaybackBackend`**:
  - `Media3PlaybackBackend`: Handles `LOCAL`, `JAMENDO`, `TUNED_GLOBAL`, `DIRECT_LABEL`, and `30s PREVIEW` URLs via `androidx.media3.exoplayer.ExoPlayer` and `MediaLibrarySessionService`.
  - `MusicKitPlaybackBackend`: Wraps Apple MusicKit `MediaPlayerController` (requires backend-signed `ES256` Developer Token JWT + end-user `MusicUserToken`).
  - `AudioSessionCoordinator`: Ensures mutual exclusion (pauses Media3 when MusicKit starts and vice versa), exposes a unified `StateFlow<PlaybackState>` to `Player.kt` / `FloatingMiniPlayer.kt` / `MusicService.kt`, and updates Android `MediaSession` metadata.

---

## 3. Provider-Specific Restrictions Matrix

| Capability | Local Music | Apple MusicKit (Android) | Apple Public Preview (iTunes Search) | Jamendo (API v3.0) | Tuned Global / Direct Indian Labels |
|---|---|---|---|---|---|
| **Playback** | Full local file via Media3 | Full DRM stream via `MediaPlayerController` (subscriber only); 30s preview otherwise | 30s AAC preview only via Media3 | Full MP3/OGG stream via Media3 (CC / commercial contract) | Full DRM HLS/DASH via Media3 + Widevine |
| **Audio Caching** | N/A (already on device) | **PROHIBITED** (DRM-managed by Apple SDK only; no ExoPlayer `SimpleCache`) | **Transient memory/HTTP cache only**; no persistent audio cache | Allowed only if permitted by commercial contract; disabled by default | **Encrypted / DRM-bound** only per label MG terms |
| **Offline Downloading** | N/A | **PROHIBITED** via third-party app storage (no raw file export) | **PROHIBITED** | Allowed only for tracks where `audiodownload_allowed == true` and license permits | **Encrypted offline** only if contract includes offline rights |
| **Artwork** | Embedded ID3 / MediaStore URI | Official Apple `artworkUrl` (must follow Apple branding & explicit-badge rules; no resale/scraping) | Official `artworkUrl` (display alongside Apple attribution) | Official Jamendo album/track image URL | Label-supplied artwork + territorial rules |
| **Lyrics** | Embedded LRC / `lrclib` / `betterlyrics` | **Apple Music Lyrics API** (requires MusicKit entitlement) or independent licensed lyrics (`lrclib` / Musixmatch) | Independent lyrics providers (`lrclib`, etc.) — no Apple full-lyrics entitlement | Independent lyrics providers (`lrclib`, etc.) | Label-cleared lyrics or **Musixmatch / LyricFind** B2B |

---

## 4. Apple MusicKit Android Integration Requirements

1. **Credentials & Account:** Active Apple Developer Program (\$99/year) + Media ID + `.p8` private key configured for MusicKit.
2. **Backend Token Service (Mandatory):** Never embed `.p8` in the APK. A lightweight backend (e.g., Supabase Edge Function or Cloud Run) signs `ES256` JWTs (`alg`, `kid`, `iss`, `iat`, `exp` ≤ 6 months).
3. **Android SDK (`AAR`):** Manual `.aar` placement in `libs/` + native `.so` ABI support (`arm64-v8a`, `armeabi-v7a`) + `TokenProvider` implementation + Apple ID OAuth flow to obtain the **Music User Token (MUT)**.
4. **UI Compliance:** Display Apple Music attribution/badges, respect explicit content flags, and handle non-subscriber fallback cleanly (30s preview or Apple Music subscription prompt).

---

## 5. InnerTube Dependency Inventory (Verified Read-Only Scan)

Current direct imports of `com.music.innertube`:
- **`app/` (76 files):**
  - *Playback & Downloads:* `MusicService.kt`, `MediaLibrarySessionCallback.kt`, `DownloadUtil.kt`, `AudioExportService.kt`, `ListenTogetherManager.kt`
  - *AI & Import:* `AiPlaylistGenerator.kt`, `AiPlaylistModifier.kt`, `AiRecommendationHelper.kt`, `SpotifyImportRepository.kt`
  - *UI Screens & Menus:* `SearchScreen.kt`, `OnlineSearchScreen.kt`, `OnlineSearchResult.kt`, `SuggestionsViewModel.kt`, `ArtistScreen.kt`, `ArtistItemsScreen.kt`, `OnlinePlaylistScreen.kt`, `LocalPlaylistScreen.kt`, `LibraryPlaylistsScreen.kt`, `RecognitionScreen.kt`, `CanvasArtworkPlayer.kt`, `YouTubeSongMenu.kt`, `YouTubeAlbumMenu.kt`, `YouTubeArtistMenu.kt`, `YouTubePlaylistMenu.kt`, `YouTubeSelectionSongMenu.kt`, and shared component/menu helpers.
- **`playback/` (5 files):** InnerTube stream/format resolution helpers coupled to `ChunkingDataSource` / playback utilities.
- **`lyrics/` (2 files):** InnerTube-backed lyrics fallback in `LyricsHelper.kt`.
- **`innertube/` module:** Core `InnerTube.kt`, `YouTube.kt`, `YouTubeClient.kt`, `PoTokenGenerator.kt`, `pages/*`, `models/*`.
