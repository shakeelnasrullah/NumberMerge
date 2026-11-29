package com.techbro.numbermerge.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.techbro.numbermerge.game.Cell
import com.techbro.numbermerge.game.Direction
import com.techbro.numbermerge.game.GameState
import com.techbro.numbermerge.game.RenderedTile
import com.techbro.numbermerge.game.Spark
import com.techbro.numbermerge.game.TilePhase
import com.techbro.numbermerge.ui.theme.ComboGold
import com.techbro.numbermerge.ui.theme.ConnectorGreen
import com.techbro.numbermerge.ui.theme.EmptyCell
import com.techbro.numbermerge.ui.theme.TileNumberStyle
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

/**
 * The merge board.
 *
 * Layout is constraint driven so the board fits portrait and landscape without scrolling.
 * The green adjacency connectors are drawn on a Canvas that shares the exact cell geometry
 * used by the tiles, so they always line up with the gaps.
 */
@Composable
fun GameBoard(
    state: GameState,
    tiles: List<RenderedTile>,
    sparks: List<Spark>,
    hint: Pair<Cell, Cell>?,
    bombArmed: Boolean,
    shake: Boolean,
    onSwipe: (Direction) -> Unit,
    onCellClick: (Int, Int) -> Unit = { _, _ -> },
    modifier: Modifier = Modifier
) {
    BoxWithConstraints(
        modifier = modifier,
        contentAlignment = Alignment.Center
    ) {
        val gap = 8.dp
        val cellSize = computeCellSize(maxWidth, maxHeight, state.cols, state.rows, gap)
        val boardWidth = cellSize * state.cols + gap * (state.cols - 1)
        val boardHeight = cellSize * state.rows + gap * (state.rows - 1)
        val shakeOffset = rememberShakeOffset(shake)
        val density = LocalDensity.current
        val swipeThreshold = with(density) { 24.dp.toPx() }

        Box(
            modifier = Modifier
                .size(width = boardWidth, height = boardHeight)
                .offset { IntOffset(shakeOffset.roundToInt(), 0) }
                .pointerInput(state.rows, state.cols) {
                    val threshold = swipeThreshold
                    var totalX = 0f
                    var totalY = 0f
                    detectDragGestures(
                        onDragStart = {
                            totalX = 0f
                            totalY = 0f
                        },
                        onDrag = { change, dragAmount ->
                            change.consume()
                            totalX += dragAmount.x
                            totalY += dragAmount.y
                        },
                        onDragEnd = {
                            val direction = when {
                                abs(totalX) > abs(totalY) && abs(totalX) > threshold ->
                                    if (totalX > 0) Direction.RIGHT else Direction.LEFT
                                abs(totalY) > threshold -> if (totalY > 0) Direction.DOWN else Direction.UP
                                else -> null
                            }
                            if (direction != null) onSwipe(direction)
                            totalX = 0f
                            totalY = 0f
                        },
                        onDragCancel = {
                            totalX = 0f
                            totalY = 0f
                        }
                    )
                }
                .semantics {
                    customActions = listOf(
                        CustomAccessibilityAction("Move up") { onSwipe(Direction.UP); true },
                        CustomAccessibilityAction("Move down") { onSwipe(Direction.DOWN); true },
                        CustomAccessibilityAction("Move left") { onSwipe(Direction.LEFT); true },
                        CustomAccessibilityAction("Move right") { onSwipe(Direction.RIGHT); true }
                    )
                }
        ) {
            // Green connectors behind the tiles.
            Canvas(modifier = Modifier.fillMaxSize()) {
                drawConnectors(
                    grid = state.grid,
                    cellSize = cellSize.toPx(),
                    gap = gap.toPx(),
                    rows = state.rows,
                    cols = state.cols,
                    color = ConnectorGreen,
                    thickness = 3.dp.toPx()
                )
            }

            // Empty cell placeholders so the grid structure stays visible.
            Column(
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.spacedBy(gap)
            ) {
                for (r in 0 until state.rows) {
                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxSize(),
                        horizontalArrangement = Arrangement.spacedBy(gap)
                    ) {
                        for (c in 0 until state.cols) {
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxSize()
                                    .clip(RoundedCornerShape(cellSize * 0.18f))
                                    .background(EmptyCell),
                                contentAlignment = Alignment.Center
                            ) {
                                if (bombArmed && state.valueAt(r, c) == 0) {
                                    Box(
                                        modifier = Modifier
                                            .size(cellSize * 0.3f)
                                            .clip(RoundedCornerShape(50))
                                            .background(Color.White.copy(alpha = 0.14f))
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // The tiles themselves. They are positioned absolutely from the top-left corner
            // so a tile always sits exactly on its cell, and the slide animation can shift it.
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.TopStart
            ) {
                for (tile in tiles) {
                    BoardTile(
                        tile = tile,
                        cellSize = cellSize,
                        gap = gap
                    )
                }
            }

            // Hint pulse on the suggested pair.
            if (hint != null) {
                HintPulse(
                    hint = hint,
                    cellSize = cellSize,
                    gap = gap
                )
            }

            // Merge sparks.
            if (sparks.isNotEmpty()) {
                SparkField(sparks = sparks, cellSize = cellSize, gap = gap)
            }

            // Bomb targeting: a transparent grid of tappable cells on top of the board.
            if (bombArmed) {
                Column(
                    modifier = Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.spacedBy(gap)
                ) {
                    for (r in 0 until state.rows) {
                        Row(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxSize(),
                            horizontalArrangement = Arrangement.spacedBy(gap)
                        ) {
                            for (c in 0 until state.cols) {
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .fillMaxSize()
                                        .clickable { onCellClick(r, c) },
                                    contentAlignment = Alignment.Center
                                ) {
                                    if (state.valueAt(r, c) != 0) {
                                        Box(
                                            modifier = Modifier
                                                .size(cellSize * 0.26f)
                                                .clip(RoundedCornerShape(50))
                                                .background(Color.White.copy(alpha = 0.55f))
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

/** Computes the cell size that fits the board into the available space. */
private fun computeCellSize(
    maxWidth: Dp,
    maxHeight: Dp,
    cols: Int,
    rows: Int,
    gap: Dp
): Dp {
    val availableWidth = maxWidth - gap * (cols - 1)
    val availableHeight = maxHeight - gap * (rows - 1)
    val byWidth = if (cols > 0) availableWidth / cols else maxWidth
    val byHeight = if (rows > 0) availableHeight / rows else maxHeight
    return androidx.compose.ui.unit.min(byWidth, byHeight).coerceAtLeast(24.dp)}

@Composable
private fun BoardTile(tile: RenderedTile, cellSize: Dp, gap: Dp) {
    val step = cellSize + gap
    // The absolute position of the cell the tile currently occupies.
    val cellX = step * tile.col
    val cellY = step * tile.row
    // How far the tile still has to travel from where it started.
    val travelX = step * (tile.fromCol - tile.col)
    val travelY = step * (tile.fromRow - tile.row)

    var progress by remember(tile.id, tile.phase) { mutableStateOf(if (tile.phase == TilePhase.IDLE) 1f else 0f) }

    LaunchedEffect(tile.id, tile.phase) {
        val duration = when (tile.phase) {
            TilePhase.SLIDING -> 120
            TilePhase.MERGING -> 160
            TilePhase.SPAWNING -> 140
            TilePhase.IDLE -> 0
        }
        if (duration == 0) {
            progress = 1f
            return@LaunchedEffect
        }
        val easing = when (tile.phase) {
            TilePhase.SLIDING -> FastOutSlowInEasing
            TilePhase.MERGING -> LinearOutSlowInEasing
            else -> FastOutSlowInEasing
        }
        val animatable = Animatable(0f)
        animatable.animateTo(
            targetValue = 1f,
            animationSpec = tween(durationMillis = duration, easing = easing)
        ) {
            progress = value
        }
    }

    val alpha = when (tile.phase) {
        TilePhase.MERGING -> if (tile.absorbed) 1f - progress else 1f
        TilePhase.SPAWNING -> progress
        else -> 1f
    }

    val scale = when (tile.phase) {
        TilePhase.MERGING -> if (tile.absorbed) 1f - 0.4f * progress else 1f + 0.18f * (1f - progress)
        TilePhase.SPAWNING -> 0.6f + 0.4f * progress
        else -> 1f
    }

    val shape = RoundedCornerShape(cellSize * 0.18f)

    Box(
        modifier = Modifier
            .size(cellSize)
            .offset(x = cellX, y = cellY)
            .offset(x = travelX * (1f - progress), y = travelY * (1f - progress))
            .alpha(alpha.coerceIn(0f, 1f))
            .scale(scale)
            .clip(shape)
            .background(tileColor(tile.value))
            .border(width = 1.dp, color = tileBorderColor(tile.value), shape = shape)
            .then(
                if (tile.chain) {
                    Modifier.border(width = 2.5.dp, color = ComboGold, shape = shape)
                } else {
                    Modifier
                }
            ),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = tile.value.toString(),
            color = tileTextColor(tile.value),
            fontSize = tileFontSize(cellSize, tile.value.toString().length),
            style = TileNumberStyle,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(horizontal = 2.dp)
        )
    }
}

/**
 * The numeral is sized relative to the cell so it stays proportional on every screen density.
 * Longer values use a smaller size so they never overflow.
 */
private fun tileFontSize(cellSize: Dp, digits: Int): TextUnit {
    val ratio = when {
        digits <= 2 -> 0.46f
        digits == 3 -> 0.36f
        digits == 4 -> 0.29f
        else -> 0.23f
    }
    return (cellSize * ratio).value.sp
}

/**
 * Draws a bright green bar in the gap between every pair of orthogonally adjacent tiles that
 * share the same value. This is the signature visual of the reference design.
 */
private fun DrawScope.drawConnectors(
    grid: List<List<Int>>,
    cellSize: Float,
    gap: Float,
    rows: Int,
    cols: Int,
    color: Color,
    thickness: Float
) {
    fun centerX(col: Int) = col * (cellSize + gap) + cellSize / 2f
    fun centerY(row: Int) = row * (cellSize + gap) + cellSize / 2f

    for (r in 0 until rows) {
        for (c in 0 until cols) {
            val value = grid.getOrNull(r)?.getOrNull(c) ?: 0
            if (value < 2) continue

            if (c + 1 < cols && grid[r][c + 1] == value) {
                drawLine(
                    color = color,
                    start = Offset(centerX(c) + cellSize / 2f - gap * 0.15f, centerY(r)),
                    end = Offset(centerX(c + 1) - cellSize / 2f + gap * 0.15f, centerY(r)),
                    strokeWidth = thickness,
                    cap = StrokeCap.Round
                )
            }
            if (r + 1 < rows && grid[r + 1][c] == value) {
                drawLine(
                    color = color,
                    start = Offset(centerX(c), centerY(r) + cellSize / 2f - gap * 0.15f),
                    end = Offset(centerX(c), centerY(r + 1) - cellSize / 2f + gap * 0.15f),
                    strokeWidth = thickness,
                    cap = StrokeCap.Round
                )
            }
        }
    }
}

/** Pulsing gold ring over the hinted pair. */
@Composable
private fun HintPulse(hint: Pair<Cell, Cell>, cellSize: Dp, gap: Dp) {
    val infinite = rememberInfiniteTransition(label = "hintPulse")
    val alpha by infinite.animateFloat(
        initialValue = 0.35f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(700, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "hintAlpha"
    )

    Canvas(modifier = Modifier.fillMaxSize()) {
        val cell = cellSize.toPx()
        val g = gap.toPx()
        fun centerX(col: Int) = col * (cell + g) + cell / 2f
        fun centerY(row: Int) = row * (cell + g) + cell / 2f

        for (target in listOf(hint.first, hint.second)) {
            drawCircle(
                color = ComboGold.copy(alpha = alpha),
                radius = cell * 0.48f,
                center = Offset(centerX(target.col), centerY(target.row)),
                style = Stroke(width = 3.dp.toPx())
            )
        }
    }
}

/** A lightweight particle burst emitted from merged cells. */
@Composable
private fun SparkField(sparks: List<Spark>, cellSize: Dp, gap: Dp) {
    Canvas(modifier = Modifier.fillMaxSize()) {
        val cell = cellSize.toPx()
        val g = gap.toPx()
        fun centerX(col: Int) = col * (cell + g) + cell / 2f
        fun centerY(row: Int) = row * (cell + g) + cell / 2f

        sparks.forEach { spark ->
            val elapsed = (System.currentTimeMillis() - spark.born).toFloat()
            val t = (elapsed / 450f).coerceIn(0f, 1f)
            if (t >= 1f) return@forEach

            val distance = cell * 0.9f * t
            val center = Offset(centerX(spark.cell.col), centerY(spark.cell.row))
            val position = Offset(
                center.x + cos(spark.angle) * distance,
                center.y + sin(spark.angle) * distance
            )
            val sparkAlpha = 1f - t
            val sparkRadius = 2.5.dp.toPx() * (1f - t * 0.5f)
            drawCircle(
                color = Color(spark.color).copy(alpha = sparkAlpha),
                radius = sparkRadius,
                center = position
            )
        }
    }
}

/** Horizontal shake used to reject an invalid swipe. */
@Composable
private fun rememberShakeOffset(shake: Boolean): Float {
    val offset = remember { Animatable(0f) }
    LaunchedEffect(shake) {
        if (shake) {
            offset.snapTo(0f)
            for (i in 0 until 3) {
                offset.animateTo(
                    targetValue = if (i % 2 == 0) 6f else -6f,
                    animationSpec = tween(70)
                )
            }
            offset.animateTo(0f, tween(70))
        } else {
            offset.snapTo(0f)
        }
    }
    return offset.value
}
