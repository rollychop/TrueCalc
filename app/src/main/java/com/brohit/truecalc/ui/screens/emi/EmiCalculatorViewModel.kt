package com.brohit.truecalc.ui.screens.emi

import androidx.compose.ui.res.stringResource
import com.brohit.truecalc.R
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.core.text.isDigitsOnly
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.navigation.toRoute
import com.brohit.truecalc.core.TextUtils.toFixed2
import com.brohit.truecalc.core.TextUtils.toFixed2INR
import com.brohit.truecalc.data.data_source.local.room.entity.FixedCharge
import com.brohit.truecalc.domain.FixedChargesRepository
import com.brohit.truecalc.domain.HistoryManager
import com.brohit.truecalc.domain.calc.CalcFormat
import com.brohit.truecalc.domain.calc.EmiCalc
import com.brohit.truecalc.domain.calc.EmiCharge
import com.brohit.truecalc.domain.calc.EmiMonthRow
import com.brohit.truecalc.domain.calc.EmiPrepayment
import com.brohit.truecalc.domain.calc.EmiPrepaymentCalc
import com.brohit.truecalc.domain.calc.EmiPrepaymentResult
import com.brohit.truecalc.domain.calc.EmiYearRow
import com.brohit.truecalc.domain.calc.PrepaymentFrequency
import com.brohit.truecalc.domain.calc.PrepaymentMode
import com.brohit.truecalc.domain.model.TextFieldState
import com.brohit.truecalc.ui.navigation.Route
import com.brohit.truecalc.ui.utils.StringProvider
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.mapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.serialization.json.Json
import javax.inject.Inject

class EmiCalculatorInputState {
    val principal = TextFieldState(
        validator = {
            it.isDigitsOnly() && it.isNotEmpty() && it.toLongOrNull() in 1L..999_999_999_999_999L
        },
        maxChar = 15
    )

    val interestRate = TextFieldState(
        validator = {
            val rate = it.toDoubleOrNull()
            // 0% is a valid "no-cost EMI" (#15).
            rate != null && rate in 0.0..999.0
        },
        maxChar = 6
    )

    var isTermInYears by mutableStateOf(true)

    val term = TextFieldState(
        validator = {
            val value = it.toIntOrNull()
            if (value == null || value <= 0) return@TextFieldState false

            if (isTermInYears) value in 1..999
            else value in 1..9999
        },
        maxChar = 4
    )

    // ---- Prepayment (all optional) ----

    /** One-time prepayment amount. */
    val prepayOnce = TextFieldState(validator = ::isBlankOrPositive, maxChar = 15)

    /** Month of the loan (1 = first EMI) in which [prepayOnce] is paid; blank means [DEFAULT_PREPAY_MONTH]. */
    val prepayOnceMonth = TextFieldState(
        validator = { it.isEmpty() || it.toIntOrNull() in 1..MAX_TERM_MONTHS },
        maxChar = 4
    )

    /** Recurring extra payment, every [prepayExtraFrequency]. */
    val prepayExtra = TextFieldState(validator = ::isBlankOrPositive, maxChar = 15)

    var prepayExtraFrequency by mutableStateOf(PrepaymentFrequency.MONTHLY)

    /** First month of [prepayExtra]; blank means month 1 (monthly) or 12 (yearly). */
    val prepayExtraStartMonth = TextFieldState(
        validator = { it.isEmpty() || it.toIntOrNull() in 1..MAX_TERM_MONTHS },
        maxChar = 4
    )

    var prepayMode by mutableStateOf(PrepaymentMode.REDUCE_TENURE)

