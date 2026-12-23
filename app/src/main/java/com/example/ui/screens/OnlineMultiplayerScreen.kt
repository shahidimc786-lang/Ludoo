package com.example.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AddCircle
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.MeetingRoom
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.GameRoom
import com.example.data.UiState
import com.example.game.GameMode
import com.example.ui.theme.CrownGold
import com.example.ui.theme.CrownGoldLight
import com.example.ui.theme.CustomModeBadge
import com.example.ui.theme.EmeraldOnline
import com.example.ui.theme.LudoBlue
import com.example.ui.theme.RoyalIndigoDeep
import com.example.ui.theme.RoyalIndigoElevated
import com.example.ui.theme.RoyalIndigoSurface
import com.example.ui.theme.RoyalOutline

@Composable
fun OnlineMultiplayerScreen(
    publicRoomsState: UiState<List<GameRoom>>,
    myRoomsState: UiState<List<GameRoom>>,
    isBusy: Boolean,
    onCreateRoom: (visibility: String, mode: GameMode) -> Unit,
    onJoinByCode: (String) -> Unit,
    onOpenExistingRoom: (String) -> Unit
) {
    var selectedMode by remember { mutableStateOf(GameMode.ONLINE_1V1) }
    var roomCodeInput by remember { mutableStateOf("") }

    Box(contentAlignment = Alignment.TopCenter, modifier = Modifier.fillMaxSize()) {
        LazyColumn(
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
            modifier = Modifier.widthIn(max = 600.dp).fillMaxSize()
        ) {
            // Banner
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(140.dp)
                        .clip(RoundedCornerShape(22.dp))
                        .border(1.5.dp, LudoBlue.copy(alpha = 0.7f), RoundedCornerShape(22.dp))
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.img_online_arena),
                        contentDescription = "Online multiplayer arena",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.verticalGradient(
                                    colors = listOf(Color.Transparent, RoyalIndigoDeep.copy(alpha = 0.90f))
                                )
                            )
                    )
                    Column(modifier = Modifier.align(Alignment.BottomStart).padding(16.dp)) {
                        Text("REAL-TIME MULTIPLAYER", style = MaterialTheme.typography.labelSmall, color = EmeraldOnline)
                        Text("Live Arena & Private Rooms", style = MaterialTheme.typography.headlineMedium, color = Color.White)
                    }
                }
            }

            // Create Room Card
            item {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = RoyalIndigoSurface,
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, RoyalOutline.copy(alpha = 0.65f), RoundedCornerShape(20.dp))
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text("Create Match", style = MaterialTheme.typography.titleLarge, color = CrownGoldLight)
                        Spacer(Modifier.height(10.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf(
                                GameMode.ONLINE_1V1 to "1 vs 1",
                                GameMode.ONLINE_4P to "4P Classic",
                                GameMode.ONLINE_2V2 to "2v2 Teams"
                            ).forEach { (mode, label) ->
                                FilterChip(
                                    selected = selectedMode == mode,
                                    onClick = { selectedMode = mode },
                                    label = { Text(label) },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = CrownGold,
                                        selectedLabelColor = RoyalIndigoDeep
                                    ),
                                    modifier = Modifier.testTag("online_mode_${mode.name.lowercase()}")
                                )
                            }
                        }
                        Spacer(Modifier.height(12.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                            Button(
                                onClick = { onCreateRoom("PUBLIC", selectedMode) },
                                enabled = !isBusy,
                                colors = ButtonDefaults.buttonColors(containerColor = CrownGold, contentColor = RoyalIndigoDeep),
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.weight(1f).height(48.dp).testTag("create_public_room_button")
                            ) {
                                Icon(Icons.Rounded.Public, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Public", style = MaterialTheme.typography.labelLarge)
                            }
                            OutlinedButton(
                                onClick = { onCreateRoom("PRIVATE", selectedMode) },
                                enabled = !isBusy,
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.weight(1f).height(48.dp).testTag("create_private_room_button")
                            ) {
                                Icon(Icons.Rounded.AddCircle, contentDescription = null, tint = CrownGoldLight, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Private Code", color = CrownGoldLight, style = MaterialTheme.typography.labelLarge)
                            }
                        }
                    }
                }
            }

            // Join Private Room by Code
            item {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = RoyalIndigoSurface,
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, RoyalOutline.copy(alpha = 0.65f), RoundedCornerShape(20.dp))
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text("Join with Room Code", style = MaterialTheme.typography.titleMedium, color = Color.White)
                        Spacer(Modifier.height(10.dp))
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            OutlinedTextField(
                                value = roomCodeInput,
                                onValueChange = { roomCodeInput = it.uppercase().take(8) },
                                label = { Text("6-Char Code") },
                                leadingIcon = { Icon(Icons.Rounded.Key, contentDescription = null, tint = CrownGold) },
                                singleLine = true,
                                modifier = Modifier.weight(1f).testTag("room_code_input")
                            )
                            Button(
                                onClick = { onJoinByCode(roomCodeInput) },
                                enabled = !isBusy && roomCodeInput.length >= 4,
                                colors = ButtonDefaults.buttonColors(containerColor = LudoBlue, contentColor = Color.White),
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.height(52.dp).testTag("join_room_code_button")
                            ) {
                                if (isBusy) CircularProgressIndicator(Modifier.size(18.dp), Color.White, strokeWidth = 2.dp)
                                else Text("Join")
                            }
                        }
                    }
                }
            }

            // My Active Rooms (Reconnect Support!)
            item {
                Text("My Active Rooms & Reconnect", style = MaterialTheme.typography.titleLarge, color = CrownGoldLight)
            }
            when (myRoomsState) {
                is UiState.Loading -> item { CircularProgressIndicator(color = CrownGold) }
                is UiState.Error -> item { Text(myRoomsState.message, color = MaterialTheme.colorScheme.error) }
                is UiState.Success -> {
                    val active = myRoomsState.data.filter { it.status != "FINISHED" }
                    if (active.isEmpty()) {
                        item {
                            EmptyRoomTip("No active online matches yet. Create a room or join a public lobby below!")
                        }
                    } else {
                        items(active, key = { "my_${it.roomCode}" }) { room ->
                            RoomListCard(
                                room = room,
                                actionLabel = if (room.status == "PLAYING") "Reconnect" else "Enter Lobby",
                                icon = Icons.Rounded.Refresh,
                                onClick = { onOpenExistingRoom(room.roomCode) }
                            )
                        }
                    }
                }
            }

            // Public Matchmaking Lobby
            item {
                Text("Public Matchmaking Lobbies", style = MaterialTheme.typography.titleLarge, color = CrownGoldLight)
            }
            when (publicRoomsState) {
                is UiState.Loading -> item { CircularProgressIndicator(color = CrownGold) }
                is UiState.Error -> item { Text(publicRoomsState.message, color = MaterialTheme.colorScheme.error) }
                is UiState.Success -> {
                    val open = publicRoomsState.data
                    if (open.isEmpty()) {
                        item {
                            EmptyRoomTip("No open public rooms right now. Tap Public above to start matchmaking!")
                        }
                    } else {
                        items(open, key = { "pub_${it.roomCode}" }) { room ->
                            RoomListCard(
                                room = room,
                                actionLabel = "Join Match",
                                icon = Icons.Rounded.MeetingRoom,
                                onClick = { onJoinByCode(room.roomCode) }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun RoomListCard(
    room: GameRoom,
    actionLabel: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    onClick: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = RoyalIndigoElevated,
        modifier = Modifier
            .fillMaxWidth()
            .border(
                1.dp,
                if (room.customDiceEnabled) CustomModeBadge else RoyalOutline.copy(alpha = 0.6f),
                RoundedCornerShape(18.dp)
            )
            .clickable(onClick = onClick)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(14.dp)
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(44.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(if (room.visibility == "PUBLIC") LudoBlue.copy(alpha = 0.25f) else CrownGold.copy(alpha = 0.2f))
            ) {
                Icon(
                    imageVector = if (room.mode == "TWO_VS_TWO") Icons.Rounded.Groups else icon,
                    contentDescription = null,
                    tint = if (room.visibility == "PUBLIC") LudoBlue else CrownGold
                )
            }
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = room.roomCode,
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = CrownGoldLight
                    )
                    Text(
                        text = "${room.visibility} • ${room.mode.replace('_', ' ')}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Text(
                    text = "${room.playerNames.joinToString(", ")} (${room.memberUids.size}/${room.maxPlayers})",
                    style = MaterialTheme.typography.bodyMedium,
                    color = Color.White,
                    maxLines = 1
                )
                if (room.customDiceEnabled) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.WarningAmber, contentDescription = null, tint = CustomModeBadge, modifier = Modifier.size(13.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Custom Dice Mode Active", style = MaterialTheme.typography.labelSmall, color = CustomModeBadge)
                    }
                }
            }
            Surface(
                color = if (room.status == "PLAYING") EmeraldOnline else CrownGold,
                shape = RoundedCornerShape(10.dp)
            ) {
                Text(
                    text = actionLabel,
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                    color = RoyalIndigoDeep,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                )
            }
        }
    }
}

@Composable
private fun EmptyRoomTip(text: String) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = RoyalIndigoSurface,
        modifier = Modifier.fillMaxWidth()
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(16.dp)
        )
    }
}
