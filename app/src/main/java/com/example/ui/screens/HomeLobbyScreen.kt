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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CardGiftcard
import androidx.compose.material.icons.rounded.Casino
import androidx.compose.material.icons.rounded.Group
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.MeetingRoom
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.SmartToy
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.game.GameMode
import com.example.game.GameRules
import com.example.ui.components.CoinPill
import com.example.ui.components.RoyalAvatarBadge
import com.example.ui.theme.CrownGold
import com.example.ui.theme.CrownGoldLight
import com.example.ui.theme.EmeraldOnline
import com.example.ui.theme.LudoBlue
import com.example.ui.theme.LudoGreen
import com.example.ui.theme.LudoRed
import com.example.ui.theme.LudoYellow
import com.example.ui.theme.RoyalIndigoDeep
import com.example.ui.theme.RoyalIndigoElevated
import com.example.ui.theme.RoyalIndigoSurface
import com.example.ui.theme.RoyalOutline

@Composable
fun HomeLobbyScreen(
    displayName: String,
    avatarIndex: Int,
    coins: Long,
    isSignedIn: Boolean,
    rules: GameRules,
    onRulesChange: (GameRules) -> Unit,
    onStartOffline: (GameMode) -> Unit,
    onOpenOnlineTab: () -> Unit,
    onClaimDailyReward: () -> Unit,
    onOpenProfileTab: () -> Unit,
    onRequestSignIn: () -> Unit
) {
    var selectedPlayerCount by remember { mutableStateOf(4) } // 2, 3, or 4
    var showRulesPanel by remember { mutableStateOf(false) }

    Box(contentAlignment = Alignment.TopCenter, modifier = Modifier.fillMaxSize()) {
        LazyColumn(
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
            modifier = Modifier.widthIn(max = 600.dp).fillMaxSize()
        ) {
            // Header bar with profile + virtual coins
            item {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(16.dp))
                            .clickable(onClick = onOpenProfileTab)
                            .padding(end = 8.dp)
                    ) {
                        RoyalAvatarBadge(avatarIndex = avatarIndex, size = 46.dp)
                        Spacer(Modifier.width(10.dp))
                        Column {
                            Text(
                                text = displayName,
                                style = MaterialTheme.typography.titleLarge,
                                color = Color.White,
                                maxLines = 1
                            )
                            Text(
                                text = if (isSignedIn) "Online Account Synced" else "Offline Guest Mode",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (isSignedIn) EmeraldOnline else CrownGoldLight
                            )
                        }
                    }
                    CoinPill(coins = coins)
                }
            }

            // Hero Artwork Card
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(172.dp)
                        .clip(RoundedCornerShape(24.dp))
                        .border(1.5.dp, CrownGold.copy(alpha = 0.65f), RoundedCornerShape(24.dp))
                        .clickable { onStartOffline(GameMode.AI_4P) }
                        .testTag("home_hero_quick_play")
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.img_home_hero),
                        contentDescription = "Quick play Ludo Crown",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.horizontalGradient(
                                    colors = listOf(RoyalIndigoDeep.copy(alpha = 0.92f), Color.Transparent)
                                )
                            )
                    )
                    Column(
                        verticalArrangement = Arrangement.Center,
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(18.dp)
                    ) {
                        Text("ROYAL CLASSIC", style = MaterialTheme.typography.labelSmall, color = CrownGold)
                        Spacer(Modifier.height(4.dp))
                        Text("Ludo Crown", style = MaterialTheme.typography.displaySmall, color = Color.White)
                        Spacer(Modifier.height(10.dp))
                        Button(
                            onClick = { onStartOffline(GameMode.AI_4P) },
                            colors = ButtonDefaults.buttonColors(containerColor = CrownGold, contentColor = RoyalIndigoDeep),
                            shape = RoundedCornerShape(12.dp),
                            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                            modifier = Modifier.testTag("quick_play_ai_button")
                        ) {
                            Icon(Icons.Rounded.Casino, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Quick Play", style = MaterialTheme.typography.labelLarge)
                        }
                    }
                }
            }

            // Offline Player Count Selector + Rules Toggle
            item {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Game Modes", style = MaterialTheme.typography.titleLarge, color = CrownGoldLight)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                        listOf(2 to "1v1", 3 to "3P", 4 to "4P").forEach { (count, label) ->
                            FilterChip(
                                selected = selectedPlayerCount == count,
                                onClick = { selectedPlayerCount = count },
                                label = { Text(label, style = MaterialTheme.typography.labelMedium) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = CrownGold,
                                    selectedLabelColor = RoyalIndigoDeep
                                ),
                                modifier = Modifier.testTag("player_count_chip_$count")
                            )
                        }
                    }
                }
            }

            // 2x2 Mode Grid (Play vs AI, Pass & Play, 2v2 Teams, Online Arena)
            item {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
                        ModeCard(
                            title = "vs Computer AI",
                            subtitle = "$selectedPlayerCount Players • Smart Bots",
                            icon = Icons.Rounded.SmartToy,
                            accent = LudoRed,
                            tag = "mode_ai_card",
                            onClick = {
                                val mode = when (selectedPlayerCount) {
                                    2 -> GameMode.AI_1V1
                                    3 -> GameMode.AI_3P
                                    else -> GameMode.AI_4P
                                }
                                onStartOffline(mode)
                            },
                            modifier = Modifier.weight(1f)
                        )
                        ModeCard(
                            title = "Pass & Play",
                            subtitle = "$selectedPlayerCount Players • Offline",
                            icon = Icons.Rounded.Group,
                            accent = LudoGreen,
                            tag = "mode_pvp_card",
                            onClick = {
                                val mode = when (selectedPlayerCount) {
                                    2 -> GameMode.OFFLINE_1V1
                                    3 -> GameMode.OFFLINE_3P
                                    else -> GameMode.OFFLINE_4P
                                }
                                onStartOffline(mode)
                            },
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
                        ModeCard(
                            title = "2 vs 2 Teams",
                            subtitle = "Gold (R+Y) vs Jade (G+B)",
                            icon = Icons.Rounded.Groups,
                            accent = LudoYellow,
                            tag = "mode_2v2_card",
                            onClick = { onStartOffline(GameMode.AI_2V2) },
                            modifier = Modifier.weight(1f)
                        )
                        ModeCard(
                            title = "Online Arena",
                            subtitle = if (isSignedIn) "Live Rooms & 1v1" else "Sign in required",
                            icon = Icons.Rounded.Public,
                            accent = LudoBlue,
                            tag = "mode_online_card",
                            onClick = { if (isSignedIn) onOpenOnlineTab() else onRequestSignIn() },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }

            // Secondary row: 2v2 Pass & Play + Private Room + Daily Reward
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    SmallActionTile(
                        title = "Local 2v2",
                        icon = Icons.Rounded.AutoAwesome,
                        accent = EmeraldOnline,
                        onClick = { onStartOffline(GameMode.OFFLINE_2V2) },
                        modifier = Modifier.weight(1f)
                    )
                    SmallActionTile(
                        title = "Private Room",
                        icon = Icons.Rounded.MeetingRoom,
                        accent = CrownGold,
                        onClick = { if (isSignedIn) onOpenOnlineTab() else onRequestSignIn() },
                        modifier = Modifier.weight(1f)
                    )
                    SmallActionTile(
                        title = if (isSignedIn) "Daily Bonus" else "Sign In",
                        icon = Icons.Rounded.CardGiftcard,
                        accent = LudoRed,
                        onClick = { if (isSignedIn) onClaimDailyReward() else onRequestSignIn() },
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            // Match Rules Accordion Card
            item {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = RoyalIndigoSurface,
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, RoyalOutline.copy(alpha = 0.6f), RoundedCornerShape(20.dp))
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { showRulesPanel = !showRulesPanel }
                                .padding(vertical = 4.dp)
                        ) {
                            Icon(Icons.Rounded.Tune, contentDescription = null, tint = CrownGold)
                            Spacer(Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text("House Rules", style = MaterialTheme.typography.titleMedium, color = Color.White)
                                Text(
                                    "Customize fast unlock, 3-six penalty & safe stars",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Text(if (showRulesPanel) "Hide" else "Edit", style = MaterialTheme.typography.labelLarge, color = CrownGold)
                        }
                        if (showRulesPanel) {
                            Spacer(Modifier.height(10.dp))
                            RuleSwitchRow("Fast Unlock (1 or 6)", rules.fastMode) { onRulesChange(rules.copy(fastMode = it)) }
                            RuleSwitchRow("Extra Turn on 6", rules.extraTurnOnSix) { onRulesChange(rules.copy(extraTurnOnSix = it)) }
                            RuleSwitchRow("Three 6s Forfeit Turn", rules.threeSixPenalty) { onRulesChange(rules.copy(threeSixPenalty = it)) }
                            RuleSwitchRow("Safe Star Squares", rules.safeStarsEnabled) { onRulesChange(rules.copy(safeStarsEnabled = it)) }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ModeCard(
    title: String,
    subtitle: String,
    icon: ImageVector,
    accent: Color,
    tag: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(22.dp),
        color = RoyalIndigoSurface,
        modifier = modifier
            .height(132.dp)
            .border(1.5.dp, accent.copy(alpha = 0.55f), RoundedCornerShape(22.dp))
            .clip(RoundedCornerShape(22.dp))
            .clickable(onClick = onClick)
            .testTag(tag)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.linearGradient(
                        colors = listOf(accent.copy(alpha = 0.22f), Color.Transparent)
                    )
                )
                .padding(14.dp)
        ) {
            Column(
                verticalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxSize()
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(42.dp)
                        .clip(RoundedCornerShape(13.dp))
                        .background(accent.copy(alpha = 0.24f))
                ) {
                    Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(24.dp))
                }
                Column {
                    Text(title, style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), color = Color.White)
                    Text(subtitle, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
    }
}

@Composable
private fun SmallActionTile(
    title: String,
    icon: ImageVector,
    accent: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .background(RoyalIndigoElevated)
            .border(1.dp, accent.copy(alpha = 0.45f), RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 12.dp, horizontal = 6.dp)
    ) {
        Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(22.dp))
        Spacer(Modifier.height(4.dp))
        Text(title, style = MaterialTheme.typography.labelMedium, color = Color.White, maxLines = 1)
    }
}

@Composable
fun RuleSwitchRow(label: String, checked: Boolean, onCheckedChange: (Boolean) -> Unit) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)
    ) {
        Text(label, style = MaterialTheme.typography.bodyLarge, color = Color.White, modifier = Modifier.weight(1f))
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(checkedTrackColor = CrownGold, checkedThumbColor = RoyalIndigoDeep)
        )
    }
}
