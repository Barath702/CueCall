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

private val CustomDarkColorScheme =
  darkColorScheme(
    primary = ElectricBlue,
    onPrimary = Color.White,
    primaryContainer = ElectricBlueLight,
    onPrimaryContainer = DeepNavy,
    secondary = ElectricBlueLight,
    onSecondary = Color.White,
    background = DeepNavy,
    onBackground = LightText,
    surface = SurfaceColor,
    onSurface = LightText,
    surfaceVariant = DeepNavyVariant,
    onSurfaceVariant = LightText
  )

@Composable
fun MyApplicationTheme(
  useJosefin: Boolean = true,
  content: @Composable () -> Unit,
) {
  MaterialTheme(colorScheme = CustomDarkColorScheme, typography = getTypography(useJosefin), content = content)
}
