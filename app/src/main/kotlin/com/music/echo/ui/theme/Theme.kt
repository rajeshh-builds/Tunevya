package echo.music.iad1tya.ui.theme

import android.graphics.Bitmap
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.SaverScope
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import androidx.palette.graphics.Palette
import com.materialkolor.PaletteStyle
import com.materialkolor.dynamiccolor.ColorSpec
import com.materialkolor.rememberDynamicColorScheme
import com.materialkolor.score.Score
import echo.music.iad1tya.constants.AppFont
import echo.music.iad1tya.constants.SelectedFontKey
import echo.music.iad1tya.utils.rememberPreference

// Official Tunevya — Emerald Rhythm Color System
val TunevyaMidnightBlack = Color(0xFF0A0E12)
val TunevyaEmeraldMint = Color(0xFF49E5B4)
val TunevyaDeepEvergreen = Color(0xFF123D35)
val TunevyaSoftIvory = Color(0xFFF2F5F3)
val TunevyaMutedSlate = Color(0xFF88949B)
val TunevyaAmbientViolet = Color(0xFFA89CFF)

// Derived glass & surface tokens for cohesive Emerald Rhythm glassmorphism
val TunevyaGlassSurface = Color(0xB8111B1D)      // frosted dark emerald-tinted glass
val TunevyaSurfaceElevated = Color(0xFF131D21)   // elevated card
val TunevyaSurfaceHighest = Color(0xFF1B2B2E)    // interactive pill / sheet top
val TunevyaGlassBorder = Color(0x2449E5B4)       // subtle emerald hairline
val TunevyaSubtleBorder = Color(0x18F2F5F3)      // subtle ivory hairline

// Light mode tokens
val TunevyaLightCanvas = Color(0xFFF4F8F6)
val TunevyaLightSurface = Color(0xFFFFFFFF)
val TunevyaLightSurfaceVariant = Color(0xFFE3EEE9)
val TunevyaLightOnSurface = Color(0xFF0A0E12)
val TunevyaLightMuted = Color(0xFF4D5D63)

// Compatibility aliases (keeps all existing references cleanly mapped to Emerald Rhythm)
val TunevyaOledDark = TunevyaMidnightBlack
val TunevyaSurface = Color(0xFF0F1619)
val TunevyaElevatedCard = TunevyaSurfaceElevated
val TunevyaPrimaryText = TunevyaSoftIvory
val TunevyaSecondaryText = TunevyaMutedSlate
val TunevyaElectricCoral = TunevyaEmeraldMint
val TunevyaElectricViolet = TunevyaAmbientViolet
val TunevyaBorderSubtle = TunevyaSubtleBorder
val EmeraldPulseGreen = TunevyaEmeraldMint
val EmeraldPulseNeon = Color(0xFF8EF5D4)
val EmeraldPulseDarkBg = TunevyaMidnightBlack
val EmeraldPulseSurface = TunevyaSurface

val DefaultThemeColor = TunevyaEmeraldMint

