package com.brohit.truecalc.ui.components.chart

import com.brohit.truecalc.domain.calc.CalcFormat
import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.roundToInt

/** Number formatting for chart axes, legends and tables (Indian units, locale independent). */
object ChartFormat {

    /** Compact Indian magnitude: 950, 12K, 1.2L, 3.4Cr. */
    fun compact(value: Double): String {
        if (!value.isFinite()) return CalcFormat.number(value)
        val a = abs(value)
        return when {
            a >= 1e7 -> CalcFormat.number(value / 1e7, 1) + "Cr"
            a >= 1e5 -> CalcFormat.number(value / 1e5, 1) + "L"
            a >= 1e3 -> CalcFormat.number(value / 1e3, 1) + "K"
            else -> CalcFormat.number(value, if (a < 10) 1 else 0)
        }
    }

    /** [compact] with a rupee sign: ₹12K, ₹1.2L. */
    fun rupeesCompact(value: Double): String =
        if (value < 0) "-₹" + compact(-value) else "₹" + compact(value)

    /** Whole rupees with Indian grouping and a rupee sign: ₹12,34,567. */
    fun rupees(value: Double): String =
        if (value < 0) "-₹" + CalcFormat.number(-value, 0) else "₹" + CalcFormat.number(value, 0)

    /** Whole amount with Indian grouping, no symbol (dense table cells): 12,34,567. */
    fun amount(value: Double): String = CalcFormat.number(value, 0)
}

/** Helpers to keep chart point counts readable for very long tenures. */
object ChartData {

    /** Evenly picks at most [max] items, always keeping the first and the last. */
    fun <T> sample(items: List<T>, max: Int = 60): List<T> {
        if (items.size <= max || max < 2) return items
        val step = (items.size - 1).toDouble() / (max - 1)
        return (0 until max).map { items[(it * step).roundToInt().coerceAtMost(items.lastIndex)] }
    }

    /** Splits [items] into at most [max] consecutive buckets (for summing flows per bucket). */
    fun <T> buckets(items: List<T>, max: Int = 30): List<List<T>> {
        if (items.isEmpty() || max < 1) return emptyList()
        val size = ceil(items.size / max.toDouble()).toInt().coerceAtLeast(1)
        return items.chunked(size)
    }
}
