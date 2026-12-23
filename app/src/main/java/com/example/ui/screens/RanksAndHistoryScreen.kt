package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.LeaderboardEntry
import com.example.data.MatchHistoryEntry
import com.example.data.UiState
import com.example.ui.components.RoyalAvatarBadge
import com.example.ui.theme.CoralDanger
import com.example.ui.theme.CrownGold
import com.example.ui.theme.CrownGoldLight
import com.example.ui.theme.CustomModeBadge
import com.example.ui.theme.EmeraldOnline
import com.example.ui.theme.RoyalIndigo
import com.example.ui.theme.RoyalIndigoElevated
import com.example.ui.theme.RoyalIndigoSurface
import com.example.ui.theme.RoyalOutline

@Composable
fun RanksAndHistoryScreen(
    currentUserId: String,
    leaderboardState: UiState<List<LeaderboardEntry>>,
    historyState: UiState<List<MatchHistoryEntry>>
) {
    var selectedTab by remember { mutableIntStateOf(0) }

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier.fillMaxSize()
    ) {
        Column(modifier = Modifier.widthIn(max = 600.dp).fillMaxSize()) {
            PrimaryTabRow(
                selectedTabIndex = selectedTab,
                containerColor = RoyalIndigo,
                contentColor = CrownGold
            ) {
                Tab(
                    selected = selectedTab == 0,
                    onClick = { selectedTab = 0 },
                    text = { Text("Leaderboard") },
                    icon = { Icon(Icons.Rounded.EmojiEvents, contentDescription = null) }
                )
                Tab(
                    selected = selectedTab == 1,
                    onClick = { selectedTab = 1 },
                    text = { Text("Match History") },
                    icon = { Icon(Icons.Rounded.History, contentDescription = null) }
                )
            }

            if (selectedTab == 0) {
                when (leaderboardState) {
                    is UiState.Loading -> CenteredLoader()
                    is UiState.Error -> CenteredError(leaderboardState.message)
                    is UiState.Success -> {
                        val entries = leaderboardState.data
                        if (entries.isEmpty()) {
                            EmptyStateBanner("No rankings yet. Finish a match to climb the Ludo Crown leaderboard!")
                        } else {
                            LazyColumn(
                                contentPadding = PaddingValues(16.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp),
                                modifier = Modifier.fillMaxSize()
                            ) {
                                itemsIndexed(entries, key = { _, e -> e.userId }) { idx, entry ->
                                    val isMe = entry.userId == currentUserId
                                    val rankColor = when (idx) {
                                        0 -> CrownGold
                                        1 -> Color(0xFFD1D5DB)
                                        2 -> Color(0xFFCD7F32)
                                        else -> MaterialTheme.colorScheme.onSurfaceVariant
                                    }
                                    Surface(
                                        shape = RoundedCornerShape(16.dp),
                                        color = if (isMe) RoyalIndigoElevated else RoyalIndigoSurface,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .border(
                                                if (isMe || idx == 0) 1.5.dp else 1.dp,
                                                if (isMe) CrownGold else RoyalOutline.copy(alpha = 0.5f),
                                                RoundedCornerShape(16.dp)
                                            )
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            modifier = Modifier.padding(12.dp)
                                        ) {
                                            Text(
                                                text = "#${idx + 1}",
                                                style = MaterialTheme.typography.titleLarge,
                                                color = rankColor,
                                                modifier = Modifier.width(38.dp)
                                            )
                                            RoyalAvatarBadge(entry.avatarIndex.toInt(), size = 40.dp)
                                            Spacer(Modifier.width(12.dp))
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    text = if (isMe) "${entry.displayName} (You)" else entry.displayName,
                                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                                    color = Color.White
                                                )
                                                Text(
                                                    text = "${entry.wins} wins • ${entry.matchesPlayed} played • ${entry.coins} coins",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }
                                            Text(
                                                text = "${entry.rating} pts",
                                                style = MaterialTheme.typography.labelLarge,
                                                color = CrownGoldLight
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            } else {
                when (historyState) {
                    is UiState.Loading -> CenteredLoader()
                    is UiState.Error -> CenteredError(historyState.message)
                    is UiState.Success -> {
                        val matches = historyState.data
                        if (matches.isEmpty()) {
                            EmptyStateBanner("No completed matches recorded yet. Play a game to build your history!")
                        } else {
                            LazyColumn(
                                contentPadding = PaddingValues(16.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp),
                                modifier = Modifier.fillMaxSize()
                            ) {
                                items(matches, key = { it.id.ifBlank { "${it.createdAt}_${it.mode}" } }) { m ->
                                    val won = m.result == "WIN" || m.result == "TEAM_WIN"
                                    Surface(
                                        shape = RoundedCornerShape(16.dp),
                                        color = RoyalIndigoSurface,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .border(
                                                1.dp,
                                                if (won) EmeraldOnline.copy(alpha = 0.55f) else RoyalOutline.copy(alpha = 0.5f),
                                                RoundedCornerShape(16.dp)
                                            )
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            modifier = Modifier.padding(14.dp)
                                        ) {
                                            Box(
                                                contentAlignment = Alignment.Center,
                                                modifier = Modifier
                                                    .clip(RoundedCornerShape(10.dp))
                                                    .background((if (won) EmeraldOnline else CoralDanger).copy(alpha = 0.18f))
                                                    .padding(horizontal = 10.dp, vertical = 8.dp)
                                            ) {
                                                Text(
                                                    text = if (won) "WIN" else "LOSS",
                                                    style = MaterialTheme.typography.labelLarge,
                                                    color = if (won) EmeraldOnline else CoralDanger
                                                )
                                            }
                                            Spacer(Modifier.width(12.dp))
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    text = m.mode.replace('_', ' '),
                                                    style = MaterialTheme.typography.titleMedium,
                                                    color = Color.White
                                                )
                                                Text(
                                                    text = "Rank #${m.rank} • ${m.captures} captures • ${m.sixesRolled} sixes",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                                if (m.customModeUsed) {
                                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                                        Icon(Icons.Rounded.WarningAmber, contentDescription = null, tint = CustomModeBadge, modifier = Modifier.size(13.dp))
                                                        Spacer(Modifier.width(4.dp))
                                                        Text("Custom Mode Match", style = MaterialTheme.typography.labelSmall, color = CustomModeBadge)
                                                    }
                                                }
                                            }
                                            Text(
                                                text = if (m.coinsDelta >= 0) "+${m.coinsDelta}" else "${m.coinsDelta}",
                                                style = MaterialTheme.typography.titleMedium,
                                                color = if (m.coinsDelta >= 0) CrownGoldLight else CoralDanger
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
}

@Composable
private fun CenteredLoader() {
    Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
        CircularProgressIndicator(color = CrownGold)
    }
}

@Composable
private fun CenteredError(msg: String) {
    Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize().padding(24.dp)) {
        Text(msg, color = MaterialTheme.colorScheme.error)
    }
}

@Composable
private fun EmptyStateBanner(msg: String) {
    Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize().padding(32.dp)) {
        Surface(shape = RoundedCornerShape(20.dp), color = RoyalIndigoSurface) {
            Text(
                text = msg,
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(24.dp)
            )
        }
    }
}
