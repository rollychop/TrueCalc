package com.brohit.truecalc.ui.screens.everyday.date

import androidx.annotation.StringRes
import com.brohit.truecalc.R
import com.brohit.truecalc.domain.calc.DateCalcMode
import com.brohit.truecalc.domain.calc.DateUnit

/** String resources for the domain enums' user-facing labels (the domain `label`s stay English). */
@StringRes
fun DateCalcMode.labelRes(): Int = when (this) {
    DateCalcMode.Between -> R.string.dc_mode_between
    DateCalcMode.AddSubtract -> R.string.dc_mode_add
}

@StringRes
fun DateUnit.labelRes(): Int = when (this) {
    DateUnit.Days -> R.string.dc_unit_days
    DateUnit.Weeks -> R.string.dc_unit_weeks
    DateUnit.Months -> R.string.dc_unit_months
    DateUnit.Years -> R.string.dc_unit_years
}

/** Plural resource for a count of this unit ("1 day", "3 days"). */
@androidx.annotation.PluralsRes
fun DateUnit.pluralRes(): Int = when (this) {
    DateUnit.Days -> R.plurals.n_days
    DateUnit.Weeks -> R.plurals.n_weeks
    DateUnit.Months -> R.plurals.n_months
    DateUnit.Years -> R.plurals.n_years
}
