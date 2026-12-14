package com.example.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable

private val TwilightColorScheme = darkColorScheme(
    primary = LuminousAqua,
    onPrimary = DeepNavy,
    primaryContainer = RoyalCobalt,
    onPrimaryContainer = SoftWhite,
    secondary = WarmGold,
    onSecondary = DeepNavy,
    secondaryContainer = PanelNavyLight,
    onSecondaryContainer = WarmGold,
    tertiary = VioletBadge,
    onTertiary = SoftWhite,
    background = DeepNavy,
    onBackground = SoftWhite,
    surface = PanelNavy,
    onSurface = SoftWhite,
    surfaceVariant = MidnightIndigo,
    onSurfaceVariant = MutedSkyText,
    error = CoralDanger,
    onError = SoftWhite,
    outline = PanelBorderGlow
)

@Composable
fun BubblePopTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = TwilightColorScheme,
        typography = Typography,
        content = content
    )
}

@Composable
fun MyApplicationTheme(content: @Composable () -> Unit) {
    BubblePopTheme(content = content)
}
