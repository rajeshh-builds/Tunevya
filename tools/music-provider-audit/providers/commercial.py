"""Credential-gated and commercial-agreement-gated provider stubs."""

from __future__ import annotations

from .base import ProviderSearchResult, SongQuery


class PendingProvider:
    """Represents a legitimate provider requiring credentials or commercial licensing agreements."""

    def __init__(self, name: str, status: str, reason: str) -> None:
        self.name = name
        self.status = status
        self.reason = reason

    async def search_song(self, song: SongQuery) -> ProviderSearchResult:
        primary_artist = song.artist.split("&")[0].strip()
        return ProviderSearchResult(
            provider=self.name,
            query=f"{song.title} {primary_artist}".strip(),
            status=self.status,
            error_message=self.reason,
        )
