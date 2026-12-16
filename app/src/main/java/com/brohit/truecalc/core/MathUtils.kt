package com.brohit.truecalc.core

import kotlin.math.abs
import kotlin.math.expm1
import kotlin.math.ln1p

object MathUtils {
    /**
     * The annual % rate (monthly compounding) at which [termMonths] payments of [installment]
     * repay exactly [principal]: the loan's effective rate. 0 when the payments add up to the
     * principal; null when they add up to less, or the inputs can't describe a loan.
     *
     * Solved by bisection on the monthly rate with a relative tolerance, so it works for any
     * loan size (the old fixed-tolerance Newton solve failed above about ₹10 crore, #20).
     */
    fun calculateInterestRate(principal: Double, termMonths: Int, installment: Double): Double? {
        if (!principal.isFinite() || !installment.isFinite()) return null
        if (principal <= 0.0 || termMonths <= 0 || installment <= 0.0) return null
        val totalPaid = installment * termMonths
        if (abs(totalPaid - principal) <= principal * 1e-12) return 0.0
        if (totalPaid < principal) return null

        // presentValue falls as the rate rises: find a rate where it drops below the principal.
        var low = 0.0
        var high = 0.01
        while (calculatePresentValue(high, termMonths, installment) > principal) {
            low = high
            high *= 2
            if (high > 100.0) return null // over 10,000% a month: not a real loan
        }
        repeat(200) {
            val mid = (low + high) / 2
            if (calculatePresentValue(mid, termMonths, installment) > principal) low = mid else high = mid
            if (high - low <= high * 1e-12) return (low + high) / 2 * 12 * 100
        }
        return (low + high) / 2 * 12 * 100
    }

    private fun calculatePresentValue(rate: Double, termMonths: Int, installment: Double): Double {
        if (rate == 0.0) return installment * termMonths  // Special case: No interest
        // 1 − (1 + r)^−n, written with expm1/ln1p so tiny rates keep their precision.
        return installment * (-expm1(-termMonths * ln1p(rate)) / rate)
    }


}