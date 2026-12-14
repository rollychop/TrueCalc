package com.brohit.truecalc.domain.calc

import org.junit.Assert.assertEquals
import org.junit.Test
import kotlin.math.pow

class RecurringDepositCalcTest {

    /**
     * Independent reference: installment k (k = 0 … N−1) is paid at k/ppy years and compounds until
     * maturity at [years], i.e. grows by (1 + r/n)^(n × (years − k/ppy)). Only whole installments
     * are paid.
     */
    private fun referenceMaturity(installment: Double, pct: Double, years: Double, ppy: Int, n: Int): Double {
        val count = Math.floor(years * ppy + 1e-9).toInt()
        return (0 until count).sumOf { k ->
            installment * (1 + pct / 100 / n).pow(n * (years - k.toDouble() / ppy))
        }
    }

    @Test
    fun monthlyQuarterly_matchesInstallmentByInstallmentSum() {
        val result = RecurringDepositCalc.calculate(
            1_000.0, 7.5, 1.0, RecurringInterval.MONTHLY, CompoundingFrequency.Quarterly
        )
        assertEquals(referenceMaturity(1_000.0, 7.5, 1.0, 12, 4), result.amount, 1e-6)
        assertEquals(12_000.0, result.principal, 0.0)
        assertEquals(result.amount - 12_000.0, result.interest, 1e-9)
        // Sanity: about ₹12,4xx for ₹1,000/month at 7.5% for a year.
        assertEquals(12_498.0, result.amount, 5.0)
    }

    @Test
    fun monthsInput_isEquivalentToYears() {
        val months = RecurringDepositCalc.calculate(
            "5000", "6.8", "60", false, RecurringInterval.MONTHLY, CompoundingFrequency.Quarterly
        )
        val years = RecurringDepositCalc.calculate(
            "5000", "6.8", "5", true, RecurringInterval.MONTHLY, CompoundingFrequency.Quarterly
        )
        assertEquals(years, months)
        assertEquals(300_000.0, months.principal, 0.0)
        assertEquals(referenceMaturity(5_000.0, 6.8, 5.0, 12, 4), months.amount, 1e-6)
    }

    @Test
    fun yearlyInstallmentsYearlyCompounding() {
        val result = RecurringDepositCalc.calculate(
            10_000.0, 10.0, 3.0, RecurringInterval.YEARLY, CompoundingFrequency.Annually
        )
        // 10000 * (1.1 + 1.21 + 1.331)
        assertEquals(36_410.0, result.amount, 1e-6)
        assertEquals(30_000.0, result.principal, 0.0)
    }

    @Test
    fun totalInstallments_truncatesPartialPeriods() {
        // 1.5 years of yearly installments counts 1 installment invested, as in the original.
        val result = RecurringDepositCalc.calculate(
            1_000.0, 5.0, 1.5, RecurringInterval.YEARLY, CompoundingFrequency.Annually
        )
        assertEquals(1_000.0, result.principal, 0.0)
        // The one installment compounds for the full 1.5 years: no interest on money never paid.
        assertEquals(1_000.0 * 1.05.pow(1.5), result.amount, 1e-9)
    }

    /** Issue #10: tenures that end part-way through an installment period overstated maturity. */
    @Test
    fun partialPeriods_onlyPayInterestOnDepositedInstallments() {
        data class Case(val interval: RecurringInterval, val ppy: Int, val years: Double, val expected: Double)
        val cases = listOf(
            Case(RecurringInterval.QUARTERLY, 4, 7 / 12.0, 20_647.0),
            Case(RecurringInterval.HALF_YEARLY, 2, 9 / 12.0, 10_534.0),
            Case(RecurringInterval.YEARLY, 1, 1.5, 11_097.0),
            Case(RecurringInterval.MONTHLY, 12, 1.1, 135_559.0), // 13 installments, maturity at 13.2 months,
        )
        for (c in cases) {
            val result = RecurringDepositCalc.calculate(10_000.0, 7.0, c.years, c.interval, CompoundingFrequency.Quarterly)
            assertEquals(c.toString(), referenceMaturity(10_000.0, 7.0, c.years, c.ppy, 4), result.amount, 1e-6)
            assertEquals(c.toString(), c.expected, result.amount, 1.0)
        }
    }

    @Test
    fun zeroRate_returnsTotalInvested() {
        val result = RecurringDepositCalc.calculate(
            1_000.0, 0.0, 2.0, RecurringInterval.MONTHLY, CompoundingFrequency.Quarterly
        )
        assertEquals(24_000.0, result.amount, 0.0)
        assertEquals(0.0, result.interest, 0.0)
    }

    @Test
    fun blankInput_returnsEmpty() {
        assertEquals(
            InterestResult.Empty,
            RecurringDepositCalc.calculate("", "7", "1", true, RecurringInterval.MONTHLY, CompoundingFrequency.Quarterly)
        )
        assertEquals(
            InterestResult.Empty,
            RecurringDepositCalc.calculate("100", "x", "1", true, RecurringInterval.MONTHLY, CompoundingFrequency.Quarterly)
        )
    }
}
