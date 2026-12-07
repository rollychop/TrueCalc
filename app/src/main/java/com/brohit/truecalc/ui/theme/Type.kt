package com.brohit.truecalc.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.brohit.truecalc.R

/**
 * Bundled fonts (res/font, OFL), so text renders offline and identically on every device.
 * - Instrument Sans: every UI word.
 * - Geist Mono: numbers only (readouts, results, keypad) - fixed-width digits never jitter.
 */
val InstrumentSans = FontFamily(
    Font(R.font.instrument_sans_400, FontWeight.Normal),
    Font(R.font.instrument_sans_500, FontWeight.Medium),
    Font(R.font.instrument_sans_600, FontWeight.SemiBold),
    Font(R.font.instrument_sans_700, FontWeight.Bold),
)

val GeistMono = FontFamily(
    Font(R.font.geist_mono_400, FontWeight.Normal),
    Font(R.font.geist_mono_500, FontWeight.Medium),
    Font(R.font.geist_mono_600, FontWeight.SemiBold),
    Font(R.font.geist_mono_700, FontWeight.Bold),
)

private fun style(
    size: Int,
    lineHeight: Int,
    weight: FontWeight,
    letterSpacing: Double,
) = TextStyle(
    fontFamily = InstrumentSans,
    fontWeight = weight,
    fontSize = size.sp,
    lineHeight = lineHeight.sp,
    letterSpacing = letterSpacing.sp,
)

/** Compact scale (a step tighter than M3 baseline): dense tool screens, tight negative tracking on display sizes. */
val AppTypography = Typography(
    displayLarge = style(48, 52, FontWeight.SemiBold, -1.5),
    displayMedium = style(40, 44, FontWeight.SemiBold, -1.2),
    displaySmall = style(32, 38, FontWeight.SemiBold, -0.8),
    headlineLarge = style(28, 34, FontWeight.SemiBold, -0.6),
    headlineMedium = style(24, 30, FontWeight.SemiBold, -0.4),
    headlineSmall = style(21, 28, FontWeight.SemiBold, -0.3),
    titleLarge = style(19, 26, FontWeight.SemiBold, -0.2),
    titleMedium = style(15, 22, FontWeight.SemiBold, 0.0),
    titleSmall = style(14, 20, FontWeight.Medium, 0.0),
    bodyLarge = style(15, 22, FontWeight.Normal, 0.0),
    bodyMedium = style(14, 20, FontWeight.Normal, 0.0),
    bodySmall = style(12, 16, FontWeight.Normal, 0.1),
    labelLarge = style(14, 18, FontWeight.Medium, 0.0),
    labelMedium = style(12, 16, FontWeight.Medium, 0.1),
    labelSmall = style(11, 14, FontWeight.Medium, 0.2),
)

private fun number(size: Int, lineHeight: Int, weight: FontWeight, tracking: Double) = TextStyle(
    fontFamily = GeistMono,
    fontWeight = weight,
    fontSize = size.sp,
    lineHeight = lineHeight.sp,
    letterSpacing = tracking.sp,
    fontFeatureSettings = "tnum",
)

/** Number styles (Geist Mono). Prefer the `Typography` extensions inside composables. */
object AppTextStyles {
    /** Hero result number / readout. */
    val NumberDisplay: TextStyle = number(34, 40, FontWeight.Medium, -1.0)

    /** Secondary big numbers (e.g. summary tiles). */
    val NumberLarge: TextStyle = number(22, 28, FontWeight.Medium, -0.5)

    /** Values in breakdown rows and tables. */
    val NumberMedium: TextStyle = number(14, 20, FontWeight.Medium, -0.2)

    /** Table cells / chart axis labels. */
    val NumberSmall: TextStyle = number(12, 16, FontWeight.Normal, 0.0)
}

@Suppress("UnusedReceiverParameter")
val Typography.numberDisplay: TextStyle get() = AppTextStyles.NumberDisplay

@Suppress("UnusedReceiverParameter")
val Typography.numberLarge: TextStyle get() = AppTextStyles.NumberLarge

@Suppress("UnusedReceiverParameter")
val Typography.numberMedium: TextStyle get() = AppTextStyles.NumberMedium

@Suppress("UnusedReceiverParameter")
val Typography.numberSmall: TextStyle get() = AppTextStyles.NumberSmall

/**
 * Geist Mono is for figures. A value that is mostly words ("31 years", "Wednesday",
 * "Mon, 15 Mar 2027") switches to Instrument Sans with tabular digits, so it reads as text,
 * not code. Short unit suffixes ("kg", "cm") keep the mono face.
 */
fun TextStyle.forValue(text: String): TextStyle {
    val letters = text.count { it.isLetter() }
    return if (letters > 2) copy(fontFamily = InstrumentSans, letterSpacing = 0.sp, fontFeatureSettings = "tnum")
    else this
}
