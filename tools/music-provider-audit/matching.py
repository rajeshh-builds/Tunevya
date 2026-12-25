"""Intelligent metadata matching and legal/provenance classification for Tunevya."""

from __future__ import annotations

import re
import unicodedata
from dataclasses import dataclass
from typing import Optional

from rapidfuzz import fuzz

from providers.base import ProviderSearchResult, ProviderTrack, SongQuery

DERIVATIVE_KEYWORDS = (
    "remix",
    "cover",
    "lofi",
    "lo-fi",
    "slowed",
    "reverb",
    "sped up",
    "speed up",
    "karaoke",
    "instrumental",
    "8d audio",
    "8d ",
    "mashup",
    "tribute",
    "bootleg",
    "rework",
    "nightcore",
    "piano version",
    "guitar cover",
    "acoustic cover",
    "unplugged cover",
    "dj ",
    "flip",
)

NOISE_PATTERNS = [
    r"\(official\s*(music\s*)?(video|audio|lyric\s*video|lyrical)\)",
    r"\[official\s*(music\s*)?(video|audio|lyric\s*video|lyrical)\]",
    r"\(full\s*(song|video|audio)\)",
    r"\[full\s*(song|video|audio)\]",
    r"\b(4k|hd|hq|lyrical|lyric\s*video|audio\s*only)\b",
]


def normalize_text(text: str) -> str:
    if not text:
        return ""
    s = unicodedata.normalize("NFKC", text).lower().strip()
    for pat in NOISE_PATTERNS:
        s = re.sub(pat, " ", s, flags=re.IGNORECASE)
    # Replace underscores and non-word punctuation with spaces
    s = s.replace("_", " ")
    s = re.sub(r"[^\w\s]", " ", s, flags=re.UNICODE)
    s = re.sub(r"\s+", " ", s).strip()
    return s


def has_derivative_indicator(track: ProviderTrack) -> tuple[bool, str]:
    if track.is_remix:
        return True, "remix_of metadata present"
    if track.cover_original_title or track.cover_original_artist:
        return True, "cover_original metadata present"

    haystack = f" {normalize_text(track.title)} {normalize_text(track.tags)} {normalize_text(track.genre)} "
    for kw in DERIVATIVE_KEYWORDS:
        if kw in haystack:
            return True, f"derivative keyword '{kw.strip()}'"
    return False, ""


def assess_licensing(track: ProviderTrack) -> tuple[bool, str]:
    """Assess whether the track has verifiable rights/provenance metadata for full-length streaming."""
    if track.provider == "apple_itunes_public":
        return False, "OFFICIAL_CATALOG_PREVIEW_ONLY (requires MusicKit + subscriber)"
    if track.provider == "jamendo" and "creativecommons.org" in track.license_info.lower():
        return True, "CC_LICENSED_CATALOG"

    signals: list[str] = []
    if track.isrc:
        signals.append("ISRC")
    if track.ddex_app:
        signals.append("DDEX")
    if track.copyright_line:
        signals.append("COPYRIGHT_LINE")
    if track.artist_verified:
        signals.append("VERIFIED_ARTIST")

    if len(signals) >= 2 or ("DDEX" in signals) or ("ISRC" in signals and "VERIFIED_ARTIST" in signals):
        return True, f"PROVENANCE_VERIFIED ({'+'.join(signals)})"
    if signals:
        return False, f"PARTIAL_PROVENANCE ({'+'.join(signals)})"
    return False, "UNVERIFIED_USER_UPLOAD"


@dataclass
class MatchEvaluation:
    classification: str
    best_track: Optional[ProviderTrack]
    composite_score: float
    title_score: float
    artist_score: float
    album_score: float
    duration_diff_sec: Optional[int]
    licensing_verified: bool
    licensing_status: str
    match_notes: str
    original_recording_matched: bool = False
    playback_support: str = "NONE"  # FULL_STREAM, PREVIEW_ONLY, RESTRICTED, NONE


