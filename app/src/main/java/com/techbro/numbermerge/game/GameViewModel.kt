package com.techbro.numbermerge.game

import android.app.Application
import androidx.compose.runtime.Immutable
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlin.random.Random

/** Where a tile currently is in the move animation. */
enum class TilePhase { IDLE, SLIDING, MERGING, SPAWNING }

/**
 * A tile as it should currently be drawn. The logical board is authoritative; this is only
 * the presentation projection used while a move is animating.
 */
@Immutable
data class RenderedTile(
    val id: Long,
    val value: Int,
    val row: Int,
    val col: Int,
    /** Origin cell the tile slid from; equals [row]/[col] when the tile did not move. */
    val fromRow: Int = row,
    val fromCol: Int = col,
    val phase: TilePhase = TilePhase.IDLE,
    /** Set when the tile absorbed another tile and should fade out. */
    val absorbed: Boolean = false,
    val chain: Boolean = false
)

/** A burst of sparks emitted from a merged cell. */
@Immutable
data class Spark(
    val id: Long,
    val cell: Cell,
    val color: Long,
    val born: Long,
    /** Pre-computed launch angle in radians so the particle keeps a stable trajectory. */
    val angle: Float
)

/** UI-facing flags that are not part of the persisted game state. */
data class GameUiState(
    val busy: Boolean = false,
    val shake: Boolean = false,
    val hint: Pair<Cell, Cell>? = null,
    val hintExpiresAt: Long = 0L,
    val bombArmed: Boolean = false,
    val sparks: List<Spark> = emptyList(),
    val toast: String? = null,
    val dialog: GameDialog = GameDialog.NONE,
    /** The overlay the rules sheet was opened from, so it can be restored on close. */
    val previousDialog: GameDialog = GameDialog.NONE,
    /** The player's audio and haptic preferences. */
    val settings: Settings = Settings.Default
)

enum class GameDialog {
    NONE,
    WIN,
    LOSE,
    PAUSE,
    GIFT,
    HOW_TO_PLAY,
    AUTO_MERGE,
    BOMB_CONFIRM
}

/**
 * Holds the game state, sequences the move animations and persists progress.
 */
class GameViewModel(app: Application) : AndroidViewModel(app) {

    private val storage = GameStorage(app)
    private val random = Random.Default

    /** Owns every audio resource: background music and the one-shot effects. */
    private val audio = AudioManager(app)

    /** Owns the device vibrator and applies the player's haptic preference. */
    private val vibration = VibrationManager(app)

    private val _state = MutableStateFlow(loadInitialState())
    val state: StateFlow<GameState> = _state.asStateFlow()

    private val _tiles = MutableStateFlow(buildTiles(_state.value.grid))
    val tiles: StateFlow<List<RenderedTile>> = _tiles.asStateFlow()

    private val _ui = MutableStateFlow(GameUiState(settings = storage.loadSettings()))
    val ui: StateFlow<GameUiState> = _ui.asStateFlow()

    private var tileIdCounter = 1L
    private var sparkIdCounter = 1L
    private var animationJob: Job? = null
    private var toastJob: Job? = null
    private var persistJob: Job? = null

    init {
        // Apply the persisted preferences to the audio and vibration managers so the mute
        // state is honoured from the very first play attempt.
        applySettingsToManagers(_ui.value.settings)
    }

    /** Pushes the player's preferences into the audio and vibration managers. */
    private fun applySettingsToManagers(settings: Settings) {
        audio.musicEnabled = settings.musicEnabled
        audio.soundEnabled = settings.soundEnabled
        vibration.enabled = settings.vibrationEnabled
    }

