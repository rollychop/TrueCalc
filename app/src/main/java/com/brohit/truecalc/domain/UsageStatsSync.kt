package com.brohit.truecalc.domain

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Keeps Firebase Analytics in step with "Share usage stats" in Settings (#18). The saved setting
 * is the one source of truth: it's applied at every launch and whenever it changes, so Firebase's
 * own stored flag can't drift from what the switch shows (for example after a backup restore).
 */
@Singleton
class UsageStatsSync @Inject constructor(
    private val settings: SettingsRepository,
    private val analytics: AppAnalytics,
    private val scope: CoroutineScope,
) {
    fun start() {
        settings.isUsageStatsEnabled
            .distinctUntilChanged()
            .onEach { analytics.setCollectionEnabled(it) }
            .launchIn(scope)
    }
}
