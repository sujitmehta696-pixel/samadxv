package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val VipDarkColorScheme = darkColorScheme(
    primary = CrimsonPrimary,
    onPrimary = Color.White,
    primaryContainer = CrimsonStrong,
    onPrimaryContainer = Color.White,
    secondary = VipGold,
    onSecondary = Color(0xFF1A1100),
    tertiary = CyberCyan,
    onTertiary = Color(0xFF001424),
    background = ObsidianBg,
    onBackground = TextPrimary,
    surface = ObsidianPanel,
    onSurface = TextPrimary,
    surfaceVariant = ObsidianPanelAlt,
    onSurfaceVariant = TextSecondary,
    outline = CrimsonBorder,
    outlineVariant = CrimsonBorderSoft,
    error = ElectricRed,
    onError = Color.White
)

private val VipShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp)
)

@Composable
fun BmwVipTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = VipDarkColorScheme,
        typography = VipTypography,
        shapes = VipShapes,
        content = content
    )
}
