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

private val DarkColorScheme =
  darkColorScheme(
    primary = CyanAccent,
    secondary = CyberPink,
    tertiary = AlertGreen,
    background = SpaceDark,
    surface = SpaceCard,
    onPrimary = SpaceDark,
    onSecondary = OnSpaceDark,
    onTertiary = SpaceDark,
    onBackground = OnSpaceDark,
    onSurface = OnSpaceDark,
    outline = GrayBorder
  )

private val LightColorScheme = DarkColorScheme // Standard styling with permanent dark theme for VPN apps!

@Composable
fun MyApplicationTheme(
  darkTheme: Boolean = true, // Force dark theme for VPN app
  dynamicColor: Boolean = false, // Use our bespoke brand colors instead of random wallpapers
  content: @Composable () -> Unit,
) {
  val colorScheme = DarkColorScheme

  MaterialTheme(colorScheme = colorScheme, typography = Typography, content = content)
}
