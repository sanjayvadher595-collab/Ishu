package com.example.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext

private val DarkColorScheme =
  darkColorScheme(
    primary = EditorialPrimary,
    secondary = EditorialSecondaryText,
    tertiary = RadiantGold,
    background = EditorialBg,
    surface = EditorialSurface,
    onBackground = EditorialText,
    onSurface = EditorialText,
    surfaceVariant = EditorialSurfaceVariant,
    onSurfaceVariant = EditorialSecondaryText,
    outline = EditorialBorder
  )

private val LightColorScheme =
  lightColorScheme(
    primary = EditorialPrimary,
    secondary = EditorialSecondaryText,
    tertiary = RadiantGold,
    background = EditorialBg,
    surface = EditorialSurface,
    onBackground = EditorialText,
    onSurface = EditorialText,
    surfaceVariant = EditorialSurfaceVariant,
    onSurfaceVariant = EditorialSecondaryText,
    outline = EditorialBorder
  )

@Composable
fun GramoTheme(
  darkTheme: Boolean = false, // Use the glorious light Editorial Aesthetic style by default
  dynamicColor: Boolean = false, // Keep consistent branding
  content: @Composable () -> Unit,
) {
  val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme


  MaterialTheme(colorScheme = colorScheme, typography = Typography, content = content)
}

