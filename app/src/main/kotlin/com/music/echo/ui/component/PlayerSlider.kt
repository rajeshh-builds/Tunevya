package echo.music.iad1tya.ui.component

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.SliderColors
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.SliderState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.lerp
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp

/** Modern slim Tunevya scrubber track with emerald gradient fill and responsive glowing thumb. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TunevyaScrubberTrack(
  sliderState: SliderState,
  isActive: Boolean,
  modifier: Modifier = Modifier,
  activeColor: Color = Color(0xFF49E5B4),
  inactiveColor: Color = Color.White.copy(alpha = 0.18f),
  trackHeight: Dp = 3.5.dp,
  thumbRadius: Dp = 6.dp,
) {
  val valueRange = sliderState.valueRange
  val span = valueRange.endInclusive - valueRange.start
  val fraction =
    if (span <= 0f) 0f
    else ((sliderState.value - valueRange.start) / span).coerceIn(0f, 1f)

  Canvas(modifier.fillMaxWidth().height(24.dp)) {
    val isRtl = layoutDirection == LayoutDirection.Rtl
    val y = size.height / 2f
    val pad = thumbRadius.toPx().coerceAtLeast(8.dp.toPx())
    val startX = if (isRtl) size.width - pad else pad
    val endX = if (isRtl) pad else size.width - pad
    val strokePx = trackHeight.toPx()

    drawLine(
      color = inactiveColor,
      start = Offset(startX, y),
      end = Offset(endX, y),
      strokeWidth = strokePx,
      cap = StrokeCap.Round,
    )

    val activeEndX = startX + (endX - startX) * fraction
    val activeBrush =
      Brush.horizontalGradient(
        colors = listOf(activeColor.copy(alpha = 0.85f), activeColor, Color(0xFF7CF5CF)),
        startX = minOf(startX, activeEndX),
        endX = maxOf(startX, activeEndX).coerceAtLeast(minOf(startX, activeEndX) + 1f),
      )
    if (fraction > 0f) {
      drawLine(
        brush = activeBrush,
        start = Offset(startX, y),
        end = Offset(activeEndX, y),
        strokeWidth = strokePx,
        cap = StrokeCap.Round,
      )
    }

    val thumbCenter = Offset(activeEndX, y)
    val thumbPx = thumbRadius.toPx()
    // Soft ambient halo around thumb when scrubbing or resting
    drawCircle(
      color = activeColor.copy(alpha = if (isActive) 0.28f else 0.14f),
      radius = thumbPx * (if (isActive) 1.9f else 1.45f),
      center = thumbCenter,
    )
    drawCircle(
      color = Color.White,
      radius = thumbPx,
      center = thumbCenter,
    )
    drawCircle(
      color = activeColor,
      radius = thumbPx * 0.45f,
      center = thumbCenter,
    )
  }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PlayerSliderTrack(
  sliderState: SliderState,
  modifier: Modifier = Modifier,
  colors: SliderColors = SliderDefaults.colors(),
  trackHeight: Dp = 10.dp
) {
  val inactiveTrackColor = colors.inactiveTrackColor
  val activeTrackColor = colors.activeTrackColor
  val inactiveTickColor = colors.inactiveTickColor
  val activeTickColor = colors.activeTickColor
  val valueRange = sliderState.valueRange
  Canvas(modifier.fillMaxWidth().height(trackHeight)) {
    drawTrack(
      stepsToTickFractions(sliderState.steps),
      0f,
      calcFraction(
        valueRange.start,
        valueRange.endInclusive,
        sliderState.value.coerceIn(valueRange.start, valueRange.endInclusive)
      ),
      inactiveTrackColor,
      activeTrackColor,
      inactiveTickColor,
      activeTickColor,
      trackHeight
    )
  }
}

private fun DrawScope.drawTrack(
  tickFractions: FloatArray,
  activeRangeStart: Float,
  activeRangeEnd: Float,
  inactiveTrackColor: Color,
  activeTrackColor: Color,
  inactiveTickColor: Color,
  activeTickColor: Color,
  trackHeight: Dp = 2.dp
) {
  val isRtl = layoutDirection == LayoutDirection.Rtl
  val sliderLeft = Offset(0f, center.y)
  val sliderRight = Offset(size.width, center.y)
  val sliderStart = if (isRtl) sliderRight else sliderLeft
  val sliderEnd = if (isRtl) sliderLeft else sliderRight
  val tickSize = 2.0.dp.toPx()
  val trackStrokeWidth = trackHeight.toPx()
  drawLine(inactiveTrackColor, sliderStart, sliderEnd, trackStrokeWidth, StrokeCap.Round)
  val sliderValueEnd =
    Offset(sliderStart.x + (sliderEnd.x - sliderStart.x) * activeRangeEnd, center.y)
  val sliderValueStart =
    Offset(sliderStart.x + (sliderEnd.x - sliderStart.x) * activeRangeStart, center.y)
  drawLine(activeTrackColor, sliderValueStart, sliderValueEnd, trackStrokeWidth, StrokeCap.Round)
  for (tick in tickFractions) {
    val outsideFraction = tick > activeRangeEnd || tick < activeRangeStart
    drawCircle(
      color = if (outsideFraction) inactiveTickColor else activeTickColor,
      center = Offset(lerp(sliderStart, sliderEnd, tick).x, center.y),
      radius = tickSize / 2f
    )
  }
}

private fun stepsToTickFractions(steps: Int): FloatArray {
  return if (steps == 0) floatArrayOf() else FloatArray(steps + 2) { it.toFloat() / (steps + 1) }
}

private fun calcFraction(a: Float, b: Float, pos: Float) =
  (if (b - a == 0f) 0f else (pos - a) / (b - a)).coerceIn(0f, 1f)
