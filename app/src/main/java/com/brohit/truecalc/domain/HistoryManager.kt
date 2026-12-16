package com.brohit.truecalc.domain

import com.brohit.truecalc.data.data_source.local.room.entity.CalculationHistory
import com.brohit.truecalc.ui.navigation.Route
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Saves calculations to History. Tools that recalculate as the user types call [log] on every
 * change, so those entries wait [DEBOUNCE_MS] and only the last one is kept. Explicit commits
 * (the calculator's "=") pass `immediate = true` so none is dropped, and [flush] saves a waiting
 * entry straight away when the user shares, opens History or leaves the tool (#51).
 */
@Singleton
class HistoryManager @Inject constructor(
    private val repository: HistoryRepository,
    private val scope: CoroutineScope,
    private val reviewPromptTracker: ReviewPromptTracker,
) {
    private class Pending(val entry: CalculationHistory, val job: Job)

    private val lock = Any()

    /** The entry waiting out its debounce, per tool route key. Guarded by [lock]. */
    private val pending = mutableMapOf<String, Pending>()

    /** Latest restoration inputs per tool route key, kept in memory for share links. */
    private val latestInputs = java.util.concurrent.ConcurrentHashMap<String, Map<String, String>>()

    /** The inputs behind the tool's current result, for building a share link. */
    fun latestInputs(route: Route): Map<String, String> =
        latestInputs[Json.encodeToString(route)].orEmpty()

    /**
     * Records a calculation for [route]. With [immediate] it's saved now (an explicit commit);
     * otherwise it replaces this tool's waiting entry and is saved after [DEBOUNCE_MS] of quiet.
     */
    fun log(
        route: Route,
        name: String,
        inputs: Map<String, String>,
        results: Map<String, String>,
        restorationInputs: Map<String, String> = emptyMap(),
        immediate: Boolean = false,
    ) {
        val routeStr = Json.encodeToString(route)
        if (restorationInputs.isNotEmpty()) latestInputs[routeStr] = restorationInputs

        val entry = CalculationHistory(
            toolRoute = routeStr,
            toolName = name,
            inputsJson = Json.encodeToString(inputs),
            resultsJson = Json.encodeToString(results),
            restorationJson = Json.encodeToString(restorationInputs)
        )

        synchronized(lock) {
            // A newer result for the same tool replaces the one still waiting.
            pending.remove(routeStr)?.job?.cancel()
            if (immediate) {
                save(entry)
                return
            }
            val job = scope.launch(start = CoroutineStart.LAZY) {
                delay(DEBOUNCE_MS) // Wait for the user to stop typing
                if (takePending(routeStr, entry)) persist(entry)
            }
            pending[routeStr] = Pending(entry, job)
            job.start()
        }
    }

    /** Saves [route]'s waiting entry now, if there is one (share, History, leaving the tool). */
    fun flush(route: Route) {
        val routeStr = Json.encodeToString(route)
        val waiting = synchronized(lock) { pending.remove(routeStr) } ?: return
        waiting.job.cancel()
        save(waiting.entry)
    }

    /** True (and forgets it) when [entry] is still [routeStr]'s waiting entry. */
    private fun takePending(routeStr: String, entry: CalculationHistory): Boolean = synchronized(lock) {
        if (pending[routeStr]?.entry === entry) {
            pending.remove(routeStr)
            true
        } else {
            false
        }
    }

    private fun save(entry: CalculationHistory) {
        scope.launch { persist(entry) }
    }

    private suspend fun persist(entry: CalculationHistory) {
        repository.addHistory(entry)
        reviewPromptTracker.calculationCompleted()
    }

    companion object {
        /** Quiet time before a live-typing result is saved. */
        const val DEBOUNCE_MS = 2_000L
    }
}