    private fun loadInitialState(): GameState {
        val restored = storage.load() ?: return GameLogic.newBoard(1, random)
        // A restored game that was paused or finished resumes as playable; the overlay is
        // re-shown by the UI when the phase requires it.
        return when (restored.phase) {
            GamePhase.PLAYING -> restored
            GamePhase.PAUSED -> restored.copy(phase = GamePhase.PLAYING)
            GamePhase.WON, GamePhase.LOST -> restored.copy(phase = GamePhase.PLAYING)
        }
    }

    private fun buildTiles(grid: List<List<Int>>): List<RenderedTile> = buildList {
        grid.forEachIndexed { r, row ->
            row.forEachIndexed { c, value ->
                if (value != 0) {
                    add(RenderedTile(id = tileIdCounter++, value = value, row = r, col = c))
                }
            }
        }
    }

    // ------------------------------------------------------------------ public API

    // ------------------------------------------------------------------ audio

    /**
     * Starts the background music if the player has it enabled.
     *
     * Safe to call any number of times: the [AudioManager] keeps a single player alive, so
     * the music never duplicates.
     */
    fun startBackgroundMusic() {
        audio.startMusic()
    }

    /** Pauses the background music, keeping the player ready for a resume. */
    fun pauseBackgroundMusic() {
        audio.pauseMusic()
    }

    /** Resumes the background music after a pause. */
    fun resumeBackgroundMusic() {
        audio.resumeMusic()
    }

    /** Stops and releases the background music entirely. */
    fun stopBackgroundMusic() {
        audio.stopMusic()
    }

    /** Plays the combo sting. Repeated combos never stack — the manager enforces that. */
    fun playComboSound() {
        audio.play(AudioManager.Sfx.COMBO)
    }

    /** Plays the hint sound. */
    fun playHintSound() {
        audio.play(AudioManager.Sfx.HINT)
    }

    /** Plays the level-complete fanfare. */
    fun playWinSound() {
        audio.play(AudioManager.Sfx.WIN)
    }

    // ------------------------------------------------------------------ haptics

    /** Emits a haptic, honouring the player's vibration preference. */
    fun performHaptic(haptic: Haptic) {
        vibration.perform(haptic)
    }

    // ------------------------------------------------------------------ settings

    /**
     * Replaces the player's preferences, persists them and applies them to the audio and
     * vibration managers.
     *
     * The whole [Settings] value is written at once so the persisted state can never end up
     * half-updated.
     */
    fun updateSettings(settings: Settings) {
        storage.saveSettings(settings)
        applySettingsToManagers(settings)
        _ui.update { it.copy(settings = settings) }
    }

    /** Turns background music on or off. */
    fun setMusicEnabled(enabled: Boolean) {
        val updated = _ui.value.settings.copy(musicEnabled = enabled)
        updateSettings(updated)
        // The managers need to act on the change, not just remember it.
        audio.applyMusicEnabled()
    }

    /** Turns sound effects on or off. */
    fun setSoundEnabled(enabled: Boolean) {
        val updated = _ui.value.settings.copy(soundEnabled = enabled)
        updateSettings(updated)
        audio.applySoundEnabled()
    }

    /** Turns haptic feedback on or off. */
    fun setVibrationEnabled(enabled: Boolean) {
        updateSettings(_ui.value.settings.copy(vibrationEnabled = enabled))
    }

