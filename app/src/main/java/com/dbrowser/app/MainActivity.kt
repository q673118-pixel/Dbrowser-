package com.dbrowser.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.dbrowser.app.ui.BrowserScreen
import com.dbrowser.app.ui.theme.DbrowserTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            DbrowserTheme {
                BrowserScreen()
            }
        }
    }
}
