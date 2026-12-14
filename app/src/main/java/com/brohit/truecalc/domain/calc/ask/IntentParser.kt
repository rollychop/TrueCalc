package com.brohit.truecalc.domain.calc.ask

import com.brohit.truecalc.core.QueryNormalizer
import com.brohit.truecalc.domain.calc.DateCalc
import com.brohit.truecalc.domain.calc.DateUnit
import com.brohit.truecalc.domain.calc.QuickAnswers
import java.time.LocalDate

/**
 * Deterministic, offline natural-language parser for every tool in
 * `docs/smart-assistant/tools.json` ("emi 25 lakh 8.5% 20 saal", "fd 2l 7% 5 yrs",
 * "bmi 72kg 5 ft 9 in", "2500 ka 18%", "days between 2026-01-01 and 2026-03-31").
 *
 * 1. Unit conversions are matched on the raw text first (so `5 l to ml` stays litres).
 * 2. [QueryNormalizer] rewrites lakh / crore / k, `2,00,000`, `₹` and feet-inches.
 * 3. Keywords pick **exactly one** tool; zero or several (unresolved) means no answer.
 * 4. That tool's slot extractors fill its arguments; every number in the query must be used.
 *
 * It never guesses: a missing required value, a second rate, an unexplained number or two
 * competing tools all return no call, so the UI falls back to normal search. "X and Y" queries
 * are split and each half parsed on its own.
 */
object IntentParser {

    private const val MAX_LENGTH = 200
    private const val N = """(\d+(?:\.\d+)?)"""

    /**
     * Tool calls for [query], in the order asked; empty when it isn't understood (or is
     * ambiguous). [today] resolves "today" / "N days from now".
     */
    fun parse(query: String, today: LocalDate = LocalDate.now()): List<ToolCall> {
        if (query.isBlank() || query.length > MAX_LENGTH) return emptyList()
        parseOne(query, today)?.let { return listOf(it) }
        val parts = query.split(splitter).map { it.trim() }.filter { it.isNotEmpty() }
        if (parts.size < 2) return emptyList()
        val calls = parts.map { parseOne(it, today) ?: return emptyList() }
        return calls
    }

    private val splitter = Regex("""\s+(?:and also|and then|and|aur|also|as well as)\s+|\s*;\s*""", RegexOption.IGNORE_CASE)

    // ---------------------------------------------------------------- normalising

    private val replacements: List<Pair<Regex, String>> = listOf(
        Regex("""[’‘`]""") to "'",
        Regex("""\bper\s*cent\b""") to "percent",
        Regex("""\bpratishat\b""") to "percent",
        Regex("""(?<=\d)\s*(?:%|percent)\s*(?:p\.?\s?a\.?|per annum|per year|a year|yearly interest|annual(?:ly)?)(?=\W|$)""") to "%",
        Regex("""\b(?:rs\.?|inr|rupees?|rupaye|rupaiye|rupay|rupiya|bucks)(?=\W|$)""") to " ",
        Regex("""\b(?:saal|sal|varsh|baras|years)\b""") to "years",
        Regex("""\b(?:mahine|mahina|mahino|mahinon|maheene)\b""") to "months",
        Regex("""\b(?:hafte|hafta|hafton)\b""") to "weeks",
        Regex("""\b(?:din)\b""") to "days",
        Regex("""\s+""") to " ",
    )

    /** Lower-cased, Indian amounts expanded, currency words dropped, Hinglish units mapped. */
    internal fun prepare(query: String): String {
        var t = QueryNormalizer.normalize(query).lowercase()
        for ((regex, with) in replacements) t = regex.replace(t, with)
        return t.trim()
    }

    // ---------------------------------------------------------------- intent

    private enum class Intent { Emi, Sip, CompoundInterest, Invest, SimpleInterest, FixedDeposit, RecurringDeposit, Bmi, Calories, IdealWeight, Discount, Gst, Split, Age, Dates }

    /** Words that name a tool outright. */
    private val strong: Map<Intent, Regex> = mapOf(
        Intent.Emi to Regex("""\b(?:emis?|equated monthly)\b"""),
        Intent.Sip to Regex("""\b(?:sips?|systematic investment(?: plan)?|mutual funds?|mf|lump ?sum|step[- ]?up sip)\b"""),
        Intent.CompoundInterest to Regex("""\b(?:compound interest|ci|chakra ?vri(?:d|dd)hi(?: byaj)?)\b"""),
        Intent.SimpleInterest to Regex("""\b(?:simple interest|si|saral byaj|sadharan byaj|flat interest)\b"""),
        Intent.FixedDeposit to Regex("""\b(?:fds?|fixed deposits?|term deposits?)\b"""),
        Intent.RecurringDeposit to Regex("""\b(?:rds?|recurring deposits?)\b"""),
        Intent.Bmi to Regex("""\b(?:bmi|body mass index|overweight|underweight|obese)\b"""),
        Intent.Calories to Regex("""\b(?:calories?|kcal|bmr|tdee)\b"""),
        Intent.IdealWeight to Regex("""\b(?:ideal (?:body )?weight|healthy weight|ibw)\b|\bshould\b.*\bweigh\b"""),
        Intent.Discount to Regex("""\b(?:off|discounts?|discounted|mrp|sale|chhoot|chhut|chut)\b"""),
        Intent.Gst to Regex("""\bgst\b"""),
        Intent.Split to Regex("""\b(?:split|per person|per head|each person|share equally|baant|baanto|bato)\b"""),
        Intent.Age to Regex("""\b(?:how old|born|dob|date of birth|age|umar|umr|birthday)\b"""),
        Intent.Dates to Regex("""\b(?:between|after|before|until|till|ago|later|from now|difference|days?|weeks?)\b"""),
    )

