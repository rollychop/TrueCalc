package com.brohit.truecalc.ui.screens.settings

import com.brohit.truecalc.R
import androidx.annotation.StringRes
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.brohit.truecalc.domain.AppAnalytics
import com.brohit.truecalc.domain.FavoritesRepository
import com.brohit.truecalc.domain.HistoryRepository
import com.brohit.truecalc.domain.SettingsRepository
import com.brohit.truecalc.domain.ThemeMode
import com.brohit.truecalc.domain.UsageRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class SettingsViewModel @Inject constructor(
    private val settingsRepository: SettingsRepository,
    private val favoritesRepository: FavoritesRepository,
    private val usageRepository: UsageRepository,
    private val historyRepository: HistoryRepository,
    private val analytics: AppAnalytics,
) : ViewModel() {

    private val _eventChannel = Channel<SettingsEvent>()
    val events = _eventChannel.receiveAsFlow()

    val themeMode: StateFlow<ThemeMode> = settingsRepository.themeMode
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), ThemeMode.SYSTEM)

    val isDynamicColorEnabled: StateFlow<Boolean> = settingsRepository.isDynamicColorEnabled
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), false)

    val isUsageStatsEnabled: StateFlow<Boolean> = settingsRepository.isUsageStatsEnabled
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), true)

    /** Saves the choice and tells Firebase Analytics, which keeps it across launches (#18). */
    fun setUsageStatsEnabled(enabled: Boolean) {
        analytics.setCollectionEnabled(enabled)
        viewModelScope.launch {
            settingsRepository.setUsageStatsEnabled(enabled)
        }
    }

    fun setThemeMode(mode: ThemeMode) {
        viewModelScope.launch {
            settingsRepository.setThemeMode(mode)
        }
    }

    fun setDynamicColorEnabled(enabled: Boolean) {
        viewModelScope.launch {
            settingsRepository.setDynamicColorEnabled(enabled)
        }
    }

    fun clearFavorites() {
        viewModelScope.launch {
            favoritesRepository.clearAllFavorites()
            _eventChannel.send(SettingsEvent.DataCleared(R.string.pinned_cleared))
        }
    }

    fun clearHistory() {
        viewModelScope.launch {
            usageRepository.clearHistory()
            historyRepository.clearAllHistory()
            _eventChannel.send(SettingsEvent.DataCleared(R.string.history_cleared))
        }
    }
}

sealed class SettingsEvent {
    data class DataCleared(@StringRes val messageRes: Int) : SettingsEvent()
}
