package com.example.data.preferences

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.rewardPeDataStore: DataStore<Preferences> by preferencesDataStore(name = "rewardpe_prefs")

class ThemePreferences(private val context: Context) {
    private val darkModeKey = booleanPreferencesKey("dark_mode_enabled")
    private val onboardingDoneKey = booleanPreferencesKey("onboarding_completed")

    val isDarkMode: Flow<Boolean> = context.rewardPeDataStore.data.map { prefs ->
        prefs[darkModeKey] ?: false
    }

    val isOnboardingCompleted: Flow<Boolean> = context.rewardPeDataStore.data.map { prefs ->
        prefs[onboardingDoneKey] ?: false
    }

    suspend fun setDarkMode(enabled: Boolean) {
        context.rewardPeDataStore.edit { prefs ->
            prefs[darkModeKey] = enabled
        }
    }

    suspend fun setOnboardingCompleted(completed: Boolean) {
        context.rewardPeDataStore.edit { prefs ->
            prefs[onboardingDoneKey] = completed
        }
    }
}