    /** Words that hint at a tool but give way to a stronger, more specific one. */
    private val weak: Map<Intent, Regex> = mapOf(
        Intent.Emi to Regex("""\b(?:loans?|mortgage|instal+ments?|kist|kisht|monthly payment)\b"""),
        Intent.CompoundInterest to Regex("""\b(?:compounded|compounding)\b"""),
        // "invest 1 lakh 12% 10 years" is a lump sum; with "monthly" it is a SIP ([invest]).
        Intent.Invest to Regex("""\binvest(?:ed|ing|ment)?\b"""),
        Intent.SimpleInterest to Regex("""\b(?:lent|lend)\b"""),
    )

    private fun intentOf(text: String): Intent? {
        val hasDate = Dates.mentionsDate(text)
        val strongHits = strong.filter { (intent, regex) ->
            regex.containsMatchIn(text) && (intent !in dateIntents || hasDate)
        }.keys
        if (strongHits.size > 1) return null
        if (strongHits.size == 1) return strongHits.first()
        val weakHits = weak.filter { (_, regex) -> regex.containsMatchIn(text) }.keys
        // "invest 50000 at 12% compounded monthly": the compounding word says which.
        if (weakHits == setOf(Intent.CompoundInterest, Intent.Invest)) return Intent.CompoundInterest
        return weakHits.singleOrNull()
    }

    private val dateIntents = setOf(Intent.Age, Intent.Dates)

    // ---------------------------------------------------------------- one query

    private fun parseOne(query: String, today: LocalDate): ToolCall? {
        QuickAnswers.matchConversion(QuickAnswers.normalize(query))?.let { c ->
            return ToolCall(
                ToolNames.CONVERT_UNITS,
                mapOf("value" to c.valueText, "category" to c.category.key, "from_unit" to c.from.id, "to_unit" to c.to.id),
            )
        }
        val text = prepare(query)
        if (text.isEmpty()) return null
        val slots = SlotText(text)
        val call = when (intentOf(text)) {
            Intent.Emi -> emi(slots)
            Intent.Sip -> sip(slots)
            // "invest 5000 monthly … compounded monthly": "monthly" may be the contribution; refuse.
            Intent.CompoundInterest -> interest(slots, ToolNames.COMPOUND_INTEREST, onlyCompoundingPhrase = weak.getValue(Intent.Invest).containsMatchIn(text))
            Intent.Invest -> invest(slots)
            Intent.SimpleInterest -> interest(slots, ToolNames.SIMPLE_INTEREST)
            Intent.FixedDeposit -> interest(slots, ToolNames.FIXED_DEPOSIT)
            Intent.RecurringDeposit -> recurringDeposit(slots)
            Intent.Bmi -> bmi(slots)
            Intent.Calories -> calories(slots)
            Intent.IdealWeight -> idealWeight(slots)
            Intent.Discount -> discount(slots)
            Intent.Gst -> gst(slots)
            Intent.Split -> split(slots)
            Intent.Age -> age(slots, today)
            Intent.Dates -> dates(slots, today)
            null -> percentage(slots)
        } ?: return null
        // Every number the user typed must have gone into a slot.
        return call.takeIf { slots.leftoverNumbers().isEmpty() }
    }

    // ---------------------------------------------------------------- money: shared slots

    private enum class Freq(val compounding: String?, val interval: String) {
        Daily("Daily", "DAILY"),
        Weekly(null, "WEEKLY"),
        Monthly("Monthly", "MONTHLY"),
        Quarterly("Quarterly", "QUARTERLY"),
        HalfYearly("SemiAnnually", "HALF_YEARLY"),
        Yearly("Annually", "YEARLY"),
    }

    private const val FREQ_WORD =
        """(daily|weekly|monthly|quarterly|half[- ]?yearly|semi[- ]?annual(?:ly)?|six[- ]?monthly|annually|yearly)"""

    private fun freqOf(word: String): Freq? = when {
        word.startsWith("da") -> Freq.Daily
        word.startsWith("week") -> Freq.Weekly
        word.startsWith("month") -> Freq.Monthly
        word.startsWith("quarter") -> Freq.Quarterly
        word.startsWith("half") || word.startsWith("semi") || word.startsWith("six") -> Freq.HalfYearly
        word.startsWith("annual") || word.startsWith("year") -> Freq.Yearly
        else -> null
    }

