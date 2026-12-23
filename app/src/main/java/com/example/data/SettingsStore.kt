package com.example.data

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.ludoPrefsDataStore by preferencesDataStore(name = "ludo_crown_prefs")

data class LocalPrefs(
    val soundEnabled: Boolean = true,
    val musicEnabled: Boolean = false,
    val hapticsEnabled: Boolean = true,
    val localName: String = "Royal Player",
    val localCoins: Int = 1000,
    val localWins: Int = 0,
    val localMatches: Int = 0,
    val localCaptures: Int = 0,
    val avatarIndex: Int = 0
)

class SettingsStore(private val context: Context) {
    private object Keys {
        val SOUND = booleanPreferencesKey("sound_enabled")
        val MUSIC = booleanPreferencesKey("music_enabled")
        val HAPTICS = booleanPreferencesKey("haptics_enabled")
        val LOCAL_NAME = stringPreferencesKey("local_name")
        val LOCAL_COINS = intPreferencesKey("local_coins")
        val LOCAL_WINS = intPreferencesKey("local_wins")
        val LOCAL_MATCHES = intPreferencesKey("local_matches")
        val LOCAL_CAPTURES = intPreferencesKey("local_captures")
        val AVATAR = intPreferencesKey("avatar_index")
    }

    val prefsFlow: Flow<LocalPrefs> = context.applicationContext.ludoPrefsDataStore.data.map { p ->
        LocalPrefs(
            soundEnabled = p[Keys.SOUND] ?: true,
            musicEnabled = p[Keys.MUSIC] ?: false,
            hapticsEnabled = p[Keys.HAPTICS] ?: true,
            localName = p[Keys.LOCAL_NAME] ?: "Royal Player",
            localCoins = p[Keys.LOCAL_COINS] ?: 1000,
            localWins = p[Keys.LOCAL_WINS] ?: 0,
            localMatches = p[Keys.LOCAL_MATCHES] ?: 0,
            localCaptures = p[Keys.LOCAL_CAPTURES] ?: 0,
            avatarIndex = p[Keys.AVATAR] ?: 0
        )
    }

    suspend fun setSound(enabled: Boolean) {
        context.applicationContext.ludoPrefsDataStore.edit { it[Keys.SOUND] = enabled }
    }

    suspend fun setMusic(enabled: Boolean) {
        context.applicationContext.ludoPrefsDataStore.edit { it[Keys.MUSIC] = enabled }
    }

    suspend fun setHaptics(enabled: Boolean) {
        context.applicationContext.ludoPrefsDataStore.edit { it[Keys.HAPTICS] = enabled }
    }

    suspend fun setProfile(name: String, avatarIndex: Int) {
        context.applicationContext.ludoPrefsDataStore.edit {
            it[Keys.LOCAL_NAME] = name.trim().take(30).ifBlank { "Royal Player" }
            it[Keys.AVATAR] = avatarIndex.coerceIn(0, 7)
        }
    }

    suspend fun recordOfflineMatch(won: Boolean, captures: Int, coinsDelta: Int) {
        context.applicationContext.ludoPrefsDataStore.edit { p ->
            p[Keys.LOCAL_COINS] = ((p[Keys.LOCAL_COINS] ?: 1000) + coinsDelta).coerceAtLeast(0)
            p[Keys.LOCAL_MATCHES] = (p[Keys.LOCAL_MATCHES] ?: 0) + 1
            if (won) p[Keys.LOCAL_WINS] = (p[Keys.LOCAL_WINS] ?: 0) + 1
            p[Keys.LOCAL_CAPTURES] = (p[Keys.LOCAL_CAPTURES] ?: 0) + captures
        }
    }
}
