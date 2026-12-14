package com.brohit.truecalc.domain.calc.ask

import com.brohit.truecalc.domain.calc.DateCalc
import java.math.BigDecimal
import java.time.LocalDate
import java.time.format.DateTimeFormatter

/**
 * The query text as slots are taken out of it. Each [take] blanks the matched text (keeping the
 * length), so a number used for one slot can't be used again, and [leftoverNumbers] shows what
 * nothing explained. A parse that leaves a number unexplained is refused.
 */
internal class SlotText(text: String) {
    private val buf = StringBuilder(text)

    val text: String get() = buf.toString()

    /** First match of [regex], blanked out. */
    fun take(regex: Regex): MatchResult? {
        // Match on a snapshot: groupValues are read lazily, and blank() changes the buffer.
        val m = regex.find(buf.toString()) ?: return null
        blank(m.range)
        return m
    }

    /** Every match of [regex] (on the text as it is now), blanked out. */
    fun takeAll(regex: Regex): List<MatchResult> {
        val all = regex.findAll(buf.toString()).toList()
        all.forEach { blank(it.range) }
        return all
    }

    fun contains(regex: Regex): Boolean = regex.containsMatchIn(buf)

    fun leftoverNumbers(): List<MatchResult> = NUMBER.findAll(buf.toString()).toList()

    private fun blank(range: IntRange) {
        for (i in range) buf.setCharAt(i, ' ')
    }

    companion object {
        val NUMBER = Regex("""\d+(?:\.\d+)?""")
    }
}

/** Number helpers shared by the slot extractors. */
internal object Num {
    /** Plain text for a value: no exponent, no trailing zeros ("2500000", "8.5"). */
    fun plain(value: Double): String = BigDecimal.valueOf(value).stripTrailingZeros().toPlainString()

    /** Plain text for a parsed number string ("08.50" → "8.5"). */
    fun plain(text: String): String = BigDecimal(text).stripTrailingZeros().toPlainString()

    fun round1(value: Double): String =
        BigDecimal.valueOf(value).setScale(1, java.math.RoundingMode.HALF_UP).stripTrailingZeros().toPlainString()
}

/** Date slots: ISO `2026-01-31`, Indian `31/01/2026` or `31-01-2026`, `31 jan 2026`, `jan 31 2026`, `today`. */
internal object Dates {
    private val months = listOf("jan", "feb", "mar", "apr", "may", "jun", "jul", "aug", "sep", "oct", "nov", "dec")
    private const val MONTH = """(jan|feb|mar|apr|may|jun|jul|aug|sep|oct|nov|dec)[a-z]*\.?"""

    private val iso = Regex("""\b(\d{4})-(\d{1,2})-(\d{1,2})\b""")
    private val dayFirst = Regex("""\b(\d{1,2})[/.\-](\d{1,2})[/.\-](\d{4})\b""")
    private val dayMonthName = Regex("""\b(\d{1,2})(?:st|nd|rd|th)?\s+$MONTH,?\s+(\d{4})\b""")
    private val monthNameDay = Regex("""\b$MONTH\s+(\d{1,2})(?:st|nd|rd|th)?,?\s+(\d{4})\b""")
    private val today = Regex("""\b(?:today|now|aaj)\b""")

    data class Found(val date: LocalDate, val range: IntRange, val isToday: Boolean = false)

    /** Every explicit date in [slots], in text order, blanked out; null if one is invalid (31 Feb). */
    fun takeAll(slots: SlotText): List<Found>? {
        val found = mutableListOf<Found>()
        for (m in slots.takeAll(iso)) {
            found += Found(of(m.groupValues[1], m.groupValues[2], m.groupValues[3]) ?: return null, m.range)
        }
        for (m in slots.takeAll(dayFirst)) {
            found += Found(of(m.groupValues[3], m.groupValues[2], m.groupValues[1]) ?: return null, m.range)
        }
        for (m in slots.takeAll(dayMonthName)) {
            val month = (months.indexOf(m.groupValues[2]) + 1).toString()
            found += Found(of(m.groupValues[3], month, m.groupValues[1]) ?: return null, m.range)
        }
        for (m in slots.takeAll(monthNameDay)) {
            val month = (months.indexOf(m.groupValues[1]) + 1).toString()
            found += Found(of(m.groupValues[3], month, m.groupValues[2]) ?: return null, m.range)
        }
        return found.sortedBy { it.range.first }
    }

    /** Whether the text says "today" / "now", blanked out. */
    fun takeToday(slots: SlotText): Boolean = slots.takeAll(today).isNotEmpty()

    private val ago = Regex("""\bago\b""")

    /** An explicit date, "today" / "now", or "N days ago". */
    fun mentionsDate(text: String): Boolean =
        containsDate(text) || today.containsMatchIn(text) || ago.containsMatchIn(text)

    fun containsDate(text: String): Boolean =
        iso.containsMatchIn(text) || dayFirst.containsMatchIn(text) ||
            dayMonthName.containsMatchIn(text) || monthNameDay.containsMatchIn(text)

    /** The date, or null when invalid or outside [DateCalc.SUPPORTED_YEARS] (year 0000). */
    private fun of(year: String, month: String, day: String): LocalDate? =
        runCatching { LocalDate.of(year.toInt(), month.toInt(), day.toInt()) }.getOrNull()
            ?.takeIf { it.year in DateCalc.SUPPORTED_YEARS }

    fun iso(date: LocalDate): String = date.format(DateTimeFormatter.ISO_LOCAL_DATE)
}
