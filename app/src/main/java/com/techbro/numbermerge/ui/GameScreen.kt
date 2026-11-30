package com.techbro.numbermerge.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.techbro.numbermerge.game.GameDialog
import com.techbro.numbermerge.game.GamePhase
import com.techbro.numbermerge.game.GameViewModel
import com.techbro.numbermerge.ui.theme.Background
import com.techbro.numbermerge.ui.theme.ComboGold
import com.techbro.numbermerge.ui.theme.ComboStyle
import com.techbro.numbermerge.ui.theme.DangerRed
import com.techbro.numbermerge.ui.theme.LabelStyle
import com.techbro.numbermerge.ui.theme.MutedText
import com.techbro.numbermerge.ui.theme.TileText

/**
 * The root game screen: HUD, board, bottom bar and the overlay stack.
 */
@Composable
fun GameScreen(
    viewModel: GameViewModel = viewModel(),
    modifier: Modifier = Modifier
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val tiles by viewModel.tiles.collectAsStateWithLifecycle()
    val ui by viewModel.ui.collectAsStateWithLifecycle()
    val haptics = LocalHapticFeedback.current
    val lifecycleOwner = LocalLifecycleOwner.current

    // Background music follows the app lifecycle: it starts when the screen appears and is
    // paused whenever the app goes to the background, so nothing plays behind other apps.
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_START -> viewModel.startBackgroundMusic()
                Lifecycle.Event.ON_STOP -> viewModel.pauseBackgroundMusic()
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            viewModel.stopBackgroundMusic()
        }
    }

    // Clear the combo event once it has been shown.
    LaunchedEffect(state.comboEvent) {
        if (state.comboEvent != null) {
            kotlinx.coroutines.delay(1200)
            viewModel.consumeComboEvent()
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Background)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.systemBars),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Column(
                modifier = Modifier
                    .widthIn(max = 520.dp)
                    .fillMaxWidth()
                    .padding(horizontal = 18.dp)
            ) {
                Spacer(Modifier.height(10.dp))

                Hud(
                    gems = state.gems,
                    level = state.level,
                    score = state.score,
                    comboCount = state.comboEvent?.comboCount ?: 0,
                    onAddGemsClick = { viewModel.showDialog(GameDialog.GIFT) },
                    onLevelClick = { viewModel.showDialog(GameDialog.PAUSE) }
                )

                Spacer(Modifier.height(12.dp))

                GameBoard(
                    state = state,
                    tiles = tiles,
                    sparks = ui.sparks,
                    hint = ui.hint,
                    bombArmed = ui.bombArmed,
                    shake = ui.shake,
                    onSwipe = { direction ->
                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        viewModel.swipe(direction)
                    },
                    onCellClick = { row, col -> viewModel.selectBombTarget(row, col) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .alpha(if (ui.bombArmed) 0.55f else 1f)
                )

                Spacer(Modifier.height(14.dp))

                BottomBar(
                    canUndo = state.undoStack.isNotEmpty() && state.phase == GamePhase.PLAYING,
                    canBomb = state.gems >= GameViewModel.COST_BOMB && state.phase == GamePhase.PLAYING,
                    showNewBadge = !state.bombUsed,
                    onHint = { viewModel.useHint() },
                    onHintLongPress = { viewModel.requestAutoMerge() },
                    onUndo = { viewModel.undo() },
                    onGift = { viewModel.showDialog(GameDialog.GIFT) },
                    onPause = { viewModel.pause() },
                    onBomb = { viewModel.enterBombMode() }
                )

                Spacer(Modifier.height(16.dp))
            }
        }

        // Combo banner. It is centred over the board so it never collides with the HUD.
        AnimatedVisibility(
            visible = state.comboEvent != null,
            enter = scaleIn() + fadeIn(),
            exit = scaleOut() + fadeOut(),
            modifier = Modifier.align(Alignment.Center)
        ) {
            val event = state.comboEvent
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(18.dp))
                    .background(Color.Black.copy(alpha = 0.75f))
                    .padding(horizontal = 22.dp, vertical = 12.dp)
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = "COMBO x${event?.comboCount ?: 0}!",
                        color = ComboGold,
                        style = ComboStyle
                    )
                    Text(
                        text = "+${formatNumber(event?.gained ?: 0)}",
                        color = TileText,
                        style = LabelStyle
                    )
                }
            }
        }

        // Toast.
        AnimatedVisibility(
            visible = ui.toast != null,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 110.dp)
        ) {
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(14.dp))
                    .background(Color.Black.copy(alpha = 0.8f))
                    .padding(horizontal = 18.dp, vertical = 10.dp)
            ) {
                Text(
                    text = ui.toast.orEmpty(),
                    color = TileText,
                    style = LabelStyle
                )
            }
        }

        // Overlays.
        when (ui.dialog) {
            GameDialog.WIN -> WinOverlay(
                state = state,
                onNextLevel = { viewModel.nextLevel() },
                onMenu = { viewModel.dismissDialog() }
            )

            GameDialog.LOSE -> LoseOverlay(
                state = state,
                onRestart = { viewModel.restart() },
                onMenu = { viewModel.dismissDialog() }
            )

            GameDialog.PAUSE -> PauseOverlay(
                musicEnabled = ui.musicEnabled,
                soundEnabled = ui.soundEnabled,
                onResume = { viewModel.resume() },
                onRestart = { viewModel.restart() },
                onHowToPlay = { viewModel.showHowToPlay() },
                onToggleMusic = { viewModel.toggleMusic() },
                onToggleSound = { viewModel.toggleSound() }
            )

            GameDialog.GIFT -> GiftDialog(
                alreadyClaimed = state.lastGiftDate == com.techbro.numbermerge.game.GameStorage.todayKey(),
                onClaim = { viewModel.claimGift() },
                onAdReward = { viewModel.claimAdGift() },
                onDismiss = { viewModel.dismissDialog() }
            )

            GameDialog.AUTO_MERGE -> AutoMergeDialog(
                onConfirm = { viewModel.confirmAutoMerge() },
                onDismiss = { viewModel.dismissDialog() }
            )

            GameDialog.HOW_TO_PLAY -> HowToPlayDialog(
                onDismiss = { viewModel.closeHowToPlay() }
            )

            GameDialog.BOMB_CONFIRM -> Unit
            GameDialog.NONE -> Unit
        }
    }
}
