package com.techbro.numbermerge.game

import android.content.Context
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.media.SoundPool
import android.util.Log
import com.techbro.numbermerge.R

/**
 * Owns every audio resource in the app.
 *
 * Two separate paths are used because they have very different requirements:
 *
 * - **Background music** is a long, looping stream. It uses a [MediaPlayer] because it needs
 *   seamless looping and streaming decode. Exactly one instance can ever exist: [startMusic]
 *   is a no-op when a player is already alive, so repeated calls cannot stack players.
 * - **Sound effects** are short one-shots. They use a [SoundPool] because it preloads the
 *   decoded audio into memory, giving near-zero latency. Overlap is prevented here rather
 *   than by the pool: a running stream of the same effect is stopped before it is replayed,
 *   and a minimum interval between triggers stops a burst of sound from rapid events.
 *
 * Every operation is defensive. A missing or corrupt resource, or any failure inside the
 * media stack, is logged and swallowed — the game must never crash or stall because of audio.
 */
class AudioManager(context: Context) {

    private val appContext = context.applicationContext

    /** The single background music player. Null whenever music is stopped or unavailable. */
    private var musicPlayer: MediaPlayer? = null

    /** Preloaded one-shot effects. May be null if the pool could not be created. */
    private var soundPool: SoundPool? = null

    /** Sound id -> sample id, for the effects that are actually loaded. */
    private val soundIds = mutableMapOf<Sfx, Int>()

    /** Sample id -> loaded flag, so a failed load is never retried. */
    private val loadedSounds = mutableSetOf<Int>()

    /**
     * Stream id -> the effect that stream is playing.
     *
     * [SoundPool] happily starts a second stream of the same sample, so overlap has to be
     * prevented here: a stream that is still running is stopped before the effect is replayed,
     * and a new stream replaces the entry for its effect.
     */
    private val activeStreams = mutableMapOf<Int, Sfx>()

    /** Effect -> the elapsed-realtime timestamp of its last trigger. */
    private val lastPlayedAt = mutableMapOf<Sfx, Long>()

    /**
     * Effect -> the minimum time between two triggers, in milliseconds.
     *
     * The combo sting is the busiest sound in the game, so it gets the longest guard. A
     * trigger that arrives inside the window is dropped rather than delayed, which keeps the
     * audio in step with the action the player actually sees.
     */
    private val minIntervalMs = mapOf(
        Sfx.COMBO to 250L,
        Sfx.HINT to 150L,
        Sfx.WIN to 500L
    )

    /** The effects the app plays. */
    enum class Sfx { COMBO, HINT, WIN }

    /** True while the background music player exists and is alive. */
    private val isMusicPlaying: Boolean
        get() = musicPlayer?.let { player ->
            runCatching { player.isPlaying }.getOrDefault(false)
        } ?: false

    /** Whether background music is allowed to play. */
    var musicEnabled: Boolean = true

    /** Whether sound effects are allowed to play. */
    var soundEnabled: Boolean = true

    init {
        buildSoundPool()
    }

    // ------------------------------------------------------------------ sound effects

    /**
     * Builds the [SoundPool] and loads every effect. Each load is checked: a resource that
     * fails to load is remembered as unavailable so it is never asked for again and simply
     * plays no sound.
     */
    private fun buildSoundPool() {
        val attributes = AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_GAME)
            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
            .build()

        val pool = try {
            SoundPool.Builder()
                .setMaxStreams(4)
                .setAudioAttributes(attributes)
                .build()
        } catch (e: Exception) {
            Log.w(TAG, "Unable to create SoundPool", e)
            null
        }
        soundPool = pool ?: return

        pool.setOnLoadCompleteListener { _, sampleId, status ->
            if (status == 0) {
                loadedSounds.add(sampleId)
            } else {
                Log.w(TAG, "Failed to load sound $sampleId (status $status)")
            }
        }

