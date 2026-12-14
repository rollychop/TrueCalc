package com.brohit.truecalc.domain.calc

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class QuickAnswersTest {

    @Test
    fun percentOf() {
        val a = QuickAnswers.answer("18% of 2,500")!!
        assertEquals("percentage", a.toolId)
        assertEquals("450", a.answer)
        assertEquals("percent_of", a.inputs["mode"])
        assertEquals("18", a.inputs["first"])
        assertEquals("2500", a.inputs["second"])
    }

    @Test
    fun gstAddAndRemove() {
        val add = QuickAnswers.answer("2500 + 18% GST")!!
        assertEquals("gst", add.toolId)
        assertEquals("₹2,950", add.answer)
        assertEquals("add", add.inputs["mode"])

        val on = QuickAnswers.answer("18% gst on 2500")!!
        assertEquals("₹2,950", on.answer)

        val remove = QuickAnswers.answer("2950 incl 18% gst")!!
        assertEquals("remove", remove.inputs["mode"])
        assertEquals("₹2,500 before GST", remove.answer)
    }

    @Test
    fun unitConversion() {
        val km = QuickAnswers.answer("5 km to mi")!!
        assertEquals("unit_converter", km.toolId)
        assertEquals(mapOf("category" to "length", "from" to "km", "to" to "mi", "value" to "5"), km.inputs)
        assertEquals("3.1068560 mi".substring(0, 4), km.answer.substring(0, 4))

        val temp = QuickAnswers.answer("100 F in celsius")!!
        assertEquals("temperature", temp.inputs["category"])
        assertEquals("37.777778 °C", temp.answer)

        assertEquals("lb", QuickAnswers.answer("70 kg in lbs")!!.inputs["to"])
        assertEquals("GB", QuickAnswers.answer("2 gb to mb")!!.inputs["from"])
    }

    @Test
    fun emi() {
        val a = QuickAnswers.answer("emi 25l 9% 20y")!!
        assertEquals("emi", a.toolId)
        assertEquals(
            mapOf("principal" to "2500000", "rate" to "9", "term" to "20", "isTermInYears" to "true"),
            a.inputs,
        )
        assertEquals("₹22,493.15/month", a.answer)

        val months = QuickAnswers.answer("Loan 5 lakh at 8.5% for 36 months")!!
        assertEquals(mapOf("principal" to "500000", "rate" to "8.5", "term" to "36", "isTermInYears" to "false"), months.inputs)

        assertEquals("10000000", QuickAnswers.answer("home loan 1 cr 8.4% 30 years")!!.inputs["principal"])
        assertEquals("250000", QuickAnswers.answer("emi 250k 12% 2 yrs")!!.inputs["principal"])
    }

    @Test
    fun emi_needsAmountRateAndTerm() {
        assertNull(QuickAnswers.answer("emi 25l 9%"))
        assertNull(QuickAnswers.answer("emi 9% 20y"))
        assertNull(QuickAnswers.answer("25l 9% 20y"))
    }

    @Test
    fun arithmetic() {
        val a = QuickAnswers.answer("12*7+3")!!
        assertEquals("calculator", a.toolId)
        assertEquals("87", a.answer)
        assertEquals("12×7+3", a.inputs["expression"])
        assertEquals("3", QuickAnswers.answer("(4+5)/3")!!.answer)
    }

    @Test
    fun arithmeticOnlyAnswersExpressions() {
        assertEquals("87", QuickAnswers.arithmetic("what is 12*7+3?")!!.answer)
        assertNull(QuickAnswers.arithmetic("emi 25l 9% 20y"))
        assertNull(QuickAnswers.arithmetic("18% of 2500"))
        assertNull(QuickAnswers.arithmetic("2500"))
    }

    /** #44: words around a loan the parser can't read (down payment, a second tenure) mean no answer. */
    @Test
    fun loanWithUnreadWordsHasNoAnswer() {
        assertNull(QuickAnswers.answer("emi 30 lakh 8.5% 20 years 5 lakh down payment"))
        assertNull(QuickAnswers.answer("emi 5 lakh 10% 2 years 6 months"))
        assertNull(QuickAnswers.answer("loan 10 lakh 9% 5 years 2% processing fee"))
    }

    @Test
    fun plainWordsAndNumbersHaveNoAnswer() {
        assertNull(QuickAnswers.answer("loan"))
        assertNull(QuickAnswers.answer("2500"))
        assertNull(QuickAnswers.answer("5 apples to oranges"))
        assertNull(QuickAnswers.answer("5 km to kg"))
        assertNull(QuickAnswers.answer(""))
    }
}