    /** The prepayment plan from the fields, or null when nothing (valid) is entered. */
    fun prepaymentPlan(): EmiPrepayment? {
        if (!prepayOnce.isValid || !prepayOnceMonth.isValid || !prepayExtra.isValid ||
            !prepayExtraStartMonth.isValid
        ) return null
        val plan = EmiPrepayment(
            oneTimeAmount = CalcFormat.parse(prepayOnce.text) ?: 0.0,
            oneTimeMonth = prepayOnceMonth.text.toIntOrNull() ?: DEFAULT_PREPAY_MONTH,
            recurringAmount = CalcFormat.parse(prepayExtra.text) ?: 0.0,
            recurringFrequency = prepayExtraFrequency,
            recurringStartMonth = prepayExtraStartMonth.text.toIntOrNull() ?: prepayExtraFrequency.everyMonths,
            mode = prepayMode,
        )
        return if (plan.isEmpty) null else plan
    }

    fun resetPrepayment() {
        prepayOnce.reset()
        prepayOnceMonth.reset()
        prepayExtra.reset()
        prepayExtraStartMonth.reset()
        prepayExtraFrequency = PrepaymentFrequency.MONTHLY
        prepayMode = PrepaymentMode.REDUCE_TENURE
    }

    companion object {
        const val DEFAULT_PREPAY_MONTH = 12
        private const val MAX_TERM_MONTHS = 999 * 12

        private fun isBlankOrPositive(text: String): Boolean =
            text.isEmpty() || (CalcFormat.parse(text) ?: 0.0) > 0.0
    }
}


data class EmiCalculatorState(
    val mp: Double = 0.0,
    val tp: Double = 0.0,
    val ti: Double = 0.0,
    val tc: Double = 0.0,
    val eir: Double = 0.0,
    /** Text for the Share action; null until there is a valid result. */
    val shareText: String? = null,
    /** Yearly amortization (principal + charges repaid); empty when there is no result. */
    val yearly: List<EmiYearRow> = emptyList(),
    /** Monthly amortization, only kept for short tenures (up to 36 months) to chart month by month. */
    val monthly: List<EmiMonthRow> = emptyList(),
    /** The loan with prepayment applied; null when no prepayment is entered. */
    val prepayment: EmiPrepaymentResult? = null,
    /** Yearly amortization with prepayment; empty without prepayment. */
    val prepaymentYearly: List<EmiYearRow> = emptyList(),
) {
    /** Loan amount without charges or interest: total paid - interest - charges. */
    val principalAmount: Double get() = tp - ti - tc

    /** True when the inputs produced a usable installment. */
    val hasResult: Boolean get() = mp > 0 && mp.isFinite()

    val monthlyPayment: String = mp.toFixed2INR()
    val totalPaid: String = tp.toFixed2INR()
    val totalInterest: String = ti.toFixed2INR()
    val totalCharges: String = tc.toFixed2INR()
    /** "—" when the effective rate couldn't be solved, never "NaN%" (#20). */
    val effectiveInterestRate: String = if (eir.isFinite()) eir.toFixed2() + "%" else "—"
}

data class EmiInput(
    val principal: String,
    val rate: String,
    val term: String,
    val isTermInYears: Boolean,
    val fixedCharges: List<FixedCharge> = emptyList(),
    val prepayment: EmiPrepayment? = null,
)


