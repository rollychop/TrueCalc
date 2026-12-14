package com.brohit.truecalc.domain.calc

import com.brohit.truecalc.domain.calc.ask.AskLabels
import com.brohit.truecalc.domain.calc.ask.AskText
import com.brohit.truecalc.domain.calc.ask.EnglishAskLabels
import com.brohit.truecalc.domain.calc.ask.IntentParser
import com.brohit.truecalc.domain.calc.ask.toQuickAnswer

/**
 * An instant answer for a search query, plus the tool and inputs that reproduce it (the same keys
 * the tool stores in `restorationJson`), so tapping it opens the tool already filled in.
 */
data class QuickAnswer(
    val toolId: String,
    val inputs: Map<String, String>,
    /** The question as understood, e.g. "18% of 2,500". */
    val question: String,
    /** The answer, e.g. "450". */
    val answer: String,
    /** The inputs as understood, label to value ("Amount" to "₹25,00,000"), for the Ask card. */
    val understood: List<Pair<String, String>> = emptyList(),
)

/**
 * Instant answers for the search box. Plain arithmetic (`12*7+3`, `(4+5)/3`) is answered here;
 * everything else (`18% of 2500`, `2500 + 18% gst`, `5 km to mi`, `emi 25l 9% 20y`) goes through
 * [IntentParser], which refuses rather than guesses.
 */
object QuickAnswers {

    private val conversion = Regex("""^(-?\d+(?:\.\d+)?)\s*([a-z°²³/ ()]+?)\s+(?:to|in|into|=|as)\s+([a-z°²³/ ()]+)$""")
    private val arithmetic = Regex("""^[\d\s.+\-−*/×÷()^%]+$""")
    private val hasOperatorBetweenNumbers = Regex("""\d\s*[)]*\s*[+\-−*/×÷^]\s*[(]*\s*\d""")

    fun answer(query: String): QuickAnswer? {
        arithmetic(query)?.let { return it }
        return IntentParser.parse(query).singleOrNull()?.toQuickAnswer()
    }

    /** Leading question words people type before the maths ("what is 5% of 100?"). */
    private val filler = Regex("""^(?:what(?:'s| is)|whats|how much is|calculate|calc|find|convert|compute|tell me)\s+""")

    /** Lower-cased, commas and question filler removed, single spaces: "What is 5% of 1,000?" → "5% of 1000". */
    fun normalize(query: String): String {
        var q = query.trim().lowercase().replace(",", "").replace(Regex("\\s+"), " ")
        q = q.trimEnd('?', '=', '.', ' ').replace(filler, "").removePrefix("the ").trim()
        return q
    }

    /** A whole-query unit conversion such as `5 km to mi`, matched on [normalize]d text. */
    internal data class Conversion(
        val valueText: String,
        val category: UnitCategory,
        val from: MeasureUnit,
        val to: MeasureUnit,
    )

    /** The conversion [q] (already [normalize]d) asks for, or null. Both units must share a category. */
    internal fun matchConversion(q: String): Conversion? {
        val m = conversion.matchEntire(q) ?: return null
        val (valueText, fromText, toText) = m.destructured
        valueText.toDoubleOrNull() ?: return null
        for (category in UnitCategory.entries) {
            val from = unitFor(category, fromText) ?: continue
            val to = unitFor(category, toText) ?: continue
            return Conversion(valueText, category, from, to)
        }
        return null
    }

    internal fun conversionAnswer(c: Conversion, labels: AskLabels = EnglishAskLabels): QuickAnswer {
        val value = c.valueText.toDouble()
        val result = UnitConverter.convert(value, c.from, c.to)
        return QuickAnswer(
            toolId = "unit_converter",
            inputs = mapOf("category" to c.category.key, "from" to c.from.id, "to" to c.to.id, "value" to c.valueText),
            question = labels.text(AskText.CONV_Q, "${UnitConverter.format(value)} ${c.from.symbol}", c.to.name.substringBefore(" (").lowercase()),
            answer = "${UnitConverter.format(result)} ${c.to.symbol}",
            understood = listOf(
                labels.text(AskText.L_VALUE) to "${UnitConverter.format(value)} ${c.from.symbol}",
                labels.text(AskText.L_TO) to c.to.name,
            ),
        )
    }

    /** A pure arithmetic expression ("12*7+3", "what is (4+5)/3"), or null for anything with words. */
    fun arithmetic(query: String): QuickAnswer? {
        val q = normalize(query)
        if (q.isEmpty() || q.length > 60) return null
        if (!arithmetic.matches(q) || !hasOperatorBetweenNumbers.containsMatchIn(q)) return null
        val expression = q.replace(" ", "").replace('*', '×').replace('/', '÷').replace('-', '−')
        val result = ExpressionEvaluator.evaluate(expression) as? EvalResult.Success ?: return null
        return QuickAnswer(
            toolId = "calculator",
            inputs = mapOf("expression" to expression),
            question = expression,
            answer = result.formatted(grouping = true),
        )
    }

    /** Matches a unit by id, symbol or name (singular or plural), ignoring case. */
    private fun unitFor(category: UnitCategory, text: String): MeasureUnit? {
        val t = text.trim().lowercase().removeSuffix(".")
        if (t.isEmpty()) return null
        return category.units.firstOrNull { unit ->
            val name = unit.name.substringBefore(" (").lowercase()
            val aliases = buildSet {
                add(unit.id.lowercase()); add(unit.symbol.lowercase()); add(name); add(name + "s")
                add(unit.symbol.lowercase().removePrefix("°"))
                addAll(EXTRA_ALIASES[unit.id].orEmpty())
                if (name == "foot") add("feet")
                if (name == "inch") add("inches")
            }
            t in aliases
        }
    }

    private val EXTRA_ALIASES: Map<String, Set<String>> = mapOf(
        "lb" to setOf("lbs", "pounds"),
        "kmph" to setOf("kmh", "kph", "km/hr"),
        "mps" to setOf("m/sec"),
        "mi" to setOf("miles"),
        "l" to setOf("ltr", "litres", "liter", "liters"),
        "ml" to setOf("millilitres", "milliliter", "milliliters"),
        "m" to setOf("meter", "meters", "metres"),
        "km" to setOf("kilometer", "kilometers", "kms"),
        "cm" to setOf("centimeter", "centimeters"),
        "mm" to setOf("millimeter", "millimeters"),
        "c" to setOf("celsius", "centigrade", "°c"),
        "f" to setOf("fahrenheit", "°f"),
        "kg" to setOf("kgs", "kilo", "kilos"),
        "g" to setOf("gm", "gms", "grams"),
        "ft2" to setOf("sqft", "sq ft", "square feet"),
        "m2" to setOf("sqm", "sq m", "square meter", "square meters"),
        "h" to setOf("hr", "hrs", "hours"),
        "min" to setOf("mins", "minutes"),
        "s" to setOf("sec", "secs", "seconds"),
        "day" to setOf("days"),
        "gal" to setOf("gallon", "gallons"),
    )
}
