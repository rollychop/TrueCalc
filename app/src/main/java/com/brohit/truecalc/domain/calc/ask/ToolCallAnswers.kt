package com.brohit.truecalc.domain.calc.ask

import com.brohit.truecalc.domain.calc.ActivityLevel
import com.brohit.truecalc.domain.calc.AgeCalc
import com.brohit.truecalc.domain.calc.BmiCalc
import com.brohit.truecalc.domain.calc.BmiCategory
import com.brohit.truecalc.domain.calc.CalcFormat
import com.brohit.truecalc.domain.calc.CalorieCalc
import com.brohit.truecalc.domain.calc.ChangeDirection
import com.brohit.truecalc.domain.calc.CompoundingFrequency
import com.brohit.truecalc.domain.calc.DateCalc
import com.brohit.truecalc.domain.calc.DateUnit
import com.brohit.truecalc.domain.calc.DiscountCalc
import com.brohit.truecalc.domain.calc.EmiCalc
import com.brohit.truecalc.domain.calc.EmiPrepayment
import com.brohit.truecalc.domain.calc.EmiPrepaymentCalc
import com.brohit.truecalc.domain.calc.PrepaymentFrequency
import com.brohit.truecalc.domain.calc.PrepaymentMode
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
import kotlin.math.roundToInt

/**
 * Answers for plain-language questions ("Ask"): [IntentParser] understands the query, the maths
 * comes from `domain/calc`, and each answer carries the tool's `restorationJson` inputs so it
 * opens the calculator already filled in.
 */
object Assistant {

    /** One answer per understood tool call; empty when the query isn't understood. */
    fun answers(query: String, today: LocalDate = LocalDate.now(), labels: AskLabels = EnglishAskLabels): List<QuickAnswer> {
        val calls = IntentParser.parse(query, today)
        val answers = calls.mapNotNull { it.toQuickAnswer(today, labels) }
        if (answers.size == calls.size && answers.isNotEmpty()) return answers
        // Only plain arithmetic ("12*7+3") is outside tools.json. Never fall back to looser
        // matching for words the parser refused: it would guess ("emi … 5 lakh down payment").
        return listOfNotNull(QuickAnswers.arithmetic(query))
    }
}

private fun money(value: Double) = "₹${CalcFormat.number(value)}"
private fun money(text: String) = money(text.toDouble())
private fun AskLabels.duration(time: String, unit: String?) = when {
    unit == "months" -> if (time == "1") text(AskText.DUR_MONTH) else text(AskText.DUR_MONTHS, time)
    else -> if (time == "1") text(AskText.DUR_YEAR) else text(AskText.DUR_YEARS, time)
}
private fun AskLabels.date(iso: String) = LocalDate.parse(iso).format(DateTimeFormatter.ofPattern("d MMM yyyy", locale))

private fun AskLabels.frequencyText(f: CompoundingFrequency) = text(
    when (f) {
        CompoundingFrequency.Annually -> AskText.F_YEARLY
        CompoundingFrequency.SemiAnnually -> AskText.F_HALF_YEARLY
        CompoundingFrequency.Quarterly -> AskText.F_QUARTERLY
        CompoundingFrequency.Monthly -> AskText.F_MONTHLY
        CompoundingFrequency.Daily -> AskText.F_DAILY
    },
)
private fun AskLabels.intervalText(i: RecurringInterval) = text(
    when (i) {
        RecurringInterval.DAILY -> AskText.I_DAILY
        RecurringInterval.WEEKLY -> AskText.I_WEEKLY
        RecurringInterval.MONTHLY -> AskText.I_MONTHLY
        RecurringInterval.QUARTERLY -> AskText.I_QUARTERLY
        RecurringInterval.HALF_YEARLY -> AskText.I_HALF_YEARLY
        RecurringInterval.YEARLY -> AskText.I_YEARLY
    },
)
private fun AskLabels.genderText(g: Gender) = text(if (g == Gender.Male) AskText.G_MALE else AskText.G_FEMALE)
private fun AskLabels.activityText(l: ActivityLevel) = text(
    when (l) {
        ActivityLevel.Sedentary -> AskText.ACT_SEDENTARY
        ActivityLevel.LightlyActive -> AskText.ACT_LIGHT
        ActivityLevel.ModeratelyActive -> AskText.ACT_MODERATE
        ActivityLevel.VeryActive -> AskText.ACT_VERY
        ActivityLevel.ExtraActive -> AskText.ACT_EXTRA
    },
)
private fun AskLabels.categoryText(c: BmiCategory) = text(
    when (c) {
        BmiCategory.Underweight -> AskText.BMI_UNDERWEIGHT
        BmiCategory.Normal -> AskText.BMI_NORMAL
        BmiCategory.Overweight -> AskText.BMI_OVERWEIGHT
        BmiCategory.Obesity -> AskText.BMI_OBESITY
    },
)
private fun AskLabels.gstMode(m: GstMode) = text(if (m == GstMode.Add) AskText.GST_ADD else AskText.GST_REMOVE)
private fun AskLabels.unitText(u: DateUnit) = text(
    when (u) {
        DateUnit.Days -> AskText.U_DAYS
        DateUnit.Weeks -> AskText.U_WEEKS
        DateUnit.Months -> AskText.U_MONTHS
        DateUnit.Years -> AskText.U_YEARS
    },
)

