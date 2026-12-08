package com.brohit.truecalc.ui.screens.compund_interest

import androidx.annotation.StringRes
import com.brohit.truecalc.R
import com.brohit.truecalc.domain.calc.CompoundingFrequency

/**
 * User-facing label for a [CompoundingFrequency]. Fixed deposits talk about payout ("Yearly",
 * "Half-Yearly"), compound interest about compounding ("Annually", "Semi-Annually").
 *
 * @param context one of [CalculationType]'s constants.
 */
@StringRes
fun CompoundingFrequency.getLabelFor(context: String): Int {
    return when (context) {
        CalculationType.FIXED -> when (this) {
            CompoundingFrequency.Annually -> R.string.freq_yearly
            CompoundingFrequency.SemiAnnually -> R.string.freq_half_yearly
            CompoundingFrequency.Quarterly -> R.string.freq_quarterly
            CompoundingFrequency.Monthly -> R.string.freq_monthly
            CompoundingFrequency.Daily -> R.string.freq_daily_rare
        }

        else -> when (this) {
            CompoundingFrequency.Annually -> R.string.freq_annually
            CompoundingFrequency.SemiAnnually -> R.string.freq_semi_annually
            CompoundingFrequency.Quarterly -> R.string.freq_quarterly
            CompoundingFrequency.Monthly -> R.string.freq_monthly
            CompoundingFrequency.Daily -> R.string.freq_daily
        }
    }
}
