package br.com.destinai.core.datastore

import android.content.Context
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow

data class UserPreferences(
    val userId: String?,
    val userName: String,
    val userEmail: String?,
    val accessToken: String?,
    val refreshToken: String?,
    val preferredCurrency: String,
    val lgpdConsentAccepted: Boolean,
    val cloudSyncEnabled: Boolean,
    val lastSyncCursor: Long
) {
    val isAuthenticated: Boolean
        get() = !accessToken.isNullOrBlank() && !userEmail.isNullOrBlank()
}

class UserPreferencesDataStore(context: Context) {
    private val prefs = context.getSharedPreferences("destinai_preferences", Context.MODE_PRIVATE)
    private val state = MutableStateFlow(readCurrent())

    val userPreferencesFlow: Flow<UserPreferences> = state

    private fun readCurrent(): UserPreferences = UserPreferences(
        userId = prefs.getString("user_id", null),
        userName = prefs.getString("user_name", "Marina") ?: "Marina",
        userEmail = prefs.getString("user_email", null),
        accessToken = prefs.getString("access_token", null),
        refreshToken = prefs.getString("refresh_token", null),
        preferredCurrency = prefs.getString("preferred_currency", "BRL") ?: "BRL",
        lgpdConsentAccepted = prefs.getBoolean("lgpd_consent_accepted", true),
        cloudSyncEnabled = prefs.getBoolean("cloud_sync_enabled", false),
        lastSyncCursor = prefs.getLong("last_sync_cursor", 0L)
    )

    suspend fun saveAuthSession(
        userId: String,
        fullName: String,
        email: String,
        accessToken: String,
        refreshToken: String
    ) {
        prefs.edit()
            .putString("user_id", userId)
            .putString("user_name", fullName)
            .putString("user_email", email)
            .putString("access_token", accessToken)
            .putString("refresh_token", refreshToken)
            .putBoolean("cloud_sync_enabled", true)
            .apply()
        state.value = readCurrent()
    }

    suspend fun clearAuthSession() {
        prefs.edit()
            .remove("user_id")
            .remove("user_email")
            .remove("access_token")
            .remove("refresh_token")
            .putString("user_name", "Marina")
            .putBoolean("cloud_sync_enabled", false)
            .apply()
        state.value = readCurrent()
    }

    suspend fun setUserName(name: String) {
        prefs.edit().putString("user_name", name).apply()
        state.value = readCurrent()
    }

    suspend fun setLgpdConsent(accepted: Boolean) {
        prefs.edit().putBoolean("lgpd_consent_accepted", accepted).apply()
        state.value = readCurrent()
    }

    suspend fun setCloudSyncEnabled(enabled: Boolean) {
        prefs.edit().putBoolean("cloud_sync_enabled", enabled).apply()
        state.value = readCurrent()
    }

    suspend fun updateSyncCursor(cursor: Long) {
        prefs.edit().putLong("last_sync_cursor", cursor).apply()
        state.value = readCurrent()
    }
}
