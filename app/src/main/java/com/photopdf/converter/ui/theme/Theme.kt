package com.photopdf.converter.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable

/**
 * Material 3 theme in the colours of the app icon, following the system's light or dark mode.
 * It does not take on the wallpaper colours, so the app looks the same as its icon on every phone.
 */
@Composable
fun PhotoPdfTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    MaterialTheme(
        colorScheme = if (darkTheme) DarkColors else LightColors,
        typography = AppTypography,
        content = content,
    )
}
