package com.techbro.numbermerge.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.techbro.numbermerge.game.GameState
import com.techbro.numbermerge.game.GameViewModel
import com.techbro.numbermerge.ui.theme.AccentGreen
import com.techbro.numbermerge.ui.theme.CardDark
import com.techbro.numbermerge.ui.theme.ComboGold
import com.techbro.numbermerge.ui.theme.CrownGold
import com.techbro.numbermerge.ui.theme.DangerRed
import com.techbro.numbermerge.ui.theme.GemCyan
import com.techbro.numbermerge.ui.theme.LabelStyle
import com.techbro.numbermerge.ui.theme.MutedText
import com.techbro.numbermerge.ui.theme.Scrim
import com.techbro.numbermerge.ui.theme.SurfaceDarkBorder
import com.techbro.numbermerge.ui.theme.TileText

/**
 * Full-screen scrim with a centred card.
 *
 * [minWidth] gives a card a floor on its width so a dialog whose content is mostly short
 * text still has room to breathe; the card wraps its content when it is narrower.
 */
@Composable
private fun DialogCard(
    borderColor: Color,
    minWidth: Dp = 0.dp,
    content: @Composable () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Scrim)
            .clickable(enabled = false) {},
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .padding(28.dp)
                .widthIn(min = minWidth)
                .clip(RoundedCornerShape(22.dp))
                .background(CardDark)
                .border(2.dp, borderColor, RoundedCornerShape(22.dp))
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            content()
        }
    }
}

/** A primary action button used by all the overlays. */
@Composable
fun PrimaryButton(
    text: String,
    color: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .background(color)
            .clickable(onClick = onClick)
            .padding(horizontal = 22.dp, vertical = 12.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = text,
            color = TileText,
            style = LabelStyle,
            fontSize = 15.sp
        )
    }
}

/** A secondary action button. */
@Composable
fun SecondaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .background(SurfaceDarkBorder.copy(alpha = 0.4f))
            .border(1.dp, SurfaceDarkBorder, RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 22.dp, vertical = 12.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = text,
            color = TileText,
            style = LabelStyle,
            fontSize = 15.sp
        )
    }
}

