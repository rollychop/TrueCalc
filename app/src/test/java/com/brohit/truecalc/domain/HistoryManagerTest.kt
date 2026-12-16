package com.brohit.truecalc.domain

import com.brohit.truecalc.data.data_source.local.room.dao.CalculationHistoryDao
import com.brohit.truecalc.data.data_source.local.room.entity.CalculationHistory
import com.brohit.truecalc.ui.navigation.Route
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test

/** Runs on virtual time: no real waiting, so the debounce tests are fast and not flaky. */
@OptIn(ExperimentalCoroutinesApi::class)
class HistoryManagerTest {

    private val dao = FakeHistoryDao()

    private fun TestScope.newManager(scope: CoroutineScope = backgroundScope) = HistoryManager(
        repository = HistoryRepository(dao),
        scope = scope,
        reviewPromptTracker = ReviewPromptTracker(InMemoryPreferences()),
    )

    private fun HistoryManager.logExpression(route: Route, expression: String, immediate: Boolean = false) =
        log(
            route = route,
            name = "Calculator",
            inputs = mapOf("Expression" to expression),
            results = mapOf("Result" to expression),
            immediate = immediate,
        )

    private fun savedExpressions(): List<String> =
        dao.saved.map { it.inputsJson.removePrefix("{\"Expression\":\"").removeSuffix("\"}") }

    @Test
    fun immediateLogs_areAllSaved() = runTest {
        // Issue #51: 2+2=, 3×5=, 10÷4= in quick succession.
        val manager = newManager()
        val route = Route.Calculator.Basic()
        manager.logExpression(route, "2+2", immediate = true)
        manager.logExpression(route, "3×5", immediate = true)
        manager.logExpression(route, "10÷4", immediate = true)
        runCurrent()
        assertEquals(setOf("2+2", "3×5", "10÷4"), savedExpressions().toSet())
    }

    @Test
    fun liveTyping_keepsOnlyTheLastResult() = runTest {
        val manager = newManager()
        val route = Route.Calculator.Gst()
        manager.logExpression(route, "1")
        manager.logExpression(route, "10")
        manager.logExpression(route, "100")
        advanceTimeBy(HistoryManager.DEBOUNCE_MS - 1)
        runCurrent()
        assertEquals(emptyList<String>(), savedExpressions())
        advanceTimeBy(2)
        runCurrent()
        assertEquals(listOf("100"), savedExpressions())
    }

    @Test
    fun debounce_isPerTool() = runTest {
        val manager = newManager()
        manager.logExpression(Route.Calculator.Gst(), "gst")
        manager.logExpression(Route.Calculator.Percentage(), "percent")
        advanceTimeBy(HistoryManager.DEBOUNCE_MS + 1)
        runCurrent()
        assertEquals(setOf("gst", "percent"), savedExpressions().toSet())
    }

    @Test
    fun flush_savesTheWaitingEntryOnceAndNow() = runTest {
        val manager = newManager()
        val route = Route.Calculator.Percentage()
        manager.logExpression(route, "18% of 1500")
        manager.flush(route)
        runCurrent()
        assertEquals(listOf("18% of 1500"), savedExpressions())
        // The cancelled debounce doesn't save it a second time.
        advanceTimeBy(HistoryManager.DEBOUNCE_MS * 2)
        runCurrent()
        assertEquals(1, dao.saved.size)
        // Nothing waiting: flushing again does nothing.
        manager.flush(route)
        runCurrent()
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
}
