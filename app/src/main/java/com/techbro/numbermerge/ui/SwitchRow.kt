package com.techbro.numbermerge.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.techbro.numbermerge.ui.theme.AccentGreen
import com.techbro.numbermerge.ui.theme.LabelStyle
import com.techbro.numbermerge.ui.theme.MutedText
import com.techbro.numbermerge.ui.theme.SurfaceDarkBorder
import com.techbro.numbermerge.ui.theme.TileText

/**
 * A labelled on/off switch.
 *
 * The whole row is the touch target, not just the switch, which makes it comfortable to hit
 * on a phone. The state is conveyed by the switch position, the switch colour and the text
 * label, so it does not rely on colour alone.
 *
 * This is a shared primitive: any screen that needs a preference switch reuses it.
 */
@Composable
fun SwitchRow(
    icon: ImageVector,
    label: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    val stateText = if (checked) "on" else "off"

    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(SurfaceDarkBorder.copy(alpha = 0.4f))
            .border(1.dp, SurfaceDarkBorder, RoundedCornerShape(14.dp))
            .clickable { onCheckedChange(!checked) }
            .semantics { contentDescription = "$label $stateText" }
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = if (checked) AccentGreen else MutedText,
            modifier = Modifier.size(18.dp)
        )
        Spacer(Modifier.width(12.dp))
        Text(
            text = label,
            color = if (checked) TileText else MutedText,
            style = LabelStyle,
            fontSize = 14.sp,
            modifier = Modifier.weight(1f)
        )
        Spacer(Modifier.width(12.dp))
        Switch(checked = checked)
    }
}

/**
 * The switch itself. Kept separate so the visual can be reused on its own if needed.
 */
@Composable
private fun Switch(
    checked: Boolean,
    modifier: Modifier = Modifier
) {
    val trackColor = if (checked) AccentGreen else SurfaceDarkBorder
    val knobColor = if (checked) TileText else MutedText

    Box(
        modifier = modifier
            .width(46.dp)
            .height(26.dp)
            .clip(RoundedCornerShape(13.dp))
            .background(trackColor),
        contentAlignment = if (checked) Alignment.CenterEnd else Alignment.CenterStart
    ) {
        Box(
            modifier = Modifier
                .padding(horizontal = 3.dp)
                .size(20.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(knobColor)
        )
    }
}
