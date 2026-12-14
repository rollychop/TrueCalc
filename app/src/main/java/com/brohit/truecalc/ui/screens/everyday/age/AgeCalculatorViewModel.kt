package com.brohit.truecalc.ui.screens.everyday.age

import androidx.compose.ui.res.stringResource
import com.brohit.truecalc.R
import androidx.compose.runtime.snapshotFlow
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.navigation.toRoute
import com.brohit.truecalc.domain.HistoryManager
import com.brohit.truecalc.domain.calc.AgeCalc
import com.brohit.truecalc.domain.calc.CalcFormat
import com.brohit.truecalc.domain.calc.DateCalc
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
import java.time.DateTimeException
import java.time.DayOfWeek
import java.time.LocalDate
import androidx.annotation.PluralsRes
import java.time.format.TextStyle
import javax.inject.Inject

@HiltViewModel
class AgeCalculatorViewModel @Inject constructor(
    private val historyManager: HistoryManager,
    private val strings: StringProvider,
    savedStateHandle: SavedStateHandle,
) : ViewModel() {

    val inputState = AgeInputState()

    init {
        val route: Route.Calculator.Age = savedStateHandle.toRoute()
        val restorationJson = route.restorationJson
        if (!restorationJson.isNullOrEmpty()) {
            try {
                val data = Json.decodeFromString<Map<String, String>>(restorationJson)
                DateCalc.parseRestoredDate(data["dob"])?.let { inputState.dateOfBirth = it }
                DateCalc.parseRestoredDate(data["asOf"])?.let { inputState.asOf = it }
            } catch (e: Exception) {
                // Ignore malformed history
            }
        }
    }

    fun reset() = inputState.reset()

    @OptIn(ExperimentalCoroutinesApi::class)
    val state: StateFlow<AgeResultState> =
        snapshotFlow { inputState.dateOfBirth to inputState.asOf }
            .mapLatest { (dob, asOf) ->
                // Never let an unexpected date edge case crash the app (issue #13).
                val result = try {
                    calculate(dob, asOf)
                } catch (_: DateTimeException) {
                    AgeResultState(emptyText = strings.get(R.string.dc_out_of_range))
                } catch (_: ArithmeticException) {
                    AgeResultState(emptyText = strings.get(R.string.dc_out_of_range))
                }
                if (dob != null && result.headline != null) log(dob, asOf, result)
                result
            }
            .flowOn(Dispatchers.Default)
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(), AgeResultState(emptyText = strings.get(R.string.age_empty)))

    private fun plural(n: Long, @PluralsRes id: Int): String =
        strings.plural(id, n.coerceIn(0L, Int.MAX_VALUE.toLong()).toInt(), CalcFormat.number(n.toDouble()))

    private fun DayOfWeek.label(): String = getDisplayName(TextStyle.FULL, strings.locale())

    private fun calculate(dob: LocalDate?, asOf: LocalDate): AgeResultState {
        if (dob == null) return AgeResultState(emptyText = strings.get(R.string.age_empty))
        val r = AgeCalc.calculate(dob, asOf)
            ?: return AgeResultState(emptyText = strings.get(R.string.age_dob_after))

        val headline = plural(r.years.toLong(), R.plurals.n_years)
        val rest = strings.get(
            R.string.age_rest, plural(r.months.toLong(), R.plurals.n_months), plural(r.days.toLong(), R.plurals.n_days)
        )
        val details = listOf(
            BreakdownRow(strings.get(R.string.age_row_born_on), r.bornOn.label()),
            BreakdownRow(strings.get(R.string.age_row_total_months), plural(r.totalMonths, R.plurals.n_months)),
            BreakdownRow(
                strings.get(R.string.age_row_total_weeks),
                if (r.remainderDays > 0) {
                    strings.get(
                        R.string.age_weeks_with_days,
                        plural(r.totalWeeks, R.plurals.n_weeks), plural(r.remainderDays, R.plurals.n_days),
                    )
                } else plural(r.totalWeeks, R.plurals.n_weeks),
            ),
            BreakdownRow(strings.get(R.string.age_row_total_days), plural(r.totalDays, R.plurals.n_days)),
        )
        val next = listOf(
            BreakdownRow(strings.get(R.string.age_row_date), r.nextBirthday.toToolText(withWeekday = true)),
            BreakdownRow(
                strings.get(R.string.age_row_days_to_go),
                if (r.isBirthdayToday) strings.get(R.string.history_today) else plural(r.daysToNextBirthday, R.plurals.n_days),
            ),
            BreakdownRow(strings.get(R.string.age_row_turning), plural(r.nextAge.toLong(), R.plurals.n_years)),
        )
        return AgeResultState(
            headline = headline,
            caption = if (r.isBirthdayToday) strings.get(R.string.age_caption_birthday, rest) else rest,
            details = details,
            nextBirthday = next,
            emptyText = strings.get(R.string.age_empty),
            shareText = strings.get(
                R.string.age_share, asOf.toToolText(), r.years, r.months, r.days, r.bornOn.label()
            ),
            daysSinceBirthday = java.time.temporal.ChronoUnit.DAYS
                .between(r.nextBirthday.minusYears(1), asOf).coerceAtLeast(0),
            daysToBirthday = r.daysToNextBirthday.coerceAtLeast(0),
        )
    }

    private fun log(dob: LocalDate, asOf: LocalDate, result: AgeResultState) {
        historyManager.log(
            route = Route.Calculator.Age(),
            name = "Age Calculator",
            inputs = mapOf(
                strings.get(R.string.age_dob) to dob.toToolText(),
                strings.get(R.string.age_hist_as_of) to asOf.toToolText(),
            ),
            results = mapOf(
                strings.get(R.string.health_age) to "${result.headline}, ${result.caption}",
            ) + result.nextBirthday.associate { strings.get(R.string.age_hist_next, it.label) to it.value },
            restorationInputs = mapOf(
                "dob" to dob.toString(),
                "asOf" to asOf.toString(),
            ),
        )
    }
}
