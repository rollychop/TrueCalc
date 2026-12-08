package com.brohit.truecalc.domain.calc.ask

import com.brohit.truecalc.domain.calc.ActivityLevel
import com.brohit.truecalc.domain.calc.AgeCalc
import com.brohit.truecalc.domain.calc.BmiCalc
import com.brohit.truecalc.domain.calc.CalcFormat
import com.brohit.truecalc.domain.calc.CalorieCalc
import com.brohit.truecalc.domain.calc.ChangeDirection
import com.brohit.truecalc.domain.calc.CompoundingFrequency
import com.brohit.truecalc.domain.calc.DateCalc
import com.brohit.truecalc.domain.calc.DateUnit
import com.brohit.truecalc.domain.calc.DiscountCalc
import com.brohit.truecalc.domain.calc.EmiCalc
import com.brohit.truecalc.domain.calc.Gender
import com.brohit.truecalc.domain.calc.GstCalc
import com.brohit.truecalc.domain.calc.GstMode
import com.brohit.truecalc.domain.calc.IdealWeightCalc
import com.brohit.truecalc.domain.calc.InterestCalc
import com.brohit.truecalc.domain.calc.PercentageCalc
import com.brohit.truecalc.domain.calc.QuickAnswer
import com.brohit.truecalc.domain.calc.QuickAnswers
import com.brohit.truecalc.domain.calc.RecurringDepositCalc
import com.brohit.truecalc.domain.calc.RecurringInterval
import com.brohit.truecalc.domain.calc.SipCalc
import com.brohit.truecalc.domain.calc.SipMode
import com.brohit.truecalc.domain.calc.SplitBillCalc
import com.brohit.truecalc.domain.calc.UnitCategory
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

/**
 * Answers for plain-language questions ("Ask"): [IntentParser] understands the query, the maths
 * comes from `domain/calc`, and each answer carries the tool's `restorationJson` inputs so it
 * opens the calculator already filled in.
 */
object Assistant {

    /** One answer per understood tool call; empty when the query isn't understood. */
    fun answers(query: String, today: LocalDate = LocalDate.now()): List<QuickAnswer> {
        val calls = IntentParser.parse(query, today)
        val answers = calls.mapNotNull { it.toQuickAnswer(today) }
        if (answers.size == calls.size && answers.isNotEmpty()) return answers
        // Shapes outside tools.json (arithmetic like 12*7+3).
        return listOfNotNull(QuickAnswers.answer(query))
    }
}

private fun money(value: Double) = "₹${CalcFormat.number(value)}"
private fun money(text: String) = money(text.toDouble())
private fun duration(time: String, unit: String?) = when {
    unit == "months" -> if (time == "1") "1 month" else "$time months"
    else -> if (time == "1") "1 year" else "$time years"
}
private val dateFormat = DateTimeFormatter.ofPattern("d MMM yyyy", Locale.ENGLISH)
private fun date(iso: String) = LocalDate.parse(iso).format(dateFormat)

private val frequencyLabel = mapOf(
    "Annually" to "yearly", "SemiAnnually" to "half-yearly", "Quarterly" to "quarterly",
    "Monthly" to "monthly", "Daily" to "daily",
)

/**
 * The answer for this call: question, result, understood inputs and the restoration inputs of
 * its tool. Null when the tool is unknown or the inputs give no result (e.g. a date of birth in
 * the future).
 */
