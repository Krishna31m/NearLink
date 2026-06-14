package com.nearlink.core.data.preferences

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.doublePreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import com.nearlink.core.common.constants.AppConstants
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import java.io.IOException
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class UserPreferencesDataStore @Inject constructor(
    private val dataStore: DataStore<Preferences>,
) {
    private object Keys {
        val USER_ID = stringPreferencesKey(AppConstants.PrefsKeys.USER_ID)
        val IS_LOGGED_IN = booleanPreferencesKey(AppConstants.PrefsKeys.IS_LOGGED_IN)
        val IS_PROFILE_COMPLETE = booleanPreferencesKey(AppConstants.PrefsKeys.IS_PROFILE_COMPLETE)
        val HAS_SEEN_ONBOARDING = booleanPreferencesKey(AppConstants.PrefsKeys.HAS_SEEN_ONBOARDING)
        val THEME_MODE = stringPreferencesKey(AppConstants.PrefsKeys.THEME_MODE)
        val NOTIFICATION_ENABLED = booleanPreferencesKey(AppConstants.PrefsKeys.NOTIFICATION_ENABLED)
        val GHOST_MODE = booleanPreferencesKey(AppConstants.PrefsKeys.GHOST_MODE)
        val DISCOVERY_RADIUS_KM = doublePreferencesKey(AppConstants.PrefsKeys.DISCOVERY_RADIUS_KM)
        val LAST_KNOWN_LAT = doublePreferencesKey(AppConstants.PrefsKeys.LAST_KNOWN_LAT)
        val LAST_KNOWN_LNG = doublePreferencesKey(AppConstants.PrefsKeys.LAST_KNOWN_LNG)
        val APP_LOCK_ENABLED = booleanPreferencesKey(AppConstants.PrefsKeys.APP_LOCK_ENABLED)
        val BIOMETRIC_ENABLED = booleanPreferencesKey(AppConstants.PrefsKeys.BIOMETRIC_ENABLED)
    }

    // ── Reads ─────────────────────────────────────────────────────────────────

    val userId: Flow<String> = dataStore.data
        .catch { if (it is IOException) emit(androidx.datastore.preferences.core.emptyPreferences()) else throw it }
        .map { it[Keys.USER_ID] ?: "" }

    val isLoggedIn: Flow<Boolean> = dataStore.data
        .catch { if (it is IOException) emit(androidx.datastore.preferences.core.emptyPreferences()) else throw it }
        .map { it[Keys.IS_LOGGED_IN] ?: false }

    val isProfileComplete: Flow<Boolean> = dataStore.data
        .catch { if (it is IOException) emit(androidx.datastore.preferences.core.emptyPreferences()) else throw it }
        .map { it[Keys.IS_PROFILE_COMPLETE] ?: false }

    val hasSeenOnboarding: Flow<Boolean> = dataStore.data
        .catch { if (it is IOException) emit(androidx.datastore.preferences.core.emptyPreferences()) else throw it }
        .map { it[Keys.HAS_SEEN_ONBOARDING] ?: false }

    val themeMode: Flow<String> = dataStore.data
        .catch { if (it is IOException) emit(androidx.datastore.preferences.core.emptyPreferences()) else throw it }
        .map { it[Keys.THEME_MODE] ?: ThemeMode.SYSTEM.name }

    val notificationsEnabled: Flow<Boolean> = dataStore.data
        .catch { if (it is IOException) emit(androidx.datastore.preferences.core.emptyPreferences()) else throw it }
        .map { it[Keys.NOTIFICATION_ENABLED] ?: true }

    val ghostMode: Flow<Boolean> = dataStore.data
        .catch { if (it is IOException) emit(androidx.datastore.preferences.core.emptyPreferences()) else throw it }
        .map { it[Keys.GHOST_MODE] ?: false }

    val discoveryRadiusKm: Flow<Double> = dataStore.data
        .catch { if (it is IOException) emit(androidx.datastore.preferences.core.emptyPreferences()) else throw it }
        .map { it[Keys.DISCOVERY_RADIUS_KM] ?: AppConstants.DEFAULT_NEARBY_RADIUS_KM }

    val lastKnownLocation: Flow<Pair<Double, Double>> = dataStore.data
        .catch { if (it is IOException) emit(androidx.datastore.preferences.core.emptyPreferences()) else throw it }
        .map { prefs ->
            val lat = prefs[Keys.LAST_KNOWN_LAT] ?: 0.0
            val lng = prefs[Keys.LAST_KNOWN_LNG] ?: 0.0
            lat to lng
        }

    val appLockEnabled: Flow<Boolean> = dataStore.data
        .catch { if (it is IOException) emit(androidx.datastore.preferences.core.emptyPreferences()) else throw it }
        .map { it[Keys.APP_LOCK_ENABLED] ?: false }

    val biometricEnabled: Flow<Boolean> = dataStore.data
        .catch { if (it is IOException) emit(androidx.datastore.preferences.core.emptyPreferences()) else throw it }
        .map { it[Keys.BIOMETRIC_ENABLED] ?: false }

    // ── Writes ────────────────────────────────────────────────────────────────

    suspend fun setUserId(id: String) = dataStore.edit { it[Keys.USER_ID] = id }
    suspend fun setLoggedIn(value: Boolean) = dataStore.edit { it[Keys.IS_LOGGED_IN] = value }
    suspend fun setProfileComplete(value: Boolean) = dataStore.edit { it[Keys.IS_PROFILE_COMPLETE] = value }
    suspend fun setHasSeenOnboarding(value: Boolean) = dataStore.edit { it[Keys.HAS_SEEN_ONBOARDING] = value }
    suspend fun setThemeMode(mode: ThemeMode) = dataStore.edit { it[Keys.THEME_MODE] = mode.name }
    suspend fun setNotificationsEnabled(value: Boolean) = dataStore.edit { it[Keys.NOTIFICATION_ENABLED] = value }
    suspend fun setGhostMode(value: Boolean) = dataStore.edit { it[Keys.GHOST_MODE] = value }
    suspend fun setDiscoveryRadius(km: Double) = dataStore.edit { it[Keys.DISCOVERY_RADIUS_KM] = km }
    suspend fun setLastKnownLocation(lat: Double, lng: Double) = dataStore.edit {
        it[Keys.LAST_KNOWN_LAT] = lat
        it[Keys.LAST_KNOWN_LNG] = lng
    }
    suspend fun setAppLockEnabled(value: Boolean) = dataStore.edit { it[Keys.APP_LOCK_ENABLED] = value }
    suspend fun setBiometricEnabled(value: Boolean) = dataStore.edit { it[Keys.BIOMETRIC_ENABLED] = value }

    suspend fun clearSession() = dataStore.edit { prefs ->
        prefs.remove(Keys.USER_ID)
        prefs.remove(Keys.IS_LOGGED_IN)
        prefs.remove(Keys.IS_PROFILE_COMPLETE)
    }

    suspend fun clearAll() = dataStore.edit { it.clear() }
}

enum class ThemeMode { LIGHT, DARK, SYSTEM }