@HiltViewModel
class EmiCalculatorViewModel @Inject constructor(
    private val repository: FixedChargesRepository,
    private val historyManager: HistoryManager,
    private val strings: StringProvider,
    savedStateHandle: SavedStateHandle
) : ViewModel() {


    val inputState = EmiCalculatorInputState()
    
    init {
        val route: Route.Calculator.Emi = savedStateHandle.toRoute()
        val restorationJson: String? = route.restorationJson
        if (!restorationJson.isNullOrEmpty()) {
            try {
                val data = Json.decodeFromString<Map<String, String>>(restorationJson)
                inputState.principal.updateText(data["principal"] ?: "")
                inputState.interestRate.updateText(data["rate"] ?: "")
                inputState.term.updateText(data["term"] ?: "")
                inputState.isTermInYears = data["isTermInYears"]?.toBoolean() ?: true
                inputState.prepayOnce.updateText(data["prepayOnce"] ?: "")
                inputState.prepayOnceMonth.updateText(data["prepayOnceMonth"] ?: "")
                inputState.prepayExtra.updateText(data["prepayExtra"] ?: "")
                inputState.prepayExtraStartMonth.updateText(data["prepayExtraStartMonth"] ?: "")
                data["prepayExtraFrequency"]
                    ?.let { name -> PrepaymentFrequency.entries.firstOrNull { it.name == name } }
                    ?.let { inputState.prepayExtraFrequency = it }
                data["prepayMode"]
                    ?.let { name -> PrepaymentMode.entries.firstOrNull { it.name == name } }
                    ?.let { inputState.prepayMode = it }
            } catch (e: Exception) {
                // Ignore
            }
        }
    }

    /** Clears the inputs back to their defaults. */
    fun reset() {
        inputState.principal.reset()
        inputState.interestRate.reset()
        inputState.term.reset()
        inputState.isTermInYears = true
        inputState.resetPrepayment()
    }

    val allFixedCharges: StateFlow<List<FixedCharge>> = repository.allFixedCharges
        .flowOn(Dispatchers.IO)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    @OptIn(ExperimentalCoroutinesApi::class, FlowPreview::class)
    val state: StateFlow<EmiCalculatorState> = kotlin.run {
        val rate = snapshotFlow { inputState.interestRate.text }
        val principal = snapshotFlow { inputState.principal.text }
        val term = snapshotFlow { inputState.term.text }
        val isTermInYears = snapshotFlow { inputState.isTermInYears }
        val prepayment = snapshotFlow { inputState.prepaymentPlan() }

        val base = combine(
            rate,
            principal,
            term,
            isTermInYears,
            allFixedCharges
        ) { r, p, t, i, fc ->
            EmiInput(
                principal = p,
                rate = r,
                term = t,
                isTermInYears = i,
                fc
            )
        }
        combine(base, prepayment) { input, plan -> input.copy(prepayment = plan) }
            .mapLatest { emiInput ->
                val result = calculateEmi(emiInput)
                if (result.mp > 0) {
                    logCalculation(emiInput, result)
                }
                result
            }
            .flowOn(Dispatchers.Default)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(), EmiCalculatorState())

    private fun logCalculation(input: EmiInput, result: EmiCalculatorState) {
        historyManager.log(
            route = Route.Calculator.Emi(),
            name = "EMI Calculator",
            inputs = mapOf(
                strings.get(R.string.label_principal) to "₹${input.principal}",
                strings.get(R.string.label_interest_rate) to "${input.rate}%",
                strings.get(R.string.label_term) to strings.get(
                    if (input.isTermInYears) R.string.fmt_years else R.string.fmt_months, input.term
                )
            ) + prepaymentInputs(input),
            results = buildMap {
                put(strings.get(R.string.emi_monthly), result.monthlyPayment)
                put(strings.get(R.string.label_total_interest), result.totalInterest)
                put(strings.get(R.string.label_total_payment), result.totalPaid)
                result.prepayment?.let { put(strings.get(R.string.emi_interest_saved), it.interestSaved.toFixed2INR()) }
            },
            restorationInputs = buildMap {
                put("principal", input.principal)
                put("rate", input.rate)
                put("term", input.term)
                put("isTermInYears", input.isTermInYears.toString())
                val plan = input.prepayment
                if (plan != null) {
                    if (plan.oneTimeAmount > 0) {
                        put("prepayOnce", CalcFormat.plain(plan.oneTimeAmount.toBigDecimal(), grouping = false))
                        put("prepayOnceMonth", plan.oneTimeMonth.toString())
                    }
                    if (plan.recurringAmount > 0) {
                        put("prepayExtra", CalcFormat.plain(plan.recurringAmount.toBigDecimal(), grouping = false))
                        put("prepayExtraFrequency", plan.recurringFrequency.name)
                        put("prepayExtraStartMonth", plan.recurringStartMonth.toString())
                    }
                    put("prepayMode", plan.mode.name)
                }
            }
        )
    }

    /** History labels for the prepayment plan (empty without one). */
    private fun prepaymentInputs(input: EmiInput): Map<String, String> {
        val plan = input.prepayment ?: return emptyMap()
        return buildMap {
            if (plan.oneTimeAmount > 0) {
                put(
                    strings.get(R.string.pp_hist_once),
                    strings.get(R.string.pp_hist_once_val, plan.oneTimeAmount.toFixed2INR(), plan.oneTimeMonth)
                )
            }
            if (plan.recurringAmount > 0) {
                val every = if (plan.recurringFrequency == PrepaymentFrequency.MONTHLY) R.string.pp_hist_extra_month else R.string.pp_hist_extra_year
                put(
                    strings.get(R.string.pp_hist_extra),
                    strings.get(every, plan.recurringAmount.toFixed2INR(), plan.recurringStartMonth)
                )
            }
            put(
                strings.get(R.string.pp_title),
                strings.get(if (plan.mode == PrepaymentMode.REDUCE_TENURE) R.string.pp_reduce_tenure else R.string.pp_reduce_emi)
            )
        }
    }

    private fun calculateEmi(input: EmiInput): EmiCalculatorState {
        val result = EmiCalc.calculate(
            principal = input.principal,
            rate = input.rate,
            term = input.term,
            isTermInYears = input.isTermInYears,
            charges = input.fixedCharges.map { EmiCharge(amount = it.amount, isPercentage = it.isPercentage) }
        )
        val state = EmiCalculatorState(
            mp = result.monthlyPayment,
            tp = result.totalPaid,
            ti = result.totalInterest,
            tc = result.totalCharges,
            eir = result.effectiveInterestRate
        )
        if (!state.hasResult) return state
        val principal = input.principal.toDoubleOrNull() ?: 0.0
        val rate = input.rate.toDoubleOrNull() ?: 0.0
        val months = input.term.toIntOrNull()?.let { if (input.isTermInYears) it * 12 else it } ?: 0
        // Same basis as EmiCalc.calculate: the EMI is computed on principal + charges.
        val schedule = EmiCalc.schedule(principal + result.totalCharges, rate, months)
        val prepayment = input.prepayment?.let {
            EmiPrepaymentCalc.calculate(principal + result.totalCharges, rate, months, it)
        }
        val withSchedule = state.copy(
            yearly = EmiCalc.yearlySchedule(schedule),
            monthly = if (schedule.size <= 36) schedule else emptyList(),
            prepayment = prepayment,
            prepaymentYearly = prepayment?.let { EmiCalc.yearlySchedule(it.schedule) }.orEmpty(),
        )
        return withSchedule.copy(shareText = shareTextFor(input, withSchedule))
    }

    private fun shareTextFor(input: EmiInput, state: EmiCalculatorState): String {
        val principal = input.principal.toDoubleOrNull()?.toFixed2INR() ?: "₹${input.principal}"
        val base = strings.get(
            if (input.isTermInYears) R.string.emi_share_years_base else R.string.emi_share_months_base,
            state.monthlyPayment, principal, input.rate, input.term, state.totalInterest,
        )
        val prepay = state.prepayment?.let { p ->
            val saved = p.interestSaved.toFixed2INR()
            when (p.mode) {
                PrepaymentMode.REDUCE_TENURE ->
                    strings.get(R.string.emi_share_prepay_tenure, p.totalPrepaid.toFixed2INR(), CalcFormat.tenure(p.months), saved)
                PrepaymentMode.REDUCE_EMI ->
                    strings.get(R.string.emi_share_prepay_emi, p.totalPrepaid.toFixed2INR(), p.emiAfterFirstPrepayment.toFixed2INR(), saved)
            }
        }.orEmpty()
        return strings.get(R.string.emi_share_full, base, prepay)
    }


    fun insertFixedCharges(fixedCharges: FixedCharge) {
        viewModelScope.launch {
            repository.insert(fixedCharges)
        }
    }

    fun updateFixedCharge(copy: FixedCharge) {
        viewModelScope.launch {
            repository.insert(copy)
        }
    }

    fun deleteFixedCharge(it: FixedCharge) {
        viewModelScope.launch {
            repository.delete(it)
        }
    }
}
