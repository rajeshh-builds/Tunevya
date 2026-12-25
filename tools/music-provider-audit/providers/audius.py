"""Audius public REST API v1 provider integration."""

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

logger = logging.getLogger("tunevya.audius")


class AudiusProvider:
    name = "audius"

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
        user = item.get("user") or {}
        access = item.get("access") or {}
        stream_obj = item.get("stream") or {}
        preview_obj = item.get("preview") or {}
        remix_obj = item.get("remix_of") or {}
        remix_tracks = remix_obj.get("tracks") or []

        stream_url = stream_obj.get("url") if isinstance(stream_obj, dict) else None
        preview_url = preview_obj.get("url") if isinstance(preview_obj, dict) else None

        # Official fallback stream endpoint if track is marked streamable without inline URL
        track_id = str(item.get("id") or item.get("track_id") or "")
        if not stream_url and item.get("is_streamable") and track_id:
            stream_url = f"{self.config.audius_base_url}/v1/tracks/{track_id}/stream?app_name={self.config.audius_app_name}"

        return ProviderTrack(
            provider=self.name,
            track_id=track_id,
            title=str(item.get("title") or ""),
            artist_name=str(user.get("name") or ""),
            artist_handle=str(user.get("handle") or ""),
            artist_verified=bool(user.get("is_verified", False)),
            album_name="",
            duration_sec=int(item["duration"]) if item.get("duration") is not None else None,
            is_streamable=bool(item.get("is_streamable", False)),
            is_stream_gated=bool(item.get("is_stream_gated", False)),
            is_available=bool(item.get("is_available", True)),
            access_stream=access.get("stream") if isinstance(access, dict) else None,
            stream_url=stream_url,
            preview_url=preview_url,
            license_info=str(item.get("license") or ""),
            isrc=item.get("isrc"),
            copyright_line=item.get("copyright_line"),
            ddex_app=item.get("ddex_app"),
            cover_original_title=item.get("cover_original_song_title"),
            cover_original_artist=item.get("cover_original_artist"),
            is_remix=bool(remix_tracks),
            tags=str(item.get("tags") or ""),
            genre=str(item.get("genre") or ""),
            description=str(item.get("description") or ""),
            permalink=str(item.get("permalink") or ""),
            play_count=int(item.get("play_count") or 0),
            raw_meta={
                "ddex_release_ids": item.get("ddex_release_ids"),
                "producer_copyright_line": item.get("producer_copyright_line"),
                "rights_controller": item.get("rights_controller"),
                "is_original_available": item.get("is_original_available"),
            },
        )

    async def _fetch_query_pages(self, query_text: str) -> tuple[list[dict[str, Any]], float, int, int, bool]:
        cache_key = f"search:{query_text}:p{self.config.max_pages}:s{self.config.page_size}"
        cached = await self.cache.get_search(self.name, cache_key)
        if cached is not None:
            payload = cached["data"]
            return (
                payload.get("items", []),
                float(cached["latency_ms"]),
                int(cached["http_status"] or 200),
                int(payload.get("pages_fetched", 1)),
                True,
            )

        url = f"{self.config.audius_base_url}/v1/tracks/search"
        all_items: list[dict[str, Any]] = []
        total_latency = 0.0
        last_status = 200
        pages_fetched = 0

        for page in range(self.config.max_pages):
            offset = page * self.config.page_size
            params = {
                "query": query_text,
                "limit": self.config.page_size,
                "offset": offset,
                "app_name": self.config.audius_app_name,
            }
            data, latency_ms, status_code = await resilient_get_json(
                self.client,
                self.rate_limiter,
                url,
                params=params,
                max_retries=self.config.max_retries,
            )
            pages_fetched += 1
            total_latency += latency_ms
            last_status = status_code
            batch = data.get("data") or []
            all_items.extend(batch)
            if len(batch) < self.config.page_size:
                break

        avg_latency = total_latency / max(pages_fetched, 1)
        await self.cache.set_search(
            self.name,
            cache_key,
            {"items": all_items, "pages_fetched": pages_fetched},
            avg_latency,
            last_status,
        )
        return all_items, avg_latency, last_status, pages_fetched, False

    async def search_song(self, song: SongQuery) -> ProviderSearchResult:
        primary_artist = song.artist.split("&")[0].strip()
        primary_query = f"{song.title} {primary_artist}".strip()

        try:
            items, latency_ms, status_code, pages_fetched, from_cache = await self._fetch_query_pages(primary_query)

            # Fallback to title-only search if combined title+artist yielded 0 results
            if not items:
                fallback_items, fb_latency, fb_status, fb_pages, fb_cached = await self._fetch_query_pages(song.title)
                items = fallback_items
                latency_ms = (latency_ms + fb_latency) / 2.0
                status_code = fb_status
                pages_fetched += fb_pages
                from_cache = from_cache and fb_cached

            seen_ids: set[str] = set()
            tracks: list[ProviderTrack] = []
            duplicates_removed = 0
            for raw in items:
                track = self._parse_track(raw)
                if not track.track_id:
                    continue
                if track.track_id in seen_ids:
                    duplicates_removed += 1
                    continue
                seen_ids.add(track.track_id)
                tracks.append(track)

            return ProviderSearchResult(
                provider=self.name,
                query=primary_query,
                status="OK",
                tracks=tracks,
                latency_ms=round(latency_ms, 2),
                http_status=status_code,
                pages_fetched=pages_fetched,
                duplicates_removed=duplicates_removed,
                from_cache=from_cache,
            )
        except Exception as exc:
            logger.error("Audius search failed for %s (%s): %s", song.id, primary_query, exc)
            return ProviderSearchResult(
                provider=self.name,
                query=primary_query,
                status="API_ERROR",
                error_message=str(exc),
            )
