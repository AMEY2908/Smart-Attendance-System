package com.example.smartattendance.ui.theme

import android.app.Activity
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat

private val LightColorScheme = lightColorScheme(
    primary                = LightPrimary,
    onPrimary              = LightOnPrimary,
    primaryContainer       = LightPrimaryContainer,
    onPrimaryContainer     = LightOnPrimaryContainer,
    secondary              = LightSecondary,
    onSecondary            = LightOnSecondary,
    secondaryContainer     = LightSecondaryContainer,
    onSecondaryContainer   = LightOnSecondaryContainer,
    background             = LightBackground,
    onBackground           = LightOnBackground,
    surface                = LightSurface,
    onSurface              = LightOnSurface,
    surfaceVariant         = LightSurfaceVariant,
    onSurfaceVariant       = LightOnSurfaceVariant,
    outline                = LightOutline,
    outlineVariant         = Color(0xFFD1DBEC),
    surfaceContainerLowest = LightSurface,
    surfaceContainerLow    = LightSurface,
    surfaceContainer       = Color(0xFFEAF0FB),
    surfaceContainerHigh   = Color(0xFFEAF0FB),
    surfaceContainerHighest = LightSurfaceVariant,
    surfaceTint            = LightPrimary,
    error                  = Color(0xFFB12839),
    onError                = Color.White,
    errorContainer         = Color(0xFFFFDADF),
    onErrorContainer       = Color(0xFF7F1D1D),
    tertiary               = Color(0xFF22693F),
    onTertiary             = Color.White,
    tertiaryContainer      = Color(0xFFCEF5D9),
    onTertiaryContainer    = Color(0xFF14532D),
)

private val DarkColorScheme = darkColorScheme(
    primary                = DarkPrimary,
    onPrimary              = DarkOnPrimary,
    primaryContainer       = DarkPrimaryContainer,
    onPrimaryContainer     = DarkOnPrimaryContainer,
    secondary              = DarkSecondary,
    onSecondary            = DarkOnSecondary,
    secondaryContainer     = DarkSecondaryContainer,
    onSecondaryContainer   = DarkOnSecondaryContainer,
    background             = DarkBackground,
    onBackground           = DarkOnBackground,
    surface                = DarkSurface,
    onSurface              = DarkOnSurface,
    surfaceVariant         = DarkSurfaceVariant,
    onSurfaceVariant       = DarkOnSurfaceVariant,
    outline                = DarkOutline,
    outlineVariant         = Color(0xFF344864),
    surfaceContainerLowest = DarkSurface,
    surfaceContainerLow    = DarkSurface,
    surfaceContainer       = Color(0xFF1D2D49),
    surfaceContainerHigh   = Color(0xFF1D2D49),
    surfaceContainerHighest = DarkSurfaceVariant,
    surfaceTint            = DarkPrimary,
    error                  = Color(0xFFFFDADF),
    onError                = Color(0xFF7F1D1D),
    errorContainer         = Color(0xFF61212C),
    onErrorContainer       = Color(0xFFFFDADF),
    tertiary               = Color(0xFF90E3AA),
    onTertiary             = Color(0xFF052E16),
    tertiaryContainer      = Color(0xFF174831),
    onTertiaryContainer    = Color(0xFFCEF5D9),
)

@Composable
fun SmartAttendanceTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme
    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as Activity).window
            // MainActivity already enables edge-to-edge display.
            WindowCompat.getInsetsController(window, view).apply {
                isAppearanceLightStatusBars = !darkTheme
                isAppearanceLightNavigationBars = !darkTheme
            }
        }
    }
    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography,
        shapes = androidx.compose.material3.Shapes(
            small = RoundedCornerShape(12.dp),
            medium = RoundedCornerShape(18.dp),
            large = RoundedCornerShape(24.dp),
            extraLarge = RoundedCornerShape(30.dp)
        ),
        content = content
    )
}
