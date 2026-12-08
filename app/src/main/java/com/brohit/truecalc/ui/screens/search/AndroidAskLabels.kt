package com.brohit.truecalc.ui.screens.search

import androidx.annotation.StringRes
import com.brohit.truecalc.R
import com.brohit.truecalc.domain.calc.ask.AskLabels
import com.brohit.truecalc.domain.calc.ask.AskText
import com.brohit.truecalc.ui.utils.StringProvider
import java.util.Locale

/** [AskLabels] backed by the `ask_*` string resources, in the language chosen in the app. */
class AndroidAskLabels(private val strings: StringProvider) : AskLabels {
    override val locale: Locale get() = strings.locale()
    override fun text(key: AskText, vararg args: String): String = strings.get(key.res(), *args)
}

@StringRes
private fun AskText.res(): Int = when (this) {
    AskText.L_LOAN -> R.string.ask_l_loan
    AskText.L_RATE -> R.string.ask_l_rate
    AskText.L_TENURE -> R.string.ask_l_tenure
    AskText.L_PREPAY -> R.string.ask_l_prepay
    AskText.L_EXTRA -> R.string.ask_l_extra
    AskText.L_MONTHLY -> R.string.ask_l_monthly
    AskText.L_LUMPSUM -> R.string.ask_l_lumpsum
    AskText.L_RETURN -> R.string.ask_l_return
    AskText.L_TIME -> R.string.ask_l_time
    AskText.L_STEP_UP -> R.string.ask_l_step_up
    AskText.L_INSTALLMENT -> R.string.ask_l_installment
    AskText.L_EVERY -> R.string.ask_l_every
    AskText.L_WEIGHT -> R.string.ask_l_weight
    AskText.L_HEIGHT -> R.string.ask_l_height
    AskText.L_AGE -> R.string.ask_l_age
    AskText.L_GENDER -> R.string.ask_l_gender
    AskText.L_ACTIVITY -> R.string.ask_l_activity
    AskText.L_PRICE -> R.string.ask_l_price
    AskText.L_DISCOUNT -> R.string.ask_l_discount
    AskText.L_FLAT_OFF -> R.string.ask_l_flat_off
    AskText.L_AMOUNT -> R.string.ask_l_amount
    AskText.L_GST -> R.string.ask_l_gst
    AskText.L_MODE -> R.string.ask_l_mode
    AskText.L_BILL -> R.string.ask_l_bill
    AskText.L_PEOPLE -> R.string.ask_l_people
    AskText.L_TIP -> R.string.ask_l_tip
    AskText.L_BORN -> R.string.ask_l_born
    AskText.L_AS_OF -> R.string.ask_l_as_of
    AskText.L_FROM -> R.string.ask_l_from
    AskText.L_TO -> R.string.ask_l_to
    AskText.L_MINUS -> R.string.ask_l_minus
    AskText.L_PLUS -> R.string.ask_l_plus
    AskText.L_PAYOUT -> R.string.ask_l_payout
    AskText.L_COMPOUNDING -> R.string.ask_l_compounding
    AskText.L_VALUE -> R.string.ask_l_value
    AskText.DUR_YEAR -> R.string.ask_dur_year
    AskText.DUR_YEARS -> R.string.ask_dur_years
    AskText.DUR_MONTH -> R.string.ask_dur_month
    AskText.DUR_MONTHS -> R.string.ask_dur_months
    AskText.KG -> R.string.ask_kg
    AskText.CM -> R.string.ask_cm
    AskText.YEARS_SHORT -> R.string.ask_years_short
    AskText.PER_YEAR -> R.string.ask_per_year
    AskText.IN_MONTH -> R.string.ask_in_month
    AskText.EXTRA_MONTHLY -> R.string.ask_extra_monthly
    AskText.EXTRA_YEARLY -> R.string.ask_extra_yearly
    AskText.EMI_Q -> R.string.ask_emi_q
    AskText.EMI_A -> R.string.ask_emi_a
    AskText.EMI_A_SAVED -> R.string.ask_emi_a_saved
    AskText.SIP_Q -> R.string.ask_sip_q
    AskText.SIP_Q_STEP -> R.string.ask_sip_q_step
    AskText.LUMPSUM_Q -> R.string.ask_lumpsum_q
    AskText.K_SIMPLE -> R.string.ask_k_simple
    AskText.K_FD -> R.string.ask_k_fd
    AskText.K_COMPOUND -> R.string.ask_k_compound
    AskText.INT_Q -> R.string.ask_int_q
    AskText.INT_Q_FREQ -> R.string.ask_int_q_freq
    AskText.INT_A_SIMPLE -> R.string.ask_int_a_simple
    AskText.INT_A_MATURITY -> R.string.ask_int_a_maturity
    AskText.RD_Q -> R.string.ask_rd_q
    AskText.F_YEARLY -> R.string.ask_f_yearly
    AskText.F_HALF_YEARLY -> R.string.ask_f_half_yearly
    AskText.F_QUARTERLY -> R.string.ask_f_quarterly
    AskText.F_MONTHLY -> R.string.ask_f_monthly
    AskText.F_DAILY -> R.string.ask_f_daily
    AskText.I_DAILY -> R.string.ask_i_daily
    AskText.I_WEEKLY -> R.string.ask_i_weekly
    AskText.I_MONTHLY -> R.string.ask_i_monthly
    AskText.I_QUARTERLY -> R.string.ask_i_quarterly
    AskText.I_HALF_YEARLY -> R.string.ask_i_half_yearly
    AskText.I_YEARLY -> R.string.ask_i_yearly
    AskText.BMI_Q -> R.string.ask_bmi_q
    AskText.BMI_A -> R.string.ask_bmi_a
    AskText.BMI_UNDERWEIGHT -> R.string.ask_bmi_underweight
    AskText.BMI_NORMAL -> R.string.ask_bmi_normal
    AskText.BMI_OVERWEIGHT -> R.string.ask_bmi_overweight
    AskText.BMI_OBESITY -> R.string.ask_bmi_obesity
    AskText.G_MALE -> R.string.ask_g_male
    AskText.G_FEMALE -> R.string.ask_g_female
    AskText.ACT_SEDENTARY -> R.string.ask_act_sedentary
    AskText.ACT_LIGHT -> R.string.ask_act_light
    AskText.ACT_MODERATE -> R.string.ask_act_moderate
    AskText.ACT_VERY -> R.string.ask_act_very
    AskText.ACT_EXTRA -> R.string.ask_act_extra
    AskText.CAL_Q -> R.string.ask_cal_q
    AskText.CAL_A -> R.string.ask_cal_a
    AskText.IDEAL_Q -> R.string.ask_ideal_q
    AskText.IDEAL_A -> R.string.ask_ideal_a
    AskText.PCT_OF -> R.string.ask_pct_of
    AskText.PCT_WHAT -> R.string.ask_pct_what
    AskText.PCT_CHANGE -> R.string.ask_pct_change
    AskText.DISC_Q -> R.string.ask_disc_q
    AskText.GST_ADD -> R.string.ask_gst_add
    AskText.GST_REMOVE -> R.string.ask_gst_remove
    AskText.GST_Q_ADD -> R.string.ask_gst_q_add
    AskText.GST_Q_REMOVE -> R.string.ask_gst_q_remove
    AskText.GST_A_REMOVE -> R.string.ask_gst_a_remove
    AskText.SPLIT_Q -> R.string.ask_split_q
    AskText.SPLIT_Q_TIP -> R.string.ask_split_q_tip
    AskText.SPLIT_A -> R.string.ask_split_a
    AskText.AGE_Q -> R.string.ask_age_q
    AskText.AGE_Q_ON -> R.string.ask_age_q_on
    AskText.AGE_A -> R.string.ask_age_a
    AskText.U_DAYS -> R.string.ask_u_days
    AskText.U_WEEKS -> R.string.ask_u_weeks
    AskText.U_MONTHS -> R.string.ask_u_months
    AskText.U_YEARS -> R.string.ask_u_years
    AskText.DATE_AFTER -> R.string.ask_date_after
    AskText.DATE_BEFORE -> R.string.ask_date_before
    AskText.AMOUNT_UNIT -> R.string.ask_amount_unit
    AskText.DAYS_Q -> R.string.ask_days_q
    AskText.DAYS_A -> R.string.ask_days_a
    AskText.CONV_Q -> R.string.ask_conv_q
}
