package vn.personal.coithi.ui.theme

import android.content.Context
import android.os.Build
import android.provider.Settings
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import vn.personal.coithi.data.ThemeMode

enum class ScreenWidthTier {
    COMPACT,
    MEDIUM,
    EXPANDED;

    companion object {
        fun fromWidth(width: Dp): ScreenWidthTier = when {
            width >= 840.dp -> EXPANDED
            width >= 600.dp -> MEDIUM
            else -> COMPACT
        }
    }
}

/**
 * Coi Thi Brand Identity tokens derived directly from the tri-color THi logo
 * (T: Electric Azure #007EF6, H: Warm Crimson #E04038, i: Solar Amber #F8B000)
 * grounded in Academic Navy (#002147).
 */
@Immutable
data class SemanticTokens(
    val isDark: Boolean,
    val brandAzure: Color,
    val brandCrimson: Color,
    val brandAmber: Color,
    val navyHeroStart: Color,
    val navyHeroEnd: Color,
    val heroAccentText: Color,
    val success: Color,
    val successContainer: Color,
    val onSuccessContainer: Color,
    val warning: Color,
    val warningContainer: Color,
    val onWarningContainer: Color
)

private val LightSemantic = SemanticTokens(
    isDark = false,
    brandAzure = Color(0xFF007EF6),
    brandCrimson = Color(0xFFE04038),
    brandAmber = Color(0xFFF8B000),
    navyHeroStart = Color(0xFF002147),
    navyHeroEnd = Color(0xFF08428A),
    heroAccentText = Color(0xFFFFE082),
    success = Color(0xFF0D652D),
    successContainer = Color(0xFFE6F4EA),
    onSuccessContainer = Color(0xFF073B1A),
    warning = Color(0xFFB86E00),
    warningContainer = Color(0xFFFFF1CC),
    onWarningContainer = Color(0xFF3F2400)
)

private val DarkSemantic = SemanticTokens(
    isDark = true,
    brandAzure = Color(0xFF60A5FA),
    brandCrimson = Color(0xFFF87171),
    brandAmber = Color(0xFFFBBF24),
    navyHeroStart = Color(0xFF08224A),
    navyHeroEnd = Color(0xFF103B7E),
    heroAccentText = Color(0xFFFFE082),
    success = Color(0xFF6DD58C),
    successContainer = Color(0xFF0A381D),
    onSuccessContainer = Color(0xFFC4EED0),
    warning = Color(0xFFFFCA57),
    warningContainer = Color(0xFF5A3900),
    onWarningContainer = Color(0xFFFFF1CC)
)

val LocalSemanticTokens = staticCompositionLocalOf { LightSemantic }

private val BrandLightColorScheme = lightColorScheme(
    primary = Color(0xFF0B63D6),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFD6E4FF),
    onPrimaryContainer = Color(0xFF001B3E),
    secondary = Color(0xFF002147),
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFDCE4F5),
    onSecondaryContainer = Color(0xFF0B2545),
    tertiary = Color(0xFFC27200),
    onTertiary = Color.White,
    tertiaryContainer = Color(0xFFFFF1CC),
    onTertiaryContainer = Color(0xFF3F2400),
    background = Color(0xFFF4F7FB),
    onBackground = Color(0xFF0F172A),
    surface = Color(0xFFF4F7FB),
    onSurface = Color(0xFF0F172A),
    surfaceVariant = Color(0xFFE4ECF7),
    onSurfaceVariant = Color(0xFF475569),
    surfaceContainerLowest = Color(0xFFFFFFFF),
    surfaceContainerLow = Color(0xFFF8FAFE),
    surfaceContainer = Color(0xFFEEF3FA),
    surfaceContainerHigh = Color(0xFFE4ECF7),
    surfaceContainerHighest = Color(0xFFD9E3F1),
    outline = Color(0xFFCBD5E1),
    outlineVariant = Color(0xFFE2E8F0),
    error = Color(0xFFD32F2F),
    onError = Color.White,
    errorContainer = Color(0xFFFDE8E8),
    onErrorContainer = Color(0xFF661313)
)

