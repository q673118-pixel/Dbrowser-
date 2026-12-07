package com.dbrowser.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.dbrowser.app.ui.BrowserScreen
import com.dbrowser.app.ui.theme.DbrowserTheme

class MainActivity : ComponentActivity() {
    private var themeMode by mutableStateOf("system")
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val preferences = getSharedPreferences("dbrowser_local_data", MODE_PRIVATE)
        themeMode = preferences.getString("theme_mode", "system") ?: "system"
        setContent {
            DbrowserTheme(themeMode = themeMode) {
                BrowserScreen(onThemeModeChange = { mode ->
                    themeMode = mode
                    preferences.edit().putString("theme_mode", mode).apply()
                })
            }
        }
    }
}
