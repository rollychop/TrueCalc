package com.brohit.truecalc.domain.calc.ask

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.doubleOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import java.time.LocalDate
import kotlin.math.abs
import kotlin.math.max

/**
 * Scores [IntentParser] on the labelled queries in `docs/smart-assistant/` (copied to
 * `src/test/resources/smart-assistant/`), with the same rules as `score()` in `spike.py`:
 * tool names must match in order; every argument with an expected value or a schema default
 * must match (numbers within max(0.5, 0.5%)), and omitted arguments fall back to the default.
 */
class IntentParserAccuracyTest {

    private val today = LocalDate.of(2026, 12, 8)

    private data class Case(val query: String, val expected: List<Pair<String, Map<String, JsonElement>>>)

    private data class Score(val total: Int, val passed: Int, val wrongTool: List<String>, val refusals: Int, val refusalsOk: Int)

    @Test
    fun testQueries_atLeast90Percent_noWrongTool() {
        val score = score("test_queries.jsonl")
        assertTrue("wrong tool: ${score.wrongTool}", score.wrongTool.isEmpty())
        assertEquals("every refusal case refused", score.refusals, score.refusalsOk)
        assertTrue("accuracy ${score.passed}/${score.total}", score.passed >= 0.9 * score.total)
    }

    @Test
    fun hinglishAndShorthandQueries_atLeast90Percent_noWrongTool() {
        val score = score("test_queries_hinglish.jsonl")
        assertTrue("wrong tool: ${score.wrongTool}", score.wrongTool.isEmpty())
        assertEquals("every refusal case refused", score.refusals, score.refusalsOk)
        assertTrue("accuracy ${score.passed}/${score.total}", score.passed >= 0.9 * score.total)
    }

    /** The copies in test resources must match docs/smart-assistant (the source of truth). */
    @Test
    fun resourcesMatchDocs() {
        val docs = listOf(File("../docs/smart-assistant"), File("docs/smart-assistant")).firstOrNull { it.isDirectory }
            ?: return
        for (name in listOf("tools.json", "test_queries.jsonl", "test_queries_hinglish.jsonl")) {
            val docFile = File(docs, name)
            if (!docFile.exists()) continue
            assertEquals("$name is out of sync; copy it into app/src/test/resources/smart-assistant/", docFile.readText().trim(), resource(name).trim())
        }
    }

    @Test
    fun everyToolInToolsJsonIsKnown() {
        val names = Json.parseToJsonElement(resource("tools.json")).jsonArray.map { it.jsonObject["name"]!!.jsonPrimitive.content }.toSet()
        assertEquals(names, ToolNames.all)
    }

    private fun resource(name: String): String =
        javaClass.classLoader!!.getResource("smart-assistant/$name")!!.readText(Charsets.UTF_8)

    private fun defaults(): Map<String, Map<String, JsonElement?>> =
        Json.parseToJsonElement(resource("tools.json")).jsonArray.associate { tool ->
            val o = tool.jsonObject
            val props = o["parameters"]!!.jsonObject["properties"]!!.jsonObject
            o["name"]!!.jsonPrimitive.content to props.mapValues { (_, v) -> v.jsonObject["default"] }
        }

    private fun cases(file: String): List<Case> = resource(file).lines().filter { it.isNotBlank() }.map { line ->
        val o = Json.parseToJsonElement(line).jsonObject
        Case(
            query = o["query"]!!.jsonPrimitive.content,
            expected = (o["expected"] as JsonArray).map { call ->
                call.jsonObject["name"]!!.jsonPrimitive.content to call.jsonObject["arguments"]!!.jsonObject.toMap()
            },
        )
    }

    private fun same(expected: JsonElement, actual: String): Boolean {
        val p = expected as? JsonPrimitive ?: return false
        if (!p.isString && p.booleanOrNull == null) {
            val want = p.doubleOrNull ?: return false
            val got = actual.toDoubleOrNull() ?: return false
            return abs(got - want) <= max(0.5, abs(want) * 0.005)
        }
        return p.content.trim().equals(actual.trim(), ignoreCase = true)
    }

    private fun score(file: String): Score {
        val defaults = defaults()
        var passed = 0
        var refusals = 0
        var refusalsOk = 0
        val wrongTool = mutableListOf<String>()
        val report = StringBuilder()
        val cases = cases(file)
        for (case in cases) {
            val actual = IntentParser.parse(case.query, today)
            if (case.expected.isEmpty()) refusals++
            val (ok, reason) = check(case, actual, defaults)
            if (ok) passed++
            if (case.expected.isEmpty() && actual.isEmpty()) refusalsOk++
            // A wrong tool is an answer naming a different tool; refusing (empty) is not.
            if (actual.isNotEmpty() && actual.map { it.name } != case.expected.map { it.first }) wrongTool += case.query
            if (!ok) report.append("[FAIL] ${case.query}\n       $reason\n       got: $actual\n")
        }
        println("---- $file: $passed/${cases.size} = ${"%.1f".format(100.0 * passed / cases.size)}%, " +
            "wrong tool ${wrongTool.size}, refusals $refusalsOk/$refusals")
        print(report)
        return Score(cases.size, passed, wrongTool, refusals, refusalsOk)
    }

    private fun check(
        case: Case,
        actual: List<ToolCall>,
        defaults: Map<String, Map<String, JsonElement?>>,
    ): Pair<Boolean, String> {
        if (case.expected.map { it.first } != actual.map { it.name }) return false to "tool"
        for ((exp, act) in case.expected.zip(actual)) {
            val (name, args) = exp
            for ((key, default) in defaults[name].orEmpty()) {
                val want = args[key] ?: default ?: continue
                val got = act.arguments[key] ?: (default as? JsonPrimitive)?.content ?: return false to "arg $key: want $want got null"
                if (!same(want, got)) return false to "arg $key: want $want got $got"
            }
        }
        return true to ""
    }

    private fun JsonObject.toMap(): Map<String, JsonElement> = entries.associate { it.key to it.value }
}
