# Tunevya — Development Effort & Operating Cost Analysis

**Date:** 2026-12-10  
**Note:** Estimates below separate **verified public pricing** from **custom B2B enterprise quotes** (marked as vendor-quoted / pending).

---

## 1. Architecture Options Compared

| Dimension | Option A: Local + Apple MusicKit (BYO-Subscription) | Option B: Local + Authorized Indie (Jamendo / Chordal) | Option C: Tuned Global B2B Platform (+ BYOL / Advisory) | Option D: Direct Indian Record Labels + IPRS |
|---|---|---|---|---|
| **Mainstream Indian Film Coverage** | **High** (verified `70.83%` strict / `92.5%` catalog match on 120-song India test) | **Very Low** (indie / CC only; no T-Series, Aditya, Sony, Saregama) | **High** (if label deals/BYOL executed) | **Highest** (direct access to T-Series, Aditya, Saregama, Sony, Lahari, Think) |
| **Target Audience** | Existing Apple Music subscribers (₹69–₹229/mo in India) | Users wanting free/indie/background music | General Indian consumers (freemium or subscription DSP) | General Indian consumers (mass-market DSP) |
| **Engineering Effort** | **8–10 weeks** (1–2 Android devs + lightweight backend JWT service) | **6–8 weeks** (1 Android dev; pure Media3 + REST) | **10–14 weeks** (Tuned Global SDK + auth + billing + geo-fencing) | **16–24+ weeks** (CMS, DRM/Widevine, CDN, IPRS/label royalty reporting) |
| **Time to Legal Launch** | **2–3 months** | **1–2 months** (pending commercial contract) | **4–8 months** (B2B + label clearance) | **6–12+ months** (multi-label legal negotiations) |

---

## 2. Operating & Licensing Cost Breakdown

### Option A: Local + Apple MusicKit (Android)
- **Verified Fixed Cost:** **\$99 USD / year** (~₹8,300/yr) for Apple Developer Program.
- **Verified API / Per-Stream Fee:** **\$0** (Apple charges no per-call or per-stream fee to developers).
- **Backend Hosting (JWT `ES256` signer):** ~\$0–\$20/month (serverless Edge Function / Cloud Run).
- **End-User Cost (India):** User must pay Apple Music directly (Student ₹69/mo, Individual ₹139/mo, Family ₹229/mo).
- **Monetization Constraint:** Tunevya cannot offer free ad-supported full-length streaming to non-subscribers.

### Option B: Local + Jamendo / Authorized Indie APIs
- **Jamendo API:**
  - **Non-Commercial / Dev:** **\$0** up to `35,000` requests/month.
  - **Commercial App:** **Custom B2B contract** (vendor quote required).
- **Chordal (InstantClear™) / Soundstripe:**
  - **Chordal:** Free starter / revenue-share or tiered developer plans.
  - **Soundstripe:** 30-day trial; paid B2B API tiers (vendor quote).
- **Hosting / Bandwidth:** Depends on whether streams are served from provider CDN (Jamendo) or self-hosted.

### Option C: Tuned Global (B2B Music Streaming Infrastructure)
- **Platform Setup & SaaS Fee:** **Custom enterprise quote** (AWS infrastructure + MAU/DAU + API/bandwidth tiers).
- **Content Licensing:** Either **BYOL** (Minimum Guarantees paid directly to Indian labels) or **Tuned Global licensing advisory**.
- **Built-In Savings:** Eliminates 6–12 months of building Autotune CMS, DRM packaging, and *Rapport* label royalty reporting from scratch.

### Option D: Direct Indian Record-Label Licensing + IPRS
- **Master Rights (Labels):** Upfront **Minimum Guarantees (MGs)** + per-stream / revenue-share royalties per label (T-Series, Aditya Music, Saregama, Sony Music India, Lahari, Think Music). Exact figures are **confidential B2B contracts** (typically substantial 5–6+ figure USD/INR commitments at commercial scale).
- **Publishing Rights (IPRS):** Statutory/negotiated publishing royalties to IPRS for composers & lyricists.
- **Infrastructure Cost:** Cloud CDN, Widevine DRM license server, and automated royalty accounting pipeline.

---

## 3. Recommended Phased Investment

1. **Immediate Low-Cost Path (Phase 2A — Option A + Local):** Build the provider-independent architecture, remove InnerTube, ship **Local Music + Apple MusicKit (BYO-Sub) + Official 30s Previews**. Total fixed platform cost: **\$99/yr + minimal serverless hosting**.
2. **Optional Indie Expansion (Phase 2B — Option B):** Add Jamendo (once `JAMENDO_CLIENT_ID` & commercial terms are verified) or Chordal for non-subscriber indie listening.
3. **Scale-Up Path (Phase 3 — Option C/D):** Once Tunevya has commercial funding and validated user demand, onboard **Tuned Global** or **Direct Indian Label + IPRS** agreements into the same `CatalogProvider` interface without rewriting the Android UI.
