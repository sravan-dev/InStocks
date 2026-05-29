package com.example.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext

import androidx.compose.ui.graphics.Color

private val DarkColorScheme =
  darkColorScheme(
    primary = Color(0xFF00D2D2),
    secondary = Color(0xFFB1CBC9),
    tertiary = Color(0xFF53DBC4),
    error = Color(0xFFFFB4AB),
    background = Color(0xFF0E1514),
    surface = Color(0xFF191C1B),
    surfaceVariant = Color(0xFF3F4947),
    onPrimary = Color(0xFF003737),
    onSecondary = Color(0xFF1B3534),
    onBackground = Color(0xFFE0E3E1),
    onSurface = Color(0xFFE0E3E1),
    outline = Color(0xFF899390)
  )

private val LightColorScheme =
  lightColorScheme(
    primary = ThemePrimary,
    secondary = ThemeSecondary,
    tertiary = ThemeTertiary,
    error = ThemeError,
    background = ThemeBackground,
    surface = ThemeSurface,
    surfaceVariant = ThemeSurfaceVariant,
    onPrimary = ThemeOnPrimary,
    onSecondary = ThemeOnSecondary,
    onBackground = ThemeOnBackground,
    onSurface = ThemeOnSurface,
    outline = ThemeOutline
  )

@Composable
fun MyApplicationTheme(
  darkTheme: Boolean = isSystemInDarkTheme(),
  // Dynamic color is disabled by default to show our custom Professional Polish theme
  dynamicColor: Boolean = false,
  content: @Composable () -> Unit,
) {
  val colorScheme =
    when {
      dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
        val context = LocalContext.current
        if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
      }

      darkTheme -> DarkColorScheme
      else -> LightColorScheme
    }

  MaterialTheme(colorScheme = colorScheme, typography = Typography, content = content)
}
