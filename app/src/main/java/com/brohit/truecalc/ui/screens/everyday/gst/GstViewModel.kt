package com.brohit.truecalc.ui.screens.everyday.gst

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
import com.brohit.truecalc.domain.calc.GstCalc
import com.brohit.truecalc.domain.calc.GstMode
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
class GstViewModel @Inject constructor(
    private val historyManager: HistoryManager,
    private val strings: StringProvider,
    savedStateHandle: SavedStateHandle,
) : ViewModel() {

    val inputState = GstInputState()

    init {
        val route: Route.Calculator.Gst = savedStateHandle.toRoute()
        val restorationJson = route.restorationJson
        if (!restorationJson.isNullOrEmpty()) {
            try {
                val data = Json.decodeFromString<Map<String, String>>(restorationJson)
                inputState.mode = GstMode.fromKey(data["mode"])
                inputState.amount.updateText(data["amount"] ?: "")
                data["rate"]?.let { inputState.rate.updateText(it) }
            } catch (e: Exception) {
                // Ignore malformed history
            }
        }
    }

    fun reset() = inputState.reset()

    private data class Inputs(val mode: GstMode, val amount: String, val rate: String)

    @OptIn(ExperimentalCoroutinesApi::class)
    val state: StateFlow<GstResultState> =
        snapshotFlow { Inputs(inputState.mode, inputState.amount.text, inputState.rate.text) }
            .mapLatest { inputs ->
                val result = calculate(inputs)
                if (result.heroValue != null) log(inputs, result)
                result
            }
            .flowOn(Dispatchers.Default)
            .stateIn(
                viewModelScope,
                SharingStarted.WhileSubscribed(),
                GstResultState(heroLabel = strings.get(R.string.gst_total_incl), emptyText = strings.get(R.string.gst_empty)),
            )

    private fun calculate(inputs: Inputs): GstResultState {
        val heroLabel = strings.get(if (inputs.mode == GstMode.Add) R.string.gst_total_incl else R.string.gst_amount_before)
        val emptyText = strings.get(R.string.gst_empty)
        val amount = CalcFormat.parse(inputs.amount) ?: return GstResultState(heroLabel = heroLabel, emptyText = emptyText)
        val rate = CalcFormat.parse(inputs.rate)
            ?: return GstResultState(heroLabel = heroLabel, emptyText = strings.get(R.string.gst_choose_rate))
        val r = GstCalc.calculate(amount, rate, inputs.mode)
            ?: return GstResultState(heroLabel = heroLabel, emptyText = strings.get(R.string.gst_rate_range))

        val rateText = CalcFormat.number(rate, maxDecimals = 3) + "%"
        val halfRateText = CalcFormat.number(rate / 2, maxDecimals = 3) + "%"
        val hero = if (inputs.mode == GstMode.Add) r.gross else r.net
        val rows = listOf(
            BreakdownRow(strings.get(R.string.gst_net_row), r.net.toFixed2INR()),
            BreakdownRow(strings.get(R.string.gst_cgst_row, halfRateText), r.cgst.toFixed2INR()),
            BreakdownRow(strings.get(R.string.gst_sgst_row, halfRateText), r.sgst.toFixed2INR()),
            BreakdownRow(strings.get(R.string.gst_total_row, rateText), r.gst.toFixed2INR()),
            BreakdownRow(strings.get(R.string.gst_gross_row), r.gross.toFixed2INR(), emphasized = true),
        )
        return GstResultState(
            heroLabel = heroLabel,
            heroValue = hero.toFixed2INR(),
            caption = strings.get(R.string.gst_caption, r.gst.toFixed2INR(), rateText),
            rows = rows,
            emptyText = emptyText,
            shareText = strings.get(
                R.string.gst_share,
                r.net.toFixed2INR(), r.gst.toFixed2INR(), rateText, r.cgst.toFixed2INR(), r.sgst.toFixed2INR(), r.gross.toFixed2INR(),
            ),
            net = r.net,
            cgst = r.cgst,
            sgst = r.sgst,
        )
    }

    private fun log(inputs: Inputs, result: GstResultState) {
        historyManager.log(
            route = Route.Calculator.Gst(),
            name = "GST Calculator",
            inputs = mapOf(
                strings.get(R.string.label_mode) to strings.get(inputs.mode.labelRes()),
                strings.get(R.string.label_amount) to "₹${inputs.amount}",
                strings.get(R.string.gst_rate) to "${inputs.rate}%",
            ),
            results = mapOf(result.heroLabel to result.heroValue.orEmpty()) + result.rows.associate { it.label to it.value },
            restorationInputs = mapOf(
                "mode" to inputs.mode.key,
                "amount" to inputs.amount,
                "rate" to inputs.rate,
            ),
        )
    }
}
