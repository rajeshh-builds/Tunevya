"""Tunevya — Automated Multilingual Music API Feasibility Audit."""

from __future__ import annotations

import argparse
import asyncio
import csv
import json
import logging
import sys
from pathlib import Path
from typing import Any

import httpx
from dotenv import load_dotenv

from matching import evaluate_search_result
from providers.apple_itunes import AppleItunesPublicProvider
from providers.audius import AudiusProvider
from providers.base import AuditCache, AuditConfig, SongQuery, TokenBucketRateLimiter
from providers.commercial import PendingProvider
from providers.jamendo import JamendoProvider
from report_generator import generate_all_reports
from stream_validator import validate_track_stream


def setup_logging(log_file: Path) -> None:
    log_file.parent.mkdir(parents=True, exist_ok=True)
    fmt = logging.Formatter(
        '{"ts":"%(asctime)s","level":"%(levelname)s","logger":"%(name)s","msg":%(message)s}'
    )
    root = logging.getLogger()
    root.setLevel(logging.INFO)
    root.handlers.clear()

    fh = logging.FileHandler(log_file, encoding="utf-8")
    fh.setFormatter(fmt)
    root.addHandler(fh)

    ch = logging.StreamHandler(sys.stdout)
    ch.setFormatter(logging.Formatter("%(asctime)s [%(levelname)s] %(name)s: %(message)s"))
    root.addHandler(ch)

    # Silence noisy httpx info logs
    logging.getLogger("httpx").setLevel(logging.WARNING)
    logging.getLogger("httpcore").setLevel(logging.WARNING)


def load_songs(csv_path: Path, limit: int | None = None) -> list[SongQuery]:
    songs: list[SongQuery] = []
    with csv_path.open("r", encoding="utf-8") as f:
        reader = csv.DictReader(f)
        for row in reader:
            songs.append(
                SongQuery(
                    id=row["id"].strip(),
                    title=row["title"].strip(),
                    native_title=row["native_title"].strip(),
                    artist=row["artist"].strip(),
                    album_or_film=row["album_or_film"].strip(),
                    language=row["language"].strip(),
                    category=row["category"].strip(),
                    release_year=int(row["release_year"]),
                    expected_duration_sec=int(row["expected_duration_sec"]),
                    expected_label=row["expected_label"].strip(),
                )
            )
    if limit is not None and limit > 0:
        songs = songs[:limit]
    return songs


async def audit_song_on_provider(
    song: SongQuery,
    provider: Any,
    client: httpx.AsyncClient,
    rate_limiter: TokenBucketRateLimiter,
    cache: AuditCache,
    sem: asyncio.Semaphore,
    resume: bool,
) -> dict[str, Any]:
    if resume:
        existing = await cache.get_audit_result(song.id, provider.name)
        if existing is not None:
            # If Jamendo was previously pending and now has a key, re-run it
            if not (provider.name == "jamendo" and existing.get("classification") == "PENDING_CREDENTIALS" and provider.is_configured):
                return existing

    async with sem:
        search_res = await provider.search_song(song)
        match_eval = evaluate_search_result(song, search_res)
        stream_val = await validate_track_stream(
            client=client,
            rate_limiter=rate_limiter,
            cache=cache,
            track=match_eval.best_track,
            classification=match_eval.classification,
        )

    best = match_eval.best_track
    record = {
        "song_id": song.id,
        "language": song.language,
        "category": song.category,
        "expected_title": song.title,
        "expected_native_title": song.native_title,
        "expected_artist": song.artist,
        "expected_album_or_film": song.album_or_film,
        "expected_duration_sec": song.expected_duration_sec,
        "expected_label": song.expected_label,
        "provider": provider.name,
        "api_status": search_res.status,
        "api_http_status": search_res.http_status,
        "api_latency_ms": search_res.latency_ms,
        "pages_fetched": search_res.pages_fetched,
        "candidates_found": len(search_res.tracks),
        "duplicates_removed": search_res.duplicates_removed,
        "from_cache": search_res.from_cache,
        "classification": match_eval.classification,
        "original_recording_matched": match_eval.original_recording_matched,
        "playback_support": match_eval.playback_support,
        "composite_score": match_eval.composite_score,
        "title_score": match_eval.title_score,
        "artist_score": match_eval.artist_score,
        "album_score": match_eval.album_score,
        "duration_diff_sec": match_eval.duration_diff_sec,
        "licensing_verified": match_eval.licensing_verified,
        "licensing_status": match_eval.licensing_status,
        "matched_track_id": best.track_id if best else "",
        "matched_title": best.title if best else "",
        "matched_artist": best.artist_name if best else "",
        "matched_artist_verified": best.artist_verified if best else False,
        "matched_duration_sec": best.duration_sec if best else None,
        "matched_license": best.license_info if best else "",
        "matched_isrc": best.isrc if best else None,
        "matched_ddex_app": best.ddex_app if best else None,
        "matched_permalink": best.permalink if best else "",
        "stream_checked": stream_val.stream_checked,
        "stream_accessible": stream_val.stream_accessible,
        "stream_http_status": stream_val.stream_http_status,
        "stream_content_type": stream_val.stream_content_type,
        "preview_checked": stream_val.preview_checked,
        "preview_accessible": stream_val.preview_accessible,
        "preview_http_status": stream_val.preview_http_status,
        "validation_latency_ms": stream_val.validation_latency_ms,
        "access_restriction_reason": stream_val.access_restriction_reason,
        "match_notes": match_eval.match_notes,
    }
    await cache.set_audit_result(song.id, provider.name, record)
    return record