def _score_candidate(song: SongQuery, track: ProviderTrack) -> tuple[float, float, float, float, Optional[int]]:
    norm_cand_title = normalize_text(track.title)
    norm_exp_title = normalize_text(song.title)
    norm_native_title = normalize_text(song.native_title)

    t_score = fuzz.token_set_ratio(norm_exp_title, norm_cand_title) if norm_exp_title and norm_cand_title else 0.0
    if norm_exp_title and norm_cand_title:
        # Handle concatenated words like "ButtaBomma" vs "Butta Bomma"
        spaceless_exp = norm_exp_title.replace(" ", "")
        spaceless_cand = norm_cand_title.replace(" ", "")
        if len(spaceless_exp) >= 5 and spaceless_exp in spaceless_cand:
            t_score = max(t_score, 95.0)
    if norm_native_title and norm_native_title != norm_exp_title and norm_cand_title:
        native_score = fuzz.token_set_ratio(norm_native_title, norm_cand_title)
        t_score = max(t_score, native_score)

    # Artist scoring across multiple expected artists
    exp_artists = [normalize_text(a) for a in re.split(r"[&,]", song.artist) if normalize_text(a)]
    cand_artist = normalize_text(track.artist_name)
    cand_handle = normalize_text(track.artist_handle)
    cand_title_desc = f"{norm_cand_title} {normalize_text(track.description)}"

    a_score = 0.0
    for ea in exp_artists:
        if cand_artist:
            a_score = max(a_score, fuzz.token_set_ratio(ea, cand_artist))
        if cand_handle:
            a_score = max(a_score, fuzz.token_set_ratio(ea, cand_handle))
        if ea and ea in cand_title_desc:
            a_score = max(a_score, 78.0)

    # Album / film scoring
    norm_album = normalize_text(song.album_or_film)
    album_haystack = " ".join(
        filter(
            None,
            [
                normalize_text(track.album_name),
                norm_cand_title,
                normalize_text(track.tags),
                normalize_text(track.description),
            ],
        )
    )
    alb_score = 0.0
    if norm_album and album_haystack:
        if norm_album in album_haystack:
            alb_score = 100.0
        else:
            alb_score = fuzz.partial_ratio(norm_album, album_haystack)

    # Duration comparison
    dur_diff: Optional[int] = None
    dur_bonus = 0.0
    if track.duration_sec is not None and song.expected_duration_sec > 0:
        dur_diff = abs(track.duration_sec - song.expected_duration_sec)
        if dur_diff <= 5:
            dur_bonus = 10.0
        elif dur_diff <= 15:
            dur_bonus = 5.0
        elif dur_diff > 60:
            dur_bonus = -10.0

    composite = (0.55 * t_score) + (0.25 * a_score) + (0.15 * alb_score) + dur_bonus
    return round(composite, 2), round(t_score, 2), round(a_score, 2), round(alb_score, 2), dur_diff


