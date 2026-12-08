package com.brohit.truecalc.core

import java.math.BigDecimal
import java.math.RoundingMode

/**
 * Rewrites Indian amount shorthand and imperial heights into plain numbers, so the parser (and a
 * future on-device model) only ever sees digits it can ground in the query.
 *
 * Kotlin port of `normalize()` in `docs/smart-assistant/spike.py`; keep the two in sync.
 * - `2,00,000` / `75,000` → `200000` / `75000`
 * - `₹ 500` → `500`
 * - `1.2 crore` / `1.2 cr` → `12000000`, `25 lakh` / `25 lac` / `5L` → `2500000` / `500000`, `40k` → `40000`
 * - `5 ft 9 in` / `5'9"` / `5 feet` → `175.3 cm`
 *
 * One deliberate difference from the Python reference: a height needs a word boundary before the
 * feet digit, so `10 ft` isn't read as `1` + `0 ft`.
 *
 * Note that `5 l` (litres) and `300 k` (kelvin) are rewritten too; unit conversions must be
 * recognised on the text *before* normalising.
 */
object QueryNormalizer {

    private const val NUM = """(\d+(?:\.\d+)?)"""

    private val groupedDigits = Regex("""\d{1,3}(?:,\d{2,3})+\b""")
    private val rupee = Regex("""₹\s*""")

    private val multipliers: List<Pair<Regex, Long>> = listOf(
        Regex("""$NUM\s*(?:crores?|cr)\b""", RegexOption.IGNORE_CASE) to 10_000_000L,
        Regex("""$NUM\s*(?:lakhs?|lacs?|l)\b""", RegexOption.IGNORE_CASE) to 100_000L,
        Regex("""$NUM\s*k\b""", RegexOption.IGNORE_CASE) to 1_000L,
    )

    private val feetInches = Regex(
        """\b(\d)\s*(?:ft|feet|foot|')\s*(\d{1,2})?\s*(?:in|inch|inches|"|'')?(?=\W|$)""",
        RegexOption.IGNORE_CASE,
    )

    fun normalize(text: String): String {
        var t = text
        t = groupedDigits.replace(t) { it.value.replace(",", "") }
        t = rupee.replace(t, "")
        for ((pattern, factor) in multipliers) {
            t = pattern.replace(t) { m -> format(BigDecimal(m.groupValues[1]) * BigDecimal.valueOf(factor)) }
        }
        t = feetInches.replace(t) { m ->
            val feet = m.groupValues[1].toInt()
            val inches = m.groupValues[2].toIntOrNull() ?: 0
            format(BigDecimal.valueOf((feet * 12 + inches) * 2.54)) + " cm"
        }
        return t
    }

    /** Whole numbers without a decimal point, anything else to one decimal (as `_fmt` in spike.py). */
    internal fun format(value: BigDecimal): String {
        val whole = value.setScale(0, RoundingMode.HALF_UP)
        return if (value.compareTo(whole) == 0) whole.toPlainString()
        else value.setScale(1, RoundingMode.HALF_UP).toPlainString()
    }
}
