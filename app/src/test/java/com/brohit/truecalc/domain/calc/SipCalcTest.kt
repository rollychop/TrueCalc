package com.brohit.truecalc.domain.calc

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.pow

class SipCalcTest {

    /** Annuity-due future value: P × ((1 + i)ⁿ − 1) ÷ i × (1 + i). */
    private fun referenceSip(p: Double, annualPct: Double, months: Int): Double {
        val i = annualPct / 1200
        return p * ((1 + i).pow(months) - 1) / i * (1 + i)
    }

    @Test
    fun knownValue_10kMonthlyAt12PercentFor10Years() {
        val result = SipCalc.sip(10_000.0, 12.0, 10)
        assertEquals(2_323_390.76, result.futureValue, 0.01) // ₹23,23,391 on common SIP calculators
        assertEquals(referenceSip(10_000.0, 12.0, 120), result.futureValue, 1e-6)
        assertEquals(1_200_000.0, result.invested, 1e-9)
        assertEquals(result.futureValue - result.invested, result.gains, 1e-9)
    }

    @Test
    fun yearlyRows_endAtTheResultAndAddUp() {
        val result = SipCalc.sip(5_000.0, 10.0, 15)
        assertEquals(15, result.yearly.size)
        val last = result.yearly.last()
        assertEquals(result.futureValue, last.balance, 1e-9)
        assertEquals(result.invested, last.invested, 1e-9)
        assertEquals(last.interest, result.yearly.sumOf { it.periodInterest }, 1e-6)
        // Each year-end matches a plain SIP of that length.
        result.yearly.forEachIndexed { index, row ->
            assertEquals(referenceSip(5_000.0, 10.0, (index + 1) * 12), row.balance, 1e-6)
        }
    }

    @Test
    fun stepUp_matchesYearBySumOfSips() {
        val p = 10_000.0
        val step = 0.10
        val i = 0.01
        // Year y's SIP (P(1+s)^y for 12 months) grows for the remaining (9 − y) years.
        val expected = (0 until 10).sumOf { y ->
            referenceSip(p * (1 + step).pow(y), 12.0, 12) * (1 + i).pow(12 * (9 - y))
        }
        val result = SipCalc.sip(p, 12.0, 10, stepUpPercent = 10.0)
        assertEquals(expected, result.futureValue, 1e-4)
        assertEquals(3_374_326.26, result.futureValue, 0.01)
        assertEquals(1_912_490.95, result.invested, 0.01)
        assertEquals(p * 1.1.pow(9), SipCalc.installmentForYear(p, 10.0, 10), 1e-6)
    }

    @Test
    fun zeroStepUp_equalsPlainSip() {
        assertEquals(SipCalc.sip(2_500.0, 11.0, 7), SipCalc.sip(2_500.0, 11.0, 7, 0.0))
    }

    @Test
    fun zeroReturn_isJustTheInstallments() {
        val result = SipCalc.sip(1_000.0, 0.0, 2)
        assertEquals(24_000.0, result.futureValue, 1e-9)
        assertEquals(0.0, result.gains, 1e-9)
    }

    @Test
    fun knownValue_lumpsum1LakhAt12PercentFor10Years() {
        val result = SipCalc.lumpsum(100_000.0, 12.0, 10)
        assertEquals(310_584.82, result.futureValue, 0.01) // ₹3,10,585 on common calculators
        assertEquals(100_000.0, result.invested, 0.0)
        assertEquals(10, result.yearly.size)
        assertEquals(result.futureValue, result.yearly.last().balance, 1e-6)
    }

    @Test
    fun textEntryPoint() {
        assertEquals(SipCalc.sip(10_000.0, 12.0, 10), SipCalc.calculate(SipMode.SIP, "10,000", "12", "10"))
        assertEquals(SipCalc.sip(10_000.0, 12.0, 10, 5.0), SipCalc.calculate(SipMode.SIP, "10000", "12", "10", "5"))
        assertEquals(SipCalc.lumpsum(10_000.0, 12.0, 10), SipCalc.calculate(SipMode.LUMPSUM, "10000", "12", "10", "5"))
        assertEquals(SipResult.Empty, SipCalc.calculate(SipMode.SIP, "", "12", "10"))
        assertEquals(SipResult.Empty, SipCalc.calculate(SipMode.SIP, "100", "12", "2.5"))
        assertEquals(SipResult.Empty, SipCalc.calculate(SipMode.SIP, "100", "12", "10", "x"))
    }

    @Test
    fun invalidInput_isEmpty() {
        assertEquals(SipResult.Empty, SipCalc.sip(0.0, 12.0, 10))
        assertEquals(SipResult.Empty, SipCalc.sip(100.0, -1.0, 10))
        assertEquals(SipResult.Empty, SipCalc.sip(100.0, 12.0, 0))
        assertEquals(SipResult.Empty, SipCalc.sip(100.0, 12.0, SipCalc.MAX_YEARS + 1))
        assertTrue(SipCalc.lumpsum(-5.0, 12.0, 10).yearly.isEmpty())
    }
}
