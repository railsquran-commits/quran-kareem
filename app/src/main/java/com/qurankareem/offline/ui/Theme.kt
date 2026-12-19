package com.qurankareem.offline.ui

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
import com.qurankareem.offline.R

// Night emerald × turquoise palette
val Bg = Color(0xFF081B1A)
val CardBg = Color(0xFF0F2624)
val ElevatedBg = Color(0xFF153230)
val SelectedBg = Color(0xFF1C3E3B)
val Accent = Color(0xFF6FD3BE)
val AccentDark = Color(0xFF4FA896)
val DividerColor = Color(0x296FD3BE) // #6FD3BE at 16%
val BorderColor = Color(0x6B6FD3BE) // #6FD3BE at 42%
val AvatarBg = Color(0xFF143634)
val TextPrimary = Color(0xFFECF3F0)
val TextSecondary = Color(0xFF8FA9A4)
val ErrorRed = Color(0xFFFF9E9E)

// Legacy names kept so screens keep working with the new palette
val Navy = Bg
val CardNavy = CardBg
val CardNavy2 = ElevatedBg
val Gold = Accent
val GoldDark = AccentDark

val CairoFamily = FontFamily(
    Font(R.font.cairo, FontWeight.Normal),
    Font(R.font.cairo, FontWeight.Medium),
    Font(R.font.cairo, FontWeight.SemiBold),
    Font(R.font.cairo, FontWeight.Bold)
)

val AmiriFamily = FontFamily(
    Font(R.font.amiri_regular, FontWeight.Normal),
    Font(R.font.amiri_bold, FontWeight.Bold)
)

private val AppTypography = Typography(
    bodyLarge = TextStyle(fontFamily = CairoFamily, fontWeight = FontWeight.Normal, fontSize = 15.sp, lineHeight = 23.sp),
    bodyMedium = TextStyle(fontFamily = CairoFamily, fontWeight = FontWeight.Normal, fontSize = 13.sp, lineHeight = 21.sp),
    bodySmall = TextStyle(fontFamily = CairoFamily, fontWeight = FontWeight.Normal, fontSize = 12.sp, lineHeight = 18.sp),
    titleLarge = TextStyle(fontFamily = AmiriFamily, fontWeight = FontWeight.Bold, fontSize = 25.sp, lineHeight = 34.sp),
    titleMedium = TextStyle(fontFamily = CairoFamily, fontWeight = FontWeight.Bold, fontSize = 17.sp, lineHeight = 25.sp),
    titleSmall = TextStyle(fontFamily = CairoFamily, fontWeight = FontWeight.SemiBold, fontSize = 14.sp, lineHeight = 21.sp),
    labelLarge = TextStyle(fontFamily = CairoFamily, fontWeight = FontWeight.SemiBold, fontSize = 14.sp),
    labelMedium = TextStyle(fontFamily = CairoFamily, fontWeight = FontWeight.Medium, fontSize = 12.sp, lineHeight = 18.sp),
    labelSmall = TextStyle(fontFamily = CairoFamily, fontWeight = FontWeight.Medium, fontSize = 11.sp, lineHeight = 16.sp)
)

private val AppColors = darkColorScheme(
    primary = Accent,
    onPrimary = Bg,
    primaryContainer = AccentDark,
    onPrimaryContainer = Bg,
    secondary = AccentDark,
    onSecondary = Bg,
    secondaryContainer = SelectedBg,
    onSecondaryContainer = TextPrimary,
    tertiary = Accent,
    onTertiary = Bg,
    background = Bg,
    onBackground = TextPrimary,
    surface = CardBg,
    onSurface = TextPrimary,
    surfaceVariant = ElevatedBg,
    onSurfaceVariant = TextSecondary,
    surfaceContainerLowest = Bg,
    surfaceContainerLow = CardBg,
    surfaceContainer = CardBg,
    surfaceContainerHigh = ElevatedBg,
    surfaceContainerHighest = SelectedBg,
    outline = AccentDark,
    outlineVariant = BorderColor,
    error = ErrorRed,
    onError = Bg
)

@Composable
fun QuranTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = AppColors,
        typography = AppTypography,
        shapes = Shapes(
            small = RoundedCornerShape(10.dp),
            medium = RoundedCornerShape(16.dp),
            large = RoundedCornerShape(24.dp)
        ),
        content = content
    )
}
