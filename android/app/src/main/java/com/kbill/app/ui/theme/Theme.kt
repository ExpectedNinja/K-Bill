package com.kbill.app.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

private val Bix42LightColorScheme = lightColorScheme(
    primary = BixNavy,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFD6E4EC),
    onPrimaryContainer = BixNavy,
    secondary = BixOrange,
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFFFE7CC),
    onSecondaryContainer = Color(0xFF4A2800),
    tertiary = BixOrange,
    onTertiary = Color.White,
    tertiaryContainer = Color(0xFFFFE7CC),
    onTertiaryContainer = Color(0xFF4A2800),
    background = BixWarmBg,
    onBackground = BixTextBlack,
    surface = Color.White,
    onSurface = BixTextBlack,
    surfaceVariant = Color(0xFFF7F4F2),
    onSurfaceVariant = BixTextGrey,
    surfaceContainerLowest = Color.White,
    surfaceContainerLow = Color.White,
    surfaceContainer = Color.White,
    surfaceContainerHigh = Color(0xFFF8F6F4),
    surfaceContainerHighest = Color(0xFFEAE5E2),
    outline = Color(0xFF8A8582),
    outlineVariant = BixWarmGrey,
    error = BixDarkRed,
    onError = Color.White,
    errorContainer = Color(0xFFFFDAD6),
    onErrorContainer = Color(0xFF410002)
)

private val KBillTypography = Typography(
    displaySmall = TextStyle(
        fontSize = 32.sp,
        lineHeight = 38.sp,
        fontWeight = FontWeight.Bold,
        letterSpacing = (-0.5).sp,
        fontFeatureSettings = "tnum"
    ),
    headlineMedium = TextStyle(
        fontSize = 26.sp,
        lineHeight = 32.sp,
        fontWeight = FontWeight.Bold,
        letterSpacing = (-0.3).sp,
        fontFeatureSettings = "tnum"
    ),
    headlineSmall = TextStyle(
        fontSize = 22.sp,
        lineHeight = 28.sp,
        fontWeight = FontWeight.SemiBold,
        letterSpacing = (-0.2).sp,
        fontFeatureSettings = "tnum"
    ),
    titleLarge = TextStyle(
        fontSize = 19.sp,
        lineHeight = 25.sp,
        fontWeight = FontWeight.SemiBold
    ),
    titleMedium = TextStyle(
        fontSize = 16.sp,
        lineHeight = 22.sp,
        fontWeight = FontWeight.SemiBold
    ),
    bodyLarge = TextStyle(
        fontSize = 16.sp,
        lineHeight = 23.sp,
        fontWeight = FontWeight.Normal
    ),
    bodyMedium = TextStyle(
        fontSize = 14.sp,
        lineHeight = 20.sp,
        fontWeight = FontWeight.Normal
    ),
    labelLarge = TextStyle(
        fontSize = 14.sp,
        lineHeight = 20.sp,
        fontWeight = FontWeight.SemiBold,
        fontFeatureSettings = "tnum"
    ),
    labelMedium = TextStyle(
        fontSize = 13.sp,
        lineHeight = 18.sp,
        fontWeight = FontWeight.Medium,
        fontFeatureSettings = "tnum"
    ),
    labelSmall = TextStyle(
        fontSize = 12.sp,
        lineHeight = 16.sp,
        fontWeight = FontWeight.Medium,
        letterSpacing = 0.2.sp
    )
)

@Composable
fun KBillTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = Bix42LightColorScheme,
        typography = KBillTypography,
        content = content
    )
}
