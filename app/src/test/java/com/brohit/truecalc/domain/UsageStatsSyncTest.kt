package com.brohit.truecalc.domain

import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.preferencesOf
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class UsageStatsSyncTest {

    private class FakeAnalytics : AppAnalytics {
        val collection = mutableListOf<Boolean>()
        override fun logAppOpen() = Unit
        override fun logScreenView(screenName: String) = Unit
        override fun logAsk(answered: Boolean, toolId: String?) = Unit
        override fun setCollectionEnabled(enabled: Boolean) { collection.add(enabled) }
    }

    @Test
    fun onByDefault_andFollowsTheSwitch() = runTest {
        val settings = SettingsRepository(InMemoryPreferences())
        val analytics = FakeAnalytics()
        UsageStatsSync(settings, analytics, backgroundScope).start()
        runCurrent()
        assertEquals(listOf(true), analytics.collection)

        settings.setUsageStatsEnabled(false)
        runCurrent()
        assertEquals(listOf(true, false), analytics.collection)
    }

    @Test
    fun savedOptOut_isAppliedAtLaunch() = runTest {
        // #18: after a restore Firebase may have its own flag; the saved choice wins at launch.
        val stored = preferencesOf(booleanPreferencesKey("usage_stats") to false)
        val analytics = FakeAnalytics()
        UsageStatsSync(SettingsRepository(InMemoryPreferences(stored)), analytics, backgroundScope).start()
        runCurrent()
        assertEquals(listOf(false), analytics.collection)
    }
}
