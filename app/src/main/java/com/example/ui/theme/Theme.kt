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
    primary = NaturalOlive,
    secondary = SoftPaleGreen,
    tertiary = AccentAmber,
    background = DarkCharcoalOlive,
    surface = DeepDarkOlive,
    onPrimary = Color.White,
    onSecondary = DarkCharcoalOlive,
    onBackground = NaturalCreamBg,
    onSurface = NaturalCreamBg
  )

private val LightColorScheme =
  lightColorScheme(
    primary = NaturalOlive,
    secondary = SoftPaleGreen,
    tertiary = AccentAmber,
    background = NaturalCreamBg,
    surface = SoftGreyGreen,
    onPrimary = Color.White,
    onSecondary = DarkCharcoalOlive,
    onBackground = DarkCharcoalOlive,
    onSurface = DeepDarkOlive
  )

@Composable
fun MyApplicationTheme(
  darkTheme: Boolean = false, // Default to false to enable the beautiful Natural Tones cream/olive theme primarily!
  dynamicColor: Boolean = false, // Use our custom Natural Tones scheme
  content: @Composable () -> Unit,
) {
  val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme

  MaterialTheme(
    colorScheme = colorScheme,
    typography = Typography,
    content = content
  )
}
