package com.brohit.truecalc.ui.screens.history

import com.brohit.truecalc.R
import androidx.compose.runtime.mutableStateListOf
import androidx.annotation.StringRes
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.brohit.truecalc.data.data_source.local.room.entity.CalculationHistory
import com.brohit.truecalc.domain.HistoryRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class HistoryViewModel @Inject constructor(
    private val repository: HistoryRepository
) : ViewModel() {

    private val _eventChannel = Channel<HistoryEvent>(Channel.BUFFERED)
    val events = _eventChannel.receiveAsFlow()

    /** All saved calculations, newest first. */
    val history: StateFlow<List<CalculationHistory>> = repository.getAllHistory()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    /** Ids of entries whose inputs are shown. */
    val expandedIds = mutableStateListOf<Long>()

    fun toggleExpansion(id: Long) {
        if (expandedIds.contains(id)) expandedIds.remove(id) else expandedIds.add(id)
    }

    /** Deletes [entry] right away and offers an undo via [HistoryEvent.EntryDeleted]. */
    fun deleteHistory(entry: CalculationHistory) {
        viewModelScope.launch {
            repository.deleteHistory(entry.id)
            expandedIds.remove(entry.id)
            _eventChannel.send(HistoryEvent.EntryDeleted(entry))
        }
    }

    /** Puts a deleted entry back with its original id and timestamp. */
    fun undoDelete(entry: CalculationHistory) {
        viewModelScope.launch {
            repository.addHistory(entry)
        }
    }

    fun clearAllHistory() {
        viewModelScope.launch {
            repository.clearAllHistory()
            expandedIds.clear()
            _eventChannel.send(HistoryEvent.Cleared(R.string.history_cleared))
        }
    }

    /** Clears only the entries stored for [toolRoute] (the filtered view). */
    fun clearToolHistory(toolRoute: String) {
        viewModelScope.launch {
            history.value
                .filter { it.toolRoute == toolRoute }
                .forEach {
                    repository.deleteHistory(it.id)
                    expandedIds.remove(it.id)
                }
            _eventChannel.send(HistoryEvent.Cleared(R.string.history_cleared))
        }
    }
}

sealed class HistoryEvent {
    data class Cleared(@StringRes val messageRes: Int) : HistoryEvent()
    data class EntryDeleted(val entry: CalculationHistory) : HistoryEvent()
}
