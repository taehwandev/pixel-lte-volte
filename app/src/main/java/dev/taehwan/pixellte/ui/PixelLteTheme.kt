package dev.taehwan.pixellte.ui

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

private val PixelLightColorScheme = lightColorScheme(
    primary = Color(0xFF1E4F78),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFE4EDF5),
    onPrimaryContainer = Color(0xFF133552),
    secondary = Color(0xFF4A4A46),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFE8E8E4),
    onSecondaryContainer = Color(0xFF1F1F1D),
    tertiary = Color(0xFF2A6B4F),
    onTertiary = Color(0xFFFFFFFF),
    tertiaryContainer = Color(0xFFE8F1EC),
    onTertiaryContainer = Color(0xFF1C4A36),
    error = Color(0xFFB43C38),
    onError = Color(0xFFFFFFFF),
    errorContainer = Color(0xFFF7EBEA),
    onErrorContainer = Color(0xFF7A2320),
    background = Color(0xFFF6F6F4),
    onBackground = Color(0xFF171716),
    surface = Color(0xFFF6F6F4),
    onSurface = Color(0xFF171716),
    surfaceVariant = Color(0xFFEAEAE6),
    onSurfaceVariant = Color(0xFF595955),
    outline = Color(0xFF8C8C86),
    outlineVariant = Color(0xFFDFDFDA),
    surfaceContainerLowest = Color(0xFFFFFFFF),
    surfaceContainerLow = Color(0xFFFFFFFF),
    surfaceContainer = Color(0xFFEFEFED),
    surfaceContainerHigh = Color(0xFFE6E6E2),
    surfaceContainerHighest = Color(0xFFDCDCD7),
)

private val PixelDarkColorScheme = darkColorScheme(
    primary = Color(0xFF7EB0D9),
    onPrimary = Color(0xFF0D2438),
    primaryContainer = Color(0xFF1D3142),
    onPrimaryContainer = Color(0xFFD4E6F5),
    secondary = Color(0xFFB0B0AA),
    onSecondary = Color(0xFF181816),
    secondaryContainer = Color(0xFF2B2B28),
    onSecondaryContainer = Color(0xFFEAEAE5),
    tertiary = Color(0xFF6EB896),
    onTertiary = Color(0xFF0E291C),
    tertiaryContainer = Color(0xFF1B2C24),
    onTertiaryContainer = Color(0xFFBCE0CE),
    error = Color(0xFFE07D78),
    onError = Color(0xFF3B110F),
    errorContainer = Color(0xFF331C1B),
    onErrorContainer = Color(0xFFF4C7C4),
    background = Color(0xFF111110),
    onBackground = Color(0xFFF0F0EC),
    surface = Color(0xFF111110),
    onSurface = Color(0xFFF0F0EC),
    surfaceVariant = Color(0xFF222220),
    onSurfaceVariant = Color(0xFFA5A59F),
    outline = Color(0xFF6E6E68),
    outlineVariant = Color(0xFF2E2E2B),
    surfaceContainerLowest = Color(0xFF141413),
    surfaceContainerLow = Color(0xFF1A1A18),
    surfaceContainer = Color(0xFF222220),
    surfaceContainerHigh = Color(0xFF2B2B28),
    surfaceContainerHighest = Color(0xFF343430),
)

private val PixelLteTypography = Typography(
    headlineSmall = TextStyle(
        fontWeight = FontWeight.Bold,
        fontSize = 22.sp,
        lineHeight = 28.sp,
        letterSpacing = (-0.4).sp,
    ),
    titleLarge = TextStyle(
        fontWeight = FontWeight.Bold,
        fontSize = 20.sp,
        lineHeight = 26.sp,
        letterSpacing = (-0.3).sp,
    ),
    titleMedium = TextStyle(
        fontWeight = FontWeight.SemiBold,
        fontSize = 17.sp,
        lineHeight = 23.sp,
        letterSpacing = (-0.2).sp,
    ),
    titleSmall = TextStyle(
        fontWeight = FontWeight.SemiBold,
        fontSize = 14.sp,
        lineHeight = 20.sp,
        letterSpacing = (-0.1).sp,
    ),
    bodyLarge = TextStyle(
        fontWeight = FontWeight.Normal,
        fontSize = 15.sp,
        lineHeight = 22.sp,
    ),
    bodyMedium = TextStyle(
        fontWeight = FontWeight.Normal,
        fontSize = 14.sp,
        lineHeight = 21.sp,
    ),
    bodySmall = TextStyle(
        fontWeight = FontWeight.Normal,
        fontSize = 13.sp,
        lineHeight = 19.sp,
    ),
    labelLarge = TextStyle(
        fontWeight = FontWeight.SemiBold,
        fontSize = 14.sp,
        lineHeight = 20.sp,
        letterSpacing = (-0.1).sp,
    ),
    labelMedium = TextStyle(
        fontWeight = FontWeight.Medium,
        fontSize = 12.sp,
        lineHeight = 16.sp,
    ),
    labelSmall = TextStyle(
        fontWeight = FontWeight.Medium,
        fontSize = 11.sp,
        lineHeight = 14.sp,
    ),
)

@Composable
fun PixelLteTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    val colorScheme = if (darkTheme) PixelDarkColorScheme else PixelLightColorScheme
    val semanticColors = if (darkTheme) DarkSemanticColors else LightSemanticColors
    CompositionLocalProvider(LocalPixelLteColors provides semanticColors) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = PixelLteTypography,
            content = content,
        )
    }
}
