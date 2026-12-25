package echo.music.iad1tya.playback

/** Pure weak-network policy shared by stream selection and preloading. */
object PlaybackNetworkPolicy {
  const val CONSTRAINED_MAX_AUDIO_BITRATE = 128_000
  const val PRELOAD_BYTES = 512 * 1024L

  fun isBitrateAllowed(bitrate: Int, constrained: Boolean): Boolean =
    !constrained || bitrate <= CONSTRAINED_MAX_AUDIO_BITRATE

  fun preloadItemLimit(userLimit: Int, dataSaverEnabled: Boolean): Int =
    if (dataSaverEnabled) 1 else userLimit.coerceIn(1, 3)

  fun shouldPreloadLyrics(userEnabled: Boolean, dataSaverEnabled: Boolean): Boolean =
    userEnabled && !dataSaverEnabled
}