    private val compoundingPhrase = Regex("""\b(?:compounded|compounding|compound)\s+$FREQ_WORD\b|\b$FREQ_WORD\s+compounding\b""")
    private val everyPeriod = Regex("""\b(?:every|per|each|a|har)\s+(days?|weeks?|months?|quarters?|half[- ]?years?|years?)\b""")
    private val everyNMonths = Regex("""\bevery\s+(\d+)\s+months?\b""")
    private val freqWord = Regex("""\b$FREQ_WORD\b""")

    private val rate = Regex("""$N\s*(?:%|percent\b|pc\b|pct\b)|@\s*$N|\b(?:rate(?: of interest)?|interest rate|roi)\s*(?:of|is|=|:|at)?\s*$N\b(?!\s*(?:years?|yrs?|months?|y|m)\b)""")
    private val duration = Regex("""$N\s*-?\s*(years?|yrs?|yr|y|months?|mos?|mths?|mth|mo|m)\b""")

    private data class Money(
        val amount: String,
        val rate: String,
        val time: String,
        val inYears: Boolean,
        /** From "compounded monthly" / "monthly compounding". */
        val compounding: Freq?,
        /** Every other frequency word ("per month", "quarterly", "every 3 months"). */
        val frequencies: Set<Freq>,
        /** A frequency said as "every / per / each / a / har <period>": a payment, not compounding. */
        val perPeriod: Boolean,
    )

    /** Amount, annual rate and a duration; null when any is missing or given twice. */
    private fun money(s: SlotText): Money? {
        val compounding = s.takeAll(compoundingPhrase)
            .map { freqOf(it.groupValues[1].ifEmpty { it.groupValues[2] }) ?: return null }
            .toSet()
        if (compounding.size > 1) return null

        val frequencies = mutableSetOf<Freq>()
        var perPeriod = false
        s.takeAll(everyNMonths).forEach { m ->
            perPeriod = true
            frequencies += when (m.groupValues[1]) {
                "1" -> Freq.Monthly; "3" -> Freq.Quarterly; "6" -> Freq.HalfYearly; "12" -> Freq.Yearly
                else -> return null
            }
        }
        s.takeAll(everyPeriod).forEach { perPeriod = true; frequencies += freqOf(it.groupValues[1]) ?: return null }
        s.takeAll(freqWord).forEach { frequencies += freqOf(it.groupValues[1]) ?: return null }

        val rates = s.takeAll(rate)
        if (rates.size > 1) return null
        val durations = s.takeAll(duration)
        if (durations.size != 1) return null
        val time = durations[0].groupValues[1]
        val inYears = durations[0].groupValues[2].startsWith("y")

        val rest = s.takeAll(SlotText.NUMBER).map { it.value }
        val (amount, rateText) = when {
            rates.size == 1 && rest.size == 1 -> rest[0] to rates[0].groupValues.drop(1).first { it.isNotEmpty() }
            // "emi 1.2 crore 8.75 25 years": no % sign, so the small number is the rate.
            rates.isEmpty() && rest.size == 2 -> {
                val (a, b) = rest.map { it.toDouble() }
                when {
                    a >= 1000 && b > 0 && b <= 50 -> rest[0] to rest[1]
                    b >= 1000 && a > 0 && a <= 50 -> rest[1] to rest[0]
                    else -> return null
                }
            }
            else -> return null
        }
        val amountValue = amount.toDouble()
        val rateValue = rateText.toDouble()
        val timeValue = time.toDouble()
        if (amountValue <= 0 || rateValue <= 0 || rateValue > 100 || timeValue <= 0) return null
        if (!inYears && time.contains('.')) return null
        return Money(Num.plain(amount), Num.plain(rateText), Num.plain(time), inYears, compounding.firstOrNull(), frequencies, perPeriod)
    }

    private fun unit(inYears: Boolean) = if (inYears) "years" else "months"

    /** "prepay 2 lakh after 1 year", "part payment of 50000 in month 18". */
    private val prepayOnce = Regex(
        """\b(?:pre[- ]?pay(?:ment)?|part[- ]?pay(?:ment)?)\s*(?:of\s*)?$N(?:\s*(?:after|in|at)\s*(?:month\s*(\d{1,3})|(\d{1,3})\s*(years?|yrs?|y|months?|m)\b))?""",
    )

    /** "extra 5000 every month", "extra payment of 1 lakh yearly". */
    private val prepayExtra = Regex(
        """\bextra\s*(?:payment\s*)?(?:of\s*)?$N\s*(?:every|per|each|a|har)?\s*(months?|monthly|years?|yearly|annually)\b""",
    )
    private val reduceEmi = Regex("""\breduce (?:the )?emi\b""")
    private val reduceTenure = Regex("""\breduce (?:the )?(?:tenure|term)\b""")

