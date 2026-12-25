package echo.music.iad1tya.onboarding

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class OnboardingInstallPolicyTest {
  @Test
  fun `preference first run always shows onboarding`() {
    assertTrue(
      OnboardingInstallPolicy.shouldShow(
        preferenceSaysFirstRun = true,
        completionMarkerExists = false,
        firstInstallTimeMs = 10_000L,
        lastUpdateTimeMs = 30_000L,
      )
    )
  }

  @Test
  fun `restored preference cannot skip onboarding on fresh install`() {
    assertTrue(
      OnboardingInstallPolicy.shouldShow(
        preferenceSaysFirstRun = false,
        completionMarkerExists = false,
        firstInstallTimeMs = 10_000L,
        lastUpdateTimeMs = 12_000L,
      )
    )
  }

  @Test
  fun `completed installation does not repeat onboarding`() {
    assertFalse(
      OnboardingInstallPolicy.shouldShow(
        preferenceSaysFirstRun = false,
        completionMarkerExists = true,
        firstInstallTimeMs = 10_000L,
        lastUpdateTimeMs = 12_000L,
      )
    )
  }

  @Test
  fun `existing upgraded user gets migration marker instead of onboarding`() {
    assertTrue(
      OnboardingInstallPolicy.shouldSeedMigrationMarker(
        preferenceSaysFirstRun = false,
        completionMarkerExists = false,
        firstInstallTimeMs = 10_000L,
        lastUpdateTimeMs = 100_000L,
      )
    )
    assertFalse(
      OnboardingInstallPolicy.shouldShow(
        preferenceSaysFirstRun = false,
        completionMarkerExists = false,
        firstInstallTimeMs = 10_000L,
        lastUpdateTimeMs = 100_000L,
      )
    )
  }

  @Test
  fun `debug QA force shows onboarding without changing install classification`() {
    assertTrue(
      OnboardingInstallPolicy.shouldShow(
        preferenceSaysFirstRun = false,
        completionMarkerExists = true,
        firstInstallTimeMs = 10_000L,
        lastUpdateTimeMs = 100_000L,
        forceForDebugQa = true,
      )
    )
  }
}
