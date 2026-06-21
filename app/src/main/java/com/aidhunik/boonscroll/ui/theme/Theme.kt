package com.aidhunik.boonscroll.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val BoonScrollDarkColorScheme = darkColorScheme(
    primary = BoonScrollPrimaryColor,
    onPrimary = BoonScrollOnPrimaryColor,
    primaryContainer = Color(0xFF3D2F00),
    onPrimaryContainer = BoonScrollPrimaryColor,
    secondary = BoonScrollSecondaryColor,
    onSecondary = BoonScrollTextPrimaryColor,
    secondaryContainer = Color(0xFF0D1350),
    onSecondaryContainer = BoonScrollTextPrimaryColor,
    tertiary = Color(0xFF5C6BC0),
    onTertiary = BoonScrollTextPrimaryColor,
    background = BoonScrollBackgroundColor,
    onBackground = BoonScrollTextPrimaryColor,
    surface = BoonScrollSurfaceColor,
    onSurface = BoonScrollTextPrimaryColor,
    surfaceVariant = BoonScrollColors.SurfaceVariant,
    onSurfaceVariant = BoonScrollTextSecondaryColor,
    error = BoonScrollErrorColor,
    onError = Color.White,
    outline = Color(0xFF3A4060),
    outlineVariant = Color(0xFF2A2F45),
    scrim = Color(0xFF000000)
)

@Composable
fun BoonScrollTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = BoonScrollDarkColorScheme,
        typography = BoonScrollTypography,
        content = content
    )
}