private val BrandDarkColorScheme = darkColorScheme(
    primary = Color(0xFF8ECAFF),
    onPrimary = Color(0xFF00315E),
    primaryContainer = Color(0xFF00488A),
    onPrimaryContainer = Color(0xFFD6E4FF),
    secondary = Color(0xFFB4C7E7),
    onSecondary = Color(0xFF1E2E4A),
    secondaryContainer = Color(0xFF1C2D4D),
    onSecondaryContainer = Color(0xFFDCE4F5),
    tertiary = Color(0xFFFFCA57),
    onTertiary = Color(0xFF422700),
    tertiaryContainer = Color(0xFF5A3900),
    onTertiaryContainer = Color(0xFFFFF1CC),
    background = Color(0xFF0B1120),
    onBackground = Color(0xFFF1F5F9),
    surface = Color(0xFF0B1120),
    onSurface = Color(0xFFF1F5F9),
    surfaceVariant = Color(0xFF1A253B),
    onSurfaceVariant = Color(0xFF94A3B8),
    surfaceContainerLowest = Color(0xFF0F172A),
    surfaceContainerLow = Color(0xFF131C2E),
    surfaceContainer = Color(0xFF1A253B),
    surfaceContainerHigh = Color(0xFF22304B),
    surfaceContainerHighest = Color(0xFF2B3C5C),
    outline = Color(0xFF334155),
    outlineVariant = Color(0xFF1E293B),
    error = Color(0xFFF5A39F),
    onError = Color(0xFF680E0E),
    errorContainer = Color(0xFF8C1D18),
    onErrorContainer = Color(0xFFFDE8E8)
)

private val CoithiM3Shapes = Shapes(
    extraSmall = RoundedCornerShape(6.dp),
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(20.dp),
    extraLarge = RoundedCornerShape(24.dp)
)

private val CoithiM3Typography = Typography(
    headlineSmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.ExtraBold,
        fontSize = 22.sp,
        lineHeight = 28.sp
    ),
    titleLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.ExtraBold,
        fontSize = 20.sp,
        lineHeight = 26.sp
    ),
    titleMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Bold,
        fontSize = 16.sp,
        lineHeight = 22.sp
    ),
    titleSmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Bold,
        fontSize = 14.sp,
        lineHeight = 20.sp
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
        lineHeight = 19.sp
    ),
    bodySmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 12.sp,
        lineHeight = 16.sp
    ),
    labelLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Bold,
        fontSize = 13.sp,
        lineHeight = 18.sp
    ),
    labelMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 11.5.sp,
        lineHeight = 15.sp
    ),
    labelSmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Bold,
        fontSize = 10.5.sp,
        lineHeight = 14.sp
    )
)

fun isReduceMotionEnabled(context: Context): Boolean {
    return runCatching {
        Settings.Global.getFloat(context.contentResolver, Settings.Global.TRANSITION_ANIMATION_SCALE, 1f) == 0f
    }.getOrDefault(false)
}

@Composable
fun CoithiTheme(
    themeMode: ThemeMode = ThemeMode.SYSTEM,
    dynamicColor: Boolean = false,
    content: @Composable () -> Unit
) {
    val isDark = when (themeMode) {
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
    }
    val context = LocalContext.current
    val colorScheme = when {
        dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            if (isDark) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        }
        isDark -> BrandDarkColorScheme
        else -> BrandLightColorScheme
    }
    val semantic = if (isDark) DarkSemantic else LightSemantic

    CompositionLocalProvider(LocalSemanticTokens provides semantic) {
        MaterialTheme(
            colorScheme = colorScheme,
            shapes = CoithiM3Shapes,
            typography = CoithiM3Typography,
            content = content
        )
    }
}
