package com.brohit.truecalc.ui.screens.everyday.percentage

import com.brohit.truecalc.R
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.brohit.truecalc.domain.calc.ChangeDirection
import androidx.annotation.StringRes
import com.brohit.truecalc.domain.calc.PercentageMode
import com.brohit.truecalc.domain.model.TextFieldState
import com.brohit.truecalc.ui.components.tool.BreakdownRow

class PercentageInputState {
    var mode by mutableStateOf(PercentageMode.PercentOf)

    /** X: the percentage (X% of Y), the part (X of Y), the start value (change) or the value (apply). */
    val first = TextFieldState()

    /** Y: the value, the whole, the end value, or the percentage to apply. */
    val second = TextFieldState()
    var direction by mutableStateOf(ChangeDirection.Increase)

    fun reset() {
        mode = PercentageMode.PercentOf
        first.reset()
        second.reset()
        direction = ChangeDirection.Increase
    }
}

/** Field labels and suffixes for a mode. */
data class PercentageFieldLabels(
    @StringRes val first: Int,
    val firstSuffix: String?,
    @StringRes val second: Int,
    val secondSuffix: String?,
)

fun PercentageMode.fieldLabels(): PercentageFieldLabels = when (this) {
    PercentageMode.PercentOf -> PercentageFieldLabels(R.string.pct_field_percentage, "%", R.string.pct_field_of_value, null)
    PercentageMode.WhatPercent -> PercentageFieldLabels(R.string.pct_field_value, null, R.string.pct_field_total, null)
    PercentageMode.Change -> PercentageFieldLabels(R.string.pct_field_from, null, R.string.pct_field_to, null)
    PercentageMode.ApplyChange -> PercentageFieldLabels(R.string.pct_field_value, null, R.string.pct_field_percentage, "%")
}

data class PercentageResultState(
    val label: String = "Result",
    /** Formatted answer; null when there is no result. */
    val value: String? = null,
    val caption: String? = null,
    val rows: List<BreakdownRow> = emptyList(),
    /** Shown in the hero when the inputs are complete but the answer is undefined. */
    val emptyText: String = "Enter both values to see the result",
    val shareText: String? = null,
    /** Part and whole for the part/remainder bar (X% of Y, X of Y); null when not drawable. */
    val part: Double? = null,
    val whole: Double? = null,
    /** Before/after for change modes; [changeSign] is -1, 0 or 1. Null when not a change mode. */
    val before: String? = null,
    val after: String? = null,
    val changeText: String? = null,
    val changeSign: Int = 0,
)