        loadSound(Sfx.COMBO, R.raw.combo)
        loadSound(Sfx.HINT, R.raw.hint)
        loadSound(Sfx.WIN, R.raw.win)
    }

    /**
     * Loads one effect into the pool. A failure here is not fatal — the effect is simply
     * skipped, and the game continues in silence.
     */
    private fun loadSound(sfx: Sfx, resId: Int) {
        val pool = soundPool ?: return
        try {
            val sampleId = pool.load(appContext, resId, 1)
            soundIds[sfx] = sampleId
        } catch (e: Exception) {
            Log.w(TAG, "Unable to load ${sfx.name} (res $resId)", e)
        }
    }

    /**
     * Plays a one-shot effect.
     *
     * The sound is skipped when effects are muted, when the sound is not loaded, when the
     * pool is unavailable, or when the same effect was triggered again within the minimum
     * interval — the guard that stops a burst of sound from rapid repeated events.
     *
     * If the same effect is already sounding, the running stream is stopped and restarted
     * rather than layered on top of it, so the effect never overlaps itself.
     */
    fun play(sfx: Sfx) {
        if (!soundEnabled) return
        val pool = soundPool ?: return
        val sampleId = soundIds[sfx] ?: return
        if (!loadedSounds.contains(sampleId)) return

        // Rate limit: ignore a trigger that arrives too soon after the previous one.
        val now = android.os.SystemClock.elapsedRealtime()
        val lastPlayed = lastPlayedAt[sfx] ?: 0L
        if (now - lastPlayed < (minIntervalMs[sfx] ?: 0L)) return
        lastPlayedAt[sfx] = now

        try {
            // Stop any stream of this effect that is still running so the new one replaces
            // it instead of overlapping. The keys are copied first because the map is
            // mutated while the streams are being stopped.
            val stale = activeStreams.filterValues { it == sfx }.keys.toList()
            stale.forEach { streamId ->
                runCatching { pool.stop(streamId) }
                activeStreams.remove(streamId)
            }

            val streamId = pool.play(sampleId, 1f, 1f, 1, 0, 1f)
            if (streamId == 0) return
            activeStreams[streamId] = sfx
        } catch (e: Exception) {
            Log.w(TAG, "Unable to play ${sfx.name}", e)
        }
    }

    /**
     * Stops any effect that is currently sounding. Used when the player pauses or the game
     * restarts so a half-finished sting does not bleed into the next screen.
     */
    fun stopEffects() {
        val pool = soundPool ?: return
        try {
            activeStreams.keys.forEach { streamId -> runCatching { pool.stop(streamId) } }
            activeStreams.clear()
            pool.autoPause()
        } catch (e: Exception) {
            Log.w(TAG, "Unable to pause effects", e)
        }
    }

    // ------------------------------------------------------------------ background music

    /**
     * Starts the background music.
     *
     * Safe to call repeatedly: when a player is already alive nothing happens, so the music
     * never duplicates. The player is built and prepared synchronously because the file is
     * local; any failure releases the player and leaves the app silent.
     *
     * When music is disabled this releases any existing player instead, so the mute state is
     * always honoured no matter who called.
     */
    fun startMusic() {
        if (!musicEnabled) {
            stopMusic()
            return
        }

        if (musicPlayer != null) {
            // Already created — just make sure it is running.
            resumeMusic()
            return
        }

        val player = try {
            // MediaPlayer.create prepares the source synchronously, which is fine for a local
            // resource and removes any chance of a race with start().
            MediaPlayer.create(appContext, RES_BACKGROUND)
        } catch (e: Exception) {
            Log.w(TAG, "Unable to prepare background music", e)
            null
        }
        if (player == null) {
            Log.w(TAG, "Background music unavailable")
            return
        }

        try {
            player.isLooping = true
            player.setVolume(MUSIC_VOLUME, MUSIC_VOLUME)
            player.start()
            musicPlayer = player
        } catch (e: Exception) {
            Log.w(TAG, "Unable to start background music", e)
            runCatching { player.release() }
            musicPlayer = null
        }
    }

    /** Resumes the background music if it exists but is not currently running. */
    fun resumeMusic() {
        if (!musicEnabled) {
            stopMusic()
            return
        }
        val player = musicPlayer ?: return
        if (isMusicPlaying) return
        try {
            player.start()
        } catch (e: Exception) {
            Log.w(TAG, "Unable to resume background music", e)
        }
    }

    /**
     * Pauses the background music, keeping the player alive so it can be resumed without
     * reloading the file.
     */
    fun pauseMusic() {
        val player = musicPlayer ?: return
        try {
            if (player.isPlaying) player.pause()
        } catch (e: Exception) {
            Log.w(TAG, "Unable to pause background music", e)
        }
    }

    /** Stops and releases the background music player. The next start reloads it from scratch. */
    fun stopMusic() {
        val player = musicPlayer ?: return
        musicPlayer = null
        try {
            player.stop()
        } catch (e: Exception) {
            Log.w(TAG, "Unable to stop background music", e)
        }
        try {
            player.release()
        } catch (e: Exception) {
            Log.w(TAG, "Unable to release background music", e)
        }
    }

    /** True when the background music is currently audible. */
    fun musicIsAudible(): Boolean = isMusicPlaying

    /**
     * Applies the current music toggle.
     *
     * When music is switched on the track is (re)started; when it is switched off any running
     * player is released. This makes the toggle the single authority on whether music plays.
     */
    fun applyMusicEnabled() {
        if (musicEnabled) {
            startMusic()
        } else {
            stopMusic()
        }
    }

    /**
     * Applies the current sound toggle. Switching effects off stops anything currently
     * sounding so a muted game is completely silent.
     */
    fun applySoundEnabled() {
        if (!soundEnabled) {
            stopEffects()
        }
    }

    // ------------------------------------------------------------------ lifecycle

    /**
     * Releases every audio resource. Called when the game is torn down so nothing keeps
     * playing after the app leaves the screen.
     */
    fun release() {
        stopMusic()
        soundPool?.let { pool ->
            try {
                pool.release()
            } catch (e: Exception) {
                Log.w(TAG, "Unable to release SoundPool", e)
            }
        }
        soundPool = null
        soundIds.clear()
        loadedSounds.clear()
        activeStreams.clear()
        lastPlayedAt.clear()
    }

    /** Pauses everything — used when the activity goes to the background. */
    fun pauseAll() {
        pauseMusic()
        stopEffects()
    }

    /** Resumes the background music only — used when the activity comes back. */
    fun resumeAll() {
        resumeMusic()
    }

    companion object {
        private const val TAG = "AudioManager"
        private const val MUSIC_VOLUME = 0.6f
        private val RES_BACKGROUND = R.raw.background
    }
}
