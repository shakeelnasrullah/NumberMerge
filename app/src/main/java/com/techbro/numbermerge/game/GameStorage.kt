package com.techbro.numbermerge.game

import android.content.Context
import android.content.SharedPreferences
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/** Persists the game state in SharedPreferences as versioned JSON. */
class GameStorage(context: Context) {

    private val prefs: SharedPreferences =
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun save(state: GameState) {
        runCatching {
            prefs.edit().putString(KEY_STATE, GameStateCodec.encode(state)).apply()
        }
    }

    /** Loads the persisted state, or null when nothing valid is stored. */
    fun load(): GameState? = runCatching {
        GameStateCodec.decode(prefs.getString(KEY_STATE, null))
    }.getOrNull()

    fun clear() {
        prefs.edit().remove(KEY_STATE).apply()
    }

    // ------------------------------------------------------------------ settings

    /** Loads the player's preferences, falling back to the defaults when unset. */
    fun loadSettings(): Settings = Settings(
        musicEnabled = prefs.getBoolean(KEY_MUSIC, true),
        soundEnabled = prefs.getBoolean(KEY_SOUND, true),
        vibrationEnabled = prefs.getBoolean(KEY_VIBRATION, true)
    )

    /** Persists the player's preferences. */
    fun saveSettings(settings: Settings) {
        runCatching {
            prefs.edit()
                .putBoolean(KEY_MUSIC, settings.musicEnabled)
                .putBoolean(KEY_SOUND, settings.soundEnabled)
                .putBoolean(KEY_VIBRATION, settings.vibrationEnabled)
                .apply()
        }
    }

    companion object {
        const val PREFS_NAME = "number_merge_prefs"
        const val KEY_STATE = "game_state"
        const val KEY_MUSIC = "music_enabled"
        const val KEY_SOUND = "sound_enabled"
        const val KEY_VIBRATION = "vibration_enabled"

        /** Today's date key (yyyy-MM-dd) used to gate the daily gift. */
        fun todayKey(now: Date = Date()): String =
            SimpleDateFormat("yyyy-MM-dd", Locale.US).format(now)
    }
}
