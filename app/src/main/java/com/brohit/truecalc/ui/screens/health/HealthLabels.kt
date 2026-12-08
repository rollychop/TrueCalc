package com.brohit.truecalc.ui.screens.health

import androidx.annotation.StringRes
import com.brohit.truecalc.R
import com.brohit.truecalc.domain.calc.ActivityLevel
import com.brohit.truecalc.domain.calc.BmiCategory
import com.brohit.truecalc.domain.calc.Gender

/**
 * String resources for the domain enums' user-facing labels. The domain `label`s stay English
 * because history restoration keys on them.
 */
@StringRes
fun Gender.labelRes(): Int = when (this) {
    Gender.Male -> R.string.gender_male
    Gender.Female -> R.string.gender_female
}

@StringRes
fun ActivityLevel.labelRes(): Int = when (this) {
    ActivityLevel.Sedentary -> R.string.activity_sedentary
    ActivityLevel.LightlyActive -> R.string.activity_light
    ActivityLevel.ModeratelyActive -> R.string.activity_moderate
    ActivityLevel.VeryActive -> R.string.activity_very
    ActivityLevel.ExtraActive -> R.string.activity_extra
}

@StringRes
fun BmiCategory.labelRes(): Int = when (this) {
    BmiCategory.Underweight -> R.string.bmi_underweight
    BmiCategory.Normal -> R.string.bmi_normal
    BmiCategory.Overweight -> R.string.bmi_overweight
    BmiCategory.Obesity -> R.string.bmi_obesity
}
