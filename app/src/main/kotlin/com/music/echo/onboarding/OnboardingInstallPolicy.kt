package echo.music.iad1tya.onboarding

import kotlin.math.abs

/**
 * Decides whether onboarding must be shown for this installation.
 *
 * The completion marker lives in noBackupFilesDir, so an Android cloud restore
 * cannot incorrectly skip onboarding on a genuinely fresh install.
 */
object OnboardingInstallPolicy {
  const val COMPLETION_MARKER = "mytunes_onboarding_completed_v2"
  private const val FRESH_INSTALL_WINDOW_MS = 5_000L

  fun isFreshInstall(firstInstallTimeMs: Long, lastUpdateTimeMs: Long): Boolean {
    if (firstInstallTimeMs <= 0L || lastUpdateTimeMs <= 0L) return false
    return abs(lastUpdateTimeMs - firstInstallTimeMs) <= FRESH_INSTALL_WINDOW_MS
  }

  fun shouldShow(
    preferenceSaysFirstRun: Boolean,
    completionMarkerExists: Boolean,
    firstInstallTimeMs: Long,
    lastUpdateTimeMs: Long,
    forceForDebugQa: Boolean = false,
  ): Boolean {
    if (forceForDebugQa) return true
    if (preferenceSaysFirstRun) return true
    return !completionMarkerExists && isFreshInstall(firstInstallTimeMs, lastUpdateTimeMs)
  }

  fun shouldSeedMigrationMarker(
    preferenceSaysFirstRun: Boolean,
    completionMarkerExists: Boolean,
    firstInstallTimeMs: Long,
    lastUpdateTimeMs: Long,
  ): Boolean {
    return !preferenceSaysFirstRun &&
      !completionMarkerExists &&
      !isFreshInstall(firstInstallTimeMs, lastUpdateTimeMs)
  }
}
