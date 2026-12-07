package com.dbrowser.app.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val Night = darkColorScheme(
    primary = Color(0xFFB8C7FF),
    onPrimary = Color(0xFF172B59),
    secondary = Color(0xFFB9C7E8),
    background = Color(0xFF090D16),
    surface = Color(0xFF111827),
    surfaceVariant = Color(0xFF202B3D),
    onSurface = Color(0xFFE8EDF8),
    onSurfaceVariant = Color(0xFFABB8CC),
    outline = Color(0xFF344258)
)

private val Day = lightColorScheme(
    primary = Color(0xFF3559A8),
    onPrimary = Color.White,
    secondary = Color(0xFF52617E),
    background = Color(0xFFF5F7FC),
    surface = Color.White,
    surfaceVariant = Color(0xFFE8EDF6),
    onSurface = Color(0xFF151B27),
    onSurfaceVariant = Color(0xFF4D596D),
    outline = Color(0xFFD4DBE7)
)

@Composable
fun DbrowserTheme(themeMode: String = "system", content: @Composable () -> Unit) {
    val dark = when (themeMode) {
        "dark" -> true
        "light" -> false
        else -> isSystemInDarkTheme()
    }
    MaterialTheme(
        colorScheme = if (dark) Night else Day,
        content = content
    )
}
