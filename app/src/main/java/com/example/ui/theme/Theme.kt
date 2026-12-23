package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val RoyalDarkColorScheme = darkColorScheme(
    primary = CrownGold,
    onPrimary = RoyalIndigoDeep,
    primaryContainer = RoyalIndigoElevated,
    onPrimaryContainer = CrownGoldLight,
    secondary = LudoBlue,
    onSecondary = Color.White,
    secondaryContainer = Color(0xFF18366B),
    onSecondaryContainer = LudoBlueSoft,
    tertiary = EmeraldOnline,
    onTertiary = RoyalIndigoDeep,
    background = RoyalIndigoDeep,
    onBackground = IvoryText,
    surface = RoyalIndigo,
    onSurface = IvoryText,
    surfaceVariant = RoyalIndigoSurface,
    onSurfaceVariant = MutedLavender,
    outline = RoyalOutline,
    error = CoralDanger,
    onError = Color.White
)

private val LudoShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun LudoCrownTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = RoyalDarkColorScheme,
        typography = LudoTypography,
        shapes = LudoShapes,
        content = content
    )
}
