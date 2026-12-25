package echo.music.iad1tya.recommendation

/** A scored recommendation candidate with only the metadata needed for ranking. */
data class RecommendationCandidate<T>(
  val item: T,
  val id: String,
  val artistIds: Set<String>,
  val affinity: Double,
  val sourcePriority: Double,
  val recency: Double,
)

/**
 * Deterministic, explainable recommendation ranking.
 *
 * The ranker removes duplicate tracks, combines taste/source/freshness signals, and applies an
 * artist cap before filling any remaining slots. A tiny stable id-based tie breaker prevents the
 * home feed from jumping around on every recomposition while still avoiding alphabetical bias.
 */
object RecommendationRanker {
  fun <T> rank(
    candidates: List<RecommendationCandidate<T>>,
    limit: Int,
    maxPerArtist: Int = 2,
  ): List<T> {
    if (limit <= 0 || candidates.isEmpty()) return emptyList()

    val scored =
      candidates
        .groupBy { it.id }
        .mapNotNull { (_, duplicates) -> duplicates.maxByOrNull(::score) }
        .sortedWith(compareByDescending<RecommendationCandidate<T>>(::score).thenBy { it.id })

    val selected = mutableListOf<RecommendationCandidate<T>>()
    val artistCounts = mutableMapOf<String, Int>()

    for (candidate in scored) {
      if (selected.size >= limit) break
      val knownArtists = candidate.artistIds.filter { it.isNotBlank() }
      val exceedsCap =
        knownArtists.isNotEmpty() &&
          knownArtists.all { artistId -> (artistCounts[artistId] ?: 0) >= maxPerArtist }
      if (exceedsCap) continue

      selected += candidate
      knownArtists.forEach { artistId -> artistCounts[artistId] = (artistCounts[artistId] ?: 0) + 1 }
    }

    if (selected.size < limit) {
      val selectedIds = selected.mapTo(mutableSetOf()) { it.id }
      scored.asSequence().filterNot { it.id in selectedIds }.take(limit - selected.size).forEach {
        selected += it
      }
    }

    return selected.take(limit).map { it.item }
  }

  private fun <T> score(candidate: RecommendationCandidate<T>): Double {
    val stableTieBreaker = ((candidate.id.hashCode().toLong() and 0xffffL) / 65535.0) * 0.01
    return candidate.affinity.coerceIn(0.0, 1.0) * 0.60 +
      candidate.sourcePriority.coerceIn(0.0, 1.0) * 0.25 +
      candidate.recency.coerceIn(0.0, 1.0) * 0.15 +
      stableTieBreaker
  }
}
