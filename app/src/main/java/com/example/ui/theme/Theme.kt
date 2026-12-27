package com.example.ui.theme

import android.app.Activity
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat
import com.example.domain.ThemeMode

private val LightColors = lightColorScheme(
  primary = EmeraldPrimary,
  onPrimary = Color.White,
  primaryContainer = EmeraldSoftLight,
  onPrimaryContainer = EmeraldLight,
  secondary = AmberLight,
  onSecondary = Color.White,
  secondaryContainer = AmberSoftLight,
  onSecondaryContainer = Color(0xFF78350F),
  tertiary = EuroBlueLight,
  onTertiary = Color.White,
  tertiaryContainer = EuroBlueSoftLight,
  onTertiaryContainer = Color(0xFF1E3A8A),
  background = LightBackground,
  onBackground = LightOnSurface,
  surface = LightSurface,
  onSurface = LightOnSurface,
  surfaceVariant = LightSurfaceVariant,
  onSurfaceVariant = LightOnSurfaceVariant,
  surfaceContainerLowest = Color.White,
  surfaceContainerLow = LightSurfaceContainerLow,
  surfaceContainer = LightSurface,
  surfaceContainerHigh = LightSurfaceContainerHigh,
  surfaceContainerHighest = LightOutline,
  outline = LightOutline,
  outlineVariant = LightSurfaceContainerHigh,
  error = NegativeLight,
  onError = Color.White,
)

private val DarkColors = darkColorScheme(
  primary = EmeraldBright,
  onPrimary = Color(0xFF022C22),
  primaryContainer = EmeraldSoftDark,
  onPrimaryContainer = EmeraldGlow,
  secondary = AmberGold,
  onSecondary = Color(0xFF291800),
  secondaryContainer = AmberSoftDark,
  onSecondaryContainer = AmberGold,
  tertiary = EuroBlueBright,
  onTertiary = Color(0xFF082047),
  tertiaryContainer = EuroBlueSoftDark,
  onTertiaryContainer = EuroBlueBright,
  background = DarkBackground,
  onBackground = DarkOnSurface,
  surface = DarkSurface,
  onSurface = DarkOnSurface,
  surfaceVariant = DarkSurfaceVariant,
  onSurfaceVariant = DarkOnSurfaceVariant,
  surfaceContainerLowest = Color(0xFF060A08),
  surfaceContainerLow = DarkSurfaceContainerLow,
  surfaceContainer = DarkSurface,
  surfaceContainerHigh = DarkSurfaceContainerHigh,
  surfaceContainerHighest = DarkOutline,
  outline = DarkOutline,
  outlineVariant = DarkSurfaceVariant,
  error = NegativeDark,
  onError = Color(0xFF450A0A),
)

private val OledColors = DarkColors.copy(
  background = OledBackground,
  surface = OledSurface,
  surfaceVariant = OledSurfaceVariant,
  surfaceContainerLowest = OledBackground,
  surfaceContainerLow = OledSurfaceContainerLow,
  surfaceContainer = OledSurface,
  surfaceContainerHigh = OledSurfaceContainerHigh,
  surfaceContainerHighest = OledOutline,
  outline = OledOutline,
  outlineVariant = OledSurfaceVariant,
)

val TasaRealShapes = Shapes(
  extraSmall = RoundedCornerShape(6.dp),
  small = RoundedCornerShape(10.dp),
  medium = RoundedCornerShape(16.dp),
  large = RoundedCornerShape(22.dp),
  extraLarge = RoundedCornerShape(28.dp),
)

val LocalIsEcoMode = staticCompositionLocalOf { false }

@Composable
fun TasaRealTheme(
  themeMode: ThemeMode = ThemeMode.SYSTEM,
  ecoMode: Boolean = false,
  content: @Composable () -> Unit,
) {
  val useDark = when (themeMode) {
    ThemeMode.SYSTEM -> isSystemInDarkTheme()
    ThemeMode.LIGHT -> false
    ThemeMode.DARK, ThemeMode.OLED -> true
  }

  val colorScheme = when {
    themeMode == ThemeMode.OLED -> OledColors
    useDark -> DarkColors
    else -> LightColors
  }

  val view = LocalView.current
  if (!view.isInEditMode) {
    SideEffect {
      val window = (view.context as? Activity)?.window
      if (window != null) {
        val controller = WindowCompat.getInsetsController(window, view)
        controller.isAppearanceLightStatusBars = !useDark
        controller.isAppearanceLightNavigationBars = !useDark
      }
    }
  }

  CompositionLocalProvider(LocalIsEcoMode provides ecoMode) {
    MaterialTheme(
      colorScheme = colorScheme,
      typography = TasaRealTypography,
      shapes = TasaRealShapes,
      content = content,
    )
  }
}
