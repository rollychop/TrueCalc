package com.brohit.truecalc.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ToolLinkTest {

    @Test
    fun build_thenParse_roundTripsInputs() {
        val inputs = mapOf("principal" to "500000", "rate" to "8.5", "term" to "5", "isTermInYears" to "true")
        val link = ToolLink.build("emi", inputs)
        assertEquals(
            "https://truecalc.klabs.in/t/emi?principal=500000&rate=8.5&term=5&isTermInYears=true&v=1",
            link,
        )
        assertEquals(ToolLink.Target("emi", inputs), ToolLink.parse(link))
    }

    @Test
    fun build_encodesSpecialCharacters() {
        val inputs = mapOf("expression" to "sin(30)+2×3 & 1/2")
        val parsed = ToolLink.parse(ToolLink.build("calculator", inputs))
        assertEquals(inputs, parsed?.inputs)
    }

    @Test
    fun build_dropsEmptyValues() {
        val link = ToolLink.build("gst", mapOf("amount" to "100", "note" to ""))
        assertEquals(mapOf("amount" to "100"), ToolLink.parse(link)?.inputs)
    }

    @Test
    fun parse_acceptsTrailingSlashAndNoQuery() {
        assertEquals(ToolLink.Target("bmi", emptyMap()), ToolLink.parse("https://truecalc.klabs.in/t/bmi/"))
    }

    @Test
    fun parse_rejectsOtherHostsPathsAndSchemes() {
        assertNull(ToolLink.parse("https://evil.example/t/emi?rate=1"))
        assertNull(ToolLink.parse("https://truecalc.klabs.in/"))
        assertNull(ToolLink.parse("https://truecalc.klabs.in/x/emi"))
        assertNull(ToolLink.parse("javascript://truecalc.klabs.in/t/emi"))
        assertNull(ToolLink.parse("https://truecalc.klabs.in/t/../etc"))
        assertNull(ToolLink.parse("not a link"))
        assertNull(ToolLink.parse("https://truecalc.klabs.in/t/emi?rate=%E"))
    }

    @Test
    fun parse_dropsOversizedValues() {
        val long = "9".repeat(500)
        val parsed = ToolLink.parse("https://truecalc.klabs.in/t/emi?rate=8&principal=$long&term=5")
        assertEquals(mapOf("rate" to "8", "term" to "5"), parsed?.inputs)
    }
}
