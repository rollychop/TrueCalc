package com.brohit.truecalc.ui.screens.everyday.calculator

import androidx.annotation.StringRes
import com.brohit.truecalc.R
import com.brohit.truecalc.domain.calc.EvalError

/** String resource for an [EvalError]'s display message (the domain `message` stays English). */
@StringRes
fun EvalError.messageRes(): Int = when (this) {
    EvalError.Malformed -> R.string.calc_err_malformed
    EvalError.DivideByZero -> R.string.calc_err_div_zero
    EvalError.Domain -> R.string.calc_err_domain
    EvalError.Overflow -> R.string.calc_err_overflow
}
