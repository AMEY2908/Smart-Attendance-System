package com.example.smartattendance

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.ui.Modifier
import androidx.compose.foundation.isSystemInDarkTheme
import com.example.smartattendance.navigation.NavGraph
import com.example.smartattendance.ui.theme.SmartAttendanceTheme
import com.example.smartattendance.ui.theme.ThemeState

@dagger.hilt.android.AndroidEntryPoint
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        OfflineStore.init(applicationContext)
        enableEdgeToEdge()
        val theme = ThemeState(getSharedPreferences("appearance", MODE_PRIVATE))
        setContent {
            val darkTheme = theme.mode.isDark(isSystemInDarkTheme())
            SmartAttendanceTheme(darkTheme = darkTheme) {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    NavGraph(theme)
                }
            }
        }
    }
}

