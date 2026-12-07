package com.brohit.truecalc.domain.model

import com.brohit.truecalc.core.TextUtils.toFixed2INR
import com.brohit.truecalc.domain.calc.GrowthRow

data class InvestmentResultState(
    val amount: Double = 0.0,
    val interest: Double = 0.0,
    val principal: Double = 0.0,
    /** Text for the Share action; null until there is a valid result. */
    val shareText: String? = null,
    /** Year-by-year growth for charts and tables; empty when there is no result. */
    val growth: List<GrowthRow> = emptyList(),
) {
    /** True when the inputs produced a usable amount. */
    val hasResult: Boolean get() = amount > 0 && amount.isFinite()

    val finalAmount: String = if (amount == 0.0) "₹0.00" else amount.toFixed2INR()
    val interestEarned: String = if (interest == 0.0) "₹0.00" else interest.toFixed2INR()
    val totalInvestment: String = if (principal == 0.0) "₹0.00" else principal.toFixed2INR()
}