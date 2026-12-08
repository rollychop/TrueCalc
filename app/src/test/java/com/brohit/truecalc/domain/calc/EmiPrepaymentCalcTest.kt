package com.brohit.truecalc.domain.calc

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.ceil
import kotlin.math.ln
import kotlin.math.pow

class EmiPrepaymentCalcTest {

    private val loan = 2_500_000.0
    private val rate = 9.0
    private val months = 240
    private val r = rate / 1200

    /** Independent textbook EMI. */
    private fun referenceEmi(p: Double, n: Int): Double {
        val g = (1 + r).pow(n)
        return p * r * g / (g - 1)
    }

    /** Outstanding balance after [k] installments of [emi] (closed form). */
    private fun balanceAfter(k: Int, emi: Double): Double =
        loan * (1 + r).pow(k) - emi * ((1 + r).pow(k) - 1) / r

    /** Installments of [emi] needed to repay [balance] (NPER, rounded up). */
    private fun nper(balance: Double, emi: Double): Int =
        ceil(-ln(1 - balance * r / emi) / ln(1 + r) - 1e-9).toInt()

    @Test
    fun knownValue_25LakhAt9PercentFor20Years() {
        val emi = EmiCalc.calculate(loan, rate, months).monthlyPayment
        assertEquals(22_493.15, emi, 0.005)
        assertEquals(referenceEmi(loan, months), EmiCalc.installment(loan, rate, months), 1e-9)
    }

    @Test
    fun noPrepayment_matchesThePlainSchedule() {
        val result = EmiPrepaymentCalc.calculate(loan, rate, months, EmiPrepayment())!!
        val plainInterest = EmiCalc.calculate(loan, rate, months).totalInterest
        assertEquals(months, result.months)
        assertEquals(0, result.monthsSaved)
        assertEquals(0.0, result.totalPrepaid, 0.0)
        assertEquals(plainInterest, result.totalInterest, 0.01)
        assertEquals(0.0, result.interestSaved, 0.01)
        assertEquals(0.0, result.schedule.last().balance, 0.0)
    }

    @Test
    fun oneTimePrepayment_reduceTenure_matchesClosedForm() {
        val plan = EmiPrepayment(oneTimeAmount = 200_000.0, oneTimeMonth = 12, mode = PrepaymentMode.REDUCE_TENURE)
        val result = EmiPrepaymentCalc.calculate(loan, rate, months, plan)!!
        val emi = referenceEmi(loan, months)

        val afterPrepay = balanceAfter(12, emi) - 200_000.0
        val remaining = nper(afterPrepay, emi)
        assertEquals(12 + remaining, result.months)
        assertEquals(199, result.months) // 16 years 7 months instead of 20 years
        assertEquals(41, result.monthsSaved)
        assertEquals(emi, result.finalEmi, 1e-9)
        assertEquals(emi, result.emiAfterFirstPrepayment, 1e-9)
        assertEquals(200_000.0, result.totalPrepaid, 1e-9)
        assertEquals(739_667.44, result.interestSaved, 0.5)

        // Everything paid = loan + interest.
        val paid = result.schedule.sumOf { it.emi + it.prepayment }
        assertEquals(loan + result.totalInterest, paid, 0.01)
    }

    @Test
    fun oneTimePrepayment_reduceEmi_matchesClosedForm() {
        val plan = EmiPrepayment(oneTimeAmount = 200_000.0, oneTimeMonth = 12, mode = PrepaymentMode.REDUCE_EMI)
        val result = EmiPrepaymentCalc.calculate(loan, rate, months, plan)!!
        val emi = referenceEmi(loan, months)

        val afterPrepay = balanceAfter(12, emi) - 200_000.0
        val g = (1 + r).pow(months - 12)
        val newEmi = afterPrepay * r * g / (g - 1)
        assertEquals(months, result.months)
        assertEquals(newEmi, result.emiAfterFirstPrepayment, 1e-6)
        assertEquals(20_659.36, result.emiAfterFirstPrepayment, 0.005)
        assertEquals(newEmi, result.finalEmi, 1e-6)

        // Interest = everything paid − loan.
        val expectedInterest = emi * 12 + newEmi * (months - 12) + 200_000.0 - loan
        assertEquals(expectedInterest, result.totalInterest, 0.01)
        assertEquals(218_104.93, result.interestSaved, 0.5)
    }

