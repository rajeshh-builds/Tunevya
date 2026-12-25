package echo.music.iad1tya.recommendation

import org.junit.Assert.assertEquals
import org.junit.Test

class RecommendationRankerTest {
  @Test
  fun `higher affinity and source priority rank first`() {
    val candidates = listOf(
      candidate("low", "artist-a", affinity = 0.2, source = 0.2),
      candidate("high", "artist-b", affinity = 1.0, source = 1.0),
    )

    assertEquals(listOf("high", "low"), RecommendationRanker.rank(candidates, limit = 2))
  }

  @Test
  fun `deduplicates ids using strongest candidate`() {
    val candidates = listOf(
      candidate("song", "artist-a", affinity = 0.1, source = 0.1, item = "weak"),
      candidate("song", "artist-b", affinity = 0.9, source = 0.9, item = "strong"),
    )

    assertEquals(listOf("strong"), RecommendationRanker.rank(candidates, limit = 5))
  }

  @Test
  fun `artist cap improves diversity before fallback fill`() {
    val candidates = listOf(
      candidate("a1", "artist-a", 1.0, 1.0),
      candidate("a2", "artist-a", 0.95, 0.95),
      candidate("a3", "artist-a", 0.9, 0.9),
      candidate("b1", "artist-b", 0.7, 0.7),
    )

    val ranked = RecommendationRanker.rank(candidates, limit = 3, maxPerArtist = 2)

    assertEquals(listOf("a1", "a2", "b1"), ranked)
  }

  @Test
  fun `ranking is deterministic`() {
    val candidates = (1..20).map { candidate("song-$it", "artist-${it % 4}", 0.5, 0.5) }

    assertEquals(
      RecommendationRanker.rank(candidates, limit = 10),
      RecommendationRanker.rank(candidates.shuffled(), limit = 10),
    )
  }

  private fun candidate(
    id: String,
    artist: String,
    affinity: Double,
    source: Double,
    item: String = id,
  ) =
    RecommendationCandidate(
      item = item,
      id = id,
      artistIds = setOf(artist),
      affinity = affinity,
      sourcePriority = source,
      recency = 0.5,
    )
}