fun ToolCall.toQuickAnswer(today: LocalDate = LocalDate.now()): QuickAnswer? {
    val a = arguments
    val id = toolId ?: return null
    return runCatching {
        when (name) {
            ToolNames.EMI -> {
                val inYears = a["tenure_unit"] != "months"
                val result = EmiCalc.calculate(a.getValue("principal"), a.getValue("annual_rate"), a.getValue("tenure"), inYears)
                if (result.monthlyPayment.isNaN() || result.monthlyPayment <= 0) return null
                val term = duration(a.getValue("tenure"), a["tenure_unit"])
                QuickAnswer(
                    toolId = id,
                    inputs = buildMap {
                        put("principal", a.getValue("principal")); put("rate", a.getValue("annual_rate"))
                        put("term", a.getValue("tenure")); put("isTermInYears", inYears.toString())
                        // Prepayment fields: the EMI screen works out the interest saved.
                        a["prepayment"]?.let { put("prepayOnce", it); put("prepayOnceMonth", a["prepayment_month"] ?: "12") }
                        a["extra_payment"]?.let { put("prepayExtra", it); put("prepayExtraFrequency", a["extra_payment_frequency"] ?: "MONTHLY") }
                        a["prepayment_mode"]?.let { put("prepayMode", it) }
                    },
                    question = "EMI on ${money(a.getValue("principal"))} at ${a["annual_rate"]}% for $term",
                    answer = "${money(result.monthlyPayment)}/month",
                    understood = listOfNotNull(
                        "Loan" to money(a.getValue("principal")), "Rate" to "${a["annual_rate"]}%", "Tenure" to term,
                        a["prepayment"]?.let { "Prepay" to "${money(it)} in month ${a["prepayment_month"] ?: "12"}" },
                        a["extra_payment"]?.let {
                            "Extra" to "${money(it)} ${if (a["extra_payment_frequency"] == "YEARLY") "yearly" else "monthly"}"
                        },
                    ),
                )
            }
            ToolNames.SIP -> {
                val mode = SipMode.valueOf(a["mode"] ?: "SIP")
                val step = a["step_up_percent"].orEmpty()
                val result = SipCalc.calculate(mode, a.getValue("amount"), a.getValue("annual_return"), a.getValue("years"), step)
                if (result.futureValue <= 0) return null
                val years = duration(a.getValue("years"), "years")
                QuickAnswer(
                    toolId = id,
                    inputs = mapOf(
                        "mode" to mode.name, "amount" to a.getValue("amount"), "rate" to a.getValue("annual_return"),
                        "years" to a.getValue("years"), "stepUp" to step,
                    ),
                    question = when (mode) {
                        SipMode.SIP -> "SIP of ${money(a.getValue("amount"))}/month at ${a["annual_return"]}% for $years" +
                            if (step.isNotEmpty()) ", +$step% a year" else ""
                        SipMode.LUMPSUM -> "Lumpsum ${money(a.getValue("amount"))} at ${a["annual_return"]}% for $years"
                    },
                    answer = money(result.futureValue),
                    understood = listOfNotNull(
                        (if (mode == SipMode.SIP) "Monthly" else "Lumpsum") to money(a.getValue("amount")),
                        "Return" to "${a["annual_return"]}%", "Time" to years,
                        if (step.isNotEmpty()) "Step-up" to "$step%/yr" else null,
                    ),
                )
            }
            ToolNames.COMPOUND_INTEREST, ToolNames.SIMPLE_INTEREST, ToolNames.FIXED_DEPOSIT -> interestAnswer(id)
            ToolNames.RECURRING_DEPOSIT -> {
                val inYears = a["time_unit"] != "months"
                val interval = RecurringInterval.valueOf(a["interval"] ?: "MONTHLY")
                val frequency = a["compounding"]?.let { CompoundingFrequency.valueOf(it) } ?: CompoundingFrequency.Quarterly
                val result = RecurringDepositCalc.calculate(a.getValue("installment"), a.getValue("annual_rate"), a.getValue("time"), inYears, interval, frequency)
                val term = duration(a.getValue("time"), a["time_unit"])
                val inputs = linkedMapOf(
                    "principal" to a.getValue("installment"), "rate" to a.getValue("annual_rate"), "time" to a.getValue("time"),
                    "isTimeInYears" to inYears.toString(), "interval" to interval.name,
                )
                a["compounding"]?.let { inputs["frequency"] = it }
                QuickAnswer(
                    toolId = id,
                    inputs = inputs,
                    question = "RD of ${money(a.getValue("installment"))} ${interval.label.lowercase()} at ${a["annual_rate"]}% for $term",
                    answer = money(result.amount),
                    understood = listOf(
                        "Installment" to money(a.getValue("installment")), "Every" to interval.label,
                        "Rate" to "${a["annual_rate"]}%", "Time" to term,
                    ),
                )
            }
            ToolNames.BMI -> {
                val result = BmiCalc.calculate(a.getValue("weight_kg"), a.getValue("height_cm")) ?: return null
                QuickAnswer(
                    toolId = id,
                    inputs = mapOf("weight" to a.getValue("weight_kg"), "height" to a.getValue("height_cm")),
                    question = "BMI for ${a["weight_kg"]} kg, ${a["height_cm"]} cm",
                    answer = "${CalcFormat.number(result.bmi, 1)} · ${result.category.label}",
                    understood = listOf("Weight" to "${a["weight_kg"]} kg", "Height" to "${a["height_cm"]} cm"),
                )
            }
            ToolNames.CALORIES -> {
                val gender = Gender.fromLabel(a["gender"] ?: "Male")
                val activity = ActivityLevel.fromLabel(a["activity"] ?: "Sedentary")
                val result = CalorieCalc.calculate(a.getValue("age"), a.getValue("weight_kg"), a.getValue("height_cm"), gender, activity) ?: return null
                QuickAnswer(
                    toolId = id,
                    inputs = mapOf(
                        "age" to a.getValue("age"), "gender" to gender.label, "activity" to activity.label,
                        "height" to a.getValue("height_cm"), "weight" to a.getValue("weight_kg"),
                    ),
                    question = "Daily calories, ${a["age"]} y ${gender.label.lowercase()}, ${activity.label.lowercase()}",
                    answer = "${CalcFormat.number(result.calories, 0)} kcal/day",
                    understood = listOf(
                        "Age" to "${a["age"]} y", "Gender" to gender.label, "Weight" to "${a["weight_kg"]} kg",
                        "Height" to "${a["height_cm"]} cm", "Activity" to activity.label,
                    ),
                )
            }
            ToolNames.IDEAL_WEIGHT -> {
                val gender = Gender.fromLabel(a["gender"] ?: "Male")
                val result = IdealWeightCalc.calculate(a.getValue("height_cm"), gender) ?: return null
                QuickAnswer(
                    toolId = id,
                    inputs = mapOf("height" to a.getValue("height_cm"), "gender" to gender.label),
                    question = "Ideal weight, ${a["height_cm"]} cm ${gender.label.lowercase()}",
                    answer = "${CalcFormat.number(result, 1)} kg",
                    understood = listOf("Height" to "${a["height_cm"]} cm", "Gender" to gender.label),
                )
            }
            ToolNames.PERCENTAGE -> percentageAnswer(id)
            ToolNames.DISCOUNT -> {
                val second = a["extra_discount_percent"].orEmpty()
                val flat = a["flat_off"].orEmpty()
                val result = DiscountCalc.calculate(a.getValue("price"), a.getValue("discount_percent"), second, flat) ?: return null
                val off = buildString {
                    append("${a["discount_percent"]}%")
                    if (second.isNotEmpty()) append(" + $second%")
                    if (flat.isNotEmpty()) append(" + ${money(flat)}")
                }
                QuickAnswer(
                    toolId = id,
                    inputs = mapOf("price" to a.getValue("price"), "discount" to a.getValue("discount_percent"), "secondDiscount" to second, "flatOff" to flat),
                    question = "${money(a.getValue("price"))} with $off off",
                    answer = money(result.finalPrice),
                    understood = listOfNotNull(
                        "Price" to money(a.getValue("price")), "Discount" to "${a["discount_percent"]}%",
                        if (second.isNotEmpty()) "Extra" to "$second%" else null,
                        if (flat.isNotEmpty()) "Flat off" to money(flat) else null,
                    ),
                )
            }
            ToolNames.GST -> {
                val mode = GstMode.fromKey(a["mode"])
                val rate = a["rate"] ?: "18"
                val result = GstCalc.calculate(a.getValue("amount").toDouble(), rate.toDouble(), mode) ?: return null
                QuickAnswer(
                    toolId = id,
                    inputs = mapOf("mode" to mode.key, "amount" to a.getValue("amount"), "rate" to rate),
                    question = when (mode) {
                        GstMode.Add -> "${money(a.getValue("amount"))} + $rate% GST"
                        GstMode.Remove -> "${money(a.getValue("amount"))} incl. $rate% GST"
                    },
                    answer = when (mode) {
                        GstMode.Add -> money(result.gross)
                        GstMode.Remove -> "${money(result.net)} before GST"
                    },
                    understood = listOf("Amount" to money(a.getValue("amount")), "GST" to "$rate%", "Mode" to mode.label),
                )
            }
            ToolNames.SPLIT_BILL -> {
                val tip = a["tip_percent"].orEmpty()
                val roundUp = a["round_up"] == "true"
                val people = a.getValue("people").toInt()
                val result = SplitBillCalc.calculate(a.getValue("bill").toDouble(), people, tip.ifEmpty { "0" }.toDouble(), roundUp) ?: return null
                QuickAnswer(
                    toolId = id,
                    inputs = mapOf("bill" to a.getValue("bill"), "people" to people.toString(), "tip" to tip, "roundUp" to roundUp.toString()),
                    question = "${money(a.getValue("bill"))} split $people ways" + if (tip.isNotEmpty()) " with $tip% tip" else "",
                    answer = "${money(result.perPerson)} each",
                    understood = listOfNotNull(
                        "Bill" to money(a.getValue("bill")), "People" to people.toString(),
                        if (tip.isNotEmpty()) "Tip" to "$tip%" else null,
                    ),
                )
            }
            ToolNames.CONVERT_UNITS -> {
                val category = UnitCategory.entries.first { it.key == a["category"] }
                val from = category.units.first { it.id == a["from_unit"] }
                val to = category.units.first { it.id == a["to_unit"] }
                QuickAnswers.conversionAnswer(QuickAnswers.Conversion(a.getValue("value"), category, from, to))
            }
            ToolNames.AGE -> {
                val dob = LocalDate.parse(a.getValue("date_of_birth"))
                val asOf = a["as_of"]?.let(LocalDate::parse) ?: today
                val result = AgeCalc.calculate(dob, asOf) ?: return null
                QuickAnswer(
                    toolId = id,
                    inputs = buildMap {
                        put("dob", dob.toString())
                        a["as_of"]?.let { put("asOf", it) }
                    },
                    question = "Age if born on ${date(dob.toString())}" + (a["as_of"]?.let { " on ${date(it)}" } ?: ""),
                    answer = "${result.years} y ${result.months} m ${result.days} d",
                    understood = listOfNotNull(
                        "Born" to date(dob.toString()),
                        a["as_of"]?.let { "As of" to date(it) },
                    ),
                )
            }
            ToolNames.DATES -> datesAnswer(id)
            else -> null
        }
    }.getOrNull()
}

