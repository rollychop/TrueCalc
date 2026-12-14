package com.brohit.truecalc.ui.screens.recurring_deposit

import androidx.compose.ui.res.stringResource
import com.brohit.truecalc.R
import androidx.compose.runtime.snapshotFlow
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.navigation.toRoute
import com.brohit.truecalc.domain.HistoryManager
import com.brohit.truecalc.domain.calc.CompoundingFrequency
import com.brohit.truecalc.domain.calc.GrowthRow
import com.brohit.truecalc.domain.calc.InterestCalc
import com.brohit.truecalc.domain.calc.RecurringDepositCalc
import com.brohit.truecalc.domain.calc.RecurringInterval
import com.brohit.truecalc.core.TextUtils.toFixed2INR
import com.brohit.truecalc.domain.model.InvestmentResultState
import com.brohit.truecalc.ui.navigation.Route
import com.brohit.truecalc.ui.screens.compund_interest.CalculationType
import com.brohit.truecalc.ui.screens.compund_interest.getLabelFor
import com.brohit.truecalc.ui.utils.StringProvider
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.mapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.serialization.json.Json
import javax.inject.Inject


@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class RecurringDepositViewModel @Inject constructor(
    private val historyManager: HistoryManager,
    private val strings: StringProvider,
    savedStateHandle: SavedStateHandle
) : ViewModel() {
    val inputState = RecurringDepositInputState()

    init {
        val route: Route.Calculator.RecurringDeposit = savedStateHandle.toRoute()
        val restorationJson = route.restorationJson
        if (!restorationJson.isNullOrEmpty()) {
            try {
                val data = Json.decodeFromString<Map<String, String>>(restorationJson)
                inputState.principal.updateText(data["principal"] ?: "")
                inputState.interestRate.updateText(data["rate"] ?: "")
                inputState.time.updateText(data["time"] ?: "")
                inputState.isTimeInYears = data["isTimeInYears"]?.toBoolean() ?: true
                data["interval"]?.let { intervalName ->
                    inputState.recurringInterval = RecurringInterval.valueOf(intervalName)
                }
                data["frequency"]?.let { freqName ->
                    inputState.compoundingFrequency = CompoundingFrequency.valueOf(freqName)
                }
            } catch (e: Exception) {
                // Ignore
            }
        }
    }

    /** Clears the inputs back to their defaults. */
    fun reset() = inputState.reset()

    private val stateFlow: StateFlow<InvestmentResultState> = kotlin.run {
        val interval = snapshotFlow { inputState.recurringInterval }
        val rate = snapshotFlow { inputState.interestRate.text }
        val principal = snapshotFlow { inputState.principal.text }
        val time = snapshotFlow { inputState.time.text }
        val isTimeInYears = snapshotFlow { inputState.isTimeInYears }
        val compoundingFrequency = snapshotFlow { inputState.compoundingFrequency }

        combine<Any, RecurringDepositInput>(
            interval, principal, rate, time, isTimeInYears, compoundingFrequency
        ) { ar ->
            RecurringDepositInput(
                interval = ar[0] as RecurringInterval,
                principal = ar[1] as String,
                rate = ar[2] as String,
                time = ar[3] as String,
                isTimeInYears = ar[4] as Boolean,
                compoundingFrequency = ar[5] as CompoundingFrequency
            )
        }.mapLatest { input ->
            val result = calculateRecurringDeposit(input)
            if (result.amount > 0) {
                logCalculation(input, result)
            }
            result
        }
            .flowOn(Dispatchers.Default)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(), InvestmentResultState())
    val state: StateFlow<InvestmentResultState> = stateFlow

    private fun logCalculation(input: RecurringDepositInput, result: InvestmentResultState) {
        historyManager.log(
            route = Route.Calculator.RecurringDeposit(),
            name = "Recurring Deposit",
            inputs = mapOf(
                strings.get(R.string.label_installment) to "₹${input.principal}",
                strings.get(R.string.label_interval) to strings.get(input.interval.labelRes()),
                strings.get(R.string.label_interest_rate) to "${input.rate}%",
                strings.get(R.string.label_time) to strings.get(
                    if (input.isTimeInYears) R.string.fmt_years else R.string.fmt_months, input.time
                ),
                strings.get(R.string.label_compounding) to strings.get(input.compoundingFrequency.getLabelFor(CalculationType.FIXED))
            ),
            results = mapOf(
                strings.get(R.string.ci_maturity_amount) to result.finalAmount,
                strings.get(R.string.ci_interest_earned) to result.interestEarned,
                strings.get(R.string.ci_total_invested) to result.totalInvestment
            ),
            restorationInputs = mapOf(
                "principal" to input.principal,
                "rate" to input.rate,
                "time" to input.time,
                "isTimeInYears" to input.isTimeInYears.toString(),
                "interval" to input.interval.name,
                "frequency" to input.compoundingFrequency.name
            )
        )
    }

    private fun calculateRecurringDeposit(input: RecurringDepositInput): InvestmentResultState {
        val result = RecurringDepositCalc.calculate(
            installment = input.principal,
            rate = input.rate,
            time = input.time,
            isTimeInYears = input.isTimeInYears,
            interval = input.interval,
            frequency = input.compoundingFrequency
        )
        val state = InvestmentResultState(
            amount = result.amount,
            interest = result.interest,
            principal = result.principal
        )
        return if (state.hasResult) {
            state.copy(shareText = shareTextFor(input, state), growth = growthFor(input))
        } else state
    }

    /** Year-by-year growth for the charts (runs on Dispatchers.Default with the rest of the flow). */
    private fun growthFor(input: RecurringDepositInput): List<GrowthRow> {
        val installment = input.principal.toDoubleOrNull() ?: return emptyList()
        val r = input.rate.toDoubleOrNull() ?: return emptyList()
        val t = input.time.toDoubleOrNull() ?: return emptyList()
        return RecurringDepositCalc.yearlyGrowth(
            installment = installment,
            annualRatePercent = r,
            years = InterestCalc.toYears(t, input.isTimeInYears),
            interval = input.interval,
            frequency = input.compoundingFrequency,
        )
    }

    private fun shareTextFor(input: RecurringDepositInput, state: InvestmentResultState): String {
        val installment = input.principal.toDoubleOrNull()?.toFixed2INR() ?: "₹${input.principal}"
        return strings.get(
            if (input.isTimeInYears) R.string.rd_share_years else R.string.rd_share_months,
            installment, strings.get(input.interval.labelRes()).lowercase(), input.rate, input.time,
            state.finalAmount, state.totalInvestment, state.interestEarned,
        )
    }
}

