package com.photopdf.converter.ui.theme

import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.ui.graphics.Color

/*
 * The colours of the app icon, as Material 3 colour schemes: moss green for buttons and highlights, sage for
 * quieter accents, and the ochre of the icon's PDF band for the one action that makes the PDF. Surfaces are
 * a warm paper white by day and a dark forest tone by night. Each colour family keeps one hue and varies its
 * lightness in Material's tone steps, so text keeps Material's contrast on every background.
 */

/** The moss green of the icon, for brand marks that look the same in light and dark mode. */
val Moss = Color(0xFF4E7D3A)

internal val LightColors = lightColorScheme(
    primary = Color(0xFF3B6928),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFCAECB8),
    onPrimaryContainer = Color(0xFF0F2000),
    inversePrimary = Color(0xFFAFD09D),
    secondary = Color(0xFF506350),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFD3E8D2),
    onSecondaryContainer = Color(0xFF0F1F0F),
    tertiary = Color(0xFF7C5800),
    onTertiary = Color(0xFFFFFFFF),
    tertiaryContainer = Color(0xFFFFDEAD),
    onTertiaryContainer = Color(0xFF261A00),
    background = Color(0xFFFBF9F2),
    onBackground = Color(0xFF1D1C16),
    surface = Color(0xFFFBF9F2),
    onSurface = Color(0xFF1D1C16),
    surfaceVariant = Color(0xFFDDE5D8),
    onSurfaceVariant = Color(0xFF42493F),
    surfaceTint = Color(0xFF3B6928),
    inverseSurface = Color(0xFF32302B),
    inverseOnSurface = Color(0xFFF3F1E9),
    outline = Color(0xFF72796E),
    outlineVariant = Color(0xFFC1C9BD),
    scrim = Color(0xFF000000),
    surfaceBright = Color(0xFFFBF9F2),
    surfaceDim = Color(0xFFDCDAD2),
    surfaceContainerLowest = Color(0xFFFFFFFF),
    surfaceContainerLow = Color(0xFFF6F4EC),
    surfaceContainer = Color(0xFFF0EEE6),
    surfaceContainerHigh = Color(0xFFEAE8E0),
    surfaceContainerHighest = Color(0xFFE5E2DB),
    primaryFixed = Color(0xFFCAECB8),
    primaryFixedDim = Color(0xFFAFD09D),
    onPrimaryFixed = Color(0xFF0F2000),
    onPrimaryFixedVariant = Color(0xFF215110),
    secondaryFixed = Color(0xFFD3E8D2),
    secondaryFixedDim = Color(0xFFB7CCB6),
    onSecondaryFixed = Color(0xFF0F1F0F),
    onSecondaryFixedVariant = Color(0xFF394B39),
    tertiaryFixed = Color(0xFFFFDEAD),
    tertiaryFixedDim = Color(0xFFF8BC4D),
    onTertiaryFixed = Color(0xFF261A00),
    onTertiaryFixedVariant = Color(0xFF5E4200),
)

internal val DarkColors = darkColorScheme(
    primary = Color(0xFFAFD09D),
    onPrimary = Color(0xFF0F3900),
    primaryContainer = Color(0xFF215110),
    onPrimaryContainer = Color(0xFFCAECB8),
    inversePrimary = Color(0xFF3B6928),
    secondary = Color(0xFFB7CCB6),
    onSecondary = Color(0xFF233524),
    secondaryContainer = Color(0xFF394B39),
    onSecondaryContainer = Color(0xFFD3E8D2),
    tertiary = Color(0xFFF8BC4D),
    onTertiary = Color(0xFF412D00),
    tertiaryContainer = Color(0xFF5E4200),
    onTertiaryContainer = Color(0xFFFFDEAD),
    background = Color(0xFF11140E),
    onBackground = Color(0xFFDFE4DD),
    surface = Color(0xFF11140E),
    onSurface = Color(0xFFDFE4DD),
    surfaceVariant = Color(0xFF42493F),
    onSurfaceVariant = Color(0xFFC1C9BD),
    surfaceTint = Color(0xFFAFD09D),
    inverseSurface = Color(0xFFDFE4DD),
    inverseOnSurface = Color(0xFF2E312C),
    outline = Color(0xFF8C9387),
    outlineVariant = Color(0xFF42493F),
    scrim = Color(0xFF000000),
    surfaceBright = Color(0xFF373A35),
    surfaceDim = Color(0xFF11140E),
    surfaceContainerLowest = Color(0xFF0B1007),
    surfaceContainerLow = Color(0xFF191C17),
    surfaceContainer = Color(0xFF1D201B),
    surfaceContainerHigh = Color(0xFF282B26),
    surfaceContainerHighest = Color(0xFF323630),
    primaryFixed = Color(0xFFCAECB8),
    primaryFixedDim = Color(0xFFAFD09D),
    onPrimaryFixed = Color(0xFF0F2000),
    onPrimaryFixedVariant = Color(0xFF215110),
    secondaryFixed = Color(0xFFD3E8D2),
    secondaryFixedDim = Color(0xFFB7CCB6),
    onSecondaryFixed = Color(0xFF0F1F0F),
    onSecondaryFixedVariant = Color(0xFF394B39),
    tertiaryFixed = Color(0xFFFFDEAD),
    tertiaryFixedDim = Color(0xFFF8BC4D),
    onTertiaryFixed = Color(0xFF261A00),
    onTertiaryFixedVariant = Color(0xFF5E4200),
)