    /**
     * A rate quoted per month (or week, day, quarter): "1% per month", "1% monthly interest",
     * "monthly interest 1%". EMI rates are annual; refuse rather than read 1% a month as 1% a year.
     */
    private val periodicRate = Regex(
        """$N\s*(?:%|percent\b|pc\b|pct\b)\s*(?:(?:interest|rate|byaj)\s*)?(?:(?:per|a|an|every|each|har|/)\s*)?""" +
            """(?:months?|monthly|mo|mth|pm|p\.\s?m\.?|weeks?|weekly|days?|daily|quarters?|quarterly)\b""" +
            """|\b(?:monthly|weekly|daily|quarterly|per month|a month)\s+(?:interest|rate|roi|byaj)\b""",
    )

    private fun emi(s: SlotText): ToolCall? {
        if (s.contains(periodicRate)) return null
        // Prepayment phrases first: they carry their own amounts and durations.
        val once = s.takeAll(prepayOnce)
        val extra = s.takeAll(prepayExtra)
        if (once.size > 1 || extra.size > 1) return null
        val lowerEmi = s.take(reduceEmi) != null
        val lowerTenure = s.take(reduceTenure) != null
        if (lowerEmi && lowerTenure) return null

        val m = money(s) ?: return null
        if (m.compounding != null) return null
        // EMIs are monthly; "quarterly" or a second "per month" isn't something the tool models.
        if (m.frequencies.any { it != Freq.Monthly }) return null
        val args = linkedMapOf("principal" to m.amount, "annual_rate" to m.rate, "tenure" to m.time, "tenure_unit" to unit(m.inYears))
        once.firstOrNull()?.let { p ->
            val (amount, monthText, n, unitWord) = p.destructured
            val month = when {
                monthText.isNotEmpty() -> monthText.toInt()
                n.isNotEmpty() -> if (unitWord.startsWith("y")) n.toInt() * 12 else n.toInt()
                else -> 12
            }
            if (month < 1) return null
            args["prepayment"] = Num.plain(amount)
            args["prepayment_month"] = month.toString()
        }
        extra.firstOrNull()?.let { p ->
            args["extra_payment"] = Num.plain(p.groupValues[1])
            args["extra_payment_frequency"] = if (p.groupValues[2].startsWith("month")) "MONTHLY" else "YEARLY"
        }
        if (lowerEmi) args["prepayment_mode"] = "REDUCE_EMI"
        return ToolCall(ToolNames.EMI, args)
    }

    // ---------------------------------------------------------------- SIP

    private val lumpsum = Regex("""\b(?:lump ?sum|one[- ]time|ek baar)\b""")
    private val stepUp = Regex(
        """$N\s*(?:%|percent)\s*(?:yearly\s*|annual\s*|every year\s*)?(?:step[- ]?up|increase|top[- ]?up|hike|badhao)|\b(?:step[- ]?up|top[- ]?up)\s*(?:of|by|@)?\s*$N\s*(?:%|percent)""",
    )
    private val sipYearly = Regex("""\b(?:every|per|each|a|har)\s+years?\b|\byearly\b|\bannual(?:ly)?\b""")

    private fun sip(s: SlotText): ToolCall? {
        val isLumpsum = s.contains(lumpsum)
        val steps = s.takeAll(stepUp).map { it.groupValues.drop(1).first { g -> g.isNotEmpty() } }
        if (steps.size > 1 || (isLumpsum && steps.isNotEmpty())) return null
        // A step-up is yearly by definition; "every year" then describes it, not the SIP.
        if (steps.isNotEmpty()) s.takeAll(sipYearly)
        val m = money(s) ?: return null
        if (m.compounding != null) return null
        if (isLumpsum && m.frequencies.isNotEmpty()) return null
        if (!isLumpsum && m.frequencies.any { it != Freq.Monthly }) return null
        val years = when {
            m.inYears -> m.time.toIntOrNull()
            else -> m.time.toIntOrNull()?.takeIf { it % 12 == 0 }?.div(12)
        } ?: return null
        if (years !in 1..99) return null
        val step = steps.firstOrNull()
        if (step != null && step.toDouble() > 100) return null
        val args = linkedMapOf(
            "mode" to if (isLumpsum) "LUMPSUM" else "SIP",
            "amount" to m.amount, "annual_return" to m.rate, "years" to years.toString(),
        )
        step?.let { args["step_up_percent"] = Num.plain(it) }
        return ToolCall(ToolNames.SIP, args)
    }

    /**
     * "invest 1 lakh 12% 10 years" is a lump sum growing at compound interest; "invest 5000
     * monthly / every month" is a SIP. Any other frequency (or a compounding phrase next to a
     * monthly amount) is ambiguous and refused.
     */
    private val monthlyContribution = Regex("""\b(?:monthly|(?:every|per|each|a|har)\s+months?)\b""")

