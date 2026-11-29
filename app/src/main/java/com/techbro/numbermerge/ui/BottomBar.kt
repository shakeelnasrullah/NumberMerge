package com.techbro.numbermerge.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.techbro.numbermerge.ui.theme.DangerRed
import com.techbro.numbermerge.ui.theme.MutedText
import com.techbro.numbermerge.ui.theme.SurfaceDark
import com.techbro.numbermerge.ui.theme.SurfaceDarkBorder
import com.techbro.numbermerge.ui.theme.TileText

/**
 * The bottom bar: the power (bomb) tile on the left and the row of four icon buttons.
 * Every control is functional.
 */
@Composable
fun BottomBar(
    canUndo: Boolean,
    canBomb: Boolean,
    showNewBadge: Boolean,
    onHint: () -> Unit,
    onHintLongPress: () -> Unit,
    onUndo: () -> Unit,
    onGift: () -> Unit,
    onPause: () -> Unit,
    onBomb: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        PowerTile(
            enabled = canBomb,
            showNewBadge = showNewBadge,
            onClick = onBomb
        )

        Row(
            horizontalArrangement = Arrangement.spacedBy(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(
                icon = GameIcons.Megaphone,
                description = "Hint",
                onClick = onHint,
                onLongClick = onHintLongPress
            )
            IconButton(
                icon = GameIcons.Undo,
                description = "Undo",
                enabled = canUndo,
                onClick = onUndo
            )
            IconButton(
                icon = GameIcons.Gift,
                description = "Daily gift",
                tint = com.techbro.numbermerge.ui.theme.GemCyan,
                onClick = onGift
            )
            IconButton(
                icon = GameIcons.Pause,
                description = "Pause",
                onClick = onPause
            )
        }
    }
}

/** The square power tile with the red `NEW` badge. */
@Composable
private fun PowerTile(enabled: Boolean, showNewBadge: Boolean, onClick: () -> Unit) {
    Box(
        modifier = Modifier.size(48.dp),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .size(48.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(SurfaceDark)
                .border(1.dp, SurfaceDarkBorder, RoundedCornerShape(12.dp))
                .combinedClickable(
                    onClick = onClick,
                    onLongClick = {}
                )
                .semantics { contentDescription = "Bomb tile" },
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = GameIcons.Bomb,
                contentDescription = null,
                tint = if (enabled) TileText else MutedText,
                modifier = Modifier.size(24.dp)
            )
        }
        if (showNewBadge) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .offset(x = 6.dp, y = (-6).dp)
                    .clip(RoundedCornerShape(6.dp))
                    .background(DangerRed)
                    .padding(horizontal = 4.dp, vertical = 1.dp)
            ) {
                Text(
                    text = "NEW",
                    color = TileText,
                    fontSize = 8.sp,
                    style = com.techbro.numbermerge.ui.theme.LabelStyle
                )
            }
        }
    }
}

@Composable
private fun IconButton(
    icon: ImageVector,
    description: String,
    enabled: Boolean = true,
    tint: Color = TileText,
    onClick: () -> Unit,
    onLongClick: (() -> Unit)? = null
) {
    Box(
        modifier = Modifier
            .size(48.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(SurfaceDark)
            .border(1.dp, SurfaceDarkBorder, RoundedCornerShape(12.dp))
            .then(
                if (onLongClick != null) {
                    Modifier.combinedClickable(onClick = onClick, onLongClick = onLongClick)
                } else {
                    Modifier.clickable(onClick = onClick)
                }
            )
            .semantics { contentDescription = description },
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = if (enabled) tint else MutedText,
            modifier = Modifier.size(24.dp)
        )
    }
}

