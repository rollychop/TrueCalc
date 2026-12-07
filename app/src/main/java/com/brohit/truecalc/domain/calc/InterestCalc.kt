package com.brohit.truecalc.domain.calc

import kotlin.math.floor
import kotlin.math.pow

data class InterestResult(
    /** Final / maturity amount. */
    val amount: Double = 0.0,
    /** Interest earned. */
    val interest: Double = 0.0,
    /** Amount invested. */
    val principal: Double = 0.0,
) {
    companion object {
        val Empty = InterestResult()
    }
}

/**
 * Value of an investment at a point in time.
 * @property years time from the start, in years (whole years, plus the final fractional point)
 * @property invested total amount put in so far
 * @property interest interest earned so far (cumulative)
 * @property periodInterest interest earned since the previous row
 * @property balance invested + interest
 */
data class GrowthRow(
    val years: Double,
    val invested: Double,
    val interest: Double,
    val periodInterest: Double,
    val balance: Double,
)

/**
 * Compound interest, simple interest and fixed deposit maths, extracted verbatim from
 * `CompoundInterestViewModel`. A fixed deposit is compound interest at the payout frequency.
 */
object InterestCalc {

    /** Converts a duration to years (months / 12). */
    fun toYears(time: Double, isTimeInYears: Boolean): Double =
        if (isTimeInYears) time else time / 12

    /** A = P (1 + r/n)^(n t) */
    fun compound(
        principal: Double,
        annualRatePercent: Double,
        years: Double,
        frequency: CompoundingFrequency,
    ): InterestResult {
        val rate = annualRatePercent / 100
        val n = frequency.timesPerYear
        val amount = principal * (1 + rate / n).pow(n * years)
        return InterestResult(amount = amount, interest = amount - principal, principal = principal)
    }

    /** I = P r t */
    fun simple(principal: Double, annualRatePercent: Double, years: Double): InterestResult {
        val rate = annualRatePercent / 100
        val interest = principal * rate * years
        return InterestResult(amount = interest + principal, interest = interest, principal = principal)
    }

    /** Fixed deposit: compound interest at the payout frequency. */
    fun fixedDeposit(
        principal: Double,
        annualRatePercent: Double,
        years: Double,
        frequency: CompoundingFrequency,
    ): InterestResult = compound(principal, annualRatePercent, years, frequency)

    /** Text-field entry point for [compound]; [InterestResult.Empty] if any field doesn't parse. */
    fun compound(
        principal: String,
        rate: String,
        time: String,
        isTimeInYears: Boolean,
        frequency: CompoundingFrequency,
    ): InterestResult = parse(principal, rate, time, isTimeInYears) { p, r, y ->
        compound(p, r, y, frequency)
    }

    /** Text-field entry point for [simple]; [InterestResult.Empty] if any field doesn't parse. */
    fun simple(
        principal: String,
        rate: String,
        time: String,
        isTimeInYears: Boolean,
    ): InterestResult = parse(principal, rate, time, isTimeInYears) { p, r, y -> simple(p, r, y) }

    /** Text-field entry point for [fixedDeposit]; [InterestResult.Empty] if any field doesn't parse. */
    fun fixedDeposit(
        principal: String,
        rate: String,
        time: String,
        isTimeInYears: Boolean,
        frequency: CompoundingFrequency,
    ): InterestResult = compound(principal, rate, time, isTimeInYears, frequency)

    private inline fun parse(
        principal: String,
        rate: String,
        time: String,
        isTimeInYears: Boolean,
        block: (Double, Double, Double) -> InterestResult,
    ): InterestResult {
        val p = principal.toDoubleOrNull() ?: return InterestResult.Empty
        val r = rate.toDoubleOrNull() ?: return InterestResult.Empty
        val t = time.toDoubleOrNull() ?: return InterestResult.Empty
        return block(p, r, toYears(t, isTimeInYears))
    }

    /** Most rows a growth table produces (the time fields allow up to 999 years). */
    const val MAX_GROWTH_ROWS = 1000

    /**
     * Checkpoints for a growth table: 1, 2, ... whole years, plus [years] itself when it is
     * fractional (e.g. 2.5 → 1, 2, 2.5; 0.5 → 0.5). Empty for non-positive / non-finite input.
     */
    fun yearCheckpoints(years: Double): List<Double> {
        if (!years.isFinite() || years <= 0.0) return emptyList()
        val whole = floor(years).toInt().coerceAtMost(MAX_GROWTH_ROWS)
        val points = (1..whole).map { it.toDouble() }
        return if (years - whole > 1e-9 && whole < MAX_GROWTH_ROWS) points + years else points
    }

    /** Year-by-year compound growth; the last row equals [compound] for the full [years]. */
    fun yearlyGrowth(
        principal: Double,
        annualRatePercent: Double,
        years: Double,
        frequency: CompoundingFrequency,
    ): List<GrowthRow> = growthRows(principal, years) { y ->
        compound(principal, annualRatePercent, y, frequency).amount
    }

    /** Year-by-year simple interest growth; the last row equals [simple] for the full [years]. */
    fun yearlyGrowth(principal: Double, annualRatePercent: Double, years: Double): List<GrowthRow> =
        growthRows(principal, years) { y -> simple(principal, annualRatePercent, y).amount }

    private inline fun growthRows(principal: Double, years: Double, balanceAt: (Double) -> Double): List<GrowthRow> {
        if (!principal.isFinite() || principal <= 0.0) return emptyList()
        var previous = 0.0
        return yearCheckpoints(years).map { y ->
            val balance = balanceAt(y)
            val interest = balance - principal
            GrowthRow(
                years = y,
                invested = principal,
                interest = interest,
                periodInterest = interest - previous,
                balance = balance,
            ).also { previous = interest }
        }
    }
}
