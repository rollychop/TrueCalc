package com.brohit.truecalc.ui.theme

import androidx.compose.ui.graphics.Color

/*
 * "Instrument panel" palette: aluminium chassis, off-white panels, ink type and one amber
 * signal colour (tertiary / extended accent) reserved for the result readout and the = key.
 * primary is ink, not a hue: buttons are ink-on-panel, like printed keys.
 *
 * Screens must not use these directly: read MaterialTheme.colorScheme.*, LocalExtendedColors
 * or LocalTcColors instead.
 */

// region Light scheme
internal val LightPrimary = Color(0xFF1C1E1F)
internal val LightOnPrimary = Color(0xFFF6F6F2)
internal val LightPrimaryContainer = Color(0xFFDCDDD6)
internal val LightOnPrimaryContainer = Color(0xFF1C1E1F)
internal val LightInversePrimary = Color(0xFFF4C24A)
internal val LightSecondary = Color(0xFF5B5F61)
internal val LightOnSecondary = Color(0xFFFFFFFF)
internal val LightSecondaryContainer = Color(0xFFE1E2DC)
internal val LightOnSecondaryContainer = Color(0xFF2A2D2E)
internal val LightTertiary = Color(0xFF8F5D00)
internal val LightOnTertiary = Color(0xFFFFFFFF)
internal val LightTertiaryContainer = Color(0xFFF4C24A)
internal val LightOnTertiaryContainer = Color(0xFF2A1E00)
internal val LightError = Color(0xFFBA1A1A)
internal val LightOnError = Color(0xFFFFFFFF)
internal val LightErrorContainer = Color(0xFFFFDAD6)
internal val LightOnErrorContainer = Color(0xFF93000A)
internal val LightBackground = Color(0xFFE9E9E4)
internal val LightOnBackground = Color(0xFF1C1E1F)
internal val LightSurface = Color(0xFFE9E9E4)
internal val LightOnSurface = Color(0xFF1C1E1F)
internal val LightSurfaceVariant = Color(0xFFDEDFD8)
internal val LightOnSurfaceVariant = Color(0xFF5B5F61)
internal val LightSurfaceTint = Color(0xFF1C1E1F)
internal val LightInverseSurface = Color(0xFF1C1E1F)
internal val LightInverseOnSurface = Color(0xFFF1F1EC)
internal val LightOutline = Color(0xFF8E918F)
internal val LightOutlineVariant = Color(0xFFCFD0C9)
internal val LightScrim = Color(0xFF000000)
internal val LightSurfaceBright = Color(0xFFF3F3EF)
internal val LightSurfaceDim = Color(0xFFD6D6D0)
internal val LightSurfaceContainerLowest = Color(0xFFFBFBF8)
internal val LightSurfaceContainerLow = Color(0xFFF3F3EF)
internal val LightSurfaceContainer = Color(0xFFEEEEE9)
internal val LightSurfaceContainerHigh = Color(0xFFE3E3DD)
internal val LightSurfaceContainerHighest = Color(0xFFDADAD3)
// endregion

// region Dark scheme
internal val DarkPrimary = Color(0xFFECECE6)
internal val DarkOnPrimary = Color(0xFF1A1C1D)
internal val DarkPrimaryContainer = Color(0xFF3A3D3F)
internal val DarkOnPrimaryContainer = Color(0xFFECECE6)
internal val DarkInversePrimary = Color(0xFF1C1E1F)
internal val DarkSecondary = Color(0xFFA9ACAA)
internal val DarkOnSecondary = Color(0xFF1A1C1D)
internal val DarkSecondaryContainer = Color(0xFF34373A)
internal val DarkOnSecondaryContainer = Color(0xFFE0E1DC)
internal val DarkTertiary = Color(0xFFF4C24A)
internal val DarkOnTertiary = Color(0xFF2A1E00)
internal val DarkTertiaryContainer = Color(0xFF5C4300)
internal val DarkOnTertiaryContainer = Color(0xFFFFE2A0)
internal val DarkError = Color(0xFFFFB4AB)
internal val DarkOnError = Color(0xFF690005)
internal val DarkErrorContainer = Color(0xFF93000A)
internal val DarkOnErrorContainer = Color(0xFFFFDAD6)
internal val DarkBackground = Color(0xFF17191A)
internal val DarkOnBackground = Color(0xFFECECE6)
internal val DarkSurface = Color(0xFF17191A)
internal val DarkOnSurface = Color(0xFFECECE6)
internal val DarkSurfaceVariant = Color(0xFF2E3133)
internal val DarkOnSurfaceVariant = Color(0xFFA9ACAA)
internal val DarkSurfaceTint = Color(0xFFECECE6)
internal val DarkInverseSurface = Color(0xFFECECE6)
internal val DarkInverseOnSurface = Color(0xFF1C1E1F)
internal val DarkOutline = Color(0xFF6F7375)
internal val DarkOutlineVariant = Color(0xFF34373A)
internal val DarkScrim = Color(0xFF000000)
internal val DarkSurfaceBright = Color(0xFF2E3133)
internal val DarkSurfaceDim = Color(0xFF17191A)
internal val DarkSurfaceContainerLowest = Color(0xFF121314)
internal val DarkSurfaceContainerLow = Color(0xFF1D1F20)
internal val DarkSurfaceContainer = Color(0xFF212324)
internal val DarkSurfaceContainerHigh = Color(0xFF2A2C2E)
internal val DarkSurfaceContainerHighest = Color(0xFF333638)
// endregion

// region Extended accent (Convert / Math)
internal val LightExtendedAccent = Color(0xFF8F5D00)
internal val LightExtendedOnAccent = Color(0xFFFFFFFF)
internal val LightExtendedAccentContainer = Color(0xFFF4C24A)
internal val LightExtendedOnAccentContainer = Color(0xFF2A1E00)
internal val DarkExtendedAccent = Color(0xFFF4C24A)
internal val DarkExtendedOnAccent = Color(0xFF2A1E00)
internal val DarkExtendedAccentContainer = Color(0xFF5C4300)
internal val DarkExtendedOnAccentContainer = Color(0xFFFFE2A0)
// endregion
