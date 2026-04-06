package com.sentra.data

import android.content.Context
import android.content.SharedPreferences
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

class PreferencesManager(context: Context) {
    private val prefs: SharedPreferences = context.getSharedPreferences("sentra_prefs", Context.MODE_PRIVATE)

    private val _isStealthMode = MutableStateFlow(prefs.getBoolean(KEY_STEALTH_MODE, true))
    val isStealthMode: StateFlow<Boolean> = _isStealthMode

    private val _isOnboardingCompleted = MutableStateFlow(prefs.getBoolean(KEY_ONBOARDING, false))
    val isOnboardingCompleted: StateFlow<Boolean> = _isOnboardingCompleted

    fun setStealthMode(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_STEALTH_MODE, enabled).apply()
        _isStealthMode.value = enabled
    }

    fun setOnboardingCompleted(completed: Boolean) {
        prefs.edit().putBoolean(KEY_ONBOARDING, completed).apply()
        _isOnboardingCompleted.value = completed
    }

    companion object {
        private const val KEY_STEALTH_MODE = "stealth_mode"
        private const val KEY_ONBOARDING = "onboarding_completed"
    }
}
