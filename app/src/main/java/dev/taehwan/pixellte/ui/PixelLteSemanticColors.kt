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
    success = Color(0xFF2A6B4F),
    onSuccess = Color(0xFFFFFFFF),
    successContainer = Color(0xFFE8F1EC),
    onSuccessContainer = Color(0xFF1C4A36),
    warning = Color(0xFF8F5B14),
    warningContainer = Color(0xFFF5EEE0),
    onWarningContainer = Color(0xFF633D0B),
)

internal val DarkSemanticColors = PixelLteSemanticColors(
    success = Color(0xFF6EB896),
    onSuccess = Color(0xFF0E291C),
    successContainer = Color(0xFF1B2C24),
    onSuccessContainer = Color(0xFFBCE0CE),
    warning = Color(0xFFD9A85B),
    warningContainer = Color(0xFF2D2518),
    onWarningContainer = Color(0xFFF0D5A8),
)

val LocalPixelLteColors = staticCompositionLocalOf { LightSemanticColors }
