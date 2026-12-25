package echo.music.iad1tya.playback

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import kotlin.time.Duration.Companion.minutes
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

class SleepTimer(
  private val scope: CoroutineScope,
  var player: Player,
  private val fadeDurationMs: Long = 3000L,
  private val fadeSteps: Int = 30,
) : Player.Listener {
  private var sleepTimerJob: Job? = null
  var triggerTime by mutableLongStateOf(-1L)
    private set

  var pauseWhenSongEnd by mutableStateOf(false)
    private set

  val isActive: Boolean
    get() = triggerTime != -1L || pauseWhenSongEnd

  fun start(minute: Int) {
    sleepTimerJob?.cancel()
    sleepTimerJob = null
    if (minute == -1) {
      pauseWhenSongEnd = true
      triggerTime = -1L
    } else {
      pauseWhenSongEnd = false
      triggerTime = System.currentTimeMillis() + minute.minutes.inWholeMilliseconds
      sleepTimerJob =
        scope.launch {
          val delayTime = triggerTime - System.currentTimeMillis()
          if (delayTime > 0) {
            delay(delayTime)
          }
          fadeOutAndPause()
          triggerTime = -1L
        }
    }
  }

  private suspend fun fadeOutAndPause() {
    val initialVolume = player.volume
    val steps = fadeSteps.coerceAtLeast(1)
    val stepDelay = fadeDurationMs.coerceAtLeast(steps.toLong()) / steps
    try {
      for (i in steps downTo 1) {
        player.volume = initialVolume * (i.toFloat() / steps)
        delay(stepDelay)
      }
      player.pause()
    } finally {
      // Cancellation can happen while a fade is running. Always restore the user's
      // original volume, but do not pause if the coroutine was cancelled.
      player.volume = initialVolume
    }
  }

  fun notifySongTransition() {
    if (pauseWhenSongEnd) {
      pauseWhenSongEnd = false
      sleepTimerJob = scope.launch { fadeOutAndPause() }
    }
  }

  fun clear() {
    sleepTimerJob?.cancel()
    sleepTimerJob = null
    pauseWhenSongEnd = false
    triggerTime = -1L
  }

  override fun onMediaItemTransition(
    mediaItem: MediaItem?,
    reason: Int,
  ) {
    if (pauseWhenSongEnd) {
      pauseWhenSongEnd = false
      sleepTimerJob = scope.launch { fadeOutAndPause() }
    }
  }

  override fun onPlaybackStateChanged(
    @Player.State playbackState: Int,
  ) {
    if (playbackState == Player.STATE_ENDED && pauseWhenSongEnd) {
      pauseWhenSongEnd = false
      sleepTimerJob = scope.launch { fadeOutAndPause() }
    }
  }
}