/**
 * Interest saved by the prepayment in an EMI call, or null when there is none or it saves
 * nothing ([EmiPrepaymentCalc]).
 */
private fun ToolCall.interestSaved(inYears: Boolean): Double? {
    val a = arguments
    val frequency = runCatching { PrepaymentFrequency.valueOf(a["extra_payment_frequency"] ?: "MONTHLY") }.getOrDefault(PrepaymentFrequency.MONTHLY)
    val plan = EmiPrepayment(
        oneTimeAmount = a["prepayment"]?.toDoubleOrNull() ?: 0.0,
        oneTimeMonth = a["prepayment_month"]?.toIntOrNull() ?: 12,
        recurringAmount = a["extra_payment"]?.toDoubleOrNull() ?: 0.0,
        recurringFrequency = frequency,
        mode = runCatching { PrepaymentMode.valueOf(a["prepayment_mode"] ?: "REDUCE_TENURE") }.getOrDefault(PrepaymentMode.REDUCE_TENURE),
    )
    if (plan.isEmpty) return null
    val months = (a.getValue("tenure").toDouble() * if (inYears) 12 else 1).roundToInt()
    val saved = EmiPrepaymentCalc.calculate(a.getValue("principal").toDouble(), a.getValue("annual_rate").toDouble(), months, plan)?.interestSaved
    return saved?.takeIf { it > 0.005 }
}

/**
 * The answer for this call: question, result, understood inputs and the restoration inputs of
 * its tool. Null when the tool is unknown or the inputs give no result (e.g. a date of birth in
 * the future).
 */
