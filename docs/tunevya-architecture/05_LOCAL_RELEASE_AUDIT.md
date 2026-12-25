# Tunevya — Local Release Codebase Audit (What Actually Needs Updating)

**Date:** 2026-12-14  
**Target:** **Local Release APK** (Play Store release deferred)  
**App Config (Verified):** `applicationId = "echo.music.iad1tya"` | `versionCode = 169` | `versionName = "1.5.8"`  
*(Audit only — no production Android code modified.)*

---

## 1. Instant Playing Audit

### Already Good (Do NOT waste time rewriting)
- `MusicService.kt` (L1225–1233): `DefaultLoadControl` is **already tuned** (`minBuffer=30_000ms`, `maxBuffer=120_000ms`, `bufferForPlayback=1_000ms`, `bufferForPlaybackAfterRebuffer=4_000ms`, `prioritizeTimeOverSizeThresholds=true`).
- `MusicService.kt` (L2970–2972): `OkHttpClient` **already has a `ConnectionPool(15, 10, MINUTES)`** with Cronet fallback.
- `MusicService.kt` (L4165–4234): Secondary player (`secPlayer`) **already pre-buffers** the next song ahead.

### Real Gap to Update
| File | Line | Issue | Exact Update Needed |
|---|---|---|---|
| `app/.../playback/PlayerConnection.kt` | L215–222 | `playQueue(queue)` delegates to `service.playQueue(queue)` **without** updating `mediaMetadata` / buffering UI immediately | Optimistically set `mediaMetadata.value` (when `queue.preloadItem != null`) and `playbackState.value = Player.STATE_BUFFERING` on tap before calling `service.playQueue(queue)` → instant `<50ms` UI feedback |
| `app/.../playback/MusicService.kt` | L1229 | `bufferForPlayback = 1_000ms` is safe for slow networks, slightly conservative for fast Wi-Fi/local | Optional test: tune `bufferForPlaybackMs` (`600–800ms`) only if no rebuffer spikes occur on mobile data |

---

## 2. Notification System Audit (Biggest Missing Piece for Habit)

### Already Good
- `app/.../echomusic/updater/downloadmanager/EchoNotificationProvider.kt` (68 lines): Clean wrapper over `DefaultMediaNotificationProvider` toggling `FLAG_ONGOING_EVENT`. Keep as-is.

### Real Gaps to Update
| File | Status | Exact Update Needed |
|---|---|---|
| `app/build.gradle.kts` | **Missing** | Add `androidx.work:work-runtime-ktx` (`WorkManager`) dependency for reliable scheduled habit notifications |
| `app/src/main/AndroidManifest.xml` | Verify | Ensure `POST_NOTIFICATIONS` runtime prompt flow exists for Android 13+ |
| New: `HabitNotificationManager.kt` + `HabitNotificationWorker.kt` | **Missing** | Create 4 opt-in notification channels (`daily_mix`, `resume_listening`, `weekly_recap`, `new_releases`), max **1 push/day**, quiet hours (`10 PM – 8 AM`), deep-link directly to play/recap |
| `app/.../ui/screens/settings/` | **Missing** | Add simple toggles for Habit Notifications (Daily Mix / Resume / Weekly Recap / New Releases) |

---

## 3. Clean & Smooth UI Audit

### Already Good
- `FloatingMiniPlayer.kt` (L133, L252): Already uses `Modifier.graphicsLayer`.
- `PlayerSyncedLyricsView.kt` (L100): Already uses `derivedStateOf`.
- `HomeScreen.kt`: Already uses Shimmer components.

### Real Gaps to Update
| File | Issue | Exact Update Needed |
|---|---|---|
| `app/.../ui/screens/HomeScreen.kt` | Very large file (`1800+` lines) — broad recomposition scope & slower cold start | Break into smaller `@Composable` section functions with `@Immutable` state slices, show cached Home snapshot immediately, and verify stable `key = { ... }` on all `LazyRow`/`LazyColumn` items |
| `app/.../ui/player/Player.kt` | Verify artwork palette & blur cost | Ensure extracted artwork palette colors are cached per `track.id` so `Player` doesn't recompute on slider ticks |
| `app/.../ui/player/FloatingMiniPlayer.kt` | UX polish | Confirm smooth horizontal swipe-to-skip & expand-to-player spring feel |

---

## 4. Local Release Build Checklist (No Play Store Yet)

1. Bump `versionCode = 170`, `versionName = "1.5.9-local"` in `app/build.gradle.kts`.
2. Add **WorkManager** (`work-runtime-ktx`) and implement `HabitNotificationWorker` + Settings toggles.
3. Add **optimistic `mediaMetadata` / `STATE_BUFFERING`** update in `PlayerConnection.kt`.
4. Clean up `HomeScreen.kt` section scoping & verify cold-start cached render.
5. Run `./gradlew assembleDebug` / `assembleRelease` (local APK), test on physical Android device:
   - Tap song → MiniPlayer reacts instantaneously (`<50ms`).
   - Scroll Home & swipe MiniPlayer smoothly on 60/120Hz.
   - Trigger test habit notification → verify deep-link opens & plays directly.
