# Tunevya — Future Architecture (Phase 2/3: Commercial & Scale)

Because Phase 1 isolates all UI and ViewModels behind `:core-catalog` (`CatalogProvider`, `PlaybackBackend`, and `ProviderCapabilityPolicy`), future legal commercial providers plug in with **zero UI or ViewModel rewrites**.

---

## 1. Plug-and-Play Expansion Diagram

```text
+-------------------------------------------------------------------+
|              Existing Tunevya UI, ViewModels & :core-catalog      |
|          (CatalogProvider + PlaybackBackend + Policy Layer)       |
+-------------------------------+-----------------------------------+
                                |
        +-----------------------+-----------------------+
        |                       |                       |
        v                       v                       v
+---------------+      +------------------+     +-------------------+
| Option A      |      | Option B         |     | Option C          |
| BYO-Sub       |      | Commercial Indie |     | Standalone DSP    |
| Apple         |      | Jamendo Comm. /  |     | Tuned Global B2B  |
| MusicKit      |      | Chordal /        |     | OR Direct Indian  |
| (.aar SDK)    |      | Soundstripe      |     | Labels + IPRS     |
+-------+-------+      +--------+---------+     +---------+---------+
        |                       |                         |
        v                       v                         v
+---------------+      +--------------------------------------------+
| MusicKit      |      | Media3PlaybackBackend + Widevine DRM       |
| MediaPlayer   |      | (HLS / DASH, Encrypted Offline Only,       |
| + Backend JWT |      |  Geo-Fencing & Royalty Reporting)          |
+---------------+      +--------------------------------------------+
```

---

## 2. Commercial Options Summary

### Option A — Apple MusicKit (BYO-Subscription Companion)
- **Catalog:** Same official Apple Music India catalog verified at `85/120` (`70.83%`) strict original / `111/120` (`92.5%`) catalog match.
- **Tech Stack:** MusicKit Android `.aar` (`MediaPlayerController`) + backend `ES256` JWT signer (`.p8` private key never bundled in APK) + end-user `MusicUserToken`.
- **Cost:** **\$99/year** Apple Developer Program + \$0–\$20/mo serverless JWT host. End-user pays Apple Music directly (₹69 Student / ₹139 Individual / ₹229 Family in India).
- **Restrictions:** No caching, no offline download in app storage, Apple branding & explicit-badge rules apply.

### Option B — Commercial Authorized Indie APIs
- **Providers:** **Jamendo Commercial** (custom contract), **Chordal InstantClear™** (JSON REST API with automated sublicensing & rev-share/starter tier), or **Soundstripe API**.
- **Tech Stack:** `Media3PlaybackBackend` (HLS/MP3).
- **Fit:** Great for non-subscriber background/creator audio, **not** mainstream Indian film soundtracks.

### Option C — Standalone Indian Commercial DSP
- **Path C1 — Tuned Global (B2B Accelerator):** Metadata API, Services API, CDS feed, Autotune CMS, *Rapport* royalty reporting, Android SDK, India geo-fencing. Requires enterprise SaaS contract + BYOL or licensing advisory.
- **Path C2 — Direct Indian Record Labels + IPRS:** Direct master agreements with **T-Series**, **Aditya Music**, **Saregama**, **Sony Music India**, **Lahari Music**, **Think Music** + **IPRS** publishing clearance. Highest control and mainstream coverage, highest upfront Minimum Guarantees (MGs) and negotiation timeline (6–12+ months).

---

## 3. Recommended Evolution Path

1. **Launch (Phase 1):** Ship **Local + YouTube Official IFrame (foreground-only) + Indie/CC (Jamendo non-commercial / Archive.org)** with InnerTube removed.
2. **Growth (Phase 2):** Add **Apple MusicKit** (for subscribers wanting full background mainstream audio) and/or **Jamendo Commercial / Chordal**.
3. **Scale (Phase 3):** Once funded/validated, onboard **Tuned Global** or **Direct Indian Labels + IPRS** behind the exact same `:core-catalog` interfaces.