fun ToolCall.toQuickAnswer(today: LocalDate = LocalDate.now(), labels: AskLabels = EnglishAskLabels): QuickAnswer? = with(labels) {
    val a = arguments
    val id = toolId ?: return null
    runCatching {
        when (name) {
            ToolNames.EMI -> {
                val inYears = a["tenure_unit"] != "months"
                val result = EmiCalc.calculate(a.getValue("principal"), a.getValue("annual_rate"), a.getValue("tenure"), inYears)
                if (result.monthlyPayment.isNaN() || result.monthlyPayment <= 0) return null
                val term = duration(a.getValue("tenure"), a["tenure_unit"])
                val saved = interestSaved(inYears)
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
                    question = text(AskText.EMI_Q, money(a.getValue("principal")), "${a["annual_rate"]}%", term),
                    answer = if (saved == null) text(AskText.EMI_A, money(result.monthlyPayment))
                    else text(AskText.EMI_A_SAVED, money(result.monthlyPayment), money(saved)),
                    understood = listOfNotNull(
                        text(AskText.L_LOAN) to money(a.getValue("principal")), text(AskText.L_RATE) to "${a["annual_rate"]}%",
                        text(AskText.L_TENURE) to term,
                        a["prepayment"]?.let { text(AskText.L_PREPAY) to text(AskText.IN_MONTH, money(it), a["prepayment_month"] ?: "12") },
                        a["extra_payment"]?.let {
                            text(AskText.L_EXTRA) to text(
                                if (a["extra_payment_frequency"] == "YEARLY") AskText.EXTRA_YEARLY else AskText.EXTRA_MONTHLY, money(it),
                            )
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
                        SipMode.SIP ->
                            if (step.isNotEmpty()) text(AskText.SIP_Q_STEP, money(a.getValue("amount")), "${a["annual_return"]}%", years, "$step%")
                            else text(AskText.SIP_Q, money(a.getValue("amount")), "${a["annual_return"]}%", years)
                        SipMode.LUMPSUM -> text(AskText.LUMPSUM_Q, money(a.getValue("amount")), "${a["annual_return"]}%", years)
                    },
                    answer = money(result.futureValue),
                    understood = listOfNotNull(
                        text(if (mode == SipMode.SIP) AskText.L_MONTHLY else AskText.L_LUMPSUM) to money(a.getValue("amount")),
                        text(AskText.L_RETURN) to "${a["annual_return"]}%", text(AskText.L_TIME) to years,
                        if (step.isNotEmpty()) text(AskText.L_STEP_UP) to text(AskText.PER_YEAR, "$step%") else null,
                    ),
                )
            }
            ToolNames.COMPOUND_INTEREST, ToolNames.SIMPLE_INTEREST, ToolNames.FIXED_DEPOSIT -> interestAnswer(id, labels)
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
                    question = text(AskText.RD_Q, money(a.getValue("installment")), intervalText(interval).lowercase(this.locale), "${a["annual_rate"]}%", term),
                    answer = money(result.amount),
                    understood = listOf(
                        text(AskText.L_INSTALLMENT) to money(a.getValue("installment")), text(AskText.L_EVERY) to intervalText(interval),
                        text(AskText.L_RATE) to "${a["annual_rate"]}%", text(AskText.L_TIME) to term,
                    ),
                )
            }
            ToolNames.BMI -> {
                val result = BmiCalc.calculate(a.getValue("weight_kg"), a.getValue("height_cm")) ?: return null
                QuickAnswer(
                    toolId = id,
                    inputs = mapOf("weight" to a.getValue("weight_kg"), "height" to a.getValue("height_cm")),
                    question = text(AskText.BMI_Q, a.getValue("weight_kg"), a.getValue("height_cm")),
                    answer = text(AskText.BMI_A, CalcFormat.number(result.bmi, 1), categoryText(result.category)),
                    understood = listOf(
                        text(AskText.L_WEIGHT) to text(AskText.KG, a.getValue("weight_kg")),
                        text(AskText.L_HEIGHT) to text(AskText.CM, a.getValue("height_cm")),
                    ),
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
                    question = text(AskText.CAL_Q, a.getValue("age"), genderText(gender).lowercase(this.locale), activityText(activity).lowercase(this.locale)),
                    answer = text(AskText.CAL_A, CalcFormat.number(result.calories, 0)),
                    understood = listOf(
                        text(AskText.L_AGE) to text(AskText.YEARS_SHORT, a.getValue("age")), text(AskText.L_GENDER) to genderText(gender),
                        text(AskText.L_WEIGHT) to text(AskText.KG, a.getValue("weight_kg")),
                        text(AskText.L_HEIGHT) to text(AskText.CM, a.getValue("height_cm")), text(AskText.L_ACTIVITY) to activityText(activity),
                    ),
                )
            }
            ToolNames.IDEAL_WEIGHT -> {
                val gender = Gender.fromLabel(a["gender"] ?: "Male")
                val result = IdealWeightCalc.calculate(a.getValue("height_cm"), gender) ?: return null
                QuickAnswer(
                    toolId = id,
                    inputs = mapOf("height" to a.getValue("height_cm"), "gender" to gender.label),
                    question = text(AskText.IDEAL_Q, a.getValue("height_cm"), genderText(gender).lowercase(this.locale)),
                    answer = text(AskText.IDEAL_A, CalcFormat.number(result, 1)),
                    understood = listOf(text(AskText.L_HEIGHT) to text(AskText.CM, a.getValue("height_cm")), text(AskText.L_GENDER) to genderText(gender)),
                )
            }
            ToolNames.PERCENTAGE -> percentageAnswer(id, labels)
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
                    question = text(AskText.DISC_Q, money(a.getValue("price")), off),
                    answer = money(result.finalPrice),
                    understood = listOfNotNull(
                        text(AskText.L_PRICE) to money(a.getValue("price")), text(AskText.L_DISCOUNT) to "${a["discount_percent"]}%",
                        if (second.isNotEmpty()) text(AskText.L_EXTRA) to "$second%" else null,
                        if (flat.isNotEmpty()) text(AskText.L_FLAT_OFF) to money(flat) else null,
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
                        GstMode.Add -> text(AskText.GST_Q_ADD, money(a.getValue("amount")), "$rate%")
                        GstMode.Remove -> text(AskText.GST_Q_REMOVE, money(a.getValue("amount")), "$rate%")
                    },
                    answer = when (mode) {
                        GstMode.Add -> money(result.gross)
                        GstMode.Remove -> text(AskText.GST_A_REMOVE, money(result.net))
                    },
                    understood = listOf(text(AskText.L_AMOUNT) to money(a.getValue("amount")), text(AskText.L_GST) to "$rate%", text(AskText.L_MODE) to gstMode(mode)),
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
                    question = if (tip.isNotEmpty()) text(AskText.SPLIT_Q_TIP, money(a.getValue("bill")), people.toString(), "$tip%")
                    else text(AskText.SPLIT_Q, money(a.getValue("bill")), people.toString()),
                    answer = text(AskText.SPLIT_A, money(result.perPerson)),
                    understood = listOfNotNull(
                        text(AskText.L_BILL) to money(a.getValue("bill")), text(AskText.L_PEOPLE) to people.toString(),
                        if (tip.isNotEmpty()) text(AskText.L_TIP) to "$tip%" else null,
                    ),
                )
            }
            ToolNames.CONVERT_UNITS -> {
                val category = UnitCategory.entries.first { it.key == a["category"] }
                val from = category.units.first { it.id == a["from_unit"] }
                val to = category.units.first { it.id == a["to_unit"] }
                QuickAnswers.conversionAnswer(QuickAnswers.Conversion(a.getValue("value"), category, from, to), labels)
            }
            ToolNames.AGE -> {
                // Dates outside DateCalc.SUPPORTED_YEARS (e.g. from a model) give no answer.
                val dob = DateCalc.parseRestoredDate(a.getValue("date_of_birth")) ?: return null
                val asOf = a["as_of"]?.let { DateCalc.parseRestoredDate(it) ?: return null } ?: today
                val result = AgeCalc.calculate(dob, asOf) ?: return null
                QuickAnswer(
                    toolId = id,
                    inputs = buildMap {
                        put("dob", dob.toString())
                        a["as_of"]?.let { put("asOf", it) }
                    },
                    question = a["as_of"]?.let { text(AskText.AGE_Q_ON, date(dob.toString()), date(it)) } ?: text(AskText.AGE_Q, date(dob.toString())),
                    answer = text(AskText.AGE_A, result.years.toString(), result.months.toString(), result.days.toString()),
                    understood = listOfNotNull(
                        text(AskText.L_BORN) to date(dob.toString()),
                        a["as_of"]?.let { text(AskText.L_AS_OF) to date(it) },
                    ),
                )
            }
            ToolNames.DATES -> datesAnswer(id, labels)
            else -> null
        }
    }.getOrNull()
}

