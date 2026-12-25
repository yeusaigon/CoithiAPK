package vn.personal.coithi.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import vn.personal.coithi.data.ThemeMode

@Immutable
data class CoithiPalette(
    val isDark: Boolean,
    val canvas: Color,
    val card: Color,
    val cardAlt: Color,
    val pillTrack: Color,
    val border: Color,
    val separator: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val navy: Color,
    val blue: Color,
    val googleBlue: Color,
    val gold: Color,
    val goldSoft: Color,
    val crimson: Color,
    val crimsonSoft: Color,
    val emerald: Color,
    val emeraldSoft: Color,
    val indigo: Color
)

/**
 * Exact Web App color tokens (#F2F2F7 canvas, #FFFFFF iOS cards, #002147 Academic Navy,
 * #1A73E8 Google Blue, #B45309 Amber/Gold, #D93025 / #991B1B Red, #DADCE0 borders).
 */
val LightCoithiPalette = CoithiPalette(
    isDark = false,
    canvas = Color(0xFFF2F2F7),
    card = Color(0xFFFFFFFF),
    cardAlt = Color(0xFFF8FAFC),
    pillTrack = Color(0xFFF1F5F9),
    border = Color(0xFFDADCE0),
    separator = Color(0xFFE8EAED),
    textPrimary = Color(0xFF202124),
    textSecondary = Color(0xFF5F6368),
    navy = Color(0xFF002147),
    blue = Color(0xFF1A73E8),
    googleBlue = Color(0xFF1A73E8),
    gold = Color(0xFFB45309),
    goldSoft = Color(0xFFFEF3C7),
    crimson = Color(0xFFD93025),
    crimsonSoft = Color(0xFFFCE8E6),
    emerald = Color(0xFF0D652D),
    emeraldSoft = Color(0xFFE6F4EA),
    indigo = Color(0xFF4338CA)
)

val DarkCoithiPalette = CoithiPalette(
    isDark = true,
    canvas = Color(0xFF0B1120),
    card = Color(0xFF111827),
    cardAlt = Color(0xFF1E293B),
    pillTrack = Color(0xFF1E293B),
    border = Color(0xFF1F2937),
    separator = Color(0xFF1F2937),
    textPrimary = Color(0xFFF8FAFC),
    textSecondary = Color(0xFF94A3B8),
    navy = Color(0xFF0F294D),
    blue = Color(0xFF60A5FA),
    googleBlue = Color(0xFF60A5FA),
    gold = Color(0xFFFBBF24),
    goldSoft = Color(0xFF451A03),
    crimson = Color(0xFFF87171),
    crimsonSoft = Color(0xFF450A0A),
    emerald = Color(0xFF34D399),
    emeraldSoft = Color(0xFF064E3B),
    indigo = Color(0xFF818CF8)
)

val LocalCoithiPalette = staticCompositionLocalOf { LightCoithiPalette }

private val LightColorScheme = lightColorScheme(
    primary = Color(0xFF1A73E8),
    onPrimary = Color.White,
    secondary = Color(0xFF002147),
    onSecondary = Color.White,
    background = Color(0xFFF2F2F7),
    onBackground = Color(0xFF202124),
    surface = Color(0xFFFFFFFF),
    onSurface = Color(0xFF202124),
    surfaceVariant = Color(0xFFF1F5F9),
    onSurfaceVariant = Color(0xFF5F6368),
    outline = Color(0xFFDADCE0),
    error = Color(0xFFD93025),
    onError = Color.White
)

private val DarkColorScheme = darkColorScheme(
    primary = Color(0xFF60A5FA),
    onPrimary = Color(0xFF0B1120),
    secondary = Color(0xFF1E3A8A),
    onSecondary = Color.White,
    background = Color(0xFF0B1120),
    onBackground = Color(0xFFF8FAFC),
    surface = Color(0xFF111827),
    onSurface = Color(0xFFF8FAFC),
    surfaceVariant = Color(0xFF1E293B),
    onSurfaceVariant = Color(0xFF94A3B8),
    outline = Color(0xFF1F2937),
    error = Color(0xFFF87171),
    onError = Color(0xFF450A0A)
)

private val CoithiShapes = Shapes(
    extraSmall = RoundedCornerShape(6.dp),
    small = RoundedCornerShape(8.dp),
    medium = RoundedCornerShape(12.dp),
    large = RoundedCornerShape(16.dp),
    extraLarge = RoundedCornerShape(20.dp)
)

private val CoithiTypography = Typography(
    titleLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Bold,
        fontSize = 20.sp,
        lineHeight = 26.sp
    ),
    titleMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Bold,
        fontSize = 16.sp,
        lineHeight = 22.sp
    ),
    bodyLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 15.sp,
        lineHeight = 22.sp
    ),
    bodyMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 13.5.sp,
        lineHeight = 20.sp
    ),
    labelMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 12.sp,
        lineHeight = 16.sp
    )
)

@Composable
fun CoithiTheme(
    themeMode: ThemeMode = ThemeMode.LIGHT,
    content: @Composable () -> Unit
) {
    val isDark = when (themeMode) {
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
    }
    val palette = if (isDark) DarkCoithiPalette else LightCoithiPalette
    val scheme = if (isDark) DarkColorScheme else LightColorScheme

    CompositionLocalProvider(LocalCoithiPalette provides palette) {
        MaterialTheme(
            colorScheme = scheme,
            shapes = CoithiShapes,
            typography = CoithiTypography,
            content = content
        )
    }
}
