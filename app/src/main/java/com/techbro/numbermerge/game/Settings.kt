package com.techbro.numbermerge.game

import androidx.compose.runtime.Immutable

/**
 * The player's preferences for audio and haptic feedback.
 *
 * This is a single immutable value rather than three loose booleans so that every consumer
 * reads one consistent snapshot and so a new preference can be added without touching the
 * consumers. The defaults match the game's out-of-the-box experience: everything on.
 */
@Immutable
data class Settings(
    /** Background music plays while the game is running. */
    val musicEnabled: Boolean = true,
    /** Sound effects play for merges, hints and level completion. */
    val soundEnabled: Boolean = true,
    /** The phone vibrates in response to player actions. */
    val vibrationEnabled: Boolean = true
) {
    companion object {
        /** The settings a fresh install starts with. */
        val Default = Settings()
    }
}
