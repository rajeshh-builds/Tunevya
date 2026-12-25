# Tunevya — Alternative Music Provider Feasibility Report

Generated (UTC): `2026-12-10T09:37:14.524646+00:00`

## 1. Baseline Decision: Audius Rejected as Primary Provider
- **Measured Result:** 120 songs tested; **0/120 verified original matches (0.0%)**, 46 accessible streams (mostly unverified user uploads), and only **2/120** licensing-verified results.
- **Decision:** **Do NOT select Audius** as Tunevya's primary music provider. Mainstream Telugu, Hindi, Tamil, Malayalam, Kannada film catalogues (T-Series, Aditya Music, Saregama, Sony Music India, Lahari, Think Music) are not legitimately licensed on Audius.

## 2. Measured vs. Pending Evaluation Matrix

| Provider | Evaluation Status | Original Recording Coverage (120 songs) | Full-Length Streaming | Preview Access | Licensing Authorization | India Availability | Pricing / Commercial Model | Android Integration |
|---|---|---|---|---|---|---|---|---|
| **Audius** (Baseline) | Measured (Live API) | 0/120 (0.0%) | 46/120 (UGC) | N/A | 2/120 verified | Yes | Free public API; UGC only | REST + ExoPlayer/Media3 |
| **Apple iTunes Search (IN)** | Measured (Live Public API) | **73/120 (60.83%)** | **0/120 (Not supported on Search API)** | **97/120 (30s AAC)** | Official catalog metadata + 30s preview only | Yes (`country=IN`) | Free public endpoint | REST (metadata/30s preview) |
| **Apple MusicKit (Android)** | `PENDING_CREDENTIALS` | Uses same Apple Music IN catalog | Yes (DRM-protected) | Yes (30s for non-subscribers) | Bring-Your-Own-Subscription (user must hold paid Apple Music plan) | Yes (₹69–₹229/mo user plans) | $99/yr Apple Developer Program; no per-stream API fee | Official MusicKit Android SDK |
| **Jamendo** | `PENDING_CREDENTIALS` | Pending (`JAMENDO_CLIENT_ID` unset); CC indie catalog only | Yes (for CC tracks) | N/A | Creative Commons (non-commercial API free up to 35k req/mo; commercial requires contract) | Yes (global CC) | Free non-commercial; custom B2B for commercial apps | REST + Media3/ExoPlayer |
| **Tuned Global** | `PENDING_COMMERCIAL_AGREEMENT` | Dependent on BYOL or label deals (supports Indian + global) | Yes (DRM-compliant) | Yes | B2B SaaS + BYOL or label advisory; includes Rapport royalty reporting | Yes (supports India geo-fencing) | Custom enterprise (setup + MAU/bandwidth + MG royalties) | Official Android SDK + Metadata/Services APIs |
| **Direct Indian Record Labels** | `PENDING_COMMERCIAL_AGREEMENT` | Highest for Telugu/Hindi/Tamil/Malayalam/Kannada | Yes (direct CDN/HLS/DASH) | Custom | Direct Master deals (T-Series, Aditya Music, Saregama, Sony, Lahari, Think) + IPRS publishing | Yes (primary market) | Custom MG + revenue share / per-stream | Custom backend + Media3/ExoPlayer |

## 3. Language-Wise Original Recording Coverage (Measured via Apple India Catalog)

| Language | Tested | Original Recording Matched | Cover / Remix | Not Found | 30s Preview Accessible | Full-Length Stream (Public API) |
|---|---:|---:|---:|---:|---:|---:|
| Telugu | 20 | 12 (60%) | 2 | 1 | 19 | 0 (Preview Only) |
| Hindi | 20 | 20 (100%) | 0 | 0 | 20 | 0 (Preview Only) |
| Tamil | 20 | 17 (85%) | 0 | 0 | 17 | 0 (Preview Only) |
| Malayalam | 20 | 4 (20%) | 0 | 0 | 16 | 0 (Preview Only) |
| Kannada | 20 | 7 (35%) | 1 | 0 | 12 | 0 (Preview Only) |
| English | 20 | 13 (65%) | 0 | 0 | 13 | 0 (Preview Only) |

## 4. Deep-Dive Assessment of Investigated Providers

### A. Apple MusicKit (Android SDK)
- **Official APIs:** Apple Music API + MusicKit for Android.
- **Catalogue Coverage:** Strongest empirically verified coverage across Telugu, Hindi, Tamil, Malayalam, Kannada, and English (see Section 3).
- **Full-Length Streaming & Commercial Catch:** Full-length playback requires **each end-user** to have an active paid Apple Music subscription (₹69/mo Student, ₹139/mo Individual, ₹229/mo Family in India). Tunevya cannot serve free/ad-supported full-length streams to non-subscribers via MusicKit, and Apple Developer Program ($99/yr) + strict UI branding rules apply.
- **Verdict:** **CONDITIONAL GO** — viable only if Tunevya targets existing Apple Music subscribers (companion/enhanced player).

### B. Tuned Global
- **Official APIs:** Metadata API, Services API, Catalogue Feed (CDS), Autotune CMS, Rapport royalty reporting, and Android SDK.
- **Full-Length Streaming & Licensing:** Full-length DRM streaming supported, but **not turnkey for Indian film music** without either Bring-Your-Own-License (BYOL) deals with Indian labels or engaging Tuned Global's licensing advisory.
- **Pricing:** Custom enterprise B2B (platform setup + AWS/MAU consumption + label Minimum Guarantees).
- **Verdict:** **PENDING_COMMERCIAL_AGREEMENT** — strong technical B2B accelerator once Tunevya has budget for enterprise SaaS + label MGs.

### C. Direct Indian Record-Label Licensing
- **Scope:** Direct master-rights agreements with **T-Series** (Hindi), **Aditya Music** (Telugu), **Saregama** (classics/pan-India), **Sony Music India** (Hindi/Tamil/Telugu), **Lahari Music** (Telugu/Kannada), **Think Music** (Tamil/Malayalam), plus **IPRS** for publishing/composition rights.
- **Full-Length Streaming & Commercial Permissions:** Full commercial control (ad-supported, freemium, or subscription) without third-party subscriber lock-in.
- **Pricing & Feasibility:** High Minimum Guarantees (MGs), legal negotiation overhead, and royalty reporting infrastructure.
- **Verdict:** **PENDING_COMMERCIAL_AGREEMENT** — required path for an independent Indian-first commercial DSP.

### D. Jamendo
- **Official APIs:** Jamendo API v3.0 (`https://api.jamendo.com/v3.0/tracks/`).
- **Catalogue & Commercial Fit:** Creative Commons independent music only (35k req/mo free for non-commercial apps; commercial streaming requires custom enterprise contract). Does **not** carry mainstream Indian film soundtracks.
- **Verdict:** **PENDING_CREDENTIALS (Low Fit for Mainstream)** — useful only for royalty-free/background/indie tiers, not mainstream Indian film songs.

## 5. Strategic Recommendation for Tunevya
1. **If Tunevya is a standalone commercial Indian music app (freemium/subscription):** Pursue **Tuned Global (B2B tech + licensing advisory)** or **Direct Indian Label + IPRS licensing**.
2. **If Tunevya can operate as a BYO-subscription companion player:** Integrate **Apple MusicKit for Android** (leveraging Apple's verified India catalog without negotiating label MGs).
3. **Do not use Audius or Jamendo** for mainstream Indian film catalogues.