"""Shared models, rate limiter, SQLite cache, and resilient HTTP utilities."""

from __future__ import annotations

import asyncio
import json
import logging
import os
import sqlite3
import time
from dataclasses import asdict, dataclass, field
from pathlib import Path
from typing import Any, Optional

import httpx
from tenacity import (
    AsyncRetrying,
    RetryError,
    retry_if_exception_type,
    stop_after_attempt,
    wait_exponential,
)

logger = logging.getLogger("tunevya.audit")


class RetryableHTTPError(Exception):
    """Raised on transient HTTP status codes (429, 5xx) to trigger bounded backoff."""

    def __init__(self, status_code: int, message: str, retry_after: Optional[float] = None):
        super().__init__(message)
        self.status_code = status_code
        self.retry_after = retry_after


@dataclass
class AuditConfig:
    audius_base_url: str = os.getenv("AUDIUS_BASE_URL", "https://api.audius.co").rstrip("/")
    audius_app_name: str = os.getenv("AUDIUS_APP_NAME", "TunevyaAudit")
    jamendo_client_id: str = os.getenv("JAMENDO_CLIENT_ID", "").strip()
    concurrency: int = int(os.getenv("AUDIT_CONCURRENCY", "4"))
    rate_limit_rps: float = float(os.getenv("AUDIT_RATE_LIMIT_RPS", "3.0"))
    timeout_seconds: float = float(os.getenv("AUDIT_TIMEOUT_SECONDS", "15.0"))
    max_retries: int = int(os.getenv("AUDIT_MAX_RETRIES", "4"))
    max_pages: int = int(os.getenv("AUDIT_MAX_PAGES", "2"))
    page_size: int = int(os.getenv("AUDIT_PAGE_SIZE", "10"))
    cache_db: str = os.getenv("AUDIT_CACHE_DB", "cache/audit_cache.sqlite3")


@dataclass
class SongQuery:
    id: str
    title: str
    native_title: str
    artist: str
    album_or_film: str
    language: str
    category: str
    release_year: int
    expected_duration_sec: int
    expected_label: str


@dataclass
class ProviderTrack:
    provider: str
    track_id: str
    title: str
    artist_name: str
    artist_handle: str = ""
    artist_verified: bool = False
    album_name: str = ""
    duration_sec: Optional[int] = None
    is_streamable: bool = False
    is_stream_gated: bool = False
    is_available: bool = True
    access_stream: Optional[bool] = None
    stream_url: Optional[str] = None
    preview_url: Optional[str] = None
    license_info: str = ""
    isrc: Optional[str] = None
    copyright_line: Optional[str] = None
    ddex_app: Optional[str] = None
    cover_original_title: Optional[str] = None
    cover_original_artist: Optional[str] = None
    is_remix: bool = False
    tags: str = ""
    genre: str = ""
    description: str = ""
    permalink: str = ""
    play_count: int = 0
    raw_meta: dict[str, Any] = field(default_factory=dict)


@dataclass
class ProviderSearchResult:
    provider: str
    query: str
    status: str  # OK, PENDING_CREDENTIALS, API_ERROR
    tracks: list[ProviderTrack] = field(default_factory=list)
    latency_ms: float = 0.0
    http_status: Optional[int] = None
    pages_fetched: int = 0
    duplicates_removed: int = 0
    from_cache: bool = False
    error_message: str = ""


@dataclass
class StreamValidationResult:
    stream_checked: bool = False
    stream_accessible: bool = False
    stream_http_status: Optional[int] = None
    stream_content_type: str = ""
    preview_checked: bool = False
    preview_accessible: bool = False
    preview_http_status: Optional[int] = None
    preview_content_type: str = ""
    validation_latency_ms: float = 0.0
    access_restriction_reason: str = ""
    error_message: str = ""


class TokenBucketRateLimiter:
    """Async rate limiter enforcing a maximum requests-per-second rate."""

    def __init__(self, rps: float) -> None:
        self._min_interval = 1.0 / max(rps, 0.1)
        self._lock = asyncio.Lock()
        self._last_time = 0.0

    async def acquire(self) -> None:
        async with self._lock:
            now = time.monotonic()
            wait_for = self._min_interval - (now - self._last_time)
            if wait_for > 0:
                await asyncio.sleep(wait_for)
            self._last_time = time.monotonic()


