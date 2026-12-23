package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.VolumeOff
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.game.GamePhase
import com.example.game.LudoGameState
import com.example.game.MoveOption
import com.example.game.PlayerSlot
import com.example.ui.components.AnimatedDice
import com.example.ui.components.CustomModeDisclosureBanner
import com.example.ui.components.LudoBoardCanvas
import com.example.ui.components.RoyalGradientBackdrop
import com.example.ui.components.VictoryOverlay
import com.example.ui.theme.CrownGold
import com.example.ui.theme.CrownGoldLight
import com.example.ui.theme.EmeraldOnline
import com.example.ui.theme.RoyalIndigoDeep
import com.example.ui.theme.RoyalIndigoElevated
import com.example.ui.theme.RoyalIndigoSurface
import com.example.ui.theme.RoyalOutline

@Composable
fun GameBoardScreen(
    gameState: LudoGameState,
    isDiceRolling: Boolean,
    soundEnabled: Boolean,
    myUid: String = "",
    isOnlineWaiting: Boolean = false,
    isHost: Boolean = false,
    onStartWaitingRoom: () -> Unit = {},
    onToggleSound: () -> Unit,
    onRollDice: () -> Unit,
    onSelectMove: (MoveOption) -> Unit,
    onPlayAgain: () -> Unit,
    onExit: () -> Unit
) {
    var showLeaveDialog by remember { mutableStateOf(false) }
    var copiedNotice by remember { mutableStateOf(false) }
    val clipboard = LocalClipboardManager.current

    BackHandler {
        if (gameState.phase == GamePhase.GAME_OVER || isOnlineWaiting) onExit()
        else showLeaveDialog = true
    }

    val activePlayer = gameState.currentPlayer
    val isMyTurn = if (gameState.isOnline) {
        activePlayer?.uid == myUid
    } else {
        activePlayer?.isBot == false
    }
    val canRoll = !isOnlineWaiting && gameState.phase == GamePhase.ROLL && isMyTurn && !isDiceRolling
    val canMoveTokens = !isOnlineWaiting && gameState.phase == GamePhase.MOVE && isMyTurn

    RoyalGradientBackdrop {
        Box(modifier = Modifier.fillMaxSize()) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier
                    .fillMaxSize()
                    .windowInsetsPadding(WindowInsets.safeDrawing)
                    .padding(horizontal = 12.dp, vertical = 8.dp)
            ) {
                // Top Match Bar
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth().widthIn(max = 600.dp)
                ) {
                    IconButton(
                        onClick = {
                            if (gameState.phase == GamePhase.GAME_OVER || isOnlineWaiting) onExit()
                            else showLeaveDialog = true
                        },
                        modifier = Modifier.testTag("game_back_button")
                    ) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Leave match", tint = Color.White)
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (gameState.isOnline) "Room ${gameState.roomCode}" else gameState.mode.label,
                            style = MaterialTheme.typography.titleLarge,
                            color = CrownGoldLight,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = if (gameState.mode.isTeamMode) "Team Gold (R+Y) vs Team Jade (G+B)" else "Roll 6 to unlock • Stars are safe",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    if (gameState.isOnline && gameState.roomCode.isNotBlank()) {
                        Surface(
                            color = RoyalIndigoElevated,
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier
                                .border(1.dp, CrownGold.copy(alpha = 0.6f), RoundedCornerShape(10.dp))
                                .clickable {
                                    clipboard.setText(AnnotatedString(gameState.roomCode))
                                    copiedNotice = true
                                }
                                .padding(horizontal = 10.dp, vertical = 8.dp)
                                .testTag("copy_room_code_button")
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = if (copiedNotice) "COPIED" else gameState.roomCode,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = CrownGoldLight
                                )
                                Spacer(Modifier.width(4.dp))
                                Icon(Icons.Rounded.ContentCopy, contentDescription = "Copy code", tint = CrownGold, modifier = Modifier.size(14.dp))
                            }
                        }
                    }
                    IconButton(onClick = onToggleSound, modifier = Modifier.testTag("game_sound_toggle")) {
                        Icon(
                            imageVector = if (soundEnabled) Icons.Rounded.VolumeUp else Icons.Rounded.VolumeOff,
                            contentDescription = "Toggle sound",
                            tint = if (soundEnabled) CrownGoldLight else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                // Disclosed Custom Mode Banner (ALWAYS visible to every player when active)
                AnimatedVisibility(visible = gameState.customDiceActive) {
                    CustomModeDisclosureBanner(modifier = Modifier.padding(vertical = 4.dp).widthIn(max = 600.dp))
                }

                // Top Player HUD Row (Slots 0 & 1)
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth().widthIn(max = 600.dp).padding(vertical = 4.dp)
                ) {
                    gameState.players.getOrNull(0)?.let {
                        PlayerHudChip(it, gameState.currentTurnSlot == it.slotIndex, Modifier.weight(1f))
                    }
                    gameState.players.getOrNull(1)?.let {
                        PlayerHudChip(it, gameState.currentTurnSlot == it.slotIndex, Modifier.weight(1f))
                    }
                }

                // Main Interactive Ludo Board
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .widthIn(max = 560.dp)
                        .padding(vertical = 4.dp)
                ) {
                    LudoBoardCanvas(
                        gameState = gameState,
                        canInteract = canMoveTokens,
                        onTokenSelected = onSelectMove
                    )

                    if (isOnlineWaiting) {
                        Surface(
                            color = RoyalIndigoDeep.copy(alpha = 0.90f),
                            shape = RoundedCornerShape(22.dp),
                            modifier = Modifier
                                .border(1.5.dp, CrownGold, RoundedCornerShape(22.dp))
                                .padding(horizontal = 24.dp, vertical = 20.dp)
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text("Waiting for Players...", style = MaterialTheme.typography.headlineMedium, color = CrownGoldLight)
                                Spacer(Modifier.height(6.dp))
                                Text(
                                    "Share room code: ${gameState.roomCode}",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = EmeraldOnline
                                )
                                Spacer(Modifier.height(4.dp))
                                Text(
                                    "${gameState.players.size} player(s) seated",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                if (isHost && gameState.players.size >= 2) {
                                    Spacer(Modifier.height(14.dp))
                                    Button(
                                        onClick = onStartWaitingRoom,
                                        colors = ButtonDefaults.buttonColors(containerColor = CrownGold, contentColor = RoyalIndigoDeep),
                                        shape = RoundedCornerShape(14.dp),
                                        modifier = Modifier.testTag("start_online_room_button")
                                    ) {
                                        Icon(Icons.Rounded.PlayArrow, contentDescription = null)
                                        Spacer(Modifier.width(4.dp))
                                        Text("Start Now")
                                    }
                                }
                            }
                        }
                    }
                }

                // Bottom Player HUD Row (Slots 2 & 3 if present)
                if (gameState.players.size > 2) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth().widthIn(max = 600.dp).padding(vertical = 4.dp)
                    ) {
                        gameState.players.getOrNull(2)?.let {
                            PlayerHudChip(it, gameState.currentTurnSlot == it.slotIndex, Modifier.weight(1f))
                        }
                        gameState.players.getOrNull(3)?.let {
                            PlayerHudChip(it, gameState.currentTurnSlot == it.slotIndex, Modifier.weight(1f))
                        }
                    }
                }

                // Interactive Dice Control Dock
                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = RoyalIndigoSurface,
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 600.dp)
                        .border(
                            1.5.dp,
                            activePlayer?.color?.primary?.copy(alpha = 0.75f) ?: RoyalOutline,
                            RoundedCornerShape(22.dp)
                        )
                        .padding(horizontal = 14.dp, vertical = 10.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Box(
                                    modifier = Modifier
                                        .size(10.dp)
                                        .clip(CircleShape)
                                        .background(activePlayer?.color?.primary ?: CrownGold)
                                )
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    text = if (canRoll) "YOUR TURN — TAP DIE" else if (canMoveTokens) "TAP A GLOWING TOKEN" else activePlayer?.name ?: "Match",
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                    color = if (canRoll || canMoveTokens) CrownGoldLight else Color.White,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Spacer(Modifier.height(3.dp))
                            Text(
                                text = gameState.statusMessage,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                            if (gameState.recentRolls.isNotEmpty()) {
                                Spacer(Modifier.height(6.dp))
                                Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                                    Text("Rolls:", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    gameState.recentRolls.take(6).forEach { r ->
                                        Box(
                                            contentAlignment = Alignment.Center,
                                            modifier = Modifier
                                                .size(20.dp)
                                                .clip(RoundedCornerShape(5.dp))
                                                .background(if (r == 6) CrownGold else RoyalIndigoElevated)
                                        ) {
                                            Text(
                                                text = "$r",
                                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                                color = if (r == 6) RoyalIndigoDeep else Color.White
                                            )
                                        }
                                    }
                                }
                            }
                        }
                        Spacer(Modifier.width(12.dp))
                        AnimatedDice(
                            value = gameState.diceValue,
                            rollTrigger = gameState.rollSequence,
                            isRolling = isDiceRolling,
                            accentColor = activePlayer?.color?.primary ?: CrownGold,
                            enabled = canRoll,
                            onRoll = onRollDice,
                            size = 74.dp
                        )
                    }
                }
            }

            // Victory Celebration Overlay
            if (gameState.phase == GamePhase.GAME_OVER) {
                val winnerName = if (gameState.mode.isTeamMode) {
                    if (gameState.winnerTeam == 0) "Team Gold Wins!" else "Team Jade Wins!"
                } else {
                    val w = gameState.players.firstOrNull { it.slotIndex == gameState.winnerSlot }
                    "${w?.name ?: "Winner"} Takes the Crown!"
                }
                val p0 = gameState.players.firstOrNull { if (gameState.isOnline) it.uid == myUid else it.slotIndex == 0 }
                val won = if (gameState.mode.isTeamMode) gameState.winnerTeam == p0?.team else gameState.winnerSlot == p0?.slotIndex
                VictoryOverlay(
                    winnerTitle = winnerName,
                    subtitle = if (won) "Royal champion performance!" else "Great match — rematch to claim the crown!",
                    coinsEarned = if (won) 200 else 35,
                    captures = p0?.captures ?: 0,
                    sixes = p0?.sixesRolled ?: 0,
                    onPlayAgain = onPlayAgain,
                    onExit = onExit
                )
            }
        }
    }

    if (showLeaveDialog) {
        AlertDialog(
            onDismissRequest = { showLeaveDialog = false },
            containerColor = RoyalIndigoSurface,
            title = { Text("Leave Match?", color = CrownGoldLight) },
            text = {
                Text(
                    if (gameState.isOnline) "You can reconnect anytime from My Active Rooms using code ${gameState.roomCode}."
                    else "Your current offline game progress will be lost.",
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    showLeaveDialog = false
                    onExit()
                }) { Text("Leave", color = CrownGold) }
            },
            dismissButton = {
                TextButton(onClick = { showLeaveDialog = false }) { Text("Keep Playing") }
            }
        )
    }
}

@Composable
private fun PlayerHudChip(
    player: PlayerSlot,
    isActive: Boolean,
    modifier: Modifier = Modifier
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .background(if (isActive) player.color.primary.copy(alpha = 0.24f) else RoyalIndigoSurface)
            .border(
                width = if (isActive) 2.dp else 1.dp,
                color = if (isActive) CrownGold else player.color.primary.copy(alpha = 0.45f),
                shape = RoundedCornerShape(14.dp)
            )
            .padding(horizontal = 10.dp, vertical = 7.dp)
    ) {
        Box(
            modifier = Modifier
                .size(22.dp)
                .clip(CircleShape)
                .background(player.color.primary)
                .border(1.5.dp, Color.White, CircleShape)
        )
        Spacer(Modifier.width(8.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = player.name,
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                color = Color.White,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Row(horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                repeat(4) { i ->
                    val isHome = i < player.homeCount
                    Box(
                        modifier = Modifier
                            .size(8.dp)
                            .clip(CircleShape)
                            .background(if (isHome) CrownGold else Color.White.copy(alpha = 0.22f))
                    )
                }
            }
        }
        if (player.isBot) {
            Text("AI", style = MaterialTheme.typography.labelSmall, color = CrownGoldLight)
        }
    }
}
