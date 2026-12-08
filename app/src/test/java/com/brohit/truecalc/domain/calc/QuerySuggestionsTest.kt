package com.brohit.truecalc.domain.calc

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class QuerySuggestionsTest {

    private fun queries(q: String) = QuerySuggestions.suggest(q).map { it.query }

    @Test
    fun questionFillerIsIgnored() {
        assertEquals("5", QuickAnswers.answer("What is 5% of 100?")!!.answer)
        assertEquals("5% of 100", QuickAnswers.normalize("what's 5% of 100 ="))
        assertEquals("₹22,493.15/month", QuickAnswers.answer("calculate emi 25l 9% 20y")!!.answer)
        assertEquals("unit_converter", QuickAnswers.answer("convert 5 km to mi")!!.toolId)
    }

    @Test
    fun bareNumber_offersPercentGstAndConversions() {
        val s = queries("2500")
        assertEquals(listOf("18% of 2500", "2500 + 18% gst", "2500 incl 18% gst", "2500 km to mi"), s)
    }

    @Test
    fun largeNumberOrLakh_offersEmi() {
        assertTrue("emi 30l 9% 20y" in queries("30l"))
        assertEquals("emi 5000000 9% 20y", queries("5000000").first())
    }

    @Test
    fun percent_offersOfAndGst() {
        assertEquals(listOf("5% of 1000", "1000 + 5% gst", "emi 25l 5% 20y"), queries("5%"))
        assertTrue("5% of 1000" in queries("what is 5% of"))
    }

    @Test
    fun loanPrefix_isCompletedWithDefaults() {
        assertEquals("emi 25l 9% 20y", queries("emi").first())
        assertEquals("emi 40l 9% 20y", queries("emi 40l").first())
        assertEquals("emi 40l 8.5% 20y", queries("home loan 40l 8.5%").first())
    }

    @Test
    fun numberWithUnit_offersTargets() {
        assertEquals(listOf("5 km to mi", "5 km to m"), queries("5 km"))
        assertEquals(listOf("70 kg to lb", "70 kg to g"), queries("70 kg"))
    }

    @Test
    fun everySuggestionHasAnAnswer() {
        listOf("2500", "5%", "emi", "5 km", "100 f", "1", "gst", "12").forEach { q ->
            QuerySuggestions.suggest(q).forEach { assertTrue(it.answer.answer.isNotBlank()) }
        }
        assertTrue(QuerySuggestions.examples.all { QuickAnswers.answer(it) != null })
        QuerySuggestions.askExamples.forEach { q ->
            assertEquals(q, 1, com.brohit.truecalc.domain.calc.ask.Assistant.answers(q).size)
        }
    }
}
