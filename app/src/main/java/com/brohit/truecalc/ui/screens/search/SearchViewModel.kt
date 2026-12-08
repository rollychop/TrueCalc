package com.brohit.truecalc.ui.screens.search

import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.text.input.TextFieldValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.brohit.truecalc.data.data_source.local.room.entity.CalculationHistory
import com.brohit.truecalc.domain.AppAnalytics
import com.brohit.truecalc.domain.SearchRepository
import com.brohit.truecalc.domain.UsageRepository
import com.brohit.truecalc.domain.calc.QuickAnswer
import com.brohit.truecalc.domain.calc.ask.Assistant
import com.brohit.truecalc.ui.tools.ToolRegistry
import com.brohit.truecalc.ui.tools.ToolSpec
import com.brohit.truecalc.ui.utils.StringProvider
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class SearchViewModel @Inject constructor(
    private val repository: SearchRepository,
    usageRepository: UsageRepository,
    private val analytics: AppAnalytics,
    strings: StringProvider,
) : ViewModel() {

    private val askLabels = AndroidAskLabels(strings)

    var query = mutableStateOf(TextFieldValue(""))
    private var searchJob: Job? = null

    /** Tools matching the query, best match first ([ToolRegistry.search]). */
    private val _filteredTools = MutableStateFlow<List<ToolSpec>>(emptyList())
    val filteredTools = _filteredTools.asStateFlow()

    /**
     * Ask: answers for the query in plain words ("emi 25 lakh 8.5% 20 saal", "18% of 2500"),
     * one per question asked; empty when it isn't understood ([Assistant]).
     */
    private val _answers = MutableStateFlow<List<QuickAnswer>>(emptyList())
    val answers = _answers.asStateFlow()

    /** Completions for the half-typed query, each with its answer ("2500" → "18% of 2500"). */
    private val _suggestions = MutableStateFlow<List<com.brohit.truecalc.domain.calc.QuerySuggestion>>(emptyList())
    val suggestions = _suggestions.asStateFlow()

    private val _filteredHistory = MutableStateFlow<List<CalculationHistory>>(emptyList())
    val filteredHistory = _filteredHistory.asStateFlow()

    /** Most used tools, or the first few registered tools before anything has been used. */
    val suggestedTools: StateFlow<List<ToolSpec>> = usageRepository.getMostUsed(SUGGESTION_QUERY_LIMIT)
        .map { routes ->
            ToolRegistry.forRouteKeys(routes, SUGGESTION_LIMIT)
                .ifEmpty { ToolRegistry.all.take(SUGGESTION_LIMIT) }
        }
        .stateIn(
            viewModelScope,
            SharingStarted.WhileSubscribed(5000),
            ToolRegistry.all.take(SUGGESTION_LIMIT)
        )

    val recentQueries: StateFlow<List<String>> = repository.getRecentQueries()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    init {
        filter(query.value)
    }

    fun filter(input: TextFieldValue) {
        query.value = input
        val text = input.text
        searchJob?.cancel()
        if (text.isBlank()) {
            _filteredTools.value = emptyList()
            _filteredHistory.value = emptyList()
            _answers.value = emptyList()
            _suggestions.value = emptyList()
            return
        }
        // Tool search is in-memory: update immediately, no debounce or loading state.
        _filteredTools.value = ToolRegistry.search(text)
        _answers.value = Assistant.answers(text, labels = askLabels)
        _suggestions.value = com.brohit.truecalc.domain.calc.QuerySuggestions.suggest(text)
        searchJob = viewModelScope.launch {
            repository.searchCalculationHistory(text).collect { history ->
                _filteredHistory.value = history
            }
        }
    }

    /** The search was submitted from the keyboard: count whether Ask understood it (no text logged). */
    fun onSubmit() {
        val text = query.value.text
        if (text.isBlank()) return
        addRecentQuery(text)
        val answers = _answers.value
        analytics.logAsk(answered = answers.isNotEmpty(), toolId = answers.firstOrNull()?.toolId)
    }

    /** An answer card was opened. */
    fun onAnswerOpened(answer: QuickAnswer) {
        addRecentQuery(query.value.text)
        analytics.logAsk(answered = true, toolId = answer.toolId)
    }

    fun addRecentQuery(q: String) {
        viewModelScope.launch {
            repository.addRecentQuery(q)
        }
    }

    fun removeRecentQuery(q: String) {
        viewModelScope.launch {
            repository.removeRecentQuery(q)
        }
    }

    fun clearRecentQueries() {
        viewModelScope.launch {
            repository.clearRecentQueries()
        }
    }

    private companion object {
        const val SUGGESTION_LIMIT = 5
        const val SUGGESTION_QUERY_LIMIT = 10
    }
}