private fun ToolCall.interestAnswer(id: String): QuickAnswer? {
    val a = arguments
    val inYears = a["time_unit"] != "months"
    val frequency = a["compounding"]?.let { CompoundingFrequency.valueOf(it) }
    val (principal, rate, time) = Triple(a.getValue("principal"), a.getValue("annual_rate"), a.getValue("time"))
    val result = when (name) {
        ToolNames.SIMPLE_INTEREST -> InterestCalc.simple(principal, rate, time, inYears)
        ToolNames.FIXED_DEPOSIT -> InterestCalc.fixedDeposit(principal, rate, time, inYears, frequency ?: CompoundingFrequency.Quarterly)
        else -> InterestCalc.compound(principal, rate, time, inYears, frequency ?: CompoundingFrequency.Annually)
    }
    if (result.amount.isNaN() || result.amount <= 0) return null
    val term = duration(time, a["time_unit"])
    val label = when (name) {
        ToolNames.SIMPLE_INTEREST -> "Simple interest"
        ToolNames.FIXED_DEPOSIT -> "FD"
        else -> "Compound interest"
    }
    val inputs = linkedMapOf("principal" to principal, "rate" to rate, "time" to time, "isTimeInYears" to inYears.toString())
    frequency?.let { inputs["frequency"] = it.name }
    return QuickAnswer(
        toolId = id,
        inputs = inputs,
        question = "$label on ${money(principal)} at $rate% for $term" + (frequency?.let { ", ${frequencyLabel[it.name]}" } ?: ""),
        answer = if (name == ToolNames.SIMPLE_INTEREST) "${money(result.interest)} interest" else "${money(result.amount)} at maturity",
        understood = listOfNotNull(
            "Amount" to money(principal), "Rate" to "$rate%", "Time" to term,
            frequency?.let { (if (name == ToolNames.FIXED_DEPOSIT) "Payout" else "Compounding") to frequencyLabel.getValue(it.name) },
        ),
    )
}

