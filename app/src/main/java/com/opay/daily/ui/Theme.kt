package com.opay.daily.ui

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val OpayColors = lightColorScheme(
    primary = Color(0xFF1F4E78),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFD9EAF7),
    onPrimaryContainer = Color(0xFF102A43),
    secondary = Color(0xFF0F766E),
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFDDF4EF),
    onSecondaryContainer = Color(0xFF073B37),
    tertiary = Color(0xFF305496),
    surface = Color(0xFFFAFCFE),
    surfaceVariant = Color(0xFFEAF2F8),
    error = Color(0xFFC00000),
)

@Composable
fun OpayTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = OpayColors,
        content = content,
    )
}