async def run_audit(args: argparse.Namespace) -> None:
    base_dir = Path(__file__).resolve().parent
    load_dotenv(base_dir / ".env")
    config = AuditConfig(
        cache_db=str(base_dir / "cache" / "audit_cache.sqlite3"),
    )
    reports_dir = base_dir / args.reports
    setup_logging(reports_dir / "audit.log")
    logger = logging.getLogger("tunevya.main")

    songs = load_songs(base_dir / args.songs, limit=args.limit)
    logger.info(json.dumps({"event": "audit_start", "songs": len(songs), "jamendo_configured": bool(config.jamendo_client_id)}))

    cache = AuditCache(config.cache_db)
    audius_rl = TokenBucketRateLimiter(config.rate_limit_rps)
    jamendo_rl = TokenBucketRateLimiter(config.rate_limit_rps)
    # Apple iTunes Search API enforces ~20 requests/minute
    apple_rl = TokenBucketRateLimiter(0.32)
    sem = asyncio.Semaphore(config.concurrency)

    timeout = httpx.Timeout(config.timeout_seconds)
    async with httpx.AsyncClient(timeout=timeout, headers={"User-Agent": "TunevyaAudit/1.0"}) as client:
        audius = AudiusProvider(config, client, audius_rl, cache)
        jamendo = JamendoProvider(config, client, jamendo_rl, cache)
        apple_itunes = AppleItunesPublicProvider(config, client, apple_rl, cache)
        apple_musickit = PendingProvider(
            name="apple_musickit",
            status="PENDING_CREDENTIALS",
            reason="Requires Apple Developer Program ($99/yr), MusicKit JWT (.p8 key), and end-user Apple Music subscription for full-length Android SDK streaming.",
        )
        tuned_global = PendingProvider(
            name="tuned_global",
            status="PENDING_COMMERCIAL_AGREEMENT",
            reason="B2B enterprise music platform; requires commercial contract and BYOL or Tuned Global licensing agreement.",
        )
        direct_indian_labels = PendingProvider(
            name="direct_indian_labels",
            status="PENDING_COMMERCIAL_AGREEMENT",
            reason="Requires direct master licensing (T-Series, Aditya Music, Saregama, Sony Music India, Lahari, Think Music) plus IPRS publishing clearance.",
        )

        providers_list = [
            (audius, audius_rl),
            (jamendo, jamendo_rl),
            (apple_itunes, apple_rl),
            (apple_musickit, apple_rl),
            (tuned_global, apple_rl),
            (direct_indian_labels, apple_rl),
        ]

        tasks = []
        for song in songs:
            for prov, rl in providers_list:
                tasks.append(audit_song_on_provider(song, prov, client, rl, cache, sem, args.resume))

        records = await asyncio.gather(*tasks)

    cache.close()
    outputs = generate_all_reports(records, reports_dir)
    logger.info(json.dumps({"event": "audit_complete", "records": len(records), "reports": {k: str(v) for k, v in outputs.items()}}))
    print(f"\nAudit complete! Processed {len(songs)} songs ({len(records)} provider evaluations).")
    for name, path in outputs.items():
        print(f"  - {name}: {path}")


def main() -> None:
    parser = argparse.ArgumentParser(description="Tunevya Automated Music API Feasibility Audit")
    parser.add_argument("--songs", default="songs.csv", help="Path to input songs CSV")
    parser.add_argument("--reports", default="reports", help="Directory for output reports")
    parser.add_argument("--limit", type=int, default=None, help="Limit number of songs (for smoke testing)")
    parser.add_argument("--no-resume", dest="resume", action="store_false", help="Ignore prior audit_results cache")
    parser.set_defaults(resume=True)
    args = parser.parse_args()
    asyncio.run(run_audit(args))


if __name__ == "__main__":
    main()
