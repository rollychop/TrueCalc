package com.brohit.truecalc.domain.calc

/** A query the user could run, with its precomputed answer. */
data class QuerySuggestion(val query: String, val answer: QuickAnswer)

/**
 * Completions for a half-typed query, so search teaches what it can do: type "2500" and it offers
 * "18% of 2500", "2500 + 18% gst"… each already answered. Only queries [QuickAnswers] can answer
 * are returned.
 */
object QuerySuggestions {

    /** Shown before anything is typed. */
    val examples: List<String> = listOf(
        "18% of 2500",
        "2500 + 18% gst",
        "emi 25l 9% 20y",
        "5 km to mi",
        "100 f in c",
        "12*7+3",
    )

    /** Plain-language questions for the "Ask" section, shown before anything is typed. */
    val askExamples: List<String> = listOf(
        "emi 25 lakh 8.5% 20 saal",
        "fd 2 lakh 7% 5 yrs",
        "2500 ka 18%",
        "bmi 72 kg 5 ft 9 in",
        "split 2400 between 4 with 10% tip",
        "90 days from today",
    )

    private const val MAX = 4
    private val NUM = """\d+(?:\.\d+)?"""
    private val bareNumber = Regex("""^($NUM)\s*(k|l|lakh|lakhs|lac|cr|crore)?$""")
    private val percentOnly = Regex("""^($NUM)\s*%$""")
    private val percentPartial = Regex("""^($NUM)\s*%\s*(o|of)?$""")
    private val numberWithWord = Regex("""^($NUM)\s*([a-z°²/]+(?: [a-z]+)?)$""")
    private val loanStart = Regex("""^(emi|loan|home loan|car loan|mortgage)\b(.*)$""")

    fun suggest(query: String): List<QuerySuggestion> {
        val q = QuickAnswers.normalize(query)
        if (q.isEmpty()) return emptyList()
        val candidates = buildList {
            bareNumber.matchEntire(q)?.let { m ->
                val n = m.groupValues[1]
                val unit = m.groupValues[2]
                // Loan-sized amounts (or ones typed in lakh / crore) are most likely an EMI question.
                val loanSized = unit.isNotEmpty() || n.toDouble() >= 100_000
                if (loanSized) add("emi $n$unit 9% 20y")
                if (unit.isEmpty()) {
                    add("18% of $n")
                    add("$n + 18% gst")
                    add("$n incl 18% gst")
                    add("$n km to mi")
                    add("$n kg to lb")
                }
            }
            (percentOnly.matchEntire(q) ?: percentPartial.matchEntire(q))?.let { m ->
                val p = m.groupValues[1]
                add("$p% of 1000")
                add("1000 + $p% gst")
                add("emi 25l $p% 20y")
            }
            loanStart.matchEntire(q)?.let { m ->
                val rest = m.groupValues[2].trim()
                add(completeLoan(rest))
            }
            numberWithWord.matchEntire(q)?.let { m ->
                val n = m.groupValues[1]
                val word = m.groupValues[2]
                defaultTargets(word).forEach { target -> add("$n $word to $target") }
            }
            if (q.endsWith(" gst") || q.endsWith("gst")) {
                Regex("""^($NUM)\s*(?:\+\s*)?gst$""").matchEntire(q)?.let { m ->
                    add("${m.groupValues[1]} + 18% gst"); add("${m.groupValues[1]} + 5% gst")
                }
            }
            // A finished query is already answered by the quick answer card; still offer examples
            // that start with what was typed, so a prefix like "emi" or "5 km" has options.
            examples.filter { it.startsWith(q) && it != q }.forEach { add(it) }
        }
        return candidates
            .distinct()
            .filter { it != q }
            .mapNotNull { s -> QuickAnswers.answer(s)?.let { QuerySuggestion(s, it) } }
            .take(MAX)
    }

    /** "emi", "emi 30l", "emi 30l 8.5%" → a full query with typical defaults for the missing parts. */
    private fun completeLoan(rest: String): String {
        val parts = rest.split(' ').filter { it.isNotBlank() }
        val amount = parts.firstOrNull { it.first().isDigit() && !it.endsWith("%") && !it.endsWith("y") } ?: "25l"
        val rate = parts.firstOrNull { it.endsWith("%") } ?: "9%"
        val term = parts.firstOrNull { it.first().isDigit() && (it.endsWith("y") || it.endsWith("m")) && it != amount } ?: "20y"
        return "emi $amount $rate $term"
    }

    /** Likely targets when someone types "5 km" or "70 kg". */
    private fun defaultTargets(word: String): List<String> = when (word) {
        "km", "kms", "kilometre", "kilometer" -> listOf("mi", "m")
        "mi", "mile", "miles" -> listOf("km")
        "m", "metre", "meter" -> listOf("ft", "cm")
        "cm" -> listOf("in", "ft")
        "ft", "feet", "foot" -> listOf("m", "cm")
        "in", "inch", "inches" -> listOf("cm")
        "kg", "kgs" -> listOf("lb", "g")
        "lb", "lbs" -> listOf("kg")
        "g", "gm", "gms" -> listOf("oz", "kg")
        "c", "°c", "celsius" -> listOf("f")
        "f", "°f", "fahrenheit" -> listOf("c")
        "l", "litre", "liter", "ltr" -> listOf("gal", "ml")
        "gb" -> listOf("mb")
        "mb" -> listOf("gb", "kb")
        "kmph", "km/h", "kmh" -> listOf("mph")
        "mph" -> listOf("kmph")
        "acre", "acres" -> listOf("sq ft", "ha")
        "h", "hr", "hrs", "hours" -> listOf("min")
        else -> emptyList()
    }
}
