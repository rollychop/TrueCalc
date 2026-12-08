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
 * Recognises a few common query shapes:
 * - `18% of 2500` → Percentage
 * - `2500 + 18% gst`, `2950 incl 18% gst`, `18% gst on 2500` → GST
 * - `5 km to mi`, `100 f in c`, `2 gb to mb` → Unit converter
 * - `emi 25l 9% 20y`, `loan 5 lakh at 8.5% for 36 months` → EMI
 * - `12*7+3`, `(4+5)/3` → Calculator
 */
object QuickAnswers {

    private const val NUM = """(\d+(?:\.\d+)?)"""

    private val percentOf = Regex("""^$NUM\s*%\s*of\s*$NUM$""")
    private val gstAdd = Regex("""^$NUM\s*(?:\+|plus|with|add|and)?\s*$NUM\s*%\s*gst$""")
    private val gstOn = Regex("""^$NUM\s*%\s*gst\s*(?:on|for)?\s*$NUM$""")
    private val gstRemove = Regex("""^$NUM\s*(?:-|−|minus|remove|less|incl\.?|inclusive|including|excluding|excl\.?|without)\s*$NUM\s*%\s*gst$""")
    private val conversion = Regex("""^(-?\d+(?:\.\d+)?)\s*([a-z°²³/ ()]+?)\s+(?:to|in|into|=|as)\s+([a-z°²³/ ()]+)$""")
    private val arithmetic = Regex("""^[\d\s.+\-−*/×÷()^%]+$""")
    private val hasOperatorBetweenNumbers = Regex("""\d\s*[)]*\s*[+\-−*/×÷^]\s*[(]*\s*\d""")

    fun answer(query: String): QuickAnswer? {
        val q = normalize(query)
        if (q.isEmpty()) return null
        if (q.length <= 60) {
            (percent(q) ?: gst(q) ?: emi(q) ?: convert(q) ?: arithmetic(q))?.let { return it }
        }
        // Everything else in plain words ("fd 2 lakh 7% 5 yrs", "bmi 72kg 175cm").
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

    private val emiWord = Regex("""\b(?:emi|loan|mortgage)\b""")
    private val emiRate = Regex("""(\d+(?:\.\d+)?)\s*(?:%|percent\b|pc\b)""")
    private val emiTerm = Regex("""(\d+(?:\.\d+)?)\s*(years?|yrs?|y|months?|mos?|m)\b""")
    private val emiAmount = Regex("""(\d+(?:\.\d+)?)\s*(crores?|cr|lakhs?|lacs?|l|k|thousand)?\b""")

    /** "emi 25l 9% 20y": an amount (with k / lakh / crore), a rate with %, and a term in years or months. */
    private fun emi(q: String): QuickAnswer? {
        if (!emiWord.containsMatchIn(q)) return null
        val rateMatch = emiRate.find(q) ?: return null
        val termMatch = emiTerm.findAll(q).firstOrNull { it.range.first != rateMatch.range.first } ?: return null
        val amountMatch = emiAmount.findAll(q).firstOrNull { m ->
            m.range.first != rateMatch.range.first && m.range.first != termMatch.range.first
        } ?: return null

        val multiplier = when (amountMatch.groupValues[2]) {
            "k", "thousand" -> 1e3
            "l", "lac", "lacs", "lakh", "lakhs" -> 1e5
            "cr", "crore", "crores" -> 1e7
            else -> 1.0
        }
        val principal = amountMatch.groupValues[1].toDouble() * multiplier
        val rate = rateMatch.groupValues[1]
        val termValue = termMatch.groupValues[1]
        val inYears = termMatch.groupValues[2].startsWith("y")
        if (principal <= 0.0 || (!inYears && termValue.contains('.'))) return null

        val principalText = java.math.BigDecimal.valueOf(principal).stripTrailingZeros().toPlainString()
        val result = EmiCalc.calculate(principalText, rate, termValue, inYears)
        if (result.monthlyPayment <= 0.0 || result.monthlyPayment.isNaN()) return null
        val termLabel = when {
            !inYears -> "$termValue months"
            termValue == "1" -> "1 year"
            else -> "$termValue years"
        }
        return QuickAnswer(
            toolId = "emi",
            inputs = mapOf(
                "principal" to principalText,
                "rate" to rate,
                "term" to termValue,
                "isTermInYears" to inYears.toString(),
            ),
            question = "EMI on ₹${CalcFormat.number(principal)} at $rate% for $termLabel",
            answer = "₹${CalcFormat.number(result.monthlyPayment)}/month",
        )
    }

    private fun percent(q: String): QuickAnswer? {
        val m = percentOf.matchEntire(q) ?: return null
        val (p, v) = m.destructured
        val result = PercentageCalc.percentOf(p.toDouble(), v.toDouble())
        return QuickAnswer(
            toolId = "percentage",
            inputs = mapOf("mode" to PercentageMode.PercentOf.key, "first" to p, "second" to v),
            question = "$p% of ${CalcFormat.number(v.toDouble())}",
            answer = CalcFormat.number(result),
        )
    }

    private fun gst(q: String): QuickAnswer? {
        val (amount, rate, mode) = gstAdd.matchEntire(q)?.destructured?.let { (a, r) -> Triple(a, r, GstMode.Add) }
            ?: gstOn.matchEntire(q)?.destructured?.let { (r, a) -> Triple(a, r, GstMode.Add) }
            ?: gstRemove.matchEntire(q)?.destructured?.let { (a, r) -> Triple(a, r, GstMode.Remove) }
            ?: return null
        val result = GstCalc.calculate(amount.toDouble(), rate.toDouble(), mode) ?: return null
        val shownAmount = CalcFormat.number(amount.toDouble())
        return QuickAnswer(
            toolId = "gst",
            inputs = mapOf("mode" to mode.key, "amount" to amount, "rate" to rate),
            question = when (mode) {
                GstMode.Add -> "₹$shownAmount + $rate% GST"
                GstMode.Remove -> "₹$shownAmount incl. $rate% GST"
            },
            answer = when (mode) {
                GstMode.Add -> "₹${CalcFormat.number(result.gross)}"
                GstMode.Remove -> "₹${CalcFormat.number(result.net)} before GST"
            },
        )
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

    private fun convert(q: String): QuickAnswer? = matchConversion(q)?.let(::conversionAnswer)

    private fun arithmetic(q: String): QuickAnswer? {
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
