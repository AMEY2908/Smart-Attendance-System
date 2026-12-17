package com.example.smartattendance.ui.theme

import android.content.SharedPreferences
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

enum class ThemeMode {
    SYSTEM, LIGHT, DARK;

    fun isDark(systemDark: Boolean) = when (this) {
        SYSTEM -> systemDark
        LIGHT -> false
        DARK -> true
    }

    companion object {
        fun fromPreference(value: String?) = entries.firstOrNull { it.name == value } ?: SYSTEM
    }
}

class ThemeState(private val preferences: SharedPreferences) {
    var mode by mutableStateOf(ThemeMode.fromPreference(preferences.getString("theme", null)))
        private set

    fun select(value: ThemeMode) {
        mode = value
        preferences.edit().putString("theme", value.name).apply()
    }
}
