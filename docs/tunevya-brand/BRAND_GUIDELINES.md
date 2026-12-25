# Tunevya — Brand Guidelines (Emerald Rhythm)

**Brand Name:** Tunevya  
**Tagline:** *Every beat finds you.*  
**Design Theme:** Emerald Rhythm (Glassmorphic Dark-First, Telugu-First, Globally Scalable)

---

## 1. Official Color Palette

| Token | Hex | Usage |
|---|---|---|
| **Midnight Black** | `#0A0E12` | Primary dark background canvas & splash screen |
| **Emerald Mint** | `#49E5B4` | Primary brand accent, active pills, play button, active lyric line |
| **Deep Evergreen** | `#123D35` | Ambient glows, containers, light-mode brand mark |
| **Soft Ivory** | `#F2F5F3` | Primary readable text on dark backgrounds & mono icon |
| **Muted Slate** | `#88949B` | Secondary text, artist names, timestamps, captions |
| **Ambient Violet** | `#A89CFF` | Subtle secondary accent & atmospheric highlights |

Derived glass surfaces:
- `TunevyaSurface`: `#0F1619`
- `TunevyaSurfaceElevated`: `#131D21`
- `TunevyaSurfaceHighest`: `#1B2B2E`
- `TunevyaGlassBorder`: `#2449E5B4` (subtle emerald hairline)

---

## 2. Logo System (T + V Musical-Wave Monogram)

Master vector assets in `docs/tunevya-brand/assets/`:
- `tunevya_symbol_dark.svg` — Gradient T+V monogram for dark surfaces
- `tunevya_symbol_light.svg` — Deep Evergreen T+V monogram for light surfaces
- `tunevya_symbol_mono.svg` — Single-color Soft Ivory monochrome variant
- `tunevya_logo_horizontal_dark.svg` — Primary horizontal lockup with wordmark & tagline

Android production VectorDrawables in `app/src/main/res/drawable/`:
- `ic_tunevya_logo.xml` — Primary gradient monogram (Splash + adaptive icon foreground)
- `ic_tunevya_logo_mono.xml` — Monochrome Soft Ivory (Themed icon + notification small icon)
- `ic_tunevya_logo_light.xml` — Light background variant
- `ic_tunevya_launcher_bg.xml` — Midnight Black + Deep Evergreen radial adaptive background

Adaptive launcher icons:
- `app/src/main/res/mipmap-anydpi-v26/ic_launcher.xml`
- `app/src/main/res/mipmap-anydpi-v26/ic_launcher_round.xml`

---

## 3. Typography & Reusable Design System

- **Typography:** Primary UI font (`Plus Jakarta Sans` / `Manrope`-compatible fallback bundled in `Type.kt`), Telugu Unicode & multilingual Indian script support.
- **Design System File:** `app/src/main/kotlin/com/music/echo/ui/theme/TunevyaDesignSystem.kt`
  - `TunevyaTokens` (spacing, corner radii, `48dp` min touch targets, spring motion)
  - `TunevyaGlassCard`, `TunevyaButton`, `TunevyaIconButton`, `TunevyaSongRow`, `TunevyaChip`, `TunevyaSkeleton`, `TunevyaLoadingIndicator`, `TunevyaEmptyState`, `TunevyaErrorState`.

---

## 4. Splash, Branding & Notifications

- **Splash:** `AnimatedSplashScreen.kt` — Midnight Black canvas, crisp `ic_tunevya_logo` TV monogram, subtle emerald pulse ring, `Tunevya` wordmark, `Every beat finds you.` tagline (`~1.8s` fast transition).
- **App Name:** `app/src/main/res/values/app_name.xml` set to `Tunevya` (preserving `applicationId` and signing config).
- **Notifications:** `HabitNotificationManager.kt` — Usage-aware notifications with `ic_tunevya_logo_mono` small icon, Emerald Mint tint, and interactive action buttons (`Resume`, `Play Mix`, `View Recap`, `Explore`).
- **License:** GPL-3.0 and upstream attributions preserved.
