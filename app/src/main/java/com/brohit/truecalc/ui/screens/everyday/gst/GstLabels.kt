package com.brohit.truecalc.ui.screens.everyday.gst

import androidx.annotation.StringRes
import com.brohit.truecalc.R
import com.brohit.truecalc.domain.calc.GstMode

/** String resource for a [GstMode]'s user-facing label (the domain `label` stays English). */
@StringRes
fun GstMode.labelRes(): Int = when (this) {
    GstMode.Add -> R.string.gst_add
    GstMode.Remove -> R.string.gst_remove
}