    private fun invest(s: SlotText): ToolCall? {
        if (s.contains(monthlyContribution)) return sip(s)
        val m = money(s) ?: return null
        if (m.compounding != null || m.frequencies.isNotEmpty()) return null
        return ToolCall(
            ToolNames.COMPOUND_INTEREST,
            linkedMapOf("principal" to m.amount, "annual_rate" to m.rate, "time" to m.time, "time_unit" to unit(m.inYears), "compounding" to "Annually"),
        )
    }

    /** Interest paid out (monthly-income FDs): the FD tool only models a cumulative deposit. */
    private val payout = Regex("""\b(?:payouts?|pay[- ]outs?|paid out|interest paid|monthly income)\b""")

    private fun interest(s: SlotText, name: String, onlyCompoundingPhrase: Boolean = false): ToolCall? {
        if (name != ToolNames.SIMPLE_INTEREST && s.contains(payout)) return null
        val m = money(s) ?: return null
        if (onlyCompoundingPhrase && m.frequencies.isNotEmpty()) return null
        val args = linkedMapOf("principal" to m.amount, "annual_rate" to m.rate, "time" to m.time, "time_unit" to unit(m.inYears))
        if (name == ToolNames.SIMPLE_INTEREST) {
            if (m.compounding != null || m.frequencies.isNotEmpty()) return null
            return ToolCall(name, args)
        }
        // "5000 every month", "interest per month": a payment or a payout, not compounding.
        if (m.perPeriod) return null
        // "fd ... quarterly compounding monthly": all frequency words must agree.
        val all = m.frequencies + setOfNotNull(m.compounding)
        if (all.size > 1) return null
        val freq = all.firstOrNull()
        val compounding = when {
            freq == null -> if (name == ToolNames.FIXED_DEPOSIT) "Quarterly" else "Annually"
            else -> freq.compounding ?: return null
        }
        args["compounding"] = compounding
        return ToolCall(name, args)
    }

    private fun recurringDeposit(s: SlotText): ToolCall? {
        val m = money(s) ?: return null
        if (m.frequencies.size > 1) return null
        val interval = m.frequencies.firstOrNull()?.interval ?: "MONTHLY"
        val args = linkedMapOf(
            "installment" to m.amount, "annual_rate" to m.rate, "time" to m.time, "time_unit" to unit(m.inYears),
            "interval" to interval,
        )
        // Not in tools.json, but the RD screen keeps it ("frequency" in restorationJson).
        m.compounding?.let { args["compounding"] = it.compounding ?: return null }
        return ToolCall(ToolNames.RECURRING_DEPOSIT, args)
    }

    // ---------------------------------------------------------------- health slots

    private val heightCm = Regex("""$N\s*(?:cms?|centimet(?:er|re)s?)\b""")
    private val heightM = Regex("""\b(\d(?:\.\d+)?)\s*(?:m|mtrs?|metres?|meters?)\b""")
    private val heightLabel = Regex("""\b(?:height|ht|tall|lambai|kad)\s*(?:is|of|:|=)?\s*$N\b(?!\s*(?:kgs?|kilos?|lbs?|pounds?))""")
    private val weightKg = Regex("""$N\s*(?:kgs?|kilos?|kilograms?)\b""")
    private val weightLb = Regex("""$N\s*(?:lbs?|pounds?)\b""")
    private val weightLabel = Regex("""\b(?:weight|weigh|wt|vajan|wajan|vazan)\s*(?:is|of|:|=)?\s*$N\b""")
    private val ageYears = Regex("""\b(\d{1,3})\s*-?\s*(?:years?|yrs?|y)(?:\s*-?\s*old)?\b""")
    private val ageLabel = Regex("""\b(?:age|aged|umar|umr)\s*(?:is|of|:|=)?\s*(\d{1,3})\b""")

    private val male = Regex("""\b(?:male|man|men|boy|guy|gents|purush|ladka|mard)\b""")
    private val female = Regex("""\b(?:female|woman|women|lady|ladies|girl|mahila|ladki|aurat)\b""")

    private val activities: List<Pair<Regex, String>> = listOf(
        Regex("""\b(?:extra|extremely|super) active\b|\bathlete\b""") to "Extra active",
        Regex("""\bvery active\b|\bheavy exercise\b""") to "Very active",
        Regex("""\bmoderately active\b|\bmoderate(?: exercise| activity)?\b""") to "Moderately active",
        Regex("""\blightly active\b|\blight(?:ly)? (?:exercise|activity)\b""") to "Lightly active",
        Regex("""\bsedentary\b|\bno exercise\b|\bdesk job\b""") to "Sedentary",
    )

    /** Height in cm, or [Unset] when absent; null when given twice or out of range. */
    private fun height(s: SlotText): Any? {
        val values = s.takeAll(heightCm).map { it.groupValues[1].toDouble() } +
            s.takeAll(heightM).map { it.groupValues[1].toDouble() * 100 } +
            s.takeAll(heightLabel).map { it.groupValues[1].toDouble() }
        if (values.isEmpty()) return Unset
        val h = values.distinct().singleOrNull() ?: return null
        return h.takeIf { it in 50.0..272.0 }
    }