@Composable
fun echomusicTheme(
  darkTheme: Boolean = isSystemInDarkTheme(),
  pureBlack: Boolean = false,
  themeColor: Color = DefaultThemeColor,
  content: @Composable () -> Unit,
) {
  val selectedFontValue by rememberPreference(SelectedFontKey, AppFont.PLUS_JAKARTA_SANS.value)

  val brandFont =
    remember(selectedFontValue) {
      when (AppFont.fromValue(selectedFontValue)) {
        AppFont.SYSTEM -> FontFamily.Default
        AppFont.GOOGLE_SANS -> GoogleSansFontFamily
        AppFont.SANS_FLEX -> SansFlexFontFamily
        AppFont.OUTFIT -> OutfitFontFamily
        AppFont.PLUS_JAKARTA_SANS -> PlusJakartaSansFontFamily
        else -> FontFamily.Default
      }
    }

  val baseColorScheme =
    rememberDynamicColorScheme(
      seedColor = themeColor,
      isDark = darkTheme,
      specVersion = ColorSpec.SpecVersion.SPEC_2025,
      style = PaletteStyle.Vibrant
    )

  val colorScheme =
    remember(baseColorScheme, pureBlack, darkTheme) {
      if (darkTheme) {
        val base = if (pureBlack) baseColorScheme.pureBlack(true) else baseColorScheme
        base.copy(
          primary = TunevyaEmeraldMint,
          onPrimary = TunevyaMidnightBlack,
          primaryContainer = TunevyaDeepEvergreen,
          onPrimaryContainer = Color(0xFFBFFAE7),
          secondary = TunevyaAmbientViolet,
          onSecondary = TunevyaMidnightBlack,
          secondaryContainer = Color(0xFF231F3F),
          onSecondaryContainer = Color(0xFFDCD6FF),
          tertiary = Color(0xFF8EF5D4),
          onTertiary = TunevyaMidnightBlack,
          background = if (pureBlack) Color.Black else TunevyaMidnightBlack,
          onBackground = TunevyaSoftIvory,
          surface = if (pureBlack) Color.Black else TunevyaMidnightBlack,
          onSurface = TunevyaSoftIvory,
          surfaceVariant = TunevyaSurfaceElevated,
          onSurfaceVariant = TunevyaMutedSlate,
          outline = TunevyaSubtleBorder,
          outlineVariant = TunevyaGlassBorder,
          surfaceContainerLowest = if (pureBlack) Color.Black else TunevyaMidnightBlack,
          surfaceContainerLow = if (pureBlack) Color(0xFF070C0D) else TunevyaSurface,
          surfaceContainer = TunevyaSurfaceElevated,
          surfaceContainerHigh = TunevyaSurfaceHighest,
          surfaceContainerHighest = Color(0xFF23383C),
        )
      } else {
        baseColorScheme.copy(
          primary = TunevyaDeepEvergreen,
          onPrimary = TunevyaSoftIvory,
          primaryContainer = Color(0xFFC5F7E6),
          onPrimaryContainer = TunevyaMidnightBlack,
          secondary = Color(0xFF5D4FC7),
          onSecondary = Color.White,
          background = TunevyaLightCanvas,
          onBackground = TunevyaLightOnSurface,
          surface = TunevyaLightSurface,
          onSurface = TunevyaLightOnSurface,
          surfaceVariant = TunevyaLightSurfaceVariant,
          onSurfaceVariant = TunevyaLightMuted,
          surfaceContainerLowest = TunevyaLightSurface,
          surfaceContainerLow = TunevyaLightCanvas,
          surfaceContainer = TunevyaLightSurfaceVariant,
          surfaceContainerHigh = Color(0xFFD6E6DF),
          surfaceContainerHighest = Color(0xFFC8DCD4),
        )
      }
    }

  MaterialTheme(
    colorScheme = colorScheme,
    typography = getTypography(brandFont),
    shapes =
      MaterialTheme.shapes.copy(
        extraSmall = RoundedCornerShape(10.dp),
        small = RoundedCornerShape(14.dp),
        medium = RoundedCornerShape(18.dp),
        large = RoundedCornerShape(24.dp),
        extraLarge = RoundedCornerShape(28.dp),
      ),
    content = content
  )
}

fun Bitmap.extractThemeColor(): Color {
  val colorsToPopulation =
    Palette.from(this).maximumColorCount(8).generate().swatches.associate {
      it.rgb to it.population
    }
  val rankedColors = Score.score(colorsToPopulation)
  return Color(rankedColors.first())
}

fun Bitmap.extractGradientColors(): List<Color> {
  val extractedColors =
    Palette.from(this).maximumColorCount(64).generate().swatches.associate {
      it.rgb to it.population
    }

  val orderedColors =
    Score.score(extractedColors, 2, 0xFF49E5B4.toInt(), true).sortedByDescending {
      Color(it).luminance()
    }

  return if (orderedColors.size >= 2) listOf(Color(orderedColors[0]), Color(orderedColors[1]))
  else listOf(TunevyaDeepEvergreen, TunevyaMidnightBlack)
}

fun ColorScheme.pureBlack(apply: Boolean) =
  if (apply) copy(surface = Color.Black, background = Color.Black) else this

val ColorSaver =
  object : Saver<Color, Int> {
    override fun restore(value: Int): Color = Color(value)

    override fun SaverScope.save(value: Color): Int = value.toArgb()
  }
