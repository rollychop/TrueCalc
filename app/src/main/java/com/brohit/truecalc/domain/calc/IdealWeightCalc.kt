package com.brohit.truecalc.domain.calc

/** Devine ideal body weight, extracted verbatim from `IdealWeightCalculatorViewModel`. */
object IdealWeightCalc {

    private const val CM_PER_INCH = 2.54
    private const val BASE_HEIGHT_INCHES = 60.0 // 5 ft

    /** 50 kg (men) / 45.5 kg (women) + 2.3 kg per inch over 5 ft; heights under 5 ft get the base. */
    fun calculate(heightCm: Double, gender: Gender): Double {
        val heightInches = heightCm / CM_PER_INCH
        val extraInches = (heightInches - BASE_HEIGHT_INCHES).coerceAtLeast(0.0)
        return if (gender == Gender.Male) {
            50.0 + (2.3 * extraInches)
        } else {
            45.5 + (2.3 * extraInches)
        }
    }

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

    /** Ideal weight (kg) by [formula]; heights under 5 ft get the base weight. */
    fun calculate(heightCm: Double, gender: Gender, formula: Formula): Double {
        val extraInches = (heightCm / CM_PER_INCH - BASE_HEIGHT_INCHES).coerceAtLeast(0.0)
        return if (gender == Gender.Male) {
            formula.maleBase + formula.malePerInch * extraInches
        } else {
            formula.femaleBase + formula.femalePerInch * extraInches
        }
    }

    /** Every [Formula] for a height, in declaration order. */
    fun compare(heightCm: Double, gender: Gender): List<Pair<Formula, Double>> =
        Formula.entries.map { it to calculate(heightCm, gender, it) }

    /** Text-field entry point; null if height doesn't parse. */
    fun calculate(height: String, gender: Gender): Double? =
        height.toDoubleOrNull()?.let { calculate(it, gender) }
}