    private fun weight(s: SlotText): Any? {
        val values = s.takeAll(weightKg).map { it.groupValues[1].toDouble() } +
            s.takeAll(weightLb).map { it.groupValues[1].toDouble() * 0.45359237 } +
            s.takeAll(weightLabel).map { it.groupValues[1].toDouble() }
        if (values.isEmpty()) return Unset
        val w = values.distinct().singleOrNull() ?: return null
        return w.takeIf { it > 0 && it <= 500 }
    }

    private object Unset

    private fun gender(s: SlotText): Any? {
        val isMale = s.contains(male)
        val isFemale = s.contains(female)
        return when {
            isMale && isFemale -> null
            isMale -> "Male"
            isFemale -> "Female"
            else -> Unset
        }
    }

    private fun activity(s: SlotText): Any? {
        val found = activities.filter { (regex, _) -> s.take(regex) != null }.map { it.second }.distinct()
        return when (found.size) {
            0 -> Unset
            1 -> found[0]
            else -> null
        }
    }

    private fun cm(value: Double) = Num.round1(value)

    private fun bmi(s: SlotText): ToolCall? {
        val h = height(s) as? Double ?: return null
        val w = weight(s) as? Double ?: return null
        return ToolCall(ToolNames.BMI, mapOf("weight_kg" to Num.round1(w), "height_cm" to cm(h)))
    }

    private fun calories(s: SlotText): ToolCall? {
        val h = height(s) as? Double ?: return null
        val w = weight(s) as? Double ?: return null
        val ages = (s.takeAll(ageYears) + s.takeAll(ageLabel)).map { it.groupValues[1].toInt() }.distinct()
        val age = when {
            ages.size == 1 -> ages[0]
            ages.isEmpty() -> {
                // "female 22 52 kg 165 cm": the one bare whole number left is the age.
                val rest = s.leftoverNumbers()
                if (rest.size != 1 || rest[0].value.contains('.')) return null
                s.take(Regex("""\b${rest[0].value}\b"""))
                rest[0].value.toInt()
            }
            else -> return null
        }
        if (age !in 1..120) return null
        val gender = gender(s) ?: return null
        val activity = activity(s) ?: return null
        return ToolCall(
            ToolNames.CALORIES,
            mapOf(
                "age" to age.toString(), "weight_kg" to Num.round1(w), "height_cm" to cm(h),
                "gender" to (gender as? String ?: "Male"), "activity" to (activity as? String ?: "Sedentary"),
            ),
        )
    }

    private fun idealWeight(s: SlotText): ToolCall? {
        val h = height(s) as? Double ?: return null
        // A current weight doesn't change the ideal weight; accept and ignore it.
        if (weight(s) == null) return null
        val gender = gender(s) ?: return null
        return ToolCall(ToolNames.IDEAL_WEIGHT, mapOf("height_cm" to cm(h), "gender" to (gender as? String ?: "Male")))
    }

    // ---------------------------------------------------------------- everyday

    private val percent = Regex("""$N\s*(?:%|percent\b)""")
    private val secondDiscountWord = Regex("""\b(?:extra|additional|another|further|plus|then)\b""")
    private val flatOff = Regex("""\bflat\s*$N|$N\s*flat\b""")

    private fun discount(s: SlotText): ToolCall? {
        val flat = s.takeAll(flatOff).map { it.groupValues.drop(1).first { g -> g.isNotEmpty() } }
        if (flat.size > 1) return null
        val percents = s.takeAll(percent).map { it.groupValues[1] }
        if (percents.isEmpty() || percents.size > 2) return null
        if (percents.size == 2 && !s.contains(secondDiscountWord)) return null
        val prices = s.takeAll(SlotText.NUMBER).map { it.value }
        val price = prices.singleOrNull() ?: return null
        if (price.toDouble() <= 0 || percents.any { it.toDouble() > 100 }) return null
        val args = linkedMapOf("price" to Num.plain(price), "discount_percent" to Num.plain(percents[0]))
        if (percents.size == 2) args["extra_discount_percent"] = Num.plain(percents[1])
        flat.firstOrNull()?.let { args["flat_off"] = Num.plain(it) }
        return ToolCall(ToolNames.DISCOUNT, args)
    }

    private val gstRemove = Regex(
        """\b(?:remove|removing|inc|incl|included|including|inclusive|reverse|minus|less|deduct|extract|nikalo|hatao|back calculate""" +
            """|sahit|samet|mila\s*ke|mila\s*kar|milake|milakar|shamil)\b|-\s*\d""",
    )
    private val gstAdd = Regex("""\b(?:add|adding|plus|lagao|jodo|after)\b|\+""")
    private val gstAmbiguous = Regex("""\b(?:excl\.?|excluding|exclusive|without|before)\b""")
    private val gstBareRate = Regex("""\bgst\s*(?:@|of|at)?\s*(0\.25|3|5|12|18|28|40)\b(?!\s*%)|\b(0\.25|3|5|12|18|28|40)\s*gst\b""")

