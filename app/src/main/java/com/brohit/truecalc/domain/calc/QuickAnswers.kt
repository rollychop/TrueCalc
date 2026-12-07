package com.brohit.truecalc.domain.calc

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
)

/**
 * Recognises a few common query shapes:
 * - `18% of 2500` → Percentage
 * - `2500 + 18% gst`, `2950 incl 18% gst`, `18% gst on 2500` → GST
 * - `5 km to mi`, `100 f in c`, `2 gb to mb` → Unit converter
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
        val q = query.trim().lowercase().replace(",", "").replace(Regex("\\s+"), " ")
        if (q.isEmpty() || q.length > 60) return null
        return percent(q) ?: gst(q) ?: convert(q) ?: arithmetic(q)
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

    private fun convert(q: String): QuickAnswer? {
        val m = conversion.matchEntire(q) ?: return null
        val (valueText, fromText, toText) = m.destructured
        val value = valueText.toDoubleOrNull() ?: return null
        for (category in UnitCategory.entries) {
            val from = unitFor(category, fromText) ?: continue
            val to = unitFor(category, toText) ?: continue
            val result = UnitConverter.convert(value, from, to)
            return QuickAnswer(
                toolId = "unit_converter",
                inputs = mapOf("category" to category.key, "from" to from.id, "to" to to.id, "value" to valueText),
                question = "${UnitConverter.format(value)} ${from.symbol} in ${to.name.substringBefore(" (").lowercase()}",
                answer = "${UnitConverter.format(result)} ${to.symbol}",
            )
        }
        return null
    }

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
