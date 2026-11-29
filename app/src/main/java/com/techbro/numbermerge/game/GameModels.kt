package com.techbro.numbermerge.game

/** The four swipe directions supported by the board. */
enum class Direction { UP, DOWN, LEFT, RIGHT }

/** A board coordinate. `row` is 0-based from the top, `col` is 0-based from the left. */
data class Cell(val row: Int, val col: Int)

/** Supported board dimensions. */
enum class BoardSize(val rows: Int, val cols: Int) {
    FOUR_BY_FOUR(4, 4),
    FIVE_BY_SIX(5, 6);

    companion object {
        fun of(rows: Int, cols: Int): BoardSize? = entries.firstOrNull { it.rows == rows && it.cols == cols }
    }
}

/** Lifecycle of the current run. */
enum class GamePhase { PLAYING, PAUSED, WON, LOST }

/** Per-level configuration: board dimensions, the tile value that clears the level and spawn weights. */
data class LevelConfig(
    val rows: Int,
    val cols: Int,
    val target: Int,
    val spawnValues: List<Int> = listOf(2, 4),
    val spawnWeights: List<Int> = listOf(90, 10)
)

/** A transient event describing a combo that just fired; the UI consumes and clears it. */
data class ComboEvent(
    val comboCount: Int,
    val gained: Int,
    val cell: Cell,
    val value: Int,
    val chain: Boolean = false
)

/** A snapshot of the board that can be restored by undo. */
data class UndoEntry(
    val grid: List<List<Int>>,
    val score: Int,
    val gems: Int,
    val level: Int,
    val phase: GamePhase,
    val bestTile: Int,
    val movesMade: Int,
    val totalMerges: Int
)

/** The complete logical state of a game. */
data class GameState(
    val grid: List<List<Int>>,
    val size: BoardSize,
    val score: Int = 0,
    val gems: Int = 0,
    val level: Int = 1,
    val movesMade: Int = 0,
    val phase: GamePhase = GamePhase.PLAYING,
    val bestTile: Int = 0,
    val totalMerges: Int = 0,
    val bestScore: Int = 0,
    val undoStack: List<UndoEntry> = emptyList(),
    val comboEvent: ComboEvent? = null,
    val lastGiftDate: String = "",
    val bombUsed: Boolean = false
) {
    val rows: Int get() = size.rows
    val cols: Int get() = size.cols

    fun valueAt(row: Int, col: Int): Int = grid.getOrNull(row)?.getOrNull(col) ?: 0

    fun target(): Int = GameLogic.levelConfig(level).target

    fun highestTile(): Int = grid.flatten().maxOrNull() ?: 0

    fun emptyCells(): List<Cell> = buildList {
        for (r in 0 until rows) for (c in 0 until cols) {
            if (valueAt(r, c) == 0) add(Cell(r, c))
        }
    }
}

/**
 * Result of a single slide-and-merge operation.
 *
 * [mergedCells] lists the destination cells of each merge (the tile that survived the merge),
 * [absorbedCells] lists the cells whose tiles were consumed by a merge, and [slideOffsets]
 * maps a destination cell to the grid cell its tile travelled from, so the UI can animate
 * the slide before the merge.
 */
data class MoveResult(
    val changed: Boolean,
    val grid: List<List<Int>>,
    val gainedScore: Int,
    val mergedCells: List<Cell> = emptyList(),
    val absorbedCells: List<Cell> = emptyList(),
    val slideOffsets: Map<Cell, Cell> = emptyMap(),
    val spawnedCell: Cell? = null,
    val spawnedValue: Int = 0,
    val comboCount: Int = 0
)
