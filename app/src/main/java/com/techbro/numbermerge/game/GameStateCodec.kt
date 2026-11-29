package com.techbro.numbermerge.game

import org.json.JSONArray
import org.json.JSONObject

/**
 * Versioned JSON codec for [GameState]. Decoding is defensive: any malformed payload yields
 * null instead of throwing so the caller can fall back to a fresh board.
 */
object GameStateCodec {

    const val PAYLOAD_VERSION = 1

    fun encode(state: GameState): String {
        val root = JSONObject()
        root.put("payloadVersion", PAYLOAD_VERSION)
        root.put("rows", state.rows)
        root.put("cols", state.cols)
        root.put("level", state.level)
        root.put("score", state.score)
        root.put("gems", state.gems)
        root.put("movesMade", state.movesMade)
        root.put("phase", state.phase.name)
        root.put("bestTile", state.bestTile)
        root.put("totalMerges", state.totalMerges)
        root.put("bestScore", state.bestScore)
        root.put("lastGiftDate", state.lastGiftDate)
        root.put("bombUsed", state.bombUsed)

        val grid = JSONArray()
        state.grid.forEach { row ->
            val rowArray = JSONArray()
            row.forEach { rowArray.put(it) }
            grid.put(rowArray)
        }
        root.put("grid", grid)

        val undo = JSONArray()
        state.undoStack.forEach { entry ->
            val undoEntry = JSONObject()
            undoEntry.put("grid", encodeGrid(entry.grid))
            undoEntry.put("score", entry.score)
            undoEntry.put("gems", entry.gems)
            undoEntry.put("level", entry.level)
            undoEntry.put("phase", entry.phase.name)
            undoEntry.put("bestTile", entry.bestTile)
            undoEntry.put("movesMade", entry.movesMade)
            undoEntry.put("totalMerges", entry.totalMerges)
            undo.put(undoEntry)
        }
        root.put("undoStack", undo)

        return root.toString()
    }

    fun decode(json: String?): GameState? {
        if (json.isNullOrBlank()) return null
        return try {
            val root = JSONObject(json)
            if (root.optInt("payloadVersion", -1) != PAYLOAD_VERSION) return null

            val rows = root.optInt("rows", -1)
            val cols = root.optInt("cols", -1)
            if (rows <= 0 || cols <= 0) return null
            val size = BoardSize.of(rows, cols) ?: return null

            val grid = decodeGrid(root.optJSONArray("grid"), rows, cols) ?: return null
            val level = root.optInt("level", 1).coerceAtLeast(1)
            val phase = runCatching { GamePhase.valueOf(root.optString("phase")) }
                .getOrDefault(GamePhase.PLAYING)

            val undoStack = decodeUndoStack(root.optJSONArray("undoStack"), rows, cols)

            GameState(
                grid = grid,
                size = size,
                score = root.optInt("score", 0),
                gems = root.optInt("gems", 0),
                level = level,
                movesMade = root.optInt("movesMade", 0),
                phase = phase,
                bestTile = root.optInt("bestTile", 0),
                totalMerges = root.optInt("totalMerges", 0),
                bestScore = root.optInt("bestScore", 0),
                undoStack = undoStack,
                lastGiftDate = root.optString("lastGiftDate", ""),
                bombUsed = root.optBoolean("bombUsed", false)
            )
        } catch (_: Exception) {
            null
        }
    }

    private fun encodeGrid(grid: List<List<Int>>): JSONArray {
        val array = JSONArray()
        grid.forEach { row ->
            val rowArray = JSONArray()
            row.forEach { rowArray.put(it) }
            array.put(rowArray)
        }
        return array
    }

    private fun decodeGrid(array: JSONArray?, rows: Int, cols: Int): List<List<Int>>? {
        if (array == null) return null
        if (array.length() != rows) return null
        val result = ArrayList<List<Int>>(rows)
        for (r in 0 until rows) {
            val rowArray = array.optJSONArray(r) ?: return null
            if (rowArray.length() != cols) return null
            val row = ArrayList<Int>(cols)
            for (c in 0 until cols) {
                val value = rowArray.optInt(c, 0)
                if (value < 0) return null
                row.add(value)
            }
            result.add(row)
        }
        return result
    }

    private fun decodeUndoStack(array: JSONArray?, rows: Int, cols: Int): List<UndoEntry> {
        if (array == null) return emptyList()
        val result = mutableListOf<UndoEntry>()
        for (i in 0 until array.length()) {
            val entry = array.optJSONObject(i) ?: continue
            val grid = decodeGrid(entry.optJSONArray("grid"), rows, cols) ?: continue
            val phase = runCatching { GamePhase.valueOf(entry.optString("phase")) }
                .getOrDefault(GamePhase.PLAYING)
            result.add(
                UndoEntry(
                    grid = grid,
                    score = entry.optInt("score", 0),
                    gems = entry.optInt("gems", 0),
                    level = entry.optInt("level", 1).coerceAtLeast(1),
                    phase = phase,
                    bestTile = entry.optInt("bestTile", 0),
                    movesMade = entry.optInt("movesMade", 0),
                    totalMerges = entry.optInt("totalMerges", 0)
                )
            )
        }
        return result
    }
}
