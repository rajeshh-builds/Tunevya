# Tunevya — Next Release Upgrade Plan (Habit, Smooth UI, Instant Play & Revenue)

**Goal:** Transform the existing UI and playback experience into a **fast, ultra-clean, habit-forming** music app that retains daily users and creates a solid foundation for ethical, TOS-compliant revenue.

> **Core Pillars:**
> 1. **Notification System** (Daily habit loop & 1-tap return)
> 2. **Clean & Smooth UI** (Zero clutter, 60/120fps Compose fluidity)
> 3. **Instant Playing** (Tap-to-sound feeling immediate, zero dead clicks)

*(Note: Planning document only — no production Android code modified yet.)*

---

## Pillar 1: Smart Notification System (User Habit Loop)

**Current State (Verified):** Only utility/media notifications exist (`EchoNotificationProvider.kt`, `downloadnotificationmanager.kt`, `UpdateNotificationHelper.kt`). There is **no** retention/habit notification engine.

**Upgrade Scope:**
1. **Rich Media Control Notification (`EchoNotificationProvider.kt`)**
   - Clean lock-screen & shade controls: Play/Pause, Next, Previous, Like/Favorite toggle, Seek bar.
   - Crisp high-res rounded album art + instant color-matched accent.
   - Zero delay on action clicks (direct `MediaSession` command handling).
2. **Habit-Building Engagement Notifications (New: `WorkManager` + Opt-In Channels)**
   - **Android Notification Channels (User-controlled in Settings):**
     - `playback_controls` (Silent, persistent — ON by default)
     - `daily_mix` (Morning / Evening commute nudge based on user's actual top listening hour)
     - `resume_listening` (Gentle 1-tap "Continue where you left off" if paused mid-session)
     - `weekly_recap` (Hook into existing `ListeningSummaryScreen.kt` / `StatsScreen.kt` — e.g., *"Your top 5 songs this week are ready"*)
     - `new_releases` (Drops from followed artists via `NewReleaseScreen.kt`)
   - **Anti-Spam Guardrails:**
     - Max **1 engagement notification/day** (never push if user already opened the app that day).
     - Quiet hours respected (e.g., 10:00 PM – 8:00 AM).
     - Every notification deep-links directly into **instant playback** or the exact screen (not a cold Home reload).
3. **Key Habit Metric:** D1 / D7 / D30 retention & notification-to-play CTR.

---

## Pillar 2: Clean & Smooth UI (60/120fps Polish)

**Current Files to Refine:** `HomeScreen.kt`, `HomeViewModel.kt`, `Player.kt`, `FloatingMiniPlayer.kt`, `MiniPlayer.kt`, `PlayerSyncedLyricsView.kt`, `Queue.kt`, `OnboardingScreen.kt`.

**Upgrade Scope:**
1. **Decluttered Home (`HomeScreen.kt` + `HomeViewModel.kt`)**
   - Above-the-fold priority: **1) Quick Picks / Resume Row**, **2) Mood / Language Chips (Telugu, Hindi, Tamil, Malayalam, Kannada, English)**, **3) Recently Played Grid**, **4) New Releases**.
   - Move heavy/secondary sections lower; cache last Home snapshot in memory/Room so cold launch shows real content immediately (no blank white/black flash or jarring jumps).
   - Replace spinners with subtle **shimmer skeleton placeholders**.
2. **MiniPlayer Consolidation (`FloatingMiniPlayer.kt` / `MiniPlayer.kt`)**
   - Smooth spring physics for expand-to-full-player swipe gesture and horizontal swipe-to-skip track.
   - Live thin progress hairline along the edge; zero layout recomposition jitter (`Modifier.graphicsLayer` instead of animating `offset`/`padding` in Compose).
3. **Full Player & Lyrics (`Player.kt` + `PlayerSyncedLyricsView.kt` + `Thumbnail.kt`)**
   - Reduce overdraw and heavy blur recompositions (`CanvasArtworkPlayer.kt` / `GlassEffect.kt` — cache extracted palette colors per track ID).
   - Crisp typography hierarchy, larger thumb-friendly tap targets, smooth crossfade on artwork change, and lag-free auto-scrolling lyrics using `derivedStateOf` / stable keys.
