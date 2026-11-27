package com.devekene.lexicount.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val LexiLightColorScheme = lightColorScheme(
  primary = DarkGreenPrimary,
  onPrimary = Color.White,
  primaryContainer = DarkGreenContainer,
  onPrimaryContainer = OnDarkGreenContainer,
  secondary = ForestSecondary,
  onSecondary = Color.White,
  secondaryContainer = ForestSecondaryContainer,
  onSecondaryContainer = OnForestSecondaryContainer,
  tertiary = DeepEmeraldTertiary,
  onTertiary = Color.White,
  tertiaryContainer = DeepEmeraldContainer,
  onTertiaryContainer = OnDeepEmeraldContainer,
  background = PureWhite,
  onBackground = InkOnWhite,
  surface = PureWhite,
  onSurface = InkOnWhite,
  surfaceVariant = SoftWhiteContainer,
  onSurfaceVariant = InkMutedOnWhite,
  surfaceContainerLowest = PureWhite,
  surfaceContainerLow = SoftWhiteContainerLow,
  surfaceContainer = SoftWhiteContainer,
  surfaceContainerHigh = SoftWhiteContainerHigh,
  surfaceContainerHighest = SoftWhiteContainerHighest,
  outline = OutlineClean,
  outlineVariant = OutlineVariantClean,
  error = ErrorLight,
  errorContainer = ErrorContainerLight,
)

val LexiShapes = Shapes(
  extraSmall = RoundedCornerShape(8.dp),
  small = RoundedCornerShape(12.dp),
  medium = RoundedCornerShape(16.dp),
  large = RoundedCornerShape(22.dp),
  extraLarge = RoundedCornerShape(28.dp),
)

@Composable
fun LexiCountTheme(
  content: @Composable () -> Unit,
) {
  MaterialTheme(
    colorScheme = LexiLightColorScheme,
    typography = Typography,
    shapes = LexiShapes,
    content = content,
  )
}
