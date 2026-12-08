package com.brohit.truecalc.domain.calc

import kotlin.math.pow

/**
 * SIP calculator mode. Entry names are persisted in history `restorationJson` (`"mode"` key),
 * shared links and `docs/smart-assistant/tools.json`, so never rename them.
 */
enum class SipMode {
    /** A monthly SIP, optionally stepped up every year. */
    SIP,

    /** A one-time investment. */
    LUMPSUM,
}

/**
 * @property futureValue value at the end of the period
 * @property invested total amount put in
 * @property yearly year-by-year growth; the last row matches [futureValue] and [invested]
 */
data class SipResult(
    val futureValue: Double = 0.0,
    val invested: Double = 0.0,
    val yearly: List<GrowthRow> = emptyList(),
) {
    val gains: Double get() = futureValue - invested

    companion object {
        val Empty = SipResult()
    }
}

/**
 * SIP, step-up SIP and lumpsum maths, as Indian mutual fund calculators do it:
 *
 * - SIP: monthly installments paid at the start of each month, compounded monthly at
 *   annual return ÷ 12: FV = P × ((1 + i)ⁿ − 1) ÷ i × (1 + i).
 * - Step-up SIP: the installment rises by [stepUpPercent] % every 12 months.
 * - Lumpsum: compounded annually, FV = P × (1 + R)ᵗ (via [InterestCalc.compound]).
 */
object SipCalc {

    /** Longest period the calculator accepts, in years. */
    const val MAX_YEARS = 99

    /** Monthly installment in [year] (1-based) of a SIP of [monthly] stepped up by [stepUpPercent] a year. */
    fun installmentForYear(monthly: Double, stepUpPercent: Double, year: Int): Double =
        monthly * (1 + stepUpPercent / 100).pow(year - 1)

    /**
     * Monthly SIP of [monthly] for [years] whole years at [annualReturnPercent], raised by
     * [stepUpPercent] % every year (0 for a flat SIP). [SipResult.Empty] for unusable input.
     */
    fun sip(
        monthly: Double,
        annualReturnPercent: Double,
        years: Int,
        stepUpPercent: Double = 0.0,
    ): SipResult {
        if (!monthly.isFinite() || monthly <= 0.0) return SipResult.Empty
        if (!annualReturnPercent.isFinite() || annualReturnPercent < 0.0) return SipResult.Empty
        if (!stepUpPercent.isFinite() || stepUpPercent < 0.0) return SipResult.Empty
        if (years !in 1..MAX_YEARS) return SipResult.Empty

        val i = annualReturnPercent / 12 / 100
        var balance = 0.0
        var invested = 0.0
        var previousGains = 0.0
        val rows = ArrayList<GrowthRow>(years)
        for (year in 1..years) {
            val installment = installmentForYear(monthly, stepUpPercent, year)
            repeat(12) {
                balance = (balance + installment) * (1 + i)
                invested += installment
            }
            val gains = balance - invested
            rows.add(
                GrowthRow(
                    years = year.toDouble(),
                    invested = invested,
                    interest = gains,
                    periodInterest = gains - previousGains,
                    balance = balance,
                )
            )
            previousGains = gains
        }
        return SipResult(futureValue = balance, invested = invested, yearly = rows)
    }

    /** One-time investment of [amount] for [years] at [annualReturnPercent], compounded yearly. */
    fun lumpsum(amount: Double, annualReturnPercent: Double, years: Int): SipResult {
        if (!amount.isFinite() || amount <= 0.0) return SipResult.Empty
        if (!annualReturnPercent.isFinite() || annualReturnPercent < 0.0) return SipResult.Empty
        if (years !in 1..MAX_YEARS) return SipResult.Empty
        val total = InterestCalc.compound(amount, annualReturnPercent, years.toDouble(), CompoundingFrequency.Annually)
        return SipResult(
            futureValue = total.amount,
            invested = amount,
            yearly = InterestCalc.yearlyGrowth(amount, annualReturnPercent, years.toDouble(), CompoundingFrequency.Annually),
        )
    }

    /**
     * Text-field entry point: [SipResult.Empty] when a field doesn't parse. A blank [stepUp]
     * means no step-up; it is ignored for [SipMode.LUMPSUM].
     */
    fun calculate(mode: SipMode, amount: String, rate: String, years: String, stepUp: String = ""): SipResult {
        val p = CalcFormat.parse(amount) ?: return SipResult.Empty
        val r = CalcFormat.parse(rate) ?: return SipResult.Empty
        val y = years.trim().toIntOrNull() ?: return SipResult.Empty
        return when (mode) {
            SipMode.SIP -> {
                val s = if (stepUp.isBlank()) 0.0 else CalcFormat.parse(stepUp) ?: return SipResult.Empty
                sip(p, r, y, s)
            }
            SipMode.LUMPSUM -> lumpsum(p, r, y)
        }
    }
}
