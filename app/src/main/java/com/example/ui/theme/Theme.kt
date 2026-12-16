package com.example.ui.theme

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
import com.example.R

val CinzelFontFamily = FontFamily(
    Font(R.font.cinzel, FontWeight.SemiBold),
    Font(R.font.cinzel, FontWeight.Bold),
    Font(R.font.cinzel, FontWeight.ExtraBold),
)

val MerriweatherFontFamily = FontFamily(
    Font(R.font.merriweather, FontWeight.Normal),
    Font(R.font.merriweather, FontWeight.Bold),
)

object EisenColors {
    val DeepNight = Color(0xFF0B0E14)
    val SlatePanel = Color(0xFF141821)
    val CardSurface = Color(0xFF1A202C)
    val ElevatedSurface = Color(0xFF232B3A)
    val BrassGold = Color(0xFFD99B26)
    val WarmAmber = Color(0xFFF59E0B)
    val Ivory = Color(0xFFEDE7DC)
    val MutedParchment = Color(0xFFA8A29E)
    val NordmarkBlue = Color(0xFF38BDF8)
    val SchwarzwaldCrimson = Color(0xFFEF4444)
    val ForestEmerald = Color(0xFF22C55E)
    val ArcaneViolet = Color(0xFFA855F7)
    val BorderBrass = Color(0x55D99B26)
    val BorderSlate = Color(0xFF2D3748)
}

private val EisenDarkColorScheme = darkColorScheme(
    primary = EisenColors.BrassGold,
    onPrimary = Color(0xFF1A1205),
    primaryContainer = Color(0xFF423011),
    onPrimaryContainer = Color(0xFFFDE68A),
    secondary = EisenColors.NordmarkBlue,
    onSecondary = Color(0xFF071A26),
    secondaryContainer = Color(0xFF132D42),
    onSecondaryContainer = Color(0xFFBAE6FD),
    tertiary = EisenColors.ForestEmerald,
    onTertiary = Color(0xFF052010),
    background = EisenColors.DeepNight,
    onBackground = EisenColors.Ivory,
    surface = EisenColors.SlatePanel,
    onSurface = EisenColors.Ivory,
    surfaceVariant = EisenColors.CardSurface,
    onSurfaceVariant = EisenColors.MutedParchment,
    outline = EisenColors.BorderBrass,
    outlineVariant = EisenColors.BorderSlate,
    error = EisenColors.SchwarzwaldCrimson,
    onError = Color.White,
)

private val EisenTypography = Typography(
    displayLarge = TextStyle(
        fontFamily = CinzelFontFamily,
        fontWeight = FontWeight.ExtraBold,
        fontSize = 38.sp,
        letterSpacing = 2.5.sp,
    ),
    displaySmall = TextStyle(
        fontFamily = CinzelFontFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 24.sp,
        letterSpacing = 1.5.sp,
    ),
    headlineMedium = TextStyle(
        fontFamily = CinzelFontFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 20.sp,
        letterSpacing = 1.sp,
    ),
    titleLarge = TextStyle(
        fontFamily = CinzelFontFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 18.sp,
        letterSpacing = 0.75.sp,
    ),
    titleMedium = TextStyle(
        fontFamily = MerriweatherFontFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 15.sp,
    ),
    bodyLarge = TextStyle(
        fontFamily = MerriweatherFontFamily,
        fontWeight = FontWeight.Normal,
        fontSize = 14.sp,
        lineHeight = 20.sp,
    ),
    bodyMedium = TextStyle(
        fontFamily = MerriweatherFontFamily,
        fontWeight = FontWeight.Normal,
        fontSize = 13.sp,
        lineHeight = 18.sp,
    ),
    labelLarge = TextStyle(
        fontFamily = CinzelFontFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 13.sp,
        letterSpacing = 0.8.sp,
    ),
    labelSmall = TextStyle(
        fontFamily = MerriweatherFontFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 11.sp,
        letterSpacing = 0.5.sp,
    ),
)

private val EisenShapes = Shapes(
    small = RoundedCornerShape(8.dp),
    medium = RoundedCornerShape(12.dp),
    large = RoundedCornerShape(16.dp),
    extraLarge = RoundedCornerShape(22.dp),
)

@Composable
fun EisenkroneTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = EisenDarkColorScheme,
        typography = EisenTypography,
        shapes = EisenShapes,
        content = content,
    )
}
