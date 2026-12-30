package echo.music.iad1tya.ui.theme

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.painterResource
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/** Centralized spacing, shape, elevation, and motion tokens for Tunevya (Emerald Rhythm). */
object TunevyaTokens {
  val SpaceXS = 4.dp
  val SpaceSM = 8.dp
  val SpaceMD = 16.dp
  val SpaceLG = 24.dp
  val SpaceXL = 32.dp

  val RadiusCard = 18.dp
  val RadiusArt = 14.dp
  val RadiusHeroArt = 24.dp
  val RadiusPill = 999.dp

  val MinTouchTarget = 48.dp

  val GlassBorderWidth = 1.dp
  val SpringBouncy = spring<Float>(dampingRatio = 0.72f, stiffness = Spring.StiffnessMediumLow)
  val SpringSmooth = spring<Float>(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = Spring.StiffnessMedium)
}

@Composable
fun TunevyaGlassCard(
  modifier: Modifier = Modifier,
  cornerRadius: Dp = TunevyaTokens.RadiusCard,
  contentPadding: PaddingValues = PaddingValues(TunevyaTokens.SpaceMD),
  onClick: (() -> Unit)? = null,
  content: @Composable ColumnScope.() -> Unit,
) {
  val shape = RoundedCornerShape(cornerRadius)
  val glassBrush =
    Brush.verticalGradient(
      colors = listOf(TunevyaSurfaceHighest.copy(alpha = 0.72f), TunevyaSurfaceElevated.copy(alpha = 0.65f))
    )
  Column(
    modifier =
      modifier
        .clip(shape)
        .background(glassBrush)
        .border(TunevyaTokens.GlassBorderWidth, TunevyaGlassBorder, shape)
        .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
        .padding(contentPadding),
    content = content
  )
}

