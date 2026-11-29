package com.techbro.numbermerge.ui

import androidx.compose.ui.graphics.Color
import com.techbro.numbermerge.ui.theme.AccentGreen
import com.techbro.numbermerge.ui.theme.CrownGold
import com.techbro.numbermerge.ui.theme.DangerRed
import com.techbro.numbermerge.ui.theme.GemCyan
import com.techbro.numbermerge.ui.theme.Tile128
import com.techbro.numbermerge.ui.theme.Tile16
import com.techbro.numbermerge.ui.theme.Tile2
import com.techbro.numbermerge.ui.theme.Tile2048
import com.techbro.numbermerge.ui.theme.Tile256
import com.techbro.numbermerge.ui.theme.Tile32
import com.techbro.numbermerge.ui.theme.Tile4
import com.techbro.numbermerge.ui.theme.Tile512
import com.techbro.numbermerge.ui.theme.Tile64
import com.techbro.numbermerge.ui.theme.Tile8
import com.techbro.numbermerge.ui.theme.Tile1024
import com.techbro.numbermerge.ui.theme.TileSuper
import com.techbro.numbermerge.ui.theme.TileTextDark

/** Fill colour for a tile of the given value. */
fun tileColor(value: Int): Color = when (value) {
    2 -> Tile2
    4 -> Tile4
    8 -> Tile8
    16 -> Tile16
    32 -> Tile32
    64 -> Tile64
    128 -> Tile128
    256 -> Tile256
    512 -> Tile512
    1024 -> Tile1024
    2048 -> Tile2048
    else -> TileSuper
}

/**
 * Text colour for a tile: light numerals on the saturated fills, dark numerals on the pale
 * amber / white tiles.
 */
fun tileTextColor(value: Int): Color = when {
    value == 128 -> TileTextDark
    value >= 2048 -> TileTextDark
    else -> Color.White
}

/** Border/shadow colour used to give the flat tiles a touch of depth. */
fun tileBorderColor(value: Int): Color = tileColor(value).copy(alpha = 0.55f)

/** The colour used for the green adjacency connectors and hints. */
val ConnectorColor: Color = AccentGreen
val HintColor: Color = CrownGold
val BombColor: Color = DangerRed
val GiftColor: Color = GemCyan
