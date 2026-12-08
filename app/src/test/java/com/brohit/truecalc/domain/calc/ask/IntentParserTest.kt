package com.brohit.truecalc.domain.calc.ask

import com.brohit.truecalc.core.QueryNormalizer
import com.brohit.truecalc.ui.tools.ToolRegistry
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class IntentParserTest {

    private val today = LocalDate.of(2026, 12, 8)

    private fun one(query: String): ToolCall {
        val calls = IntentParser.parse(query, today)
        assertEquals("one call for '$query': $calls", 1, calls.size)
        return calls[0]
    }

    private fun refused(query: String) =
        assertTrue("expected no answer for '$query'", IntentParser.parse(query, today).isEmpty())

    @Test
    fun normalizer_matchesSpikeReference() {
        assertEquals("emi 2500000 at 8.5%", QueryNormalizer.normalize("emi 25 lakh at 8.5%"))
        assertEquals("200000 rs", QueryNormalizer.normalize("2,00,000 rs"))
        assertEquals("12000000", QueryNormalizer.normalize("1.2 crore"))
        assertEquals("500000 40000", QueryNormalizer.normalize("5L 40k"))
        assertEquals("175.3 cm", QueryNormalizer.normalize("5 ft 9 in"))
        assertEquals("75000", QueryNormalizer.normalize("₹75,000"))
        // Not "1" + "0 ft".
        assertEquals("10 ft", QueryNormalizer.normalize("10 ft"))
    }

    @Test
    fun conversionsSeeTheRawText() {
        // "5 l" is litres here, not 5 lakh.
        assertEquals("l", one("5 l to ml").arguments["from_unit"])
        assertEquals("k", one("300 k to c").arguments["from_unit"])
    }

    @Test
    fun refusesWhenItWouldHaveToGuess() {
        refused("emi 25 lakh 9%") // no tenure
        refused("emi 25 lakh 20 years") // no rate
        refused("fd or rd 1 lakh 7% 5 years") // two tools
        refused("emi 25 lakh 9% 8% 20 years") // two rates
        refused("emi 25 lakh 9% 20 years 3 months") // two durations
        refused("fd 1 lakh 7% 5 years 42") // an unexplained number
        refused("simple interest 1 lakh 7% compounded monthly 5 years")
        refused("5 lakh par 9% byaj") // interest, not 9% of 5 lakh
        refused("2950 excluding 18% gst") // add or remove? ambiguous
        refused("calories 70 kg 172 cm") // no age
        refused("bmi 80 kg")
        refused("how old am i")
        refused("days between 2026-01-01")
        refused("convert 100 usd to inr")
        refused("which mutual fund is best")
    }

    @Test
    fun loanWordsGiveWayToASpecificTool() {
        assertEquals(ToolNames.SIMPLE_INTEREST, one("simple interest on a loan of 50000 at 10% for 2 years").name)
        assertEquals(ToolNames.RECURRING_DEPOSIT, one("rd installment 5000 7% 3 years").name)
    }

    @Test
    fun datesRelativeToToday() {
        val call = one("45 days from today")
        assertEquals(mapOf("mode" to "add", "start_date" to "2026-12-08", "amount" to "45", "unit" to "days"), call.arguments)
        assertEquals("true", one("10 days ago").arguments["subtract"])
    }

    @Test
    fun answersOpenTheirTool_withRestorationKeys() {
        val queries = mapOf(
            "emi 25 lakh 8.5% 20 years" to setOf("principal", "rate", "term", "isTermInYears"),
            "5000 monthly sip 15 saal 12% 10% step up" to setOf("mode", "amount", "rate", "years", "stepUp"),
            "home loan 25 lakh 9% 20 years prepay 2 lakh after 1 year" to
                setOf("principal", "rate", "term", "isTermInYears", "prepayOnce", "prepayOnceMonth"),
            "ci 1 lakh 7% 5 years quarterly" to setOf("principal", "rate", "time", "isTimeInYears", "frequency"),
            "simple interest 1 lakh 7% 5 years" to setOf("principal", "rate", "time", "isTimeInYears"),
            "fd 2 lakh 7% 5 yrs" to setOf("principal", "rate", "time", "isTimeInYears", "frequency"),
            "rd 5000 per month 7% 5 years" to setOf("principal", "rate", "time", "isTimeInYears", "interval"),
            "bmi 72kg 175cm" to setOf("weight", "height"),
            "calories 28 years male 70 kg 172 cm" to setOf("age", "gender", "activity", "height", "weight"),
            "ideal weight 170 cm female" to setOf("height", "gender"),
            "2500 ka 18%" to setOf("mode", "first", "second", "direction"),
            "mrp 1999 30% off" to setOf("price", "discount", "secondDiscount", "flatOff"),
            "add 18% gst to 5000" to setOf("mode", "amount", "rate"),
            "split 2400 between 4 people" to setOf("bill", "people", "tip", "roundUp"),
            "5 km in miles" to setOf("category", "from", "to", "value"),
            "how old am i if born on 1990-05-15" to setOf("dob"),
            "days between 2026-01-01 and 2026-03-31" to setOf("mode", "start", "end", "includeEnd"),
        )
        for ((query, keys) in queries) {
            val answer = one(query).toQuickAnswer(today)
            assertNotNull("answer for '$query'", answer)
            answer!!
            assertNotNull("tool ${answer.toolId}", ToolRegistry.byId(answer.toolId))
            assertEquals(query, keys, answer.inputs.keys)
            assertTrue(query, answer.answer.isNotBlank() && answer.understood.isNotEmpty())
        }
    }

    @Test
    fun answerValues() {
        assertEquals("₹21,695.58/month", one("EMI for 25 lakh at 8.5% for 20 years").toQuickAnswer(today)!!.answer)
        assertEquals("450", one("2500 ka 18%").toQuickAnswer(today)!!.answer)
        assertEquals("₹5,900", one("add 18% gst to 5000").toQuickAnswer(today)!!.answer)
        assertEquals("₹660 each", one("split 2400 between 4 people with 10% tip").toQuickAnswer(today)!!.answer)
        assertEquals("89 days", one("days between 2026-01-01 and 2026-03-31").toQuickAnswer(today)!!.answer)
    }

    @Test
    fun multipleQuestionsInOne() {
        val answers = Assistant.answers("emi for 30 lakh at 8.4% for 20 years and also FD 1 lakh 7% 1 year", today)
        assertEquals(listOf("emi", "fixed_deposit"), answers.map { it.toolId })
    }

    @Test
    fun arithmeticStillAnswers() {
        assertEquals("87", Assistant.answers("12*7+3", today).single().answer)
    }

    @Test
    fun toolNamesMatchRegistry() {
        val tools = Json.parseToJsonElement(
            javaClass.classLoader!!.getResource("smart-assistant/tools.json")!!.readText(),
        )
        for (name in ToolNames.all) assertNotNull(name, ToolRegistry.byId(ToolNames.toolIdFor(name)!!))
        assertTrue(tools.toString().contains("calculate_emi"))
        assertEquals("calculate_emi", (tools as kotlinx.serialization.json.JsonArray)[0].jsonObject["name"]!!.jsonPrimitive.content)
    }
}