@Composable
fun TunevyaButton(
  text: String,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
  enabled: Boolean = true,
) {
  Button(
    onClick = onClick,
    enabled = enabled,
    shape = RoundedCornerShape(TunevyaTokens.RadiusPill),
    colors =
      ButtonDefaults.buttonColors(
        containerColor = TunevyaEmeraldMint,
        contentColor = TunevyaMidnightBlack,
        disabledContainerColor = TunevyaDeepEvergreen.copy(alpha = 0.5f),
        disabledContentColor = TunevyaMutedSlate,
      ),
    modifier = modifier.heightIn(min = TunevyaTokens.MinTouchTarget),
  ) {
    Text(text = text, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
  }
}

@Composable
fun TunevyaIconButton(
  icon: ImageVector,
  contentDesc: String,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
  tint: Color = TunevyaSoftIvory,
  containerColor: Color = TunevyaSurfaceElevated.copy(alpha = 0.75f),
) {
  Box(
    contentAlignment = Alignment.Center,
    modifier =
      modifier
        .size(TunevyaTokens.MinTouchTarget)
        .clip(CircleShape)
        .background(containerColor)
        .border(1.dp, TunevyaSubtleBorder, CircleShape)
        .semantics { contentDescription = contentDesc }
        .clickable(onClick = onClick),
  ) {
    Icon(imageVector = icon, contentDescription = null, tint = tint, modifier = Modifier.size(22.dp))
  }
}

@Composable
fun TunevyaSongRow(
  title: String,
  subtitle: String,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
  leading: @Composable () -> Unit = {},
  trailing: @Composable () -> Unit = {},
) {
  Row(
    verticalAlignment = Alignment.CenterVertically,
    modifier =
      modifier
        .fillMaxWidth()
        .heightIn(min = 60.dp)
        .clip(RoundedCornerShape(TunevyaTokens.RadiusArt))
        .clickable(onClick = onClick)
        .padding(horizontal = TunevyaTokens.SpaceSM, vertical = TunevyaTokens.SpaceXS),
  ) {
    leading()
    Spacer(Modifier.width(TunevyaTokens.SpaceMD))
    Column(modifier = Modifier.weight(1f)) {
      Text(
        text = title,
        style = MaterialTheme.typography.bodyLarge,
        fontWeight = FontWeight.SemiBold,
        color = MaterialTheme.colorScheme.onSurface,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )
      Text(
        text = subtitle,
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )
    }
    trailing()
  }
}

@Composable
fun TunevyaSkeleton(
  modifier: Modifier = Modifier,
  cornerRadius: Dp = TunevyaTokens.RadiusArt,
) {
  Box(
    modifier =
      modifier
        .clip(RoundedCornerShape(cornerRadius))
        .background(
          Brush.horizontalGradient(
            listOf(TunevyaSurfaceElevated, TunevyaSurfaceHighest, TunevyaSurfaceElevated)
          )
        )
  )
}

@Composable
fun TunevyaLoadingIndicator(
  modifier: Modifier = Modifier,
  size: Dp = 56.dp,
  showLogo: Boolean = size >= 18.dp,
) {
  val strokeWidth = (size.value * 0.085f).coerceIn(1.5f, 3.5f).dp
  val infinite = rememberInfiniteTransition(label = "TunevyaLogoLoader")
  val rotation =
    infinite.animateFloat(
      initialValue = 0f,
      targetValue = 360f,
      animationSpec =
        infiniteRepeatable(
          animation = tween(1200, easing = androidx.compose.animation.core.LinearEasing),
          repeatMode = RepeatMode.Restart,
        ),
      label = "haloRotate",
    )
  val pulseState =
    if (showLogo) {
      infinite.animateFloat(
        initialValue = 0.90f,
        targetValue = 1.06f,
        animationSpec =
          infiniteRepeatable(
            animation = tween(850, easing = androidx.compose.animation.core.FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse,
          ),
        label = "logoPulse",
      )
    } else {
      null
    }
  Box(contentAlignment = Alignment.Center, modifier = modifier.size(size)) {
    androidx.compose.foundation.Canvas(
      modifier =
        Modifier.size(size).graphicsLayer {
          rotationZ = rotation.value
        }
    ) {
      drawArc(
        brush =
          Brush.sweepGradient(
            listOf(
              Color.Transparent,
              TunevyaEmeraldMint.copy(alpha = 0.35f),
              TunevyaEmeraldMint,
              TunevyaAmbientViolet.copy(alpha = 0.65f),
              Color.Transparent,
            )
          ),
        startAngle = 0f,
        sweepAngle = 290f,
        useCenter = false,
        style =
          androidx.compose.ui.graphics.drawscope.Stroke(
            width = strokeWidth.toPx(),
            cap = androidx.compose.ui.graphics.StrokeCap.Round,
          ),
      )
    }
    if (showLogo && pulseState != null) {
      Image(
        painter = painterResource(echo.music.iad1tya.R.drawable.ic_tunevya_logo),
        contentDescription = "Loading",
        modifier =
          Modifier.size(size * 0.56f).graphicsLayer {
            val s = pulseState.value
            scaleX = s
            scaleY = s
          },
      )
    }
  }
}

@OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)
@Composable
fun TunevyaPullToRefreshIndicator(
  state: androidx.compose.material3.pulltorefresh.PullToRefreshState,
  isRefreshing: Boolean,
  modifier: Modifier = Modifier,
) {
  val fraction = if (isRefreshing) 1f else state.distanceFraction.coerceIn(0f, 1f)
  if (isRefreshing || fraction > 0.05f) {
    Box(
      contentAlignment = Alignment.Center,
      modifier =
        modifier
          .padding(top = 12.dp)
          .graphicsLayer {
            translationY = (fraction * 32.dp.toPx()) - 16.dp.toPx()
            alpha = fraction
            scaleX = 0.72f + (0.28f * fraction)
            scaleY = 0.72f + (0.28f * fraction)
          }
          .size(48.dp)
          .clip(CircleShape)
          .background(TunevyaMidnightBlack.copy(alpha = 0.88f))
          .border(1.dp, TunevyaEmeraldMint.copy(alpha = 0.35f), CircleShape),
    ) {
      TunevyaLoadingIndicator(size = 34.dp)
    }
  }
}

@Composable
fun TunevyaEmptyState(
  title: String,
  subtitle: String,
  modifier: Modifier = Modifier,
  actionLabel: String? = null,
  onAction: (() -> Unit)? = null,
) {
  Column(
    horizontalAlignment = Alignment.CenterHorizontally,
    verticalArrangement = Arrangement.Center,
    modifier = modifier.fillMaxWidth().padding(TunevyaTokens.SpaceXL),
  ) {
    Text(
      text = title,
      style = MaterialTheme.typography.titleMedium,
      fontWeight = FontWeight.SemiBold,
      color = MaterialTheme.colorScheme.onSurface,
      textAlign = TextAlign.Center,
    )
    Spacer(Modifier.height(TunevyaTokens.SpaceSM))
    Text(
      text = subtitle,
      style = MaterialTheme.typography.bodyMedium,
      color = MaterialTheme.colorScheme.onSurfaceVariant,
      textAlign = TextAlign.Center,
    )
    if (actionLabel != null && onAction != null) {
      Spacer(Modifier.height(TunevyaTokens.SpaceMD))
      TunevyaButton(text = actionLabel, onClick = onAction)
    }
  }
}

@Composable
fun TunevyaErrorState(
  message: String,
  onRetry: () -> Unit,
  modifier: Modifier = Modifier,
) {
  TunevyaEmptyState(
    title = "Something went wrong",
    subtitle = message,
    actionLabel = "Retry",
    onAction = onRetry,
    modifier = modifier,
  )
}

@Composable
fun TunevyaChip(
  text: String,
  selected: Boolean,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  Surface(
    shape = RoundedCornerShape(TunevyaTokens.RadiusPill),
    color = if (selected) TunevyaEmeraldMint else TunevyaSurfaceElevated.copy(alpha = 0.72f),
    contentColor = if (selected) TunevyaMidnightBlack else TunevyaSoftIvory,
    modifier =
      modifier
        .heightIn(min = 38.dp)
        .border(
          width = 1.dp,
          color = if (selected) Color.Transparent else TunevyaSubtleBorder,
          shape = RoundedCornerShape(TunevyaTokens.RadiusPill),
        )
        .clickable(onClick = onClick),
  ) {
    Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)) {
      Text(
        text = text,
        style = MaterialTheme.typography.labelLarge,
        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
      )
    }
  }
}
