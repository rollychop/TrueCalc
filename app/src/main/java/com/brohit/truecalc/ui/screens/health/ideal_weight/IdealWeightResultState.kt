package com.brohit.truecalc.ui.screens.health.ideal_weight

data class IdealWeightResultState(
    /**
     * Ideal weight in kg with one decimal ("74.9"), or the healthy BMI weight range
     * ("36.3 – 48.8") when [belowFormulaRange]; empty when there is no result.
     */
    val idealWeight: String = "",
    /** Text for the Share action; null until there is a valid result. */
    val shareText: String? = null,
    /** Formula name to formatted kg ("74.99"), for the comparison table. */
    val formulas: List<Pair<String, String>> = emptyList(),
    /** Weight range for a healthy BMI at this height, e.g. "59.9 – 80.7"; null when unknown. */
    val healthyRange: String? = null,
    /** Height is under 5 ft, where the formulas stop, so [idealWeight] is the healthy BMI range. */
    val belowFormulaRange: Boolean = false,
)