    fun swipe(direction: Direction) {
        val current = _state.value
        if (current.phase != GamePhase.PLAYING) return
        if (_ui.value.busy) return

        val result = GameLogic.slide(current.grid, direction)
        if (!result.changed) {
            triggerInvalidMove()
            return
        }

        // A tile sliding is a light tick.
        performHaptic(Haptic.LIGHT)

        // Each merge in the swipe is scored with the chain multiplier: the Nth merge of a
        // swipe is worth base * (N + 1).
        val mergeValues = GameLogic.mergeValues(current.grid, direction)
        val moveScore = GameLogic.scoreWithCombo(mergeValues)
        val baseScore = result.gainedScore
        val mergeCount = mergeValues.size

        animationJob?.cancel()
        animationJob = viewModelScope.launch {
            _ui.update { it.copy(busy = true) }

            // ---- phase 1: slide -------------------------------------------------
            val sliding = applySlideProjection(current, result)
            _tiles.value = sliding
            delay(Anim.Slide)

            // ---- phase 2: merge ------------------------------------------------
            val mergedState = current.copy(
                grid = result.grid,
                score = current.score + moveScore,
                movesMade = current.movesMade + 1,
                totalMerges = current.totalMerges + mergeCount,
                bestTile = maxOf(current.bestTile, result.grid.flatten().maxOrNull() ?: 0),
                bestScore = maxOf(current.bestScore, current.score + moveScore),
                undoStack = buildUndoStack(current)
            )
            _state.value = mergedState
            _tiles.value = buildMergeProjection(mergedState, result)
            if (result.mergedCells.isNotEmpty()) {
                // A merge gets a firmer pulse than the slide that led to it.
                performHaptic(Haptic.MEDIUM)
                emitSparks(result.mergedCells.first(), result.grid[result.mergedCells.first().row][result.mergedCells.first().col])
                delay(Anim.Merge)
            }

            // ---- phase 3: cascades ---------------------------------------------
            val cascades = GameLogic.resolveAllCascades(
                mergedState.grid,
                result.absorbedCells.toSet()
            )
            if (cascades.waves.isNotEmpty()) {
                var cascadeScore = mergedState.score
                var cascadeGems = mergedState.gems
                var cascadeMerges = mergedState.totalMerges
                var comboCount = mergeCount
                var chainTiles = _tiles.value
                for (wave in cascades.waves) {
                    comboCount += 1
                    cascadeMerges += 1
                    cascadeScore += wave.gainedScore * GameLogic.comboMultiplier(comboCount - 1)
                    chainTiles = applyCascadeProjection(chainTiles, wave)
                    _state.value = mergedState.copy(
                        grid = wave.grid,
                        score = cascadeScore,
                        totalMerges = cascadeMerges,
                        bestTile = maxOf(mergedState.bestTile, wave.value),
                        bestScore = maxOf(mergedState.bestScore, cascadeScore)
                    )
                    _tiles.value = chainTiles
                    emitSparks(wave.mergedCell, wave.value)
                    delay(Anim.Cascade)
                }
                val gemBonus = GameLogic.comboGemBonus(comboCount - 1)
                cascadeGems += gemBonus
                val finalState = _state.value.copy(gems = cascadeGems)
                _state.value = finalState
                if (comboCount >= 2) {
                    playComboSound()
                    _state.update {
                        it.copy(
                            comboEvent = ComboEvent(
                                comboCount = comboCount,
                                gained = cascadeScore - current.score,
                                cell = result.mergedCells.firstOrNull() ?: Cell(0, 0),
                                value = result.grid.flatten().maxOrNull() ?: 0,
                                chain = true
                            )
                        )
                    }
                }
            } else if (mergeCount >= 2) {
                // A single swipe with several merges is already a combo, even without cascades.
                playComboSound()
                _state.update {
                    it.copy(
                        comboEvent = ComboEvent(
                            comboCount = mergeCount,
                            gained = moveScore - baseScore,
                            cell = result.mergedCells.firstOrNull() ?: Cell(0, 0),
                            value = result.grid.flatten().maxOrNull() ?: 0,
                            chain = false
                        )
                    )
                }
            }

            // ---- phase 4: spawn ------------------------------------------------
            val stateAfterMerges = _state.value
            val spawnCell = GameLogic.randomEmptyCell(stateAfterMerges.grid, random)
            var finalState = stateAfterMerges
            if (spawnCell != null) {
                val spawnValue = GameLogic.spawnValue(random)
                val grid = stateAfterMerges.grid.map { it.toMutableList() }.also {
                    it[spawnCell.row][spawnCell.col] = spawnValue
                }
                finalState = stateAfterMerges.copy(grid = grid.map { it.toList() })
                _state.value = finalState
                _tiles.value = _tiles.value + RenderedTile(
                    id = tileIdCounter++,
                    value = spawnValue,
                    row = spawnCell.row,
                    col = spawnCell.col,
                    phase = TilePhase.SPAWNING
                )
                delay(Anim.Spawn)
            }

            // ---- phase 5: settle -----------------------------------------------
            _tiles.value = buildTiles(finalState.grid)
            _state.value = finalState

            // ---- phase 6: outcomes ----------------------------------------------
            val outcome = GameLogic.evaluateOutcome(finalState.grid, finalState.target())
            val settled = finalState.copy(phase = outcome)
            _state.value = settled
            if (outcome == GamePhase.WON) {
                playWinSound()
                performHaptic(Haptic.HEAVY)
            }
            _ui.update {
                it.copy(
                    busy = false,
                    dialog = when (outcome) {
                        GamePhase.WON -> GameDialog.WIN
                        GamePhase.LOST -> GameDialog.LOSE
                        else -> it.dialog
                    }
                )
            }
            persist()
        }
    }

