package com.platen.journal.data.local

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.util.UUID

private val Context.dataStore by preferencesDataStore(name = "platen_prefs")

data class UserPreferences(
    val soundEnabled: Boolean = true,
    val soundVolume: Float = 0.85f,
    val hapticsEnabled: Boolean = true,
    val defaultTheme: PaperTheme = PaperTheme.DAY,
    val capsuleSkin: CapsuleSkin = CapsuleSkin.CREAM_CERAMIC,
    val lampLight: Float = 0.55f,
    val lampSpread: Float = 0.58f,
    val lampReach: Float = 0.72f,
    val deviceId: String = "",
    val lastSyncEpochMillis: Long = 0L
)

class PreferencesRepository(private val context: Context) {

    private object Keys {
        val SOUND_ENABLED = booleanPreferencesKey("sound_enabled")
        val SOUND_VOLUME = floatPreferencesKey("sound_volume")
        val HAPTICS_ENABLED = booleanPreferencesKey("haptics_enabled")
        val DEFAULT_THEME = stringPreferencesKey("default_theme")
        val CAPSULE_SKIN = stringPreferencesKey("capsule_skin")
        val LAMP_LIGHT = floatPreferencesKey("lamp_light")
        val LAMP_SPREAD = floatPreferencesKey("lamp_spread")
        val LAMP_REACH = floatPreferencesKey("lamp_reach")
        val DEVICE_ID = stringPreferencesKey("device_id")
        val LAST_SYNC = longPreferencesKey("last_sync")
    }

    val preferences: Flow<UserPreferences> = context.dataStore.data.map { prefs ->
        UserPreferences(
            soundEnabled = prefs[Keys.SOUND_ENABLED] ?: true,
            soundVolume = prefs[Keys.SOUND_VOLUME] ?: 0.85f,
            hapticsEnabled = prefs[Keys.HAPTICS_ENABLED] ?: true,
            defaultTheme = prefs[Keys.DEFAULT_THEME]?.let {
                runCatching { PaperTheme.valueOf(it) }.getOrNull()
            } ?: PaperTheme.DAY,
            capsuleSkin = prefs[Keys.CAPSULE_SKIN]?.let {
                runCatching { CapsuleSkin.valueOf(it) }.getOrNull()
            } ?: CapsuleSkin.CREAM_CERAMIC,
            lampLight = prefs[Keys.LAMP_LIGHT] ?: 0.55f,
            lampSpread = prefs[Keys.LAMP_SPREAD] ?: 0.58f,
            lampReach = prefs[Keys.LAMP_REACH] ?: 0.72f,
            deviceId = prefs[Keys.DEVICE_ID] ?: "",
            lastSyncEpochMillis = prefs[Keys.LAST_SYNC] ?: 0L
        )
    }

    suspend fun ensureDeviceId(): String {
        var existing = ""
        context.dataStore.edit { prefs ->
            val current = prefs[Keys.DEVICE_ID]
            if (current.isNullOrBlank()) {
                val created = UUID.randomUUID().toString()
                prefs[Keys.DEVICE_ID] = created
                existing = created
            } else {
                existing = current
            }
        }
        return existing
    }

    suspend fun setSoundEnabled(enabled: Boolean) {
        context.dataStore.edit { it[Keys.SOUND_ENABLED] = enabled }
    }

    suspend fun setSoundVolume(volume: Float) {
        context.dataStore.edit { it[Keys.SOUND_VOLUME] = volume.coerceIn(0f, 1f) }
    }

    suspend fun setHapticsEnabled(enabled: Boolean) {
        context.dataStore.edit { it[Keys.HAPTICS_ENABLED] = enabled }
    }

    suspend fun setDefaultTheme(theme: PaperTheme) {
        context.dataStore.edit { it[Keys.DEFAULT_THEME] = theme.name }
    }

    suspend fun setCapsuleSkin(skin: CapsuleSkin) {
        context.dataStore.edit { it[Keys.CAPSULE_SKIN] = skin.name }
    }

    suspend fun setLampSettings(light: Float, spread: Float, reach: Float) {
        context.dataStore.edit {
            it[Keys.LAMP_LIGHT] = light.coerceIn(0.1f, 1f)
            it[Keys.LAMP_SPREAD] = spread.coerceIn(0.2f, 1f)
            it[Keys.LAMP_REACH] = reach.coerceIn(0.2f, 1f)
        }
    }

    suspend fun setLastSync(epochMillis: Long) {
        context.dataStore.edit { it[Keys.LAST_SYNC] = epochMillis }
    }
}
