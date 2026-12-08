package com.brohit.truecalc.domain.calc.ask

import java.util.Locale

/**
 * Every piece of fixed wording in an Ask answer (question, answer, chip labels). The domain only
 * names the text; the UI maps each entry to a string resource (`ask_*` in strings.xml, same
 * order of `%n$s` arguments). [english] is the default used by tests and non-Android callers.
 */
enum class AskText(val english: String) {
    // Chip labels
    L_LOAN("Loan"), L_RATE("Rate"), L_TENURE("Tenure"), L_PREPAY("Prepay"), L_EXTRA("Extra"),
    L_MONTHLY("Monthly"), L_LUMPSUM("Lumpsum"), L_RETURN("Return"), L_TIME("Time"), L_STEP_UP("Step-up"),
    L_INSTALLMENT("Installment"), L_EVERY("Every"), L_WEIGHT("Weight"), L_HEIGHT("Height"), L_AGE("Age"),
    L_GENDER("Gender"), L_ACTIVITY("Activity"), L_PRICE("Price"), L_DISCOUNT("Discount"), L_FLAT_OFF("Flat off"),
    L_AMOUNT("Amount"), L_GST("GST"), L_MODE("Mode"), L_BILL("Bill"), L_PEOPLE("People"), L_TIP("Tip"),
    L_BORN("Born"), L_AS_OF("As of"), L_FROM("From"), L_TO("To"), L_MINUS("Minus"), L_PLUS("Plus"),
    L_PAYOUT("Payout"), L_COMPOUNDING("Compounding"), L_VALUE("Value"),

    // Shared fragments
    DUR_YEAR("1 year"), DUR_YEARS("%1\$s years"), DUR_MONTH("1 month"), DUR_MONTHS("%1\$s months"),
    KG("%1\$s kg"), CM("%1\$s cm"), YEARS_SHORT("%1\$s y"), PER_YEAR("%1\$s/yr"),
    IN_MONTH("%1\$s in month %2\$s"), EXTRA_MONTHLY("%1\$s monthly"), EXTRA_YEARLY("%1\$s yearly"),

    // EMI
    EMI_Q("EMI on %1\$s at %2\$s for %3\$s"), EMI_A("%1\$s/month"),
    EMI_A_SAVED("%1\$s/month, saves %2\$s interest"),

    // SIP / lumpsum
    SIP_Q("SIP of %1\$s/month at %2\$s for %3\$s"), SIP_Q_STEP("SIP of %1\$s/month at %2\$s for %3\$s, +%4\$s a year"),
    LUMPSUM_Q("Lumpsum %1\$s at %2\$s for %3\$s"),

    // Interest, FD, RD
    K_SIMPLE("Simple interest"), K_FD("FD"), K_COMPOUND("Compound interest"),
    INT_Q("%1\$s on %2\$s at %3\$s for %4\$s"), INT_Q_FREQ("%1\$s on %2\$s at %3\$s for %4\$s, %5\$s"),
    INT_A_SIMPLE("%1\$s interest"), INT_A_MATURITY("%1\$s at maturity"),
    RD_Q("RD of %1\$s %2\$s at %3\$s for %4\$s"),
    F_YEARLY("yearly"), F_HALF_YEARLY("half-yearly"), F_QUARTERLY("quarterly"), F_MONTHLY("monthly"), F_DAILY("daily"),
    I_DAILY("Daily"), I_WEEKLY("Weekly"), I_MONTHLY("Monthly"), I_QUARTERLY("Quarterly"),
    I_HALF_YEARLY("Half-Yearly"), I_YEARLY("Yearly"),

    // Health
    BMI_Q("BMI for %1\$s kg, %2\$s cm"), BMI_A("%1\$s · %2\$s"),
    BMI_UNDERWEIGHT("Underweight"), BMI_NORMAL("Normal weight"), BMI_OVERWEIGHT("Overweight"), BMI_OBESITY("Obesity"),
    G_MALE("Male"), G_FEMALE("Female"),
    ACT_SEDENTARY("Sedentary"), ACT_LIGHT("Lightly active"), ACT_MODERATE("Moderately active"),
    ACT_VERY("Very active"), ACT_EXTRA("Extra active"),
    CAL_Q("Daily calories, %1\$s y %2\$s, %3\$s"), CAL_A("%1\$s kcal/day"),
    IDEAL_Q("Ideal weight, %1\$s cm %2\$s"), IDEAL_A("%1\$s kg"),

    // Percentage
    PCT_OF("%1\$s of %2\$s"), PCT_WHAT("%1\$s as a %% of %2\$s"), PCT_CHANGE("%% change from %1\$s to %2\$s"),

    // Discount, GST, split
    DISC_Q("%1\$s with %2\$s off"),
    GST_ADD("Add GST"), GST_REMOVE("Remove GST"),
    GST_Q_ADD("%1\$s + %2\$s GST"), GST_Q_REMOVE("%1\$s incl. %2\$s GST"), GST_A_REMOVE("%1\$s before GST"),
    SPLIT_Q("%1\$s split %2\$s ways"), SPLIT_Q_TIP("%1\$s split %2\$s ways with %3\$s tip"), SPLIT_A("%1\$s each"),

    // Dates and conversion
    AGE_Q("Age if born on %1\$s"), AGE_Q_ON("Age if born on %1\$s on %2\$s"), AGE_A("%1\$s y %2\$s m %3\$s d"),
    U_DAYS("days"), U_WEEKS("weeks"), U_MONTHS("months"), U_YEARS("years"),
    DATE_AFTER("%1\$s %2\$s after %3\$s"), DATE_BEFORE("%1\$s %2\$s before %3\$s"),
    AMOUNT_UNIT("%1\$s %2\$s"),
    DAYS_Q("Days from %1\$s to %2\$s"), DAYS_A("%1\$s days"),
    CONV_Q("%1\$s in %2\$s"),
}

/** Resolves [AskText] to display text. The Android implementation maps each entry to a string resource. */
interface AskLabels {
    val locale: Locale get() = Locale.ENGLISH
    fun text(key: AskText, vararg args: String): String
}

/** English wording, straight from [AskText.english]. */
object EnglishAskLabels : AskLabels {
    override fun text(key: AskText, vararg args: String): String =
        if (args.isEmpty() && !key.english.contains('%')) key.english
        else String.format(Locale.ENGLISH, key.english, *args)
}
