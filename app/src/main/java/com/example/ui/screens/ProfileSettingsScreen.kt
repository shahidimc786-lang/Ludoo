package com.example.ui.screens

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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.Vibration
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.ui.components.AvatarIcons
import com.example.ui.components.RoyalAvatarBadge
import com.example.ui.theme.CoralDanger
import com.example.ui.theme.CrownGold
import com.example.ui.theme.CrownGoldLight
import com.example.ui.theme.CustomModeBadge
import com.example.ui.theme.RoyalIndigoDeep
import com.example.ui.theme.RoyalIndigoElevated
import com.example.ui.theme.RoyalIndigoSurface
import com.example.ui.theme.RoyalOutline

@Composable
fun ProfileSettingsScreen(
    displayName: String,
    avatarIndex: Int,
    coins: Long,
    wins: Long,
    matchesPlayed: Long,
    captures: Long,
    soundEnabled: Boolean,
    musicEnabled: Boolean,
    hapticsEnabled: Boolean,
    isAdmin: Boolean,
    isSignedIn: Boolean,
    onSaveProfile: (String, Int) -> Unit,
    onToggleSound: (Boolean) -> Unit,
    onToggleMusic: (Boolean) -> Unit,
    onToggleHaptics: (Boolean) -> Unit,
    onOpenAdminConsole: () -> Unit,
    onSignOut: () -> Unit
) {
    var nameInput by remember(displayName) { mutableStateOf(displayName) }
    var pickedAvatar by remember(avatarIndex) { mutableIntStateOf(avatarIndex) }

    Box(contentAlignment = Alignment.TopCenter, modifier = Modifier.fillMaxSize()) {
        LazyColumn(
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
            modifier = Modifier.widthIn(max = 600.dp).fillMaxSize()
        ) {
            item {
                Text("Profile & Settings", style = MaterialTheme.typography.headlineMedium, color = CrownGoldLight)
            }

            // Player Identity Card
            item {
                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = RoyalIndigoSurface,
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.5.dp, CrownGold.copy(alpha = 0.55f), RoundedCornerShape(22.dp))
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            RoyalAvatarBadge(pickedAvatar, size = 64.dp)
                            Spacer(Modifier.width(14.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(displayName, style = MaterialTheme.typography.titleLarge, color = Color.White)
                                Text(
                                    text = "$coins Virtual Points (Non-Cash)",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = CrownGold
                                )
                            }
                        }
                        Spacer(Modifier.height(14.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                            StatTile("Wins", "$wins", Modifier.weight(1f))
                            StatTile("Matches", "$matchesPlayed", Modifier.weight(1f))
                            StatTile("Captures", "$captures", Modifier.weight(1f))
                        }
                        Spacer(Modifier.height(14.dp))
                        OutlinedTextField(
                            value = nameInput,
                            onValueChange = { nameInput = it.take(30) },
                            label = { Text("Display Name") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth().testTag("profile_name_input")
                        )
                        Spacer(Modifier.height(12.dp))
                        Text("Choose Crest Avatar", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Spacer(Modifier.height(8.dp))
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            itemsIndexed(AvatarIcons) { idx, _ ->
                                Box(
                                    modifier = Modifier
                                        .clip(CircleShape)
                                        .border(
                                            if (pickedAvatar == idx) 3.dp else 0.dp,
                                            if (pickedAvatar == idx) CrownGold else Color.Transparent,
                                            CircleShape
                                        )
                                        .clickable { pickedAvatar = idx }
                                        .padding(2.dp)
                                ) {
                                    RoyalAvatarBadge(idx, size = 44.dp)
                                }
                            }
                        }
                        Spacer(Modifier.height(14.dp))
                        Button(
                            onClick = { onSaveProfile(nameInput, pickedAvatar) },
                            colors = ButtonDefaults.buttonColors(containerColor = CrownGold, contentColor = RoyalIndigoDeep),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth().height(48.dp).testTag("save_profile_button")
                        ) {
                            Icon(Icons.Rounded.Save, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text("Save Profile", style = MaterialTheme.typography.labelLarge)
                        }
                    }
                }
            }

            // Audio & Haptics Settings
            item {
                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = RoyalIndigoSurface,
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, RoyalOutline.copy(alpha = 0.6f), RoundedCornerShape(22.dp))
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text("Audio & Controls", style = MaterialTheme.typography.titleLarge, color = CrownGoldLight)
                        Spacer(Modifier.height(8.dp))
                        ToggleSettingRow(Icons.Rounded.VolumeUp, "Sound Effects", "Dice rattle, captures & chimes", soundEnabled, onToggleSound)
                        ToggleSettingRow(Icons.Rounded.MusicNote, "Ambient Music", "Soft royal board melody", musicEnabled, onToggleMusic)
                        ToggleSettingRow(Icons.Rounded.Vibration, "Haptic Feedback", "Tactile buzz on rolls & hits", hapticsEnabled, onToggleHaptics)
                    }
                }
            }

            // Remote Admin Console Entry (Verified Admin Only!)
            if (isAdmin) {
                item {
                    Surface(
                        shape = RoundedCornerShape(22.dp),
                        color = CustomModeBadge.copy(alpha = 0.14f),
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(1.5.dp, CustomModeBadge, RoundedCornerShape(22.dp))
                            .clickable(onClick = onOpenAdminConsole)
                            .testTag("open_admin_console_button")
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(16.dp)
                        ) {
                            Icon(Icons.Rounded.AdminPanelSettings, contentDescription = null, tint = CustomModeBadge, modifier = Modifier.size(32.dp))
                            Spacer(Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Remote Admin Console", style = MaterialTheme.typography.titleMedium, color = CustomModeBadge)
                                Text(
                                    "Monitor live matches, control private custom dice & inspect audit log",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = Color.White
                                )
                            }
                        }
                    }
                }
            }

            // Sign Out
            if (isSignedIn) {
                item {
                    OutlinedButton(
                        onClick = onSignOut,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth().height(48.dp).testTag("sign_out_button")
                    ) {
                        Icon(Icons.AutoMirrored.Rounded.Logout, contentDescription = null, tint = CoralDanger, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Sign Out", color = CoralDanger, style = MaterialTheme.typography.labelLarge)
                    }
                }
            }
        }
    }
}

@Composable
private fun StatTile(label: String, value: String, modifier: Modifier = Modifier) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .background(RoyalIndigoElevated)
            .padding(vertical = 10.dp)
    ) {
        Text(value, style = MaterialTheme.typography.titleLarge, color = CrownGoldLight)
        Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun ToggleSettingRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp)
    ) {
        Icon(icon, contentDescription = null, tint = CrownGold, modifier = Modifier.size(22.dp))
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleMedium, color = Color.White)
            Text(subtitle, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(checkedTrackColor = CrownGold, checkedThumbColor = RoyalIndigoDeep)
        )
    }
}
