package com.example.admin.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.admin.R

val AdminBg = Color(0xFF09060D)
val AdminPanel = Color(0xFF130B1A)
val AdminPanelBorder = Color(0x55FFC928)
val AdminGold = Color(0xFFFFC928)
val AdminCrimson = Color(0xFFFF164E)
val AdminGreen = Color(0xFF00EF89)
val AdminCyan = Color(0xFF3AA6FF)
val AdminMuted = Color(0xFFB39DB5)

val AdminRajdhani = FontFamily(
    Font(R.font.rajdhani, FontWeight.Medium),
    Font(R.font.rajdhani, FontWeight.Bold)
)
val AdminMono = FontFamily(
    Font(R.font.jetbrains_mono, FontWeight.Normal),
    Font(R.font.jetbrains_mono, FontWeight.Bold)
)
val AdminInter = FontFamily(
    Font(R.font.inter, FontWeight.Normal),
    Font(R.font.inter, FontWeight.SemiBold)
)

private val AdminColors = darkColorScheme(
    primary = AdminGold,
    onPrimary = Color(0xFF1A1200),
    secondary = AdminCrimson,
    onSecondary = Color.White,
    tertiary = AdminCyan,
    background = AdminBg,
    onBackground = Color(0xFFF8F2FF),
    surface = AdminPanel,
    onSurface = Color(0xFFF8F2FF),
    outline = AdminPanelBorder,
    error = AdminCrimson
)

private val AdminTypography = Typography(
    headlineMedium = TextStyle(
        fontFamily = AdminRajdhani,
        fontWeight = FontWeight.Bold,
        fontSize = 26.sp,
        letterSpacing = 1.6.sp
    ),
    titleMedium = TextStyle(
        fontFamily = AdminRajdhani,
        fontWeight = FontWeight.Bold,
        fontSize = 18.sp,
        letterSpacing = 1.sp
    ),
    bodyMedium = TextStyle(
        fontFamily = AdminInter,
        fontSize = 13.sp
    ),
    labelLarge = TextStyle(
        fontFamily = AdminMono,
        fontWeight = FontWeight.Bold,
        fontSize = 11.sp
    ),
    labelSmall = TextStyle(
        fontFamily = AdminMono,
        fontWeight = FontWeight.Bold,
        fontSize = 9.sp,
        letterSpacing = 1.2.sp
    )
)

private val AdminShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp)
)

@Composable
fun BmwAdminTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = AdminColors,
        typography = AdminTypography,
        shapes = AdminShapes,
        content = content
    )
}