def evaluate_search_result(song: SongQuery, search_res: ProviderSearchResult) -> MatchEvaluation:
    if search_res.status in ("PENDING_CREDENTIALS", "PENDING_COMMERCIAL_AGREEMENT"):
        return MatchEvaluation(
            classification=search_res.status,
            best_track=None,
            composite_score=0.0,
            title_score=0.0,
            artist_score=0.0,
            album_score=0.0,
            duration_diff_sec=None,
            licensing_verified=False,
            licensing_status=search_res.status,
            match_notes=search_res.error_message,
            original_recording_matched=False,
            playback_support="NONE",
        )

    if search_res.status == "API_ERROR":
        return MatchEvaluation(
            classification="API_ERROR",
            best_track=None,
            composite_score=0.0,
            title_score=0.0,
            artist_score=0.0,
            album_score=0.0,
            duration_diff_sec=None,
            licensing_verified=False,
            licensing_status="API_ERROR",
            match_notes=search_res.error_message,
        )

    if not search_res.tracks:
        return MatchEvaluation(
            classification="NOT_FOUND",
            best_track=None,
            composite_score=0.0,
            title_score=0.0,
            artist_score=0.0,
            album_score=0.0,
            duration_diff_sec=None,
            licensing_verified=False,
            licensing_status="NO_MATCH",
            match_notes="Zero candidates returned by provider search.",
        )

    scored = [(_score_candidate(song, tr), tr) for tr in search_res.tracks]
    scored.sort(key=lambda pair: pair[0][0], reverse=True)
    (comp, t_score, a_score, alb_score, dur_diff), best = scored[0]

    # Minimum relevance gate: avoid matching completely unrelated tracks
    if t_score < 58.0 or comp < 42.0:
        return MatchEvaluation(
            classification="NOT_FOUND",
            best_track=best,
            composite_score=comp,
            title_score=t_score,
            artist_score=a_score,
            album_score=alb_score,
            duration_diff_sec=dur_diff,
            licensing_verified=False,
            licensing_status="NO_RELEVANT_MATCH",
            match_notes=f"Best candidate '{best.title}' below relevance threshold (title={t_score}, comp={comp}).",
        )

    lic_verified, lic_status = assess_licensing(best)
    is_deriv, deriv_reason = has_derivative_indicator(best)

    # Access restriction / preview checks
    if best.is_stream_gated or not best.is_available or (best.access_stream is False):
        return MatchEvaluation(
            classification="ACCESS_RESTRICTED",
            best_track=best,
            composite_score=comp,
            title_score=t_score,
            artist_score=a_score,
            album_score=alb_score,
            duration_diff_sec=dur_diff,
            licensing_verified=lic_verified,
            licensing_status=lic_status,
            match_notes=f"Stream gated or unavailable (gated={best.is_stream_gated}, avail={best.is_available}).",
        )

    if (not best.is_streamable or not best.stream_url) and best.preview_url:
        duration_ok = dur_diff is None or dur_diff <= 15
        is_orig = (not is_deriv) and (t_score >= 82.0) and (a_score >= 65.0) and duration_ok and (
            best.provider == "apple_itunes_public" or lic_verified
        )
        cls_out = "COVER_OR_REMIX" if is_deriv else "PREVIEW_ONLY"
        return MatchEvaluation(
            classification=cls_out,
            best_track=best,
            composite_score=comp,
            title_score=t_score,
            artist_score=a_score,
            album_score=alb_score,
            duration_diff_sec=dur_diff,
            licensing_verified=lic_verified,
            licensing_status=lic_status,
            match_notes=(
                f"Official catalog original matched ({best.album_name}); 30s preview only."
                if is_orig
                else "Full stream unavailable; preview URL provided."
            ),
            original_recording_matched=is_orig,
            playback_support="PREVIEW_ONLY",
        )

    if is_deriv:
        return MatchEvaluation(
            classification="COVER_OR_REMIX",
            best_track=best,
            composite_score=comp,
            title_score=t_score,
            artist_score=a_score,
            album_score=alb_score,
            duration_diff_sec=dur_diff,
            licensing_verified=lic_verified,
            licensing_status=lic_status,
            match_notes=f"Detected derivative work: {deriv_reason}.",
            original_recording_matched=False,
            playback_support="FULL_STREAM" if best.stream_url else "NONE",
        )

    duration_ok = dur_diff is None or dur_diff <= 12
    if t_score >= 85.0 and a_score >= 70.0 and duration_ok and lic_verified:
        return MatchEvaluation(
            classification="VERIFIED_ORIGINAL",
            best_track=best,
            composite_score=comp,
            title_score=t_score,
            artist_score=a_score,
            album_score=alb_score,
            duration_diff_sec=dur_diff,
            licensing_verified=True,
            licensing_status=lic_status,
            match_notes="Strong title/artist/duration match with verifiable provenance.",
            original_recording_matched=True,
            playback_support="FULL_STREAM" if best.stream_url else "NONE",
        )

    return MatchEvaluation(
        classification="POSSIBLE_MATCH",
        best_track=best,
        composite_score=comp,
        title_score=t_score,
        artist_score=a_score,
        album_score=alb_score,
        duration_diff_sec=dur_diff,
        licensing_verified=lic_verified,
        licensing_status=lic_status,
        match_notes=(
            f"Candidate matched metadata (title={t_score}, artist={a_score}, dur_diff={dur_diff}s) "
            f"but lacks verified original-recording rights ({lic_status})."
        ),
        original_recording_matched=False,
        playback_support="FULL_STREAM" if best.stream_url else "NONE",
    )