private fun ToolCall.interestAnswer(id: String, labels: AskLabels): QuickAnswer? = with(labels) {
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
    val label = text(
        when (name) {
            ToolNames.SIMPLE_INTEREST -> AskText.K_SIMPLE
            ToolNames.FIXED_DEPOSIT -> AskText.K_FD
            else -> AskText.K_COMPOUND
        },
    )
    val inputs = linkedMapOf("principal" to principal, "rate" to rate, "time" to time, "isTimeInYears" to inYears.toString())
    frequency?.let { inputs["frequency"] = it.name }
    QuickAnswer(
        toolId = id,
        inputs = inputs,
        question = frequency?.let { text(AskText.INT_Q_FREQ, label, money(principal), "$rate%", term, frequencyText(it)) }
            ?: text(AskText.INT_Q, label, money(principal), "$rate%", term),
        answer = if (name == ToolNames.SIMPLE_INTEREST) text(AskText.INT_A_SIMPLE, money(result.interest)) else text(AskText.INT_A_MATURITY, money(result.amount)),
        understood = listOfNotNull(
            text(AskText.L_AMOUNT) to money(principal), text(AskText.L_RATE) to "$rate%", text(AskText.L_TIME) to term,
            frequency?.let { text(AskText.L_COMPOUNDING) to frequencyText(it) },
        ),
    )
}