private fun ToolCall.percentageAnswer(id: String): QuickAnswer? {
    val a = arguments
    val mode = a["mode"] ?: "percent_of"
    val x = a.getValue("x")
    val y = a.getValue("y")
    val (xv, yv) = x.toDouble() to y.toDouble()
    val direction = ChangeDirection.fromKey(a["direction"])
    val (question, answer) = when (mode) {
        "percent_of" -> "$x% of ${CalcFormat.number(yv)}" to CalcFormat.number(PercentageCalc.percentOf(xv, yv))
        "what_percent" -> "${CalcFormat.number(xv)} as a % of ${CalcFormat.number(yv)}" to
            "${CalcFormat.number(PercentageCalc.whatPercent(xv, yv) ?: return null)}%"
        "change" -> "% change from ${CalcFormat.number(xv)} to ${CalcFormat.number(yv)}" to
            (PercentageCalc.percentChange(xv, yv) ?: return null).let { (if (it > 0) "+" else "") + CalcFormat.number(it) + "%" }
        "apply_change" -> "${CalcFormat.number(xv)} ${if (direction == ChangeDirection.Decrease) "−" else "+"} $y%" to
            CalcFormat.number(PercentageCalc.applyChange(xv, yv, direction))
        else -> return null
    }
    return QuickAnswer(
        toolId = id,
        inputs = mapOf("mode" to mode, "first" to x, "second" to y, "direction" to direction.key),
        question = question,
        answer = answer,
        understood = listOf("X" to x, "Y" to y),
    )
}