    fun undo() {
        val current = _state.value
        if (_ui.value.busy) return
        if (current.phase != GamePhase.PLAYING) return
        val entry = current.undoStack.lastOrNull() ?: return
        animationJob?.cancel()
        animationJob = viewModelScope.launch {
            _ui.update { it.copy(busy = true) }
            _state.value = current.copy(
                grid = entry.grid,
                score = entry.score,
                gems = entry.gems,
                level = entry.level,
                phase = entry.phase,
                bestTile = entry.bestTile,
                movesMade = entry.movesMade,
                totalMerges = entry.totalMerges,
                undoStack = current.undoStack.dropLast(1),
                comboEvent = null
            )
            _tiles.value = buildTiles(entry.grid)
            delay(Anim.Slide)
            _ui.update { it.copy(busy = false) }
            persist()
        }
    }

    fun pause() {
        if (_state.value.phase != GamePhase.PLAYING) return
        _state.update { it.copy(phase = GamePhase.PAUSED) }
        _ui.update { it.copy(dialog = GameDialog.PAUSE) }
        // Duck the audio while the game is paused so nothing keeps playing behind the overlay.
        audio.pauseAll()
        persist()
    }

    fun resume() {
        if (_state.value.phase != GamePhase.PAUSED) return
        _state.update { it.copy(phase = GamePhase.PLAYING) }
        _ui.update { it.copy(dialog = GameDialog.NONE) }
        // Bring the background music back — it was paused, not destroyed, so this resumes
        // the existing player instead of creating a second one.
        audio.resumeAll()
        persist()
    }

    /**
     * Restarts the current level with a fresh board. The run stats (score, gems, best) carry
     * over, matching the level progression behaviour.
     */
    fun restart() {
        val current = _state.value
        animationJob?.cancel()
        // Cut any lingering effect so a restart never overlaps the previous run's audio.
        audio.stopEffects()
        animationJob = viewModelScope.launch {

            _ui.update { it.copy(busy = true, dialog = GameDialog.NONE, hint = null, bombArmed = false) }
            val fresh = GameLogic.newBoard(current.level, random)
            _state.value = fresh.copy(
                score = current.score,
                gems = current.gems,
                bestTile = maxOf(current.bestTile, fresh.highestTile()),
                bestScore = maxOf(current.bestScore, current.score),
                totalMerges = current.totalMerges,
                phase = GamePhase.PLAYING,
                undoStack = emptyList()
            )
            _tiles.value = buildTiles(fresh.grid)
            delay(Anim.Spawn)
            _ui.update { it.copy(busy = false) }
            persist()
        }
    }

