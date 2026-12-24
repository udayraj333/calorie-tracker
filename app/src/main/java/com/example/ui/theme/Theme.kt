package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.example.domain.AccentTheme

data class MacroLensExtendedColors(
  val cardBg: Color = ElevatedCardBg,
  val secondaryCardBg: Color = SecondaryCardBg,
  val inputBg: Color = InputFieldBg,
  val inputBorder: Color = InputBorderColor,
  val divider: Color = SubtleDivider,
  val fabBlue: Color = VividFabBlue,
  val navBarBg: Color = NavBarBg,
  val navActivePill: Color = NavActivePill,
  val protein: Color = ProteinRose,
  val proteinTrack: Color = ProteinTrack,
  val carbs: Color = CarbsTeal,
  val carbsTrack: Color = CarbsTrack,
  val fats: Color = FatsAmber,
  val fatsTrack: Color = FatsTrack,
  val chartOrange: Color = ChartOrange,
  val chartTarget: Color = ChartTargetLine,
  val ringTrack: Color = RingTrack,
  val danger: Color = DangerCoral,
  val success: Color = SuccessGreen,
  val cheat: Color = CheatPurple,
  val water: Color = WaterCyan,
  val aiBanner: Color = AiBannerSurface,
)

val LocalExtendedColors = staticCompositionLocalOf { MacroLensExtendedColors() }

val MacroLensShapes = Shapes(
  small = RoundedCornerShape(12.dp),
  medium = RoundedCornerShape(18.dp),
  large = RoundedCornerShape(22.dp),
  extraLarge = RoundedCornerShape(28.dp),
)

@Composable
fun MacroLensTheme(
  accentTheme: AccentTheme = AccentTheme.PERIWINKLE,
  content: @Composable () -> Unit,
) {
  val primaryColor = Color(accentTheme.primaryHex)
  val fabColor = Color(accentTheme.fabHex)

  val colorScheme = darkColorScheme(
    primary = primaryColor,
    onPrimary = PeriwinkleOnPrimary,
    primaryContainer = Color(0xFF283250),
    onPrimaryContainer = primaryColor,
    secondary = CarbsTeal,
    onSecondary = Color(0xFF0A1F1B),
    secondaryContainer = Color(0xFF223332),
    onSecondaryContainer = CarbsTeal,
    tertiary = FatsAmber,
    background = DeepCharcoalBg,
    onBackground = TextPrimary,
    surface = DeepCharcoalBg,
    onSurface = TextPrimary,
    surfaceVariant = ElevatedCardBg,
    onSurfaceVariant = TextSecondary,
    surfaceContainerLow = NavBarBg,
    surfaceContainer = ElevatedCardBg,
    surfaceContainerHigh = SecondaryCardBg,
    surfaceContainerHighest = InputFieldBg,
    outline = InputBorderColor,
    outlineVariant = SubtleDivider,
    error = DangerCoral,
    onError = Color(0xFF2A0F12),
  )

  val extended = MacroLensExtendedColors(fabBlue = fabColor)

  CompositionLocalProvider(LocalExtendedColors provides extended) {
    MaterialTheme(
      colorScheme = colorScheme,
      typography = MacroLensTypography,
      shapes = MacroLensShapes,
      content = content,
    )
  }
}

object MacroTheme {
  val colors: MacroLensExtendedColors
    @Composable get() = LocalExtendedColors.current
}
