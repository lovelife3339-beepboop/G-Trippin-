package com.example.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.doublePreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.data.model.UserProfile
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.gtrippinDataStore: DataStore<Preferences> by preferencesDataStore(name = "gtrippin_prefs")

data class TransitAlertSettings(
    val dailyAlertsEnabled: Boolean = false,
    val alertHour: Int = 9,
    val focusCity: String = "Kyoto"
)

class UserPreferencesStore(private val context: Context) {

    private object Keys {
        val DAILY_ALERTS_ENABLED = booleanPreferencesKey("daily_alerts_enabled")
        val ALERT_HOUR = intPreferencesKey("alert_hour")
        val FOCUS_CITY = stringPreferencesKey("focus_city")
        val USE_LOCAL_MODE = booleanPreferencesKey("use_local_mode")
        val HOUSE_SYSTEM = stringPreferencesKey("house_system")

        val HAS_CACHED_PROFILE = booleanPreferencesKey("has_cached_profile")
        val CACHED_DISPLAY_NAME = stringPreferencesKey("cached_display_name")
        val CACHED_BIRTH_DATE = stringPreferencesKey("cached_birth_date")
        val CACHED_BIRTH_TIME = stringPreferencesKey("cached_birth_time")
        val CACHED_BIRTH_CITY = stringPreferencesKey("cached_birth_city")
        val CACHED_BIRTH_LAT = doublePreferencesKey("cached_birth_lat")
        val CACHED_BIRTH_LON = doublePreferencesKey("cached_birth_lon")
        val CACHED_HD_TYPE = stringPreferencesKey("cached_hd_type")
        val CACHED_HD_AUTHORITY = stringPreferencesKey("cached_hd_authority")
        val CACHED_HD_PROFILE = stringPreferencesKey("cached_hd_profile")
        val CACHED_HD_ENV = stringPreferencesKey("cached_hd_env")
    }

    val transitAlertSettings: Flow<TransitAlertSettings> =
        context.gtrippinDataStore.data.map { prefs ->
            TransitAlertSettings(
                dailyAlertsEnabled = prefs[Keys.DAILY_ALERTS_ENABLED] ?: false,
                alertHour = prefs[Keys.ALERT_HOUR] ?: 9,
                focusCity = prefs[Keys.FOCUS_CITY] ?: "Kyoto"
            )
        }

    val useLocalMode: Flow<Boolean> =
        context.gtrippinDataStore.data.map { prefs ->
            prefs[Keys.USE_LOCAL_MODE] ?: false
        }

    val preferredHouseSystemName: Flow<String> =
        context.gtrippinDataStore.data.map { prefs ->
            prefs[Keys.HOUSE_SYSTEM] ?: "PLACIDUS"
        }

    suspend fun getSnapshot(): TransitAlertSettings = transitAlertSettings.first()

    suspend fun getHouseSystemName(): String = preferredHouseSystemName.first()

    suspend fun saveCachedUserProfile(profile: UserProfile) {
        context.gtrippinDataStore.edit { prefs ->
            prefs[Keys.HAS_CACHED_PROFILE] = true
            prefs[Keys.CACHED_DISPLAY_NAME] = profile.displayName
            profile.birthDate?.let { prefs[Keys.CACHED_BIRTH_DATE] = it }
            profile.birthTime?.let { prefs[Keys.CACHED_BIRTH_TIME] = it }
            profile.birthCity?.let { prefs[Keys.CACHED_BIRTH_CITY] = it }
            profile.birthLatitude?.let { prefs[Keys.CACHED_BIRTH_LAT] = it }
            profile.birthLongitude?.let { prefs[Keys.CACHED_BIRTH_LON] = it }
            profile.humanDesignType?.let { prefs[Keys.CACHED_HD_TYPE] = it }
            profile.humanDesignAuthority?.let { prefs[Keys.CACHED_HD_AUTHORITY] = it }
            profile.humanDesignProfile?.let { prefs[Keys.CACHED_HD_PROFILE] = it }
            profile.humanDesignEnvironment?.let { prefs[Keys.CACHED_HD_ENV] = it }
        }
    }

    suspend fun getCachedUserProfile(): UserProfile? {
        val prefs = context.gtrippinDataStore.data.first()
        if (prefs[Keys.HAS_CACHED_PROFILE] != true) return null
        return UserProfile(
            id = "cached",
            userId = "cached",
            displayName = prefs[Keys.CACHED_DISPLAY_NAME] ?: "Cosmic Explorer",
            birthDate = prefs[Keys.CACHED_BIRTH_DATE],
            birthTime = prefs[Keys.CACHED_BIRTH_TIME],
            birthCity = prefs[Keys.CACHED_BIRTH_CITY],
            birthLatitude = prefs[Keys.CACHED_BIRTH_LAT],
            birthLongitude = prefs[Keys.CACHED_BIRTH_LON],
            humanDesignType = prefs[Keys.CACHED_HD_TYPE],
            humanDesignAuthority = prefs[Keys.CACHED_HD_AUTHORITY],
            humanDesignProfile = prefs[Keys.CACHED_HD_PROFILE],
            humanDesignEnvironment = prefs[Keys.CACHED_HD_ENV],
            onboardingCompleted = true
        )
    }

    suspend fun setUseLocalMode(enabled: Boolean) {
        context.gtrippinDataStore.edit { prefs ->
            prefs[Keys.USE_LOCAL_MODE] = enabled
        }
    }

    suspend fun setHouseSystemName(systemName: String) {
        context.gtrippinDataStore.edit { prefs ->
            prefs[Keys.HOUSE_SYSTEM] = systemName
        }
    }

    suspend fun setDailyAlerts(enabled: Boolean, hour: Int, focusCity: String? = null) {
        context.gtrippinDataStore.edit { prefs ->
            prefs[Keys.DAILY_ALERTS_ENABLED] = enabled
            prefs[Keys.ALERT_HOUR] = hour.coerceIn(6, 21)
            if (!focusCity.isNullOrBlank()) {
                prefs[Keys.FOCUS_CITY] = focusCity
            }
        }
    }

    suspend fun setFocusCity(cityName: String) {
        context.gtrippinDataStore.edit { prefs ->
            prefs[Keys.FOCUS_CITY] = cityName
        }
    }
}
