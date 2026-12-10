package com.skanui.scanner.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.skanui.scanner.data.ThemeMode

// ---------- Бренд-палітра «Аврора»: мʼята на глибокому чорнильному ----------

val Mint = Color(0xFF5EEAD4)
val MintDeep = Color(0xFF2DD4BF)
val Ink = Color(0xFF0B0F17)
val Amber = Color(0xFFF5B301)

/** «Скло» для елементів поверх камери. */
val GlassFill = Color(0x990B0F17)
val GlassFillStrong = Color(0xBF0B0F17)
val GlassStroke = Color(0x26FFFFFF)

private val DarkColors = darkColorScheme(
    primary = Mint,
    onPrimary = Color(0xFF00382F),
    primaryContainer = Color(0xFF0F3D36),
    onPrimaryContainer = Color(0xFFB8F5E6),
    secondary = Color(0xFFB9A8FF),
    onSecondary = Color(0xFF21184A),
    secondaryContainer = Color(0xFF2E2557),
    onSecondaryContainer = Color(0xFFE3DCFF),
    tertiary = Amber,
    onTertiary = Color(0xFF3A2A00),
    background = Ink,
    onBackground = Color(0xFFE8ECF4),
    surface = Ink,
    onSurface = Color(0xFFE8ECF4),
    surfaceVariant = Color(0xFF1C2331),
    onSurfaceVariant = Color(0xFF9AA4B8),
    surfaceContainerLowest = Color(0xFF080B11),
    surfaceContainerLow = Color(0xFF121824),
    surfaceContainer = Color(0xFF161D2A),
    surfaceContainerHigh = Color(0xFF1D2534),
    surfaceContainerHighest = Color(0xFF252E3F),
    outline = Color(0xFF3A4457),
    outlineVariant = Color(0xFF2A3242),
    error = Color(0xFFFF8A8A),
    onError = Color(0xFF4A0A0A),
    errorContainer = Color(0xFF5C1A1F),
    onErrorContainer = Color(0xFFFFDADA),
    inverseSurface = Color(0xFFE8ECF4),
    inverseOnSurface = Color(0xFF161D2A),
    inversePrimary = Color(0xFF0B8A75),
)

private val LightColors = lightColorScheme(
    primary = Color(0xFF0B8A75),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFCFF7EE),
    onPrimaryContainer = Color(0xFF00382F),
    secondary = Color(0xFF6D5BD0),
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFE7E1FF),
    onSecondaryContainer = Color(0xFF21184A),
    tertiary = Color(0xFFB7791F),
    onTertiary = Color.White,
    background = Color(0xFFF5F6F8),
    onBackground = Color(0xFF0F1521),
    surface = Color(0xFFF5F6F8),
    onSurface = Color(0xFF0F1521),
    surfaceVariant = Color(0xFFE6EAF0),
    onSurfaceVariant = Color(0xFF5A6477),
    surfaceContainerLowest = Color.White,
    surfaceContainerLow = Color.White,
    surfaceContainer = Color(0xFFEFF1F5),
    surfaceContainerHigh = Color(0xFFE9EDF2),
    surfaceContainerHighest = Color(0xFFE2E7EE),
    outline = Color(0xFFC3CAD6),
    outlineVariant = Color(0xFFDDE2EA),
    error = Color(0xFFD92D3A),
    onError = Color.White,
    errorContainer = Color(0xFFFFE1E3),
    onErrorContainer = Color(0xFF5C0A12),
    inverseSurface = Color(0xFF1B2230),
    inverseOnSurface = Color(0xFFEEF1F6),
    inversePrimary = Mint,
)

private val Base = Typography()

private val AppTypography = Typography(
    displaySmall = Base.displaySmall.copy(fontWeight = FontWeight.Bold, letterSpacing = (-0.5).sp),
    headlineLarge = Base.headlineLarge.copy(fontWeight = FontWeight.Bold, letterSpacing = (-0.5).sp),
    headlineMedium = Base.headlineMedium.copy(fontWeight = FontWeight.Bold, letterSpacing = (-0.4).sp),
    headlineSmall = Base.headlineSmall.copy(fontWeight = FontWeight.SemiBold, letterSpacing = (-0.2).sp),
    titleLarge = Base.titleLarge.copy(fontWeight = FontWeight.SemiBold),
    titleMedium = Base.titleMedium.copy(fontWeight = FontWeight.SemiBold),
    titleSmall = Base.titleSmall.copy(fontWeight = FontWeight.SemiBold),
    labelLarge = Base.labelLarge.copy(fontWeight = FontWeight.SemiBold),
)

private val AppShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(32.dp),
)

@Composable
fun SkanuiTheme(mode: ThemeMode, content: @Composable () -> Unit) {
    val dark = when (mode) {
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
    }
    MaterialTheme(
        colorScheme = if (dark) DarkColors else LightColors,
        typography = AppTypography,
        shapes = AppShapes,
        content = content,
    )
}
