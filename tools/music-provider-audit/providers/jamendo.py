"""Jamendo API v3.0 provider integration (credential-gated)."""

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

logger = logging.getLogger("tunevya.jamendo")


class JamendoProvider:
    name = "jamendo"
    base_url = "https://api.jamendo.com/v3.0/tracks/"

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

    @property
    def is_configured(self) -> bool:
        return bool(self.config.jamendo_client_id)

    def _parse_track(self, item: dict[str, Any]) -> ProviderTrack:
        license_url = str(item.get("license_ccurl") or "")
        audio_url = item.get("audio")
        return ProviderTrack(
            provider=self.name,
            track_id=str(item.get("id") or ""),
            title=str(item.get("name") or ""),
            artist_name=str(item.get("artist_name") or ""),
            artist_handle=str(item.get("artist_idstr") or ""),
            artist_verified=True,  # Jamendo hosts direct creator/CC-licensed uploads
            album_name=str(item.get("album_name") or ""),
            duration_sec=int(item["duration"]) if item.get("duration") is not None else None,
            is_streamable=bool(audio_url),
            is_stream_gated=False,
            is_available=bool(item.get("audiodownload_allowed", True) or audio_url),
            access_stream=bool(audio_url),
            stream_url=audio_url,
            preview_url=None,
            license_info=license_url or "Creative Commons (Jamendo)",
            permalink=str(item.get("shareurl") or ""),
            tags=str((item.get("musicinfo") or {}).get("tags", {}).get("genres", "")),
        )

    async def search_song(self, song: SongQuery) -> ProviderSearchResult:
        primary_artist = song.artist.split("&")[0].strip()
        query_text = f"{song.title} {primary_artist}".strip()

        if not self.is_configured:
            return ProviderSearchResult(
                provider=self.name,
                query=query_text,
                status="PENDING_CREDENTIALS",
                error_message="JAMENDO_CLIENT_ID not set; Jamendo testing marked as pending.",
            )

        cache_key = f"search:{query_text}:p{self.config.max_pages}:s{self.config.page_size}"
        try:
            cached = await self.cache.get_search(self.name, cache_key)
            if cached is not None:
                payload = cached["data"]
                items = payload.get("items", [])
                latency_ms = float(cached["latency_ms"])
                status_code = int(cached["http_status"] or 200)
                pages_fetched = int(payload.get("pages_fetched", 1))
                from_cache = True
            else:
                items = []
                total_latency = 0.0
                status_code = 200
                pages_fetched = 0
                from_cache = False

                for page in range(self.config.max_pages):
                    offset = page * self.config.page_size
                    params = {
                        "client_id": self.config.jamendo_client_id,
                        "format": "json",
                        "limit": self.config.page_size,
                        "offset": offset,
                        "search": query_text,
                        "include": "licenses+musicinfo",
                        "audioformat": "mp32",
                    }
                    data, lat, code = await resilient_get_json(
                        self.client,
                        self.rate_limiter,
                        self.base_url,
                        params=params,
                        max_retries=self.config.max_retries,
                    )
                    pages_fetched += 1
                    total_latency += lat
                    status_code = code
                    batch = data.get("results") or []
                    items.extend(batch)
                    if len(batch) < self.config.page_size:
                        break

                latency_ms = total_latency / max(pages_fetched, 1)
                await self.cache.set_search(
                    self.name,
                    cache_key,
                    {"items": items, "pages_fetched": pages_fetched},
                    latency_ms,
                    status_code,
                )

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
                query=query_text,
                status="OK",
                tracks=tracks,
                latency_ms=round(latency_ms, 2),
                http_status=status_code,
                pages_fetched=pages_fetched,
                duplicates_removed=duplicates_removed,
                from_cache=from_cache,
            )
        except Exception as exc:
            logger.error("Jamendo search failed for %s (%s): %s", song.id, query_text, exc)
            return ProviderSearchResult(
                provider=self.name,
                query=query_text,
                status="API_ERROR",
                error_message=str(exc),
            )
