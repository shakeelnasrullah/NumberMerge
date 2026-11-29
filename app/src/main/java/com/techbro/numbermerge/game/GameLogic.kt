package com.techbro.numbermerge.game

import kotlin.random.Random

/**
 * Pure game logic for the merge board. No Compose or Android dependencies so it can be
 * unit tested directly.
 */
object GameLogic {

    /** Maximum number of cascade waves resolved inside a single move. */
    const val MAX_CASCADE_WAVES = 4

    /**
     * When true, a merge result that becomes adjacent to a stationary equal tile merges again
     * in a follow-up wave. Disable with a single flag if the behaviour proves confusing.
     */
    const val CASCADES_ENABLED = true

    const val MAX_UNDO = 20

    // ------------------------------------------------------------------ levels

    /**
     * Level table: level 1-2 are 4x4, level 3+ are 5x6. Targets double from 64 upwards and
     * are capped at 2048; beyond that the level is "mastered" and the target stays at 2048.
     */
    fun levelConfig(level: Int): LevelConfig {
        val safeLevel = level.coerceAtLeast(1)
        return when {
            safeLevel == 1 -> LevelConfig(4, 4, 64)
            safeLevel == 2 -> LevelConfig(4, 4, 128)
            safeLevel == 3 -> LevelConfig(5, 6, 256)
            safeLevel == 4 -> LevelConfig(5, 6, 512)
            else -> {
                // 512 * 2^(level - 5), capped at 2048.
                val shift = (safeLevel - 5).coerceIn(0, 2)
                LevelConfig(5, 6, 512 * (1 shl shift))
            }
        }
    }

    fun levelSize(level: Int): BoardSize {
        val config = levelConfig(level)
        return BoardSize.of(config.rows, config.cols) ?: BoardSize.FOUR_BY_FOUR
    }

    // ------------------------------------------------------------------ board creation

    fun emptyGrid(rows: Int, cols: Int): List<List<Int>> =
        List(rows) { List(cols) { 0 } }

    /** Creates a fresh board for [level] seeded with the level's spawn values. */
    fun newBoard(level: Int, random: Random = Random.Default): GameState {
        val config = levelConfig(level)
        val grid = emptyGrid(config.rows, config.cols).map { it.toMutableList() }
        repeat(minOf(2, config.rows * config.cols)) {
            val cell = randomEmptyCell(grid, random) ?: return@repeat
            grid[cell.row][cell.col] = spawnValue(random)
        }
        val state = GameState(
            grid = grid.map { it.toList() },
            size = BoardSize.of(config.rows, config.cols) ?: BoardSize.FOUR_BY_FOUR,
            level = level
        )
        return state.copy(bestTile = state.highestTile())
    }

    fun randomEmptyCell(grid: List<List<Int>>, random: Random = Random.Default): Cell? {
        val empties = buildList {
            grid.forEachIndexed { r, row ->
                row.forEachIndexed { c, v -> if (v == 0) add(Cell(r, c)) }
            }
        }
        return if (empties.isEmpty()) null else empties[random.nextInt(empties.size)]
    }

    fun spawnValue(random: Random = Random.Default): Int = if (random.nextInt(100) < 90) 2 else 4

    // ------------------------------------------------------------------ sliding

