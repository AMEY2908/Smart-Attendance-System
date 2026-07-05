package com.example.smartattendance.ui.theme

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

/**
 * Simple app-wide dark mode override, toggled from ProfileScreen.
 * null = follow system theme. true/false = force dark or light.
 * Not persisted across process death; wire to DataStore if that's needed later.
 */
object ThemeState {
    var darkModeOverride: Boolean? by mutableStateOf(null)
}