class AuditCache:
    """SQLite-backed persistent cache for API responses, stream checks, and resume state."""

    def __init__(self, db_path: str | Path) -> None:
        self.db_path = Path(db_path)
        self.db_path.parent.mkdir(parents=True, exist_ok=True)
        self._conn = sqlite3.connect(str(self.db_path), check_same_thread=False)
        self._lock = asyncio.Lock()
        self._init_schema()

    def _init_schema(self) -> None:
        cur = self._conn.cursor()
        cur.execute(
            """
            CREATE TABLE IF NOT EXISTS search_cache (
                provider TEXT NOT NULL,
                query_key TEXT NOT NULL,
                response_json TEXT NOT NULL,
                latency_ms REAL NOT NULL,
                http_status INTEGER,
                created_at REAL NOT NULL,
                PRIMARY KEY (provider, query_key)
            )
            """
        )
        cur.execute(
            """
            CREATE TABLE IF NOT EXISTS stream_cache (
                provider TEXT NOT NULL,
                track_id TEXT NOT NULL,
                validation_json TEXT NOT NULL,
                created_at REAL NOT NULL,
                PRIMARY KEY (provider, track_id)
            )
            """
        )
        cur.execute(
            """
            CREATE TABLE IF NOT EXISTS audit_results (
                song_id TEXT NOT NULL,
                provider TEXT NOT NULL,
                result_json TEXT NOT NULL,
                updated_at REAL NOT NULL,
                PRIMARY KEY (song_id, provider)
            )
            """
        )
        self._conn.commit()

    async def get_search(self, provider: str, query_key: str) -> Optional[dict[str, Any]]:
        async with self._lock:
            row = self._conn.execute(
                "SELECT response_json, latency_ms, http_status FROM search_cache WHERE provider=? AND query_key=?",
                (provider, query_key),
            ).fetchone()
            if not row:
                return None
            return {
                "data": json.loads(row[0]),
                "latency_ms": row[1],
                "http_status": row[2],
            }

    async def set_search(
        self,
        provider: str,
        query_key: str,
        data: dict[str, Any],
        latency_ms: float,
        http_status: Optional[int],
    ) -> None:
        async with self._lock:
            self._conn.execute(
                """
                INSERT OR REPLACE INTO search_cache (provider, query_key, response_json, latency_ms, http_status, created_at)
                VALUES (?, ?, ?, ?, ?, ?)
                """,
                (provider, query_key, json.dumps(data), latency_ms, http_status, time.time()),
            )
            self._conn.commit()

    async def get_stream_validation(self, provider: str, track_id: str) -> Optional[StreamValidationResult]:
        async with self._lock:
            row = self._conn.execute(
                "SELECT validation_json FROM stream_cache WHERE provider=? AND track_id=?",
                (provider, track_id),
            ).fetchone()
            if not row:
                return None
            return StreamValidationResult(**json.loads(row[0]))

    async def set_stream_validation(
        self, provider: str, track_id: str, result: StreamValidationResult
    ) -> None:
        async with self._lock:
            self._conn.execute(
                """
                INSERT OR REPLACE INTO stream_cache (provider, track_id, validation_json, created_at)
                VALUES (?, ?, ?, ?)
                """,
                (provider, track_id, json.dumps(asdict(result)), time.time()),
            )
            self._conn.commit()

    async def get_audit_result(self, song_id: str, provider: str) -> Optional[dict[str, Any]]:
        async with self._lock:
            row = self._conn.execute(
                "SELECT result_json FROM audit_results WHERE song_id=? AND provider=?",
                (song_id, provider),
            ).fetchone()
            return json.loads(row[0]) if row else None

    async def set_audit_result(self, song_id: str, provider: str, result: dict[str, Any]) -> None:
        async with self._lock:
            self._conn.execute(
                """
                INSERT OR REPLACE INTO audit_results (song_id, provider, result_json, updated_at)
                VALUES (?, ?, ?, ?)
                """,
                (song_id, provider, json.dumps(result), time.time()),
            )
            self._conn.commit()

    def close(self) -> None:
        self._conn.close()


def _parse_retry_after(header_val: Optional[str]) -> Optional[float]:
    if not header_val:
        return None
    try:
        return max(0.0, min(float(header_val), 60.0))
    except ValueError:
        return None


async def resilient_get_json(
    client: httpx.AsyncClient,
    rate_limiter: TokenBucketRateLimiter,
    url: str,
    params: dict[str, Any],
    max_retries: int = 4,
) -> tuple[dict[str, Any], float, int]:
    """Perform a rate-limited GET request with bounded exponential backoff and Retry-After support."""
    last_retry_after: Optional[float] = None
    start_total = time.perf_counter()

    try:
        async for attempt in AsyncRetrying(
            stop=stop_after_attempt(max_retries),
            wait=wait_exponential(multiplier=0.8, min=0.8, max=12.0),
            retry=retry_if_exception_type((RetryableHTTPError, httpx.TimeoutException, httpx.TransportError)),
            reraise=True,
        ):
            with attempt:
                if last_retry_after is not None:
                    await asyncio.sleep(last_retry_after)
                    last_retry_after = None

                await rate_limiter.acquire()
                t0 = time.perf_counter()
                resp = await client.get(url, params=params)
                latency_ms = (time.perf_counter() - t0) * 1000.0

                if resp.status_code == 429 or resp.status_code >= 500:
                    retry_after = _parse_retry_after(resp.headers.get("Retry-After"))
                    last_retry_after = retry_after
                    raise RetryableHTTPError(
                        resp.status_code,
                        f"HTTP {resp.status_code} from {url}",
                        retry_after=retry_after,
                    )

                resp.raise_for_status()
                return resp.json(), latency_ms, resp.status_code
    except RetryError as exc:
        elapsed = (time.perf_counter() - start_total) * 1000.0
        raise RuntimeError(f"Exhausted retries ({max_retries}) for {url} after {elapsed:.1f}ms") from exc
