package com.brohit.truecalc.ui.screens.everyday.percentage

import androidx.annotation.StringRes
import com.brohit.truecalc.R
import com.brohit.truecalc.domain.calc.ChangeDirection
import com.brohit.truecalc.domain.calc.PercentageMode

/** String resources for the domain enums' user-facing labels (the domain `label`s stay English). */
@StringRes
fun PercentageMode.labelRes(): Int = when (this) {
    PercentageMode.PercentOf -> R.string.pct_mode_percent_of
    PercentageMode.WhatPercent -> R.string.pct_mode_what
    PercentageMode.Change -> R.string.pct_mode_change
    PercentageMode.ApplyChange -> R.string.pct_mode_apply
}

@StringRes
fun ChangeDirection.labelRes(): Int = when (this) {
    ChangeDirection.Increase -> R.string.pct_dir_increase
    ChangeDirection.Decrease -> R.string.pct_dir_decrease
}
