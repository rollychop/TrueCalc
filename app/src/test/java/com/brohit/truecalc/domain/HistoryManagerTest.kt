package com.brohit.truecalc.domain

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.emptyPreferences
import com.brohit.truecalc.data.data_source.local.room.dao.CalculationHistoryDao
import com.brohit.truecalc.data.data_source.local.room.entity.CalculationHistory
import com.brohit.truecalc.ui.navigation.Route
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Test

class HistoryManagerTest {

    private val dao = FakeHistoryDao()
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private val manager = HistoryManager(
        repository = HistoryRepository(dao),
        scope = scope,
        reviewPromptTracker = ReviewPromptTracker(InMemoryPreferences()),
    )

    @After
    fun tearDown() = scope.cancel()

    private fun log(route: Route, expression: String, immediate: Boolean = false) = manager.log(
        route = route,
        name = "Calculator",
        inputs = mapOf("Expression" to expression),
        results = mapOf("Result" to expression),
        immediate = immediate,
    )

    /** Waits until [count] entries are saved (or a few seconds pass). */
    private fun awaitSaved(count: Int, timeoutMs: Long = 5_000) = runBlocking {
        val until = System.currentTimeMillis() + timeoutMs
        while (dao.saved.size < count && System.currentTimeMillis() < until) kotlinx.coroutines.delay(10)
    }

    @Test
    fun immediateLogs_areAllSaved() {
        // Issue #51: 2+2=, 3×5=, 10÷4= in quick succession.
        val route = Route.Calculator.Basic()
        log(route, "2+2", immediate = true)
        log(route, "3×5", immediate = true)
        log(route, "10÷4", immediate = true)
        awaitSaved(3)
        assertEquals(setOf("2+2", "3×5", "10÷4"), dao.saved.map { it.inputsJson.substringAfter(":\"").substringBefore("\"") }.toSet())
    }

    @Test
    fun liveTyping_keepsOnlyTheLastResult() {
        val route = Route.Calculator.Gst()
        log(route, "1")
        log(route, "10")
        log(route, "100")
        Thread.sleep(HistoryManager.DEBOUNCE_MS + 500)
        awaitSaved(1)
        assertEquals(1, dao.saved.size)
        assertEquals("{\"Expression\":\"100\"}", dao.saved.single().inputsJson)
    }

    @Test
    fun flush_savesTheWaitingEntryOnceAndNow() {
        val route = Route.Calculator.Percentage()
        log(route, "18% of 1500")
        manager.flush(route)
        awaitSaved(1, timeoutMs = 1_000)
        assertEquals(1, dao.saved.size)
        // The cancelled debounce doesn't save it a second time.
        Thread.sleep(HistoryManager.DEBOUNCE_MS + 500)
        assertEquals(1, dao.saved.size)
        // Nothing waiting: flushing again does nothing.
        manager.flush(route)
        Thread.sleep(200)
        assertEquals(1, dao.saved.size)
    }

    private class FakeHistoryDao : CalculationHistoryDao {
        val saved = java.util.concurrent.CopyOnWriteArrayList<CalculationHistory>()
        override suspend fun insertHistory(history: CalculationHistory) { saved.add(history) }
        override suspend fun updateHistory(history: CalculationHistory) {
            saved.replaceAll { if (it.id == history.id) history else it }
        }
        override suspend fun getHistoryByInputs(toolRoute: String, inputsJson: String): CalculationHistory? =
            saved.firstOrNull { it.toolRoute == toolRoute && it.inputsJson == inputsJson }
        override fun getAllHistory(): Flow<List<CalculationHistory>> = flowOf(saved.toList())
        override suspend fun deleteById(id: Long) { saved.removeIf { it.id == id } }
        override suspend fun clearAll() = saved.clear()
        override suspend fun pruneHistory(toolRoute: String, limit: Int) = Unit
    }

    private class InMemoryPreferences : DataStore<Preferences> {
        private val state = MutableStateFlow(emptyPreferences())
        override val data: Flow<Preferences> = state
        override suspend fun updateData(transform: suspend (t: Preferences) -> Preferences): Preferences =
            synchronized(this) { state.value }.let { transform(it) }.also { state.value = it }
    }
}