    private fun gst(s: SlotText): ToolCall? {
        if (s.contains(gstAmbiguous)) return null
        val remove = s.contains(gstRemove)
        val add = s.contains(gstAdd)
        if (remove && add) return null
        var rates = s.takeAll(percent).map { it.groupValues[1] }
        if (rates.isEmpty()) {
            rates = s.takeAll(gstBareRate).map { it.groupValues.drop(1).first { g -> g.isNotEmpty() } }
        }
        // No rate ("1000 with gst"): slabs run from 0.25% to 40%, so don't assume 18%.
        if (rates.size != 1) return null
        val amount = s.takeAll(SlotText.NUMBER).map { it.value }.singleOrNull() ?: return null
        val rate = rates[0]
        if (rate.toDouble() > 100) return null
        return ToolCall(
            ToolNames.GST,
            mapOf("amount" to Num.plain(amount), "rate" to Num.plain(rate), "mode" to if (remove) "remove" else "add"),
        )
    }

    private val people = Regex("""\b(\d{1,4})\s*(?:people|persons?|friends|ways|members|guests|log|logo|logon|jan|of us|heads?)\b""")
    private val peopleBetween = Regex("""\b(?:between|among|amongst|by|into|in)\s*(\d{1,4})\b(?!\s*(?:%|percent))""")
    private val tipWord = Regex("""\b(?:tip|tips|gratuity|service charge|service)\b""")
    private val roundUp = Regex("""\bround(?:ed|ing)?(?:\s+(?:up|off))?\b""")

    private fun split(s: SlotText): ToolCall? {
        val counts = (s.takeAll(people) + s.takeAll(peopleBetween)).map { it.groupValues[1].toInt() }.distinct()
        val count = counts.singleOrNull() ?: return null
        if (count < 1) return null
        val tips = s.takeAll(percent).map { it.groupValues[1] }
        if (tips.size > 1 || (tips.isNotEmpty() && !s.contains(tipWord))) return null
        val bill = s.takeAll(SlotText.NUMBER).map { it.value }.singleOrNull() ?: return null
        val args = linkedMapOf("bill" to Num.plain(bill), "people" to count.toString())
        tips.firstOrNull()?.let { args["tip_percent"] = Num.plain(it) }
        if (s.contains(roundUp)) args["round_up"] = "true"
        return ToolCall(ToolNames.SPLIT_BILL, args)
    }

    // ---------------------------------------------------------------- dates

    private fun age(s: SlotText, today: LocalDate): ToolCall? {
        val dates = Dates.takeAll(s) ?: return null
        if (dates.isEmpty() || dates.size > 2) return null
        val sorted = dates.map { it.date }.sorted()
        val dob = sorted.first()
        val args = linkedMapOf("date_of_birth" to Dates.iso(dob))
        if (sorted.size == 2) args["as_of"] = Dates.iso(sorted[1]) else if (dob.isAfter(today)) return null
        Dates.takeToday(s)
        return ToolCall(ToolNames.AGE, args)
    }

    private const val DATE_UNIT = """(days?|weeks?|months?|years?)"""
    private val offsetBefore = Regex("""\b(\d{1,5})\s*$DATE_UNIT\s+(after|from|since|later than|past|before|prior to|ago|later|baad|pehle)\b""")
    private val offsetPlus = Regex("""(\+|-|plus|minus)\s*(\d{1,5})\s*$DATE_UNIT\b""")

    private fun dates(s: SlotText, today: LocalDate): ToolCall? {
        val found = Dates.takeAll(s) ?: return null
        val sawToday = Dates.takeToday(s)
        val offsets = s.takeAll(offsetBefore).map { Triple(it.groupValues[1], it.groupValues[2], it.groupValues[3] in subtractWords) } +
            s.takeAll(offsetPlus).map { Triple(it.groupValues[2], it.groupValues[3], it.groupValues[1] in setOf("-", "minus")) }
        if (offsets.size > 1) return null
        val offset = offsets.firstOrNull()
        if (offset != null) {
            val start = when {
                found.size == 1 && !sawToday -> found[0].date
                found.isEmpty() -> today // "90 days from now", "10 days ago"
                else -> return null
            }
            val (amount, unitWord, subtract) = offset
            val unit = when {
                unitWord.startsWith("day") -> "days"
                unitWord.startsWith("week") -> "weeks"
                unitWord.startsWith("month") -> "months"
                else -> "years"
            }
            // "99999 days after 9999-12-31": the result must stay within the supported years.
            val end = runCatching { DateCalc.add(start, amount.toLong(), DateUnit.fromKey(unit), subtract) }.getOrNull() ?: return null
            if (end.year !in DateCalc.SUPPORTED_YEARS) return null
            val args = linkedMapOf("mode" to "add", "start_date" to Dates.iso(start), "amount" to amount, "unit" to unit)
            if (subtract) args["subtract"] = "true"
            return ToolCall(ToolNames.DATES, args)
        }
        val ends = found.map { it.date } + if (sawToday) listOf(today) else emptyList()
        if (ends.size != 2) return null
        return ToolCall(
            ToolNames.DATES,
            mapOf("mode" to "between", "start_date" to Dates.iso(ends[0]), "end_date" to Dates.iso(ends[1])),
        )
    }

