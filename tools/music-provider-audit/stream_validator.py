"""Minimal, policy-compliant stream accessibility validator."""

from __future__ import annotations

import logging
import time
from typing import Optional

import httpx

from providers.base import (
    AuditCache,
    ProviderTrack,
    StreamValidationResult,
    TokenBucketRateLimiter,
)

logger = logging.getLogger("tunevya.stream_validator")


async def _probe_url(
    client: httpx.AsyncClient,
    rate_limiter: TokenBucketRateLimiter,
    url: str,
) -> tuple[bool, Optional[int], str, float, str]:
    """Probe a stream/preview URL using HEAD (or Range GET 0-1023 if HEAD is 405). Never downloads full audio."""
    await rate_limiter.acquire()
    t0 = time.perf_counter()
    try:
        resp = await client.head(url, follow_redirects=True)
        if resp.status_code == 405:
            await rate_limiter.acquire()
            resp = await client.get(url, headers={"Range": "bytes=0-1023"}, follow_redirects=True)
        latency_ms = (time.perf_counter() - t0) * 1000.0
        ctype = resp.headers.get("Content-Type", "")
        accessible = resp.status_code in (200, 206) and (
            "audio" in ctype.lower()
            or "mpegurl" in ctype.lower()
            or "octet-stream" in ctype.lower()
            or resp.status_code == 206
        )
        reason = ""
        if resp.status_code in (401, 403, 451):
            reason = f"HTTP {resp.status_code} access restricted"
        elif not accessible:
            reason = f"HTTP {resp.status_code} ({ctype or 'unknown content-type'})"
        return accessible, resp.status_code, ctype, round(latency_ms, 2), reason
    except Exception as exc:
        latency_ms = (time.perf_counter() - t0) * 1000.0
        err_msg = f"{type(exc).__name__}: {exc}" if str(exc) else type(exc).__name__
        return False, None, "", round(latency_ms, 2), err_msg


async def validate_track_stream(
    client: httpx.AsyncClient,
    rate_limiter: TokenBucketRateLimiter,
    cache: AuditCache,
    track: Optional[ProviderTrack],
    classification: str,
) -> StreamValidationResult:
    """Validate officially provided stream/preview URLs without downloading full songs."""
    if track is None or classification in ("NOT_FOUND", "API_ERROR", "PENDING_CREDENTIALS", "PENDING_COMMERCIAL_AGREEMENT"):
        return StreamValidationResult()

    cached = await cache.get_stream_validation(track.provider, track.track_id)
    if cached is not None:
        return cached

    result = StreamValidationResult()
    total_lat = 0.0
    reasons: list[str] = []

    if track.stream_url and not track.is_stream_gated and track.is_available:
        ok, status, ctype, lat, reason = await _probe_url(client, rate_limiter, track.stream_url)
        result.stream_checked = True
        result.stream_accessible = ok
        result.stream_http_status = status
        result.stream_content_type = ctype
        total_lat += lat
        if reason:
            reasons.append(f"stream: {reason}")
    elif track.is_stream_gated or not track.is_available:
        reasons.append("stream gated or unavailable per provider metadata")

    if track.preview_url:
        ok, status, ctype, lat, reason = await _probe_url(client, rate_limiter, track.preview_url)
        result.preview_checked = True
        result.preview_accessible = ok
        result.preview_http_status = status
        result.preview_content_type = ctype
        total_lat += lat
        if reason:
            reasons.append(f"preview: {reason}")

    result.validation_latency_ms = round(total_lat, 2)
    result.access_restriction_reason = "; ".join(reasons)

    await cache.set_stream_validation(track.provider, track.track_id, result)
    return result
