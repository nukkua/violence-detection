package com.example.amanu.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable


private val LightColors = lightColorScheme(
    primary = Purple,
    secondary = Teal,
)


private val DarkColors = darkColorScheme(
    primary = Purple,
    secondary = Teal,
)


@Composable
fun AmanuTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = DarkColors, // Let OS toggle later
        typography = Typography,
        shapes = Shapes,
        content = content
    )
}
