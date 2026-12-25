# Tunevya — Staged Implementation & InnerTube Migration Roadmap

**Date:** 2026-12-10  
**Scope:** Staged transition from `innertube` coupling (83 dependent files across `app`, `playback`, `lyrics`) to a policy-enforced, provider-independent Tunevya architecture.

---

## Stage 0 — Credential & Legal Readiness (Pre-Code)
- **Actions:**
  1. Decide commercial model: **Option A** (BYO-Subscription via Apple MusicKit + Local) vs. **Option B** (Indie Tier via Jamendo/Chordal + Local) vs. **Option C** (Standalone Commercial DSP via Tuned Global or Direct Indian Labels).
  2. If Option A: Enroll in Apple Developer Program (\$99/yr), create MusicKit `.p8` key, and deploy backend `ES256` JWT signing endpoint.
  3. If Option B: Obtain `JAMENDO_CLIENT_ID` (and commercial contract if monetized) and re-run `tools/music-provider-audit/run_audit.bat` to benchmark Jamendo on the 120-song dataset.
  4. If Option C: Initiate Tuned Global enterprise demo and/or Indian label (T-Series, Aditya Music, Saregama, Sony Music India, Lahari, Think Music) + IPRS discussions.

---

## Stage 1 — Domain Abstraction & Policy Guardrails (2–3 Weeks)
- **Goal:** Introduce provider-independent domain models without breaking existing builds.
- **Deliverables:**
  1. New `:core-catalog` module defining `TunevyaTrack`, `TunevyaAlbum`, `TunevyaArtist`, `TunevyaPlaylist`, `ProviderId`, `CatalogProvider`, and `ProviderCapabilityPolicy`.
  2. Enforce `ProviderCapabilityPolicy` (disable caching/downloading/exporting for `APPLE_MUSICKIT` and `APPLE_PREVIEW`).
  3. Implement `LocalMediaStoreProvider` (on-device audio) as the first zero-dependency `CatalogProvider`.

---

## Stage 2 — Playback Engine Decoupling (`playback/` — 5 Files) (2 Weeks)
- **Goal:** Separate playback transport from `com.music.innertube`.
- **Target Files:**
  - `playback/` (5 InnerTube-coupled files)
  - `app/.../playback/MusicService.kt`, `MediaLibrarySessionCallback.kt`, `DownloadUtil.kt`, `AudioExportService.kt`
- **Deliverables:**
  1. Introduce `PlaybackBackend` interface + `Media3PlaybackBackend`.
  2. Gate `DownloadUtil.kt` and `AudioExportService.kt` strictly behind `ProviderCapabilityPolicy.canDownload` / `canCache` (hard-disabled for streaming providers without explicit offline rights).
  3. Implement `AudioSessionCoordinator` to manage Media3 vs. external SDK playback focus.

---

## Stage 3 — Apple MusicKit & Official Preview Integration (2–3 Weeks)
- **Goal:** Enable authorized mainstream playback (Telugu, Hindi, Tamil, Malayalam, Kannada, English).
- **Deliverables:**
  1. Backend JWT (`ES256`) token issuer + Android `TokenProvider`.
  2. Integrate MusicKit Android `.aar` (`MediaPlayerController`) wrapped in `MusicKitPlaybackBackend`.
  3. Implement `AppleMusicCatalogProvider` (for authenticated subscribers) and `ApplePublicPreviewProvider` (30s AAC preview fallback for non-subscribers).
  4. Add required Apple Music branding, explicit badges, and subscriber auth prompt.

---

## Stage 4 — UI, Search, Lyrics & AI Migration (`app/` 76 Files, `lyrics/` 2 Files) (3–4 Weeks)
- **Goal:** Remove all remaining `com.music.innertube` imports from UI, menus, AI, and lyrics.
- **Migration Order:**
  1. **Lyrics (`lyrics/` — 2 files):** Remove InnerTube lyrics fallback from `LyricsHelper.kt`; standardize on `lrclib`, `betterlyrics`, `kugou`, or licensed Musixmatch/Apple Lyrics API.
  2. **Search & Browse (`app/`):** Refactor `SearchScreen.kt`, `OnlineSearchScreen.kt`, `OnlineSearchResult.kt`, `SuggestionsViewModel.kt`, `ArtistScreen.kt`, `OnlinePlaylistScreen.kt` to consume `CatalogProvider` + `TunevyaTrack`.
  3. **Menus & Actions (`app/`):** Replace `YouTubeSongMenu.kt`, `YouTubeAlbumMenu.kt`, `YouTubeArtistMenu.kt`, `YouTubePlaylistMenu.kt`, `YouTubeSelectionSongMenu.kt` with provider-agnostic `TrackActionMenu` driven by `ProviderCapabilities`.
  4. **AI & Import (`app/`):** Refactor `AiPlaylistGenerator.kt`, `AiPlaylistModifier.kt`, `AiRecommendationHelper.kt`, `SpotifyImportRepository.kt`, and `ListenTogetherManager.kt` to resolve tracks via `CatalogProvider` instead of InnerTube IDs.

---

## Stage 5 — InnerTube Removal & Commercial Expansion (1–2 Weeks)
- **Deliverables:**
  1. Remove `implementation(project(":innertube"))` from `app/build.gradle.kts`, `playback/build.gradle.kts`, and `lyrics/build.gradle.kts`.
  2. Archive/delete `:innertube` module and `YouTubeApiKey.kt` / `PoTokenGenerator.kt` references.
  3. Plug in `JamendoProvider` (if cleared) and/or `TunedGlobalProvider` / `DirectLabelProvider` as new `CatalogProvider` implementations with zero UI changes.
