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

    // ------------------------------------------------------------------ audio settings

    /** True when background music should play. */
    var musicEnabled: Boolean
        get() = prefs.getBoolean(KEY_MUSIC, true)
        set(value) {
            prefs.edit().putBoolean(KEY_MUSIC, value).apply()
        }

    /** True when sound effects should play. */
    var soundEnabled: Boolean
        get() = prefs.getBoolean(KEY_SOUND, true)
        set(value) {
            prefs.edit().putBoolean(KEY_SOUND, value).apply()
        }

    companion object {
        const val PREFS_NAME = "number_merge_prefs"
        const val KEY_STATE = "game_state"
        const val KEY_MUSIC = "music_enabled"
        const val KEY_SOUND = "sound_enabled"

        /** Today's date key (yyyy-MM-dd) used to gate the daily gift. */
        fun todayKey(now: Date = Date()): String =
            SimpleDateFormat("yyyy-MM-dd", Locale.US).format(now)
    }
}
