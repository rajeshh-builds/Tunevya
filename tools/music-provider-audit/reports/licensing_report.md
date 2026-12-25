# Tunevya — Licensing & Rights Verification Report

Generated (UTC): `2026-12-10T09:37:14.524646+00:00`

> **Policy Note:** Stream playability does NOT imply commercial licensing or original-recording authorization. Unverified user uploads are explicitly separated from provenance-verified recordings.

## Licensing Status Distribution

| Provider | Licensing Status | Track Count | Stream Accessible |
|---|---|---:|---:|
| `audius` | `UNVERIFIED_USER_UPLOAD` | 69 | 40 |
| `jamendo` | `PENDING_CREDENTIALS` | 120 | 0 |
| `apple_itunes_public` | `OFFICIAL_CATALOG_PREVIEW_ONLY (requires MusicKit + subscriber)` | 97 | 0 |
| `apple_musickit` | `PENDING_CREDENTIALS` | 120 | 0 |
| `tuned_global` | `PENDING_COMMERCIAL_AGREEMENT` | 120 | 0 |
| `direct_indian_labels` | `PENDING_COMMERCIAL_AGREEMENT` | 120 | 0 |
| `audius` | `NO_RELEVANT_MATCH` | 7 | 0 |
| `audius` | `NO_MATCH` | 36 | 0 |
| `apple_itunes_public` | `NO_RELEVANT_MATCH` | 1 | 0 |
| `audius` | `PARTIAL_PROVENANCE (VERIFIED_ARTIST)` | 4 | 4 |
| `audius` | `PROVENANCE_VERIFIED (ISRC+VERIFIED_ARTIST)` | 2 | 0 |
| `apple_itunes_public` | `API_ERROR` | 22 | 0 |
| `audius` | `PARTIAL_PROVENANCE (ISRC)` | 2 | 2 |

## Key Legal & Architectural Observations
- **Audius**: Decentralized user-uploaded & creator-owned catalogue. Official film soundtracks (T-Series, Aditya Music, Sony Music India, Lahari, Saregama) are largely absent or uploaded by unverified third-party accounts without DDEX/ISRC provenance.
- **Jamendo**: Creative Commons / independent royalty-free catalogue. Requires `JAMENDO_CLIENT_ID` for live execution; even when enabled, it targets independent CC music rather than mainstream Indian film catalogues.
- **Tunevya Production Requirement**: Streaming mainstream Telugu, Hindi, Tamil, Malayalam, Kannada, and English film/label recordings legally requires direct aggregator/label licensing (e.g., B2B DSP deals or licensed catalog APIs), not unverified UGC streams.