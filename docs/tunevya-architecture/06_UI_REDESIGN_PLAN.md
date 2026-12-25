# Tunevya — UI Redesign Plan

**Goal:** Give **Tunevya** a modern, ultra-clean, fast, and instantly recognizable music-app aesthetic while keeping every animation smooth at **60/120fps** and zero clutter.

*(Planning document only — no production code modified yet.)*

---

## 1. Visual Design System (`ui/theme/`)

| Token | Target Direction | Files |
|---|---|---|
| **Base Canvas** | Deep Obsidian / OLED Black (`#0A0A0C`) + elevated cards (`#141418`, `#1E1E24`) | `Theme.kt` |
| **Brand Accent** | Vibrant signature Tunevya accent (e.g., Electric Coral / Mint / Violet — pick 1 primary) + soft dynamic artwork tint in Player | `Theme.kt`, `PlayerColorExtractor.kt` |
| **Typography** | Tight display headlines for greetings/song titles, crisp medium labels, muted secondary artist text (`#A0A0AA`) | `Type.kt`, `Font.kt` |
| **Spacing & Shape** | Strict `4 / 8 / 16 / 24dp` grid; rounded cards (`14dp`), artwork (`12dp`), hero art (`24dp`), pill chips (`999dp`) | Shared constants |
| **Motion** | Spring-physics expand/collapse, `Modifier.graphicsLayer` only (no animating layout padding/height), subtle 150–250ms crossfades | Player, MiniPlayer, Nav |

---

## 2. Navigation Shell (`Screens.kt`, `NavigationBuilder.kt`)

- Keep the core 4 destinations (`Home`, `Search`, `ListenTogether`, `Library`), visually polished as a **sleek translucent floating bottom bar** with clear active pill indicator.
- Dock `FloatingMiniPlayer` smoothly right above the bottom bar with safe edge-to-edge system inset padding.

---

## 3. Screen-by-Screen Redesign Scope

### A. Home Screen (`HomeScreen.kt`, `HomeViewModel.kt`)
1. **Top Header:** Dynamic greeting (*"Good afternoon"*), clean Tunevya wordmark/avatar, quick **History / Notifications / Settings** icon row.
2. **Instant Mood & Language Chips:** Horizontal pill row — `All`, `Telugu`, `Hindi`, `Tamil`, `Malayalam`, `Kannada`, `English`, `Workout`, `Chill`.
3. **2×3 Quick Picks Grid (Above the Fold):** Compact rounded artwork + title tiles for **1-tap instant play** (builds immediate habit!).
4. **Keep Listening & Recently Played:** Clean square artwork cards with bold title + subtle artist line.
5. **New Releases & Curated Shelves:** Consistent card ratios, generous horizontal padding (`16dp`), shimmer skeletons on load.

### B. Floating MiniPlayer (`FloatingMiniPlayer.kt`)
- Clean floating glass pill (`RoundedCornerShape(18.dp)`) with:
  - Crisp rounded artwork (`42dp`)
  - Single-line marquee title + muted artist
  - Like toggle + crisp Play/Pause button
  - Ultra-thin live progress line along the bottom edge
- Smooth **horizontal swipe-to-skip** and **vertical drag-to-expand** spring animation.

### C. Full Player & Lyrics (`Player.kt`, `PlayerSyncedLyricsView.kt`, `Queue.kt`)
- **Ambient Backdrop:** Soft dynamic gradient derived from cached artwork palette (`gradientColorsCache` keyed by `id + style`).
- **Hero Artwork:** Large centered rounded card (`24dp`) with subtle elevation & scale animation on play/pause.
- **Hierarchy:** Bold track title + artist row on left, Heart / More pill actions on right.
- **Scrubber & Controls:** Sleek thin progress slider with subtle timestamps, centered large Play/Pause circle, clean Shuffle / Prev / Next / Repeat icons.
- **Bottom Action Bar:** Pill tabs for **Lyrics** / **Queue** / **Output Device** / **Share**.
- **Lyrics View:** Large high-contrast active line, soft fade on surrounding lines, tap-line-to-seek.

### D. Search Screen (`SearchScreen.kt`, `OnlineSearchScreen.kt`)
- Prominent pill search bar pinned at top.
- Visual **Mood / Language / Genre browse cards** (clean gradient tiles) when search is empty.
- Instant **filter chips** (`All`, `Songs`, `Artists`, `Albums`, `Playlists`) with clean list rows.

### E. Library & Settings (`LibraryMixScreen.kt`, `SettingsScreen.kt`)
- **Library:** Unified top pill filters (`Playlists`, `Songs`, `Albums`, `Artists`, `Local`) + clean grid/list toggle.
- **Settings:** Grouped iOS/Material-You style cards, including a new **Habit Notifications** card wired directly to `HabitNotificationManager` toggles (`Daily Mix`, `Resume Listening`, `Weekly Recap`, `New Releases`).

---

## 4. Phased Execution Order (No Breakage)

| Phase | Target | Files |
|---|---|---|
| **UI Phase 1** | Design tokens, OLED surfaces, typography & Tunevya accent | `Theme.kt`, `Type.kt`, `Screens.kt` |
| **UI Phase 2** | Home Screen redesign (header, language chips, 2×3 Quick Picks) | `HomeScreen.kt` |
| **UI Phase 3** | Floating MiniPlayer & Full Player + Lyrics polish | `FloatingMiniPlayer.kt`, `Player.kt`, `PlayerSyncedLyricsView.kt` |
| **UI Phase 4** | Search, Library & Settings (with Habit Notification toggles) | `SearchScreen.kt`, `LibraryMixScreen.kt`, `SettingsScreen.kt` |
| **UI Phase 5** | Device QA (60/120Hz scroll, dark contrast, inset polish) + local APK | Physical device test |
