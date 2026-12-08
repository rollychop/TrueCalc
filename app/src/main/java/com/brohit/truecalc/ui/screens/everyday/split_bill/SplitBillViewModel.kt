package com.brohit.truecalc.ui.screens.everyday.split_bill

import androidx.compose.ui.res.stringResource
import com.brohit.truecalc.R
import androidx.compose.runtime.snapshotFlow
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.navigation.toRoute
import com.brohit.truecalc.core.TextUtils.toFixed2INR
import com.brohit.truecalc.domain.HistoryManager
import com.brohit.truecalc.domain.calc.CalcFormat
import com.brohit.truecalc.domain.calc.SplitBillCalc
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
class SplitBillViewModel @Inject constructor(
    private val historyManager: HistoryManager,
    private val strings: StringProvider,
    savedStateHandle: SavedStateHandle,
) : ViewModel() {

    val inputState = SplitBillInputState()

    init {
        val route: Route.Calculator.SplitBill = savedStateHandle.toRoute()
        val restorationJson = route.restorationJson
        if (!restorationJson.isNullOrEmpty()) {
            try {
                val data = Json.decodeFromString<Map<String, String>>(restorationJson)
                inputState.bill.updateText(data["bill"] ?: "")
                data["people"]?.let { inputState.people.updateText(it) }
                data["tip"]?.let { inputState.tip.updateText(it) }
                inputState.roundUp = data["roundUp"].toBoolean()
            } catch (e: Exception) {
                // Ignore malformed history
            }
        }
    }

    fun reset() = inputState.reset()

    private data class Inputs(val bill: String, val people: String, val tip: String, val roundUp: Boolean)

    @OptIn(ExperimentalCoroutinesApi::class)
    val state: StateFlow<SplitBillResultState> =
        snapshotFlow {
            Inputs(inputState.bill.text, inputState.people.text, inputState.tip.text, inputState.roundUp)
        }
            .mapLatest { inputs ->
                val result = calculate(inputs)
                if (result.perPerson != null) log(inputs, result)
                result
            }
            .flowOn(Dispatchers.Default)
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(), blank())

    /** An empty result with the hero text in the app's language. */
    private fun blank(emptyText: String = strings.get(R.string.sb_empty)) = SplitBillResultState(emptyText = emptyText)

    private fun calculate(inputs: Inputs): SplitBillResultState {
        val bill = CalcFormat.parse(inputs.bill) ?: return blank()
        val people = inputs.people.toIntOrNull()
            ?: return blank(strings.get(R.string.sb_enter_people))
        val tipPercent = if (inputs.tip.isBlank()) 0.0 else CalcFormat.parse(inputs.tip)
            ?: return blank()
        val r = SplitBillCalc.calculate(bill, people, tipPercent, inputs.roundUp)
            ?: return blank(strings.get(R.string.sb_min_people))

        val tipText = CalcFormat.number(tipPercent) + "%"
        val rows = buildList {
            add(BreakdownRow(strings.get(R.string.sb_bill), r.bill.toFixed2INR()))
            add(BreakdownRow(strings.get(R.string.sb_row_tip, tipText), r.tip.toFixed2INR()))
            add(BreakdownRow(strings.get(R.string.sb_row_total_tip), r.total.toFixed2INR()))
            add(BreakdownRow(strings.get(R.string.sb_people), r.people.toString()))
            if (r.tip > 0.0) add(BreakdownRow(strings.get(R.string.sb_row_tip_each), r.tipPerPerson.toFixed2INR()))
            if (inputs.roundUp) {
                add(BreakdownRow(strings.get(R.string.sb_row_collected), r.collected.toFixed2INR()))
                add(BreakdownRow(strings.get(R.string.sb_row_extra), r.roundingExtra.toFixed2INR()))
            }
            add(BreakdownRow(strings.get(R.string.sb_each_pays), r.perPerson.toFixed2INR(), emphasized = true))
        }
        val perPerson = r.perPerson.toFixed2INR()
        return SplitBillResultState(
            perPerson = perPerson,
            caption = strings.get(R.string.sb_caption, r.total.toFixed2INR(), r.tip.toFixed2INR(), r.people),
            rows = rows,
            shareText = strings.get(R.string.sb_share, r.total.toFixed2INR(), tipText, r.people, perPerson),
            billAmount = r.bill,
            tipAmount = r.tip,
        )
    }

    private fun log(inputs: Inputs, result: SplitBillResultState) {
        historyManager.log(
            route = Route.Calculator.SplitBill(),
            name = "Split Bill & Tip",
            inputs = mapOf(
                strings.get(R.string.sb_bill) to "₹${inputs.bill}",
                strings.get(R.string.sb_people) to inputs.people,
                strings.get(R.string.sb_tip) to "${inputs.tip.ifBlank { "0" }}%",
                strings.get(R.string.sb_round_up_label) to strings.get(if (inputs.roundUp) R.string.common_yes else R.string.common_no),
            ),
            results = mapOf(strings.get(R.string.sb_per_person) to result.perPerson.orEmpty()) + result.rows.associate { it.label to it.value },
            restorationInputs = mapOf(
                "bill" to inputs.bill,
                "people" to inputs.people,
                "tip" to inputs.tip,
                "roundUp" to inputs.roundUp.toString(),
            ),
        )
    }
}
