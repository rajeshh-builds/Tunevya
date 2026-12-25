package echo.music.iad1tya.playback

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PlaybackNetworkPolicyTest {
  @Test
  fun `data saver limits background competition`() {
    assertEquals(1, PlaybackNetworkPolicy.preloadItemLimit(userLimit = 10, dataSaverEnabled = true))
    assertFalse(PlaybackNetworkPolicy.shouldPreloadLyrics(userEnabled = true, dataSaverEnabled = true))
  }

  @Test
  fun `normal mode bounds preloading to three tracks`() {
    assertEquals(3, PlaybackNetworkPolicy.preloadItemLimit(userLimit = 10, dataSaverEnabled = false))
    assertTrue(PlaybackNetworkPolicy.shouldPreloadLyrics(userEnabled = true, dataSaverEnabled = false))
  }

  @Test
  fun `constrained network caps high bitrate formats`() {
    assertTrue(PlaybackNetworkPolicy.isBitrateAllowed(128_000, constrained = true))
    assertFalse(PlaybackNetworkPolicy.isBitrateAllowed(256_000, constrained = true))
    assertTrue(PlaybackNetworkPolicy.isBitrateAllowed(256_000, constrained = false))
  }
}
