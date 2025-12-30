package com.example.cpms.viewmodel

import android.content.Context
import androidx.compose.runtime.mutableStateOf
import androidx.lifecycle.ViewModel

class ThemeViewModel : ViewModel() {
    var isDarkMode = mutableStateOf(false)
        private set

    fun toggleTheme() {
        isDarkMode.value = !isDarkMode.value
    }

    fun setTheme(darkMode: Boolean) {
        isDarkMode.value = darkMode
    }

    fun loadThemePreference(context: Context) {
        val prefs = context.getSharedPreferences("app_prefs", Context.MODE_PRIVATE)
        isDarkMode.value = prefs.getBoolean("dark_mode", false)
    }

    fun saveThemePreference(context: Context) {
        val prefs = context.getSharedPreferences("app_prefs", Context.MODE_PRIVATE)
        prefs.edit().putBoolean("dark_mode", isDarkMode.value).apply()
    }
}