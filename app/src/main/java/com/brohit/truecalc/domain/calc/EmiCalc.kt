package com.brohit.truecalc.domain.calc

import com.brohit.truecalc.core.MathUtils
import kotlin.math.pow

/** A fixed loan charge (processing fee, insurance…). Percentage charges are a % of the principal. */
data class EmiCharge(val amount: Double, val isPercentage: Boolean)

data class EmiResult(
    /** Monthly installment. */
    val monthlyPayment: Double = 0.0,
    /** Sum of all installments. */
    val totalPaid: Double = 0.0,
    /** Interest paid on (principal + charges). */
    val totalInterest: Double = 0.0,
    /** Sum of the fixed charges added to the loan. */
    val totalCharges: Double = 0.0,
    /** Annual % rate that makes the installment repay only the principal; NaN if it can't be solved. */
    val effectiveInterestRate: Double = 0.0,
) {
    companion object {
        val Empty = EmiResult()
    }
}

/**
 * One month of an amortization schedule. [balance] is the outstanding loan after this payment
 * (and after any [prepayment] made that month). [emi] is the installment actually paid.
 */
data class EmiMonthRow(
    val month: Int,
    val emi: Double,
    val principalPart: Double,
    val interestPart: Double,
    val balance: Double,
    /** Extra principal paid this month on top of the installment (see `EmiPrepaymentCalc`). */
    val prepayment: Double = 0.0,
)

/** One year of an amortization schedule (sums of that year's months; closing [balance]). */
data class EmiYearRow(
    val year: Int,
    val principalPart: Double,
    val interestPart: Double,
    val balance: Double,
    /** Prepayments made during the year (0 without prepayment). */
    val prepayment: Double = 0.0,
)

/**
 * EMI (equated monthly installment) maths, extracted verbatim from `EmiCalculatorViewModel`.
 *
 * Charges are added to the loan amount, the EMI is computed on (principal + charges), and the
 * effective interest rate is the rate at which that EMI would repay just the principal.
 */
object EmiCalc {

    /**
     * @param principal loan principal
     * @param annualRatePercent nominal annual rate in percent (e.g. 10.0 for 10%)
     * @param termMonths tenure in months
     *
     * No input guards beyond the original: a 0 term yields an infinite/NaN installment, exactly
     * like the ViewModel did (callers only log/show results when `monthlyPayment > 0`).
     */
    fun calculate(
        principal: Double,
        annualRatePercent: Double,
        termMonths: Int,
        charges: List<EmiCharge> = emptyList(),
    ): EmiResult {
        val nominalRate = annualRatePercent / 12 / 100

        val totalFixedCharges = charges.sumOf {
            if (it.isPercentage) (it.amount / 100) * principal else it.amount
        }
        val totalLoanAmount = principal + totalFixedCharges

        if (nominalRate == 0.0) {
            val emi = totalLoanAmount / termMonths
            // "No-cost EMI": with charges the loan still costs something, so solve for that rate (#15).
            val eir = if (totalFixedCharges > 0.0) {
                MathUtils.calculateInterestRate(principal, termMonths, emi) ?: Double.NaN
            } else {
                0.0
            }
            return EmiResult(
                monthlyPayment = emi,
                totalPaid = totalLoanAmount,
                totalInterest = 0.0,
                totalCharges = totalFixedCharges,
                effectiveInterestRate = eir,
            )
        }

        val emi = installment(totalLoanAmount, annualRatePercent, termMonths)
        val totalPaid = emi * termMonths
        val totalInterest = totalPaid - totalLoanAmount
        val eir = MathUtils.calculateInterestRate(principal, termMonths, emi) ?: Double.NaN

        return EmiResult(
            monthlyPayment = emi,
            totalPaid = totalPaid,
            totalInterest = totalInterest,
            totalCharges = totalFixedCharges,
            effectiveInterestRate = eir,
        )
    }

    /**
     * The installment that repays [loanAmount] over [termMonths] at [annualRatePercent]:
     * P × r × (1 + r)ⁿ ÷ ((1 + r)ⁿ − 1), or P ÷ n at a 0% rate.
     */
    fun installment(loanAmount: Double, annualRatePercent: Double, termMonths: Int): Double {
        val r = annualRatePercent / 12 / 100
        if (r == 0.0) return loanAmount / termMonths
        val growth = (1 + r).pow(termMonths.toDouble())
        return (loanAmount * r * growth) / (growth - 1)
    }

    /**
     * Text-field entry point matching the ViewModel's parsing: returns [EmiResult.Empty] when any
     * field doesn't parse (principal/rate as Double, term as Int). `term` is years when
     * [isTermInYears], else months.
     */
    fun calculate(
        principal: String,
        rate: String,
        term: String,
        isTermInYears: Boolean,
        charges: List<EmiCharge> = emptyList(),
    ): EmiResult {
        val p = principal.toDoubleOrNull() ?: return EmiResult.Empty
        val r = rate.toDoubleOrNull() ?: return EmiResult.Empty
        val months = term.toIntOrNull()?.let { if (isTermInYears) it * 12 else it }
            ?: return EmiResult.Empty
        return calculate(p, r, months, charges)
    }

    /**
     * Month-by-month amortization of [loanAmount] (pass principal + charges, as [calculate] uses)
     * at the same installment [calculate] gives. Empty when inputs can't produce a finite EMI.
     * The last row's balance is exactly 0 (absorbs floating-point drift).
     */
    fun schedule(loanAmount: Double, annualRatePercent: Double, termMonths: Int): List<EmiMonthRow> {
        if (termMonths <= 0 || !loanAmount.isFinite() || loanAmount <= 0.0) return emptyList()
        if (!annualRatePercent.isFinite() || annualRatePercent < 0.0) return emptyList()
        val r = annualRatePercent / 12 / 100
        val emi = installment(loanAmount, annualRatePercent, termMonths)
        if (!emi.isFinite() || emi <= 0.0) return emptyList()

        val rows = ArrayList<EmiMonthRow>(termMonths)
        var balance = loanAmount
        for (month in 1..termMonths) {
            val interest = balance * r
            val principalPart = emi - interest
            balance -= principalPart
            rows.add(
                EmiMonthRow(
                    month = month,
                    emi = emi,
                    principalPart = principalPart,
                    interestPart = interest,
                    balance = if (month == termMonths) 0.0 else balance.coerceAtLeast(0.0),
                )
            )
        }
        return rows
    }

    /** Groups a monthly [schedule] into years (months 1-12 = year 1, ...). */
    fun yearlySchedule(months: List<EmiMonthRow>): List<EmiYearRow> =
        months.groupBy { (it.month - 1) / 12 + 1 }.map { (year, rows) ->
            EmiYearRow(
                year = year,
                principalPart = rows.sumOf { it.principalPart },
                interestPart = rows.sumOf { it.interestPart },
                balance = rows.last().balance,
                prepayment = rows.sumOf { it.prepayment },
            )
        }

    /** Yearly amortization of [loanAmount]; see [schedule]. */
    fun yearlySchedule(loanAmount: Double, annualRatePercent: Double, termMonths: Int): List<EmiYearRow> =
        yearlySchedule(schedule(loanAmount, annualRatePercent, termMonths))
}
