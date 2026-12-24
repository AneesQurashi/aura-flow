package com.auraflow.data.preferences

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import java.io.IOException

private val Context.auraDataStore: DataStore<Preferences> by preferencesDataStore(name = "auraflow_prefs")

data class AppSettings(
    val currency: String = "USD",
    val accent: String = "AURORA_CYAN", // AURORA_CYAN, MIDNIGHT_VIOLET, EMERALD_MIST
    val blurIntensity: Float = 0.65f,
    val blurEnabled: Boolean = true,
    val authMode: String = "SIGNED_OUT", // SIGNED_OUT, GUEST, FIREBASE
    val userEmail: String = "",
    val onboardingCompleted: Boolean = false,
    val sampleDataInitialized: Boolean = false
)

class UserPreferencesRepository(private val context: Context) {

    private object Keys {
        val CURRENCY = stringPreferencesKey("currency")
        val ACCENT = stringPreferencesKey("accent")
        val BLUR_INTENSITY = floatPreferencesKey("blur_intensity")
        val BLUR_ENABLED = booleanPreferencesKey("blur_enabled")
        val AUTH_MODE = stringPreferencesKey("auth_mode")
        val USER_EMAIL = stringPreferencesKey("user_email")
        val ONBOARDING_DONE = booleanPreferencesKey("onboarding_completed")
        val SAMPLE_DATA_INITIALIZED = booleanPreferencesKey("sample_data_initialized")
    }

    val settings: Flow<AppSettings> = context.auraDataStore.data
        .catch { exception -> if (exception is IOException) emit(androidx.datastore.preferences.core.emptyPreferences()) else throw exception }
        .map { prefs ->
            AppSettings(
                currency = prefs[Keys.CURRENCY] ?: "USD",
                accent = prefs[Keys.ACCENT] ?: "AURORA_CYAN",
                blurIntensity = prefs[Keys.BLUR_INTENSITY] ?: 0.65f,
                blurEnabled = prefs[Keys.BLUR_ENABLED] ?: true,
                authMode = prefs[Keys.AUTH_MODE] ?: "SIGNED_OUT",
                userEmail = prefs[Keys.USER_EMAIL] ?: "",
                onboardingCompleted = prefs[Keys.ONBOARDING_DONE] ?: false,
                sampleDataInitialized = prefs[Keys.SAMPLE_DATA_INITIALIZED] ?: false
            )
        }

    suspend fun setCurrency(currency: String) = edit { it[Keys.CURRENCY] = currency }
    suspend fun setAccent(accent: String) = edit { it[Keys.ACCENT] = accent }
    suspend fun setBlurIntensity(intensity: Float) = edit { it[Keys.BLUR_INTENSITY] = intensity.coerceIn(0f, 1f) }
    suspend fun setBlurEnabled(enabled: Boolean) = edit { it[Keys.BLUR_ENABLED] = enabled }
    suspend fun setAuthMode(mode: String, email: String = "") = edit {
        it[Keys.AUTH_MODE] = mode
        it[Keys.USER_EMAIL] = email
        it[Keys.ONBOARDING_DONE] = true
    }
    suspend fun setSampleDataInitialized(done: Boolean) = edit { it[Keys.SAMPLE_DATA_INITIALIZED] = done }

    private suspend fun edit(transform: (MutablePreferences) -> Unit) {
        context.auraDataStore.edit { preferences -> transform(preferences) }
    }
}
