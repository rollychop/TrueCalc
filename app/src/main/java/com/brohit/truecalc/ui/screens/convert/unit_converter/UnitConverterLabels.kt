package com.brohit.truecalc.ui.screens.convert.unit_converter

import androidx.annotation.StringRes
import com.brohit.truecalc.R
import com.brohit.truecalc.domain.calc.UnitCategory

/** String resource for a [UnitCategory]'s user-facing label (the domain `label` stays English). */
@StringRes
fun UnitCategory.labelRes(): Int = when (this) {
    UnitCategory.Length -> R.string.uc_cat_length
    UnitCategory.Weight -> R.string.uc_cat_weight
    UnitCategory.Temperature -> R.string.uc_cat_temperature
    UnitCategory.Area -> R.string.uc_cat_area
    UnitCategory.Volume -> R.string.uc_cat_volume
    UnitCategory.Speed -> R.string.uc_cat_speed
    UnitCategory.Data -> R.string.uc_cat_data
    UnitCategory.Time -> R.string.uc_cat_time
}