    /**
     * Slides and merges the grid in [direction].
     *
     * Classic 2048 compression is used: tiles are packed towards the direction, then equal
     * neighbours merge. A tile produced by a merge never merges again during the same move.
     *
     * [mergedCells] holds the destination cell of every merge; [absorbedCells] holds the cells
     * whose tiles were consumed; [slideOffsets] maps each destination cell to the cell its
     * tile travelled from so the UI can animate the slide.
     */
    fun slide(grid: List<List<Int>>, direction: Direction): MoveResult {
        val rows = grid.size
        if (rows == 0) return MoveResult(changed = false, grid = grid, gainedScore = 0)
        val cols = grid[0].size
        if (cols == 0) return MoveResult(changed = false, grid = grid, gainedScore = 0)

        val out: List<MutableList<Int>> = emptyGrid(rows, cols).map { it.toMutableList() }
        val mergedCells = mutableListOf<Cell>()
        val absorbedCells = mutableListOf<Cell>()
        val slideOffsets = mutableMapOf<Cell, Cell>()
        var gainedScore = 0
        var changed = false

        for (line in 0 until lineCount(direction, rows, cols)) {
            val indices = lineIndices(direction, line, rows, cols)

            val values = mutableListOf<Int>()
            val origins = mutableListOf<Cell>()
            for (i in indices) {
                val value = grid[i.row][i.col]
                if (value != 0) {
                    values.add(value)
                    origins.add(i)
                }
            }
            if (values.isEmpty()) continue

            val resultValues = mutableListOf<Int>()
            val resultOrigins = mutableListOf<Cell>()
            val resultAbsorbed = mutableListOf<Cell>()

            var k = 0
            while (k < values.size) {
                val v = values[k]
                if (k + 1 < values.size && values[k + 1] == v) {
                    resultValues.add(v * 2)
                    resultOrigins.add(origins[k])
                    resultAbsorbed.add(origins[k + 1])
                    gainedScore += v * 2
                    k += 2
                } else {
                    resultValues.add(v)
                    resultOrigins.add(origins[k])
                    k++
                }
            }

            for (index in resultValues.indices) {
                val target = indices[index]
                out[target.row][target.col] = resultValues[index]
                slideOffsets[target] = resultOrigins[index]
                if (resultOrigins[index] != target) changed = true
                // A destination whose value differs from the value that travelled there is a merge.
                if (resultValues[index] != grid[resultOrigins[index].row][resultOrigins[index].col]) {
                    mergedCells.add(target)
                    // A merge always changes the board, even when the tiles did not move.
                    changed = true
                }
            }
            absorbedCells.addAll(resultAbsorbed)
        }

        return MoveResult(
            changed = changed,
            grid = out,
            gainedScore = gainedScore,
            mergedCells = mergedCells,
            absorbedCells = absorbedCells,
            slideOffsets = slideOffsets
        )
    }

    /**
     * The individual merge values produced by a slide, in merge order. The Nth merge of a swipe
     * scores `base * (N + 1)` so a move with several merges builds a combo multiplier.
     */
    fun mergeValues(grid: List<List<Int>>, direction: Direction): List<Int> {
        val rows = grid.size
        if (rows == 0) return emptyList()
        val cols = grid[0].size
        if (cols == 0) return emptyList()
        val values = mutableListOf<Int>()

        for (line in 0 until lineCount(direction, rows, cols)) {
            val indices = lineIndices(direction, line, rows, cols)
            val lineValues = indices.mapNotNull { grid[it.row][it.col] }.filter { it != 0 }
            var k = 0
            while (k < lineValues.size) {
                val v = lineValues[k]
                if (k + 1 < lineValues.size && lineValues[k + 1] == v) {
                    values.add(v * 2)
                    k += 2
                } else {
                    k++
                }
            }
        }
        return values
    }

    /**
     * Scores a list of merge values with the chain multiplier: the Nth merge of a swipe
     * (0-based) is worth `base * (N + 1)`.
     */
    fun scoreWithCombo(mergeValues: List<Int>): Int =
        mergeValues.withIndex().sumOf { (index, base) -> base * comboMultiplier(index) }

    // ------------------------------------------------------------------ cascades

    /**
     * A single cascade wave: any pair of orthogonally adjacent equal tiles that did not
     * participate in the previous wave merges. Returns null when there is nothing to merge.
     *
     * [excluded] holds the cells whose tiles were consumed by the previous wave; the tile
     * produced by the previous merge stays eligible so it can cascade again.
     */
    fun resolveCascades(
        grid: List<List<Int>>,
        excluded: Set<Cell> = emptySet()
    ): CascadeWave? {
        val rows = grid.size
        if (rows == 0) return null
        val cols = grid[0].size
        for (r in 0 until rows) {
            for (c in 0 until cols) {
                val here = Cell(r, c)
                val value = grid[r][c]
                if (value == 0) continue
                if (excluded.contains(here)) continue
                if (c + 1 < cols && grid[r][c + 1] == value && !excluded.contains(Cell(r, c + 1))) {
                    return buildWave(grid, here, Cell(r, c + 1))
                }
                if (r + 1 < rows && grid[r + 1][c] == value && !excluded.contains(Cell(r + 1, c))) {
                    return buildWave(grid, here, Cell(r + 1, c))
                }
            }
        }
        return null
    }

    private fun buildWave(grid: List<List<Int>>, keep: Cell, absorb: Cell): CascadeWave {
        val mergedValue = grid[keep.row][keep.col] * 2
        val next = grid.map { it.toMutableList() }
        next[keep.row][keep.col] = mergedValue
        next[absorb.row][absorb.col] = 0
        return CascadeWave(
            grid = next.map { it.toList() },
            mergedCell = keep,
            absorbedCell = absorb,
            value = mergedValue,
            gainedScore = mergedValue
        )
    }

