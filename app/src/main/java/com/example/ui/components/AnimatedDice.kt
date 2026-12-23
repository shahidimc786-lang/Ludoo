package com.example.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.ui.theme.CrownGold
import com.example.ui.theme.LudoRed
import kotlinx.coroutines.delay

@Composable
fun AnimatedDice(
    value: Int,
    rollTrigger: Int,
    isRolling: Boolean,
    accentColor: Color,
    enabled: Boolean,
    onRoll: () -> Unit,
    modifier: Modifier = Modifier,
    size: Dp = 74.dp
) {
    val rotation = remember { Animatable(0f) }
    val scale = remember { Animatable(1f) }
    var displayFace by remember { mutableIntStateOf(if (value in 1..6) value else 6) }

    LaunchedEffect(rollTrigger, isRolling) {
        if (isRolling) {
            for (step in 0 until 7) {
                displayFace = ((step * 5 + rollTrigger) % 6) + 1
                rotation.animateTo(
                    targetValue = if (step % 2 == 0) 24f else -24f,
                    animationSpec = tween(50)
                )
                scale.animateTo(1.14f, tween(35))
                scale.animateTo(0.96f, tween(35))
                delay(18)
            }
            displayFace = if (value in 1..6) value else 1
            rotation.animateTo(0f, tween(120, easing = FastOutSlowInEasing))
            scale.animateTo(1f, tween(120))
        } else {
            displayFace = if (value in 1..6) value else displayFace
            rotation.snapTo(0f)
            scale.snapTo(1f)
        }
    }

    val pulseTransition = rememberInfiniteTransition(label = "dice_invite")
    val glowPulse by pulseTransition.animateFloat(
        initialValue = 0.4f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(700), RepeatMode.Reverse),
        label = "glow"
    )

    val borderColor = if (enabled) CrownGold.copy(alpha = glowPulse) else accentColor.copy(alpha = 0.45f)

    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .size(size)
            .scale(scale.value)
            .rotate(rotation.value)
            .shadow(if (enabled) 12.dp else 4.dp, RoundedCornerShape(18.dp))
            .clip(RoundedCornerShape(18.dp))
            .background(
                Brush.linearGradient(
                    colors = listOf(Color(0xFFFFFDF7), Color(0xFFEDE4D0))
                )
            )
            .border(
                width = if (enabled) 3.dp else 2.dp,
                color = borderColor,
                shape = RoundedCornerShape(18.dp)
            )
            .clickable(
                enabled = enabled && !isRolling,
                interactionSource = remember { MutableInteractionSource() },
                indication = ripple(bounded = true, color = accentColor),
                onClick = onRoll
            )
            .testTag("dice_button")
            .padding(10.dp)
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = this.size.width
            val h = this.size.height
            val left = w * 0.2f
            val right = w * 0.8f
            val top = h * 0.2f
            val bottom = h * 0.8f
            val cx = w * 0.5f
            val cy = h * 0.5f
            val pipR = (w * 0.11f).coerceAtLeast(4f)
            val pipColor = if (displayFace == 1) LudoRed else Color(0xFF1F1638)

            val coords = when (displayFace) {
                1 -> listOf(Offset(cx, cy))
                2 -> listOf(Offset(left, top), Offset(right, bottom))
                3 -> listOf(Offset(left, top), Offset(cx, cy), Offset(right, bottom))
                4 -> listOf(Offset(left, top), Offset(right, top), Offset(left, bottom), Offset(right, bottom))
                5 -> listOf(Offset(left, top), Offset(right, top), Offset(cx, cy), Offset(left, bottom), Offset(right, bottom))
                else -> listOf(
                    Offset(left, top), Offset(right, top),
                    Offset(left, cy), Offset(right, cy),
                    Offset(left, bottom), Offset(right, bottom)
                )
            }

            coords.forEach { p ->
                drawCircle(
                    color = Color.Black.copy(alpha = 0.12f),
                    radius = pipR * 1.06f,
                    center = Offset(p.x, p.y + 1.5f)
                )
                drawCircle(color = pipColor, radius = pipR, center = p)
            }
        }
    }
}
