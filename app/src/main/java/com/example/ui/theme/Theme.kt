package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val MughalLightColorScheme = lightColorScheme(
    primary = BykeaGreen,
    onPrimary = CrispWhite,
    primaryContainer = SoftMintSurface,
    onPrimaryContainer = DeepEmerald,
    secondary = DeepEmerald,
    onSecondary = CrispWhite,
    secondaryContainer = SoftMintSurface,
    onSecondaryContainer = DarkCharcoal,
    tertiary = CoinsGold,
    onTertiary = DarkCharcoal,
    tertiaryContainer = CoinsGoldBg,
    onTertiaryContainer = DarkCharcoal,
    background = SoftLightGray,
    onBackground = DarkCharcoal,
    surface = CrispWhite,
    onSurface = DarkCharcoal,
    surfaceVariant = SoftLightGray,
    onSurfaceVariant = MutedGray,
    outline = CardBorderGray,
    outlineVariant = SoftMintBorder,
    error = StatusDanger,
    onError = CrispWhite,
    errorContainer = StatusDangerBg,
    onErrorContainer = StatusDanger
)

val MughalShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(20.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun MyApplicationTheme(
    content: @Composable () -> Unit
) {
    // Always preserve the crisp Bykea-inspired green & white identity
    MaterialTheme(
        colorScheme = MughalLightColorScheme,
        typography = Typography,
        shapes = MughalShapes,
        content = content
    )
}