    /** Applies cascade waves until the board settles or [MAX_CASCADE_WAVES] is reached. */
    fun resolveAllCascades(
        grid: List<List<Int>>,
        initialExcluded: Set<Cell>
    ): CascadeResult {
        var current = grid
        var excluded = initialExcluded
        val waves = mutableListOf<CascadeWave>()
        var gained = 0
        var index = 0
        while (CASCADES_ENABLED && index < MAX_CASCADE_WAVES) {
            val wave = resolveCascades(current, excluded) ?: break
            waves.add(wave)
            gained += wave.gainedScore
            // Only the consumed tile is excluded; the merged result may cascade again.
            excluded = setOf(wave.absorbedCell)
            current = wave.grid
            index++
        }
        return CascadeResult(current, waves, gained)
    }

    // ------------------------------------------------------------------ helpers

    fun hasLegalMove(grid: List<List<Int>>): Boolean {
        val rows = grid.size
        if (rows == 0) return false
        val cols = grid[0].size
        for (r in 0 until rows) {
            for (c in 0 until cols) {
                val v = grid[r][c]
                if (v == 0) continue
                if (c + 1 < cols && grid[r][c + 1] == v) return true
                if (r + 1 < rows && grid[r + 1][c] == v) return true
            }
        }
        return false
    }

    /** Finds an adjacent pair of equal tiles that could merge — used by the hint button. */
    fun findHint(grid: List<List<Int>>): Pair<Cell, Cell>? {
        val rows = grid.size
        if (rows == 0) return null
        val cols = grid[0].size
        for (r in 0 until rows) {
            for (c in 0 until cols) {
                val v = grid[r][c]
                if (v == 0) continue
                if (c + 1 < cols && grid[r][c + 1] == v) return Cell(r, c) to Cell(r, c + 1)
                if (r + 1 < rows && grid[r + 1][c] == v) return Cell(r, c) to Cell(r + 1, c)
            }
        }
        return null
    }

    /** The direction a swipe should be played to merge the hinted pair. */
    fun directionToMerge(grid: List<List<Int>>, a: Cell, b: Cell): Direction? {
        if (a.row == b.row) return if (a.col < b.col) Direction.LEFT else Direction.RIGHT
        if (a.col == b.col) return if (a.row < b.row) Direction.UP else Direction.DOWN
        return null
    }

    fun lineCount(direction: Direction, rows: Int, cols: Int): Int = when (direction) {
        Direction.LEFT, Direction.RIGHT -> rows
        Direction.UP, Direction.DOWN -> cols
    }

    /**
     * Indices of the cells of a single row/column ordered from the leading edge of
     * [direction] towards the trailing edge.
     */
    fun lineIndices(direction: Direction, line: Int, rows: Int, cols: Int): List<Cell> = when (direction) {
        Direction.LEFT -> List(cols) { Cell(line, it) }
        Direction.RIGHT -> List(cols) { Cell(line, cols - 1 - it) }
        Direction.UP -> List(rows) { Cell(it, line) }
        Direction.DOWN -> List(rows) { Cell(rows - 1 - it, line) }
    }

    // ------------------------------------------------------------------ scoring

    /**
     * The outcome of a settled board: won when the target tile is reached, lost only when the
     * board is full AND no tile can move.
     */
    fun evaluateOutcome(grid: List<List<Int>>, target: Int): GamePhase {
        if (hasTileAtLeast(grid, target)) return GamePhase.WON
        val boardFull = grid.all { row -> row.all { it != 0 } }
        if (boardFull && !hasLegalMove(grid)) return GamePhase.LOST
        return GamePhase.PLAYING
    }

    /** True when any tile on the board is at least [target]. */
    fun hasTileAtLeast(grid: List<List<Int>>, target: Int): Boolean =
        grid.any { row -> row.any { it >= target } }

    /**
     * Combo multiplier for the merge at [chainIndex] inside a single swipe, where chainIndex
     * counts the merges already made (0-based). The first merge is x1, the second x2 and so on.
     */
    fun comboMultiplier(chainIndex: Int): Int = 1 + chainIndex.coerceAtLeast(0)

    /**
     * Gems granted for a chain of [chainIndex] merges in a single swipe (0-based).
     */
    fun comboGemBonus(chainIndex: Int): Int = when {
        chainIndex < 2 -> 0
        else -> 5 + (chainIndex - 2) * 2
    }
}

/** A single cascade resolution wave. */
data class CascadeWave(
    val grid: List<List<Int>>,
    val mergedCell: Cell,
    val absorbedCell: Cell,
    val value: Int,
    val gainedScore: Int
)

/** The result of resolving all cascade waves for a move. */
data class CascadeResult(
    val grid: List<List<Int>>,
    val waves: List<CascadeWave>,
    val gainedScore: Int
)
