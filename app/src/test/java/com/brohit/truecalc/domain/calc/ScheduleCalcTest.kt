package com.brohit.truecalc.domain.calc

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ScheduleCalcTest {

    private fun close(expected: Double, actual: Double, relative: Double = 1e-9) {
        val tolerance = maxOf(1e-6, kotlin.math.abs(expected) * relative)
        assertEquals(expected, actual, tolerance)
    }

    // --- EMI ---------------------------------------------------------------------------------

    @Test
    fun emiScheduleRepaysLoanAndMatchesCalculate() {
        val result = EmiCalc.calculate(1_000_000.0, 10.0, 240)
        val rows = EmiCalc.schedule(1_000_000.0, 10.0, 240)
        assertEquals(240, rows.size)
        assertEquals(0.0, rows.last().balance, 0.0)
        close(1_000_000.0, rows.sumOf { it.principalPart }, 1e-9)
        close(result.totalInterest, rows.sumOf { it.interestPart }, 1e-9)
        close(result.totalPaid, rows.sumOf { it.emi }, 1e-9)
        close(result.monthlyPayment, rows.first().emi)
        // Balance falls monotonically.
        rows.zipWithNext().forEach { (a, b) -> assertTrue(b.balance <= a.balance) }
    }

    @Test
    fun emiScheduleUsesPrincipalPlusCharges() {
        val charges = listOf(EmiCharge(1.0, isPercentage = true), EmiCharge(5_000.0, isPercentage = false))
        val result = EmiCalc.calculate(500_000.0, 9.5, 60, charges)
        val loan = 500_000.0 + result.totalCharges
        val rows = EmiCalc.schedule(loan, 9.5, 60)
        close(result.monthlyPayment, rows.first().emi)
        close(result.totalInterest, rows.sumOf { it.interestPart })
        close(result.totalPaid, rows.sumOf { it.emi })
    }

    @Test
    fun emiScheduleZeroRate() {
        val rows = EmiCalc.schedule(12_000.0, 0.0, 12)
        assertEquals(12, rows.size)
        rows.forEach {
            close(1_000.0, it.emi)
            assertEquals(0.0, it.interestPart, 0.0)
        }
        assertEquals(0.0, rows.last().balance, 0.0)
    }

    @Test
    fun emiYearlyAggregation() {
        val months = EmiCalc.schedule(2_500_000.0, 8.5, 150) // 12.5 years
        val years = EmiCalc.yearlySchedule(months)
        assertEquals(13, years.size)
        assertEquals(1, years.first().year)
        close(months.sumOf { it.principalPart }, years.sumOf { it.principalPart })
        close(months.sumOf { it.interestPart }, years.sumOf { it.interestPart })
        close(months[11].balance, years.first().balance)
        assertEquals(0.0, years.last().balance, 0.0)
    }

    @Test
    fun emiScheduleInvalidInputsAreEmpty() {
        assertTrue(EmiCalc.schedule(0.0, 10.0, 12).isEmpty())
        assertTrue(EmiCalc.schedule(1000.0, 10.0, 0).isEmpty())
        assertTrue(EmiCalc.schedule(1000.0, Double.NaN, 12).isEmpty())
        assertTrue(EmiCalc.schedule(1000.0, 999.0, 11_988).isEmpty()) // overflowing growth
    }

    @Test
    fun emiScheduleLongTenure() {
        val years = EmiCalc.yearlySchedule(1_000_000.0, 8.0, 999 * 12)
        assertEquals(999, years.size)
        assertEquals(0.0, years.last().balance, 0.0)
    }

    // --- Interest ----------------------------------------------------------------------------

    @Test
    fun yearCheckpoints() {
        assertEquals(listOf(1.0, 2.0, 2.5), InterestCalc.yearCheckpoints(2.5))
        assertEquals(listOf(0.5), InterestCalc.yearCheckpoints(0.5))
        assertEquals(listOf(1.0, 2.0, 3.0), InterestCalc.yearCheckpoints(3.0))
        assertTrue(InterestCalc.yearCheckpoints(0.0).isEmpty())
        assertTrue(InterestCalc.yearCheckpoints(Double.NaN).isEmpty())
        assertEquals(999, InterestCalc.yearCheckpoints(999.0).size)
    }

    @Test
    fun compoundGrowthEndsAtCalculate() {
        CompoundingFrequency.entries.forEach { f ->
            val expected = InterestCalc.compound(100_000.0, 7.0, 5.5, f)
            val rows = InterestCalc.yearlyGrowth(100_000.0, 7.0, 5.5, f)
            assertEquals(6, rows.size)
            close(expected.amount, rows.last().balance)
            close(expected.interest, rows.last().interest)
            close(expected.interest, rows.sumOf { it.periodInterest })
            rows.forEach { close(100_000.0, it.invested) }
        }
    }

    @Test
    fun simpleGrowthIsLinear() {
        val rows = InterestCalc.yearlyGrowth(50_000.0, 6.0, 4.0)
        assertEquals(4, rows.size)
        rows.forEach { close(3_000.0, it.periodInterest) }
        close(InterestCalc.simple(50_000.0, 6.0, 4.0).amount, rows.last().balance)
    }

    // --- Recurring deposit -------------------------------------------------------------------

    @Test
    fun recurringDepositGrowthEndsAtCalculate() {
        val expected = RecurringDepositCalc.calculate(
            1_000.0, 7.5, 3.0, RecurringInterval.MONTHLY, CompoundingFrequency.Quarterly
        )
        val rows = RecurringDepositCalc.yearlyGrowth(
            1_000.0, 7.5, 3.0, RecurringInterval.MONTHLY, CompoundingFrequency.Quarterly
        )
        assertEquals(3, rows.size)
        close(expected.amount, rows.last().balance)
        close(expected.principal, rows.last().invested)
        close(expected.interest, rows.last().interest)
        close(12_000.0, rows.first().invested)
        rows.zipWithNext().forEach { (a, b) -> assertTrue(b.balance > a.balance) }
    }

    @Test
    fun growthInvalidInputsAreEmpty() {
        assertTrue(InterestCalc.yearlyGrowth(0.0, 7.0, 5.0, CompoundingFrequency.Annually).isEmpty())
        assertTrue(InterestCalc.yearlyGrowth(1000.0, 7.0, 0.0).isEmpty())
        assertTrue(
            RecurringDepositCalc.yearlyGrowth(
                -1.0, 7.0, 2.0, RecurringInterval.MONTHLY, CompoundingFrequency.Quarterly
            ).isEmpty()
        )
    }
}
