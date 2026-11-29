package com.techbro.numbermerge

import com.techbro.numbermerge.game.BoardSize
import com.techbro.numbermerge.game.GamePhase
import com.techbro.numbermerge.game.GameState
import com.techbro.numbermerge.game.GameStateCodec
import com.techbro.numbermerge.game.UndoEntry
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

class GameStateCodecTest {

    private fun sampleState(): GameState = GameState(
        grid = listOf(
            listOf(2, 4, 0, 0),
            listOf(8, 16, 32, 0),
            listOf(0, 0, 0, 0),
            listOf(64, 128, 0, 0)
        ),
        size = BoardSize.FOUR_BY_FOUR,
        score = 12_480,
        gems = 300,
        level = 3,
        movesMade = 42,
        phase = GamePhase.PLAYING,
        bestTile = 256,
        totalMerges = 17,
        bestScore = 20_000,
        undoStack = listOf(
            UndoEntry(
                grid = listOf(
                    listOf(2, 0, 0, 0),
                    listOf(0, 0, 0, 0),
                    listOf(0, 0, 0, 0),
                    listOf(0, 0, 0, 0)
                ),
                score = 100,
                gems = 50,
                level = 3,
                phase = GamePhase.PLAYING,
                bestTile = 64,
                movesMade = 41,
                totalMerges = 16
            )
        ),
        lastGiftDate = "2026-11-29",
        bombUsed = true
    )

    @Test
    fun encodeDecode_roundTripsTheGameState() {
        val original = sampleState()
        val decoded = GameStateCodec.decode(GameStateCodec.encode(original))

        assertNotNull(decoded)
        val restored = decoded!!
        assertEquals(original.grid, restored.grid)
        assertEquals(original.size, restored.size)
        assertEquals(original.score, restored.score)
        assertEquals(original.gems, restored.gems)
        assertEquals(original.level, restored.level)
        assertEquals(original.movesMade, restored.movesMade)
        assertEquals(original.phase, restored.phase)
        assertEquals(original.bestTile, restored.bestTile)
        assertEquals(original.totalMerges, restored.totalMerges)
        assertEquals(original.bestScore, restored.bestScore)
        assertEquals(original.lastGiftDate, restored.lastGiftDate)
        assertEquals(original.bombUsed, restored.bombUsed)
    }

    @Test
    fun encodeDecode_roundTripsTheUndoStack() {
        val original = sampleState()
        val decoded = GameStateCodec.decode(GameStateCodec.encode(original))

        assertNotNull(decoded)
        assertEquals(1, decoded!!.undoStack.size)
        val entry = decoded.undoStack.first()
        assertEquals(original.undoStack.first().grid, entry.grid)
        assertEquals(original.undoStack.first().score, entry.score)
        assertEquals(original.undoStack.first().level, entry.level)
        assertEquals(original.undoStack.first().totalMerges, entry.totalMerges)
    }

    @Test
    fun decode_returnsNullForNullInput() {
        assertNull(GameStateCodec.decode(null))
    }

    @Test
    fun decode_returnsNullForBlankInput() {
        assertNull(GameStateCodec.decode("   "))
    }

    @Test
    fun decode_returnsNullForMalformedJson() {
        assertNull(GameStateCodec.decode("{not json at all"))
    }

    @Test
    fun decode_returnsNullForUnsupportedPayloadVersion() {
        assertNull(GameStateCodec.decode("""{"payloadVersion":999,"rows":4,"cols":4,"grid":[]}"""))
    }

    @Test
    fun decode_returnsNullForMismatchedDimensions() {
        val json = """
            {"payloadVersion":1,"rows":5,"cols":5,"level":1,
             "grid":[[2,0,0,0],[0,0,0,0],[0,0,0,0],[0,0,0,0]]}
        """.trimIndent()
        assertNull(GameStateCodec.decode(json))
    }

    @Test
    fun decode_returnsNullForNonSquareUnsupportedBoardSize() {
        val json = """
            {"payloadVersion":1,"rows":3,"cols":4,"level":1,
             "grid":[[2,0,0,0],[0,0,0,0],[0,0,0,0]]}
        """.trimIndent()
        assertNull(GameStateCodec.decode(json))
    }

    @Test
    fun decode_returnsNullWhenGridRowsDoNotMatch() {
        val json = """
            {"payloadVersion":1,"rows":4,"cols":4,"level":1,
             "grid":[[2,0,0,0],[0,0,0,0]]}
        """.trimIndent()
        assertNull(GameStateCodec.decode(json))
    }
}
