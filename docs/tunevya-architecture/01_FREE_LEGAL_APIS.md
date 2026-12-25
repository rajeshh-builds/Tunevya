# Tunevya — Complete List of Free & Legal Music Sources / APIs

> **Verified Reality:** There is **no** completely free, legal public API that gives full-length, background-playable, downloadable mainstream copyrighted film songs (T-Series, Aditya Music, Sony Music India, Lahari, etc.) without either user subscriptions, foreground-only official players, or commercial label licensing.

---

## 1. Mainstream Film Songs (Telugu, Hindi, Tamil, Malayalam, Kannada, English)

| # | Source / API | Cost / Free Limit | Playback Type | Background Play | Download / Cache | Key Legal Rules |
|---|---|---|---|---|---|---|
| 1 | **YouTube Data API v3 + YouTube IFrame Player API (WebView)** | Free (`10,000` units/day Data API quota; IFrame playback = `0` quota) | Full official song/video | **NO** (strictly prohibited) | **NO** (strictly prohibited) | Visible player UI required; auto-pause on minimize/screen-off; YouTube ads apply; use `android-youtube-player` or official WebView (legacy Android Player API deprecated) |
| 2 | **Spotify Web API + Android App Remote SDK** | Free developer account | Full on-demand playback | Via official Spotify app | Managed by Spotify app only | User must have **official Spotify app installed** + **Spotify Premium**; Dev Mode capped at 25 test users; cannot paywall Spotify access |

---

## 2. Full-Length Background Play (Media3 Compatible — Local / Indie / Public Domain)

| # | Source / API | Cost / Free Limit | Catalogue | Background Play | Download / Cache | Key Legal Rules |
|---|---|---|---|---|---|---|
| 3 | **Android Local Music (`MediaStore` + Media3)** | Unlimited (`₹0`) | User device files | **YES** | Local device | Zero legal risk; full offline, background & EQ support |
| 4 | **Jamendo API v3.0** | Free up to `35,000` req/month | Creative Commons (CC) indie music only | **YES** | Only if `audiodownload_allowed == true` & license permits | **Non-commercial apps only** (monetized/ads apps require Jamendo commercial contract); no mainstream Indian film songs; live audit status: `PENDING_CREDENTIALS` (`JAMENDO_CLIENT_ID`) |
| 5 | **SoundCloud Official API (OAuth 2.1 + PKCE)** | Free (~`15,000` req/day) | Indie artists, remixes, podcasts (MP3/HLS) | Creator-permitted streams only | **NO** unauthorized offline caching | Respect creator permissions & ads; no mainstream Indian film catalog |
| 6 | **Internet Archive (`archive.org` Search + Metadata API)** | Free, keyless | Public domain, CC, live concerts (`etree`), `78rpm`, audiobooks (`librivoxaudio`) | **YES** | Per-item license check (`nc` vs commercial) | Respect server rate limits; modern copyrighted film songs absent |

---

## 3. Metadata & 30-Second Preview Discovery APIs

| # | Source / API | Cost / Free Limit | Verified India Coverage (120-song test) | Playback Type | Key Legal Rules |
|---|---|---|---|---|---|
| 7 | **Apple iTunes Search API (`country=IN`)** | Free, keyless (~`20` req/min) | `120/120` API OK; `85/120` (`70.83%`) strict original; `111/120` (`92.5%`) preview-backed catalog matches | **30s AAC preview only** | No persistent audio cache/download; full-length requires Apple MusicKit + user subscription |
| 8 | **Deezer Public API** | Free | Global + partial regional | **30s preview only** | Full-length requires Deezer Premium; no free full-stream wrappers |

---

## 4. Lyrics & Supporting Modules (Already in Repository)

- `lrclib` — community synced/plain lyrics module.
- `betterlyrics` — lyrics provider module.
- `kugou` — lyrics provider module.
- *(All three can be used without InnerTube once `LyricsHelper.kt` is decoupled.)*

---

## 5. Rejected as Primary Mainstream Source

| Source | Reason Rejected | Measured Audit Evidence (120 songs) |
|---|---|---|
| **Audius** | UGC uploads without mainstream label authorization | `0/120` verified original matches; `40/46` accessible streams were `UNVERIFIED_USER_UPLOAD`; only `2/120` provenance-verified |
| **InnerTube (Unofficial YouTube)** | Unofficial scraping/extraction; legal & Play Store risk | Coupled across **83 files** outside `:innertube` (`app/` 76, `playback/` 5, `lyrics/` 2) |
| **Bandcamp / Free Music Archive** | Bandcamp lacks open public streaming API; FMA mixes NC licenses | High compliance risk for automated commercial apps |
