package com.ferhad.caffeine.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val CaffeineDarkColorScheme =
  darkColorScheme(
    primary = CaffeineWhite,
    onPrimary = CaffeineBlack,
    primaryContainer = CaffeineSurfaceElevated,
    onPrimaryContainer = CaffeineWhite,
    secondary = CaffeineBlue,
    onSecondary = Color.White,
    secondaryContainer = CaffeineBlueSoft,
    onSecondaryContainer = CaffeineWhite,
    tertiary = CaffeineMutedDark,
    background = CaffeineBlack,
    onBackground = CaffeineWhite,
    surface = CaffeineCharcoal,
    onSurface = CaffeineWhite,
    surfaceVariant = CaffeineSurfaceElevated,
    onSurfaceVariant = CaffeineMutedDark,
    outline = CaffeineBorderDark,
    outlineVariant = Color(0xFF1F1F24),
  )

private val CaffeineLightColorScheme =
  lightColorScheme(
    primary = CaffeineInk,
    onPrimary = Color.White,
    primaryContainer = CaffeinePaperElevated,
    onPrimaryContainer = CaffeineInk,
    secondary = CaffeineBlue,
    onSecondary = Color.White,
    secondaryContainer = CaffeineBlueSoft,
    onSecondaryContainer = CaffeineInk,
    tertiary = CaffeineMutedLight,
    background = CaffeinePaper,
    onBackground = CaffeineInk,
    surface = CaffeinePaperCard,
    onSurface = CaffeineInk,
    surfaceVariant = CaffeinePaperElevated,
    onSurfaceVariant = CaffeineMutedLight,
    outline = CaffeineBorderLight,
    outlineVariant = Color(0xFFE6E6E2),
  )

private val CaffeineShapes =
  Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(20.dp),
    large = RoundedCornerShape(28.dp),
  )

@Composable
fun CaffeineTheme(
  darkTheme: Boolean = isSystemInDarkTheme(),
  content: @Composable () -> Unit,
) {
  val colorScheme = if (darkTheme) CaffeineDarkColorScheme else CaffeineLightColorScheme

  MaterialTheme(
    colorScheme = colorScheme,
    typography = Typography,
    shapes = CaffeineShapes,
    content = content,
  )
}