4. **Compose Performance Checklist**
   - `@Immutable` / `@Stable` annotations on UI state data classes.
   - Stable `key = { it.id }` on every `LazyColumn` / `LazyRow`.
   - Profile with Android Studio Macrobenchmark / Layout Inspector for dropped frames (< 16ms / < 8ms on 120Hz).

---

## Pillar 3: Instant Playing (Zero-Lag Audio Start)

**Current Files to Tune:** `MusicService.kt`, `PlayerConnection.kt`, `MediaLibrarySessionCallback.kt`, `PlaybackNetworkPolicy.kt`, `DownloadUtil.kt`.

**Upgrade Scope:**
1. **Optimistic UI Playback Response (`PlayerConnection.kt`)**
   - The instant a user taps a song, **immediately** update MiniPlayer artwork, title, and Play/Buffering indicator on frame 0 — never wait for network resolution to show feedback.
2. **ExoPlayer / Media3 Fast-Start Tuning (`MusicService.kt`)**
   - Tune `DefaultLoadControl` for **low `bufferForPlaybackMs`** (e.g., fast start threshold ~`500–1000ms` instead of waiting for large multi-second buffers) while keeping larger `maxBufferMs` so playback doesn't stall mid-song.
   - Reuse persistent HTTP connection pool (OkHttp) with DNS pre-resolution / keep-alive for permitted streaming sources.
3. **Smart Queue Pre-Warming & Next-Track Prefetch**
   - On current track start (and for local / legally permitted sources), pre-resolve metadata and next-track URI in the background so pressing **Next** is near-instant.
   - Maintain a strict rule: respect `ProviderCapabilityPolicy` (never persist/cache audio for providers that forbid caching, such as `YOUTUBE_IFRAME` or `APPLE_PREVIEW`).
4. **Target Performance KPIs**
   - **Local track tap-to-audio:** `< 150 ms`
   - **Permitted remote/indie track tap-to-audio:** `< 600–900 ms`
   - **UI tap-to-MiniPlayer feedback:** `< 50 ms` (frame-immediate)

---

## Revenue Foundation (Ethical & TOS-Compliant)

To convert strong daily habit into revenue **without** violating music provider Terms of Service:
1. **Never paywall third-party streaming APIs** (e.g., Spotify/YouTube/Apple access cannot be locked behind Tunevya's paid subscription).
2. **Monetize Tunevya's Own Value-Add Layer (Pro / Supporter Tier):**
   - Advanced Audio Controls (Pro EQ presets, custom bass/spatial profiles).
   - Deep Listening Analytics (`ListeningSummaryScreen.kt` / `DetailedListeningHistoryScreen.kt` — monthly/yearly shareable cards).
   - Custom Themes, Dynamic Artwork Styles & App Icons (`AppIconSettingsScreen.kt`).
   - AI Smart Playlists & Cloud Backup/Sync across devices (`AiPlaylistGenerator.kt`, `BackupAndRestore.kt`).
3. **Optional Non-Intrusive Ads (Free Tier Only):**
   - Native banner/card placement only on browse/search screens (never interrupting active song playback).

---

## Release Rollout Sequence (4 Short Sprints)

| Sprint | Focus | Main Files | Exit Criteria |
|---|---|---|---|
| **Sprint 1 (1 wk)** | **Instant Play** | `PlayerConnection.kt`, `MusicService.kt`, `PlaybackNetworkPolicy.kt` | Optimistic UI `<50ms`, tuned `DefaultLoadControl`, zero cold-tap lag |
| **Sprint 2 (1–2 wks)** | **Clean & Smooth UI** | `HomeScreen.kt`, `FloatingMiniPlayer.kt`, `Player.kt`, `PlayerSyncedLyricsView.kt` | Cached Home load, shimmer skeletons, smooth 60/120fps swipe transitions |
| **Sprint 3 (1 wk)** | **Habit Notification System** | `EchoNotificationProvider.kt`, new `HabitNotificationWorker` + Settings toggles | Rich media notification + opt-in daily/recap/new-release nudges (max 1/day) |
| **Sprint 4 (1 wk)** | **QA + Release Polish & Revenue Hooks** | `OnboardingScreen.kt`, `StatsScreen.kt`, `Theme.kt`, Play Store release prep | Crash-free soak test, Macrobenchmark frame check, retention analytics live |
