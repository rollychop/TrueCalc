package com.brohit.truecalc.domain

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.first
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Persists [ReviewPromptState] in DataStore and tells the UI when a review request is due.
 * [calculationCompleted] only arms the prompt; it is raised by [toolClosed], so a dialog never
 * appears while the user is still typing.
 */
@Singleton
class ReviewPromptTracker @Inject constructor(
    private val dataStore: DataStore<Preferences>,
) {
    private val sessions = intPreferencesKey("review_sessions")
    private val completed = intPreferencesKey("review_completed")
    private val activeDays = intPreferencesKey("review_active_days")
    private val lastDay = longPreferencesKey("review_last_day")
    private val lastPrompt = longPreferencesKey("review_last_prompt")

    @Volatile
    private var armed = false

    private val _requests = MutableSharedFlow<Unit>(extraBufferCapacity = 1)

    /** Emits when the UI should launch the in-app review flow. */
    val requests: SharedFlow<Unit> = _requests

    suspend fun sessionStarted() {
        update { ReviewPromptPolicy.onSessionStart(it) }
    }

    suspend fun calculationCompleted(now: Long = System.currentTimeMillis()) {
        val state = update { ReviewPromptPolicy.onCalculationCompleted(it, now) }
        if (ReviewPromptPolicy.shouldPrompt(state, now)) armed = true
    }

    /** Call when the user leaves a tool: a natural pause, so raise a pending request. */
    suspend fun toolClosed(now: Long = System.currentTimeMillis()) {
        if (!armed) return
        armed = false
        if (ReviewPromptPolicy.shouldPrompt(read(), now)) _requests.tryEmit(Unit)
    }

    suspend fun promptLaunched(now: Long = System.currentTimeMillis()) {
        update { ReviewPromptPolicy.onPromptShown(it, now) }
    }

    private fun Preferences.toState() = ReviewPromptState(
        sessions = this[sessions] ?: 0,
        completedCalculations = this[completed] ?: 0,
        activeDays = this[activeDays] ?: 0,
        lastActiveEpochDay = this[lastDay] ?: -1,
        lastPromptMillis = this[lastPrompt] ?: 0,
    )

    private suspend fun read(): ReviewPromptState = dataStore.data.first().toState()

    private suspend fun update(transform: (ReviewPromptState) -> ReviewPromptState): ReviewPromptState {
        var result = ReviewPromptState()
        dataStore.edit {
            result = transform(it.toState())
            it[sessions] = result.sessions
            it[completed] = result.completedCalculations
            it[activeDays] = result.activeDays
            it[lastDay] = result.lastActiveEpochDay
            it[lastPrompt] = result.lastPromptMillis
        }
        return result
    }
}
