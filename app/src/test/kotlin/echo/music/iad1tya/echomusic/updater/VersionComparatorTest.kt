package echo.music.iad1tya.echomusic.updater

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class VersionComparatorTest {
  @Test fun newerStableVersionIsAccepted() = assertTrue(isNewerVersion("v1.5.9", "1.5.8"))

  @Test fun olderVersionIsRejected() = assertFalse(isNewerVersion("v1.5.7", "1.5.8"))

  @Test fun malformedVersionIsRejected() = assertFalse(isNewerVersion("release-latest", "1.5.8"))

  @Test fun stableReplacesSameNumberBeta() = assertTrue(isNewerVersion("v1.5.8", "b1.5.8"))

  @Test fun sameStableVersionIsRejected() = assertFalse(isNewerVersion("v1.5.8", "1.5.8"))
}