package dev.taehwan.pixellte.ui

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

@Immutable
data class PixelLteSemanticColors(
    val success: Color,
    val onSuccess: Color,
    val successContainer: Color,
    val onSuccessContainer: Color,
    val warning: Color,
    val warningContainer: Color,
    val onWarningContainer: Color,
)

internal val LightSemanticColors = PixelLteSemanticColors(
    success = Color(0xFF059669),
    onSuccess = Color(0xFFFFFFFF),
    successContainer = Color(0xFFE6F7F0),
    onSuccessContainer = Color(0xFF065F46),
    warning = Color(0xFFD97706),
    warningContainer = Color(0xFFFFF7E6),
    onWarningContainer = Color(0xFF92400E),
)

internal val DarkSemanticColors = PixelLteSemanticColors(
    success = Color(0xFF34D399),
    onSuccess = Color(0xFF052E1F),
    successContainer = Color(0xFF102A22),
    onSuccessContainer = Color(0xFF6EE7B7),
    warning = Color(0xFFFBBF24),
    warningContainer = Color(0xFF2D220D),
    onWarningContainer = Color(0xFFFDE68A),
)

val LocalPixelLteColors = staticCompositionLocalOf { LightSemanticColors }
