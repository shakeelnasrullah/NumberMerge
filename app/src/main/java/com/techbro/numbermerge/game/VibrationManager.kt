package com.techbro.numbermerge.game

import android.content.Context
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.util.Log

/**
 * The haptic feedback the game can produce.
 *
 * Each entry maps to a distinct physical sensation so the player can tell the actions apart
 * without looking at the screen.
 */
enum class Haptic {
    /** A light tick for a tile sliding. */
    LIGHT,

    /** A firmer pulse for a successful merge. */
    MEDIUM,

    /** A heavier double pulse for level completion. */
    HEAVY,

    /** A short rejection buzz for an invalid move. */
    REJECT
}

/**
 * Owns the device vibrator and decides whether feedback is actually emitted.
 *
 * The [enabled] flag is checked here rather than at every call site, so a single switch
 * reliably silences every haptic in the app. Every call is wrapped in a try/catch: the
 * vibrator is a system service that can be unavailable or restricted, and failing to vibrate
 * must never interrupt the game.
 */
class VibrationManager(context: Context) {

    private val vibrator: Vibrator? = resolveVibrator(context.applicationContext)

    /** Whether haptics are emitted. Toggled by the player from the pause dialog. */
    var enabled: Boolean = true

    /** Plays the given haptic, if haptics are enabled and the device supports them. */
    fun perform(haptic: Haptic) {
        if (!enabled) return
        val device = vibrator ?: return
        if (!device.hasVibrator()) return

        try {
            device.vibrate(effectFor(haptic))
        } catch (e: Exception) {
            Log.w(TAG, "Unable to vibrate", e)
        }
    }

    /** Builds the platform effect for a haptic. */
    private fun effectFor(haptic: Haptic): VibrationEffect {
        // Each pattern is a list of on/off durations in milliseconds. The first entry is the
        // initial delay, which is always zero.
        val pattern = when (haptic) {
            Haptic.LIGHT -> longArrayOf(0, 12)
            Haptic.MEDIUM -> longArrayOf(0, 28)
            // A short gap between the two pulses gives the heavy pattern its double-beat.
            Haptic.HEAVY -> longArrayOf(0, 45, 60, 45)
            Haptic.REJECT -> longArrayOf(0, 18, 40, 18)
        }
        val amplitude = when (haptic) {
            Haptic.LIGHT -> 80
            Haptic.MEDIUM -> 160
            Haptic.HEAVY -> 255
            Haptic.REJECT -> 120
        }

        // The amplitude array has one entry per timing entry: silence during the gaps and
        // the chosen strength during each pulse.
        val amplitudes = IntArray(pattern.size) { index ->
            if (index % 2 == 1) amplitude else 0
        }

        return VibrationEffect.createWaveform(pattern, amplitudes, -1)
    }

    /** Finds the vibrator through the platform's vibrator manager. */
    private fun resolveVibrator(context: Context): Vibrator? = try {
        val manager = context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
        manager?.defaultVibrator
    } catch (e: Exception) {
        Log.w(TAG, "Unable to resolve the vibrator", e)
        null
    }

    companion object {
        private const val TAG = "VibrationManager"
    }
}
