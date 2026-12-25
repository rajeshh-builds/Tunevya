package echo.music.iad1tya.ui.component

import android.os.SystemClock
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import echo.music.iad1tya.R
import echo.music.iad1tya.ui.theme.TunevyaDeepEvergreen
import echo.music.iad1tya.ui.theme.TunevyaEmeraldMint
import echo.music.iad1tya.ui.theme.TunevyaMidnightBlack
import echo.music.iad1tya.ui.theme.TunevyaMutedSlate
import echo.music.iad1tya.ui.theme.TunevyaSoftIvory
import kotlinx.coroutines.delay

/**
 * Tunevya — Emerald Rhythm branded splash screen.
 * Sequence:
 * 1. Midnight Black (#0A0E12) canvas
 * 2. Official TV monogram appears smoothly
 * 3. Subtle emerald waveform pulse radiates around the symbol
 * 4. "Tunevya" wordmark & "Every beat finds you." fade in
 * 5. Fast transition into the app (~1.8s total)
 */
@Composable
fun AnimatedSplashScreen(
  appName: String = "Tunevya",
  tagline: String = "Every beat finds you.",
  onSplashFinished: () -> Unit,
) {
  val symbolAlpha = remember { Animatable(0f) }
  val symbolScale = remember { Animatable(0.84f) }
  val wordmarkAlpha = remember { Animatable(0f) }
  val rootAlpha = remember { Animatable(1f) }

  val infiniteTransition = rememberInfiniteTransition(label = "TunevyaSplashPulse")
  val pulse by
    infiniteTransition.animateFloat(
      initialValue = 0.92f,
      targetValue = 1.08f,
      animationSpec =
        infiniteRepeatable(
          animation = tween(1200, easing = FastOutSlowInEasing),
          repeatMode = RepeatMode.Reverse,
        ),
      label = "EmeraldPulse",
    )

  LaunchedEffect(Unit) {
    val startedAt = SystemClock.elapsedRealtime()
    symbolAlpha.animateTo(1f, tween(380, easing = FastOutSlowInEasing))
    symbolScale.animateTo(1f, tween(420, easing = FastOutSlowInEasing))
    wordmarkAlpha.animateTo(1f, tween(320, easing = FastOutSlowInEasing))
    val remaining = 1550L - (SystemClock.elapsedRealtime() - startedAt)
    if (remaining > 0L) delay(remaining)
    rootAlpha.animateTo(0f, tween(250, easing = FastOutSlowInEasing))
    onSplashFinished()
  }

  Box(
    modifier =
      Modifier.fillMaxSize()
        .background(TunevyaMidnightBlack)
        .graphicsLayer { alpha = rootAlpha.value },
    contentAlignment = Alignment.Center,
  ) {
    // Subtle Emerald ambient glow behind monogram
    Box(
      modifier =
        Modifier.size(280.dp)
          .scale(pulse * symbolScale.value)
          .alpha(symbolAlpha.value * 0.42f)
          .background(
            brush =
              Brush.radialGradient(
                colors =
                  listOf(
                    TunevyaEmeraldMint.copy(alpha = 0.34f),
                    TunevyaDeepEvergreen.copy(alpha = 0.22f),
                    Color.Transparent,
                  )
              ),
            shape = CircleShape,
          )
    )

    Column(
      horizontalAlignment = Alignment.CenterHorizontally,
      verticalArrangement = Arrangement.Center,
    ) {
      // Crisp Tunevya TV monogram inside subtle emerald glass ring
      Box(
        contentAlignment = Alignment.Center,
        modifier =
          Modifier.size(132.dp)
            .graphicsLayer {
              alpha = symbolAlpha.value
              scaleX = symbolScale.value
              scaleY = symbolScale.value
            }
            .clip(CircleShape)
            .background(
              Brush.verticalGradient(
                listOf(TunevyaDeepEvergreen.copy(alpha = 0.45f), TunevyaMidnightBlack.copy(alpha = 0.9f))
              )
            )
            .border(
              width = 1.5.dp,
              brush =
                Brush.linearGradient(
                  listOf(TunevyaEmeraldMint.copy(alpha = 0.7f), TunevyaDeepEvergreen.copy(alpha = 0.4f))
                ),
              shape = CircleShape,
            ),
      ) {
        Image(
          painter = painterResource(id = R.drawable.ic_tunevya_logo),
          contentDescription = "Tunevya Logo",
          modifier = Modifier.size(86.dp),
        )
      }

      Spacer(modifier = Modifier.height(24.dp))

      Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier.graphicsLayer { alpha = wordmarkAlpha.value },
      ) {
        Text(
          text = appName,
          style = MaterialTheme.typography.headlineMedium,
          fontWeight = FontWeight.Bold,
          color = TunevyaSoftIvory,
          letterSpacing = (-0.5).sp,
        )
        Spacer(modifier = Modifier.height(6.dp))
        Text(
          text = tagline,
          style = MaterialTheme.typography.bodyMedium,
          color = TunevyaMutedSlate,
          letterSpacing = 0.4.sp,
        )
      }
    }
  }
}
