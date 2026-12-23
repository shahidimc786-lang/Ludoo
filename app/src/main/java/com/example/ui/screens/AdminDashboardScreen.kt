package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.AdminAuditLog
import com.example.data.GameRoom
import com.example.data.UiState
import com.example.ui.components.RoyalGradientBackdrop
import com.example.ui.theme.CrownGold
import com.example.ui.theme.CrownGoldLight
import com.example.ui.theme.CustomModeBadge
import com.example.ui.theme.EmeraldOnline
import com.example.ui.theme.RoyalIndigoDeep
import com.example.ui.theme.RoyalIndigoElevated
import com.example.ui.theme.RoyalIndigoSurface
import com.example.ui.theme.RoyalOutline

@Composable
fun AdminDashboardScreen(
    roomsState: UiState<List<GameRoom>>,
    logsState: UiState<List<AdminAuditLog>>,
    onToggleCustomDice: (roomCode: String, enabled: Boolean) -> Unit,
    onSetForcedDice: (roomCode: String, value: Int) -> Unit,
    onUpdateRules: (roomCode: String, fast: Boolean, extra6: Boolean, threeSix: Boolean, safeStars: Boolean) -> Unit,
    onBack: () -> Unit
) {
    BackHandler(onBack = onBack)
    var selectedRoomCode by remember { mutableStateOf<String?>(null) }

    RoyalGradientBackdrop {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
        ) {
            // Header
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth().widthIn(max = 640.dp).padding(horizontal = 8.dp, vertical = 8.dp)
            ) {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back", tint = Color.White)
                }
                Icon(Icons.Rounded.AdminPanelSettings, contentDescription = null, tint = CustomModeBadge, modifier = Modifier.size(26.dp))
                Spacer(Modifier.width(8.dp))
                Column {
                    Text("Remote Admin Console", style = MaterialTheme.typography.titleLarge, color = CustomModeBadge)
                    Text("Real-time Firestore sync • Private custom matches only", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }

            LazyColumn(
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.widthIn(max = 640.dp).fillMaxSize()
            ) {
                item {
                    Text("Active & Waiting Matches", style = MaterialTheme.typography.titleLarge, color = CrownGoldLight)
                }

                when (roomsState) {
                    is UiState.Loading -> item { CircularProgressIndicator(color = CrownGold) }
                    is UiState.Error -> item { Text(roomsState.message, color = MaterialTheme.colorScheme.error) }
                    is UiState.Success -> {
                        val rooms = roomsState.data
                        if (rooms.isEmpty()) {
                            item {
                                Surface(shape = RoundedCornerShape(16.dp), color = RoyalIndigoSurface, modifier = Modifier.fillMaxWidth()) {
                                    Text("No online matches found yet.", modifier = Modifier.padding(16.dp), color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                        } else {
                            items(rooms, key = { it.roomCode }) { room ->
                                val isSelected = selectedRoomCode == room.roomCode
                                val isPrivate = room.visibility == "PRIVATE"
                                Surface(
                                    shape = RoundedCornerShape(18.dp),
                                    color = if (isSelected) RoyalIndigoElevated else RoyalIndigoSurface,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .border(
                                            width = if (isSelected) 2.dp else 1.dp,
                                            color = if (room.customDiceEnabled) CustomModeBadge else if (isSelected) CrownGold else RoyalOutline,
                                            shape = RoundedCornerShape(18.dp)
                                        )
                                        .clickable { selectedRoomCode = if (isSelected) null else room.roomCode }
                                ) {
                                    Column(modifier = Modifier.padding(14.dp)) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Text(room.roomCode, style = MaterialTheme.typography.titleLarge, color = CrownGoldLight, modifier = Modifier.weight(1f))
                                            Surface(
                                                color = (if (isPrivate) CustomModeBadge else EmeraldOnline).copy(alpha = 0.2f),
                                                shape = RoundedCornerShape(8.dp)
                                            ) {
                                                Text(
                                                    text = "${room.visibility} • ${room.status}",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = if (isPrivate) CustomModeBadge else EmeraldOnline,
                                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                                )
                                            }
                                        }
                                        Spacer(Modifier.height(4.dp))
                                        val turnName = room.playerNames.getOrElse(room.currentTurnSlot.toInt()) { "Slot ${room.currentTurnSlot + 1}" }
                                        Text(
                                            "Players: ${room.playerNames.joinToString(", ")}",
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = Color.White
                                        )
                                        Text(
                                            "Turn: $turnName • Phase: ${room.turnPhase} • Last die: ${room.diceValue} • Recent: ${room.recentRolls.take(6).joinToString(",")}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )

                                        if (isSelected) {
                                            Spacer(Modifier.height(12.dp))
                                            if (isPrivate) {
                                                // Disclosed Custom Dice Control (PRIVATE rooms ONLY)
                                                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                                                    Icon(Icons.Rounded.Visibility, contentDescription = null, tint = CustomModeBadge, modifier = Modifier.size(18.dp))
                                                    Spacer(Modifier.width(8.dp))
                                                    Text(
                                                        "Custom Dice Mode (Visible to players)",
                                                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                                                        color = CustomModeBadge,
                                                        modifier = Modifier.weight(1f)
                                                    )
                                                    Switch(
                                                        checked = room.customDiceEnabled,
                                                        onCheckedChange = { onToggleCustomDice(room.roomCode, it) },
                                                        colors = SwitchDefaults.colors(checkedTrackColor = CustomModeBadge, checkedThumbColor = RoyalIndigoDeep)
                                                    )
                                                }
                                                if (room.customDiceEnabled) {
                                                    Spacer(Modifier.height(8.dp))
                                                    Text(
                                                        text = if (room.forcedNextDice in 1L..6L) "Queued Next Roll: ${room.forcedNextDice}" else "Select Next Dice Value (1–6):",
                                                        style = MaterialTheme.typography.labelMedium,
                                                        color = Color.White
                                                    )
                                                    Spacer(Modifier.height(8.dp))
                                                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                                                        (1..6).forEach { value ->
                                                            val active = room.forcedNextDice == value.toLong()
                                                            Box(
                                                                contentAlignment = Alignment.Center,
                                                                modifier = Modifier
                                                                    .weight(1f)
                                                                    .height(44.dp)
                                                                    .clip(RoundedCornerShape(10.dp))
                                                                    .background(if (active) CustomModeBadge else RoyalIndigoDeep)
                                                                    .border(1.dp, if (active) Color.White else CustomModeBadge.copy(alpha = 0.6f), RoundedCornerShape(10.dp))
                                                                    .clickable { onSetForcedDice(room.roomCode, value) }
                                                                    .testTag("admin_die_$value")
                                                            ) {
                                                                Text(
                                                                    "$value",
                                                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                                                    color = if (active) RoyalIndigoDeep else Color.White
                                                                )
                                                            }
                                                        }
                                                    }
                                                    Spacer(Modifier.height(6.dp))
                                                    OutlinedButton(
                                                        onClick = { onSetForcedDice(room.roomCode, 0) },
                                                        modifier = Modifier.fillMaxWidth()
                                                    ) {
                                                        Text("Clear Queued Die (Random)")
                                                    }
                                                }
                                            } else {
                                                // Public match protection indicator
                                                Row(
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .clip(RoundedCornerShape(12.dp))
                                                        .background(EmeraldOnline.copy(alpha = 0.14f))
                                                        .padding(10.dp)
                                                ) {
                                                    Icon(Icons.Rounded.Lock, contentDescription = null, tint = EmeraldOnline, modifier = Modifier.size(18.dp))
                                                    Spacer(Modifier.width(8.dp))
                                                    Text(
                                                        "Public matchmaking room: manual dice strictly locked by Firestore Security Rules.",
                                                        style = MaterialTheme.typography.bodyMedium,
                                                        color = EmeraldOnline
                                                    )
                                                }
                                            }

                                            Spacer(Modifier.height(10.dp))
                                            Text("Match Rules", style = MaterialTheme.typography.labelMedium, color = CrownGoldLight)
                                            RuleSwitchRow("Fast Unlock (1 or 6)", room.fastMode) {
                                                onUpdateRules(room.roomCode, it, room.extraTurnOnSix, room.threeSixPenalty, room.safeStarsEnabled)
                                            }
                                            RuleSwitchRow("Extra Turn on 6", room.extraTurnOnSix) {
                                                onUpdateRules(room.roomCode, room.fastMode, it, room.threeSixPenalty, room.safeStarsEnabled)
                                            }
                                            RuleSwitchRow("Three 6s Penalty", room.threeSixPenalty) {
                                                onUpdateRules(room.roomCode, room.fastMode, room.extraTurnOnSix, it, room.safeStarsEnabled)
                                            }
                                            RuleSwitchRow("Safe Star Squares", room.safeStarsEnabled) {
                                                onUpdateRules(room.roomCode, room.fastMode, room.extraTurnOnSix, room.threeSixPenalty, it)
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // Immutable Audit Log
                item {
                    Spacer(Modifier.height(8.dp))
                    Text("Admin Audit Log (Immutable)", style = MaterialTheme.typography.titleLarge, color = CrownGoldLight)
                }
                when (logsState) {
                    is UiState.Loading -> item { CircularProgressIndicator(color = CrownGold) }
                    is UiState.Error -> item { Text(logsState.message, color = MaterialTheme.colorScheme.error) }
                    is UiState.Success -> {
                        if (logsState.data.isEmpty()) {
                            item {
                                Text("No admin actions recorded yet.", color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        } else {
                            items(logsState.data, key = { it.id.ifBlank { "${it.roomCode}_${it.createdAt}" } }) { log ->
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = RoyalIndigoSurface,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(modifier = Modifier.padding(12.dp)) {
                                        Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                                            Text(log.actionType, style = MaterialTheme.typography.labelLarge, color = CustomModeBadge)
                                            Text(log.roomCode, style = MaterialTheme.typography.labelSmall, color = CrownGoldLight)
                                        }
                                        Text(log.details, style = MaterialTheme.typography.bodyMedium, color = Color.White)
                                        Text("By ${log.adminEmail}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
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