    fun nextLevel() {
        val current = _state.value
        val nextLevelNumber = current.level + 1
        animationJob?.cancel()
        animationJob = viewModelScope.launch {
            _ui.update { it.copy(busy = true, dialog = GameDialog.NONE, hint = null, bombArmed = false) }
            val fresh = GameLogic.newBoard(nextLevelNumber, random)
            _state.value = fresh.copy(
                score = current.score,
                gems = current.gems,
                bestTile = maxOf(current.bestTile, fresh.highestTile()),
                bestScore = maxOf(current.bestScore, current.score),
                totalMerges = current.totalMerges,
                phase = GamePhase.PLAYING,
                undoStack = emptyList()
            )
            _tiles.value = buildTiles(fresh.grid)
            delay(Anim.Spawn)
            _ui.update { it.copy(busy = false) }
            persist()
        }
    }

    /**
     * Closes the current dialog. When the game itself was paused, dismissing the dialog also
     * resumes play so the board never stays frozen behind a closed overlay.
     */
    fun dismissDialog() {
        _ui.update { it.copy(dialog = GameDialog.NONE) }
        if (_state.value.phase == GamePhase.PAUSED) {
            _state.update { it.copy(phase = GamePhase.PLAYING) }
            // The pause stopped the music, so restore it now that play continues.
            audio.resumeAll()
            persist()
        }
    }

    fun showDialog(dialog: GameDialog) {
        _ui.update { it.copy(dialog = dialog) }
    }

    /** Opens the rules sheet on top of whatever overlay is currently shown. */
    fun showHowToPlay() {
        _ui.update { it.copy(previousDialog = it.dialog, dialog = GameDialog.HOW_TO_PLAY) }
    }

    /** Closes the rules sheet and returns to the overlay it was opened from. */
    fun closeHowToPlay() {
        _ui.update { it.copy(dialog = it.previousDialog) }
    }

    // ------------------------------------------------------------------ hint

    /** Highlights an adjacent equal pair that could be merged. */
    fun useHint() {
        val current = _state.value
        if (current.phase != GamePhase.PLAYING) return
        val hint = GameLogic.findHint(current.grid)
        if (hint == null) {
            showToast("No merges available")
            return
        }
        playHintSound()
        _ui.update { it.copy(hint = hint, hintExpiresAt = Long.MAX_VALUE) }
        viewModelScope.launch {
            delay(2500)
            _ui.update { it.copy(hint = null, hintExpiresAt = 0L) }
        }
    }

    /** Opens the confirmation dialog for spending gems on an automatic merge. */
    fun requestAutoMerge() {
        val current = _state.value
        if (current.phase != GamePhase.PLAYING) return
        val hint = GameLogic.findHint(current.grid)
        if (hint == null) {
            showToast("No merges available")
            return
        }
        if (current.gems < COST_AUTO_MERGE) {
            showToast("Need $COST_AUTO_MERGE gems")
            return
        }
        _ui.update { it.copy(dialog = GameDialog.AUTO_MERGE) }
    }

    /** Performs the hinted merge, spending gems. */
    fun confirmAutoMerge() {
        val current = _state.value
        if (current.phase != GamePhase.PLAYING) return
        val hint = GameLogic.findHint(current.grid)
        if (hint == null) {
            _ui.update { it.copy(dialog = GameDialog.NONE) }
            return
        }
        if (current.gems < COST_AUTO_MERGE) {
            _ui.update { it.copy(dialog = GameDialog.NONE) }
            showToast("Not enough gems")
            return
        }
        val direction = GameLogic.directionToMerge(current.grid, hint.first, hint.second)
        if (direction == null) {
            _ui.update { it.copy(dialog = GameDialog.NONE) }
            return
        }
        _state.update { it.copy(gems = it.gems - COST_AUTO_MERGE) }
        _ui.update { it.copy(dialog = GameDialog.NONE, hint = null) }
        swipe(direction)
    }

    // ------------------------------------------------------------------ gift

