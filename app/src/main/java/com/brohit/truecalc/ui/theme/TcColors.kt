package com.brohit.truecalc.ui.theme

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

/**
 * Custom roles outside Material: the readout (the one bold element - an inverted ink strip
 * showing a tool's result, like a calculator display) and the chart series palette.
 *
 * Read with `LocalTcColors.current` (or `TcTheme.colors`) inside [TrueCalcTheme].
 * Chart series order is fixed: ink (principal / base), signal (interest / gain), sage, clay, slate.
 */
@Immutable
data class TcColors(
    val readout: Color,
    val onReadout: Color,
    val onReadoutMuted: Color,
    val signal: Color,
    val onSignal: Color,
    val hairline: Color,
    val panel: Color,
    val chart: List<Color>,
    val positive: Color,
    val negative: Color,
) {
    val chartInk get() = chart[0]
    val chartSignal get() = chart[1]
    val chartSage get() = chart[2]
    val chartClay get() = chart[3]
    val chartSlate get() = chart[4]
}

internal val LightTcColors = TcColors(
    readout = Color(0xFF1C1E1F),
    onReadout = Color(0xFFF1F1EC),
    onReadoutMuted = Color(0xFF9A9D9C),
    signal = Color(0xFFF4C24A),
    onSignal = Color(0xFF1C1E1F),
    hairline = Color(0xFFD3D4CD),
    panel = Color(0xFFF6F6F2),
    chart = listOf(
        Color(0xFF2B2E30), // ink
        Color(0xFFE8A917), // signal
        Color(0xFF6F8F78), // sage
        Color(0xFFB8644A), // clay
        Color(0xFF6C7A93), // slate
    ),
    positive = Color(0xFF3E7B52),
    negative = Color(0xFFB3261E),
)

internal val DarkTcColors = TcColors(
    readout = Color(0xFF262829),
    onReadout = Color(0xFFF1F1EC),
    onReadoutMuted = Color(0xFF8F9291),
    signal = Color(0xFFF4C24A),
    onSignal = Color(0xFF1C1E1F),
    hairline = Color(0xFF2E3133),
    panel = Color(0xFF1F2122),
    chart = listOf(
        Color(0xFFD9DAD4), // ink (inverted for dark)
        Color(0xFFF4C24A), // signal
        Color(0xFF8DB59A), // sage
        Color(0xFFD88A6E), // clay
        Color(0xFF93A3C2), // slate
    ),
    positive = Color(0xFF7FC395),
    negative = Color(0xFFFFB4AB),
)

val LocalTcColors = staticCompositionLocalOf { LightTcColors }