/** Shown when the level target has been reached. */
@Composable
fun WinOverlay(
    state: GameState,
    onNextLevel: () -> Unit,
    onMenu: () -> Unit
) {
    DialogCard(borderColor = CrownGold) {
        Text(
            text = "Level Complete!",
            color = CrownGold,
            fontSize = 26.sp,
            style = com.techbro.numbermerge.ui.theme.ComboStyle
        )
        Spacer(Modifier.height(6.dp))
        Text(
            text = "Target ${state.target()} reached",
            color = MutedText,
            style = LabelStyle
        )
        Spacer(Modifier.height(18.dp))
        StatRow("Score", formatNumber(state.score))
        StatRow("Gems", state.gems.toString())
        Spacer(Modifier.height(22.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            PrimaryButton("Next Level", AccentGreen, onNextLevel)
            SecondaryButton("Menu", onMenu)
        }
    }
}

/** Shown when no legal move remains. */
@Composable
fun LoseOverlay(
    state: GameState,
    onRestart: () -> Unit,
    onMenu: () -> Unit
) {
    DialogCard(borderColor = DangerRed) {
        Text(
            text = "No Moves Left!",
            color = DangerRed,
            fontSize = 26.sp,
            style = com.techbro.numbermerge.ui.theme.ComboStyle
        )
        Spacer(Modifier.height(18.dp))
        StatRow("Score", formatNumber(state.score))
        StatRow("Best", formatNumber(state.bestScore))
        StatRow("Gems", state.gems.toString())
        Spacer(Modifier.height(22.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            PrimaryButton("Restart", DangerRed, onRestart)
            SecondaryButton("Menu", onMenu)
        }
    }
}

/**
 * The pause sheet.
 *
 * Deliberately free of any stats or numbers: it holds only the controls the player needs
 * while the game is stopped — Resume, Restart, How to Play and the two audio toggles.
 */
@Composable
fun PauseOverlay(
    musicEnabled: Boolean,
    soundEnabled: Boolean,
    onResume: () -> Unit,
    onRestart: () -> Unit,
    onHowToPlay: () -> Unit,
    onToggleMusic: () -> Unit,
    onToggleSound: () -> Unit
) {
    DialogCard(borderColor = SurfaceDarkBorder) {
        Text(
            text = "Paused",
            color = TileText,
            fontSize = 24.sp,
            style = com.techbro.numbermerge.ui.theme.ComboStyle
        )
        Spacer(Modifier.height(20.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            PrimaryButton("Resume", AccentGreen, onResume)
            SecondaryButton("Restart", onRestart)
        }
        Spacer(Modifier.height(10.dp))
        SecondaryButton("How to play", onHowToPlay)
        Spacer(Modifier.height(22.dp))
        Row(
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            ToggleButton(
                icon = GameIcons.MusicNote,
                label = "Music",
                enabled = musicEnabled,
                onClick = onToggleMusic
            )
            ToggleButton(
                icon = GameIcons.Speaker,
                label = "Sound",
                enabled = soundEnabled,
                onClick = onToggleSound
            )
        }
    }
}

/**
 * A toggle button that shows a label and an icon. The active state is signalled by the icon
 * colour and the suffix on the label, so the state is readable without relying on colour alone.
 */
@Composable
fun ToggleButton(
    icon: ImageVector,
    label: String,
    enabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val stateText = if (enabled) "on" else "off"
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .background(SurfaceDarkBorder.copy(alpha = 0.4f))
            .border(1.dp, SurfaceDarkBorder, RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .semantics { contentDescription = "$label $stateText" }
            .padding(horizontal = 16.dp, vertical = 10.dp),
        contentAlignment = Alignment.Center
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (enabled) AccentGreen else MutedText,
                modifier = Modifier.size(18.dp)
            )
            Text(
                text = "$label ${if (enabled) "On" else "Off"}",
                color = if (enabled) TileText else MutedText,
                style = LabelStyle,
                fontSize = 13.sp
            )
        }
    }
}

/** The daily gift dialog. */
@Composable
fun GiftDialog(
    alreadyClaimed: Boolean,
    onClaim: () -> Unit,
    onAdReward: () -> Unit,
    onDismiss: () -> Unit
) {
    DialogCard(borderColor = GemCyan, minWidth = 320.dp) {
        Text(
            text = "Daily Gift",
            color = GemCyan,
            fontSize = 24.sp,
            style = com.techbro.numbermerge.ui.theme.ComboStyle
        )
        Spacer(Modifier.height(8.dp))
        Text(
            text = if (alreadyClaimed) {
                "You already claimed today's gift. Come back tomorrow!"
            } else {
                "Claim ${GameViewModel.GIFT_AMOUNT} free gems."
            },
            color = MutedText,
            style = LabelStyle,
            textAlign = TextAlign.Center
        )
        Spacer(Modifier.height(20.dp))
        if (!alreadyClaimed) {
            PrimaryButton("+${GameViewModel.GIFT_AMOUNT} Gems", GemCyan, onClaim)
            Spacer(Modifier.height(10.dp))
            SecondaryButton("Watch for +${GameViewModel.GIFT_AD_AMOUNT}", onAdReward)
            Spacer(Modifier.height(10.dp))
        }
        SecondaryButton("Close", onDismiss)
    }
}

/** Confirmation before gems are spent on an automatic merge. */
@Composable
fun AutoMergeDialog(
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    DialogCard(borderColor = ComboGold) {
        Text(
            text = "Auto Merge",
            color = ComboGold,
            fontSize = 24.sp,
            style = com.techbro.numbermerge.ui.theme.ComboStyle
        )
        Spacer(Modifier.height(8.dp))
        Text(
            text = "Spend ${GameViewModel.COST_AUTO_MERGE} gems to merge the suggested pair right now?",
            color = MutedText,
            style = LabelStyle,
            textAlign = TextAlign.Center
        )
        Spacer(Modifier.height(20.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            PrimaryButton("Merge", ComboGold, onConfirm)
            SecondaryButton("Cancel", onDismiss)
        }
    }
}

/** Explains the rules. */
@Composable
fun HowToPlayDialog(onDismiss: () -> Unit) {
    DialogCard(borderColor = AccentGreen) {
        Text(
            text = "How to Play",
            color = AccentGreen,
            fontSize = 24.sp,
            style = com.techbro.numbermerge.ui.theme.ComboStyle
        )
        Spacer(Modifier.height(12.dp))
        Column(
            modifier = Modifier.verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            RuleLine("Swipe the board to slide every tile.")
            RuleLine("Two tiles with the same number merge into one.")
            RuleLine("Merging more tiles in a single swipe builds a combo multiplier.")
            RuleLine("Reach the target tile to clear the level.")
            RuleLine("You lose only when no move is left.")
        }
        Spacer(Modifier.height(20.dp))
        PrimaryButton("Got it", AccentGreen, onDismiss)
    }
}

@Composable
private fun RuleLine(text: String) {
    Row(verticalAlignment = Alignment.Top) {
        Box(
            modifier = Modifier
                .padding(top = 6.dp)
                .size(6.dp)
                .clip(RoundedCornerShape(50))
                .background(AccentGreen)
        )
        Spacer(Modifier.width(10.dp))
        Text(
            text = text,
            color = TileText,
            style = LabelStyle
        )
    }
}

@Composable
private fun StatRow(label: String, value: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 3.dp),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(text = label, color = MutedText, style = LabelStyle)
        Text(text = value, color = TileText, style = LabelStyle)
    }
}