private fun ToolCall.datesAnswer(id: String): QuickAnswer? {
    val a = arguments
    val start = LocalDate.parse(a.getValue("start_date"))
    return if (a["mode"] == "add") {
        val amount = a.getValue("amount")
        val unit = DateUnit.fromKey(a["unit"])
        val subtract = a["subtract"] == "true"
        val result = DateCalc.add(start, amount.toLong(), unit, subtract)
        QuickAnswer(
            toolId = id,
            inputs = mapOf(
                "mode" to "add", "start" to start.toString(), "amount" to amount, "unit" to unit.key,
                "subtract" to subtract.toString(),
            ),
            question = "$amount ${unit.key} ${if (subtract) "before" else "after"} ${date(start.toString())}",
            answer = result.format(DateTimeFormatter.ofPattern("EEE, d MMM yyyy", Locale.ENGLISH)),
            understood = listOf("From" to date(start.toString()), if (subtract) "Minus" to "$amount ${unit.key}" else "Plus" to "$amount ${unit.key}"),
        )
    } else {
        val end = LocalDate.parse(a.getValue("end_date"))
        val diff = DateCalc.between(start, end, a["include_end_date"] == "true")
        QuickAnswer(
            toolId = id,
            inputs = mapOf(
                "mode" to "between", "start" to start.toString(), "end" to end.toString(),
                "includeEnd" to (a["include_end_date"] == "true").toString(),
            ),
            question = "Days from ${date(start.toString())} to ${date(end.toString())}",
            answer = "${CalcFormat.number(diff.totalDays.toDouble(), 0)} days",
            understood = listOf("From" to date(start.toString()), "To" to date(end.toString())),
        )
    }
}