    fun claimGift() {
        val current = _state.value
        val today = GameStorage.todayKey()
        if (current.lastGiftDate == today) {
            showToast("Already claimed today")
            return
        }
        _state.update {
            it.copy(gems = it.gems + GIFT_AMOUNT, lastGiftDate = today)
        }
        _ui.update { it.copy(dialog = GameDialog.NONE) }
        showToast("+$GIFT_AMOUNT gems")
        persist()
    }

    /** The placeholder "watch an ad" reward path. */
    fun claimAdGift() {
        _ui.update { it.copy(dialog = GameDialog.NONE) }
        showToast("Ads coming soon — claim the free daily gift")
    }

    // ------------------------------------------------------------------ bomb

    fun enterBombMode() {
        val current = _state.value
        if (current.phase != GamePhase.PLAYING) return
        if (current.gems < COST_BOMB) {
            showToast("Need $COST_BOMB gems")
            return
        }
        _ui.update { it.copy(bombArmed = true, dialog = GameDialog.NONE) }
        showToast("Tap a tile to destroy it")
    }

    fun cancelBombMode() {
        _ui.update { it.copy(bombArmed = false) }
    }

    /** Destroys the tile at [row]/[col] and replaces it with a fresh spawn. */
    fun selectBombTarget(row: Int, col: Int) {
        val current = _state.value
        if (!_ui.value.bombArmed) return
        if (current.phase != GamePhase.PLAYING) return
        if (current.gems < COST_BOMB) {
            _ui.update { it.copy(bombArmed = false) }
            showToast("Not enough gems")
            return
        }
        if (current.valueAt(row, col) == 0) {
            showToast("Pick a tile to destroy")
            return
        }
        val grid = current.grid.map { it.toMutableList() }
        grid[row][col] = 0
        val spawnCell = GameLogic.randomEmptyCell(grid.map { it.toList() }, random)
        var newGrid = grid.map { it.toList() }
        if (spawnCell != null) {
            newGrid = newGrid.map { it.toMutableList() }.also {
                it[spawnCell.row][spawnCell.col] = GameLogic.spawnValue(random)
            }
        }
        _state.update {
            it.copy(
                grid = newGrid,
                gems = it.gems - COST_BOMB,
                bombUsed = true
            )
        }
        _tiles.value = buildTiles(newGrid)
        _ui.update { it.copy(bombArmed = false) }
        showToast("Tile destroyed")
        persist()
    }

    // ------------------------------------------------------------------ helpers

    private fun buildUndoStack(state: GameState): List<UndoEntry> {
        val entry = UndoEntry(
            grid = state.grid,
            score = state.score,
            gems = state.gems,
            level = state.level,
            phase = state.phase,
            bestTile = state.bestTile,
            movesMade = state.movesMade,
            totalMerges = state.totalMerges
        )
        return (state.undoStack + entry).takeLast(GameLogic.MAX_UNDO)
    }

    private fun applySlideProjection(state: GameState, result: MoveResult): List<RenderedTile> {
        // Reverse map: origin cell -> destination cell.
        val destinations = result.slideOffsets.entries.associate { (destination, origin) -> origin to destination }
        return buildList {
            state.grid.forEachIndexed { r, row ->
                row.forEachIndexed { c, value ->
                    if (value == 0) return@forEachIndexed
                    val origin = Cell(r, c)
                    val destination = destinations[origin] ?: origin
                    add(
                        RenderedTile(
                            id = tileIdCounter++,
                            value = value,
                            row = destination.row,
                            col = destination.col,
                            fromRow = r,
                            fromCol = c,
                            phase = TilePhase.SLIDING
                        )
                    )
                }
            }
        }
    }

