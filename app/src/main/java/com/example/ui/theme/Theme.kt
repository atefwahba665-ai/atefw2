package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp

private val AtefDarkColorScheme = darkColorScheme(
    primary = SkyPrimary,
    onPrimary = Color.White,
    primaryContainer = SkyPrimaryDark,
    onPrimaryContainer = TextLight,
    secondary = EmeraldOk,
    onSecondary = Color.White,
    secondaryContainer = SoftSlate,
    onSecondaryContainer = TextLight,
    tertiary = IndigoAccent,
    onTertiary = Color.White,
    tertiaryContainer = ElevatedHeader,
    onTertiaryContainer = TextSubtle,
    background = MidnightBg,
    onBackground = TextLight,
    surface = DeepCard,
    onSurface = TextLight,
    surfaceVariant = SoftSlate,
    onSurfaceVariant = TextMuted,
    outline = BorderLine,
    outlineVariant = BorderLine.copy(alpha = 0.55f),
    error = CoralBad,
    onError = Color.White,
    surfaceContainerLowest = InputBg,
    surfaceContainerLow = DeepCardAlt,
    surfaceContainer = DeepCard,
    surfaceContainerHigh = ElevatedHeader,
    surfaceContainerHighest = SoftSlate
)

val AppShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(20.dp),
    extraLarge = RoundedCornerShape(24.dp)
)

@Composable
fun AtefWahbaTheme(
    content: @Composable () -> Unit
) {
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        MaterialTheme(
            colorScheme = AtefDarkColorScheme,
            typography = AppTypography,
            shapes = AppShapes,
            content = content
        )
    }
}