    @Test
    fun monthlyExtra_reduceTenure_isLikePayingAHigherEmi() {
        val plan = EmiPrepayment(recurringAmount = 5_000.0, recurringFrequency = PrepaymentFrequency.MONTHLY)
        val result = EmiPrepaymentCalc.calculate(loan, rate, months, plan)!!
        val emi = referenceEmi(loan, months)

        assertEquals(nper(loan, emi + 5_000.0), result.months)
        assertEquals(154, result.months)
        assertEquals(1_182_873.35, result.interestSaved, 0.5)
        assertEquals(0.0, result.schedule.last().balance, 0.0)
        assertTrue(result.schedule.all { it.balance >= 0.0 })
    }

    @Test
    fun yearlyExtra_isPaidEveryTwelfthMonth() {
        val plan = EmiPrepayment(recurringAmount = 50_000.0, recurringFrequency = PrepaymentFrequency.YEARLY)
        val result = EmiPrepaymentCalc.calculate(loan, rate, months, plan)!!
        val prepaidMonths = result.schedule.filter { it.prepayment > 0 }.map { it.month }
        assertEquals((1..13).map { it * 12 }, prepaidMonths)
        assertEquals(650_000.0, result.totalPrepaid, 1e-9)
        assertEquals(167, result.months)
        assertEquals(1_008_792.48, result.interestSaved, 0.5)

        // Yearly rows carry the prepayments.
        val yearly = EmiCalc.yearlySchedule(result.schedule)
        assertEquals(50_000.0, yearly.first().prepayment, 1e-9)
    }

    @Test
    fun yearlyExtra_reduceEmi_keepsTenureAndLowersEmiEachYear() {
        val plan = EmiPrepayment(
            recurringAmount = 50_000.0,
            recurringFrequency = PrepaymentFrequency.YEARLY,
            mode = PrepaymentMode.REDUCE_EMI,
        )
        val result = EmiPrepaymentCalc.calculate(loan, rate, months, plan)!!
        assertEquals(months, result.months)
        assertTrue(result.finalEmi < result.emiAfterFirstPrepayment)
        assertTrue(result.emiAfterFirstPrepayment < result.originalEmi)
        assertEquals(511_698.61, result.interestSaved, 0.5)
        val paid = result.schedule.sumOf { it.emi + it.prepayment }
        assertEquals(loan + result.totalInterest, paid, 0.01)
    }

    @Test
    fun prepaymentLargerThanBalance_closesTheLoan() {
        val plan = EmiPrepayment(oneTimeAmount = 10_000_000.0, oneTimeMonth = 3)
        val result = EmiPrepaymentCalc.calculate(loan, rate, months, plan)!!
        assertEquals(3, result.months)
        assertEquals(0.0, result.schedule.last().balance, 0.0)
        assertEquals(balanceAfter(3, referenceEmi(loan, months)), result.totalPrepaid, 0.01)
    }

    @Test
    fun zeroRate_reduceEmiSpreadsTheRestEvenly() {
        val plan = EmiPrepayment(oneTimeAmount = 1_000.0, oneTimeMonth = 2, mode = PrepaymentMode.REDUCE_EMI)
        val result = EmiPrepaymentCalc.calculate(12_000.0, 0.0, 12, plan)!!
        assertEquals(1_000.0, result.originalEmi, 1e-9)
        // 12000 − 2×1000 − 1000 = 9000 over 10 months.
        assertEquals(900.0, result.emiAfterFirstPrepayment, 1e-9)
        assertEquals(0.0, result.totalInterest, 1e-9)
        assertEquals(12, result.months)
    }

    @Test
    fun recurringStartMonth_andIsEmpty() {
        val plan = EmiPrepayment(recurringAmount = 100.0, recurringFrequency = PrepaymentFrequency.YEARLY, recurringStartMonth = 6)
        assertEquals(0.0, plan.amountInMonth(5), 0.0)
        assertEquals(100.0, plan.amountInMonth(6), 0.0)
        assertEquals(0.0, plan.amountInMonth(12), 0.0)
        assertEquals(100.0, plan.amountInMonth(18), 0.0)
        assertTrue(EmiPrepayment().isEmpty)
        assertTrue(!plan.isEmpty)
    }

    @Test
    fun tenureText() {
        assertEquals("16 years 7 months", CalcFormat.tenure(199))
        assertEquals("1 year 1 month", CalcFormat.tenure(13))
        assertEquals("20 years", CalcFormat.tenure(240))
        assertEquals("7 months", CalcFormat.tenure(7))
        assertEquals("0 months", CalcFormat.tenure(0))
    }

    @Test
    fun invalidLoan_returnsNull() {
        assertNull(EmiPrepaymentCalc.calculate(0.0, rate, months, EmiPrepayment(oneTimeAmount = 1.0)))
        assertNull(EmiPrepaymentCalc.calculate(loan, rate, 0, EmiPrepayment(oneTimeAmount = 1.0)))
    }
}