    private fun buildMergeProjection(state: GameState, result: MoveResult): List<RenderedTile> {
        val absorbedSet = result.absorbedCells.toSet()
        val destinations = result.slideOffsets.entries.associate { (destination, origin) -> origin to destination }
        return buildList {
            state.grid.forEachIndexed { r, row ->
                row.forEachIndexed { c, value ->
                    if (value == 0) return@forEachIndexed
                    val cell = Cell(r, c)
                    val destination = destinations[cell] ?: cell
                    add(
                        RenderedTile(
                            id = tileIdCounter++,
                            value = value,
                            row = destination.row,
                            col = destination.col,
                            fromRow = r,
                            fromCol = c,
                            phase = if (destination in absorbedSet) TilePhase.MERGING else TilePhase.IDLE,
                            absorbed = destination in absorbedSet
                        )
                    )
                }
            }
            // Merged tiles are new surfaces sitting on the destination cell.
            for (cell in result.mergedCells) {
                add(
                    RenderedTile(
                        id = tileIdCounter++,
                        value = result.grid[cell.row][cell.col],
                        row = cell.row,
                        col = cell.col,
                        phase = TilePhase.MERGING
                    )
                )
            }
        }
    }

    private fun applyCascadeProjection(
        tiles: List<RenderedTile>,
        wave: CascadeWave
    ): List<RenderedTile> {
        val updated = tiles.map { tile ->
            when {
                tile.row == wave.absorbedCell.row && tile.col == wave.absorbedCell.col ->
                    tile.copy(phase = TilePhase.MERGING, absorbed = true)
                else -> tile
            }
        }
        return updated + RenderedTile(
            id = tileIdCounter++,
            value = wave.value,
            row = wave.mergedCell.row,
            col = wave.mergedCell.col,
            phase = TilePhase.MERGING,
            chain = true
        )
    }

    private fun emitSparks(cell: Cell, value: Int) {
        val color = if (value >= 128) 0xFFFFD24AL else 0xFFFFFFFFL
        val count = 10
        val now = System.currentTimeMillis()
        val burst = (0 until count).map {
            Spark(
                id = sparkIdCounter++,
                cell = cell,
                color = color,
                born = now,
                angle = random.nextFloat() * (2f * Math.PI).toFloat()
            )
        }
        _ui.update { it.copy(sparks = it.sparks + burst) }
        viewModelScope.launch {
            delay(Anim.Particles)
            _ui.update { ui -> ui.copy(sparks = ui.sparks.filterNot { s -> burst.any { it.id == s.id } }) }
        }
    }

    private fun triggerInvalidMove() {
        // A rejected move gets its own buzz so it feels different from a valid one.
        performHaptic(Haptic.REJECT)
        _ui.update { it.copy(shake = true, toast = "No moves!") }
        viewModelScope.launch {
            delay(Anim.Shake)
            _ui.update { it.copy(shake = false) }
        }
        showToast("No moves!")
    }

    fun showToast(message: String) {
        toastJob?.cancel()
        _ui.update { it.copy(toast = message) }
        toastJob = viewModelScope.launch {
            delay(1400)
            _ui.update { it.copy(toast = null) }
        }
    }

    fun consumeComboEvent() {
        _state.update { it.copy(comboEvent = null) }
    }

    /** Debounced persistence so rapid mutations do not hammer SharedPreferences. */
    private fun persist() {
        persistJob?.cancel()
        persistJob = viewModelScope.launch {
            delay(300)
            storage.save(_state.value)
        }
    }

    override fun onCleared() {
        super.onCleared()
        storage.save(_state.value)
        // Release the media resources so nothing keeps playing once the game is gone.
        audio.release()
    }

    companion object {
        const val COST_AUTO_MERGE = 50
        const val COST_BOMB = 100
        const val GIFT_AMOUNT = 50
        const val GIFT_AD_AMOUNT = 100
    }
}

/** Animation durations in milliseconds. */
object Anim {
    const val Slide = 120L
    const val Merge = 160L
    const val Spawn = 140L
    const val Cascade = 160L
    const val Shake = 220L
    const val Particles = 450L
}
