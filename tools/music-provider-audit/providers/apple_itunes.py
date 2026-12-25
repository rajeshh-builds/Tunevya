"""Apple iTunes Search API (India storefront) provider for official catalog coverage & 30s preview."""

from __future__ import annotations

import logging
from typing import Any

import httpx

from .base import (
    AuditCache,
    AuditConfig,
    ProviderSearchResult,
    ProviderTrack,
    SongQuery,
    TokenBucketRateLimiter,
    resilient_get_json,
)

logger = logging.getLogger("tunevya.apple_itunes")


class AppleItunesPublicProvider:
    """Measures official Apple Music India catalog coverage via public iTunes Search API (30s preview only)."""

    name = "apple_itunes_public"
    base_url = "https://itunes.apple.com/search"

    def __init__(
        self,
        config: AuditConfig,
        client: httpx.AsyncClient,
        rate_limiter: TokenBucketRateLimiter,
        cache: AuditCache,
    ) -> None:
        self.config = config
        self.client = client
        self.rate_limiter = rate_limiter
        self.cache = cache

    def _parse_track(self, item: dict[str, Any]) -> ProviderTrack:
        dur_ms = item.get("trackTimeMillis")
        duration_sec = int(round(dur_ms / 1000.0)) if dur_ms is not None else None
        preview_url = item.get("previewUrl")
        return ProviderTrack(
            provider=self.name,
            track_id=str(item.get("trackId") or ""),
            title=str(item.get("trackName") or ""),
            artist_name=str(item.get("artistName") or ""),
            artist_handle=str(item.get("artistId") or ""),
            artist_verified=True,  # Official Apple iTunes / Apple Music India catalog
            album_name=str(item.get("collectionName") or ""),
            duration_sec=duration_sec,
            is_streamable=False,  # Public iTunes Search API provides 30s preview only, not full-length stream
            is_stream_gated=False,
            is_available=bool(item.get("isStreamable", True)),
            access_stream=None,
            stream_url=None,
            preview_url=preview_url,
            license_info="Apple iTunes Search Public Preview (30s AAC; full-length requires MusicKit + user subscription)",
            isrc=None,
            copyright_line="Official Apple Music India Catalog",
            ddex_app="apple_itunes_catalog",
            genre=str(item.get("primaryGenreName") or ""),
            permalink=str(item.get("trackViewUrl") or ""),
        )

    async def _fetch_query(self, query_text: str) -> tuple[list[dict[str, Any]], float, int, bool]:
        cache_key = f"in_search:{query_text}:l{self.config.page_size}"
        cached = await self.cache.get_search(self.name, cache_key)
        if cached is not None:
            payload = cached["data"]
            return (
                payload.get("items", []),
                float(cached["latency_ms"]),
                int(cached["http_status"] or 200),
                True,
            )

        params = {
            "term": query_text,
            "country": "IN",
            "media": "music",
            "entity": "song",
            "limit": self.config.page_size,
        }
        data, latency_ms, status_code = await resilient_get_json(
            self.client,
            self.rate_limiter,
            self.base_url,
            params=params,
            max_retries=self.config.max_retries,
        )
        items = data.get("results") or []
        await self.cache.set_search(
            self.name,
            cache_key,
            {"items": items},
            latency_ms,
            status_code,
        )
        return items, latency_ms, status_code, False

    async def search_song(self, song: SongQuery) -> ProviderSearchResult:
        primary_artist = song.artist.split("&")[0].strip()
        primary_query = f"{song.title} {primary_artist}".strip()
        try:
            items, latency_ms, status_code, from_cache = await self._fetch_query(primary_query)
            if not items:
                fb_items, fb_lat, fb_code, fb_cached = await self._fetch_query(song.title)
                items = fb_items
                latency_ms = (latency_ms + fb_lat) / 2.0
                status_code = fb_code
                from_cache = from_cache and fb_cached

            seen_ids: set[str] = set()
            tracks: list[ProviderTrack] = []
            dups = 0
            for raw in items:
                tr = self._parse_track(raw)
                if not tr.track_id:
                    continue
                if tr.track_id in seen_ids:
                    dups += 1
                    continue
                seen_ids.add(tr.track_id)
                tracks.append(tr)

            return ProviderSearchResult(
                provider=self.name,
                query=primary_query,
                status="OK",
                tracks=tracks,
                latency_ms=round(latency_ms, 2),
                http_status=status_code,
                pages_fetched=1,
                duplicates_removed=dups,
                from_cache=from_cache,
            )
        except Exception as exc:
            logger.error("Apple iTunes search failed for %s (%s): %s", song.id, primary_query, exc)
            return ProviderSearchResult(
                provider=self.name,
                query=primary_query,
                status="API_ERROR",
                error_message=str(exc),
            )
