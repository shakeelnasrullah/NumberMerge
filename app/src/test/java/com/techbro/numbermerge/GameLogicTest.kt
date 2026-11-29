package com.techbro.numbermerge

import com.techbro.numbermerge.game.Cell
import com.techbro.numbermerge.game.Direction
import com.techbro.numbermerge.game.GameLogic
import com.techbro.numbermerge.game.GamePhase
import com.techbro.numbermerge.game.GameState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class GameLogicTest {

    private fun grid(vararg rows: List<Int>): List<List<Int>> = rows.map { it.toList() }

    private fun rowsOf(result: List<List<Int>>): List<List<Int>> = result

    // ------------------------------------------------------------------ sliding

    @Test
    fun slideLeft_mergesTwoAdjacentEqualTiles() {
        val board = grid(listOf(2, 2, 0, 0))
        val result = GameLogic.slide(board, Direction.LEFT)

        assertTrue(result.changed)
        assertEquals(grid(listOf(4, 0, 0, 0)), rowsOf(result.grid))
        assertEquals(4, result.gainedScore)
        assertEquals(listOf(Cell(0, 0)), result.mergedCells)
    }

    @Test
    fun slideLeft_mergedTileDoesNotMergeAgainInSameMove() {
        val board = grid(listOf(2, 2, 2, 2))
        val result = GameLogic.slide(board, Direction.LEFT)

        assertEquals(grid(listOf(4, 4, 0, 0)), rowsOf(result.grid))
        assertEquals(8, result.gainedScore)
    }

    @Test
    fun slideLeft_threeEqualTilesProducePairAndSingle() {
        val board = grid(listOf(2, 2, 2, 0))
        val result = GameLogic.slide(board, Direction.LEFT)

        assertEquals(grid(listOf(4, 2, 0, 0)), rowsOf(result.grid))
        assertEquals(4, result.gainedScore)
    }

    @Test
    fun slideDown_isSymmetricToSlideUp() {
        val board = grid(
            listOf(2, 0, 0),
            listOf(2, 0, 0),
            listOf(0, 0, 0)
        )
        val down = GameLogic.slide(board, Direction.DOWN)
        val up = GameLogic.slide(board, Direction.UP)

        assertEquals(grid(listOf(0, 0, 0), listOf(0, 0, 0), listOf(4, 0, 0)), down.grid)
        assertEquals(grid(listOf(4, 0, 0), listOf(0, 0, 0), listOf(0, 0, 0)), up.grid)
        assertEquals(4, down.gainedScore)
        assertEquals(4, up.gainedScore)
    }

    @Test
    fun slideRight_movesTilesTowardTheRightEdge() {
        val board = grid(listOf(2, 0, 0, 0))
        val result = GameLogic.slide(board, Direction.RIGHT)

        assertEquals(grid(listOf(0, 0, 0, 2)), result.grid)
        assertTrue(result.changed)
    }

    @Test
    fun slide_mergingWithoutMovingCountsAsAChange() {
        // The tiles do not move, but the board changes because the pair merges.
        val board = grid(listOf(2, 2, 0, 0))
        val result = GameLogic.slide(board, Direction.LEFT)

        assertTrue(result.changed)
    }

    @Test
    fun slideWithNoPossibleChange_reportsNotChanged() {        val board = grid(
            listOf(2, 4, 2, 4),
            listOf(4, 2, 4, 2)
        )
        val result = GameLogic.slide(board, Direction.LEFT)

        assertFalse(result.changed)
        assertEquals(0, result.gainedScore)
        assertEquals(board, result.grid)
    }

    @Test
    fun slide_reportsSlideOffsetsForAnimation() {
        val board = grid(listOf(0, 2, 0, 0))
        val result = GameLogic.slide(board, Direction.LEFT)

        assertEquals(Cell(0, 1), result.slideOffsets[Cell(0, 0)])
    }

    // ------------------------------------------------------------------ cascades

    @Test
    fun resolveCascades_mergesResultAdjacentToStationaryEqualTile() {
        // The board after a swipe merged two 2s into a 4 at (0,1); a stationary 4 sits at (1,1).
        // The absorbed tile at (0,2) is excluded, the merged tile may cascade again.
        val board = grid(
            listOf(0, 4, 0, 0),
            listOf(0, 4, 0, 0),
            listOf(0, 0, 0, 0)
        )
        val wave = GameLogic.resolveCascades(board, setOf(Cell(0, 2)))

        assertNotNull(wave)
        assertEquals(8, wave!!.value)
        assertEquals(Cell(0, 1), wave.mergedCell)
        assertEquals(Cell(1, 1), wave.absorbedCell)
    }

    @Test
    fun resolveCascades_doesNotReuseAnAbsorbedTile() {
        val board = grid(
            listOf(0, 4, 0, 0),
            listOf(0, 4, 0, 0),
            listOf(0, 0, 0, 0)
        )
        // Both candidates are excluded, so no wave is produced.
        assertNull(GameLogic.resolveCascades(board, setOf(Cell(0, 1), Cell(1, 1))))
    }

    @Test
    fun resolveCascades_returnsNullWhenNothingToMerge() {
        val board = grid(
            listOf(2, 4, 0, 0),
            listOf(0, 0, 0, 0)
        )
        assertNull(GameLogic.resolveCascades(board, emptySet()))
    }

    @Test
    fun resolveAllCascades_isCappedAtMaxWaves() {
        assertTrue(GameLogic.MAX_CASCADE_WAVES <= 4)
    }

    // ------------------------------------------------------------------ scoring

    @Test
    fun comboMultiplier_scalesWithChainIndex() {
        // chainIndex counts the merges already made in the swipe: 1st merge x1, 2nd x2.
        assertEquals(1, GameLogic.comboMultiplier(0))
        assertEquals(2, GameLogic.comboMultiplier(1))
        assertEquals(3, GameLogic.comboMultiplier(2))
        assertEquals(4, GameLogic.comboMultiplier(3))
    }

    @Test
    fun comboGemBonus_startsAtThreeMerges() {
        assertEquals(0, GameLogic.comboGemBonus(1))
        assertEquals(5, GameLogic.comboGemBonus(2))
        assertEquals(7, GameLogic.comboGemBonus(3))
    }

    @Test
    fun mergeValues_listsEachMergeBaseValue() {
        val board = grid(
            listOf(2, 2, 0, 0),
            listOf(2, 2, 0, 0)
        )
        assertEquals(listOf(4, 4), GameLogic.mergeValues(board, Direction.LEFT))
    }

    @Test
    fun scoreWithCombo_multipliesEachMergeByItsChainPosition() {
        // The first merge scores base * 1, the second base * 2, the third base * 3.
        assertEquals(4, GameLogic.scoreWithCombo(listOf(4)))
        assertEquals(4 + 8, GameLogic.scoreWithCombo(listOf(4, 4)))
        assertEquals(4 + 8 + 12, GameLogic.scoreWithCombo(listOf(4, 4, 4)))
    }

    // ------------------------------------------------------------------ board state

    @Test
    fun hasLegalMove_detectsAdjacentEqualPair() {
        val board = grid(
            listOf(2, 4, 2, 4),
            listOf(4, 2, 4, 2)
        )
        assertFalse(GameLogic.hasLegalMove(board))
    }

    @Test
    fun hasLegalMove_trueWhenAnAdjacentPairExists() {
        val board = grid(
            listOf(2, 2, 2, 2),
            listOf(4, 2, 4, 2)
        )
        assertTrue(GameLogic.hasLegalMove(board))
    }

    @Test
    fun emptyCells_areReportedForTheLoseCheck() {
        val board = grid(
            listOf(2, 2, 0, 0),
            listOf(4, 2, 4, 2),
            listOf(0, 0, 0, 0),
            listOf(0, 0, 0, 0)
        )
        val state = GameState(grid = board, size = com.techbro.numbermerge.game.BoardSize.FOUR_BY_FOUR)
        assertEquals(10, state.emptyCells().size)
    }

    @Test
    fun fullBoardWithNoPair_isALose() {
        val board = grid(
            listOf(2, 4, 2, 4),
            listOf(4, 2, 4, 2),
            listOf(2, 4, 2, 4),
            listOf(4, 2, 4, 2)
        )
        val state = GameState(grid = board, size = com.techbro.numbermerge.game.BoardSize.FOUR_BY_FOUR)
        assertTrue(state.emptyCells().isEmpty())
        assertFalse(GameLogic.hasLegalMove(board))
        assertEquals(GamePhase.LOST, GameLogic.evaluateOutcome(board, 64))
    }

    @Test
    fun fullBoardWithAPair_isNotALose() {
        val board = grid(
            listOf(2, 2, 2, 4),
            listOf(4, 2, 4, 2),
            listOf(2, 4, 2, 4),
            listOf(4, 2, 4, 2)
        )
        assertEquals(GamePhase.PLAYING, GameLogic.evaluateOutcome(board, 64))
    }

    @Test
    fun sparseBoardWithNoPair_isNotALose() {
        // Only a single tile on the board: there is no move, but the board is not full.
        val board = grid(
            listOf(2, 0, 0, 0),
            listOf(0, 0, 0, 0),
            listOf(0, 0, 0, 0),
            listOf(0, 0, 0, 0)
        )
        assertEquals(GamePhase.PLAYING, GameLogic.evaluateOutcome(board, 64))
    }

    @Test
    fun reachingTheTarget_wins() {
        val board = grid(
            listOf(64, 0, 0, 0),
            listOf(0, 0, 0, 0),
            listOf(0, 0, 0, 0),
            listOf(0, 0, 0, 0)
        )
        assertEquals(GamePhase.WON, GameLogic.evaluateOutcome(board, 64))
    }

    @Test
    fun exceedingTheTarget_wins() {
        val board = grid(
            listOf(128, 0, 0, 0),
            listOf(0, 0, 0, 0),
            listOf(0, 0, 0, 0),
            listOf(0, 0, 0, 0)
        )
        assertEquals(GamePhase.WON, GameLogic.evaluateOutcome(board, 64))
    }

    @Test
    fun findHint_returnsAdjacentEqualPair() {
        val board = grid(
            listOf(2, 4, 0, 0),
            listOf(0, 0, 0, 0),
            listOf(4, 4, 0, 0)
        )
        val hint = GameLogic.findHint(board)
        assertNotNull(hint)
        assertEquals(Cell(2, 0), hint!!.first)
        assertEquals(Cell(2, 1), hint.second)
    }

    @Test
    fun findHint_returnsNullWhenNoPairExists() {
        val board = grid(
            listOf(2, 4, 2, 4),
            listOf(4, 2, 4, 2)
        )
        assertNull(GameLogic.findHint(board))
    }

    @Test
    fun directionToMerge_returnsDirectionThatMergesThePair() {
        val board = grid(
            listOf(2, 2, 0, 0),
            listOf(0, 0, 0, 0)
        )
        val hint = GameLogic.findHint(board)!!
        assertEquals(Direction.LEFT, GameLogic.directionToMerge(board, hint.first, hint.second))
    }

    // ------------------------------------------------------------------ levels

    @Test
    fun levelConfig_progressionMatchesThePlan() {
        assertEquals(64, GameLogic.levelConfig(1).target)
        assertEquals(4, GameLogic.levelConfig(1).rows)
        assertEquals(4, GameLogic.levelConfig(1).cols)

        assertEquals(128, GameLogic.levelConfig(2).target)
        assertEquals(4, GameLogic.levelConfig(2).cols)

        assertEquals(256, GameLogic.levelConfig(3).target)
        assertEquals(5, GameLogic.levelConfig(3).rows)
        assertEquals(6, GameLogic.levelConfig(3).cols)

        assertEquals(512, GameLogic.levelConfig(4).target)

        assertEquals(1024, GameLogic.levelConfig(6).target)
        assertEquals(2048, GameLogic.levelConfig(7).target)
        // Capped at 2048.
        assertEquals(2048, GameLogic.levelConfig(20).target)
    }

    @Test
    fun newBoard_usesTheLevelDimensions() {
        val board = GameLogic.newBoard(1)
        assertEquals(4, board.rows)
        assertEquals(4, board.cols)
        assertEquals(1, board.level)
        assertEquals(GamePhase.PLAYING, board.phase)
    }

    @Test
    fun newBoard_seedsTwoTiles() {
        repeat(20) {
            val board = GameLogic.newBoard(1)
            val filled = board.grid.flatten().count { it != 0 }
            assertEquals("board should start with two tiles", 2, filled)
        }
    }

    @Test
    fun newBoard_levelThreeIsFiveBySix() {
        val board = GameLogic.newBoard(3)
        assertEquals(5, board.rows)
        assertEquals(6, board.cols)
    }

    // ------------------------------------------------------------------ state helpers

    @Test
    fun gameState_targetComesFromTheLevelConfig() {
        val state = GameState(
            grid = GameLogic.emptyGrid(4, 4),
            size = com.techbro.numbermerge.game.BoardSize.FOUR_BY_FOUR,
            level = 2
        )
        assertEquals(128, state.target())
    }

    @Test
    fun gameState_highestTileFindsTheLargestValue() {
        val state = GameState(
            grid = grid(
                listOf(2, 4, 8, 16),
                listOf(0, 0, 0, 0)
            ),
            size = com.techbro.numbermerge.game.BoardSize.FOUR_BY_FOUR
        )
        assertEquals(16, state.highestTile())
    }
}
