package com.brohit.truecalc.domain.calc.ask

/**
 * One tool call understood from a query, in the `docs/smart-assistant/tools.json` contract:
 * [name] is the tool name there (e.g. `calculate_emi`) and [arguments] use its parameter names,
 * every value as text (`"2500000"`, `"months"`, `"Quarterly"`).
 *
 * The same shape a future on-device model returns, so both can share [toQuickAnswer].
 */
data class ToolCall(val name: String, val arguments: Map<String, String>) {
    /** The app's tool id for [name] (`ToolRegistry` id, `ToolLink` path), or null if unknown. */
    val toolId: String? get() = ToolNames.toolIdFor(name)
}

/** tools.json names and the app tool ids they open. Keep in sync with tools.json and ToolRegistry. */
object ToolNames {
    const val EMI = "calculate_emi"
    const val COMPOUND_INTEREST = "calculate_compound_interest"
    const val SIMPLE_INTEREST = "calculate_simple_interest"
    const val FIXED_DEPOSIT = "calculate_fixed_deposit"
    const val RECURRING_DEPOSIT = "calculate_recurring_deposit"
    const val BMI = "calculate_bmi"
    const val CALORIES = "calculate_daily_calories"
    const val IDEAL_WEIGHT = "calculate_ideal_weight"
    const val PERCENTAGE = "calculate_percentage"
    const val DISCOUNT = "calculate_discount"
    const val GST = "calculate_gst"
    const val SPLIT_BILL = "split_bill"
    const val CONVERT_UNITS = "convert_units"
    const val AGE = "calculate_age"
    const val DATES = "calculate_dates"
    const val SIP = "calculate_sip"

    private val toolIds = mapOf(
        EMI to "emi",
        SIP to "sip",
        COMPOUND_INTEREST to "compound_interest",
        SIMPLE_INTEREST to "simple_interest",
        FIXED_DEPOSIT to "fixed_deposit",
        RECURRING_DEPOSIT to "recurring_deposit",
        BMI to "bmi",
        CALORIES to "calories",
        IDEAL_WEIGHT to "ideal_weight",
        PERCENTAGE to "percentage",
        DISCOUNT to "discount",
        GST to "gst",
        SPLIT_BILL to "split_bill",
        CONVERT_UNITS to "unit_converter",
        AGE to "age",
        DATES to "date_calc",
    )

    val all: Set<String> get() = toolIds.keys

    fun toolIdFor(name: String): String? = toolIds[name]
}
