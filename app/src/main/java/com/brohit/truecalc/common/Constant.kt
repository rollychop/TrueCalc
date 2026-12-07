package com.brohit.truecalc.common

import java.text.NumberFormat
import java.util.Locale

object Constant {
    const val BASE_URL: String = ""
    const val DATA_STORE_NAME = "true_calc_store"
    const val PRIVACY_POLICY_URL = "https://github.com/rollychop/TrueCalc/blob/master/PRIVACY.md"
    const val SOURCE_CODE_URL = "https://github.com/rollychop/TrueCalc"
    const val DEVELOPER_URL = "https://github.com/rollychop"
    val IndiaEnglishLocale: Locale = Locale.Builder()
        .setRegion("in")
        .setLanguage("en")
        .build()
    val INRFormatter: NumberFormat = NumberFormat.getCurrencyInstance(IndiaEnglishLocale)

}