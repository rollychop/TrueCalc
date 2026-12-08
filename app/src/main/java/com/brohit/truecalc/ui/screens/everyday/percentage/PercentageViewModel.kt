package com.brohit.truecalc.ui.screens.everyday.percentage

import androidx.compose.ui.res.stringResource
import com.brohit.truecalc.R
import androidx.compose.runtime.snapshotFlow
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.navigation.toRoute
import com.brohit.truecalc.domain.HistoryManager
import com.brohit.truecalc.domain.calc.CalcFormat
import com.brohit.truecalc.domain.calc.ChangeDirection
import com.brohit.truecalc.domain.calc.PercentageCalc
import com.brohit.truecalc.domain.calc.PercentageMode
import com.brohit.truecalc.ui.components.tool.BreakdownRow
import com.brohit.truecalc.ui.navigation.Route
import com.brohit.truecalc.ui.utils.StringProvider
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.mapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.serialization.json.Json
import javax.inject.Inject

@HiltViewModel
class PercentageViewModel @Inject constructor(
    private val historyManager: HistoryManager,
    private val strings: StringProvider,
    savedStateHandle: SavedStateHandle,
) : ViewModel() {

    val inputState = PercentageInputState()

    init {
        val route: Route.Calculator.Percentage = savedStateHandle.toRoute()
        val restorationJson = route.restorationJson
        if (!restorationJson.isNullOrEmpty()) {
            try {
                val data = Json.decodeFromString<Map<String, String>>(restorationJson)
                inputState.mode = PercentageMode.fromKey(data["mode"])
                inputState.first.updateText(data["first"] ?: "")
                inputState.second.updateText(data["second"] ?: "")
                inputState.direction = ChangeDirection.fromKey(data["direction"])
            } catch (e: Exception) {
                // Ignore malformed history
            }
        }
    }

    fun reset() = inputState.reset()

    private data class Inputs(
        val mode: PercentageMode,
        val first: String,
        val second: String,
        val direction: ChangeDirection,
    )

    @OptIn(ExperimentalCoroutinesApi::class)
    val state: StateFlow<PercentageResultState> =
        snapshotFlow {
            Inputs(inputState.mode, inputState.first.text, inputState.second.text, inputState.direction)
        }
            .mapLatest { inputs ->
                val result = calculate(inputs)
                if (result.value != null) log(inputs, result)
                result
            }
            .flowOn(Dispatchers.Default)
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(), blank())

    private fun fmt(value: Double): String = CalcFormat.number(value, maxDecimals = 4)

    /** An empty result with the hero texts in the app's language. */
    private fun blank(emptyText: String = strings.get(R.string.pct_empty)) = PercentageResultState(
        label = strings.get(R.string.pct_result),
        emptyText = emptyText,
    )

    private fun calculate(inputs: Inputs): PercentageResultState {
        val x = CalcFormat.parse(inputs.first) ?: return blank()
        val y = CalcFormat.parse(inputs.second) ?: return blank()
        return when (inputs.mode) {
            PercentageMode.PercentOf -> {
                val r = PercentageCalc.percentOf(x, y)
                PercentageResultState(
                    label = strings.get(R.string.pct_label_percent_of, fmt(x), fmt(y)),
                    value = fmt(r),
                    rows = listOf(
                        BreakdownRow(strings.get(R.string.pct_remaining_pct, fmt(100 - x)), fmt(y - r)),
                        BreakdownRow(strings.get(R.string.pct_plus_pct, fmt(y), fmt(x)), fmt(y + r)),
                    ),
                    shareText = strings.get(R.string.pct_share_percent_of, fmt(x), fmt(y), fmt(r)),
                    part = r.takeIf { y > 0 && r in 0.0..y },
                    whole = y.takeIf { y > 0 && r in 0.0..y },
                )
            }
            PercentageMode.WhatPercent -> {
                val r = PercentageCalc.whatPercent(x, y)
                    ?: return blank(strings.get(R.string.pct_total_zero))
                PercentageResultState(
                    label = strings.get(R.string.pct_label_out_of, fmt(x), fmt(y)),
                    value = "${fmt(r)}%",
                    rows = listOf(BreakdownRow(strings.get(R.string.pct_remaining), "${fmt(y - x)} (${fmt(100 - r)}%)")),
                    shareText = strings.get(R.string.pct_share_what, fmt(x), fmt(r), fmt(y)),
                    part = x.takeIf { y > 0 && x in 0.0..y },
                    whole = y.takeIf { y > 0 && x in 0.0..y },
                )
            }
            PercentageMode.Change -> {
                val r = PercentageCalc.percentChange(x, y)
                    ?: return blank(strings.get(R.string.pct_start_zero))
                val caption = strings.get(
                    when {
                        r > 0 -> R.string.pct_change_increase
                        r < 0 -> R.string.pct_change_decrease
                        else -> R.string.pct_no_change
                    }
                )
                val sign = if (r > 0) "+" else ""
                val diff = y - x
                val diffSign = if (diff > 0) "+" else ""
                PercentageResultState(
                    label = strings.get(R.string.pct_label_change, fmt(x), fmt(y)),
                    value = "$sign${fmt(r)}%",
                    caption = caption,
                    rows = listOf(
                        BreakdownRow(strings.get(R.string.pct_difference), "$diffSign${fmt(diff)}"),
                        BreakdownRow(strings.get(R.string.pct_new_as_pct), "${fmt(y / x * 100)}%"),
                    ),
                    shareText = strings.get(
                        when {
                            r > 0 -> R.string.pct_share_increase
                            r < 0 -> R.string.pct_share_decrease
                            else -> R.string.pct_share_same
                        },
                        fmt(x), fmt(y), "$sign${fmt(r)}",
                    ),
                    before = fmt(x),
                    after = fmt(y),
                    changeText = "$sign${fmt(r)}%",
                    changeSign = r.compareTo(0.0).coerceIn(-1, 1),
                )
            }
            PercentageMode.ApplyChange -> {
                val r = PercentageCalc.applyChange(x, y, inputs.direction)
                val change = r - x
                val plus = inputs.direction == ChangeDirection.Increase
                PercentageResultState(
                    label = strings.get(if (plus) R.string.pct_label_plus else R.string.pct_label_minus, fmt(x), fmt(y)),
                    value = fmt(r),
                    rows = listOf(
                        BreakdownRow(strings.get(R.string.pct_change), (if (change > 0) "+" else "") + fmt(change)),
                    ),
                    shareText = strings.get(if (plus) R.string.pct_share_plus else R.string.pct_share_minus, fmt(x), fmt(y), fmt(r)),
                    before = fmt(x),
                    after = fmt(r),
                    changeText = (if (change > 0) "+" else "") + fmt(change),
                    changeSign = change.compareTo(0.0).coerceIn(-1, 1),
                )
            }
        }
    }

    private fun log(inputs: Inputs, result: PercentageResultState) {
        val labels = inputs.mode.fieldLabels()
        historyManager.log(
            route = Route.Calculator.Percentage(),
            name = "Percentage",
            inputs = buildMap {
                put(strings.get(R.string.label_mode), strings.get(inputs.mode.labelRes()))
                put(strings.get(labels.first), inputs.first + (labels.firstSuffix ?: ""))
                put(strings.get(labels.second), inputs.second + (labels.secondSuffix ?: ""))
                if (inputs.mode == PercentageMode.ApplyChange) {
                    put(strings.get(R.string.label_direction), strings.get(inputs.direction.labelRes()))
                }
            },
            results = mapOf(result.label to result.value.orEmpty()),
            restorationInputs = mapOf(
                "mode" to inputs.mode.key,
                "first" to inputs.first,
                "second" to inputs.second,
                "direction" to inputs.direction.key,
            ),
        )
    }
}
