package com.dbrowser.app.ui.theme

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
    val context = LocalContext.current
    val colorScheme = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        if (dark) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
    } else {
        if (dark) Night else Day
    }
    MaterialTheme(
        colorScheme = colorScheme,
        content = content
    )
}
