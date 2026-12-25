# Tunevya — Final Provider Decision (Phase 1 Finalization)

**Date:** 2026-12-10  
**Scope:** Multilingual catalogue feasibility (Telugu, Hindi, Tamil, Malayalam, Kannada, English — 120-song benchmark)  
**Policy:** Zero production code changes; no service purchases; no security bypasses; recording provenance separated from legal streaming authorization.

---

## 1. Executive Decisions

1. **Audius — REJECTED as Primary Mainstream Catalogue (`NO-GO` for Mainstream)**
   - **Measured Evidence (120 songs):** `100.0%` API success (`1001.63 ms` avg latency), **`0/120` (`0.0%`)** `VERIFIED_ORIGINAL` matches, `51` `POSSIBLE_MATCH` (unverified user uploads), `26` `COVER_OR_REMIX`, `43` `NOT_FOUND`.
   - **Provenance vs. Playability:** Although `46/120` tracks had accessible stream URLs, **`40` of those `46` were `UNVERIFIED_USER_UPLOAD`**, `4` had `PARTIAL_PROVENANCE (VERIFIED_ARTIST)`, `2` had `PARTIAL_PROVENANCE (ISRC)`, and only **`2/120`** had `PROVENANCE_VERIFIED (ISRC+VERIFIED_ARTIST)` (neither of which matched a verified original mainstream soundtrack).
   - **Conclusion:** Playable audio on a UGC platform is **not** legal streaming authorization. Audius must **not** be used as Tunevya's primary mainstream music source. It may only be considered optionally as a separate, provenance-filtered **Independent / Creator Discovery** tier.

2. **Apple MusicKit (Android) — `CONDITIONAL GO` (Authorized Mainstream Companion / BYO-Subscription)**
   - **Measured Catalog Coverage (120/120 `OK` via official Apple iTunes Search API `country=IN`, including compliant retry of 22 rate-limited queries at ~13 req/min):**
     - **Strict Original Recording Matched:** **`85/120` (`70.83%`)** — Hindi `20/20` (`100%`), English `19/20` (`95%`), Tamil `18/20` (`90%`), Telugu `12/20` (`60%`), Kannada `11/20` (`55%`), Malayalam `5/20` (`25%`).
     - **Total Official Preview-Backed Catalog Matches (`PREVIEW_ONLY`):** **`111/120` (`92.5%`)** (30s AAC previews; remaining differences were strict artist-credit/composer naming variants, `4` covers/remixes, and `5` not found).
   - **Provenance vs. Full-Length Authorization:** The public iTunes Search endpoint proves **catalogue provenance** and provides **30s previews only** (`0/120` full-length streams). Full-length DRM streaming on Android requires **Apple MusicKit** (Developer Token JWT `ES256` + end-user **Music User Token** + active paid Apple Music subscription).
   - **Conclusion:** Best immediate authorized path for mainstream Indian & English playback **if** Tunevya targets existing Apple Music subscribers (BYO-subscription). Cannot serve free/ad-supported full-length streams to non-subscribers.

3. **Jamendo — `PENDING_CREDENTIALS` (Indie / Royalty-Free Secondary Tier Only)**
   - **Status:** `JAMENDO_CLIENT_ID` is not configured in the environment; live API testing remains pending until a client ID is supplied.
   - **Verified Licensing Scope:** Creative Commons independent catalog; free API tier up to `35,000` requests/month for **non-commercial** apps; **commercial** streaming apps require a custom Jamendo enterprise/partnership agreement. Does **not** carry mainstream Indian film soundtracks.

4. **Tuned Global — `PENDING_COMMERCIAL_AGREEMENT` (Standalone B2B DSP Path)**
   - **Status:** Enterprise B2B platform (Metadata API, Services API, CDS feed, Autotune CMS, Rapport royalty reporting, Android SDK).
   - **Verified Scope:** Supports DRM full-length streaming and India geo-fencing, but requires either **Bring-Your-Own-License (BYOL)** with Indian labels or engaging Tuned Global's licensing advisory + enterprise SaaS contract.

5. **Direct Indian Record-Label Licensing — `PENDING_COMMERCIAL_AGREEMENT` (Long-Term Standalone DSP Path)**
   - **Scope:** Direct master agreements with **T-Series**, **Aditya Music**, **Saregama**, **Sony Music India**, **Lahari Music**, **Think Music** + **IPRS** publishing clearance. Required if Tunevya wants an independent freemium/subscription Indian DSP without third-party subscriber lock-in.

6. **Affordable Authorized Independent / Direct-Artist Alternatives**
   - **Chordal (InstantClear™ API):** Developer JSON REST API with built-in sublicensing & royalty splitting (includes starter/rev-share tier).
   - **Soundstripe API / Feed.fm:** Pre-cleared commercial APIs (best for creator/UGC/fitness/background audio rather than consumer on-demand DSP).
   - **Bandcamp & Free Music Archive (FMA):** Not recommended for automated app streaming (Bandcamp lacks an open public streaming API; FMA mixes Non-Commercial CC licenses that create compliance risk in monetized apps).
   - **Direct Indian Indie Artist Licensing:** Viable via direct creator agreements (non-exclusive digital distribution/streaming license + ISRC verification) for regional indie scenes.

---

## 2. Provenance vs. Legal Streaming Authorization Matrix

| Provider | Recording Provenance | Playback Capability | Legal Streaming Authorization for Tunevya |
|---|---|---|---|
| **Audius** | Unverified UGC (`69/120`), `2/120` ISRC+Verified | Full MP3/HLS stream (`46/120`) | **Unauthorized for mainstream film/label tracks** |
| **Apple iTunes Search (IN)** | Official Apple Music India Catalog (`85/120` strict original, `111/120` catalog matches) | 30s AAC preview only | **Authorized for 30s preview & metadata discovery only** |
| **Apple MusicKit (Android)** | Official Apple Music India Catalog | Full-length DRM stream | **Authorized only for authenticated Apple Music subscribers** |
| **Jamendo** | Creator-submitted CC catalog | Full stream (MP3/OGG) | **Authorized for non-commercial API (≤35k req/mo); commercial requires contract** |
| **Tuned Global / Direct Labels** | Label-delivered DDEX/ISRC masters | Full-length DRM stream | **Authorized per executed B2B / Master + IPRS agreement** |

---

## 3. Recommended Phase 2 Strategy

Adopt a **Provider-Independent Hybrid Playback Architecture** (`HYBRID_ARCHITECTURE.md`):
- **Core Playback Tiers:**
  1. **Local Device Audio** (Media3 / ExoPlayer — zero licensing cost, immediate value).
  2. **Authorized Mainstream Tier (Phase 2A):** **Apple MusicKit** (for Apple Music subscribers, using MusicKit playback) + optional 30s official previews for discovery.
  3. **Authorized Indie Tier (Phase 2B):** **Jamendo** (once `JAMENDO_CLIENT_ID` & commercial terms are cleared) or **Chordal / Direct Indie Artists** via Media3.
  4. **Future Commercial DSP Tier (Phase 3):** **Tuned Global** or **Direct Indian Label + IPRS** catalog plugged into the same `MusicProvider` / `PlaybackEngine` abstraction.
- **Deprecate & Remove InnerTube:** Stage out `innertube` dependencies cleanly behind the new provider interface rather than coupling UI/ViewModels to YouTube-specific models.
