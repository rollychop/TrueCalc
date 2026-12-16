package com.brohit.truecalc.domain.calc

/**
 * Ideal body weight formulas (Devine and others). They are defined from 5 ft (152.4 cm) up: below
 * that they give no result, and callers show the healthy BMI weight range instead (#17).
 */
object IdealWeightCalc {

    private const val CM_PER_INCH = 2.54
    private const val BASE_HEIGHT_INCHES = 60.0 // 5 ft

    /** Shortest height the formulas apply to: 5 ft. */
    const val MIN_FORMULA_HEIGHT_CM = BASE_HEIGHT_INCHES * CM_PER_INCH

    /** Heights outside this range (cm) are treated as typing mistakes and give no result at all. */
    val VALID_HEIGHT_CM = 100.0..250.0

    /** True when [heightCm] is a plausible adult height but under 5 ft, where the formulas stop. */
    fun isBelowFormulaRange(heightCm: Double): Boolean =
        heightCm in VALID_HEIGHT_CM && heightCm < MIN_FORMULA_HEIGHT_CM

    /**
     * Devine: 50 kg (men) / 45.5 kg (women) + 2.3 kg per inch over 5 ft. Null under 5 ft or for an
     * implausible height.
     */
    fun calculate(heightCm: Double, gender: Gender): Double? =
        calculate(heightCm, gender, Formula.Devine)

    /** Base kg at 5 ft and kg per inch over 5 ft, for men and women. */
    enum class Formula(
        val label: String,
        val maleBase: Double,
        val malePerInch: Double,
        val femaleBase: Double,
        val femalePerInch: Double,
    ) {
        Devine("Devine (1974)", 50.0, 2.3, 45.5, 2.3),
        Robinson("Robinson (1983)", 52.0, 1.9, 49.0, 1.7),
        Miller("Miller (1983)", 56.2, 1.41, 53.1, 1.36),
        Hamwi("Hamwi (1964)", 48.0, 2.7, 45.5, 2.2),
    }

    /** Ideal weight (kg) by [formula]; null under 5 ft or for an implausible height. */
    fun calculate(heightCm: Double, gender: Gender, formula: Formula): Double? {
        if (heightCm !in VALID_HEIGHT_CM || heightCm < MIN_FORMULA_HEIGHT_CM) return null
        val extraInches = heightCm / CM_PER_INCH - BASE_HEIGHT_INCHES
        return if (gender == Gender.Male) {
            formula.maleBase + formula.malePerInch * extraInches
        } else {
            formula.femaleBase + formula.femalePerInch * extraInches
        }
    }

    /** Every [Formula] for a height, in declaration order; empty where the formulas don't apply. */
    fun compare(heightCm: Double, gender: Gender): List<Pair<Formula, Double>> =
        Formula.entries.mapNotNull { formula -> calculate(heightCm, gender, formula)?.let { formula to it } }

    /** Text-field entry point; null if height doesn't parse or the formulas don't apply. */
    fun calculate(height: String, gender: Gender): Double? =
        height.toDoubleOrNull()?.let { calculate(it, gender) }
}