    private val subtractWords = setOf("before", "prior to", "ago", "pehle")

    // ---------------------------------------------------------------- percentages

    private const val PCT = """(?:%|percent(?:age)?)"""
    private val percentOf = Regex("""$N\s*(?:%|percent)\s+of\s+$N""")
    private val percentKa = Regex("""$N\s+(?:ka|ki|ke|pe|par)\s+$N\s*(?:%|percent)""")
    private val whatPercent = Regex("""$N\s+(?:is\s+)?what\s+$PCT\s+of\s+$N""")
    private val whatPercentOfIs = Regex("""what\s+$PCT\s+of\s+$N\s+is\s+$N""")
    private val whatPercentIs = Regex("""what\s+$PCT\s+is\s+$N\s+of\s+$N""")
    private val outOf = Regex("""$N\s+out\s+of\s+$N""")
    private val kitnaPercent = Regex("""$N\s+(?:is\s+)?$N\s+(?:ka|ki|ke|me|mein|main)\s+kitna\s+$PCT""")
    private val changeWord = Regex("""$PCT\s*(?:increase|decrease|change|growth|hike|rise|drop|fall|difference|gain|loss)|(?:increase|decrease|change|growth|hike|rise|drop|fall|gain|loss)\s+(?:in\s+)?$PCT|by what\s+$PCT""")
    private val fromTo = Regex("""\bfrom\s+$N\s+to\s+$N""")
    private val increaseBy = Regex("""\b(increase|raise|hike|add|decrease|reduce|lower|cut|subtract)\s+$N\s+by\s+$N\s*(?:%|percent)""")
    private val addPercentTo = Regex("""\b(add|subtract|remove)\s+$N\s*(?:%|percent)\s+(?:to|on|from)\s+$N""")
    private val plusPercent = Regex("""$N\s*(\+|plus|-|minus|less)\s*$N\s*(?:%|percent)""")
    private val changedBy = Regex("""$N\s+(increased|decreased|reduced|raised)\s+by\s+$N\s*(?:%|percent)""")

    private val decreaseWords = setOf("decrease", "reduce", "lower", "cut", "subtract", "remove", "-", "minus", "less", "decreased", "reduced")

    /** Money words: "5 lakh par 9% byaj" is an interest question, not 9% of 5 lakh. */
    private val notPlainPercent = Regex("""\b(?:byaj|interest|loans?|emi|deposits?|invest\w*|returns?|maturity|sip|tax|gst|tip|off)\b""")

    private fun percentage(s: SlotText): ToolCall? {
        if (s.contains(notPlainPercent)) return null
        fun call(mode: String, x: String, y: String, direction: String? = null): ToolCall {
            val args = linkedMapOf("mode" to mode, "x" to Num.plain(x), "y" to Num.plain(y))
            direction?.let { args["direction"] = it }
            return ToolCall(ToolNames.PERCENTAGE, args)
        }
        fun dir(word: String) = if (word in decreaseWords) "decrease" else "increase"

        s.take(whatPercent)?.let { return call("what_percent", it.groupValues[1], it.groupValues[2]) }
        s.take(whatPercentOfIs)?.let { return call("what_percent", it.groupValues[2], it.groupValues[1]) }
        s.take(whatPercentIs)?.let { return call("what_percent", it.groupValues[1], it.groupValues[2]) }
        s.take(kitnaPercent)?.let { return call("what_percent", it.groupValues[1], it.groupValues[2]) }
        if (s.contains(Regex(PCT))) {
            s.take(outOf)?.let { return call("what_percent", it.groupValues[1], it.groupValues[2]) }
        }
        if (s.contains(changeWord)) {
            s.take(fromTo)?.let { return call("change", it.groupValues[1], it.groupValues[2]) }
        }
        s.take(increaseBy)?.let { return call("apply_change", it.groupValues[2], it.groupValues[3], dir(it.groupValues[1])) }
        s.take(addPercentTo)?.let { return call("apply_change", it.groupValues[3], it.groupValues[2], dir(it.groupValues[1])) }
        s.take(changedBy)?.let { return call("apply_change", it.groupValues[1], it.groupValues[3], dir(it.groupValues[2])) }
        s.take(percentOf)?.let { return call("percent_of", it.groupValues[1], it.groupValues[2]) }
        s.take(percentKa)?.let { return call("percent_of", it.groupValues[2], it.groupValues[1]) }
        s.take(plusPercent)?.let { return call("apply_change", it.groupValues[1], it.groupValues[3], dir(it.groupValues[2])) }
        return null
    }
}
