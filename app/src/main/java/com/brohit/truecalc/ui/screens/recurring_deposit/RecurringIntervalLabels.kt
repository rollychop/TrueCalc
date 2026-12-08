package com.brohit.truecalc.ui.screens.recurring_deposit

import androidx.annotation.StringRes
import com.brohit.truecalc.R
import com.brohit.truecalc.domain.calc.RecurringInterval

/** String resource for a [RecurringInterval]'s user-facing label (the domain `label` stays English). */
@StringRes
fun RecurringInterval.labelRes(): Int = when (this) {
    RecurringInterval.DAILY -> R.string.freq_daily
    RecurringInterval.WEEKLY -> R.string.freq_weekly
    RecurringInterval.MONTHLY -> R.string.freq_monthly
    RecurringInterval.QUARTERLY -> R.string.freq_quarterly
    RecurringInterval.HALF_YEARLY -> R.string.freq_half_yearly
    RecurringInterval.YEARLY -> R.string.freq_yearly
}
