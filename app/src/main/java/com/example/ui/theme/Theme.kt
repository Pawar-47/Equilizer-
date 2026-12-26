package com.example.ui.theme

import android.app.Activity
import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat
import com.example.data.AccentTheme
import com.example.data.ThemeMode

private val OemDarkColorScheme =
  darkColorScheme(
    primary = OemDarkAccent,
    onPrimary = OemDarkOnAccent,
    primaryContainer = OemDarkAccentContainer,
    onPrimaryContainer = OemDarkOnAccentContainer,
    secondary = OemDarkSecondary,
    onSecondary = OemDarkOnAccent,
    tertiary = OemDarkAmber,
    onTertiary = Color.Black,
    tertiaryContainer = OemDarkAmberContainer,
    onTertiaryContainer = OemDarkAmberOnContainer,
    background = OemDarkCanvas,
    onBackground = OemDarkTextPrimary,
    surface = OemDarkCanvas,
    onSurface = OemDarkTextPrimary,
    surfaceVariant = OemDarkCardElevated,
    onSurfaceVariant = OemDarkTextSecondary,
    surfaceContainerLowest = OemDarkCanvas,
    surfaceContainerLow = OemDarkCard,
    surfaceContainer = OemDarkCardElevated,
    surfaceContainerHigh = OemDarkCardPressed,
    outline = OemDarkOutline,
    outlineVariant = OemDarkDivider,
    error = OemDarkError,
  )

private val OemLightColorScheme =
  lightColorScheme(
    primary = OemLightAccent,
    onPrimary = OemLightOnAccent,
    primaryContainer = OemLightAccentContainer,
    onPrimaryContainer = OemLightOnAccentContainer,
    secondary = OemLightSecondary,
    onSecondary = Color.White,
    tertiary = OemLightAmber,
    onTertiary = Color.White,
    tertiaryContainer = OemLightAmberContainer,
    onTertiaryContainer = OemLightAmberOnContainer,
    background = OemLightCanvas,
    onBackground = OemLightTextPrimary,
    surface = OemLightCanvas,
    onSurface = OemLightTextPrimary,
    surfaceVariant = OemLightCardElevated,
    onSurfaceVariant = OemLightTextSecondary,
    surfaceContainerLowest = OemLightCard,
    surfaceContainerLow = OemLightCard,
    surfaceContainer = OemLightCardElevated,
    surfaceContainerHigh = OemLightCardPressed,
    outline = OemLightOutline,
    outlineVariant = OemLightDivider,
  )

private val OemShapes =
  Shapes(
    small = RoundedCornerShape(14.dp),
    medium = RoundedCornerShape(22.dp),
    large = RoundedCornerShape(26.dp),
  )

@Composable
fun ClearBoostTheme(
  themeMode: ThemeMode = ThemeMode.SYSTEM,
  accentTheme: AccentTheme = AccentTheme.DYNAMIC,
  content: @Composable () -> Unit,
) {
  val darkTheme =
    when (themeMode) {
      ThemeMode.SYSTEM -> isSystemInDarkTheme()
      ThemeMode.LIGHT -> false
      ThemeMode.DARK -> true
    }

  val context = LocalContext.current
  val baseScheme = if (darkTheme) OemDarkColorScheme else OemLightColorScheme

  val colorScheme =
    when {
      accentTheme == AccentTheme.DYNAMIC && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
        val sys =
          if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        baseScheme.copy(
          primary = sys.primary,
          onPrimary = sys.onPrimary,
          primaryContainer = sys.primaryContainer,
          onPrimaryContainer = sys.onPrimaryContainer,
          secondary = sys.secondary,
          onSecondary = sys.onSecondary,
        )
      }
      else -> {
        val primary =
          Color(if (darkTheme) accentTheme.darkPrimaryHex else accentTheme.lightPrimaryHex)
        val container =
          Color(if (darkTheme) accentTheme.darkContainerHex else accentTheme.lightContainerHex)
        val onPrimary = if (darkTheme) Color.White else Color.White
        val onContainer = if (darkTheme) Color(0xFFF3F6FA) else Color(0xFF0F172A)
        baseScheme.copy(
          primary = primary,
          onPrimary = onPrimary,
          primaryContainer = container,
          onPrimaryContainer = onContainer,
        )
      }
    }

  val view = LocalView.current
  if (!view.isInEditMode) {
    SideEffect {
      val window = (view.context as? Activity)?.window
      if (window != null) {
        WindowCompat.getInsetsController(window, view).isAppearanceLightStatusBars = !darkTheme
        WindowCompat.getInsetsController(window, view).isAppearanceLightNavigationBars = !darkTheme
      }
    }
  }

  MaterialTheme(
    colorScheme = colorScheme,
    typography = ClearBoostTypography,
    shapes = OemShapes,
    content = content,
  )
}
