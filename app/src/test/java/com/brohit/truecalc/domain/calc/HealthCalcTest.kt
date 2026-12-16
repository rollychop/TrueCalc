package com.brohit.truecalc.domain.calc

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class HealthCalcTest {

    @Test
    fun bmi_knownValue() {
        val result = BmiCalc.calculate(70.0, 175.0)!!
        assertEquals(70 / (1.75 * 1.75), result.bmi, 1e-9)
        assertEquals(22.857, result.bmi, 1e-3)
        assertEquals(BmiCategory.Normal, result.category)
        assertEquals("Normal weight", result.category.label)
    }

    @Test
    fun bmi_categoryThresholds_matchWho() {
        assertEquals(BmiCategory.Underweight, BmiCalc.categoryOf(18.49))
        assertEquals(BmiCategory.Normal, BmiCalc.categoryOf(18.5))
        assertEquals(BmiCategory.Normal, BmiCalc.categoryOf(24.9))
        assertEquals(BmiCategory.Normal, BmiCalc.categoryOf(24.99))
        assertEquals(BmiCategory.Overweight, BmiCalc.categoryOf(25.0))
        assertEquals(BmiCategory.Overweight, BmiCalc.categoryOf(29.9))
        assertEquals(BmiCategory.Overweight, BmiCalc.categoryOf(29.99))
        assertEquals(BmiCategory.Obesity, BmiCalc.categoryOf(30.0))
        // Issue #16 repro: 72 kg / 170 cm is 24.91, Normal; 86.5 kg / 170 cm is 29.93, Overweight.
        assertEquals(BmiCategory.Normal, BmiCalc.calculate(72.0, 170.0)!!.category)
        assertEquals(BmiCategory.Overweight, BmiCalc.calculate(86.5, 170.0)!!.category)
    }

    @Test
    fun bmi_invalidInput_returnsNull() {
        assertNull(BmiCalc.calculate("70", "0"))
        assertNull(BmiCalc.calculate("", "170"))
        assertNull(BmiCalc.calculate("70", ""))
    }

    @Test
    fun bmi_healthyWeightRange() {
        val range = BmiCalc.healthyWeightRange(175.0)!!
        assertEquals(18.5 * 1.75 * 1.75, range.start, 1e-9)
        assertEquals(24.9 * 1.75 * 1.75, range.endInclusive, 1e-9)
        assertEquals(BmiCategory.Normal, BmiCalc.calculate(range.start + 0.01, 175.0)!!.category)
        assertEquals(BmiCategory.Normal, BmiCalc.calculate(range.endInclusive - 0.01, 175.0)!!.category)
        assertNull(BmiCalc.healthyWeightRange(0.0))
    }

    @Test
    fun calorie_mifflinStJeor() {
        // Male: 10*70 + 6.25*175 - 5*30 + 5 = 1648.75
        val male = CalorieCalc.calculate(30, 70.0, 175.0, Gender.Male, ActivityLevel.Sedentary)
        assertEquals(1_648.75, male.bmr, 1e-9)
        assertEquals(1_978.5, male.calories, 1e-9)
        // Female: same minus 166
        val female = CalorieCalc.calculate("30", "70", "175", Gender.Female, ActivityLevel.ModeratelyActive)!!
        assertEquals(1_482.75, female.bmr, 1e-9)
        assertEquals(1_482.75 * 1.55, female.calories, 1e-9)
    }

    @Test
    fun calorie_invalidInput_returnsNull() {
        assertNull(CalorieCalc.calculate("30.5", "70", "175", Gender.Male, ActivityLevel.Sedentary))
        assertNull(CalorieCalc.calculate("30", "", "175", Gender.Male, ActivityLevel.Sedentary))
    }

    @Test
    fun labels_roundTripPersistedValues() {
        assertEquals(Gender.Male, Gender.fromLabel("Male"))
        assertEquals(Gender.Female, Gender.fromLabel("Female"))
        assertEquals(Gender.Female, Gender.fromLabel("anything"))
        ActivityLevel.entries.forEach { assertEquals(it, ActivityLevel.fromLabel(it.label)) }
        assertEquals(ActivityLevel.Sedentary, ActivityLevel.fromLabel("unknown"))
        assertEquals(listOf(1.2, 1.375, 1.55, 1.725, 1.9), ActivityLevel.entries.map { it.factor })
    }

    @Test
    fun idealWeight_devine() {
        // 180 cm = 70.866 in -> 10.866 in over 5 ft
        val expectedExtra = 180 / 2.54 - 60
        assertEquals(50 + 2.3 * expectedExtra, IdealWeightCalc.calculate(180.0, Gender.Male)!!, 1e-9)
        assertEquals(45.5 + 2.3 * expectedExtra, IdealWeightCalc.calculate(180.0, Gender.Female)!!, 1e-9)
        // Exactly 5 ft gives the base weight.
        assertEquals(50.0, IdealWeightCalc.calculate(152.4, Gender.Male)!!, 1e-9)
        assertNull(IdealWeightCalc.calculate("", Gender.Male))
    }

    @Test
    fun idealWeight_underFiveFeet_hasNoFormulaResult() {
        // Issue #17: these all used to give the 5 ft result.
        for (height in listOf(150.0, 140.0, 120.0)) {
            assertNull(IdealWeightCalc.calculate(height, Gender.Female))
            assertTrue(IdealWeightCalc.compare(height, Gender.Female).isEmpty())
            assertTrue(IdealWeightCalc.isBelowFormulaRange(height))
        }
        assertNull(IdealWeightCalc.calculate("150", Gender.Female))
        assertEquals(4, IdealWeightCalc.compare(160.0, Gender.Female).size)
        assertFalse(IdealWeightCalc.isBelowFormulaRange(160.0))
    }

    @Test
    fun idealWeight_implausibleHeight_hasNoResult() {
        for (height in listOf(0.0, 1.0, 99.0, 251.0, 1000.0)) {
            assertNull(IdealWeightCalc.calculate(height, Gender.Male))
            assertFalse(IdealWeightCalc.isBelowFormulaRange(height))
        }
    }
}
