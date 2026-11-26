package mu.moristrails.core.datastore

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore by preferencesDataStore(name = "moris_trails_preferences")

enum class ThemeMode {
    SYSTEM, LIGHT, DARK
}

enum class DistanceUnit {
    KILOMETERS, MILES
}

@Singleton
class UserPreferencesRepository @Inject constructor(
    @ApplicationContext private val context: Context
) {
    private object Keys {
        val onboardingCompleted = booleanPreferencesKey("onboarding_completed")
        val rememberMe = booleanPreferencesKey("remember_me")
        val themeMode = stringPreferencesKey("theme_mode")
        val distanceUnit = stringPreferencesKey("distance_unit")
        val notificationsEnabled = booleanPreferencesKey("notifications_enabled")
        val locationSharingEnabled = booleanPreferencesKey("location_sharing_enabled")
        val appLanguage = stringPreferencesKey("app_language")
    }

    val onboardingCompleted: Flow<Boolean> = context.dataStore.data.map { it[Keys.onboardingCompleted] ?: false }
    val rememberMe: Flow<Boolean> = context.dataStore.data.map { it[Keys.rememberMe] ?: false }

    val themeMode: Flow<ThemeMode> = context.dataStore.data.map { preferences ->
        runCatching { ThemeMode.valueOf(preferences[Keys.themeMode] ?: ThemeMode.SYSTEM.name) }
            .getOrDefault(ThemeMode.SYSTEM)
    }

    val distanceUnit: Flow<DistanceUnit> = context.dataStore.data.map { preferences ->
        runCatching { DistanceUnit.valueOf(preferences[Keys.distanceUnit] ?: DistanceUnit.KILOMETERS.name) }
            .getOrDefault(DistanceUnit.KILOMETERS)
    }

    val notificationsEnabled: Flow<Boolean> = context.dataStore.data.map { it[Keys.notificationsEnabled] ?: true }

    val locationSharingEnabled: Flow<Boolean> = context.dataStore.data.map { it[Keys.locationSharingEnabled] ?: true }

    /** BCP-47 language tag ("en", "fr") or "system" to follow the device language. */
    val appLanguage: Flow<String> = context.dataStore.data.map { it[Keys.appLanguage] ?: "system" }

    suspend fun completeOnboarding() = context.dataStore.edit { it[Keys.onboardingCompleted] = true }
    suspend fun setRememberMe(enabled: Boolean) = context.dataStore.edit { it[Keys.rememberMe] = enabled }
    suspend fun setThemeMode(mode: ThemeMode) = context.dataStore.edit { it[Keys.themeMode] = mode.name }
    suspend fun setDistanceUnit(unit: DistanceUnit) = context.dataStore.edit { it[Keys.distanceUnit] = unit.name }
    suspend fun setNotificationsEnabled(enabled: Boolean) = context.dataStore.edit { it[Keys.notificationsEnabled] = enabled }
    suspend fun setLocationSharingEnabled(enabled: Boolean) = context.dataStore.edit { it[Keys.locationSharingEnabled] = enabled }
    suspend fun setAppLanguage(tag: String) = context.dataStore.edit { it[Keys.appLanguage] = tag }
}
