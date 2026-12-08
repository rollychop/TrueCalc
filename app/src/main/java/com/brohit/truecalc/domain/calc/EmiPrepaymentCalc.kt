package com.brohit.truecalc.domain.calc

import kotlin.math.min

/**
 * What a prepayment does to the loan. Entry names are persisted in history `restorationJson`
 * (`"prepayMode"` key) and shared links, so never rename them.
 */
enum class PrepaymentMode {
    /** Keep the EMI, finish the loan sooner. */
    REDUCE_TENURE,

    /** Keep the end date, lower the EMI after each prepayment. */
    REDUCE_EMI,
}

/**
 * How often a recurring prepayment is made. Entry names are persisted in `restorationJson`
 * (`"prepayExtraFrequency"` key), so never rename them.
 */
enum class PrepaymentFrequency(val everyMonths: Int) {
    MONTHLY(1),
    YEARLY(12),
}

/**
 * A prepayment plan: an optional one-time amount and/or an optional recurring amount. Each is
 * paid right after that month's EMI and goes entirely to principal.
 *
 * @param oneTimeMonth month (1 = first EMI) in which [oneTimeAmount] is paid
 * @param recurringStartMonth first month of the recurring prepayment; by default month 1 for
 *   [PrepaymentFrequency.MONTHLY] and month 12 for [PrepaymentFrequency.YEARLY]
 */
data class EmiPrepayment(
    val oneTimeAmount: Double = 0.0,
    val oneTimeMonth: Int = 1,
    val recurringAmount: Double = 0.0,
    val recurringFrequency: PrepaymentFrequency = PrepaymentFrequency.MONTHLY,
    val recurringStartMonth: Int = recurringFrequency.everyMonths,
    val mode: PrepaymentMode = PrepaymentMode.REDUCE_TENURE,
) {
    /** True when there is nothing to prepay. */
    val isEmpty: Boolean
        get() = !(oneTimeAmount.isFinite() && oneTimeAmount > 0.0) &&
                !(recurringAmount.isFinite() && recurringAmount > 0.0)

    /** Total prepayment planned for [month] (before capping at the outstanding balance). */
    fun amountInMonth(month: Int): Double {
        var amount = 0.0
        if (oneTimeAmount.isFinite() && oneTimeAmount > 0.0 && month == oneTimeMonth) {
            amount += oneTimeAmount
        }
        if (recurringAmount.isFinite() && recurringAmount > 0.0 && month >= recurringStartMonth &&
            (month - recurringStartMonth) % recurringFrequency.everyMonths == 0
        ) {
            amount += recurringAmount
        }
        return amount
    }
}

/**
 * A loan with and without prepayment.
 *
 * @property originalEmi installment without prepayment
 * @property originalMonths tenure without prepayment
 * @property originalInterest interest paid without prepayment
 * @property months number of installments paid with prepayment (the new tenure)
 * @property totalInterest interest paid with prepayment
 * @property totalPrepaid sum of the prepayments actually made (capped at the balance)
 * @property emiAfterFirstPrepayment installment right after the first prepayment; equals
 *   [originalEmi] in [PrepaymentMode.REDUCE_TENURE]
 * @property finalEmi regular installment in force at the end (after the last prepayment)
 * @property schedule month-by-month schedule with prepayment
 * @property originalSchedule month-by-month schedule without prepayment
 */
data class EmiPrepaymentResult(
    val mode: PrepaymentMode,
    val originalEmi: Double,
    val originalMonths: Int,
    val originalInterest: Double,
    val months: Int,
    val totalInterest: Double,
    val totalPrepaid: Double,
    val emiAfterFirstPrepayment: Double,
    val finalEmi: Double,
    val schedule: List<EmiMonthRow>,
    val originalSchedule: List<EmiMonthRow>,
) {
    val interestSaved: Double get() = originalInterest - totalInterest
    val monthsSaved: Int get() = originalMonths - months
}

/**
 * Loan prepayment: simulates the amortization month by month with [EmiPrepayment] applied,
 * either keeping the EMI (shorter tenure) or keeping the tenure (EMI recomputed with
 * [EmiCalc.installment] on the remaining balance and months after each prepayment).
 */
object EmiPrepaymentCalc {

    /** Balances below half a paisa count as repaid (absorbs floating-point drift). */
    private const val EPSILON = 0.005

    /**
     * @param loanAmount amount the EMI is computed on (principal + charges, as [EmiCalc.schedule])
     * @return null when the inputs can't produce a finite EMI
     */
    fun calculate(
        loanAmount: Double,
        annualRatePercent: Double,
        termMonths: Int,
        plan: EmiPrepayment,
    ): EmiPrepaymentResult? {
        val original = EmiCalc.schedule(loanAmount, annualRatePercent, termMonths)
        if (original.isEmpty()) return null
        val r = annualRatePercent / 12 / 100
        val originalEmi = original.first().emi

        val rows = ArrayList<EmiMonthRow>(termMonths)
        var balance = loanAmount
        var emi = originalEmi
        var emiAfterFirst = Double.NaN
        var month = 0
        while (balance > EPSILON && month < termMonths) {
            month++
            val interest = balance * r
            val due = balance + interest
            // The last installment only clears what is left.
            val payment = if (month == termMonths || emi >= due - EPSILON) due else emi
            val principalPart = payment - interest
            balance = if (payment == due) 0.0 else balance - principalPart

            var prepayment = 0.0
            if (balance > EPSILON) {
                prepayment = min(plan.amountInMonth(month), balance)
                balance -= prepayment
            }
            if (balance <= EPSILON) balance = 0.0
            rows.add(EmiMonthRow(month, payment, principalPart, interest, balance, prepayment))

            if (prepayment > 0.0 && balance > 0.0) {
                if (plan.mode == PrepaymentMode.REDUCE_EMI) {
                    emi = EmiCalc.installment(balance, annualRatePercent, termMonths - month)
                }
                if (emiAfterFirst.isNaN()) emiAfterFirst = emi
            }
        }

        val originalInterest = original.sumOf { it.interestPart }
        return EmiPrepaymentResult(
            mode = plan.mode,
            originalEmi = originalEmi,
            originalMonths = termMonths,
            originalInterest = originalInterest,
            months = rows.size,
            totalInterest = rows.sumOf { it.interestPart },
            totalPrepaid = rows.sumOf { it.prepayment },
            emiAfterFirstPrepayment = if (emiAfterFirst.isNaN()) emi else emiAfterFirst,
            finalEmi = emi,
            schedule = rows,
            originalSchedule = original,
        )
    }
}
