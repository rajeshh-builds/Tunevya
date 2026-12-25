package echo.music.iad1tya.playback

import androidx.media3.common.Player
import java.lang.reflect.Proxy
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicReference
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Test

class SleepTimerTest {
  @Test
  fun cancellingFadeRestoresVolumeWithoutPausing() = runBlocking {
    val volume = AtomicReference(0.72f)
    val paused = AtomicBoolean(false)
    val player = playerProxy(volume, paused)
    val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    val timer = SleepTimer(scope, player, fadeDurationMs = 500, fadeSteps = 10)

    timer.start(0)
    delay(120)
    timer.clear()
    delay(80)

    assertEquals(0.72f, volume.get(), 0.001f)
    assertFalse(paused.get())
    scope.cancel()
  }

  private fun playerProxy(
    volume: AtomicReference<Float>,
    paused: AtomicBoolean,
  ): Player =
    Proxy.newProxyInstance(Player::class.java.classLoader, arrayOf(Player::class.java)) { _, method, args ->
      when (method.name) {
        "getVolume" -> volume.get()
        "setVolume" -> {
          volume.set(args?.first() as Float)
          Unit
        }
        "pause" -> {
          paused.set(true)
          Unit
        }
        else -> defaultValue(method.returnType)
      }
    } as Player

  private fun defaultValue(type: Class<*>): Any? =
    when (type) {
      java.lang.Boolean.TYPE -> false
      java.lang.Integer.TYPE -> 0
      java.lang.Long.TYPE -> 0L
      java.lang.Float.TYPE -> 0f
      java.lang.Double.TYPE -> 0.0
      java.lang.Short.TYPE -> 0.toShort()
      java.lang.Byte.TYPE -> 0.toByte()
      java.lang.Character.TYPE -> 0.toChar()
      else -> null
    }
}