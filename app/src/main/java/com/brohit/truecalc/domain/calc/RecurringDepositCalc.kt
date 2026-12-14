package com.brohit.truecalc.domain.calc

import kotlin.math.floor
import kotlin.math.pow

/**
 * Recurring deposit maths.
 *
 * Installments of I are paid at the start of each installment period (ppy per year) and each one
 * compounds n times a year until maturity at t years. Only whole installments are paid:
 * N = floor(t × ppy). Installment k (k = 0 … N−1) is paid at k/ppy and grows for t − k/ppy years, so
 *
 * Maturity = I × (1 + r/n)^(n t) × (1 − q^N) / (1 − q), with q = (1 + r/n)^(−n/ppy).
 *
 * When t is a whole number of installment periods this is the familiar
 * I × ((1 + r/n)^(n t) − 1) / (1 − (1 + r/n)^(−n/ppy)). A tenure that ends part-way through a
 * period earns interest only on money actually deposited. `principal` in the result is I × N.
 */
object RecurringDepositCalc {

    /** Whole installments paid in [years]; the epsilon keeps e.g. 0.75 × 4 from flooring to 2. */
    fun installmentCount(years: Double, interval: RecurringInterval): Int =
        floor(years * interval.paymentsPerYear + 1e-9).toInt()

    fun calculate(
        installment: Double,
        annualRatePercent: Double,
        years: Double,
        interval: RecurringInterval,
        frequency: CompoundingFrequency,
    ): InterestResult {
        val n = frequency.timesPerYear
        val ppy = interval.paymentsPerYear
        val count = installmentCount(years, interval)
        val totalInvested = installment * count

        val r = annualRatePercent / 100 / n
        val maturityAmount = if (r == 0.0) {
            totalInvested
        } else {
            val onePlusR = 1 + r
            val q = onePlusR.pow(-1.0 * n / ppy)
            installment * onePlusR.pow(n * years) * (1 - q.pow(count)) / (1 - q)
        }
        return InterestResult(
            amount = maturityAmount,
            interest = maturityAmount - totalInvested,
            principal = totalInvested,
        )
    }

    /** Text-field entry point; [InterestResult.Empty] if any field doesn't parse. */
    fun calculate(
        installment: String,
        rate: String,
        time: String,
        isTimeInYears: Boolean,
        interval: RecurringInterval,
        frequency: CompoundingFrequency,
    ): InterestResult {
        val p = installment.toDoubleOrNull() ?: return InterestResult.Empty
        val r = rate.toDoubleOrNull() ?: return InterestResult.Empty
        val t = time.toDoubleOrNull() ?: return InterestResult.Empty
        return calculate(p, r, InterestCalc.toYears(t, isTimeInYears), interval, frequency)
    }

    /**
     * Year-by-year value of the deposit: each row is [calculate] for a deposit of that length, so
     * the last row equals [calculate] for the full [years].
     */
    fun yearlyGrowth(
        installment: Double,
        annualRatePercent: Double,
        years: Double,
        interval: RecurringInterval,
        frequency: CompoundingFrequency,
    ): List<GrowthRow> {
        if (!installment.isFinite() || installment <= 0.0) return emptyList()
        var previous = 0.0
        return InterestCalc.yearCheckpoints(years).map { y ->
            val result = calculate(installment, annualRatePercent, y, interval, frequency)
            GrowthRow(
                years = y,
                invested = result.principal,
                interest = result.interest,
                periodInterest = result.interest - previous,
                balance = result.amount,
            ).also { previous = result.interest }
        }
    }
}
