package com.techbro.numbermerge.ui

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.techbro.numbermerge.ui.theme.AccentGreen
import com.techbro.numbermerge.ui.theme.ComboGold
import com.techbro.numbermerge.ui.theme.CrownGold
import com.techbro.numbermerge.ui.theme.GemCyan
import com.techbro.numbermerge.ui.theme.HudValueStyle
import com.techbro.numbermerge.ui.theme.LabelStyle
import com.techbro.numbermerge.ui.theme.MutedText
import com.techbro.numbermerge.ui.theme.SurfaceDark
import com.techbro.numbermerge.ui.theme.SurfaceDarkBorder
import com.techbro.numbermerge.ui.theme.TileText

/**
 * The top HUD: a gem pill on the left with a green `+` badge, a crown/level pill on the right
 * and a centred score readout underneath.
 */
@Composable
fun Hud(
    gems: Int,
    level: Int,
    score: Int,
    comboCount: Int,
    onAddGemsClick: () -> Unit,
    onLevelClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            GemPill(gems = gems, onAddGemsClick = onAddGemsClick)
            LevelPill(level = level, onLevelClick = onLevelClick)
        }

        Spacer(Modifier.size(14.dp))

        ScoreReadout(score = score, comboCount = comboCount)
    }
}

@Composable
private fun GemPill(gems: Int, onAddGemsClick: () -> Unit) {
    val scale by animateFloatAsState(
        targetValue = 1f,
        animationSpec = spring(dampingRatio = 0.4f),
        label = "gemScale"
    )

    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .clip(RoundedCornerShape(24.dp))
            .background(SurfaceDark)
            .border(1.dp, SurfaceDarkBorder, RoundedCornerShape(24.dp))
            .padding(start = 12.dp, end = 16.dp, top = 8.dp, bottom = 8.dp)
    ) {
        Icon(
            imageVector = GameIcons.Diamond,
            contentDescription = null,
            tint = GemCyan,
            modifier = Modifier.size(18.dp)
        )
        Spacer(Modifier.width(6.dp))
        AnimatedContent(
            targetState = gems,
            transitionSpec = {
                (scaleIn() + fadeIn()) togetherWith (fadeOut())
            },
            label = "gemCount"
        ) { value ->
            Text(
                text = value.toString(),
                style = HudValueStyle,
                color = TileText,
                maxLines = 1
            )
        }
        Spacer(Modifier.width(8.dp))
        Box(
            modifier = Modifier
                .offset(x = 10.dp)
                .size(24.dp)
                .clip(CircleShape)
                .background(AccentGreen)
                .clickable(onClick = onAddGemsClick)
                .semantics { contentDescription = "Get more gems" },
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = "+",
                color = TileText,
                fontSize = 16.sp,
                style = HudValueStyle
            )
        }
    }
}

@Composable
private fun LevelPill(level: Int, onLevelClick: () -> Unit) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .clip(RoundedCornerShape(24.dp))
            .background(SurfaceDark)
            .border(1.dp, SurfaceDarkBorder, RoundedCornerShape(24.dp))
            .clickable(onClick = onLevelClick)
            .padding(start = 12.dp, end = 16.dp, top = 8.dp, bottom = 8.dp)
            .semantics { contentDescription = "Level $level" }
    ) {
        Icon(
            imageVector = GameIcons.Crown,
            contentDescription = null,
            tint = CrownGold,
            modifier = Modifier.size(18.dp)
        )
        Spacer(Modifier.width(8.dp))
        Text(
            text = level.toString(),
            style = HudValueStyle,
            color = TileText,
            maxLines = 1
        )
    }
}

@Composable
private fun ScoreReadout(score: Int, comboCount: Int) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = "Score ",
                style = LabelStyle,
                color = MutedText
            )
            AnimatedContent(
                targetState = score,
                transitionSpec = { (fadeIn() + scaleIn()) togetherWith fadeOut() },
                label = "score"
            ) { value ->
                Text(
                    text = formatNumber(value),
                    style = HudValueStyle,
                    color = TileText,
                    maxLines = 1,
                    overflow = TextOverflow.Clip
                )
            }
        }
        if (comboCount >= 2) {
            Text(
                text = "COMBO x$comboCount!",
                style = LabelStyle,
                color = ComboGold
            )
        }
    }
}

/** Formats a score with thousands separators, e.g. 12480 -> "12,480". */
fun formatNumber(value: Int): String {
    val negative = value < 0
    val digits = kotlin.math.abs(value).toString()
    val grouped = digits.reversed().chunked(3).joinToString(",").reversed()
    return if (negative) "-$grouped" else grouped
}
