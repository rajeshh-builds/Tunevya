# Tunevya — Music Provider Feasibility Audit

Isolated Python automation workspace for evaluating official music APIs across 120 multilingual songs (Telugu, Hindi, Tamil, Malayalam, Kannada, English).

## Structure

- `songs.csv`: 120 curated songs (20 per language) with transliterated & native-script titles, artists, album/film, expected duration, and expected label.
- `providers/audius.py`: Audius public REST API v1 integration (`https://api.audius.co/v1/tracks/search`) with pagination, rate limiting, and deduplication.
- `providers/jamendo.py`: Jamendo API v3.0 integration (`JAMENDO_CLIENT_ID` from environment; marks as `PENDING_CREDENTIALS` if absent).
- `matching.py`: Fuzzy + metadata provenance matcher (`VERIFIED_ORIGINAL`, `POSSIBLE_MATCH`, `COVER_OR_REMIX`, `PREVIEW_ONLY`, `ACCESS_RESTRICTED`, `NOT_FOUND`, `API_ERROR`).
- `stream_validator.py`: Minimal `HEAD` / `Range: bytes=0-1023` stream accessibility probe (never downloads complete songs).
- `report_generator.py`: Generates CSV, JSON, Markdown reports, and an interactive Plotly HTML dashboard.
- `main.py`: AsyncIO orchestrator with SQLite caching and resumable execution.
- `run_audit.bat`: One-click Windows runner (venv + install + audit + open dashboard).

## Quick Start

Double-click `run_audit.bat` or run from PowerShell:

```powershell
cd tools\music-provider-audit
.\run_audit.bat
```

To run a quick smoke test (e.g., 6 songs):

```powershell
.venv\Scripts\python.exe main.py --limit 6 --no-resume
```
