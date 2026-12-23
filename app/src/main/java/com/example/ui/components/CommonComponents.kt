package com.example.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Casino
import androidx.compose.material.icons.rounded.Diamond
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.MonetizationOn
import androidx.compose.material.icons.rounded.MilitaryTech
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.SportsEsports
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ui.theme.CrownGold
import com.example.ui.theme.CrownGoldDark
import com.example.ui.theme.CrownGoldLight
import com.example.ui.theme.CustomModeBadge
import com.example.ui.theme.LudoBlue
import com.example.ui.theme.LudoGreen
import com.example.ui.theme.LudoRed
import com.example.ui.theme.LudoYellow
import com.example.ui.theme.RoyalIndigo
import com.example.ui.theme.RoyalIndigoDeep
import com.example.ui.theme.RoyalIndigoElevated
import com.example.ui.theme.RoyalOutline

val AvatarIcons: List<ImageVector> = listOf(
    Icons.Rounded.EmojiEvents,
    Icons.Rounded.Shield,
    Icons.Rounded.Diamond,
    Icons.Rounded.AutoAwesome,
    Icons.Rounded.MilitaryTech,
    Icons.Rounded.Star,
    Icons.Rounded.Casino,
    Icons.Rounded.SportsEsports
)

val AvatarColors: List<Color> = listOf(
    CrownGold,
    LudoRed,
    LudoBlue,
    LudoGreen,
    LudoYellow,
    Color(0xFFAB47BC),
    Color(0xFF26C6DA),
    Color(0xFFFF7043)
)

@Composable
fun RoyalAvatarBadge(
    avatarIndex: Int,
    size: Dp = 44.dp,
    modifier: Modifier = Modifier
) {
    val safeIdx = avatarIndex.mod(AvatarIcons.size)
    val accent = AvatarColors[safeIdx]
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .background(
                Brush.linearGradient(
                    colors = listOf(accent.copy(alpha = 0.95f), accent.copy(alpha = 0.55f))
                )
            )
            .border(2.dp, CrownGoldLight.copy(alpha = 0.85f), CircleShape)
    ) {
        Icon(
            imageVector = AvatarIcons[safeIdx],
            contentDescription = "Player avatar crest",
            tint = RoyalIndigoDeep,
            modifier = Modifier.size(size * 0.54f)
        )
    }
}

@Composable
fun CoinPill(
    coins: Long,
    modifier: Modifier = Modifier
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier
            .clip(RoundedCornerShape(50))
            .background(RoyalIndigoElevated)
            .border(1.5.dp, CrownGold.copy(alpha = 0.7f), RoundedCornerShape(50))
            .padding(horizontal = 12.dp, vertical = 6.dp)
    ) {
        Icon(
            imageVector = Icons.Rounded.MonetizationOn,
            contentDescription = "Virtual coins",
            tint = CrownGold,
            modifier = Modifier.size(18.dp)
        )
        Spacer(Modifier.width(6.dp))
        Text(
            text = coins.toString(),
            style = MaterialTheme.typography.labelLarge,
            color = CrownGoldLight
        )
    }
}

@Composable
fun CustomModeDisclosureBanner(
    modifier: Modifier = Modifier,
    detail: String = "Admin custom dice control is enabled for this private match."
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(CustomModeBadge.copy(alpha = 0.18f))
            .border(1.5.dp, CustomModeBadge, RoundedCornerShape(14.dp))
            .padding(horizontal = 12.dp, vertical = 8.dp)
    ) {
        Icon(
            imageVector = Icons.Rounded.WarningAmber,
            contentDescription = "Custom dice mode active",
            tint = CustomModeBadge,
            modifier = Modifier.size(20.dp)
        )
        Spacer(Modifier.width(8.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = "CUSTOM DICE MODE ACTIVE",
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.ExtraBold),
                color = CustomModeBadge
            )
            Text(
                text = detail,
                style = MaterialTheme.typography.bodyMedium.copy(fontSize = 11.sp),
                color = MaterialTheme.colorScheme.onSurface
            )
        }
    }
}

@Composable
fun VictoryOverlay(
    winnerTitle: String,
    subtitle: String,
    coinsEarned: Int,
    captures: Int,
    sixes: Int,
    onPlayAgain: () -> Unit,
    onExit: () -> Unit
) {
    val confettiTransition = rememberInfiniteTransition(label = "confetti")
    val fallProgress by confettiTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(3400, easing = LinearEasing)),
        label = "fall"
    )

    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .fillMaxSize()
            .background(RoyalIndigoDeep.copy(alpha = 0.88f))
            .padding(24.dp)
    ) {
        // Animated confetti shower
        Canvas(modifier = Modifier.fillMaxSize()) {
            val colors = listOf(CrownGold, LudoRed, LudoBlue, LudoGreen, LudoYellow, Color.White)
            for (i in 0 until 32) {
                val xFrac = ((i * 37) % 100) / 100f
                val speedOffset = ((i * 19) % 100) / 100f
                val yFrac = (fallProgress + speedOffset) % 1f
                drawCircle(
                    color = colors[i % colors.size].copy(alpha = 0.78f),
                    radius = if (i % 3 == 0) 9f else 6f,
                    center = Offset(size.width * xFrac, size.height * yFrac)
                )
            }
        }

        Surface(
            shape = RoundedCornerShape(28.dp),
            color = RoyalIndigo,
            tonalElevation = 12.dp,
            modifier = Modifier
                .fillMaxWidth()
                .border(2.dp, CrownGold.copy(alpha = 0.85f), RoundedCornerShape(28.dp))
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.padding(24.dp)
            ) {
                Image(
                    painter = painterResource(id = R.drawable.img_victory_crest),
                    contentDescription = "Royal victory crown",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .size(132.dp)
                        .clip(CircleShape)
                        .border(3.dp, CrownGold, CircleShape)
                )
                Spacer(Modifier.height(14.dp))
                Text(
                    text = winnerTitle,
                    style = MaterialTheme.typography.headlineMedium,
                    color = CrownGoldLight,
                    textAlign = TextAlign.Center
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )
                Spacer(Modifier.height(18.dp))
                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    StatMiniCard("Coins", "+$coinsEarned", Modifier.weight(1f))
                    StatMiniCard("Captures", "$captures", Modifier.weight(1f))
                    StatMiniCard("Sixes", "$sixes", Modifier.weight(1f))
                }
                Spacer(Modifier.height(22.dp))
                Button(
                    onClick = onPlayAgain,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = CrownGold,
                        contentColor = RoyalIndigoDeep
                    ),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("victory_play_again_button")
                ) {
                    Text("Play Again", style = MaterialTheme.typography.labelLarge)
                }
                Spacer(Modifier.height(10.dp))
                OutlinedButton(
                    onClick = onExit,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("victory_home_button")
                ) {
                    Text("Back to Lobby", style = MaterialTheme.typography.labelLarge)
                }
            }
        }
    }
}

@Composable
private fun StatMiniCard(label: String, value: String, modifier: Modifier = Modifier) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .background(RoyalIndigoElevated)
            .border(1.dp, RoyalOutline.copy(alpha = 0.6f), RoundedCornerShape(14.dp))
            .padding(vertical = 10.dp)
    ) {
        Text(value, style = MaterialTheme.typography.titleLarge, color = CrownGoldLight)
        Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
fun RoyalGradientBackdrop(modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(RoyalIndigoDeep, RoyalIndigo, Color(0xFF120C2B))
                )
            )
    ) {
        content()
    }
}

val GoldButtonBrush = Brush.horizontalGradient(listOf(CrownGoldDark, CrownGold, CrownGoldLight))
