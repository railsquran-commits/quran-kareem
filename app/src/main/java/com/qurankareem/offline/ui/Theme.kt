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

val Navy = Color(0xFF0E1B2C)
val CardNavy = Color(0xFF15263A)
val CardNavy2 = Color(0xFF1C3148)
val Gold = Color(0xFFE6C77A)
val GoldDark = Color(0xFFC2A055)
val TextPrimary = Color(0xFFF2EEE3)
val TextSecondary = Color(0xFF93A1B3)
val ErrorRed = Color(0xFFFF9E9E)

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
    primary = Gold,
    onPrimary = Navy,
    primaryContainer = GoldDark,
    onPrimaryContainer = Navy,
    secondary = GoldDark,
    onSecondary = Navy,
    secondaryContainer = CardNavy2,
    onSecondaryContainer = TextPrimary,
    tertiary = Gold,
    onTertiary = Navy,
    background = Navy,
    onBackground = TextPrimary,
    surface = CardNavy,
    onSurface = TextPrimary,
    surfaceVariant = CardNavy2,
    onSurfaceVariant = TextSecondary,
    surfaceContainerLowest = Navy,
    surfaceContainerLow = CardNavy,
    surfaceContainer = CardNavy,
    surfaceContainerHigh = CardNavy2,
    surfaceContainerHighest = CardNavy2,
    outline = GoldDark,
    outlineVariant = CardNavy2,
    error = ErrorRed,
    onError = Navy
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
