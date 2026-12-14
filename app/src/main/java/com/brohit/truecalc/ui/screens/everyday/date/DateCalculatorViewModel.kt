package com.brohit.truecalc.ui.screens.everyday.date

import androidx.compose.ui.res.stringResource
import com.brohit.truecalc.R
import androidx.compose.runtime.snapshotFlow
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.navigation.toRoute
import com.brohit.truecalc.domain.HistoryManager
import com.brohit.truecalc.domain.calc.CalcFormat
import com.brohit.truecalc.domain.calc.DateCalc
import com.brohit.truecalc.domain.calc.DateCalcMode
import com.brohit.truecalc.domain.calc.DateUnit
import com.brohit.truecalc.ui.components.tool.BreakdownRow
import com.brohit.truecalc.ui.components.tool.toToolText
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
import androidx.annotation.PluralsRes
import java.time.DateTimeException
import java.time.LocalDate
import java.time.temporal.ChronoUnit
import javax.inject.Inject

@HiltViewModel
class DateCalculatorViewModel @Inject constructor(
    private val historyManager: HistoryManager,
    private val strings: StringProvider,
    savedStateHandle: SavedStateHandle,
) : ViewModel() {

    val inputState = DateCalculatorInputState()

    init {
        val route: Route.Calculator.DateCalc = savedStateHandle.toRoute()
        val restorationJson = route.restorationJson
        if (!restorationJson.isNullOrEmpty()) {
            try {
                val data = Json.decodeFromString<Map<String, String>>(restorationJson)
                inputState.mode = DateCalcMode.fromKey(data["mode"])
                DateCalc.parseRestoredDate(data["start"])?.let { inputState.start = it }
                DateCalc.parseRestoredDate(data["end"])?.let { inputState.end = it }
                inputState.includeEndDate = data["includeEnd"].toBoolean()
                inputState.amount.updateText(data["amount"] ?: "")
                inputState.unit = DateUnit.fromKey(data["unit"])
                inputState.subtract = data["subtract"].toBoolean()
            } catch (e: Exception) {
                // Ignore malformed history
            }
        }
    }

    fun reset() = inputState.reset()

    private data class Inputs(
        val mode: DateCalcMode,
        val start: LocalDate,
        val end: LocalDate,
        val includeEnd: Boolean,
        val amount: String,
        val unit: DateUnit,
        val subtract: Boolean,
    )

    @OptIn(ExperimentalCoroutinesApi::class)
    val state: StateFlow<DateCalculatorResultState> =
        snapshotFlow {
            Inputs(
                inputState.mode, inputState.start, inputState.end, inputState.includeEndDate,
                inputState.amount.text, inputState.unit, inputState.subtract,
            )
        }
            .mapLatest { inputs ->
                // Never let an unexpected date edge case crash the app (issue #13).
                val result = try {
                    calculate(inputs)
                } catch (_: DateTimeException) {
                    outOfRange()
                } catch (_: ArithmeticException) {
                    outOfRange()
                }
                if (result.heroValue != null) log(inputs, result)
                result
            }
            .flowOn(Dispatchers.Default)
            .stateIn(
                viewModelScope,
                SharingStarted.WhileSubscribed(),
                DateCalculatorResultState(heroLabel = strings.get(R.string.dc_duration), emptyText = strings.get(R.string.dc_empty)),
            )

    private fun plural(n: Long, @PluralsRes id: Int): String =
        strings.plural(id, n.coerceIn(0L, Int.MAX_VALUE.toLong()).toInt(), CalcFormat.number(n.toDouble()))

    private fun outOfRange() = DateCalculatorResultState(
        heroLabel = strings.get(R.string.dc_duration), emptyText = strings.get(R.string.dc_out_of_range)
    )

    private fun calculate(inputs: Inputs): DateCalculatorResultState = when (inputs.mode) {
        DateCalcMode.Between -> between(inputs)
        DateCalcMode.AddSubtract -> addSubtract(inputs)
    }

    private fun between(inputs: Inputs): DateCalculatorResultState {
        val r = DateCalc.between(inputs.start, inputs.end, inputs.includeEnd)
        val rows = listOf(
            BreakdownRow(
                strings.get(R.string.dc_row_weeks_days),
                strings.get(R.string.dc_join2, plural(r.weeks, R.plurals.n_weeks), plural(r.weekRemainderDays, R.plurals.n_days)),
            ),
            BreakdownRow(
                strings.get(R.string.dc_row_months_days),
                strings.get(R.string.dc_join2, plural(r.months, R.plurals.n_months), plural(r.monthRemainderDays.toLong(), R.plurals.n_days)),
            ),
            BreakdownRow(
                strings.get(R.string.dc_row_years_months_days),
                strings.get(
                    R.string.dc_join3,
                    plural(r.years.toLong(), R.plurals.n_years),
                    plural(r.yearRemainderMonths.toLong(), R.plurals.n_months),
                    plural(r.monthRemainderDays.toLong(), R.plurals.n_days),
                ),
            ),
            BreakdownRow(strings.get(R.string.dc_row_working), plural(r.workingDays, R.plurals.n_days), emphasized = true),
            BreakdownRow(strings.get(R.string.dc_row_weekend), plural(r.weekendDays, R.plurals.n_days)),
        )
        val range = strings.get(
            R.string.dc_range, r.start.toToolText(withWeekday = true), r.end.toToolText(withWeekday = true)
        )
        var caption = range
        if (inputs.includeEnd) caption = strings.get(R.string.dc_caption_end_included, caption)
        if (r.reversed) caption = strings.get(R.string.dc_caption_reversed, caption)
        val total = plural(r.totalDays, R.plurals.n_days)
        return DateCalculatorResultState(
            heroLabel = strings.get(R.string.dc_duration),
            heroValue = total,
            caption = caption,
            rows = rows,
            emptyText = strings.get(R.string.dc_empty),
            shareText = strings.get(R.string.dc_share_between, range, total, plural(r.workingDays, R.plurals.n_working_days)),
        )
    }

    private fun addSubtract(inputs: Inputs): DateCalculatorResultState {
        val amount = inputs.amount.toLongOrNull()
            ?: return DateCalculatorResultState(
                heroLabel = strings.get(R.string.dc_result_date), emptyText = strings.get(R.string.dc_enter_amount)
            )
        val result = try {
            DateCalc.add(inputs.start, amount, inputs.unit, inputs.subtract)
        } catch (_: DateTimeException) {
            return DateCalculatorResultState(
                heroLabel = strings.get(R.string.dc_result_date), emptyText = strings.get(R.string.dc_out_of_range)
            )
        } catch (_: ArithmeticException) {
            return DateCalculatorResultState(
                heroLabel = strings.get(R.string.dc_result_date), emptyText = strings.get(R.string.dc_out_of_range)
            )
        }
        val caption = strings.get(
            if (inputs.subtract) R.string.dc_caption_before else R.string.dc_caption_after,
            plural(amount, inputs.unit.pluralRes()), inputs.start.toToolText(withWeekday = true),
        )
        val dayDiff = ChronoUnit.DAYS.between(inputs.start, result)
        val rows = listOf(
            BreakdownRow(strings.get(R.string.dc_row_weekday), result.dayOfWeek.getDisplayName(java.time.format.TextStyle.FULL, strings.locale())),
            BreakdownRow(strings.get(R.string.dc_row_days_from_start), (if (dayDiff > 0) "+" else "") + CalcFormat.number(dayDiff.toDouble())),
        )
        val resultText = result.toToolText(withWeekday = true)
        return DateCalculatorResultState(
            heroLabel = strings.get(R.string.dc_result_date),
            heroValue = resultText,
            caption = caption,
            rows = rows,
            emptyText = strings.get(R.string.dc_empty),
            shareText = strings.get(R.string.dc_share_add, caption, resultText),
        )
    }

    private fun log(inputs: Inputs, result: DateCalculatorResultState) {
        val inputMap = when (inputs.mode) {
            DateCalcMode.Between -> mapOf(
                strings.get(R.string.label_mode) to strings.get(inputs.mode.labelRes()),
                strings.get(R.string.dc_start_date) to inputs.start.toToolText(),
                strings.get(R.string.dc_end_date) to inputs.end.toToolText(),
                strings.get(R.string.dc_include_end) to strings.get(if (inputs.includeEnd) R.string.common_yes else R.string.common_no),
            )
            DateCalcMode.AddSubtract -> mapOf(
                strings.get(R.string.label_mode) to strings.get(inputs.mode.labelRes()),
                strings.get(R.string.dc_start_date) to inputs.start.toToolText(),
                strings.get(if (inputs.subtract) R.string.dc_subtract else R.string.dc_add) to
                        "${inputs.amount} ${strings.get(inputs.unit.labelRes()).lowercase()}",
            )
        }
        historyManager.log(
            route = Route.Calculator.DateCalc(),
            name = "Date Calculator",
            inputs = inputMap,
            results = mapOf(result.heroLabel to result.heroValue.orEmpty()) +
                    result.rows.associate { it.label to it.value },
            restorationInputs = mapOf(
                "mode" to inputs.mode.key,
                "start" to inputs.start.toString(),
                "end" to inputs.end.toString(),
                "includeEnd" to inputs.includeEnd.toString(),
                "amount" to inputs.amount,
                "unit" to inputs.unit.key,
                "subtract" to inputs.subtract.toString(),
            ),
        )
    }
}