private fun ToolCall.percentageAnswer(id: String, labels: AskLabels): QuickAnswer? = with(labels) {
    val a = arguments
    val mode = a["mode"] ?: "percent_of"
    val x = a.getValue("x")
    val y = a.getValue("y")
    val (xv, yv) = x.toDouble() to y.toDouble()
    val direction = ChangeDirection.fromKey(a["direction"])
    val (question, answer) = when (mode) {
        "percent_of" -> text(AskText.PCT_OF, "$x%", CalcFormat.number(yv)) to CalcFormat.number(PercentageCalc.percentOf(xv, yv))
        "what_percent" -> text(AskText.PCT_WHAT, CalcFormat.number(xv), CalcFormat.number(yv)) to
            "${CalcFormat.number(PercentageCalc.whatPercent(xv, yv) ?: return null)}%"
        "change" -> text(AskText.PCT_CHANGE, CalcFormat.number(xv), CalcFormat.number(yv)) to
            (PercentageCalc.percentChange(xv, yv) ?: return null).let { (if (it > 0) "+" else "") + CalcFormat.number(it) + "%" }
        "apply_change" -> "${CalcFormat.number(xv)} ${if (direction == ChangeDirection.Decrease) "−" else "+"} $y%" to
            CalcFormat.number(PercentageCalc.applyChange(xv, yv, direction))
        else -> return null
    }
    QuickAnswer(
        toolId = id,
        inputs = mapOf("mode" to mode, "first" to x, "second" to y, "direction" to direction.key),
        question = question,
        answer = answer,
        understood = listOf("X" to x, "Y" to y),
    )
}

private fun ToolCall.datesAnswer(id: String, labels: AskLabels): QuickAnswer? = with(labels) {
    val a = arguments
    val start = DateCalc.parseRestoredDate(a.getValue("start_date")) ?: return null
    if (a["mode"] == "add") {
        val amount = a.getValue("amount")
        val unit = DateUnit.fromKey(a["unit"])
        val subtract = a["subtract"] == "true"
        val result = DateCalc.add(start, amount.toLong(), unit, subtract)
        if (result.year !in DateCalc.SUPPORTED_YEARS) return null
        QuickAnswer(
            toolId = id,
            inputs = mapOf(
                "mode" to "add", "start" to start.toString(), "amount" to amount, "unit" to unit.key,
                "subtract" to subtract.toString(),
            ),
            question = text(if (subtract) AskText.DATE_BEFORE else AskText.DATE_AFTER, amount, unitText(unit), date(start.toString())),
            answer = result.format(DateTimeFormatter.ofPattern("EEE, d MMM yyyy", locale)),
            understood = listOf(
                text(AskText.L_FROM) to date(start.toString()),
                text(if (subtract) AskText.L_MINUS else AskText.L_PLUS) to text(AskText.AMOUNT_UNIT, amount, unitText(unit)),
            ),
        )
    } else {
        val end = DateCalc.parseRestoredDate(a.getValue("end_date")) ?: return null
        val diff = DateCalc.between(start, end, a["include_end_date"] == "true")
        QuickAnswer(
            toolId = id,
            inputs = mapOf(
                "mode" to "between", "start" to start.toString(), "end" to end.toString(),
                "includeEnd" to (a["include_end_date"] == "true").toString(),
            ),
            question = text(AskText.DAYS_Q, date(start.toString()), date(end.toString())),
            answer = text(AskText.DAYS_A, CalcFormat.number(diff.totalDays.toDouble(), 0)),
            understood = listOf(text(AskText.L_FROM) to date(start.toString()), text(AskText.L_TO) to date(end.toString())),
        )
    }
}
